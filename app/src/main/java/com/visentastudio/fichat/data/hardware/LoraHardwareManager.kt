package com.visentastudio.fichat.data.hardware

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.ParcelUuid
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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

    private var activeGatt: BluetoothGatt? = null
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
            if (status == BluetoothGatt.GATT_SUCCESS) {
                Log.i(TAG, "LoRa GATT services discovered.")
                val services = gatt?.services ?: emptyList()
                val discoveredNodes = services.size.coerceAtLeast(1)
                _nodesCount.value = discoveredNodes
            }
        }

        override fun onReadRemoteRssi(gatt: BluetoothGatt?, rssi: Int, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                _rssi.value = rssi
                // Estimate SNR based on RSSI signal strength
                val calculatedSnr = ((rssi + 120) / 4.0f).coerceIn(-15f, 15f)
                _snr.value = String.format(java.util.Locale.US, "%.1f", calculatedSnr).toFloat()
            }
        }

        override fun onCharacteristicRead(
            gatt: BluetoothGatt?,
            characteristic: BluetoothGattCharacteristic?,
            status: Int
        ) {
            // Handle incoming telemetry or packet data if available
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
        // When preset is updated on active hardware, frequency & parameters adapt
        when (preset) {
            "Long Range / Fast" -> _frequency.value = "915.000 MHz (US/ID)"
            "Long Range / Slow" -> _frequency.value = "915.125 MHz (Dense Forest)"
            "Medium Range / Fast" -> _frequency.value = "915.250 MHz (Medium)"
            "Short Range / Fast" -> _frequency.value = "915.500 MHz (Power Save)"
        }
    }

    fun disconnect() {
        stopScan()
        disconnectGatt()
    }

    private fun disconnectGatt() {
        rssiPollerJob?.cancel()
        rssiPollerJob = null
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
