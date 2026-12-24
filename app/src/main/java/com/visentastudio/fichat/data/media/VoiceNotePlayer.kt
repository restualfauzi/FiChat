package com.visentastudio.fichat.data.media

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.util.Base64
import android.util.Log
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
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

class VoiceNotePlayer(private val context: Context) {

    private var mediaPlayer: MediaPlayer? = null
    private var currentTempFile: File? = null
    private var progressJob: Job? = null
    private val progressScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val durationCache = ConcurrentHashMap<String, Long>()

    private val _playingMessageId = MutableStateFlow<String?>(null)
    val playingMessageId: StateFlow<String?> = _playingMessageId.asStateFlow()

    private val _playbackProgress = MutableStateFlow(0f)
    val playbackProgress: StateFlow<Float> = _playbackProgress.asStateFlow()

    private val _playbackPositionMs = MutableStateFlow(0L)
    val playbackPositionMs: StateFlow<Long> = _playbackPositionMs.asStateFlow()

    private val _playbackDurationMs = MutableStateFlow(0L)
    val playbackDurationMs: StateFlow<Long> = _playbackDurationMs.asStateFlow()

    fun playVoiceNote(messageId: String, base64Audio: String) {
        if (_playingMessageId.value == messageId) {
            stopPlaying()
            return
        }

        stopPlaying()

        try {
            val audioBytes = Base64.decode(base64Audio.trim(), Base64.DEFAULT)
            if (audioBytes.isEmpty()) return
            val ext = detectAudioExtension(audioBytes)
            val tempFile = File.createTempFile("playing_vn_", ext, context.cacheDir)
            FileOutputStream(tempFile).use { it.write(audioBytes) }
            currentTempFile = tempFile

            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(tempFile.absolutePath)
                setOnCompletionListener {
                    stopPlaying()
                }
                setOnErrorListener { _, what, extra ->
                    Log.e("VoiceNotePlayer", "MediaPlayer error: what=$what extra=$extra")
                    stopPlaying()
                    true
                }
                prepare()
                start()
            }

            val totalMs = player.duration.toLong().coerceAtLeast(0L)
            if (totalMs > 0L) durationCache[messageId] = totalMs
            mediaPlayer = player
            _playingMessageId.value = messageId
            _playbackDurationMs.value = totalMs
            _playbackPositionMs.value = 0L
            _playbackProgress.value = 0f
            startProgressLoop()
        } catch (e: Exception) {
            Log.e("VoiceNotePlayer", "Failed to play voice note", e)
            stopPlaying()
        }
    }

    fun seekTo(messageId: String, progress: Float) {
        if (_playingMessageId.value != messageId) return
        val player = mediaPlayer ?: return
        val total = player.duration.takeIf { it > 0 } ?: return
        val clamped = progress.coerceIn(0f, 1f)
        val targetMs = (total * clamped).toInt()
        runCatching {
            player.seekTo(targetMs)
            _playbackPositionMs.value = targetMs.toLong()
            _playbackProgress.value = clamped
        }
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = progressScope.launch {
            while (isActive && mediaPlayer != null) {
                val player = mediaPlayer ?: break
                val pos = runCatching { player.currentPosition.toLong() }.getOrDefault(0L)
                val total = _playbackDurationMs.value.coerceAtLeast(1L)
                _playbackPositionMs.value = pos.coerceIn(0L, total)
                _playbackProgress.value = (pos.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                delay(80L)
            }
        }
    }

    fun stopPlaying() {
        progressJob?.cancel()
        progressJob = null
        try {
            mediaPlayer?.apply {
                if (isPlaying) {
                    stop()
                }
                release()
            }
        } catch (e: Exception) {
            Log.e("VoiceNotePlayer", "Error stopping MediaPlayer", e)
        } finally {
            mediaPlayer = null
            _playingMessageId.value = null
            _playbackProgress.value = 0f
            _playbackPositionMs.value = 0L
            _playbackDurationMs.value = 0L
            runCatching { currentTempFile?.delete() }
            currentTempFile = null
        }
    }

    fun resolveCachedDurationMs(messageId: String, base64Audio: String): Long {
        durationCache[messageId]?.let { return it }
        if (base64Audio.isBlank()) return 0L
        var tempFile: File? = null
        val retriever = MediaMetadataRetriever()
        return try {
            val bytes = Base64.decode(base64Audio.trim(), Base64.DEFAULT)
            if (bytes.isEmpty()) return 0L
            tempFile = File.createTempFile("vn_dur_", detectAudioExtension(bytes), context.cacheDir)
            FileOutputStream(tempFile).use { it.write(bytes) }
            retriever.setDataSource(tempFile.absolutePath)
            val ms = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            if (ms > 0L) durationCache[messageId] = ms
            ms
        } catch (_: Exception) {
            0L
        } finally {
            runCatching { retriever.release() }
            runCatching { tempFile?.delete() }
        }
    }

    private fun detectAudioExtension(bytes: ByteArray): String {
        val isWav = bytes.size >= 4 &&
            bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte()
        return if (isWav) ".wav" else ".m4a"
    }
}
