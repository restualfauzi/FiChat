package com.visentastudio.fichat.ui.tools

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import java.io.ByteArrayOutputStream

object ImageUtils {

    private fun webpFormat(): Bitmap.CompressFormat {
        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
    }

    /**
     * Compresses image from Uri into an ultra-compact WebP Base64 string optimized for Bluetooth Mesh Network.
     * WebP is ~25-40% smaller than JPEG at equivalent quality, minimizing BLE fragments.
     * Guarantees size stays under 35 KB (with iterative quality and dimension reduction).
     */
    fun uriToBase64(
        context: Context,
        uri: Uri,
        maxDimension: Int = 512,
        quality: Int = 52,
        maxByteSize: Int = 35 * 1024
    ): String? {
        return try {
            // First decode bounds only to calculate inSampleSize (prevents OOM on high-res camera photos)
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            var isStream = context.contentResolver.openInputStream(uri) ?: return null
            BitmapFactory.decodeStream(isStream, null, boundsOptions)
            isStream.close()

            var sampleSize = 1
            while ((boundsOptions.outWidth / sampleSize) > maxDimension * 2 || (boundsOptions.outHeight / sampleSize) > maxDimension * 2) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            isStream = context.contentResolver.openInputStream(uri) ?: return null
            val originalBitmap = BitmapFactory.decodeStream(isStream, null, decodeOptions)
            isStream.close()

            if (originalBitmap == null) {
                // Fallback to compressed file reading if not a bitmap
                return fileUriToMeshPayload(context, uri)
            }

            val format = webpFormat()
            var targetDim = maxDimension
            var byteArray = ByteArray(0)
            while (targetDim >= 240) {
                val scaledBitmap = scaleBitmap(originalBitmap, targetDim)
                var currentQuality = quality
                var outputStream = ByteArrayOutputStream()
                scaledBitmap.compress(format, currentQuality, outputStream)

                while (outputStream.size() > maxByteSize && currentQuality > 16) {
                    currentQuality -= 10
                    outputStream = ByteArrayOutputStream()
                    scaledBitmap.compress(format, currentQuality, outputStream)
                }

                byteArray = outputStream.toByteArray()
                if (scaledBitmap !== originalBitmap) scaledBitmap.recycle()
                if (byteArray.size <= maxByteSize) break
                targetDim = (targetDim * 0.72f).toInt()
            }
            originalBitmap.recycle()

            if (byteArray.isEmpty()) null else Base64.encodeToString(byteArray, Base64.NO_WRAP)
        } catch (e: Throwable) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Compresses an arbitrary file for offline Bluetooth Mesh using GZIP (when smaller than raw bytes)
     * and formats it with the standard "FILE:<name>:GZIP:<payload>" convention.
     */
    fun fileUriToMeshPayload(context: Context, uri: Uri, maxCompressedBytes: Int = 100 * 1024): String? {
        return try {
            val mimeType = context.contentResolver.getType(uri).orEmpty()
            if (mimeType.startsWith("image/")) {
                return uriToBase64(context, uri)
            }

            val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
            val ts = com.visentastudio.fichat.ui.localization.toolsStringsFor(
                com.visentastudio.fichat.ui.activities.MainActivity.currentLanguageCode
            )
            if (rawBytes.size > 1024 * 1024) {
                android.widget.Toast.makeText(
                    context,
                    ts.meshFileTooLarge1Mb,
                    android.widget.Toast.LENGTH_LONG
                ).show()
                return null
            }

            val gzipOut = ByteArrayOutputStream()
            java.util.zip.GZIPOutputStream(gzipOut).use { it.write(rawBytes) }
            val gzipBytes = gzipOut.toByteArray()

            val useGzip = gzipBytes.size < rawBytes.size
            val finalBytes = if (useGzip) gzipBytes else rawBytes
            if (finalBytes.size > maxCompressedBytes) {
                android.widget.Toast.makeText(
                    context,
                    ts.meshFileTooLargeKb(maxCompressedBytes / 1024),
                    android.widget.Toast.LENGTH_LONG
                ).show()
                return null
            }

            val fileName = getFileName(context, uri)?.replace(":", "_") ?: "file"
            val encoded = Base64.encodeToString(finalBytes, Base64.NO_WRAP)
            if (useGzip) "FILE:$fileName:GZIP:$encoded" else "FILE:$fileName:$encoded"
        } catch (e: Throwable) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Encodes arbitrary file URI into Base64 for Mesh Network.
     * Enforces a maximum file size limit (100 KB) to ensure reliable Mesh transmission.
     */
    fun fileUriToBase64(context: Context, uri: Uri, maxBytes: Long = 100 * 1024): String? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val bytes = inputStream.readBytes()
            inputStream.close()

            if (bytes.size > maxBytes) {
                val ts = com.visentastudio.fichat.ui.localization.toolsStringsFor(
                    com.visentastudio.fichat.ui.activities.MainActivity.currentLanguageCode
                )
                android.widget.Toast.makeText(
                    context,
                    ts.meshFileTooLargeKb((maxBytes / 1024).toInt()),
                    android.widget.Toast.LENGTH_LONG
                ).show()
                return null
            }

            Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Compresses an image aggressively for Firebase Realtime Database so cloud storage stays lean.
     * Targets <= 45 KB raw JPEG bytes (~60 KB Base64) by iteratively lowering JPEG quality and dimensions.
     */
    fun uriToCloudImageBase64(
        context: Context,
        uri: Uri,
        initialMaxDimension: Int = 720,
        initialQuality: Int = 62,
        targetMaxRawBytes: Int = 45 * 1024
    ): String? {
        return try {
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            } ?: return null

            var sampleSize = 1
            while ((boundsOptions.outWidth / sampleSize) > initialMaxDimension * 2 ||
                (boundsOptions.outHeight / sampleSize) > initialMaxDimension * 2
            ) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val originalBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return null

            var maxDim = initialMaxDimension
            var byteArray = ByteArray(0)
            while (maxDim >= 320) {
                val scaled = scaleBitmap(originalBitmap, maxDim)
                var quality = initialQuality
                var output = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, output)
                while (output.size() > targetMaxRawBytes && quality > 22) {
                    quality -= 10
                    output = ByteArrayOutputStream()
                    scaled.compress(Bitmap.CompressFormat.JPEG, quality, output)
                }
                byteArray = output.toByteArray()
                if (scaled !== originalBitmap) scaled.recycle()
                if (byteArray.size <= targetMaxRawBytes) break
                maxDim = (maxDim * 0.72f).toInt()
            }
            originalBitmap.recycle()

            if (byteArray.isEmpty()) null else Base64.encodeToString(byteArray, Base64.NO_WRAP)
        } catch (e: Throwable) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Compresses an arbitrary file for Cloud RTDB using GZIP (when smaller than raw bytes)
     * and enforces a strict post-compression size limit (default 64 KB) to prevent database bloat.
     * Encodes files using the existing "FILE:<filename>:<payload>" convention.
     */
    fun fileUriToCloudBase64(
        context: Context,
        uri: Uri,
        maxCompressedBytes: Int = 64 * 1024,
        tooLargeMessage: String? = null
    ): String? {
        return try {
            val mimeType = context.contentResolver.getType(uri).orEmpty()
            if (mimeType.startsWith("image/")) {
                return uriToCloudImageBase64(context, uri)
            }

            val rawBytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                stream.readBytes()
            } ?: return null

            // Guard against absurdly huge files before compressing (1 MB raw cap)
            if (rawBytes.size > 1024 * 1024) {
                tooLargeMessage?.let {
                    android.widget.Toast.makeText(context, it, android.widget.Toast.LENGTH_LONG).show()
                }
                return null
            }

            val gzipOut = ByteArrayOutputStream()
            java.util.zip.GZIPOutputStream(gzipOut).use { it.write(rawBytes) }
            val gzipBytes = gzipOut.toByteArray()

            val useGzip = gzipBytes.size < rawBytes.size
            val finalBytes = if (useGzip) gzipBytes else rawBytes
            if (finalBytes.size > maxCompressedBytes) {
                tooLargeMessage?.let {
                    android.widget.Toast.makeText(context, it, android.widget.Toast.LENGTH_LONG).show()
                }
                return null
            }

            val fileName = getFileName(context, uri)?.replace(":", "_") ?: "file"
            val encoded = Base64.encodeToString(finalBytes, Base64.NO_WRAP)
            if (useGzip) "FILE:$fileName:GZIP:$encoded" else "FILE:$fileName:$encoded"
        } catch (e: Throwable) {
            e.printStackTrace()
            null
        }
    }

    fun bitmapToBase64(bitmap: Bitmap, maxDimension: Int = 512, quality: Int = 52): String? {
        return try {
            val scaledBitmap = scaleBitmap(bitmap, maxDimension)
            val outputStream = ByteArrayOutputStream()
            scaledBitmap.compress(webpFormat(), quality, outputStream)
            val byteArray = outputStream.toByteArray()
            if (scaledBitmap !== bitmap) scaledBitmap.recycle()
            Base64.encodeToString(byteArray, Base64.NO_WRAP)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Generates an ultra-tiny (~0.5-1.5 KB) WebP thumbnail preview from an already-compressed
     * Base64 image so receivers see an instant blurred preview in <1s over BLE Mesh while
     * the full photo fragments finish downloading.
     */
    fun createBlurredPreviewBase64(
        fullBase64: String,
        maxDimension: Int = 64,
        quality: Int = 28
    ): String? {
        return try {
            val clean = if (fullBase64.contains(",")) fullBase64.substringAfter(",") else fullBase64
            val rawBytes = Base64.decode(clean.trim(), Base64.DEFAULT)
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size) ?: return null
            val mini = scaleBitmap(decoded, maxDimension)
            val out = ByteArrayOutputStream()
            mini.compress(webpFormat(), quality, out)
            if (mini !== decoded) mini.recycle()
            decoded.recycle()
            val previewBytes = out.toByteArray()
            if (previewBytes.isEmpty()) null else Base64.encodeToString(previewBytes, Base64.NO_WRAP)
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Center-crops and compresses a user-selected image into a compact 192x192 JPEG data URI
     * (<= 18 KB raw) suitable for local offline profile storage and Firebase RTDB sync.
     */
    fun uriToAvatarDataUri(
        context: Context,
        uri: Uri,
        targetSize: Int = 192,
        maxRawBytes: Int = 18 * 1024
    ): String? {
        return try {
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            } ?: return null

            var sampleSize = 1
            while ((boundsOptions.outWidth / sampleSize) > targetSize * 2 &&
                (boundsOptions.outHeight / sampleSize) > targetSize * 2
            ) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return null

            val side = minOf(decoded.width, decoded.height).coerceAtLeast(1)
            val startX = ((decoded.width - side) / 2).coerceAtLeast(0)
            val startY = ((decoded.height - side) / 2).coerceAtLeast(0)
            val cropped = Bitmap.createBitmap(decoded, startX, startY, side, side)
            if (cropped !== decoded) decoded.recycle()

            val scaled = if (side != targetSize) {
                Bitmap.createScaledBitmap(cropped, targetSize, targetSize, true).also {
                    if (it !== cropped) cropped.recycle()
                }
            } else {
                cropped
            }

            var quality = 78
            var output = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, output)
            while (output.size() > maxRawBytes && quality > 28) {
                quality -= 10
                output = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, output)
            }
            val bytes = output.toByteArray()
            scaled.recycle()

            if (bytes.isEmpty()) null else "data:image/jpeg;base64,${Base64.encodeToString(bytes, Base64.NO_WRAP)}"
        } catch (e: Throwable) {
            e.printStackTrace()
            null
        }
    }

    private fun scaleBitmap(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDimension && height <= maxDimension) return bitmap

        val aspectRatio = width.toFloat() / height.toFloat()
        val newWidth: Int
        val newHeight: Int
        if (width > height) {
            newWidth = maxDimension
            newHeight = (maxDimension / aspectRatio).toInt()
        } else {
            newHeight = maxDimension
            newWidth = (maxDimension * aspectRatio).toInt()
        }
        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
    }

    fun getFileName(context: Context, uri: Uri): String? {
        var name: String? = null
        if (uri.scheme == "content") {
            val cursor = context.contentResolver.query(uri, null, null, null, null)
            cursor?.use {
                if (it.moveToFirst()) {
                    val index = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index != -1) {
                        name = it.getString(index)
                    }
                }
            }
        }
        if (name == null) {
            name = uri.path
            val cut = name?.lastIndexOf('/')
            if (cut != null && cut != -1) {
                name = name.substring(cut + 1)
            }
        }
        return name
    }
}
