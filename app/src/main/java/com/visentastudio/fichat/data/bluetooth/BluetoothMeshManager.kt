package com.visentastudio.fichat.data.bluetooth

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.util.Base64
import android.util.Log
import com.visentastudio.fichat.domain.model.MeshDevice
import com.visentastudio.fichat.domain.model.MeshMessage
import com.visentastudio.fichat.domain.model.MeshStatus
import com.visentastudio.fichat.domain.model.MessageType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.pow
import kotlin.math.round

class BluetoothMeshManager(private val context: Context) {

    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private val scanner = BluetoothScanner(context)
    private val advertiser = BluetoothAdvertiser(context)
    private val gattClientManager = BleGattClientManager(context)
    private val router = MeshMessageRouter()
    
    var localDeviceId: String = ""
    var batteryMode: String = "BALANCED"

    private val reassemblyMap = ConcurrentHashMap<String, ConcurrentHashMap<Int, ByteArray>>()

    private val gattServerManager = BleGattServerManager(context) { bytes, remoteDevice ->
        processIncomingBytes(bytes, remoteDevice)
    }

    private fun processIncomingBytes(bytes: ByteArray, remoteDevice: BluetoothDevice?) {
        val str = String(bytes, Charsets.UTF_8)
        if (str.startsWith("FRAG:")) {
            handleFragmentPacket(str, remoteDevice)
            return
        }

        var incomingSenderId: String? = null
        var incomingSenderName: String? = null

        val incomingMsg = deserializeMessage(bytes)
        if (incomingMsg != null) {
            incomingSenderId = incomingMsg.senderId
            incomingSenderName = incomingMsg.senderName

            router.processIncomingMessage(
                message = incomingMsg,
                myDeviceId = localDeviceId,
                onLocalDelivery = { msg ->
                    scope.launch {
                        if (msg.type == MessageType.WALKIE_TALKIE || msg.content.startsWith("PTT_FRAME:")) {
                            _pttAudioFlow.emit(msg)
                        } else {
                            _incomingMessages.emit(msg)
                        }
                    }
                },
                onForwardMessage = { msg ->
                    broadcastMessageOverBle(msg)
                }
            )
        }

        if (remoteDevice != null) {
            val address = remoteDevice.address
            if (address != null) {
                val rawName = try {
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                        remoteDevice.name ?: remoteDevice.alias
                    } else {
                        remoteDevice.name
                    }
                } catch (_: SecurityException) { null }
                val deviceName = incomingSenderName ?: if (!rawName.isNullOrBlank()) rawName else "FiChat Node ${address.takeLast(4)}"
                val deviceId = incomingSenderId ?: address

                registerOrUpdateDiscoveredDevice(
                    deviceId = deviceId,
                    deviceName = deviceName,
                    rssi = -50,
                    distanceKm = 0.01
                )
                gattClientManager.connectToDevice(remoteDevice)
            }
        }
    }

    private fun handleFragmentPacket(fragStr: String, remoteDevice: BluetoothDevice?) {
        try {
            val parts = fragStr.removePrefix("FRAG:").split(":", limit = 4)
            if (parts.size == 4) {
                val transferId = parts[0]
                val seq = parts[1].toInt()
                val total = parts[2].toInt()
                val chunkBytes = Base64.decode(parts[3], Base64.NO_WRAP)

                val chunksForTransfer = reassemblyMap.getOrPut(transferId) { ConcurrentHashMap() }
                chunksForTransfer[seq] = chunkBytes

                if (chunksForTransfer.size == total) {
                    val fullPayloadStream = java.io.ByteArrayOutputStream()
                    for (i in 0 until total) {
                        val part = chunksForTransfer[i] ?: return
                        fullPayloadStream.write(part)
                    }
                    reassemblyMap.remove(transferId)

                    val fullBytes = fullPayloadStream.toByteArray()
                    processIncomingBytes(fullBytes, remoteDevice)
                }
            }
        } catch (e: Exception) {
            Log.e("BluetoothMeshManager", "Error reassembling BLE fragment", e)
        }
    }

    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter

    private val _meshStatus = MutableStateFlow(MeshStatus.SEARCHING)
    val meshStatus: StateFlow<MeshStatus> = _meshStatus.asStateFlow()

    private val _connectedDevices = MutableStateFlow<List<MeshDevice>>(emptyList())
    val connectedDevices: StateFlow<List<MeshDevice>> = _connectedDevices.asStateFlow()

    private val _incomingMessages = MutableSharedFlow<MeshMessage>()
    val incomingMessages: SharedFlow<MeshMessage> = _incomingMessages.asSharedFlow()

    private val _pttAudioFlow = MutableSharedFlow<MeshMessage>(extraBufferCapacity = 64)
    val pttAudioFlow: SharedFlow<MeshMessage> = _pttAudioFlow.asSharedFlow()

    // Keyed by Unique Node ID / Name to prevent MAC address cloning
    private val discoveredDevicesMap = ConcurrentHashMap<String, MeshDevice>()
    private var isScanning = false
    private var activeAdvertiseJob: Job? = null
    private var stalePrunerJob: Job? = null

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult?) {
            result?.let { scanResult ->
                val device = scanResult.device ?: return
                val deviceAddress = device.address ?: return

                val scanRecord = scanResult.scanRecord
                val serviceUuids = scanRecord?.serviceUuids
                val serviceData = scanRecord?.getServiceData(BluetoothAdvertiser.FICHAT_PARCEL_UUID)

                // Filter: Only accept devices with FiChat Service UUID or Service Data
                val hasFiChatUuid = serviceUuids?.any { it == BluetoothAdvertiser.FICHAT_PARCEL_UUID } == true
                val hasServiceData = serviceData != null && serviceData.isNotEmpty()

                var identitySenderId: String? = null
                var identitySenderName: String? = null
                var incomingMsg: MeshMessage? = null

                if (serviceData != null && serviceData.isNotEmpty()) {
                    val str = String(serviceData, Charsets.UTF_8)
                    if (str.startsWith("ID|")) {
                        val parts = str.split("|")
                        if (parts.size >= 3) {
                            identitySenderId = parts[1]
                            identitySenderName = parts[2]
                        }
                    } else {
                        incomingMsg = deserializeMessage(serviceData)
                        if (incomingMsg != null) {
                            identitySenderId = incomingMsg.senderId
                            identitySenderName = incomingMsg.senderName
                            router.processIncomingMessage(
                                message = incomingMsg,
                                myDeviceId = localDeviceId,
                                onLocalDelivery = { msg ->
                                    scope.launch {
                                        if (msg.type == MessageType.WALKIE_TALKIE || msg.content.startsWith("PTT_FRAME:")) {
                                            _pttAudioFlow.emit(msg)
                                        } else {
                                            _incomingMessages.emit(msg)
                                        }
                                    }
                                },
                                onForwardMessage = { msg ->
                                    broadcastMessageOverBle(msg)
                                }
                            )
                        }
                    }
                }

                val rawName = try {
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                        device.name ?: device.alias
                    } else {
                        device.name
                    }
                } catch (_: SecurityException) {
                    null
                }

                // If not a FiChat device and no service data/UUID, ignore to avoid empty/clone devices
                if (!hasFiChatUuid && !hasServiceData && rawName.isNullOrBlank()) {
                    return
                }

                val nodeName = identitySenderName ?: if (!rawName.isNullOrBlank()) rawName else "FiChat Node ${deviceAddress.takeLast(4)}"
                val nodeId = identitySenderId ?: nodeName

                val rssi = scanResult.rssi
                val distanceKm = calculateDistanceKm(rssi)

                registerOrUpdateDiscoveredDevice(
                    deviceId = nodeId,
                    deviceName = nodeName,
                    rssi = rssi,
                    distanceKm = distanceKm
                )

                // Connect GATT Client to device for full packet data transport
                gattClientManager.connectToDevice(device)
            }
        }

        override fun onBatchScanResults(results: MutableList<ScanResult>?) {
            results?.forEach { result ->
                onScanResult(ScanSettings.CALLBACK_TYPE_ALL_MATCHES, result)
            }
        }

        override fun onScanFailed(errorCode: Int) {
            Log.e("BluetoothMeshManager", "BLE Scan failed with error code: $errorCode")
            // Attempt fallback scan without strict filter if hardware filter failed
            try {
                scanner.stopBleScan(this)
                val settings = ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build()
                (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter?.bluetoothLeScanner?.startScan(null, settings, this)
            } catch (_: Exception) {}
            if (discoveredDevicesMap.isEmpty()) {
                _meshStatus.value = MeshStatus.SEARCHING
            }
        }
    }

    init {
        startMeshService()
    }

    fun startMeshService() {
        if (!hasPermissions() || !isBluetoothEnabled()) {
            _meshStatus.value = MeshStatus.DISCONNECTED
            _connectedDevices.value = emptyList()
            return
        }

        if (isScanning) {
            stopScanInternal()
        }

        // Start GATT Server
        gattServerManager.startServer()

        _meshStatus.value = MeshStatus.SEARCHING
        val scanSuccess = scanner.startBleScan(scanCallback, batteryMode)
        if (scanSuccess) {
            isScanning = true
        } else {
            _meshStatus.value = MeshStatus.DISCONNECTED
        }

        // Start BLE Advertising
        if (currentSelfIdentityPayload != null) {
            advertiser.startAdvertising(currentSelfIdentityPayload!!, batteryMode)
        } else {
            advertiser.startAdvertising(byteArrayOf(0x01), batteryMode)
        }

        // Start periodic stale device pruner
        startStalePrunerJob()
    }

    fun stopMeshService() {
        stopScanInternal()
        gattServerManager.stopServer()
        gattClientManager.disconnectAll()
        advertiser.stopAdvertising()
        activeAdvertiseJob?.cancel()
        stalePrunerJob?.cancel()
        _meshStatus.value = MeshStatus.DISCONNECTED
        _connectedDevices.value = emptyList()
        discoveredDevicesMap.clear()
    }

    private fun registerOrUpdateDiscoveredDevice(
        deviceId: String,
        deviceName: String,
        rssi: Int,
        distanceKm: Double
    ) {
        val now = System.currentTimeMillis()

        // Match existing entry by exact deviceId OR short ID prefix
        val existingKey = discoveredDevicesMap.keys.find { k ->
            k == deviceId ||
            (k.length >= 8 && deviceId.length >= 8 && (k.startsWith(deviceId) || deviceId.startsWith(k)))
        }

        // Canonical ID: Always prefer the longer/full UUID over short ID prefix
        val canonicalId = if (existingKey != null && existingKey.length > deviceId.length) {
            existingKey
        } else {
            deviceId
        }

        val existing = discoveredDevicesMap[existingKey ?: canonicalId]

        val validNewName = deviceName.trim().takeIf { it.isNotBlank() && !it.startsWith("FiChat Node") }
        val hasNameChanged = existing != null && validNewName != null && existing.name != validNewName

        // Skip frequent state updates if RSSI variation is minimal and device was seen recently (< 1.5s) AND name didn't change
        if (existing != null && !hasNameChanged && Math.abs(existing.rssi - rssi) < 5 && (now - existing.lastSeen) < 1500) {
            discoveredDevicesMap[canonicalId] = existing.copy(lastSeen = now)
            return
        }

        val updatedName = validNewName
            ?: existing?.name?.takeIf { it.isNotBlank() && !it.startsWith("FiChat Node") }
            ?: deviceName.ifBlank { "FiChat Node ${canonicalId.takeLast(4)}" }

        val updatedDevice = MeshDevice(
            id = canonicalId,
            name = updatedName,
            rssi = rssi,
            distanceKm = distanceKm,
            isConnected = true,
            lastSeen = now
        )

        // If canonicalId changed from short ID to full ID, remove the old short ID key
        if (existingKey != null && existingKey != canonicalId) {
            discoveredDevicesMap.remove(existingKey)
        }

        discoveredDevicesMap[canonicalId] = updatedDevice
        scheduleDevicesStateUpdate()
    }

    private fun startStalePrunerJob() {
        stalePrunerJob?.cancel()
        stalePrunerJob = scope.launch {
            while (true) {
                delay(5000) // Check every 5 seconds
                val now = System.currentTimeMillis()
                var hasChanged = false

                val iterator = discoveredDevicesMap.entries.iterator()
                while (iterator.hasNext()) {
                    val entry = iterator.next()
                    // If device hasn't been seen for more than 45 seconds, prune it (prevents false drops when BLE scan pauses)
                    if (now - entry.value.lastSeen > 45000) {
                        iterator.remove()
                        hasChanged = true
                    }
                }

                if (hasChanged) {
                    updateDevicesState()
                }
            }
        }
    }

    private fun stopScanInternal() {
        if (isScanning) {
            scanner.stopBleScan(scanCallback)
            isScanning = false
        }
    }

    fun isBluetoothEnabled(): Boolean {
        return bluetoothAdapter?.isEnabled == true
    }

    fun hasPermissions(): Boolean {
        return scanner.hasRequiredPermissions() && advertiser.hasRequiredPermissions()
    }

    fun sendMessage(message: MeshMessage) {
        router.markMessageAsSeen(message.id)
        scope.launch {
            _incomingMessages.emit(message)
        }
        broadcastMessageOverBle(message)
    }

    fun sendPttAudioFrame(message: MeshMessage) {
        router.markMessageAsSeen(message.id)
        scope.launch {
            try {
                val payload = serializeMessage(message)
                gattClientManager.broadcastPacket(payload)
                _pttAudioFlow.emit(message)
            } catch (e: Exception) {
                Log.e("BluetoothMeshManager", "Error broadcasting PTT frame", e)
            }
        }
    }

    private var currentSelfIdentityPayload: ByteArray? = null

    fun updateSelfIdentity(userId: String, userName: String) {
        if (userId.isBlank()) return
        val cleanName = userName.trim().ifBlank { "User_${userId.takeLast(4)}" }

        // Short ID (8 chars) + Name (max 10 chars) to fit in BLE 24-byte payload limit
        val shortId = userId.take(8)
        val shortName = cleanName.take(10)
        val payloadStr = "ID|$shortId|$shortName"
        currentSelfIdentityPayload = payloadStr.toByteArray(Charsets.UTF_8)

        advertiser.startAdvertising(currentSelfIdentityPayload!!, batteryMode)

        // Broadcast full NAME_UPDATE message over BLE Mesh so all connected nodes get the new name immediately
        val nameUpdateMsg = MeshMessage(
            id = UUID.randomUUID().toString(),
            senderId = userId,
            senderName = cleanName,
            content = "NAME_UPDATE:$cleanName",
            timestamp = System.currentTimeMillis(),
            type = MessageType.SYSTEM
        )
        broadcastMessageOverBle(nameUpdateMsg)
    }

    private fun broadcastMessageOverBle(message: MeshMessage) {
        activeAdvertiseJob?.cancel()
        activeAdvertiseJob = scope.launch {
            try {
                val payload = serializeMessage(message)
                gattClientManager.broadcastPacket(payload)

                val beaconData = payload.take(24).toByteArray()
                advertiser.startAdvertising(beaconData, batteryMode)
                delay(3000)
                if (currentSelfIdentityPayload != null) {
                    advertiser.startAdvertising(currentSelfIdentityPayload!!, batteryMode)
                } else {
                    advertiser.startAdvertising(byteArrayOf(0x01), batteryMode)
                }
            } catch (e: Exception) {
                Log.e("BluetoothMeshManager", "Error broadcasting BLE message", e)
            }
        }
    }

    private fun serializeMessage(message: MeshMessage): ByteArray {
        val json = JSONObject().apply {
            put("id", message.id)
            put("sid", message.senderId)
            put("sname", message.senderName)
            put("cnt", message.content)
            put("ts", message.timestamp)
            put("type", message.type.name)
            put("ttl", message.ttl)
            if (message.hopCount > 0) put("hop", message.hopCount)
            if (message.isCloud) put("c", true)
            if (!message.recipientId.isNullOrBlank()) put("rec", message.recipientId)
            if (!message.replyToId.isNullOrBlank()) put("rid", message.replyToId)
            if (!message.replyToSenderName.isNullOrBlank()) put("rsname", message.replyToSenderName)
            if (!message.replyToContent.isNullOrBlank()) put("rcnt", message.replyToContent)
            if (!message.senderPhotoUrl.isNullOrBlank()) put("sphoto", message.senderPhotoUrl)
            if (message.isSelfDestruct) put("sd", true)
        }.toString()
        return json.toByteArray(Charsets.UTF_8)
    }

    private fun deserializeMessage(bytes: ByteArray): MeshMessage? {
        return try {
            val str = String(bytes, Charsets.UTF_8)
            val json = JSONObject(str)
            val typeName = json.optString("type", "TEXT")
            val messageType = try { MessageType.valueOf(typeName) } catch (_: Exception) { MessageType.TEXT }
            MeshMessage(
                id = json.getString("id"),
                senderId = json.getString("sid"),
                senderName = json.getString("sname"),
                content = json.getString("cnt"),
                timestamp = json.getLong("ts"),
                type = messageType,
                ttl = json.optInt("ttl", 3),
                hopCount = json.optInt("hop", 0),
                isCloud = json.optBoolean("c", false),
                recipientId = json.optString("rec").ifBlank { null },
                replyToId = json.optString("rid").ifBlank { null },
                replyToSenderName = json.optString("rsname").ifBlank { null },
                replyToContent = json.optString("rcnt").ifBlank { null },
                senderPhotoUrl = json.optString("sphoto").ifBlank { null },
                isSelfDestruct = json.optBoolean("sd", false)
            )
        } catch (_: Exception) {
            null
        }
    }

    private var updateStateJob: Job? = null

    private fun scheduleDevicesStateUpdate() {
        if (updateStateJob?.isActive == true) return
        updateStateJob = scope.launch {
            delay(1000)
            updateDevicesState()
        }
    }

    private fun updateDevicesState() {
        val list = discoveredDevicesMap.values.toList()
        _connectedDevices.value = list
        if (list.isNotEmpty()) {
            _meshStatus.value = MeshStatus.CONNECTED
        } else {
            _meshStatus.value = MeshStatus.SEARCHING
        }
    }

    private fun calculateDistanceKm(rssi: Int): Double {
        if (rssi == 0) return 0.001
        val txPower = -59.0
        val ratio = (txPower - rssi) / (10.0 * 2.2)
        val distanceMeters = 10.0.pow(ratio)
        val km = distanceMeters / 1000.0
        return (round(km * 100000.0) / 100000.0).coerceAtLeast(0.001)
    }
}
