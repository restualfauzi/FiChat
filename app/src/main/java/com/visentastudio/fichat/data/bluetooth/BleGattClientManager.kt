package com.visentastudio.fichat.data.bluetooth

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.os.Build
import android.util.Log
import java.util.concurrent.ConcurrentHashMap

class BleGattClientManager(private val context: Context) {

    private val connectedGatts = ConcurrentHashMap<String, BluetoothGatt>()

    fun connectToDevice(device: BluetoothDevice) {
        val address = device.address ?: return
        if (connectedGatts.containsKey(address)) return

        try {
            val callback = object : BluetoothGattCallback() {
                override fun onConnectionStateChange(gatt: BluetoothGatt?, status: Int, newState: Int) {
                    if (newState == BluetoothProfile.STATE_CONNECTED && gatt != null) {
                        Log.i("BleGattClientManager", "GATT Client connected to $address")
                        try {
                            gatt.discoverServices()
                        } catch (e: SecurityException) {
                            Log.e("BleGattClientManager", "SecurityException discovering services", e)
                        }
                    } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                        Log.i("BleGattClientManager", "GATT Client disconnected from $address")
                        connectedGatts.remove(address)
                        try {
                            gatt?.close()
                        } catch (_: Exception) {}
                    }
                }

                override fun onServicesDiscovered(gatt: BluetoothGatt?, status: Int) {
                    if (status == BluetoothGatt.GATT_SUCCESS && gatt != null) {
                        Log.i("BleGattClientManager", "GATT Services discovered on $address")
                        try {
                            gatt.requestMtu(512)
                        } catch (_: SecurityException) {}
                    }
                }

                override fun onMtuChanged(gatt: BluetoothGatt?, mtu: Int, status: Int) {
                    if (status == BluetoothGatt.GATT_SUCCESS) {
                        Log.i("BleGattClientManager", "MTU changed to $mtu for $address")
                    }
                }
            }

            val gatt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                device.connectGatt(context, false, callback, BluetoothDevice.TRANSPORT_LE)
            } else {
                device.connectGatt(context, false, callback)
            }
            if (gatt != null) {
                connectedGatts[address] = gatt
            }
        } catch (e: SecurityException) {
            Log.e("BleGattClientManager", "SecurityException connecting GATT client", e)
        } catch (e: Exception) {
            Log.e("BleGattClientManager", "Error connecting GATT client", e)
        }
    }

    fun broadcastPacket(payload: ByteArray) {
        connectedGatts.forEach { (address, gatt) ->
            try {
                val service = gatt.getService(BleGattServerManager.FICHAT_SERVICE_UUID)
                val characteristic = service?.getCharacteristic(BleGattServerManager.FICHAT_CHARACTERISTIC_UUID)
                if (characteristic != null) {
                    if (payload.size <= 400) {
                        writeSingleGattPacket(gatt, characteristic, payload)
                    } else {
                        sendFragmentedGattPayload(gatt, characteristic, payload)
                    }
                    Log.d("BleGattClientManager", "Sent ${payload.size} bytes over GATT to $address")
                }
            } catch (e: SecurityException) {
                Log.e("BleGattClientManager", "SecurityException writing GATT characteristic to $address", e)
            } catch (e: Exception) {
                Log.e("BleGattClientManager", "Error writing GATT characteristic to $address", e)
            }
        }
    }

    private fun writeSingleGattPacket(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, payload: ByteArray) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                gatt.writeCharacteristic(
                    characteristic,
                    payload,
                    BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
                )
            } else {
                @Suppress("DEPRECATION")
                characteristic.value = payload
                @Suppress("DEPRECATION")
                characteristic.writeType = BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
                @Suppress("DEPRECATION")
                gatt.writeCharacteristic(characteristic)
            }
        } catch (_: SecurityException) {
        } catch (e: Exception) {
            Log.e("BleGattClientManager", "Error writing single GATT packet", e)
        }
    }

    private fun sendFragmentedGattPayload(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, payload: ByteArray) {
        val transferId = java.util.UUID.randomUUID().toString().take(6)
        val chunkSize = 380
        val totalChunks = (payload.size + chunkSize - 1) / chunkSize

        for (i in 0 until totalChunks) {
            val start = i * chunkSize
            val end = minOf(start + chunkSize, payload.size)
            val chunkBytes = payload.copyOfRange(start, end)
            val base64Chunk = android.util.Base64.encodeToString(chunkBytes, android.util.Base64.NO_WRAP)
            val fragStr = "FRAG:$transferId:$i:$totalChunks:$base64Chunk"
            val fragBytes = fragStr.toByteArray(Charsets.UTF_8)
            writeSingleGattPacket(gatt, characteristic, fragBytes)
        }
    }

    fun disconnectAll() {
        connectedGatts.forEach { (_, gatt) ->
            try {
                gatt.disconnect()
                gatt.close()
            } catch (_: SecurityException) {
            } catch (_: Exception) {}
        }
        connectedGatts.clear()
    }
}
