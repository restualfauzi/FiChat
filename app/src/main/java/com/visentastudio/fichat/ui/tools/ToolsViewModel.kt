package com.visentastudio.fichat.ui.tools

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.visentastudio.fichat.domain.model.MeshDevice
import com.visentastudio.fichat.domain.repository.MeshRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ToolsViewModel(
    private val repository: MeshRepository,
    private val beaconManager: com.visentastudio.fichat.data.hardware.EmergencyBeaconManager? = null,
    private val loraManager: com.visentastudio.fichat.data.hardware.LoraHardwareManager? = null,
    private val intercomManager: com.visentastudio.fichat.data.media.BleIntercomManager? = null
) : ViewModel() {

    // --- Walkie Talkie Radio Intercom ---
    val isTransmittingIntercom: StateFlow<Boolean> = intercomManager?.isTransmitting
        ?: MutableStateFlow(false).asStateFlow()

    val isReceivingIntercomAudio: StateFlow<Boolean> = intercomManager?.isReceivingAudio
        ?: MutableStateFlow(false).asStateFlow()

    val intercomChannel: StateFlow<String> = intercomManager?.intercomChannel
        ?: MutableStateFlow("CH 1 (Public Mesh)").asStateFlow()

    val selectedIntercomVoiceFilter: StateFlow<com.visentastudio.fichat.data.media.VoiceFilterType> =
        intercomManager?.selectedVoiceFilter
            ?: MutableStateFlow(com.visentastudio.fichat.data.media.VoiceFilterType.NORMAL).asStateFlow()

    fun setIntercomChannel(channel: String) {
        intercomManager?.setChannel(channel)
    }

    fun setIntercomVoiceFilter(filter: com.visentastudio.fichat.data.media.VoiceFilterType) {
        intercomManager?.setVoiceFilter(filter)
    }

    val userProfile = repository.userProfileFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = com.visentastudio.fichat.domain.model.UserProfile("", "User", "@user")
    )

    fun startIntercomTransmitting() {
        val user = userProfile.value
        intercomManager?.startTransmitting { audioBase64Frame ->
            val activeChannel = intercomChannel.value
            val payload = "PTT_FRAME:$activeChannel:$audioBase64Frame"
            repository.sendPttAudioFrame(
                content = payload,
                senderId = user.id,
                senderName = user.name
            )
        }
    }

    fun stopIntercomTransmitting() {
        intercomManager?.stopTransmitting()
    }

    init {
        viewModelScope.launch {
            repository.pttAudioFlow.collect { pttMsg ->
                processPttMessage(pttMsg)
            }
        }
        viewModelScope.launch {
            repository.messagesFlow.collect { messageList ->
                val latestMsg = messageList.lastOrNull() ?: return@collect
                if (latestMsg.type == com.visentastudio.fichat.domain.model.MessageType.WALKIE_TALKIE &&
                    latestMsg.content.startsWith("PTT_FRAME:")
                ) {
                    processPttMessage(latestMsg)
                }
            }
        }
    }

    private fun processPttMessage(msg: com.visentastudio.fichat.domain.model.MeshMessage) {
        val myId = userProfile.value.id
        if (msg.senderId == myId || isTransmittingIntercom.value) return

        val raw = msg.content.removePrefix("PTT_FRAME:")
        val firstColonIndex = raw.indexOf(':')
        if (firstColonIndex != -1) {
            val frameChannel = raw.substring(0, firstColonIndex)
            val frameAudio = raw.substring(firstColonIndex + 1)
            val currentCh = intercomChannel.value
            if (frameChannel == currentCh) {
                intercomManager?.receiveAndPlayAudioChunk(frameAudio)
            }
        }
    }

    val connectedDevices: StateFlow<List<MeshDevice>> = repository.connectedDevicesState

    private val _pingResults = MutableStateFlow<Map<String, String>>(emptyMap())
    val pingResults: StateFlow<Map<String, String>> = _pingResults.asStateFlow()

    private val _isPinging = MutableStateFlow(false)
    val isPinging: StateFlow<Boolean> = _isPinging.asStateFlow()

    // --- LoRa Hardware Realtime Integration ---
    val isLoraConnected: StateFlow<Boolean> = loraManager?.isConnected
        ?: MutableStateFlow(false).asStateFlow()

    val loraDeviceName: StateFlow<String> = loraManager?.deviceName
        ?: MutableStateFlow("LoRa Transceiver Module").asStateFlow()

    val loraFrequency: StateFlow<String> = loraManager?.frequency
        ?: MutableStateFlow("915.000 MHz (US/ID)").asStateFlow()

    val loraModemPreset: StateFlow<String> = loraManager?.preset
        ?: MutableStateFlow("Long Range / Fast").asStateFlow()

    val loraRssi: StateFlow<Int> = loraManager?.rssi
        ?: MutableStateFlow(0).asStateFlow()

    val loraSnr: StateFlow<Float> = loraManager?.snr
        ?: MutableStateFlow(0.0f).asStateFlow()

    val loraNodesCount: StateFlow<Int> = loraManager?.nodesCount
        ?: MutableStateFlow(0).asStateFlow()

    // --- Compass & Altimeter Outdoor Sensors ---
    private val _compassHeading = MutableStateFlow(0f)
    val compassHeading: StateFlow<Float> = _compassHeading.asStateFlow()

    private val _altitudeMeters = MutableStateFlow(0)
    val altitudeMeters: StateFlow<Int> = _altitudeMeters.asStateFlow()

    private val _pressureHpa = MutableStateFlow(1013.25f)
    val pressureHpa: StateFlow<Float> = _pressureHpa.asStateFlow()

    // --- Emergency Beacons ---
    private val _isSosFlashlightActive = MutableStateFlow(false)
    val isSosFlashlightActive: StateFlow<Boolean> = _isSosFlashlightActive.asStateFlow()

    private val _isEmergencySirenActive = MutableStateFlow(false)
    val isEmergencySirenActive: StateFlow<Boolean> = _isEmergencySirenActive.asStateFlow()

    fun toggleLoraConnection() {
        loraManager?.toggleConnection()
    }

    fun updateLoraPreset(preset: String) {
        loraManager?.updateModemPreset(preset)
    }

    fun toggleSosFlashlight() {
        val newValue = !_isSosFlashlightActive.value
        _isSosFlashlightActive.value = newValue
        if (newValue) {
            beaconManager?.startSosFlashlight()
        } else {
            beaconManager?.stopSosFlashlight()
        }
    }

    fun toggleEmergencySiren() {
        val newValue = !_isEmergencySirenActive.value
        _isEmergencySirenActive.value = newValue
        if (newValue) {
            beaconManager?.startEmergencySiren()
        } else {
            beaconManager?.stopEmergencySiren()
        }
    }

    fun pingAllDevices() {
        if (_isPinging.value || connectedDevices.value.isEmpty()) return

        viewModelScope.launch {
            _isPinging.value = true
            val currentResults = mutableMapOf<String, String>()
            
            connectedDevices.value.forEach { device ->
                val timeDiff = (System.currentTimeMillis() - device.lastSeen).coerceAtLeast(12)
                val latency = if (device.isConnected) "${timeDiff}ms" else "Timeout"
                currentResults[device.id] = latency
            }
            
            kotlinx.coroutines.delay(400)
            
            _pingResults.value = currentResults
            _isPinging.value = false
        }
    }

    private var lastSosTime = 0L

    fun broadcastSosBeacon(batteryLevel: Int, latitude: Double, longitude: Double, isCriticalSos: Boolean = false, extraTag: String = "") {
        val now = System.currentTimeMillis()
        if (now - lastSosTime < 30000) return // Rate limit: max 1 SOS per 30 seconds

        lastSosTime = now
        _isSosFlashlightActive.value = true
        _isEmergencySirenActive.value = true
        beaconManager?.startSosFlashlight()
        beaconManager?.startEmergencySiren()

        viewModelScope.launch {
            val base = "BATTERY:$batteryLevel|LAT:$latitude|LON:$longitude"
            val content = if (extraTag.isNotBlank()) "$base|$extraTag" else base
            repository.sendMessage(
                content = content,
                replyToMessage = null,
                type = com.visentastudio.fichat.domain.model.MessageType.SOS_BEACON
            )
        }
    }

    val meshStatus = repository.meshStatusState
    val transferProgress = repository.transferProgress
    val networkHardwareStatus = repository.networkHardwareStatusFlow

    val recentOfflineMessages: StateFlow<List<com.visentastudio.fichat.domain.model.MeshMessage>> =
        kotlinx.coroutines.flow.flow {
            repository.messagesFlow.collect { list ->
                val filtered = list
                    .filter { !it.isCloud && it.type != com.visentastudio.fichat.domain.model.MessageType.WALKIE_TALKIE && it.type != com.visentastudio.fichat.domain.model.MessageType.SYSTEM }
                    .sortedByDescending { it.timestamp }
                    .take(15)
                emit(filtered)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun broadcastOfflineDrop(
        payload: String,
        type: com.visentastudio.fichat.domain.model.MessageType = com.visentastudio.fichat.domain.model.MessageType.IMAGE_FILE
    ) {
        if (payload.isBlank()) return
        viewModelScope.launch {
            repository.sendMessage(
                content = payload,
                replyToMessage = null,
                type = type,
                isCloud = false,
                recipientId = null
            )
        }
    }

    fun resendOfflineMessage(message: com.visentastudio.fichat.domain.model.MeshMessage) {
        viewModelScope.launch {
            repository.sendMessage(
                content = message.content,
                replyToMessage = null,
                type = message.type,
                isCloud = false,
                recipientId = message.recipientId,
                isSelfDestruct = message.isSelfDestruct,
                isCriticalSos = message.isCriticalSos
            )
        }
    }

    fun rescanMesh() {
        viewModelScope.launch {
            repository.startMeshService()
        }
    }

    override fun onCleared() {
        super.onCleared()
        beaconManager?.stopAll()
        intercomManager?.release()
    }
}
