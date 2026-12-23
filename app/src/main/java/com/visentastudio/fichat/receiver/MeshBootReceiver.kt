package com.visentastudio.fichat.receiver

import android.Manifest
import android.app.ForegroundServiceStartNotAllowedException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.visentastudio.fichat.service.MeshService

class MeshBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if ((action == Intent.ACTION_BOOT_COMPLETED) ||
            (action == Intent.ACTION_MY_PACKAGE_REPLACED) ||
            (action == "android.intent.action.QUICKBOOT_POWERON")
        ) {
            Log.d("MeshBootReceiver", "Boot or package replaced received: $action")
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val hasNotifPermission = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!hasNotifPermission) {
                        Log.w("MeshBootReceiver", "POST_NOTIFICATIONS not granted, skipping MeshService start on boot")
                        return
                    }
                }
                // Android 14/15/16 prohibit starting location or dataSync FGS from BOOT_COMPLETED.
                // Only resume in connectedDevice mode if BLUETOOTH_CONNECT is already granted.
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val hasBluetoothConnect = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.BLUETOOTH_CONNECT
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!hasBluetoothConnect) {
                        Log.w("MeshBootReceiver", "BLUETOOTH_CONNECT not granted, deferring MeshService until app launch")
                        return
                    }
                }
                MeshService.startServiceFromBoot(context)
            } catch (e: Exception) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && e is ForegroundServiceStartNotAllowedException) {
                    Log.w("MeshBootReceiver", "Foreground service start disallowed on boot, will start on app open", e)
                } else {
                    Log.e("MeshBootReceiver", "Failed to start MeshService on boot", e)
                }
            }
        }
    }
}
