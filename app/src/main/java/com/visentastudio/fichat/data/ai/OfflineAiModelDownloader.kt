package com.visentastudio.fichat.data.ai

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class ModelDownloadProgress(
    val modelId: String,
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val speedBytesPerSec: Long
) {
    val progress: Float
        get() = if (totalBytes > 0L) {
            (bytesDownloaded.toDouble() / totalBytes.toDouble()).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }
}

class OfflineAiModelDownloader(private val context: Context) {

    companion object {
        private const val CONNECT_TIMEOUT_MS = 20_000
        private const val READ_TIMEOUT_MS = 30_000
        private const val BUFFER_SIZE = 64 * 1024
        private const val MAX_REDIRECTS = 10
        private const val STORAGE_SAFETY_MARGIN_BYTES = 120L * 1024L * 1024L
    }

    suspend fun downloadModel(
        model: OfflineAiModel,
        onProgress: (ModelDownloadProgress) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val targetFile = OfflineAiModelStorage.modelFile(context, model)
        if (OfflineAiModelStorage.isModelDownloaded(context, model)) {
            onProgress(
                ModelDownloadProgress(
                    modelId = model.id,
                    bytesDownloaded = targetFile.length(),
                    totalBytes = targetFile.length(),
                    speedBytesPerSec = 0L
                )
            )
            return@withContext Result.success(targetFile)
        }

        val partFile = OfflineAiModelStorage.partialFile(context, model)
        val existingBytes = if (partFile.exists()) partFile.length() else 0L
        val estimatedSize = if (model.expectedSizeBytes > 0L) model.expectedSizeBytes else 500L * 1024L * 1024L
        val neededBytes = (estimatedSize - existingBytes).coerceAtLeast(0L) + STORAGE_SAFETY_MARGIN_BYTES
        val availableBytes = OfflineAiModelStorage.availableStorageBytes(context)

        if (availableBytes < neededBytes) {
            return@withContext Result.failure(
                IOException(
                    "Insufficient storage: need ${OfflineAiModelStorage.formatBytes(neededBytes)}, " +
                        "available ${OfflineAiModelStorage.formatBytes(availableBytes)}"
                )
            )
        }

        var connection: HttpURLConnection? = null
        try {
            val (openedConn, resumeAccepted) = openConnectionFollowingRedirects(
                initialUrl = model.downloadUrl,
                resumeFromBytes = existingBytes
            )
            connection = openedConn

            val responseCode = openedConn.responseCode
            if (responseCode != HttpURLConnection.HTTP_OK && responseCode != HttpURLConnection.HTTP_PARTIAL) {
                return@withContext Result.failure(
                    IOException("Download server returned HTTP $responseCode")
                )
            }

            val startOffset = if (resumeAccepted && responseCode == HttpURLConnection.HTTP_PARTIAL) {
                existingBytes
            } else {
                0L
            }

            val contentLength = openedConn.contentLengthLong
            val expectedTotalBytes = when {
                contentLength > 0L -> startOffset + contentLength
                else -> model.expectedSizeBytes
            }

            var bytesDownloaded = startOffset
            var lastEmitTime = System.currentTimeMillis()
            var lastEmitBytes = bytesDownloaded

            onProgress(
                ModelDownloadProgress(
                    modelId = model.id,
                    bytesDownloaded = bytesDownloaded,
                    totalBytes = expectedTotalBytes,
                    speedBytesPerSec = 0L
                )
            )

            BufferedInputStream(openedConn.inputStream, BUFFER_SIZE).use { input ->
                FileOutputStream(partFile, startOffset > 0L).use { output ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        bytesDownloaded += read

                        val now = System.currentTimeMillis()
                        val elapsedMs = now - lastEmitTime
                        if (elapsedMs >= 180L) {
                            val deltaBytes = (bytesDownloaded - lastEmitBytes).coerceAtLeast(0L)
                            val speed = if (elapsedMs > 0L) (deltaBytes * 1000L) / elapsedMs else 0L
                            onProgress(
                                ModelDownloadProgress(
                                    modelId = model.id,
                                    bytesDownloaded = bytesDownloaded,
                                    totalBytes = expectedTotalBytes,
                                    speedBytesPerSec = speed
                                )
                            )
                            lastEmitTime = now
                            lastEmitBytes = bytesDownloaded
                        }
                    }
                    output.flush()
                }
            }

            val finalLength = partFile.length()
            val minAcceptableBytes = if (model.expectedSizeBytes > 0L) {
                (model.expectedSizeBytes * 0.95).toLong()
            } else {
                10L * 1024L * 1024L
            }
            if (finalLength < minAcceptableBytes || (contentLength > 0L && finalLength < expectedTotalBytes)) {
                return@withContext Result.failure(
                    IOException(
                        "Incomplete download (${OfflineAiModelStorage.formatBytes(finalLength)} / " +
                            "${OfflineAiModelStorage.formatBytes(expectedTotalBytes)}). Tap Download to resume."
                    )
                )
            }

            if (targetFile.exists()) {
                targetFile.delete()
            }
            if (!partFile.renameTo(targetFile)) {
                partFile.copyTo(targetFile, overwrite = true)
                partFile.delete()
            }

            onProgress(
                ModelDownloadProgress(
                    modelId = model.id,
                    bytesDownloaded = targetFile.length(),
                    totalBytes = targetFile.length(),
                    speedBytesPerSec = 0L
                )
            )

            Result.success(targetFile)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    private fun openConnectionFollowingRedirects(
        initialUrl: String,
        resumeFromBytes: Long
    ): Pair<HttpURLConnection, Boolean> {
        var currentUrl = initialUrl
        var redirects = 0

        while (redirects < MAX_REDIRECTS) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                requestMethod = "GET"
                setRequestProperty("User-Agent", "FiChat-Android/1.0")
                if (resumeFromBytes > 0L) {
                    setRequestProperty("Range", "bytes=$resumeFromBytes-")
                }
            }

            val code = conn.responseCode
            if (code == HttpURLConnection.HTTP_MOVED_TEMP ||
                code == HttpURLConnection.HTTP_MOVED_PERM ||
                code == HttpURLConnection.HTTP_SEE_OTHER ||
                code == 307 ||
                code == 308
            ) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    throw IOException("Redirect without Location header")
                }
                currentUrl = URL(URL(currentUrl), location).toString()
                redirects++
                continue
            }

            if (code == 416 && resumeFromBytes > 0L) {
                // Range not satisfiable -> restart cleanly from byte 0
                conn.disconnect()
                return openConnectionFollowingRedirects(initialUrl, 0L)
            }

            return conn to (resumeFromBytes > 0L && code == HttpURLConnection.HTTP_PARTIAL)
        }

        throw IOException("Too many redirects while downloading model")
    }
}
