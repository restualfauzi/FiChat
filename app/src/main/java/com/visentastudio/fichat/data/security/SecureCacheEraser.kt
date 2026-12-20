package com.visentastudio.fichat.data.security

import android.content.Context
import android.util.Log
import java.io.File
import java.io.RandomAccessFile
import java.security.SecureRandom

object SecureCacheEraser {

    private const val TAG = "SecureCacheEraser"

    /**
     * Overwrites file contents with random bytes before deletion to prevent data recovery.
     */
    fun secureDeleteFile(file: File?): Boolean {
        if (file == null || !file.exists()) return false

        return try {
            if (file.isFile && file.length() > 0) {
                val length = file.length()
                RandomAccessFile(file, "rws").use { raf ->
                    val randomBytes = ByteArray(4096)
                    val random = SecureRandom()
                    var bytesWritten = 0L

                    while (bytesWritten < length) {
                        random.nextBytes(randomBytes)
                        val bytesToWrite = minOf(randomBytes.size.toLong(), length - bytesWritten).toInt()
                        raf.write(randomBytes, 0, bytesToWrite)
                        bytesWritten += bytesToWrite
                    }
                }
            }
            file.delete()
        } catch (e: Exception) {
            Log.e(TAG, "Error performing secure file deletion: ${file.absolutePath}", e)
            file.delete()
        }
    }

    /**
     * Cleans expired or orphaned files in the app cache directory (voice notes & temp media).
     */
    fun wipeTempMediaCache(context: Context, maxAgeMillis: Long = 24 * 3600 * 1000L) {
        try {
            val cacheDirs = listOf(
                File(context.cacheDir, "voice_notes"),
                File(context.cacheDir, "images"),
                File(context.cacheDir, "temp_media")
            )

            val now = System.currentTimeMillis()
            cacheDirs.forEach { dir ->
                if (dir.exists() && dir.isDirectory) {
                    dir.listFiles()?.forEach { file ->
                        if (now - file.lastModified() > maxAgeMillis) {
                            secureDeleteFile(file)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error wiping temp media cache", e)
        }
    }
}
