package com.visentastudio.fichat.data.hardware

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.sin

class EmergencyBeaconManager(private val context: Context) {

    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val scope = CoroutineScope(Dispatchers.Default)

    private var morseJob: Job? = null
    private var sirenJob: Job? = null
    private var audioTrack: AudioTrack? = null

    /**
     * Flashes the camera light in SOS Morse Code rhythm:
     * S (...) = 3 short flashes (200ms ON, 200ms OFF)
     * O (---) = 3 long flashes (600ms ON, 200ms OFF)
     * S (...) = 3 short flashes (200ms ON, 200ms OFF)
     * Repeats continuously until stopped.
     */
    fun startSosFlashlight() {
        stopSosFlashlight()
        val cameraId = getCameraIdWithFlash() ?: return

        morseJob = scope.launch {
            try {
                while (isActive) {
                    // S (...)
                    flashPattern(cameraId, count = 3, dotDuration = 200L)
                    delay(400L)

                    // O (---)
                    flashPattern(cameraId, count = 3, dotDuration = 600L)
                    delay(400L)

                    // S (...)
                    flashPattern(cameraId, count = 3, dotDuration = 200L)
                    delay(1200L) // Gap between SOS repeats
                }
            } catch (e: Exception) {
                Log.e("EmergencyBeacon", "Error during Morse flashlight execution", e)
            } finally {
                setTorch(cameraId, false)
            }
        }
    }

    private suspend fun flashPattern(cameraId: String, count: Int, dotDuration: Long) {
        for (i in 0 until count) {
            setTorch(cameraId, true)
            delay(dotDuration)
            setTorch(cameraId, false)
            delay(200L)
        }
    }

    private fun setTorch(cameraId: String, enabled: Boolean) {
        try {
            cameraManager?.setTorchMode(cameraId, enabled)
        } catch (e: Exception) {
            Log.e("EmergencyBeacon", "Failed to set torch mode: $enabled", e)
        }
    }

    fun stopSosFlashlight() {
        morseJob?.cancel()
        morseJob = null
        val cameraId = getCameraIdWithFlash()
        if (cameraId != null) {
            setTorch(cameraId, false)
        }
    }

    /**
     * Synthesizes and plays a loud high-frequency emergency siren wave (1000 Hz to 2400 Hz)
     * designed to penetrate dense mountain fog and reach long distances.
     */
    fun startEmergencySiren() {
        stopEmergencySiren()
        sirenJob = scope.launch {
            try {
                val sampleRate = 44100
                val minBufferSize = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )

                audioTrack = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBufferSize * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                audioTrack?.play()

                // Generate sweeping siren sine wave
                val numSamples = sampleRate / 2 // 0.5s per sweep
                val buffer = ShortArray(numSamples)
                var phase = 0.0

                while (isActive) {
                    // Sweep Up: 1000 Hz -> 2400 Hz
                    for (i in 0 until numSamples) {
                        val progress = i.toDouble() / numSamples
                        val freq = 1000.0 + progress * 1400.0
                        phase += 2.0 * Math.PI * freq / sampleRate
                        buffer[i] = (sin(phase) * 32767).toInt().toShort()
                    }
                    audioTrack?.write(buffer, 0, numSamples)

                    // Sweep Down: 2400 Hz -> 1000 Hz
                    for (i in 0 until numSamples) {
                        val progress = i.toDouble() / numSamples
                        val freq = 2400.0 - progress * 1400.0
                        phase += 2.0 * Math.PI * freq / sampleRate
                        buffer[i] = (sin(phase) * 32767).toInt().toShort()
                    }
                    audioTrack?.write(buffer, 0, numSamples)
                }
            } catch (e: Exception) {
                Log.e("EmergencyBeacon", "Error playing emergency siren", e)
            } finally {
                try {
                    audioTrack?.stop()
                    audioTrack?.release()
                } catch (_: Exception) {}
                audioTrack = null
            }
        }
    }

    fun stopEmergencySiren() {
        sirenJob?.cancel()
        sirenJob = null
        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (_: Exception) {}
        audioTrack = null
    }

    private fun getCameraIdWithFlash(): String? {
        return try {
            cameraManager?.cameraIdList?.firstOrNull { id ->
                val characteristics = cameraManager.getCameraCharacteristics(id)
                characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: "0"
        } catch (_: Exception) {
            null
        }
    }

    fun stopAll() {
        stopSosFlashlight()
        stopEmergencySiren()
    }
}
