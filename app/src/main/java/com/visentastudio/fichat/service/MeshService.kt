package com.visentastudio.fichat.service

import android.Manifest
import android.app.ForegroundServiceStartNotAllowedException
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.visentastudio.fichat.R
import com.visentastudio.fichat.ui.activities.MainActivity
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MeshService : Service() {

    private var wakeLock: PowerManager.WakeLock? = null
    private var isForegroundStarted = false
    private var activeServiceType = 0
    private val serviceScope = kotlinx.coroutines.CoroutineScope(
        kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO
    )
    private var safetyMonitorJob: kotlinx.coroutines.Job? = null

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        // Satisfy Android's 5-second startForeground() deadline immediately in onCreate()
        // before acquiring locks or waiting for onStartCommand().
        val initialType = computeAllowedServiceType(bootOnlyConnectedDevice = true)
        if (initialType != 0 || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            isForegroundStarted = promoteToForeground(initialType, allowDataSyncFallback = false)
        }
        acquireWakeLock()
        startBackgroundSafetyMonitor()
    }

    private fun startBackgroundSafetyMonitor() {
        safetyMonitorJob?.cancel()
        safetyMonitorJob = serviceScope.launch {
            while (kotlinx.coroutines.currentCoroutineContext().isActive) {
                runCatching {
                    val hikingStore = com.visentastudio.fichat.ui.tools.HikingDataStore(applicationContext)
                    val target = hikingStore.loadCheckInTargetEpochMs()
                    if (target > 0L && System.currentTimeMillis() >= target) {
                        val autoSos = hikingStore.loadCheckInAutoSos()
                        com.visentastudio.fichat.data.worker.BackgroundSafetyScheduler
                            .dispatchBackgroundCheckInSos(applicationContext, target, autoSos)
                    }
                }
                runCatching {
                    com.visentastudio.fichat.data.worker.BackgroundSafetyScheduler
                        .dispatchBackgroundRepeaterIfDue(applicationContext)
                }
                kotlinx.coroutines.delay(15_000L)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val bootOnlyConnectedDevice = intent?.getBooleanExtra(EXTRA_BOOT_ONLY_CONNECTED_DEVICE, false) == true
        val desiredType = computeAllowedServiceType(bootOnlyConnectedDevice = bootOnlyConnectedDevice)

        if (!isForegroundStarted || (!bootOnlyConnectedDevice && desiredType != activeServiceType && desiredType != 0)) {
            val promoted = promoteToForeground(
                serviceType = desiredType,
                allowDataSyncFallback = !bootOnlyConnectedDevice
            )
            if (!promoted && !isForegroundStarted) {
                Log.w(TAG, "Foreground promotion skipped/disallowed; stopping MeshService cleanly")
                stopSelf(startId)
                return START_NOT_STICKY
            }
            if (promoted) {
                isForegroundStarted = true
            }
        }
        Log.d(TAG, "MeshService running in foreground (bootOnly=$bootOnlyConnectedDevice, type=$activeServiceType)")
        return START_STICKY
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        Log.w(TAG, "Foreground service timeout reached for type=$fgsType; stopping cleanly")
        stopSelf(startId)
    }

    override fun onDestroy() {
        safetyMonitorJob?.cancel()
        serviceScope.cancel()
        isRunning = false
        isForegroundStarted = false
        activeServiceType = 0
        releaseWakeLock()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun acquireWakeLock() {
        try {
            val powerManager = getSystemService(POWER_SERVICE) as? PowerManager
            wakeLock = powerManager?.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "FiChat:MeshBackgroundScanWakeLock"
            )?.apply {
                acquire(10 * 60 * 1000L /* 10 minutes timeout */)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error acquiring WakeLock", e)
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing WakeLock", e)
        }
    }

    private fun buildNotification(): Notification {
        val channelId = "mesh_service_channel"
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager

        val channel = NotificationChannel(
            channelId,
            "FiChat Mesh Network",
            NotificationManager.IMPORTANCE_LOW,
        )
        notificationManager.createNotificationChannel(channel)

        val intent = Intent(this, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("FiChat Mesh Network Active")
            .setContentText("Scanning & connecting nearby devices automatically in background.")
            .setSmallIcon(R.drawable.ic_stat_fichat)
            .setColor(0xFF2563EB.toInt())
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()
    }

    private fun computeAllowedServiceType(bootOnlyConnectedDevice: Boolean): Int {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return 0

        var serviceType = 0
        if (hasConnectedDevicePermission(this)) {
            serviceType = serviceType or ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
        }

        if (!bootOnlyConnectedDevice) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && hasLocationPermission(this)) {
                serviceType = serviceType or ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            }
            if (serviceType == 0) {
                serviceType = ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            }
        }
        return serviceType
    }

    private fun promoteToForeground(serviceType: Int, allowDataSyncFallback: Boolean): Boolean {
        val notification = try {
            buildNotification()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to build foreground notification", e)
            return false
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return try {
                startForeground(NOTIFICATION_ID, notification)
                activeServiceType = 0
                true
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start foreground service", e)
                false
            }
        }

        if (serviceType == 0) {
            if (!allowDataSyncFallback) return false
            return tryDataSyncForeground(notification)
        }

        return try {
            startForeground(NOTIFICATION_ID, notification, serviceType)
            activeServiceType = serviceType
            true
        } catch (e: Exception) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && e is ForegroundServiceStartNotAllowedException) {
                Log.w(TAG, "startForeground not allowed in current app state", e)
                return false
            }
            if (!allowDataSyncFallback) {
                Log.w(TAG, "Foreground start with type=$serviceType failed", e)
                return false
            }
            Log.e(TAG, "Failed to start foreground with type=$serviceType, falling back to dataSync", e)
            tryDataSyncForeground(notification)
        }
    }

    private fun tryDataSyncForeground(notification: Notification): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        return try {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
            activeServiceType = ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            true
        } catch (e: Exception) {
            Log.e(TAG, "Fallback dataSync startForeground failed", e)
            false
        }
    }

    companion object {
        private const val TAG = "MeshService"
        private const val NOTIFICATION_ID = 1001
        private const val EXTRA_BOOT_ONLY_CONNECTED_DEVICE = "extra_boot_only_connected_device"

        @Volatile
        private var isRunning = false

        private fun hasConnectedDevicePermission(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.BLUETOOTH_CONNECT
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        }

        private fun hasLocationPermission(context: Context): Boolean {
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
        }

        fun canStartInForeground(context: Context): Boolean {
            return hasConnectedDevicePermission(context) || hasLocationPermission(context)
        }

        fun startService(context: Context) {
            val appContext = context.applicationContext
            if (isRunning) return
            // Avoid calling startForegroundService() before any FGS runtime permission is granted;
            // prevents ForegroundServiceDidNotStartInTimeException during cold launch/onboarding.
            if (!canStartInForeground(appContext)) {
                Log.d(TAG, "Skipping MeshService start until Bluetooth/location permission is granted")
                return
            }
            val intent = Intent(appContext, MeshService::class.java)
            try {
                appContext.startForegroundService(intent)
            } catch (e: Exception) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && e is ForegroundServiceStartNotAllowedException) {
                    Log.w(TAG, "MeshService start deferred: not allowed from current app state", e)
                } else {
                    Log.e(TAG, "Unable to start MeshService", e)
                }
            }
        }

        fun startServiceFromBoot(context: Context) {
            val appContext = context.applicationContext
            if (isRunning) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                Log.w(TAG, "startServiceFromBoot skipped on Android 14/15+: FGS start from BOOT_COMPLETED is disallowed by system policy")
                return
            }
            if (!hasConnectedDevicePermission(appContext)) {
                Log.d(TAG, "Skipping boot MeshService start: BLUETOOTH_CONNECT not granted")
                return
            }
            val intent = Intent(appContext, MeshService::class.java).apply {
                putExtra(EXTRA_BOOT_ONLY_CONNECTED_DEVICE, true)
            }
            try {
                appContext.startForegroundService(intent)
            } catch (e: Exception) {
                Log.w(TAG, "Unable to start MeshService from boot", e)
            }
        }

        fun stopService(context: Context) {
            val appContext = context.applicationContext
            val intent = Intent(appContext, MeshService::class.java)
            try {
                appContext.stopService(intent)
            } catch (e: Exception) {
                Log.e(TAG, "Unable to stop MeshService", e)
            }
        }
    }
}
