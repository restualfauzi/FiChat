package com.visentastudio.fichat.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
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
                        android.Manifest.permission.POST_NOTIFICATIONS
                    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                    if (!hasNotifPermission) {
                        Log.w("MeshBootReceiver", "POST_NOTIFICATIONS permission not granted, skipping MeshService start on boot")
                        return
                    }
                }
                MeshService.startService(context)
            } catch (e: Exception) {
                Log.e("MeshBootReceiver", "Failed to start MeshService on boot", e)
            }
        }
    }
}
