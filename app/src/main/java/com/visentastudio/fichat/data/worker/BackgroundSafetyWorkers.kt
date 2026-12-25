package com.visentastudio.fichat.data.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.google.firebase.auth.FirebaseAuth
import com.visentastudio.fichat.R
import com.visentastudio.fichat.data.local.database.FiChatDatabase
import com.visentastudio.fichat.data.local.entity.MessageEntity
import com.visentastudio.fichat.data.local.preference.UserPreferencesRepository
import com.visentastudio.fichat.data.pro.ProFeaturesStore
import com.visentastudio.fichat.data.pro.RepeaterConfig
import com.visentastudio.fichat.data.repository.CloudRepository
import com.visentastudio.fichat.domain.model.MeshMessage
import com.visentastudio.fichat.domain.model.MessageType
import com.visentastudio.fichat.ui.activities.MainActivity
import com.visentastudio.fichat.ui.tools.HikingDataStore
import com.visentastudio.fichat.ui.tools.getBatteryLevel
import com.visentastudio.fichat.ui.tools.getBestLastKnownLocation
import kotlinx.coroutines.flow.first
import java.util.UUID
import java.util.concurrent.TimeUnit

object BackgroundSafetyScheduler {
    private const val TAG = "BackgroundSafetySched"
    private const val CHECKIN_WORK_NAME = "fichat_safety_checkin_expiry"
    private const val REPEATER_WORK_NAME = "fichat_mesh_repeater_periodic"

    fun syncCheckInWork(context: Context, targetEpochMs: Long) {
        val appContext = context.applicationContext
        val wm = runCatching { WorkManager.getInstance(appContext) }.getOrNull() ?: return
        if (targetEpochMs <= 0L) {
            wm.cancelUniqueWork(CHECKIN_WORK_NAME)
            return
        }
        val delayMs = (targetEpochMs - System.currentTimeMillis()).coerceAtLeast(0L)
        val request = OneTimeWorkRequestBuilder<CheckInExpiryWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .build()
        wm.enqueueUniqueWork(CHECKIN_WORK_NAME, ExistingWorkPolicy.REPLACE, request)
        Log.d(TAG, "Scheduled CheckInExpiryWorker in ${delayMs}ms")
    }

    fun cancelCheckInWork(context: Context) {
        runCatching {
            WorkManager.getInstance(context.applicationContext).cancelUniqueWork(CHECKIN_WORK_NAME)
        }
    }

    fun syncRepeaterWork(context: Context, config: RepeaterConfig) {
        val appContext = context.applicationContext
        val wm = runCatching { WorkManager.getInstance(appContext) }.getOrNull() ?: return
        if (!config.enabled) {
            wm.cancelUniqueWork(REPEATER_WORK_NAME)
            return
        }
        val periodMinutes = config.intervalMinutes.coerceAtLeast(15).toLong()
        val initialDelayMin = config.intervalMinutes.coerceIn(5, 120).toLong()
        val request = PeriodicWorkRequestBuilder<MeshRepeaterWorker>(periodMinutes, TimeUnit.MINUTES)
            .setInitialDelay(initialDelayMin, TimeUnit.MINUTES)
            .build()
        wm.enqueueUniquePeriodicWork(REPEATER_WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
        Log.d(TAG, "Scheduled MeshRepeaterWorker every ${periodMinutes}m")
    }

    fun cancelRepeaterWork(context: Context) {
        runCatching {
            WorkManager.getInstance(context.applicationContext).cancelUniqueWork(REPEATER_WORK_NAME)
        }
    }

    suspend fun dispatchBackgroundCheckInSos(context: Context, targetEpochMs: Long, autoSos: Boolean): Boolean {
        val appContext = context.applicationContext
        val hikingStore = HikingDataStore(appContext)
        if (targetEpochMs <= 0L || hikingStore.getLastFiredCheckInTarget() == targetEpochMs) {
            return false
        }
        hikingStore.markCheckInFired(targetEpochMs)

        val prefs = UserPreferencesRepository(appContext)
        val profile = runCatching { prefs.userProfileFlow.first() }.getOrNull()
        val isPremium = runCatching { prefs.isPremiumFlow.first() }.getOrDefault(false)

        if (autoSos) {
            val (lat, lon) = getBestLastKnownLocation(appContext)
            val batt = getBatteryLevel(appContext)
            val medTag = if (isPremium) {
                ProFeaturesStore(appContext).loadMedicalProfile()
                    .takeIf { it.includeInSos }
                    ?.toCompactSosTag()
                    .orEmpty()
            } else ""

            val base = "BATTERY:$batt|LAT:$lat|LON:$lon"
            val content = if (medTag.isNotBlank()) "$base|$medTag" else base
            val now = System.currentTimeMillis()
            val msgId = UUID.randomUUID().toString()
            val senderId = profile?.id?.takeIf { it.isNotBlank() } ?: "local"
            val senderName = profile?.name?.takeIf { it.isNotBlank() } ?: "FiChat User"

            val sosMessage = MeshMessage(
                id = msgId,
                senderId = senderId,
                senderName = senderName,
                content = content,
                timestamp = now,
                type = MessageType.SOS_BEACON,
                hopCount = 0,
                ttl = 5,
                recipientId = null,
                latitude = lat.takeIf { it != 0.0 },
                longitude = lon.takeIf { it != 0.0 },
                isSelfDestruct = false,
                isCloud = false,
                isCriticalSos = true,
                senderPhotoUrl = profile?.photoUrl
            )

            runCatching {
                val db = FiChatDatabase.getInstance(appContext)
                db.messageDao().insertMessage(
                    MessageEntity(
                        id = msgId,
                        senderId = senderId,
                        senderName = senderName,
                        content = content,
                        timestamp = now,
                        messageType = MessageType.SOS_BEACON.name,
                        hopCount = 0,
                        ttl = 5,
                        recipientId = null,
                        latitude = lat.takeIf { it != 0.0 },
                        longitude = lon.takeIf { it != 0.0 },
                        isSelfDestruct = false,
                        isCloud = false,
                        isCriticalSos = true,
                        senderPhotoUrl = profile?.photoUrl
                    )
                )
            }

            broadcastOverBleInBackground(appContext, sosMessage)

            if (FirebaseAuth.getInstance().currentUser != null) {
                runCatching {
                    val cloudRepo = CloudRepository()
                    cloudRepo.sendCloudMessage(
                        MeshMessage(
                            id = msgId,
                            senderId = cloudRepo.currentAuthUid ?: senderId,
                            senderName = senderName,
                            content = content,
                            timestamp = now,
                            type = MessageType.SOS_BEACON,
                            latitude = lat.takeIf { it != 0.0 },
                            longitude = lon.takeIf { it != 0.0 },
                            isCloud = true,
                            isCriticalSos = true,
                            senderPhotoUrl = profile?.photoUrl
                        )
                    )
                }
            }
        }

        showBackgroundSosNotification(appContext, autoSos)
        return true
    }

    suspend fun dispatchBackgroundRepeaterIfDue(context: Context): Boolean {
        val appContext = context.applicationContext
        val proStore = ProFeaturesStore(appContext)
        val config = proStore.loadRepeaterConfig()
        if (!config.enabled) return false

        val prefs = UserPreferencesRepository(appContext)
        val isPremium = runCatching { prefs.isPremiumFlow.first() }.getOrDefault(false)
        if (!isPremium) return false

        val now = System.currentTimeMillis()
        val intervalMs = config.intervalMinutes.coerceIn(5, 120) * 60_000L
        val lastSent = proStore.getLastRepeaterSentMs()
        if (lastSent > 0L && (now - lastSent) < (intervalMs - 10_000L)) {
            return false
        }

        proStore.markRepeaterSent(now)
        val profile = runCatching { prefs.userProfileFlow.first() }.getOrNull()
        val senderId = profile?.id?.takeIf { it.isNotBlank() } ?: "local"
        val senderName = profile?.name?.takeIf { it.isNotBlank() } ?: "FiChat User"
        val text = config.message.trim().ifBlank { "FiChat Mesh Repeater Beacon" }
        val msgId = UUID.randomUUID().toString()

        val repeaterMessage = MeshMessage(
            id = msgId,
            senderId = senderId,
            senderName = senderName,
            content = text,
            timestamp = now,
            type = MessageType.TEXT,
            hopCount = 0,
            ttl = 5,
            recipientId = null,
            isSelfDestruct = false,
            isCloud = false,
            isCriticalSos = false,
            senderPhotoUrl = profile?.photoUrl
        )

        runCatching {
            val db = FiChatDatabase.getInstance(appContext)
            db.messageDao().insertMessage(
                MessageEntity(
                    id = msgId,
                    senderId = senderId,
                    senderName = senderName,
                    content = text,
                    timestamp = now,
                    messageType = MessageType.TEXT.name,
                    hopCount = 0,
                    ttl = 5,
                    recipientId = null,
                    isSelfDestruct = false,
                    isCloud = false,
                    isCriticalSos = false,
                    senderPhotoUrl = profile?.photoUrl
                )
            )
        }

        broadcastOverBleInBackground(appContext, repeaterMessage)
        return true
    }

    private suspend fun broadcastOverBleInBackground(context: Context, message: MeshMessage) {
        runCatching {
            val existing = com.visentastudio.fichat.data.bluetooth.BluetoothMeshManager.getExistingInstance()
            val meshManager = existing ?: com.visentastudio.fichat.data.bluetooth.BluetoothMeshManager.getInstance(context)
            if (!meshManager.isBluetoothEnabled() || !meshManager.hasPermissions()) {
                Log.d(TAG, "Skipping background BLE broadcast: Bluetooth disabled or permissions missing")
                return
            }
            if (meshManager.localDeviceId.isBlank() && message.senderId.isNotBlank()) {
                meshManager.localDeviceId = message.senderId
                meshManager.localUserName = message.senderName.ifBlank { "FiChat User" }
            }
            // If woken cold in background with no active BLE scan/peers yet, spin up BLE briefly so GATT peers connect
            val coldStart = existing == null || meshManager.connectedDevices.value.isEmpty()
            if (coldStart) {
                meshManager.startMeshService()
                kotlinx.coroutines.delay(2500L)
            }
            meshManager.sendMessage(message)
            // Allow BLE GATT write & 3s beacon advertisement window to flush before Worker returns
            kotlinx.coroutines.delay(3500L)
            Log.d(TAG, "Background BLE broadcast dispatched for ${message.type} (${message.id})")
        }.onFailure { e ->
            Log.w(TAG, "Background BLE broadcast skipped/failed: ${e.message}")
        }
    }

    private fun showBackgroundSosNotification(context: Context, autoSosSent: Boolean) {
        runCatching {
            val channelId = "fichat_sos_checkin_channel"
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    channelId,
                    "FiChat Safety Check-In & SOS",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    enableVibration(true)
                }
                nm.createNotificationChannel(channel)
            }

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                9110,
                openIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            val title = "Safety Check-In Expired"
            val body = if (autoSosSent) {
                "Auto-SOS beacon has been dispatched. Open FiChat to confirm you are safe."
            } else {
                "Your safety check-in timer has expired. Open FiChat to check in."
            }

            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_stat_fichat)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            nm.notify(9110, notification)
        }
    }
}

class CheckInExpiryWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val hikingStore = HikingDataStore(applicationContext)
        val target = hikingStore.loadCheckInTargetEpochMs()
        if (target <= 0L) return Result.success()

        val now = System.currentTimeMillis()
        if (now < target - 1500L) {
            BackgroundSafetyScheduler.syncCheckInWork(applicationContext, target)
            return Result.success()
        }

        val autoSos = hikingStore.loadCheckInAutoSos()
        BackgroundSafetyScheduler.dispatchBackgroundCheckInSos(applicationContext, target, autoSos)
        return Result.success()
    }
}

class MeshRepeaterWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val proStore = ProFeaturesStore(applicationContext)
        val config = proStore.loadRepeaterConfig()
        if (!config.enabled) {
            BackgroundSafetyScheduler.cancelRepeaterWork(applicationContext)
            return Result.success()
        }
        BackgroundSafetyScheduler.dispatchBackgroundRepeaterIfDue(applicationContext)
        return Result.success()
    }
}
