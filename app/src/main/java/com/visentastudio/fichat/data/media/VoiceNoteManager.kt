package com.visentastudio.fichat.data.media

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.Build
import android.util.Base64
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

class VoiceNoteManager(private val context: Context) {

    private var mediaRecorder: MediaRecorder? = null
    private var currentOutputFile: File? = null
    private var recordStartTime = 0L

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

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
                setAudioSamplingRate(16000) // 16kHz standard wideband voice sampling rate
                setAudioChannels(1) // Mono channel
                setOutputFile(outputFile.absolutePath)
                prepare()
                start()
            }

            mediaRecorder = recorder
            _isRecording.value = true
            recordStartTime = System.currentTimeMillis()
            true
        } catch (e: Throwable) {
            Log.e("VoiceNoteManager", "Failed to start MediaRecorder", e)
            cleanupRecorder()
            currentOutputFile?.delete()
            currentOutputFile = null
            _isRecording.value = false
            false
        }
    }

    fun stopRecordingAndGetBase64(): String? {
        if (!_isRecording.value) return null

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

            val duration = System.currentTimeMillis() - recordStartTime
            val file = currentOutputFile

            // Reject very short recordings (< 1 second)
            if (duration < 1000) {
                file?.delete()
                currentOutputFile = null
                return null
            }

            // Convert file bytes to Base64 to be sent over Mesh
            if (file != null && file.exists()) {
                val bytes = file.readBytes()
                file.delete()
                currentOutputFile = null
                Base64.encodeToString(bytes, Base64.NO_WRAP)
            } else {
                currentOutputFile = null
                null
            }
        } catch (e: Throwable) {
            Log.e("VoiceNoteManager", "Failed to stop recording or read file", e)
            _isRecording.value = false
            cleanupRecorder()
            currentOutputFile?.delete()
            currentOutputFile = null
            null
        }
    }

    fun discardRecording() {
        if (_isRecording.value) {
            cleanupRecorder()
            _isRecording.value = false
        }
        currentOutputFile?.delete()
        currentOutputFile = null
    }

    private fun cleanupRecorder() {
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
}
