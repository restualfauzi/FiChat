package com.visentastudio.fichat.data.media

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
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
import kotlin.math.sqrt

sealed interface VoiceNoteStopResult {
    data class Success(val base64Audio: String, val durationMs: Long) : VoiceNoteStopResult
    data object TooShort : VoiceNoteStopResult
    data object Failed : VoiceNoteStopResult
    data object NotRecording : VoiceNoteStopResult
}

class VoiceNoteManager(private val context: Context) {

    private var mediaRecorder: MediaRecorder? = null
    private var currentOutputFile: File? = null
    private var recordStartTime = 0L
    private var meterJob: Job? = null
    private val meterScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _recordingDurationMs = MutableStateFlow(0L)
    val recordingDurationMs: StateFlow<Long> = _recordingDurationMs.asStateFlow()

    private val _recordingAmplitudes = MutableStateFlow<List<Float>>(emptyList())
    val recordingAmplitudes: StateFlow<List<Float>> = _recordingAmplitudes.asStateFlow()

    fun startRecording(): Boolean {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            Log.e("VoiceNoteManager", "Cannot start recording: RECORD_AUDIO permission not granted")
            _isRecording.value = false
            return false
        }

        cleanupRecorder()

        return try {
            val outputDir = File(context.cacheDir, "voice_notes").apply { mkdirs() }
            val outputFile = File(outputDir, "vn_${System.currentTimeMillis()}.m4a")
            currentOutputFile = outputFile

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
                setAudioEncodingBitRate(24000) // 24kbps AAC compressed voice
                setAudioSamplingRate(16000) // 16kHz wideband voice
                setAudioChannels(1) // Mono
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
            startMeterLoop()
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

    private fun startMeterLoop() {
        meterJob?.cancel()
        meterJob = meterScope.launch {
            while (isActive && _isRecording.value) {
                val elapsed = (System.currentTimeMillis() - recordStartTime).coerceAtLeast(0L)
                _recordingDurationMs.value = elapsed.coerceAtMost(MAX_DURATION_MS)
                val rawAmp = runCatching { mediaRecorder?.maxAmplitude ?: 0 }.getOrDefault(0)
                // Map 0..32767 to a smooth visual 0.14..1.0 level using sqrt curve
                val normalized = (sqrt(rawAmp / 32767.0).toFloat() * 1.15f).coerceIn(0.14f, 1.0f)
                val next = (_recordingAmplitudes.value + normalized).takeLast(AMPLITUDE_BAR_COUNT)
                _recordingAmplitudes.value = next
                delay(100L)
            }
        }
    }

    fun stopRecording(): VoiceNoteStopResult {
        if (!_isRecording.value) return VoiceNoteStopResult.NotRecording

        meterJob?.cancel()
        meterJob = null

        return try {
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
            _isRecording.value = false

            val duration = (System.currentTimeMillis() - recordStartTime).coerceAtMost(MAX_DURATION_MS)
            val file = currentOutputFile
            _recordingDurationMs.value = 0L
            _recordingAmplitudes.value = emptyList()

            if (duration < MIN_DURATION_MS) {
                file?.delete()
                currentOutputFile = null
                return VoiceNoteStopResult.TooShort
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
