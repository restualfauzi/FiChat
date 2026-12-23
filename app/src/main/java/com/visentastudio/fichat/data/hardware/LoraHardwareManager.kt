package com.visentastudio.fichat.data.hardware

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothStatusCodes
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.Build
import android.os.ParcelUuid
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

@SuppressLint("MissingPermission")
class LoraHardwareManager(private val context: Context) {

    companion object {
        private const val TAG = "LoraHardwareManager"

        // Known LoRa & Meshtastic BLE Service UUIDs
        val MESHTASTIC_SERVICE_UUID: UUID = UUID.fromString("6ba12980-2450-4d40-a02b-a19280d29792")
        val LORA_UART_SERVICE_UUID: UUID = UUID.fromString("0000ffe0-0000-1000-8000-00805f9b34fb")
        val NORDIC_UART_SERVICE_UUID: UUID = UUID.fromString("6e400001-b5a3-f393-e0a9-e50e24dcca9e")

        // Known TX/RX Characteristic UUIDs
        val MESHTASTIC_TO_RADIO_UUID: UUID = UUID.fromString("f75c76d2-129e-4dad-a1dd-7866124401e7")
        val MESHTASTIC_FROM_RADIO_UUID: UUID = UUID.fromString("2c55e69e-4993-11ed-b878-0242ac120002")
        val MESHTASTIC_FROM_NUM_UUID: UUID = UUID.fromString("ed9da18c-a800-4f66-a670-aa7547e34453")
        val LORA_UART_CHAR_UUID: UUID = UUID.fromString("0000ffe1-0000-1000-8000-00805f9b34fb")
        val NORDIC_UART_TX_UUID: UUID = UUID.fromString("6e400002-b5a3-f393-e0a9-e50e24dcca9e")
        val NORDIC_UART_RX_UUID: UUID = UUID.fromString("6e400003-b5a3-f393-e0a9-e50e24dcca9e")
        val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    }

    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? get() = bluetoothManager?.adapter
    private val scope = CoroutineScope(Dispatchers.IO)

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _deviceName = MutableStateFlow("Searching for LoRa Module...")
    val deviceName: StateFlow<String> = _deviceName.asStateFlow()

    private val _frequency = MutableStateFlow("915.000 MHz (US/ID)")
    val frequency: StateFlow<String> = _frequency.asStateFlow()

    private val _preset = MutableStateFlow("Long Range / Fast")
    val preset: StateFlow<String> = _preset.asStateFlow()

    private val _rssi = MutableStateFlow(0)
    val rssi: StateFlow<Int> = _rssi.asStateFlow()

    private val _snr = MutableStateFlow(0.0f)
    val snr: StateFlow<Float> = _snr.asStateFlow()

    private val _nodesCount = MutableStateFlow(0)
    val nodesCount: StateFlow<Int> = _nodesCount.asStateFlow()

    private val _incomingPackets = MutableSharedFlow<ByteArray>(extraBufferCapacity = 32)
    val incomingPackets: SharedFlow<ByteArray> = _incomingPackets.asSharedFlow()

    private val _lastPacketSummary = MutableStateFlow("")
    val lastPacketSummary: StateFlow<String> = _lastPacketSummary.asStateFlow()

    private var activeGatt: BluetoothGatt? = null
    private var txCharacteristic: BluetoothGattCharacteristic? = null
    private var rxCharacteristic: BluetoothGattCharacteristic? = null
    private var isScanning = false
    private var rssiPollerJob: Job? = null

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult?) {
            result ?: return
            val device = result.device ?: return
            val name = device.name ?: result.scanRecord?.deviceName ?: ""

            val isLoraDevice = name.contains("Meshtastic", ignoreCase = true) ||
                    name.contains("T-Beam", ignoreCase = true) ||
                    name.contains("LilyGO", ignoreCase = true) ||
                    name.contains("RAK", ignoreCase = true) ||
                    name.contains("LoRa", ignoreCase = true) ||
                    name.contains("Heltec", ignoreCase = true)

            if (isLoraDevice) {
                Log.i(TAG, "Discovered LoRa BLE Hardware: $name (${device.address})")
                stopScan()
                connectToDevice(device, name)
            }
        }

        override fun onScanFailed(errorCode: Int) {
            Log.e(TAG, "LoRa BLE scan failed with code: $errorCode")
            _deviceName.value = "LoRa Radio Disconnected"
            _isConnected.value = false
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt?, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                Log.i(TAG, "Connected to LoRa GATT server.")
                activeGatt = gatt
                _isConnected.value = true
                gatt?.discoverServices()
                startRssiPoller()
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                Log.i(TAG, "Disconnected from LoRa GATT server.")
                disconnectGatt()
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt?, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS || gatt == null) {
                Log.w(TAG, "LoRa GATT service discovery failed with status=$status")
                return
            }

            Log.i(TAG, "LoRa GATT services discovered.")
            val services = gatt.services ?: emptyList()
            _nodesCount.value = services.size.coerceAtLeast(1)

            // Resolve known Meshtastic / Nordic UART / HM-10 LoRa characteristics first
            val meshtasticService = gatt.getService(MESHTASTIC_SERVICE_UUID)
            val nordicService = gatt.getService(NORDIC_UART_SERVICE_UUID)
            val hm10Service = gatt.getService(LORA_UART_SERVICE_UUID)

            when {
                meshtasticService != null -> {
                    txCharacteristic = meshtasticService.getCharacteristic(MESHTASTIC_TO_RADIO_UUID)
                    rxCharacteristic = meshtasticService.getCharacteristic(MESHTASTIC_FROM_RADIO_UUID)
                        ?: meshtasticService.getCharacteristic(MESHTASTIC_FROM_NUM_UUID)
                    Log.i(TAG, "Bound Meshtastic GATT characteristics (tx=${txCharacteristic != null}, rx=${rxCharacteristic != null})")
                }
                nordicService != null -> {
                    txCharacteristic = nordicService.getCharacteristic(NORDIC_UART_TX_UUID)
                    rxCharacteristic = nordicService.getCharacteristic(NORDIC_UART_RX_UUID)
                    Log.i(TAG, "Bound Nordic UART GATT characteristics (tx=${txCharacteristic != null}, rx=${rxCharacteristic != null})")
                }
                hm10Service != null -> {
                    val uartChar = hm10Service.getCharacteristic(LORA_UART_CHAR_UUID)
                    txCharacteristic = uartChar
                    rxCharacteristic = uartChar
                    Log.i(TAG, "Bound HM-10 LoRa UART characteristic (bound=${uartChar != null})")
                }
            }

            // Fallback: discover any writable/notifiable characteristic from available services
            if (txCharacteristic == null || rxCharacteristic == null) {
                for (service in services) {
                    for (characteristic in service.characteristics) {
                        val props = characteristic.properties
                        if (txCharacteristic == null &&
                            ((props and BluetoothGattCharacteristic.PROPERTY_WRITE) != 0 ||
                                (props and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0)
                        ) {
                            txCharacteristic = characteristic
                        }
                        if (rxCharacteristic == null &&
                            ((props and BluetoothGattCharacteristic.PROPERTY_NOTIFY) != 0 ||
                                (props and BluetoothGattCharacteristic.PROPERTY_INDICATE) != 0)
                        ) {
                            rxCharacteristic = characteristic
                        }
                    }
                }
            }

            rxCharacteristic?.let { enableNotifications(gatt, it) }
        }

        override fun onReadRemoteRssi(gatt: BluetoothGatt?, rssi: Int, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                _rssi.value = rssi
                // Estimate SNR based on RSSI signal strength
                val calculatedSnr = ((rssi + 120) / 4.0f).coerceIn(-15f, 15f)
                _snr.value = String.format(java.util.Locale.US, "%.1f", calculatedSnr).toFloat()
            }
        }

        @Deprecated("Deprecated in Android API 33")
        override fun onCharacteristicRead(
            gatt: BluetoothGatt?,
            characteristic: BluetoothGattCharacteristic?,
            status: Int
        ) {
            if (status == BluetoothGatt.GATT_SUCCESS && characteristic != null) {
                @Suppress("DEPRECATION")
                val data = characteristic.value
                if (data != null && data.isNotEmpty()) {
                    handleIncomingBytes(data)
                }
            }
        }

        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
            status: Int
        ) {
            if (status == BluetoothGatt.GATT_SUCCESS && value.isNotEmpty()) {
                handleIncomingBytes(value)
            }
        }

        @Deprecated("Deprecated in Android API 33")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt?,
            characteristic: BluetoothGattCharacteristic?
        ) {
            if (characteristic != null) {
                @Suppress("DEPRECATION")
                val data = characteristic.value
                if (data != null && data.isNotEmpty()) {
                    handleIncomingBytes(data)
                }
            }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            if (value.isNotEmpty()) {
                handleIncomingBytes(value)
            }
        }
    }

    private fun enableNotifications(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
        try {
            val enabled = gatt.setCharacteristicNotification(characteristic, true)
            if (!enabled) {
                Log.w(TAG, "setCharacteristicNotification returned false for ${characteristic.uuid}")
                return
            }
            val descriptor = characteristic.getDescriptor(CCCD_UUID) ?: return
            val value = if ((characteristic.properties and BluetoothGattCharacteristic.PROPERTY_INDICATE) != 0 &&
                (characteristic.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY) == 0
            ) {
                BluetoothGattDescriptor.ENABLE_INDICATION_VALUE
            } else {
                BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                gatt.writeDescriptor(descriptor, value)
            } else {
                @Suppress("DEPRECATION")
                descriptor.value = value
                @Suppress("DEPRECATION")
                gatt.writeDescriptor(descriptor)
            }
            Log.i(TAG, "Enabled notifications on LoRa RX characteristic ${characteristic.uuid}")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to enable LoRa RX notifications", e)
        }
    }

    private fun handleIncomingBytes(data: ByteArray) {
        _incomingPackets.tryEmit(data)
        val ascii = runCatching { String(data, Charsets.UTF_8).trim() }.getOrDefault("")
        _lastPacketSummary.value = if (ascii.isNotEmpty() && ascii.all { it.code in 32..126 }) {
            ascii
        } else {
            data.joinToString(" ") { "%02X".format(it) }
        }
        Log.d(TAG, "Received LoRa packet (${data.size} bytes): ${_lastPacketSummary.value}")
    }

    fun sendPacket(payload: ByteArray): Boolean {
        val gatt = activeGatt ?: return false
        val char = txCharacteristic ?: return false
        if (!_isConnected.value || payload.isEmpty()) return false

        val writeType = if ((char.properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0) {
            BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
        } else {
            BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
        }

        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                gatt.writeCharacteristic(char, payload, writeType) == BluetoothStatusCodes.SUCCESS
            } else {
                char.writeType = writeType
                @Suppress("DEPRECATION")
                char.value = payload
                @Suppress("DEPRECATION")
                gatt.writeCharacteristic(char)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to write LoRa packet", e)
            false
        }
    }

    fun toggleConnection() {
        if (_isConnected.value || isScanning) {
            disconnect()
        } else {
            startScanAndConnect()
        }
    }

    fun startScanAndConnect() {
        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            _deviceName.value = "Bluetooth Disabled"
            _isConnected.value = false
            return
        }

        if (isScanning) return
        isScanning = true
        _deviceName.value = "Scanning for LoRa Transceiver..."

        try {
            val scanner = adapter.bluetoothLeScanner
            val settings = ScanSettings.Builder()
                .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                .build()

            val filters = listOf(
                ScanFilter.Builder().setServiceUuid(ParcelUuid(MESHTASTIC_SERVICE_UUID)).build(),
                ScanFilter.Builder().setServiceUuid(ParcelUuid(LORA_UART_SERVICE_UUID)).build(),
                ScanFilter.Builder().setServiceUuid(ParcelUuid(NORDIC_UART_SERVICE_UUID)).build()
            )

            scanner?.startScan(filters, settings, scanCallback)

            // Fallback wildcard scan if filtered scan finds nothing in 4 seconds
            scope.launch {
                delay(4000)
                if (isScanning && !_isConnected.value) {
                    try {
                        scanner?.stopScan(scanCallback)
                        scanner?.startScan(null, settings, scanCallback)
                        delay(6000)
                        if (isScanning && !_isConnected.value) {
                            stopScan()
                            _deviceName.value = "No LoRa Transceiver Found"
                            _isConnected.value = false
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Error during wildcard scan fallback", e)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error starting LoRa BLE scan", e)
            isScanning = false
            _deviceName.value = "Scan Error"
            _isConnected.value = false
        }
    }

    private fun connectToDevice(device: BluetoothDevice, name: String) {
        _deviceName.value = name.ifBlank { "LoRa Node ${device.address.takeLast(5)}" }
        try {
            device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to connect GATT to LoRa device", e)
            _isConnected.value = false
        }
    }

    private fun stopScan() {
        if (!isScanning) return
        isScanning = false
        try {
            bluetoothAdapter?.bluetoothLeScanner?.stopScan(scanCallback)
        } catch (_: Exception) {}
    }

    private fun startRssiPoller() {
        rssiPollerJob?.cancel()
        rssiPollerJob = scope.launch {
            while (isActive && _isConnected.value) {
                try {
                    activeGatt?.readRemoteRssi()
                } catch (_: Exception) {}
                delay(3000)
            }
        }
    }

    fun updateModemPreset(preset: String) {
        _preset.value = preset
        val presetCommand = when (preset) {
            "Long Range / Fast" -> {
                _frequency.value = "915.000 MHz (US/ID)"
                "CFG:PRESET=LONG_FAST,FREQ=915.000\n"
            }
            "Long Range / Slow" -> {
                _frequency.value = "915.125 MHz (Dense Forest)"
                "CFG:PRESET=LONG_SLOW,FREQ=915.125\n"
            }
            "Medium Range / Fast" -> {
                _frequency.value = "915.250 MHz (Medium)"
                "CFG:PRESET=MED_FAST,FREQ=915.250\n"
            }
            "Short Range / Fast" -> {
                _frequency.value = "915.500 MHz (Power Save)"
                "CFG:PRESET=SHORT_FAST,FREQ=915.500\n"
            }
            else -> null
        }

        if (presetCommand != null && _isConnected.value && txCharacteristic != null) {
            val sent = sendPacket(presetCommand.toByteArray(Charsets.UTF_8))
            Log.i(TAG, "Sent LoRa modem preset command (sent=$sent): ${presetCommand.trim()}")
        }
    }

    fun disconnect() {
        stopScan()
        disconnectGatt()
    }

    private fun disconnectGatt() {
        rssiPollerJob?.cancel()
        rssiPollerJob = null
        txCharacteristic = null
        rxCharacteristic = null
        try {
            activeGatt?.disconnect()
            activeGatt?.close()
        } catch (_: Exception) {}
        activeGatt = null
        _isConnected.value = false
        _deviceName.value = "LoRa Radio Disconnected"
        _rssi.value = 0
        _snr.value = 0.0f
        _nodesCount.value = 0
    }
}
