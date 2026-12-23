package com.visentastudio.fichat.ui.tools

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.MediaStore
import android.util.Base64
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import java.io.ByteArrayInputStream
import java.io.File
import java.util.zip.GZIPInputStream

data class DecodedAttachment(
    val fileName: String,
    val bytes: ByteArray,
    val mimeType: String,
    val wasCompressed: Boolean
)

object AttachmentOpener {

    fun parseAndDecode(content: String): DecodedAttachment? {
        if (!content.startsWith("FILE:")) return null
        return try {
            val afterPrefix = content.removePrefix("FILE:")
            val rawName = afterPrefix.substringBefore(":").ifBlank { "attachment" }
            val safeName = rawName.replace(Regex("[^a-zA-Z0-9._\\- ]"), "_").take(80)
            val rest = afterPrefix.substringAfter(":", "")
            val isGzip = rest.startsWith("GZIP:")
            val base64Payload = if (isGzip) rest.removePrefix("GZIP:") else rest
            if (base64Payload.isBlank()) return null

            val rawBytes = Base64.decode(base64Payload.trim(), Base64.DEFAULT)
            val finalBytes = if (isGzip) {
                GZIPInputStream(ByteArrayInputStream(rawBytes)).use { it.readBytes() }
            } else {
                rawBytes
            }

            val ext = safeName.substringAfterLast('.', "").lowercase()
            val mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
                ?: when (ext) {
                    "txt", "md", "log", "csv" -> "text/plain"
                    "pdf" -> "application/pdf"
                    "json" -> "application/json"
                    "zip" -> "application/zip"
                    else -> "application/octet-stream"
                }

            DecodedAttachment(
                fileName = safeName,
                bytes = finalBytes,
                mimeType = mimeType,
                wasCompressed = isGzip
            )
        } catch (e: Throwable) {
            e.printStackTrace()
            null
        }
    }

    fun openAttachment(context: Context, content: String): Boolean {
        val decoded = parseAndDecode(content) ?: return false
        return try {
            val dir = File(context.cacheDir, "attachments").apply { mkdirs() }
            val outFile = File(dir, decoded.fileName)
            outFile.writeBytes(decoded.bytes)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )

            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, decoded.mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (viewIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(viewIntent)
            } else {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = decoded.mimeType
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(
                    Intent.createChooser(shareIntent, decoded.fileName)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
            true
        } catch (e: Throwable) {
            e.printStackTrace()
            false
        }
    }

    fun saveAttachmentToDownloads(context: Context, content: String): String? {
        val decoded = parseAndDecode(content) ?: return null
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, decoded.fileName)
                    put(MediaStore.Downloads.MIME_TYPE, decoded.mimeType)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return null
                resolver.openOutputStream(itemUri)?.use { out ->
                    out.write(decoded.bytes)
                } ?: return null
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(itemUri, values, null, null)
                decoded.fileName
            } else {
                val dir = context.getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS)
                    ?: File(context.filesDir, "downloads").apply { mkdirs() }
                val outFile = File(dir, decoded.fileName)
                outFile.writeBytes(decoded.bytes)
                decoded.fileName
            }
        } catch (e: Throwable) {
            e.printStackTrace()
            null
        }
    }

    fun saveBitmapToGallery(
        context: Context,
        bitmap: android.graphics.Bitmap,
        prefix: String = "FiChat"
    ): String? {
        val stamp = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US)
            .format(java.util.Date())
        val fileName = "${prefix}_${stamp}.jpg"
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${android.os.Environment.DIRECTORY_PICTURES}/FiChat"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val itemUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return null
                val wrote = resolver.openOutputStream(itemUri)?.use { out ->
                    bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 95, out)
                } ?: false
                if (!wrote) {
                    runCatching { resolver.delete(itemUri, null, null) }
                    return null
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(itemUri, values, null, null)
                fileName
            } else {
                val baseDir = context.getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES)
                    ?: File(context.filesDir, "pictures")
                val dir = File(baseDir, "FiChat").apply { mkdirs() }
                val outFile = File(dir, fileName)
                val wrote = outFile.outputStream().use { out ->
                    bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 95, out)
                }
                if (wrote) fileName else null
            }
        } catch (e: Throwable) {
            e.printStackTrace()
            null
        }
    }
}
