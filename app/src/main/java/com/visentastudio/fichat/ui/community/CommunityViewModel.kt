package com.visentastudio.fichat.ui.community

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.visentastudio.fichat.data.local.entity.ContactEntity
import com.visentastudio.fichat.domain.model.MeshDevice
import com.visentastudio.fichat.domain.model.MeshMessage
import com.visentastudio.fichat.domain.model.MeshStatus
import com.visentastudio.fichat.domain.model.MessageType
import com.visentastudio.fichat.domain.model.UserProfile
import com.visentastudio.fichat.domain.repository.MeshRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import com.visentastudio.fichat.data.repository.CloudRepository

class CommunityViewModel(
    private val repository: MeshRepository,
    private val cloudRepository: CloudRepository
) : ViewModel() {

    val connectedDevices: StateFlow<List<MeshDevice>> = repository.connectedDevicesState
    val meshStatus: StateFlow<MeshStatus> = repository.meshStatusState
    
    val cloudMessages: StateFlow<List<MeshMessage>> = cloudRepository.getCloudMessagesFlow().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )
    val cloudUsers: StateFlow<List<MeshDevice>> = cloudRepository.getCloudUsersFlow().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )
    val registeredUsers: StateFlow<List<com.visentastudio.fichat.domain.model.RegisteredUser>> =
        cloudRepository.getRegisteredUsersFlow().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    val cloudUserId: StateFlow<String?> = cloudRepository.currentAuthUidFlow().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )
    val cloudPhotoUrls: StateFlow<Map<String, String>> = cloudRepository.getCloudUserPhotosFlow().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyMap()
    )
    val networkHardwareStatus: StateFlow<com.visentastudio.fichat.domain.model.MeshHardwareStatus> = repository.networkHardwareStatusFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = com.visentastudio.fichat.domain.model.MeshHardwareStatus()
    )
    val savedContacts: StateFlow<List<ContactEntity>> = repository.contactsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )
    val allContacts: StateFlow<List<ContactEntity>> = repository.allRawContactsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )
    val currentUser: StateFlow<UserProfile> = repository.userProfileFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserProfile("", "User", "@user")
    )

    private val myPublicKey: String? by lazy {
        try {
            com.visentastudio.fichat.data.security.CryptoManager().getMyPublicKeyBase64()
        } catch (_: Throwable) {
            null
        }
    }

    init {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            kotlinx.coroutines.delay(1500L)
            currentUser.collect { user ->
                if (user.id.isNotBlank()) {
                    cloudRepository.updateUserPresence(user.id, user.name, user.photoUrl, publicKey = myPublicKey)
                }
            }
        }
    }

    fun rescanMesh() {
        repository.startMeshService()
        viewModelScope.launch {
            val user = currentUser.value
            if (user.id.isNotBlank()) {
                repository.updateUserProfile(user.name, user.username, user.photoUrl)
                cloudRepository.updateUserPresence(user.id, user.name, user.photoUrl, publicKey = myPublicKey)
            }
        }
    }

    fun saveDeviceAsContact(device: MeshDevice) {
        viewModelScope.launch {
            val existing = repository.getContact(device.id)
            val contact = (existing ?: ContactEntity(
                id = device.id,
                name = device.name,
                username = "@${device.name.lowercase().replace(" ", "_")}"
            )).copy(
                name = device.name.ifBlank { existing?.name ?: "FiChat User" },
                lastSeenTimestamp = System.currentTimeMillis(),
                isPendingRequest = false,
                isOutgoingRequest = false,
                photoUrl = device.photoUrl ?: existing?.photoUrl,
                publicKey = existing?.publicKey
            )
            repository.saveContact(contact)
        }
    }

    fun sendFriendRequest(device: MeshDevice) {
        viewModelScope.launch {
            repository.sendFriendRequest(
                targetUserId = device.id,
                targetUserName = device.name,
                targetPhotoUrl = device.photoUrl
            )
        }
    }

    fun acceptFriendRequest(contactId: String) {
        viewModelScope.launch {
            repository.acceptFriendRequest(contactId)
        }
    }

    fun declineFriendRequest(contactId: String) {
        viewModelScope.launch {
            repository.declineFriendRequest(contactId)
        }
    }

    // Channel 1: Obrolan Umum Sekitar (#umum)
    val generalGroupMessages: StateFlow<List<MeshMessage>> = repository.messagesFlow
        .map { list ->
            list.filter {
                it.type == MessageType.TEXT && (it.content.contains("#umum", ignoreCase = true) || !it.content.contains("#"))
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Channel 2: Pusat Bantuan & SOS (#sos / #bantuan)
    val sosGroupMessages: StateFlow<List<MeshMessage>> = repository.messagesFlow
        .map { list ->
            list.filter {
                it.type == MessageType.SOS_BEACON ||
                it.content.contains("#sos", ignoreCase = true) ||
                it.content.contains("#bantuan", ignoreCase = true)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Channel 3: Pasar & Jual Beli Lokal (#pasar / #barter)
    val marketGroupMessages: StateFlow<List<MeshMessage>> = repository.messagesFlow
        .map { list ->
            list.filter {
                it.content.contains("#pasar", ignoreCase = true) ||
                it.content.contains("#jualbeli", ignoreCase = true) ||
                it.content.contains("#barter", ignoreCase = true)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Channel 4: Saluran Walkie-Talkie Radio (#walkietalkie / #radio)
    val walkieTalkieMessages: StateFlow<List<MeshMessage>> = repository.messagesFlow
        .map { list ->
            list.filter {
                it.type == MessageType.AUDIO_VOICE_NOTE ||
                it.content.contains("#walkietalkie", ignoreCase = true) ||
                it.content.contains("#radio", ignoreCase = true)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun sendMessageToChannel(channelTag: String, text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            val formattedContent = if (text.contains(channelTag, ignoreCase = true)) text else "$text $channelTag"
            repository.sendMessage(
                content = formattedContent,
                replyToMessage = null,
                type = MessageType.TEXT
            )
        }
    }

    private var lastSosTime = 0L

    fun broadcastEmergencySos(batteryLevel: Int, lat: Double?, lon: Double?) {
        val now = System.currentTimeMillis()
        if (now - lastSosTime < 30000) return // Rate limit: max 1 SOS per 30 seconds

        lastSosTime = now
        viewModelScope.launch {
            val locSegment = if (lat != null && lon != null) {
                "LAT:$lat|LON:$lon"
            } else {
                "GPS:UNAVAILABLE"
            }
            val content = "BATTERY:$batteryLevel|$locSegment #sos"
            repository.sendMessage(
                content = content,
                replyToMessage = null,
                type = MessageType.SOS_BEACON,
                isCriticalSos = true
            )
        }
    }
}
