package com.visentastudio.fichat.data.bluetooth

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat

class BluetoothScanner(private val context: Context) {

    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter
    private val bleScanner: BluetoothLeScanner? get() = bluetoothAdapter?.bluetoothLeScanner

    fun hasRequiredPermissions(): Boolean {
        val hasLoc = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED || 
                     ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_ADVERTISE) == PackageManager.PERMISSION_GRANTED &&
            hasLoc
        } else {
            hasLoc
        }
    }

    fun startBleScan(
        scanCallback: ScanCallback,
        batteryMode: String = "BALANCED",
        isPowerSaver: Boolean = false
    ): Boolean {
        if (!hasRequiredPermissions() || bluetoothAdapter?.isEnabled != true) {
            Log.w("BluetoothScanner", "Cannot start scan: permissions missing or Bluetooth disabled")
            return false
        }
        return try {
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
            val isSystemPowerSave = powerManager?.isPowerSaveMode == true
            val mode = when {
                isPowerSaver || isSystemPowerSave || batteryMode == "LOW_POWER" || batteryMode == "BACKGROUND" -> ScanSettings.SCAN_MODE_LOW_POWER
                batteryMode == "HIGH_PERFORMANCE" -> ScanSettings.SCAN_MODE_LOW_LATENCY
                else -> ScanSettings.SCAN_MODE_BALANCED
            }
            val settings = ScanSettings.Builder()
                .setScanMode(mode)
                .setReportDelay(0)
                .build()

            val filter = ScanFilter.Builder()
                .setServiceUuid(BluetoothAdvertiser.FICHAT_PARCEL_UUID)
                .build()

            bleScanner?.startScan(listOf(filter), settings, scanCallback)
            true
        } catch (e: SecurityException) {
            Log.e("BluetoothScanner", "SecurityException starting BLE scan", e)
            false
        } catch (e: Exception) {
            try {
                val mode = when {
                    isPowerSaver || batteryMode == "LOW_POWER" || batteryMode == "BACKGROUND" -> ScanSettings.SCAN_MODE_LOW_POWER
                    batteryMode == "HIGH_PERFORMANCE" -> ScanSettings.SCAN_MODE_LOW_LATENCY
                    else -> ScanSettings.SCAN_MODE_BALANCED
                }
                val settings = ScanSettings.Builder()
                    .setScanMode(mode)
                    .build()
                bleScanner?.startScan(emptyList<ScanFilter>(), settings, scanCallback)
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    fun startUnfilteredBleScan(scanCallback: ScanCallback): Boolean {
        if (!hasRequiredPermissions() || bluetoothAdapter?.isEnabled != true) {
            Log.w("BluetoothScanner", "Cannot start fallback scan: permissions missing or Bluetooth disabled")
            return false
        }
        return try {
            val settings = ScanSettings.Builder()
                .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                .build()
            bleScanner?.startScan(null, settings, scanCallback)
            true
        } catch (e: SecurityException) {
            Log.e("BluetoothScanner", "SecurityException starting fallback BLE scan", e)
            false
        } catch (e: Exception) {
            Log.e("BluetoothScanner", "Error starting fallback BLE scan", e)
            false
        }
    }

    fun stopBleScan(scanCallback: ScanCallback) {
        if (!hasRequiredPermissions() || bluetoothAdapter?.isEnabled != true) return
        try {
            bleScanner?.stopScan(scanCallback)
        } catch (e: SecurityException) {
            Log.e("BluetoothScanner", "SecurityException stopping BLE scan", e)
        } catch (e: Exception) {
            Log.e("BluetoothScanner", "Error stopping BLE scan", e)
        }
    }
}
