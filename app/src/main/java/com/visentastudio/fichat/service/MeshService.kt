package com.visentastudio.fichat.service

import android.Manifest
import android.app.ForegroundServiceStartNotAllowedException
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

class MeshService : Service() {

    private var wakeLock: PowerManager.WakeLock? = null
    private var isForegroundStarted = false

    override fun onCreate() {
        super.onCreate()
        acquireWakeLock()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val bootOnlyConnectedDevice = intent?.getBooleanExtra(EXTRA_BOOT_ONLY_CONNECTED_DEVICE, false) == true
        if (!isForegroundStarted) {
            val started = startForegroundServiceWithNotification(bootOnlyConnectedDevice)
            if (!started) {
                Log.w("MeshService", "Foreground promotion skipped/disallowed; stopping MeshService cleanly")
                stopSelf()
                return START_NOT_STICKY
            }
            isForegroundStarted = true
        }
        Log.d("MeshService", "MeshService started in background (bootOnly=$bootOnlyConnectedDevice)")
        return START_STICKY
    }

    override fun onDestroy() {
        releaseWakeLock()
        isForegroundStarted = false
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
            Log.e("MeshService", "Error acquiring WakeLock", e)
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (e: Exception) {
            Log.e("MeshService", "Error releasing WakeLock", e)
        }
    }

    private fun startForegroundServiceWithNotification(bootOnlyConnectedDevice: Boolean): Boolean {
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

        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("FiChat Mesh Network Active")
            .setContentText("Scanning & connecting nearby devices automatically in background.")
            .setSmallIcon(R.drawable.ic_stat_fichat)
            .setColor(0xFF2563EB.toInt())
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            var serviceType = 0
            val hasBluetoothConnect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.BLUETOOTH_CONNECT
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
            val hasLocation = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED

            if (hasBluetoothConnect) {
                serviceType = serviceType or ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
            }

            if (bootOnlyConnectedDevice) {
                // Play Store / Android 14-16 compliance: never start location or dataSync FGS from boot.
                if (serviceType == 0) {
                    return false
                }
            } else {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && hasLocation) {
                    serviceType = serviceType or ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                }
                if (serviceType == 0) {
                    serviceType = ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                }
            }

            return try {
                startForeground(NOTIFICATION_ID, notification, serviceType)
                true
            } catch (e: Exception) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && e is ForegroundServiceStartNotAllowedException) {
                    Log.w("MeshService", "startForeground not allowed in current app state", e)
                    return false
                }
                if (bootOnlyConnectedDevice) {
                    Log.w("MeshService", "Boot connectedDevice foreground start failed", e)
                    return false
                }
                Log.e("MeshService", "Failed to start foreground with types, falling back to dataSync", e)
                try {
                    startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
                    true
                } catch (e2: Exception) {
                    Log.e("MeshService", "Failed to start foreground service", e2)
                    false
                }
            }
        } else {
            return try {
                startForeground(NOTIFICATION_ID, notification)
                true
            } catch (e: Exception) {
                Log.e("MeshService", "Failed to start foreground service", e)
                false
            }
        }
    }

    companion object {
        private const val NOTIFICATION_ID = 1001
        private const val EXTRA_BOOT_ONLY_CONNECTED_DEVICE = "extra_boot_only_connected_device"

        fun startService(context: Context) {
            val intent = Intent(context, MeshService::class.java)
            try {
                context.startForegroundService(intent)
            } catch (e: Exception) {
                Log.e("MeshService", "Unable to start MeshService", e)
            }
        }

        fun startServiceFromBoot(context: Context) {
            val intent = Intent(context, MeshService::class.java).apply {
                putExtra(EXTRA_BOOT_ONLY_CONNECTED_DEVICE, true)
            }
            try {
                context.startForegroundService(intent)
            } catch (e: Exception) {
                Log.w("MeshService", "Unable to start MeshService from boot", e)
            }
        }

        fun stopService(context: Context) {
            val intent = Intent(context, MeshService::class.java)
            try {
                context.stopService(intent)
            } catch (e: Exception) {
                Log.e("MeshService", "Unable to stop MeshService", e)
            }
        }
    }
}
