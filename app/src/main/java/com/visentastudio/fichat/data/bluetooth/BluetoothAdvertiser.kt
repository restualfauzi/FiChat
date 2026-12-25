package com.visentastudio.fichat.data.bluetooth

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.BluetoothLeAdvertiser
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.ParcelUuid
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.UUID

class BluetoothAdvertiser(private val context: Context) {

    companion object {
        val FICHAT_SERVICE_UUID: UUID = UUID.fromString("0000FC01-0000-1000-8000-00805F9B34FB")
        val FICHAT_PARCEL_UUID = ParcelUuid(FICHAT_SERVICE_UUID)
    }

    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter
    private val bleAdvertiser: BluetoothLeAdvertiser? get() = bluetoothAdapter?.bluetoothLeAdvertiser

    private val advertiserLock = Any()
    private val advertiserScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    @Volatile
    private var currentCallback: AdvertiseCallback? = null

    fun hasRequiredPermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_ADVERTISE) == PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun startAdvertising(
        payload: ByteArray = byteArrayOf(0x01),
        batteryMode: String = "BALANCED",
        transmitPower: String = "HIGH",
        isPowerSaver: Boolean = false
    ): Boolean {
        if (!hasRequiredPermissions() || bluetoothAdapter?.isEnabled != true) {
            Log.w("BluetoothAdvertiser", "Cannot start advertising: missing permissions or Bluetooth disabled")
            return false
        }

        if (batteryMode == "STEALTH") {
            stopAdvertising()
            return true
        }

        stopAdvertising()

        val mode = when {
            isPowerSaver || batteryMode == "LOW_POWER" || batteryMode == "BACKGROUND" -> AdvertiseSettings.ADVERTISE_MODE_LOW_POWER
            batteryMode == "HIGH_PERFORMANCE" -> AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY
            else -> AdvertiseSettings.ADVERTISE_MODE_BALANCED
        }
        val txPower = when {
            isPowerSaver -> AdvertiseSettings.ADVERTISE_TX_POWER_LOW
            transmitPower.equals("LOW", ignoreCase = true) -> AdvertiseSettings.ADVERTISE_TX_POWER_LOW
            transmitPower.equals("MEDIUM", ignoreCase = true) -> AdvertiseSettings.ADVERTISE_TX_POWER_MEDIUM
            transmitPower.equals("HIGH", ignoreCase = true) || transmitPower.equals("MAX", ignoreCase = true) -> AdvertiseSettings.ADVERTISE_TX_POWER_HIGH
            batteryMode == "HIGH_PERFORMANCE" -> AdvertiseSettings.ADVERTISE_TX_POWER_HIGH
            else -> AdvertiseSettings.ADVERTISE_TX_POWER_MEDIUM
        }

        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(mode)
            .setTxPowerLevel(txPower)
            .setConnectable(true)
            .build()

        // Set setIncludeDeviceName(false) in main AdvertiseData so payload + UUID fits within BLE 31-byte legacy advertising limit
        val data = AdvertiseData.Builder()
            .setIncludeDeviceName(false)
            .addServiceUuid(FICHAT_PARCEL_UUID)
            .addServiceData(FICHAT_PARCEL_UUID, payload)
            .build()

        val scanResponseData = AdvertiseData.Builder()
            .setIncludeDeviceName(true)
            .build()

        val callback = object : AdvertiseCallback() {
            @Volatile
            private var hasRetriedMinimalPayload = false

            override fun onStartSuccess(settingsInEffect: AdvertiseSettings?) {
                Log.i("BluetoothAdvertiser", "BLE Advertising started successfully")
            }

            override fun onStartFailure(errorCode: Int) {
                Log.e("BluetoothAdvertiser", "BLE Advertising failed with error code: $errorCode")
                // Retry fallback once off the main thread with minimal payload if DATA_TOO_LARGE
                if (errorCode == ADVERTISE_FAILED_DATA_TOO_LARGE && !hasRetriedMinimalPayload) {
                    hasRetriedMinimalPayload = true
                    val failedCallback = this
                    advertiserScope.launch {
                        if (!hasRequiredPermissions() || bluetoothAdapter?.isEnabled != true) return@launch
                        synchronized(advertiserLock) {
                            if (currentCallback !== failedCallback) return@launch
                            try {
                                val minimalData = AdvertiseData.Builder()
                                    .setIncludeDeviceName(false)
                                    .addServiceUuid(FICHAT_PARCEL_UUID)
                                    .build()
                                bleAdvertiser?.startAdvertising(settings, minimalData, failedCallback)
                            } catch (e: SecurityException) {
                                Log.e("BluetoothAdvertiser", "SecurityException retrying minimal BLE advertising", e)
                            } catch (e: Exception) {
                                Log.e("BluetoothAdvertiser", "Error retrying minimal BLE advertising", e)
                            }
                        }
                    }
                }
            }
        }

        return synchronized(advertiserLock) {
            try {
                bleAdvertiser?.startAdvertising(settings, data, scanResponseData, callback)
                currentCallback = callback
                true
            } catch (e: SecurityException) {
                Log.e("BluetoothAdvertiser", "SecurityException starting BLE advertising", e)
                false
            } catch (e: Exception) {
                try {
                    bleAdvertiser?.startAdvertising(settings, data, callback)
                    currentCallback = callback
                    true
                } catch (_: Exception) {
                    Log.e("BluetoothAdvertiser", "Error starting BLE advertising", e)
                    false
                }
            }
        }
    }

    fun stopAdvertising() {
        synchronized(advertiserLock) {
            val cb = currentCallback ?: return
            if (hasRequiredPermissions()) {
                try {
                    bleAdvertiser?.stopAdvertising(cb)
                } catch (e: Exception) {
                    Log.e("BluetoothAdvertiser", "Error stopping BLE advertising", e)
                }
            }
            currentCallback = null
        }
    }
}
