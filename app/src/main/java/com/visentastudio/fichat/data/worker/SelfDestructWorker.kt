package com.visentastudio.fichat.data.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.visentastudio.fichat.data.local.database.FiChatDatabase
import com.visentastudio.fichat.data.security.SecureCacheEraser

class SelfDestructWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val db = FiChatDatabase.getInstance(applicationContext)
        
        try {
            // Delete messages that were seen more than 10 seconds ago
            db.messageDao().deleteExpiredSelfDestructMessages(System.currentTimeMillis())
            // Wipe temporary cached media files securely
            SecureCacheEraser.wipeTempMediaCache(applicationContext)
            return Result.success()
        } catch (e: Exception) {
            e.printStackTrace()
            return Result.retry()
        }
    }
}
