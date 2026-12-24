package com.visentastudio.fichat.data.media

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.util.Log
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Streams real-time filtered 16-bit mono PCM into a compact AAC-LC `.m4a` file
 * (24kbps, 16kHz mono — matching FiChat's BLE Mesh & Cloud bandwidth envelope).
 * Automatically falls back to standard RIFF WAV if hardware/software AAC encoding
 * is unavailable on the device.
 */
class AacPcmEncoder(
    private val outputFile: File,
    private val sampleRate: Int = 16000,
    private val bitRate: Int = 24000
) {
    private var codec: MediaCodec? = null
    private var muxer: MediaMuxer? = null
    private var trackIndex: Int = -1
    private var muxerStarted: Boolean = false
    private var totalSamplesWritten: Long = 0L

    private var usingWavFallback: Boolean = false
    private var wavRaf: RandomAccessFile? = null
    private var wavDataBytes: Long = 0L

    private val bufferInfo = MediaCodec.BufferInfo()

    fun start(): Boolean {
        return try {
            val format = MediaFormat.createAudioFormat(
                MediaFormat.MIMETYPE_AUDIO_AAC,
                sampleRate,
                1
            ).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, bitRate)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
            }

            val aacCodec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            aacCodec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            aacCodec.start()

            val mp4Muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            codec = aacCodec
            muxer = mp4Muxer
            trackIndex = -1
            muxerStarted = false
            totalSamplesWritten = 0L
            usingWavFallback = false
            true
        } catch (e: Throwable) {
            Log.w("AacPcmEncoder", "AAC MediaCodec unavailable, falling back to WAV", e)
            releaseCodecAndMuxer()
            startWavFallback()
        }
    }

    private fun startWavFallback(): Boolean {
        return try {
            val raf = RandomAccessFile(outputFile, "rw")
            raf.setLength(0L)
            raf.write(ByteArray(44)) // Reserve 44-byte RIFF/WAV header
            wavRaf = raf
            wavDataBytes = 0L
            usingWavFallback = true
            true
        } catch (e: Throwable) {
            Log.e("AacPcmEncoder", "WAV fallback failed to start", e)
            false
        }
    }

    fun writePcm(pcmBytes: ByteArray, length: Int) {
        if (length <= 0) return

        if (usingWavFallback) {
            runCatching {
                wavRaf?.write(pcmBytes, 0, length)
                wavDataBytes += length
            }
            return
        }

        val activeCodec = codec ?: return
        var offset = 0
        while (offset < length) {
            val inputIndex = activeCodec.dequeueInputBuffer(10_000L)
            if (inputIndex >= 0) {
                val inputBuffer = activeCodec.getInputBuffer(inputIndex) ?: break
                inputBuffer.clear()
                val chunkLen = minOf(length - offset, inputBuffer.capacity())
                // Ensure even byte count (complete 16-bit samples)
                val evenLen = chunkLen and 0x7FFFFFFE
                if (evenLen > 0) {
                    inputBuffer.put(pcmBytes, offset, evenLen)
                    val ptsUs = (totalSamplesWritten * 1_000_000L) / sampleRate
                    activeCodec.queueInputBuffer(inputIndex, 0, evenLen, ptsUs, 0)
                    totalSamplesWritten += (evenLen / 2)
                    offset += evenLen
                } else {
                    break
                }
            }
            drainOutput(endOfStream = false)
        }
    }

    fun finish(): Boolean {
        if (usingWavFallback) {
            return finishWavFallback()
        }

        val activeCodec = codec ?: return false
        return try {
            // Queue end-of-stream marker
            var queuedEos = false
            for (attempt in 0 until 20) {
                val inputIndex = activeCodec.dequeueInputBuffer(10_000L)
                if (inputIndex >= 0) {
                    val ptsUs = (totalSamplesWritten * 1_000_000L) / sampleRate
                    activeCodec.queueInputBuffer(
                        inputIndex,
                        0,
                        0,
                        ptsUs,
                        MediaCodec.BUFFER_FLAG_END_OF_STREAM
                    )
                    queuedEos = true
                    break
                }
                drainOutput(endOfStream = false)
            }
            if (queuedEos) {
                drainOutput(endOfStream = true)
            }
            val ok = muxerStarted && outputFile.exists() && outputFile.length() > 0L
            releaseCodecAndMuxer()
            ok
        } catch (e: Throwable) {
            Log.e("AacPcmEncoder", "Error finalizing AAC encoding", e)
            releaseCodecAndMuxer()
            false
        }
    }

    fun abort() {
        if (usingWavFallback) {
            runCatching { wavRaf?.close() }
            wavRaf = null
        } else {
            releaseCodecAndMuxer()
        }
        runCatching { outputFile.delete() }
    }

    private fun drainOutput(endOfStream: Boolean) {
        val activeCodec = codec ?: return
        val activeMuxer = muxer ?: return

        var loops = 0
        while (loops < 250) {
            loops++
            val outputIndex = activeCodec.dequeueOutputBuffer(bufferInfo, if (endOfStream) 10_000L else 0L)
            when {
                outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                    if (!endOfStream) break
                }
                outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    if (!muxerStarted) {
                        trackIndex = activeMuxer.addTrack(activeCodec.outputFormat)
                        activeMuxer.start()
                        muxerStarted = true
                    }
                }
                outputIndex >= 0 -> {
                    val encodedData: ByteBuffer? = activeCodec.getOutputBuffer(outputIndex)
                    val isConfig = (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                    if (!isConfig && bufferInfo.size > 0 && encodedData != null && muxerStarted && trackIndex >= 0) {
                        encodedData.position(bufferInfo.offset)
                        encodedData.limit(bufferInfo.offset + bufferInfo.size)
                        activeMuxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                    }
                    activeCodec.releaseOutputBuffer(outputIndex, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        break
                    }
                }
            }
        }
    }

    private fun finishWavFallback(): Boolean {
        val raf = wavRaf ?: return false
        return try {
            val totalDataLen = wavDataBytes + 36L
            val byteRate = sampleRate.toLong() * 2L
            val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
                put("RIFF".toByteArray(Charsets.US_ASCII))
                putInt(totalDataLen.toInt())
                put("WAVE".toByteArray(Charsets.US_ASCII))
                put("fmt ".toByteArray(Charsets.US_ASCII))
                putInt(16) // PCM fmt chunk size
                putShort(1) // PCM format
                putShort(1) // Mono
                putInt(sampleRate)
                putInt(byteRate.toInt())
                putShort(2) // Block align
                putShort(16) // Bits per sample
                put("data".toByteArray(Charsets.US_ASCII))
                putInt(wavDataBytes.toInt())
            }.array()
            raf.seek(0L)
            raf.write(header)
            raf.close()
            wavRaf = null
            outputFile.exists() && wavDataBytes > 0L
        } catch (e: Throwable) {
            Log.e("AacPcmEncoder", "Error writing WAV header", e)
            runCatching { raf.close() }
            wavRaf = null
            false
        }
    }

    private fun releaseCodecAndMuxer() {
        runCatching {
            codec?.stop()
        }
        runCatching {
            codec?.release()
        }
        codec = null
        runCatching {
            if (muxerStarted) muxer?.stop()
        }
        runCatching {
            muxer?.release()
        }
        muxer = null
        muxerStarted = false
        trackIndex = -1
    }
}
