package com.visentastudio.fichat.data.media

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.util.Base64
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.sqrt

sealed interface VoiceNoteStopResult {
    data class Success(val base64Audio: String, val durationMs: Long) : VoiceNoteStopResult
    data object TooShort : VoiceNoteStopResult
    data object Failed : VoiceNoteStopResult
    data object NotRecording : VoiceNoteStopResult
}

/**
 * Records compressed voice notes (.m4a AAC 24kbps 16kHz mono) with optional
 * real-time on-device PCM voice filters (Radio, Robot, Deep, Helium, Echo, Megaphone).
 * Users can pick a filter before recording OR switch filters live mid-recording.
 */
class VoiceNoteManager(private val context: Context) {

    // Legacy MediaRecorder fallback path (used only if AudioRecord fails to init)
    private var mediaRecorder: MediaRecorder? = null
    private var usingPcmPipeline: Boolean = false

    // Real-time PCM DSP + AAC encoding path
    private var audioRecord: AudioRecord? = null
    private var aacEncoder: AacPcmEncoder? = null
    private val captureActive = AtomicBoolean(false)
    private val discardRequested = AtomicBoolean(false)
    private var captureDoneLatch: CountDownLatch? = null
    @Volatile
    private var pcmEncodingSucceeded: Boolean = false

    private var currentOutputFile: File? = null
    private var recordStartTime = 0L
    private var meterJob: Job? = null
    private val meterScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _recordingDurationMs = MutableStateFlow(0L)
    val recordingDurationMs: StateFlow<Long> = _recordingDurationMs.asStateFlow()

    private val _recordingAmplitudes = MutableStateFlow<List<Float>>(emptyList())
    val recordingAmplitudes: StateFlow<List<Float>> = _recordingAmplitudes.asStateFlow()

    private val _selectedVoiceFilter = MutableStateFlow(VoiceFilterType.NORMAL)
    val selectedVoiceFilter: StateFlow<VoiceFilterType> = _selectedVoiceFilter.asStateFlow()

    fun setVoiceFilter(filter: VoiceFilterType) {
        _selectedVoiceFilter.value = filter
    }

    fun startRecording(): Boolean {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            Log.e("VoiceNoteManager", "Cannot start recording: RECORD_AUDIO permission not granted")
            _isRecording.value = false
            return false
        }

        cleanupRecorder()

        val outputDir = File(context.cacheDir, "voice_notes").apply { mkdirs() }
        val outputFile = File(outputDir, "vn_${System.currentTimeMillis()}.m4a")
        currentOutputFile = outputFile

        // Prefer real-time PCM DSP + AAC pipeline so live filter switching works seamlessly
        if (startPcmDspRecording(outputFile)) {
            usingPcmPipeline = true
            return true
        }

        // Graceful fallback to platform MediaRecorder if AudioRecord cannot initialize
        usingPcmPipeline = false
        return startLegacyMediaRecorder(outputFile)
    }

    private fun startPcmDspRecording(outputFile: File): Boolean {
        var record: AudioRecord? = null
        var encoder: AacPcmEncoder? = null
        return try {
            var sampleRate = 16000
            var minBuf = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuf <= 0) {
                sampleRate = 8000
                minBuf = AudioRecord.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
            }
            if (minBuf <= 0) return false

            record = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                (minBuf * 2).coerceAtLeast(4096)
            )
            if (record.state != AudioRecord.STATE_INITIALIZED) {
                record.release()
                return false
            }

            encoder = AacPcmEncoder(outputFile = outputFile, sampleRate = sampleRate, bitRate = 24000)
            if (!encoder.start()) {
                record.release()
                return false
            }

            record.startRecording()
            audioRecord = record
            aacEncoder = encoder
            recordStartTime = System.currentTimeMillis()
            _recordingDurationMs.value = 0L
            _recordingAmplitudes.value = emptyList()
            _isRecording.value = true
            pcmEncodingSucceeded = false
            discardRequested.set(false)
            captureActive.set(true)

            val doneLatch = CountDownLatch(1)
            captureDoneLatch = doneLatch

            val activeRecord = record
            val activeEncoder = encoder
            val processor = RealTimeVoiceFilterProcessor(sampleRate = sampleRate)
            val chunkSamples = (sampleRate / 20).coerceAtLeast(320) // 50ms chunks for responsive live FX & waveform

            ioScope.launch {
                val pcmBuffer = ByteArray(chunkSamples * 2)
                var lastMeterUpdateMs = 0L
                try {
                    while (captureActive.get()) {
                        val elapsed = (System.currentTimeMillis() - recordStartTime).coerceAtLeast(0L)
                        _recordingDurationMs.value = elapsed.coerceAtMost(MAX_DURATION_MS)
                        if (elapsed >= MAX_DURATION_MS) {
                            captureActive.set(false)
                            break
                        }

                        val bytesRead = activeRecord.read(pcmBuffer, 0, pcmBuffer.size)
                        if (bytesRead > 0) {
                            val evenBytes = bytesRead and 0x7FFFFFFE
                            if (evenBytes > 0) {
                                val currentFilter = _selectedVoiceFilter.value
                                if (currentFilter != VoiceFilterType.NORMAL) {
                                    processor.processPcm16InPlace(pcmBuffer, evenBytes, currentFilter)
                                }
                                activeEncoder.writePcm(pcmBuffer, evenBytes)

                                val now = System.currentTimeMillis()
                                if (now - lastMeterUpdateMs >= 85L) {
                                    lastMeterUpdateMs = now
                                    val level = RealTimeVoiceFilterProcessor.computeNormalizedAmplitude(pcmBuffer, evenBytes)
                                    val next = (_recordingAmplitudes.value + level).takeLast(AMPLITUDE_BAR_COUNT)
                                    _recordingAmplitudes.value = next
                                }
                            }
                        } else if (bytesRead < 0) {
                            break
                        }
                    }

                    // Append crisp Roger Beep tail for Tactical Radio voice notes
                    if (!discardRequested.get() && _selectedVoiceFilter.value == VoiceFilterType.RADIO) {
                        val beepPcm = RealTimeVoiceFilterProcessor.generateRogerBeepPcm16(sampleRate)
                        activeEncoder.writePcm(beepPcm, beepPcm.size)
                    }
                } catch (e: Throwable) {
                    Log.e("VoiceNoteManager", "PCM capture/DSP error", e)
                } finally {
                    runCatching { activeRecord.stop() }
                    runCatching { activeRecord.release() }
                    audioRecord = null

                    pcmEncodingSucceeded = if (discardRequested.get()) {
                        activeEncoder.abort()
                        false
                    } else {
                        activeEncoder.finish()
                    }
                    aacEncoder = null
                    doneLatch.countDown()
                }
            }
            true
        } catch (e: Throwable) {
            Log.w("VoiceNoteManager", "PCM DSP recorder failed to initialize, will fallback", e)
            runCatching { record?.release() }
            runCatching { encoder?.abort() }
            audioRecord = null
            aacEncoder = null
            captureActive.set(false)
            false
        }
    }

    private fun startLegacyMediaRecorder(outputFile: File): Boolean {
        return try {
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(24000)
                setAudioSamplingRate(16000)
                setAudioChannels(1)
                setMaxDuration(MAX_DURATION_MS.toInt())
                setOutputFile(outputFile.absolutePath)
                prepare()
                start()
            }

            mediaRecorder = recorder
            recordStartTime = System.currentTimeMillis()
            _recordingDurationMs.value = 0L
            _recordingAmplitudes.value = emptyList()
            _isRecording.value = true
            startLegacyMeterLoop()
            true
        } catch (e: Throwable) {
            Log.e("VoiceNoteManager", "Failed to start MediaRecorder", e)
            cleanupRecorder()
            currentOutputFile?.delete()
            currentOutputFile = null
            _isRecording.value = false
            _recordingDurationMs.value = 0L
            _recordingAmplitudes.value = emptyList()
            false
        }
    }

    private fun startLegacyMeterLoop() {
        meterJob?.cancel()
        meterJob = meterScope.launch {
            while (isActive && _isRecording.value) {
                val elapsed = (System.currentTimeMillis() - recordStartTime).coerceAtLeast(0L)
                _recordingDurationMs.value = elapsed.coerceAtMost(MAX_DURATION_MS)
                val rawAmp = runCatching { mediaRecorder?.maxAmplitude ?: 0 }.getOrDefault(0)
                val normalized = (sqrt(rawAmp / 32767.0).toFloat() * 1.15f).coerceIn(0.14f, 1.0f)
                val next = (_recordingAmplitudes.value + normalized).takeLast(AMPLITUDE_BAR_COUNT)
                _recordingAmplitudes.value = next
                delay(100L)
            }
        }
    }

    fun stopRecording(): VoiceNoteStopResult {
        if (!_isRecording.value) return VoiceNoteStopResult.NotRecording

        val duration = (System.currentTimeMillis() - recordStartTime).coerceAtMost(MAX_DURATION_MS)
        val file = currentOutputFile

        return try {
            if (usingPcmPipeline) {
                discardRequested.set(duration < MIN_DURATION_MS)
                captureActive.set(false)
                // Wait briefly for capture coroutine to finalize & flush the AAC moov atom
                runCatching { captureDoneLatch?.await(2000L, TimeUnit.MILLISECONDS) }
                captureDoneLatch = null
            } else {
                meterJob?.cancel()
                meterJob = null
                mediaRecorder?.apply {
                    try {
                        stop()
                    } catch (e: Throwable) {
                        Log.e("VoiceNoteManager", "Error stopping MediaRecorder", e)
                    }
                    try {
                        release()
                    } catch (e: Throwable) {
                        Log.e("VoiceNoteManager", "Error releasing MediaRecorder", e)
                    }
                }
                mediaRecorder = null
            }

            _isRecording.value = false
            _recordingDurationMs.value = 0L
            _recordingAmplitudes.value = emptyList()

            if (duration < MIN_DURATION_MS) {
                file?.delete()
                currentOutputFile = null
                return VoiceNoteStopResult.TooShort
            }

            if (usingPcmPipeline && !pcmEncodingSucceeded) {
                file?.delete()
                currentOutputFile = null
                return VoiceNoteStopResult.Failed
            }

            if (file != null && file.exists() && file.length() > 0L) {
                val bytes = file.readBytes()
                file.delete()
                currentOutputFile = null
                val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
                if (encoded.isBlank()) {
                    VoiceNoteStopResult.Failed
                } else {
                    VoiceNoteStopResult.Success(encoded, duration)
                }
            } else {
                file?.delete()
                currentOutputFile = null
                VoiceNoteStopResult.Failed
            }
        } catch (e: Throwable) {
            Log.e("VoiceNoteManager", "Failed to stop recording or read file", e)
            _isRecording.value = false
            _recordingDurationMs.value = 0L
            _recordingAmplitudes.value = emptyList()
            cleanupRecorder()
            currentOutputFile?.delete()
            currentOutputFile = null
            VoiceNoteStopResult.Failed
        }
    }

    fun stopRecordingAndGetBase64(): String? {
        return when (val result = stopRecording()) {
            is VoiceNoteStopResult.Success -> result.base64Audio
            else -> null
        }
    }

    fun discardRecording() {
        meterJob?.cancel()
        meterJob = null
        if (_isRecording.value) {
            cleanupRecorder()
            _isRecording.value = false
        }
        _recordingDurationMs.value = 0L
        _recordingAmplitudes.value = emptyList()
        currentOutputFile?.delete()
        currentOutputFile = null
    }

    private fun cleanupRecorder() {
        meterJob?.cancel()
        meterJob = null
        if (captureActive.get()) {
            discardRequested.set(true)
            captureActive.set(false)
            runCatching { captureDoneLatch?.await(1000L, TimeUnit.MILLISECONDS) }
            captureDoneLatch = null
        }
        try {
            mediaRecorder?.apply {
                try {
                    stop()
                } catch (_: Exception) {}
                release()
            }
        } catch (e: Exception) {
            Log.e("VoiceNoteManager", "Error cleaning up recorder", e)
        } finally {
            mediaRecorder = null
        }
    }

    companion object {
        const val MIN_DURATION_MS = 1_000L
        const val MAX_DURATION_MS = 60_000L
        const val AMPLITUDE_BAR_COUNT = 28
    }
}
