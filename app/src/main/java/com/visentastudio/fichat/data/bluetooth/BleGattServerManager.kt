package com.visentastudio.fichat.data.bluetooth

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattServer
import android.bluetooth.BluetoothGattServerCallback
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.util.Log
import java.util.UUID

class BleGattServerManager(
    private val context: Context,
    private val onMessageReceived: (ByteArray, BluetoothDevice?) -> Unit
) {

    companion object {
        val FICHAT_SERVICE_UUID: UUID = UUID.fromString("0000FC01-0000-1000-8000-00805F9B34FB")
        val FICHAT_CHARACTERISTIC_UUID: UUID = UUID.fromString("0000FC02-0000-1000-8000-00805F9B34FB")
    }

    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val serverLock = Any()
    @Volatile
    private var gattServer: BluetoothGattServer? = null

    private val gattServerCallback = object : BluetoothGattServerCallback() {
        override fun onConnectionStateChange(device: BluetoothDevice?, status: Int, newState: Int) {
            val deviceAddress = device?.address ?: "Unknown"
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                Log.i("BleGattServerManager", "Device connected to GATT server: $deviceAddress")
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                Log.i("BleGattServerManager", "Device disconnected from GATT server: $deviceAddress")
            }
        }

        override fun onMtuChanged(device: BluetoothDevice?, mtu: Int) {
            Log.d("BleGattServerManager", "MTU changed to $mtu for ${device?.address}")
        }

        override fun onCharacteristicWriteRequest(
            device: BluetoothDevice?,
            requestId: Int,
            characteristic: BluetoothGattCharacteristic?,
            preparedWrite: Boolean,
            responseNeeded: Boolean,
            offset: Int,
            value: ByteArray?
        ) {
            if (characteristic?.uuid == FICHAT_CHARACTERISTIC_UUID && value != null && value.isNotEmpty()) {
                Log.d("BleGattServerManager", "Received GATT write packet: ${value.size} bytes from ${device?.address}")
                onMessageReceived(value, device)
            }

            if (responseNeeded && device != null) {
                try {
                    gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, value)
                } catch (e: SecurityException) {
                    Log.e("BleGattServerManager", "SecurityException sending GATT response", e)
                }
            }
        }
    }

    fun startServer(): Boolean {
        val manager = bluetoothManager ?: return false
        synchronized(serverLock) {
            // Reuse existing active GATT server to avoid leaking handles and stalling BT IPC.
            if (gattServer != null) {
                return true
            }
            return try {
                val server = manager.openGattServer(context, gattServerCallback) ?: return false
                val service = BluetoothGattService(FICHAT_SERVICE_UUID, BluetoothGattService.SERVICE_TYPE_PRIMARY)
                val characteristic = BluetoothGattCharacteristic(
                    FICHAT_CHARACTERISTIC_UUID,
                    BluetoothGattCharacteristic.PROPERTY_READ or
                        BluetoothGattCharacteristic.PROPERTY_WRITE or
                        BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE or
                        BluetoothGattCharacteristic.PROPERTY_NOTIFY,
                    BluetoothGattCharacteristic.PERMISSION_READ or BluetoothGattCharacteristic.PERMISSION_WRITE
                )
                service.addCharacteristic(characteristic)
                server.addService(service)
                gattServer = server
                Log.i("BleGattServerManager", "GATT Server started successfully")
                true
            } catch (e: SecurityException) {
                Log.e("BleGattServerManager", "SecurityException starting GATT server", e)
                false
            } catch (e: Exception) {
                Log.e("BleGattServerManager", "Error starting GATT server", e)
                false
            }
        }
    }

    fun stopServer() {
        val toClose: BluetoothGattServer?
        synchronized(serverLock) {
            toClose = gattServer
            gattServer = null
        }
        try {
            toClose?.close()
        } catch (e: Exception) {
            Log.e("BleGattServerManager", "Error stopping GATT server", e)
        }
    }
}
