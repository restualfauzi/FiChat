package com.visentastudio.fichat.ui.tools

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import java.io.ByteArrayOutputStream

object ImageUtils {

    /**
     * Compresses image from Uri into an ultra-compact Base64 string optimized for Bluetooth Mesh Network.
     * Max dimension: 480px, quality: 45%.
     * Performs iterative compression if necessary to guarantee size stays under 35 KB for fast Mesh transmission.
     */
    fun uriToBase64(
        context: Context,
        uri: Uri,
        maxDimension: Int = 480,
        quality: Int = 45,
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
                // Fallback to file reading if not a bitmap
                return fileUriToBase64(context, uri)
            }

            val scaledBitmap = scaleBitmap(originalBitmap, maxDimension)
            var currentQuality = quality
            var outputStream = ByteArrayOutputStream()
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, currentQuality, outputStream)

            // Iteratively compress if image size exceeds maxByteSize
            while (outputStream.size() > maxByteSize && currentQuality > 15) {
                currentQuality -= 10
                outputStream = ByteArrayOutputStream()
                scaledBitmap.compress(Bitmap.CompressFormat.JPEG, currentQuality, outputStream)
            }

            val byteArray = outputStream.toByteArray()
            Base64.encodeToString(byteArray, Base64.NO_WRAP)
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
                android.widget.Toast.makeText(
                    context,
                    "Ukuran berkas terlalu besar (Maksimal 100KB untuk Jaringan Mesh)",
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

    fun bitmapToBase64(bitmap: Bitmap, maxDimension: Int = 480, quality: Int = 45): String? {
        return try {
            val scaledBitmap = scaleBitmap(bitmap, maxDimension)
            val outputStream = ByteArrayOutputStream()
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, quality, outputStream)
            val byteArray = outputStream.toByteArray()
            Base64.encodeToString(byteArray, Base64.NO_WRAP)
        } catch (e: Exception) {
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
