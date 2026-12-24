package com.visentastudio.fichat.data.media

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.util.Base64
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class BleIntercomManager(private val context: Context) {

    private val channelConfigIn = AudioFormat.CHANNEL_IN_MONO
    private val channelConfigOut = AudioFormat.CHANNEL_OUT_MONO
    private val audioFormat = AudioFormat.ENCODING_PCM_16BIT

    private var audioRecord: AudioRecord? = null
    private var audioTrack: AudioTrack? = null
    private var recordingJob: Job? = null
    private var receivingResetJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.IO)

    private val _isTransmitting = MutableStateFlow(false)
    val isTransmitting: StateFlow<Boolean> = _isTransmitting.asStateFlow()

    private val _isReceivingAudio = MutableStateFlow(false)
    val isReceivingAudio: StateFlow<Boolean> = _isReceivingAudio.asStateFlow()

    private val _intercomChannel = MutableStateFlow("CH 1 (Public Mesh)")
    val intercomChannel: StateFlow<String> = _intercomChannel.asStateFlow()

    private val _selectedVoiceFilter = MutableStateFlow(VoiceFilterType.NORMAL)
    val selectedVoiceFilter: StateFlow<VoiceFilterType> = _selectedVoiceFilter.asStateFlow()

    @Volatile
    private var activeSampleRate: Int = 16000
    @Volatile
    private var activeFrameCallback: ((String) -> Unit)? = null
    @Volatile
    private var framesSentInSession: Int = 0

    fun setChannel(channel: String) {
        _intercomChannel.value = channel
    }

    fun setVoiceFilter(filter: VoiceFilterType) {
        _selectedVoiceFilter.value = filter
    }

    fun startTransmitting(onAudioFrame: (String) -> Unit) {
        if (_isTransmitting.value) return
        try {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                Log.e("BleIntercomManager", "Cannot start PTT: RECORD_AUDIO permission missing")
                return
            }

            var rate = 16000
            var minBufIn = AudioRecord.getMinBufferSize(rate, channelConfigIn, audioFormat)
            if (minBufIn <= 0) {
                rate = 8000
                minBufIn = AudioRecord.getMinBufferSize(rate, channelConfigIn, audioFormat)
            }

            val record = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                rate,
                channelConfigIn,
                audioFormat,
                minBufIn.coerceAtLeast(2048)
            )

            if (record.state != AudioRecord.STATE_INITIALIZED) {
                Log.e("BleIntercomManager", "AudioRecord failed to initialize (state=${record.state})")
                record.release()
                return
            }

            record.startRecording()
            audioRecord = record
            activeSampleRate = rate
            activeFrameCallback = onAudioFrame
            framesSentInSession = 0
            _isTransmitting.value = true

            val filterProcessor = RealTimeVoiceFilterProcessor(sampleRate = rate)

            recordingJob = scope.launch {
                val chunkSize = rate / 5 // 200ms chunk for smooth streaming without lag
                val buffer = ByteArray(chunkSize * 2)
                while (_isTransmitting.value) {
                    val bytesRead = record.read(buffer, 0, buffer.size)
                    if (bytesRead > 0) {
                        val evenBytes = bytesRead and 0x7FFFFFFE
                        if (evenBytes > 0) {
                            val chunk = buffer.copyOf(evenBytes)
                            val activeFilter = _selectedVoiceFilter.value
                            if (activeFilter != VoiceFilterType.NORMAL) {
                                filterProcessor.processPcm16InPlace(chunk, evenBytes, activeFilter)
                            }
                            val base64Chunk = Base64.encodeToString(chunk, Base64.NO_WRAP)
                            framesSentInSession++
                            onAudioFrame(base64Chunk)
                        }
                    } else {
                        delay(20)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("BleIntercomManager", "Error starting PTT transmission", e)
            stopTransmitting()
        }
    }

    fun stopTransmitting() {
        val shouldEmitRogerBeep = _isTransmitting.value &&
            _selectedVoiceFilter.value == VoiceFilterType.RADIO &&
            framesSentInSession > 0
        val callback = activeFrameCallback
        val rate = activeSampleRate

        _isTransmitting.value = false
        recordingJob?.cancel()
        recordingJob = null
        activeFrameCallback = null
        framesSentInSession = 0
        try {
            audioRecord?.stop()
            audioRecord?.release()
        } catch (_: Exception) {}
        audioRecord = null

        if (shouldEmitRogerBeep && callback != null) {
            scope.launch {
                runCatching {
                    val beepPcm = RealTimeVoiceFilterProcessor.generateRogerBeepPcm16(rate)
                    val base64Beep = Base64.encodeToString(beepPcm, Base64.NO_WRAP)
                    callback(base64Beep)
                }
            }
        }
    }

    fun receiveAndPlayAudioChunk(base64Chunk: String) {
        try {
            if (base64Chunk.isBlank()) return
            val pcmBytes = Base64.decode(base64Chunk.trim(), Base64.DEFAULT)
            if (pcmBytes == null || pcmBytes.isEmpty()) return

            val rate = 16000
            val minBuf = AudioTrack.getMinBufferSize(rate, channelConfigOut, audioFormat).coerceAtLeast(2048)

            if (audioTrack == null || audioTrack?.state != AudioTrack.STATE_INITIALIZED) {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(audioFormat)
                            .setSampleRate(rate)
                            .setChannelMask(channelConfigOut)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 4)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                track.setVolume(1.0f)
                track.play()
                audioTrack = track
            }

            _isReceivingAudio.value = true
            audioTrack?.write(pcmBytes, 0, pcmBytes.size)

            resetReceivingTimer()
        } catch (e: Exception) {
            Log.e("BleIntercomManager", "Error playing incoming PTT audio chunk", e)
        }
    }

    private fun resetReceivingTimer() {
        receivingResetJob?.cancel()
        receivingResetJob = scope.launch {
            delay(500)
            _isReceivingAudio.value = false
        }
    }

    fun release() {
        stopTransmitting()
        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (_: Exception) {}
        audioTrack = null
    }
}
