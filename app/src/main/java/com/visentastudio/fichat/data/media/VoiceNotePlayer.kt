package com.visentastudio.fichat.data.media

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Base64
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.FileOutputStream

class VoiceNotePlayer(private val context: Context) {

    private var mediaPlayer: MediaPlayer? = null
    
    private val _playingMessageId = MutableStateFlow<String?>(null)
    val playingMessageId: StateFlow<String?> = _playingMessageId.asStateFlow()

    fun playVoiceNote(messageId: String, base64Audio: String) {
        if (_playingMessageId.value == messageId) {
            // If already playing this message, stop it
            stopPlaying()
            return
        }
        
        stopPlaying()

        try {
            val audioBytes = Base64.decode(base64Audio.trim(), Base64.DEFAULT)
            val tempFile = File.createTempFile("playing_vn_", ".m4a", context.cacheDir)
            FileOutputStream(tempFile).use { it.write(audioBytes) }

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
                    tempFile.delete()
                }
                setOnErrorListener { _, what, extra ->
                    Log.e("VoiceNotePlayer", "MediaPlayer error: what=$what extra=$extra")
                    stopPlaying()
                    tempFile.delete()
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = player
            _playingMessageId.value = messageId
        } catch (e: Exception) {
            Log.e("VoiceNotePlayer", "Failed to play voice note", e)
            stopPlaying()
        }
    }

    fun stopPlaying() {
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
        }
    }
}
