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
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.sin

class EmergencyBeaconManager(private val context: Context) {

    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var cachedFlashCameraId: String? = null
    @Volatile
    private var cameraIdResolved: Boolean = false

    private val stateLock = Any()
    private var morseJob: Job? = null
    private var sirenJob: Job? = null
    private var audioTrack: AudioTrack? = null

    /**
     * Flashes the camera light in SOS Morse Code rhythm:
     * S (...) = 3 short flashes (200ms ON, 200ms OFF)
     * O (---) = 3 long flashes (600ms ON, 200ms OFF)
     * S (...) = 3 short flashes (200ms ON, 200ms OFF)
     * Repeats continuously until stopped.
     *
     * All CameraManager binder IPC runs on Dispatchers.IO to prevent main-thread ANRs
     * (e.g. OEM camera service initialization such as VivoCameraUtils on the UI thread).
     */
    fun startSosFlashlight() {
        val previousJob: Job?
        val newJob = ioScope.launch {
            val cameraId = resolveCameraIdWithFlash() ?: return@launch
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
                Log.e(TAG, "Error during Morse flashlight execution", e)
            } finally {
                setTorch(cameraId, false)
            }
        }
        synchronized(stateLock) {
            previousJob = morseJob
            morseJob = newJob
        }
        previousJob?.cancel()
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
            Log.e(TAG, "Failed to set torch mode: $enabled", e)
        }
    }

    fun stopSosFlashlight() {
        val jobToCancel: Job?
        synchronized(stateLock) {
            jobToCancel = morseJob
            morseJob = null
        }
        jobToCancel?.cancel()

        // Never block the main thread with CameraManager IPC when turning the torch off.
        ioScope.launch {
            val cameraId = cachedFlashCameraId ?: if (!cameraIdResolved) resolveCameraIdWithFlash() else null
            if (cameraId != null) {
                setTorch(cameraId, false)
            }
        }
    }

    /**
     * Synthesizes and plays a loud high-frequency emergency siren wave (1000 Hz to 2400 Hz)
     * designed to penetrate dense mountain fog and reach long distances.
     */
    fun startEmergencySiren() {
        stopEmergencySiren()
        val job = ioScope.launch {
            var localTrack: AudioTrack? = null
            try {
                val sampleRate = 44100
                val minBufferSize = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )

                localTrack = AudioTrack.Builder()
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

                synchronized(stateLock) {
                    if (!isActive) {
                        releaseTrackSafely(localTrack)
                        return@launch
                    }
                    audioTrack = localTrack
                }

                localTrack.play()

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
                    localTrack.write(buffer, 0, numSamples)

                    // Sweep Down: 2400 Hz -> 1000 Hz
                    for (i in 0 until numSamples) {
                        val progress = i.toDouble() / numSamples
                        val freq = 2400.0 - progress * 1400.0
                        phase += 2.0 * Math.PI * freq / sampleRate
                        buffer[i] = (sin(phase) * 32767).toInt().toShort()
                    }
                    localTrack.write(buffer, 0, numSamples)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error playing emergency siren", e)
            } finally {
                val trackToRelease: AudioTrack?
                synchronized(stateLock) {
                    trackToRelease = if (audioTrack === localTrack) {
                        audioTrack = null
                        localTrack
                    } else {
                        null
                    }
                }
                releaseTrackSafely(trackToRelease)
            }
        }
        synchronized(stateLock) {
            sirenJob = job
        }
    }

    fun stopEmergencySiren() {
        val jobToCancel: Job?
        val trackToRelease: AudioTrack?
        synchronized(stateLock) {
            jobToCancel = sirenJob
            sirenJob = null
            trackToRelease = audioTrack
            audioTrack = null
        }
        jobToCancel?.cancel()
        if (trackToRelease != null) {
            ioScope.launch {
                releaseTrackSafely(trackToRelease)
            }
        }
    }

    private fun releaseTrackSafely(track: AudioTrack?) {
        if (track == null) return
        try {
            track.stop()
        } catch (_: Exception) {}
        try {
            track.release()
        } catch (_: Exception) {}
    }

    private suspend fun resolveCameraIdWithFlash(): String? = withContext(Dispatchers.IO) {
        if (cameraIdResolved) return@withContext cachedFlashCameraId
        val manager = cameraManager ?: run {
            cameraIdResolved = true
            return@withContext null
        }
        val resolved = try {
            val ids = manager.cameraIdList
            ids.firstOrNull { id ->
                val characteristics = manager.getCameraCharacteristics(id)
                characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                    characteristics.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            } ?: ids.firstOrNull { id ->
                manager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to query camera flash ID: ${e.message}")
            null
        }
        cachedFlashCameraId = resolved
        cameraIdResolved = true
        resolved
    }

    fun stopAll() {
        stopSosFlashlight()
        stopEmergencySiren()
    }

    companion object {
        private const val TAG = "EmergencyBeacon"
    }
}
