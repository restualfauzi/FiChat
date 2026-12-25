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
import com.visentastudio.fichat.domain.model.MeshTransferProgress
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

import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

class BluetoothMeshManager(private val context: Context) {

    companion object {
        @Volatile
        private var sharedInstance: BluetoothMeshManager? = null

        fun getInstance(context: Context): BluetoothMeshManager {
            return sharedInstance ?: synchronized(this) {
                sharedInstance ?: BluetoothMeshManager(context.applicationContext).also {
                    sharedInstance = it
                }
            }
        }

        fun getExistingInstance(): BluetoothMeshManager? = sharedInstance
    }

    init {
        if (sharedInstance == null) {
            sharedInstance = this
        }
    }

    private data class IncomingBinaryTransfer(
        val total: Int,
        val chunks: ConcurrentHashMap<Int, ByteArray> = ConcurrentHashMap(),
        @Volatile var lastUpdatedAt: Long = System.currentTimeMillis(),
        @Volatile var nackRounds: Int = 0
    )

    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    // Serialize BLE/GATT start/stop IPC on a background thread so openGattServer() and
    // Bluetooth binder waits never freeze the UI thread or race each other.
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val bleControlScope = CoroutineScope(Dispatchers.IO.limitedParallelism(1) + SupervisorJob())
    private val scanner = BluetoothScanner(context)
    private val advertiser = BluetoothAdvertiser(context)
    private val gattClientManager = BleGattClientManager(context)
    private val p2pTransferManager = P2PTransferManager(context)
    private val router = MeshMessageRouter()

    var localDeviceId: String = ""
    var localUserName: String = "FiChat"
    @Volatile var batteryMode: String = "BALANCED"
    @Volatile var transmitPower: String = "HIGH"
    @Volatile var isPowerSaverEnabled: Boolean = false

    private val reassemblyMap = ConcurrentHashMap<String, ConcurrentHashMap<Int, ByteArray>>()
    private val binaryReassemblyMap = ConcurrentHashMap<Int, IncomingBinaryTransfer>()
    private val _incomingTransferProgress = MutableStateFlow<MeshTransferProgress?>(null)
    private var nackSweepJob: Job? = null

    val transferProgress: StateFlow<MeshTransferProgress?> = combine(
        p2pTransferManager.transferProgress,
        gattClientManager.transferProgress,
        _incomingTransferProgress
    ) { p2p, gattOut, bleIn ->
        p2p ?: gattOut ?: bleIn
    }.stateIn(scope, SharingStarted.Eagerly, null)

    private val gattServerManager = BleGattServerManager(context) { bytes, remoteDevice ->
        processIncomingBytes(bytes, remoteDevice)
    }

    private fun processIncomingBytes(bytes: ByteArray, remoteDevice: BluetoothDevice?) {
        if (bytes.isEmpty()) return

        // 1. Compact binary framing (0xF1) for fast raw BLE transfers & NACK retransmissions
        if (bytes[0] == MeshBinaryProtocol.MAGIC && bytes.size >= 2) {
            when (bytes[1]) {
                MeshBinaryProtocol.TYPE_DATA_FRAG -> {
                    handleBinaryFragmentPacket(bytes, remoteDevice)
                    return
                }
                MeshBinaryProtocol.TYPE_NACK -> {
                    val decoded = MeshBinaryProtocol.decodeNack(bytes)
                    if (decoded != null) {
                        gattClientManager.handleNack(decoded.first, decoded.second)
                    }
                    return
                }
            }
        }

        // 2. Transparent GZIP decompression if full payload begins with GZIP magic (0x1F 0x8B)
        val rawPayload = if (bytes.size >= 2 && bytes[0] == 0x1F.toByte() && bytes[1] == 0x8B.toByte()) {
            try {
                GZIPInputStream(ByteArrayInputStream(bytes)).use { it.readBytes() }
            } catch (e: Exception) {
                Log.w("BluetoothMeshManager", "Failed to decompress GZIP mesh packet", e)
                return
            }
        } else {
            bytes
        }

        // 3. Legacy text fragment compatibility
        val str = String(rawPayload, Charsets.UTF_8)
        if (str.startsWith("FRAG:")) {
            handleFragmentPacket(str, remoteDevice)
            return
        }

        var incomingSenderId: String? = null
        var incomingSenderName: String? = null

        val incomingMsg = deserializeMessage(rawPayload)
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
                bleControlScope.launch {
                    gattClientManager.connectToDevice(remoteDevice)
                }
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

    private fun handleBinaryFragmentPacket(bytes: ByteArray, remoteDevice: BluetoothDevice?) {
        val frag = MeshBinaryProtocol.decodeDataFragment(bytes) ?: return
        val transfer = binaryReassemblyMap.getOrPut(frag.transferId) {
            IncomingBinaryTransfer(total = frag.total)
        }
        transfer.chunks[frag.seq] = frag.chunk
        transfer.lastUpdatedAt = System.currentTimeMillis()

        val progress = (transfer.chunks.size.toFloat() / transfer.total.toFloat()).coerceIn(0f, 1f)
        _incomingTransferProgress.value = MeshTransferProgress(
            progress = progress,
            transport = "BLE 2M",
            isSending = false
        )

        if (transfer.chunks.size >= transfer.total) {
            val fullPayload = ByteArrayOutputStream()
            for (i in 0 until transfer.total) {
                val part = transfer.chunks[i] ?: return
                fullPayload.write(part)
            }
            binaryReassemblyMap.remove(frag.transferId)
            if (binaryReassemblyMap.isEmpty()) {
                _incomingTransferProgress.value = null
            }
            processIncomingBytes(fullPayload.toByteArray(), remoteDevice)
        }
    }

    private fun startNackSweepJob() {
        nackSweepJob?.cancel()
        nackSweepJob = scope.launch {
            while (true) {
                delay(1500L)
                val now = System.currentTimeMillis()
                binaryReassemblyMap.entries.forEach { (transferId, transfer) ->
                    val age = now - transfer.lastUpdatedAt
                    if (age > 30_000L || transfer.nackRounds >= 4) {
                        binaryReassemblyMap.remove(transferId)
                        return@forEach
                    }
                    if (age >= 1800L && transfer.chunks.isNotEmpty() && transfer.chunks.size < transfer.total) {
                        val missing = (0 until transfer.total).filter { !transfer.chunks.containsKey(it) }
                        if (missing.isNotEmpty()) {
                            transfer.nackRounds += 1
                            transfer.lastUpdatedAt = now
                            val nackPacket = MeshBinaryProtocol.encodeNack(transferId, missing)
                            gattClientManager.sendControlPacket(nackPacket)
                        }
                    }
                }
                if (binaryReassemblyMap.isEmpty() && _incomingTransferProgress.value != null) {
                    _incomingTransferProgress.value = null
                }
            }
        }
    }

    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter

    private val _meshStatus = MutableStateFlow(MeshStatus.SEARCHING)
    val meshStatus: StateFlow<MeshStatus> = _meshStatus.asStateFlow()

    private val _connectedDevices = MutableStateFlow<List<MeshDevice>>(emptyList())
    val connectedDevices: StateFlow<List<MeshDevice>> = _connectedDevices.asStateFlow()

    private val _incomingMessages = MutableSharedFlow<MeshMessage>(extraBufferCapacity = 64)
    val incomingMessages: SharedFlow<MeshMessage> = _incomingMessages.asSharedFlow()

    private val _pttAudioFlow = MutableSharedFlow<MeshMessage>(extraBufferCapacity = 64)
    val pttAudioFlow: SharedFlow<MeshMessage> = _pttAudioFlow.asSharedFlow()

    // Keyed by Unique Node ID / Name to prevent MAC address cloning
    private val discoveredDevicesMap = ConcurrentHashMap<String, MeshDevice>()
    @Volatile
    private var isMeshActive = false
    @Volatile
    private var isScanning = false
    @Volatile
    private var hasTriedUnfilteredScan = false
    private var scanRetryJob: Job? = null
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

                // Connect GATT Client off the main thread for full packet data transport
                bleControlScope.launch {
                    gattClientManager.connectToDevice(device)
                }
            }
        }

        override fun onBatchScanResults(results: MutableList<ScanResult>?) {
            results?.forEach { result ->
                onScanResult(ScanSettings.CALLBACK_TYPE_ALL_MATCHES, result)
            }
        }

        override fun onScanFailed(errorCode: Int) {
            Log.e("BluetoothMeshManager", "BLE Scan failed with error code: $errorCode")
            if (discoveredDevicesMap.isEmpty()) {
                _meshStatus.value = MeshStatus.SEARCHING
            }
            // Scanner is already registered; avoid stopping/restarting and causing an ANR or slot exhaustion.
            if (errorCode == ScanCallback.SCAN_FAILED_ALREADY_STARTED) {
                isScanning = true
                return
            }
            isScanning = false
            // Never call stopScan/startScan synchronously on the main thread callback; retry once with backoff on IO.
            if (!isMeshActive || hasTriedUnfilteredScan || scanRetryJob?.isActive == true) {
                return
            }
            val failedCallback = this
            scanRetryJob = bleControlScope.launch {
                delay(1500L)
                if (!isMeshActive || hasTriedUnfilteredScan) return@launch
                if (!hasPermissions() || !isBluetoothEnabled()) {
                    _meshStatus.value = MeshStatus.DISCONNECTED
                    return@launch
                }
                hasTriedUnfilteredScan = true
                scanner.stopBleScan(failedCallback)
                isScanning = scanner.startUnfilteredBleScan(failedCallback)
                if (!isScanning && discoveredDevicesMap.isEmpty()) {
                    _meshStatus.value = MeshStatus.DISCONNECTED
                }
            }
        }
    }

    init {
        scope.launch {
            p2pTransferManager.receivedBytes.collect { bytes ->
                processIncomingBytes(bytes, null)
            }
        }
        startMeshService()
    }

    fun startMeshService() {
        isMeshActive = true
        bleControlScope.launch {
            if (!isMeshActive) return@launch
            if (!hasPermissions() || !isBluetoothEnabled()) {
                isMeshActive = false
                _meshStatus.value = MeshStatus.DISCONNECTED
                _connectedDevices.value = emptyList()
                return@launch
            }

            scanRetryJob?.cancel()
            scanRetryJob = null
            hasTriedUnfilteredScan = false

            if (isScanning) {
                stopScanInternal()
            }

            // Start (or reuse existing) GATT Server off the main thread
            gattServerManager.startServer()

            _meshStatus.value = MeshStatus.SEARCHING
            val scanSuccess = scanner.startBleScan(scanCallback, batteryMode, isPowerSaverEnabled)
            if (scanSuccess) {
                isScanning = true
            } else {
                _meshStatus.value = MeshStatus.DISCONNECTED
            }

            // Start BLE Advertising
            val identityPayload = currentSelfIdentityPayload ?: byteArrayOf(0x01)
            advertiser.startAdvertising(identityPayload, batteryMode, transmitPower, isPowerSaverEnabled)

            // Start periodic stale device pruner & NACK retry sweep
            startStalePrunerJob()
            startNackSweepJob()

            // Start Google Nearby Connections (Wi-Fi Direct / LAN fast-path for media/files)
            p2pTransferManager.start(localUserName.ifBlank { localDeviceId.take(8).ifBlank { "FiChat" } })
        }
    }

    fun refreshRadioSettings() {
        if (!isMeshActive) return
        bleControlScope.launch {
            if (!isMeshActive || !hasPermissions() || !isBluetoothEnabled()) return@launch
            if (isScanning) {
                stopScanInternal()
            }
            val scanSuccess = scanner.startBleScan(scanCallback, batteryMode, isPowerSaverEnabled)
            isScanning = scanSuccess
            val identityPayload = currentSelfIdentityPayload ?: byteArrayOf(0x01)
            advertiser.startAdvertising(identityPayload, batteryMode, transmitPower, isPowerSaverEnabled)
        }
    }

    fun stopMeshService() {
        isMeshActive = false
        scanRetryJob?.cancel()
        scanRetryJob = null
        hasTriedUnfilteredScan = false
        bleControlScope.launch {
            stopScanInternal()
            gattServerManager.stopServer()
            gattClientManager.disconnectAll()
            p2pTransferManager.stopAll()
            advertiser.stopAdvertising()
            activeAdvertiseJob?.cancel()
            stalePrunerJob?.cancel()
            nackSweepJob?.cancel()
            binaryReassemblyMap.clear()
            _incomingTransferProgress.value = null
            _meshStatus.value = MeshStatus.DISCONNECTED
            _connectedDevices.value = emptyList()
            discoveredDevicesMap.clear()
        }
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
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("BluetoothMeshManager", "Error broadcasting PTT frame", e)
            }
        }
    }

    private var currentSelfIdentityPayload: ByteArray? = null

    fun updateSelfIdentity(userId: String, userName: String) {
        if (userId.isBlank()) return
        val cleanName = userName.trim().ifBlank { "User_${userId.takeLast(4)}" }
        localDeviceId = userId
        localUserName = cleanName

        // Short ID (8 chars) + Name (max 10 chars) to fit in BLE 24-byte payload limit
        val shortId = userId.take(8)
        val shortName = cleanName.take(10)
        val payloadStr = "ID|$shortId|$shortName"
        val identityPayload = payloadStr.toByteArray(Charsets.UTF_8)
        currentSelfIdentityPayload = identityPayload

        bleControlScope.launch {
            advertiser.startAdvertising(identityPayload, batteryMode, transmitPower, isPowerSaverEnabled)
        }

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

    private fun compressIfSmaller(rawBytes: ByteArray): ByteArray {
        if (rawBytes.size <= 400) return rawBytes
        return try {
            val out = ByteArrayOutputStream()
            GZIPOutputStream(out).use { it.write(rawBytes) }
            val compressed = out.toByteArray()
            if (compressed.size < rawBytes.size) compressed else rawBytes
        } catch (_: Exception) {
            rawBytes
        }
    }

    private fun broadcastMessageOverBle(message: MeshMessage) {
        // Send full payload over Wi-Fi Direct/Nearby (fast-path) and BLE GATT (mesh relay/fallback)
        scope.launch {
            try {
                // For offline Mesh images, send a tiny (~1 KB) blurred preview FIRST so receivers see it in <1s
                val isOfflinePhoto = !message.isCloud &&
                    message.type == MessageType.IMAGE_FILE &&
                    !message.content.startsWith("FILE:") &&
                    !message.content.startsWith("PREVIEW:") &&
                    !message.content.startsWith("E2E1:") &&
                    !message.content.startsWith("E2E2:") &&
                    message.content.length > 3000
                if (isOfflinePhoto) {
                    val previewBase64 = com.visentastudio.fichat.ui.tools.ImageUtils.createBlurredPreviewBase64(message.content)
                    if (!previewBase64.isNullOrBlank()) {
                        val previewMsg = message.copy(
                            id = "${message.id}:preview",
                            content = "PREVIEW:$previewBase64"
                        )
                        val previewPayload = compressIfSmaller(serializeMessage(previewMsg))
                        if (p2pTransferManager.isConnected.value) {
                            p2pTransferManager.sendBytes(previewPayload)
                        }
                        gattClientManager.broadcastPacket(previewPayload)
                    }
                }

                val rawPayload = serializeMessage(message)
                val optimizedPayload = compressIfSmaller(rawPayload)
                if (optimizedPayload.size > 1024 && p2pTransferManager.isConnected.value) {
                    val sentViaNearby = p2pTransferManager.sendBytes(optimizedPayload)
                    if (sentViaNearby) {
                        Log.d("BluetoothMeshManager", "Fast-path sent ${optimizedPayload.size} B via Nearby P2P")
                    }
                }
                gattClientManager.broadcastPacket(optimizedPayload)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("BluetoothMeshManager", "Error sending BLE GATT message", e)
            }
        }

        activeAdvertiseJob?.cancel()
        activeAdvertiseJob = scope.launch {
            try {
                val payload = serializeMessage(message)
                val beaconData = payload.take(24).toByteArray()
                bleControlScope.launch {
                    advertiser.startAdvertising(beaconData, batteryMode, transmitPower, isPowerSaverEnabled)
                }
                delay(3000)
                val restorePayload = currentSelfIdentityPayload ?: byteArrayOf(0x01)
                bleControlScope.launch {
                    advertiser.startAdvertising(restorePayload, batteryMode, transmitPower, isPowerSaverEnabled)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("BluetoothMeshManager", "Error broadcasting BLE beacon", e)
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
            if (!message.senderPhotoUrl.isNullOrBlank() &&
                !message.senderPhotoUrl.startsWith("data:") &&
                message.senderPhotoUrl.length <= 512
            ) {
                put("sphoto", message.senderPhotoUrl)
            }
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
