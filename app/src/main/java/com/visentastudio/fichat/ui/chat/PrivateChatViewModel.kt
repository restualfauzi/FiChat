package com.visentastudio.fichat.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.visentastudio.fichat.data.local.entity.ContactEntity
import com.visentastudio.fichat.data.security.CryptoManager
import com.visentastudio.fichat.domain.model.MeshMessage
import com.visentastudio.fichat.domain.model.MessageType
import com.visentastudio.fichat.domain.model.UserProfile
import com.visentastudio.fichat.domain.repository.MeshRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import com.visentastudio.fichat.data.repository.CloudRepository

class PrivateChatViewModel(
    private val repository: MeshRepository,
    private val cloudRepository: CloudRepository,
    private val contactId: String,
    private val contactName: String = "",
    private val voiceNoteManager: com.visentastudio.fichat.data.media.VoiceNoteManager? = null,
    private val voiceNotePlayer: com.visentastudio.fichat.data.media.VoiceNotePlayer? = null,
    private val intercomManager: com.visentastudio.fichat.data.media.BleIntercomManager? = null
) : ViewModel() {

    private val cryptoManager = CryptoManager()

    val isPremium: StateFlow<Boolean> = repository.isPremiumFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = false
    )

    val isRecordingVoiceNote: StateFlow<Boolean> = voiceNoteManager?.isRecording ?: kotlinx.coroutines.flow.MutableStateFlow(false)
    val recordingDurationMs: StateFlow<Long> = voiceNoteManager?.recordingDurationMs ?: kotlinx.coroutines.flow.MutableStateFlow(0L)
    val recordingAmplitudes: StateFlow<List<Float>> = voiceNoteManager?.recordingAmplitudes ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())
    val playingVoiceNoteId: StateFlow<String?> = voiceNotePlayer?.playingMessageId ?: kotlinx.coroutines.flow.MutableStateFlow(null)
    val playbackProgress: StateFlow<Float> = voiceNotePlayer?.playbackProgress ?: kotlinx.coroutines.flow.MutableStateFlow(0f)
    val playbackPositionMs: StateFlow<Long> = voiceNotePlayer?.playbackPositionMs ?: kotlinx.coroutines.flow.MutableStateFlow(0L)
    val playbackDurationMs: StateFlow<Long> = voiceNotePlayer?.playbackDurationMs ?: kotlinx.coroutines.flow.MutableStateFlow(0L)
    val transferProgress: StateFlow<com.visentastudio.fichat.domain.model.MeshTransferProgress?> = repository.transferProgress

    val cloudErrorMessage: StateFlow<com.visentastudio.fichat.data.repository.CloudErrorState?> = cloudRepository.cloudError
    val cloudUserId: StateFlow<String?> = cloudRepository.currentAuthUidFlow()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = cloudRepository.currentAuthUid
        )

    val isPartnerTyping: StateFlow<Boolean> = cloudRepository.observePrivateTyping(contactId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false
        )

    val partnerLastReadTimestamp: StateFlow<Long> = cloudRepository.observePrivateReadTimestamp(contactId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0L
        )

    val isPttTransmitting: StateFlow<Boolean> = intercomManager?.isTransmitting
        ?: kotlinx.coroutines.flow.MutableStateFlow(false)
    val isPttReceiving: StateFlow<Boolean> = intercomManager?.isReceivingAudio
        ?: kotlinx.coroutines.flow.MutableStateFlow(false)
    val selectedVoiceFilter: StateFlow<com.visentastudio.fichat.data.media.VoiceFilterType> =
        voiceNoteManager?.selectedVoiceFilter
            ?: intercomManager?.selectedVoiceFilter
            ?: kotlinx.coroutines.flow.MutableStateFlow(com.visentastudio.fichat.data.media.VoiceFilterType.NORMAL)

    fun setVoiceFilter(filter: com.visentastudio.fichat.data.media.VoiceFilterType) {
        voiceNoteManager?.setVoiceFilter(filter)
        intercomManager?.setVoiceFilter(filter)
    }

    fun startPrivatePtt() {
        val user = userProfile.value
        intercomManager?.setVoiceFilter(selectedVoiceFilter.value)
        intercomManager?.startTransmitting { audioBase64Frame ->
            val payload = "PTT_FRAME:PRIVATE:$contactId:$audioBase64Frame"
            repository.sendPttAudioFrame(
                content = payload,
                senderId = user.id,
                senderName = user.name,
                recipientId = contactId
            )
        }
    }

    fun stopPrivatePtt() {
        intercomManager?.stopTransmitting()
    }

    private var typingTimeoutJob: kotlinx.coroutines.Job? = null
    private var lastTypingSent = false
    private var lastTypingRefreshAt = 0L

    private fun isPartnerConnectedOnMesh(): Boolean {
        val cId = contactId.trim()
        val cName = contactName.trim().lowercase()
        val cShort = com.visentastudio.fichat.domain.model.formatDisplayUid(cId)
        return connectedDevices.value.any { dev ->
            if (!dev.isConnected || dev.isCloud) return@any false
            val devId = dev.id.trim()
            val dName = dev.name.trim().lowercase()
            devId == cId ||
                (devId.length >= 8 && cId.length >= 8 && (devId.startsWith(cId) || cId.startsWith(devId) || devId.take(8) == cId.take(8))) ||
                (cShort != "FC-00000000" && com.visentastudio.fichat.domain.model.formatDisplayUid(devId) == cShort) ||
                (dName.isNotBlank() && !dName.startsWith("fichat node") && cName.isNotBlank() && dName == cName)
        }
    }

    fun onTypingChanged(text: String) {
        if (!isPremium.value || !cloudRepository.isSignedIn || isPartnerConnectedOnMesh()) return
        val shouldType = text.isNotBlank()
        typingTimeoutJob?.cancel()
        if (!shouldType) {
            if (lastTypingSent) {
                lastTypingSent = false
                lastTypingRefreshAt = 0L
                cloudRepository.setPrivateTyping(contactId, false, "")
            }
            return
        }
        val senderName = userProfile.value.name.ifBlank { cloudRepository.currentAuthDisplayName ?: "FiChat User" }
        val now = System.currentTimeMillis()
        if (!lastTypingSent || now - lastTypingRefreshAt >= 2_500L) {
            lastTypingSent = true
            lastTypingRefreshAt = now
            cloudRepository.setPrivateTyping(contactId, true, senderName)
        }
        typingTimeoutJob = viewModelScope.launch {
            kotlinx.coroutines.delay(3_000L)
            lastTypingSent = false
            lastTypingRefreshAt = 0L
            cloudRepository.setPrivateTyping(contactId, false, "")
        }
    }

    override fun onCleared() {
        typingTimeoutJob?.cancel()
        if (lastTypingSent && cloudRepository.isSignedIn) {
            lastTypingSent = false
            cloudRepository.setPrivateTyping(contactId, false, "")
        }
        super.onCleared()
    }

    fun clearCloudError() {
        cloudRepository.clearCloudError()
    }

    fun startRecordingVoiceNote(): Boolean {
        return voiceNoteManager?.startRecording() ?: false
    }

    fun stopRecordingAndSendVoiceNote(
        replyToMessage: MeshMessage? = null
    ): com.visentastudio.fichat.data.media.VoiceNoteStopResult {
        val result = voiceNoteManager?.stopRecording()
            ?: return com.visentastudio.fichat.data.media.VoiceNoteStopResult.Failed
        if (result is com.visentastudio.fichat.data.media.VoiceNoteStopResult.Success) {
            val base64Audio = result.base64Audio
            viewModelScope.launch {
                val contact = repository.getContact(contactId)
                if (contact?.isBlocked == true) return@launch

                val publicKey = contact?.publicKey
                val finalAudioPayload = if (!publicKey.isNullOrBlank()) {
                    try {
                        cryptoManager.encryptMessage(base64Audio, publicKey)
                    } catch (_: Exception) {
                        base64Audio
                    }
                } else {
                    base64Audio
                }

                val sentMsg = repository.sendVoiceNote(finalAudioPayload, replyToMessage, recipientId = contactId)

                // Send via Cloud RTDB only for remote (non-Mesh) Pro users; offline Mesh stays strictly local/Bluetooth
                val isMeshConnected = isPartnerConnectedOnMesh()
                val canUseCloud = !isMeshConnected &&
                    (isPremium.value || runCatching { repository.isPremiumFlow.first() }.getOrDefault(false)) &&
                    cloudRepository.isSignedIn
                if (canUseCloud) {
                    val user = userProfile.value.takeIf { it.id.isNotBlank() } ?: repository.userProfileFlow.first()
                    val cloudMsg = MeshMessage(
                        id = sentMsg.id,
                        senderId = user.id,
                        senderName = user.name,
                        recipientId = contactId,
                        content = finalAudioPayload,
                        timestamp = sentMsg.timestamp,
                        type = MessageType.AUDIO_VOICE_NOTE,
                        replyToId = replyToMessage?.id,
                        replyToSenderName = replyToMessage?.senderName,
                        replyToContent = replyToMessage?.content,
                        isCloud = true,
                        senderPhotoUrl = user.photoUrl?.takeIf { it.isNotBlank() } ?: cloudRepository.currentAuthPhotoUrl
                    )
                    cloudRepository.sendCloudMessage(cloudMsg)
                }
            }
        }
        return result
    }

    fun discardVoiceNote() {
        voiceNoteManager?.discardRecording()
    }

    fun playVoiceNote(messageId: String, base64Audio: String) {
        voiceNotePlayer?.playVoiceNote(messageId, base64Audio)
    }

    fun seekVoiceNote(messageId: String, progress: Float) {
        voiceNotePlayer?.seekTo(messageId, progress)
    }

    fun resolveVoiceNoteDurationMs(messageId: String, base64Audio: String): Long {
        return voiceNotePlayer?.resolveCachedDurationMs(messageId, base64Audio) ?: 0L
    }

    fun stopPlayingVoiceNote() {
        voiceNotePlayer?.stopPlaying()
    }

    init {
        viewModelScope.launch {
            repository.markConversationAsSeen(contactId)
        }
        // Always refresh friend's latest E2EE public key from Cloud RTDB (fixes missing or stale keys after reinstall)
        viewModelScope.launch {
            if (cloudRepository.isSignedIn) {
                cloudRepository.fetchUserPublicKey(contactId) { fetchedKey ->
                    if (!fetchedKey.isNullOrBlank()) {
                        viewModelScope.launch {
                            val current = repository.getContact(contactId)
                            if (current?.publicKey != fetchedKey) {
                                val updated = (current ?: ContactEntity(
                                    id = contactId,
                                    name = contactName.ifBlank { "User_${contactId.takeLast(4)}" },
                                    username = "@user_${contactId.takeLast(4).lowercase()}"
                                )).copy(publicKey = fetchedKey)
                                repository.saveContact(updated)
                            }
                        }
                    }
                }
            }
        }
        // Listen for incoming private PTT voice frames from this friend
        viewModelScope.launch {
            repository.pttAudioFlow.collect { pttMsg ->
                val myId = userProfile.value.id
                val myCloudId = cloudRepository.currentAuthUid
                if (pttMsg.senderId == myId || (!myCloudId.isNullOrBlank() && pttMsg.senderId == myCloudId) || isPttTransmitting.value) return@collect
                if (pttMsg.content.startsWith("PTT_FRAME:PRIVATE:")) {
                    val isFromThisPartner = pttMsg.senderId == contactId ||
                        com.visentastudio.fichat.domain.model.formatDisplayUid(pttMsg.senderId) ==
                        com.visentastudio.fichat.domain.model.formatDisplayUid(contactId)
                    if (isFromThisPartner) {
                        val afterPrefix = pttMsg.content.removePrefix("PTT_FRAME:PRIVATE:")
                        val audioFrame = afterPrefix.substringAfter(":", "")
                        if (audioFrame.isNotBlank()) {
                            intercomManager?.receiveAndPlayAudioChunk(audioFrame)
                        }
                    }
                }
            }
        }
    }

    val connectedDevices: StateFlow<List<com.visentastudio.fichat.domain.model.MeshDevice>> = repository.connectedDevicesState

    val messages: StateFlow<List<MeshMessage>> = combine(
        repository.getPrivateMessagesFlow(contactId),
        repository.contactsFlow
    ) { list, contacts ->
        val matchedContact = contacts.find {
            it.id == contactId ||
                com.visentastudio.fichat.domain.model.formatDisplayUid(it.id) ==
                com.visentastudio.fichat.domain.model.formatDisplayUid(contactId)
        } ?: repository.getContact(contactId)
        val publicKey = matchedContact?.publicKey.orEmpty()
        list.map { msg ->
            val supportsE2eePayload = msg.type == MessageType.PRIVATE_ENCRYPTED ||
                msg.type == MessageType.IMAGE_FILE ||
                msg.type == MessageType.FILE_ATTACHMENT ||
                msg.type == MessageType.AUDIO_VOICE_NOTE
            val shouldDecryptContent = msg.type == MessageType.PRIVATE_ENCRYPTED ||
                (supportsE2eePayload && cryptoManager.isEncryptedPayload(msg.content))
            val shouldDecryptReply = !msg.replyToContent.isNullOrBlank() &&
                (msg.type == MessageType.PRIVATE_ENCRYPTED || cryptoManager.isEncryptedPayload(msg.replyToContent))

            if (shouldDecryptContent || shouldDecryptReply) {
                val decryptedContent = if (shouldDecryptContent) {
                    val firstTry = try {
                        cryptoManager.decryptMessage(msg.content, publicKey)
                    } catch (_: Exception) {
                        msg.content
                    }
                    if (firstTry.startsWith("E2E1:") || firstTry.startsWith("E2E2:")) {
                        // Auto-healing: extract embedded sender key or search candidate keys
                        val embeddedKey = cryptoManager.extractEmbeddedSenderPublicKey(msg.content)
                        if (!embeddedKey.isNullOrBlank()) {
                            val secondTry = runCatching { cryptoManager.decryptMessage(msg.content, embeddedKey) }.getOrNull()
                            if (secondTry != null && !secondTry.startsWith("E2E1:") && !secondTry.startsWith("E2E2:")) {
                                viewModelScope.launch {
                                    val current = repository.getContact(contactId)
                                    if (current?.publicKey != embeddedKey) {
                                        val fallbackName = contactName.ifBlank { "User_${contactId.takeLast(4)}" }
                                        val fallbackUsername = "@${fallbackName.lowercase().replace(" ", "_")}"
                                        repository.saveContact((current ?: ContactEntity(id = contactId, name = fallbackName, username = fallbackUsername)).copy(publicKey = embeddedKey))
                                    }
                                }
                                secondTry
                            } else firstTry
                        } else firstTry
                    } else firstTry
                } else {
                    msg.content
                }
                val decryptedReplyContent = if (shouldDecryptReply && !msg.replyToContent.isNullOrBlank()) {
                    try {
                        cryptoManager.decryptMessage(msg.replyToContent, publicKey)
                    } catch (_: Exception) {
                        msg.replyToContent
                    }
                } else {
                    msg.replyToContent
                }
                msg.copy(content = decryptedContent, replyToContent = decryptedReplyContent)
            } else {
                msg
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val encryptedMessageIds: StateFlow<Set<String>> = repository.getPrivateMessagesFlow(contactId)
        .map { list ->
            list.filter { msg ->
                (msg.type == MessageType.PRIVATE_ENCRYPTED ||
                    msg.type == MessageType.IMAGE_FILE ||
                    msg.type == MessageType.FILE_ATTACHMENT ||
                    msg.type == MessageType.AUDIO_VOICE_NOTE) &&
                    cryptoManager.isEncryptedPayload(msg.content)
            }.map { it.id }.toSet()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val myPublicKey: StateFlow<String> = kotlinx.coroutines.flow.flow {
        val key = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching { cryptoManager.getMyPublicKeyBase64() }.getOrDefault("")
        }
        emit(key)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val userProfile: StateFlow<UserProfile> = repository.userProfileFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserProfile(id = "", name = "", username = "")
        )

    val contactState: StateFlow<ContactEntity?> = repository.contactsFlow
        .map { contacts -> contacts.find { (it.id == contactId || com.visentastudio.fichat.domain.model.formatDisplayUid(it.id) == com.visentastudio.fichat.domain.model.formatDisplayUid(contactId)) && !it.isPendingRequest } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val pendingRequestState: StateFlow<ContactEntity?> = repository.pendingFriendRequestsFlow
        .map { requests -> requests.find { it.id == contactId || com.visentastudio.fichat.domain.model.formatDisplayUid(it.id) == com.visentastudio.fichat.domain.model.formatDisplayUid(contactId) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val pendingOutgoingState: StateFlow<ContactEntity?> = repository.pendingOutgoingRequestsFlow
        .map { requests -> requests.find { it.id == contactId || com.visentastudio.fichat.domain.model.formatDisplayUid(it.id) == com.visentastudio.fichat.domain.model.formatDisplayUid(contactId) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun sendFriendRequest(targetName: String) {
        viewModelScope.launch {
            repository.sendFriendRequest(contactId, targetName)
        }
    }

    fun acceptFriendRequest() {
        viewModelScope.launch {
            repository.acceptFriendRequest(contactId)
        }
    }

    fun declineFriendRequest() {
        viewModelScope.launch {
            repository.declineFriendRequest(contactId)
        }
    }

    fun reactToMessage(targetMessage: MeshMessage, emoji: String) {
        if (targetMessage.id.isBlank() || emoji.isBlank()) return
        viewModelScope.launch {
            repository.toggleMessageReaction(
                targetMessageId = targetMessage.id,
                emoji = emoji,
                recipientId = contactId,
                isCloud = false,
                currentReactions = targetMessage.reactions
            )
        }
    }

    fun sendMessage(content: String, replyToMessage: MeshMessage?, isSelfDestruct: Boolean = false) {
        if (content.isBlank()) return

        viewModelScope.launch {
            var contact = repository.getContact(contactId)
            if (contact?.isBlocked == true) return@launch

            val resolvedName = if (contactName.isNotBlank() && !contactName.startsWith("User ") && !contactName.startsWith("User_")) {
                contactName
            } else {
                "User ${contactId.take(4)}"
            }

            if (contact == null) {
                val newContact = ContactEntity(
                    id = contactId,
                    name = resolvedName,
                    username = "@${resolvedName.lowercase().replace(" ", "_")}",
                    isPendingRequest = false,
                    isOutgoingRequest = false
                )
                repository.saveContact(newContact)
                contact = newContact
            } else if (contact.name.startsWith("User ") || contact.name.startsWith("User_")) {
                if (resolvedName != contact.name && !resolvedName.startsWith("User ")) {
                    val updated = contact.copy(
                        name = resolvedName,
                        username = "@${resolvedName.lowercase().replace(" ", "_")}"
                    )
                    repository.saveContact(updated)
                    contact = updated
                }
            }

            val targetPublicKey = contact.publicKey?.takeIf { it.isNotBlank() }

            val isEncrypted = !targetPublicKey.isNullOrBlank()
            val finalContent = if (isEncrypted && !targetPublicKey.isNullOrBlank()) {
                try {
                    cryptoManager.encryptMessage(content, targetPublicKey)
                } catch (_: Exception) {
                    content
                }
            } else {
                content
            }

            val actuallyEncrypted = isEncrypted && (finalContent.startsWith("E2E1:") || finalContent.startsWith("E2E2:"))
            val outgoingType = if (actuallyEncrypted) MessageType.PRIVATE_ENCRYPTED else MessageType.TEXT

            val sentMsg = repository.sendMessage(
                content = finalContent,
                replyToMessage = replyToMessage,
                type = outgoingType,
                recipientId = contactId,
                isSelfDestruct = isSelfDestruct
            )

            // Deliver private text messages via Cloud RTDB only when partner is not directly connected over Bluetooth Mesh
            if (!isPartnerConnectedOnMesh() && cloudRepository.isSignedIn) {
                val user = userProfile.value.takeIf { it.id.isNotBlank() } ?: repository.userProfileFlow.first()
                val cloudMsg = MeshMessage(
                    id = sentMsg.id,
                    senderId = user.id,
                    senderName = user.name,
                    recipientId = contactId,
                    content = finalContent,
                    timestamp = sentMsg.timestamp,
                    type = outgoingType,
                    replyToId = replyToMessage?.id,
                    replyToSenderName = replyToMessage?.senderName,
                    replyToContent = replyToMessage?.content,
                    isCloud = true,
                    isSelfDestruct = isSelfDestruct,
                    senderPhotoUrl = user.photoUrl?.takeIf { it.isNotBlank() } ?: cloudRepository.currentAuthPhotoUrl
                )
                cloudRepository.sendCloudMessage(cloudMsg)
                onTypingChanged("")
            }
        }
    }

    fun sendImageMessage(base64Image: String) {
        if (base64Image.isBlank()) return
        viewModelScope.launch {
            var contact = repository.getContact(contactId)
            if (contact?.isBlocked == true) return@launch

            val resolvedName = if (contactName.isNotBlank() && !contactName.startsWith("User ") && !contactName.startsWith("User_")) {
                contactName
            } else {
                "User ${contactId.take(4)}"
            }

            if (contact == null) {
                val newContact = ContactEntity(
                    id = contactId,
                    name = resolvedName,
                    username = "@${resolvedName.lowercase().replace(" ", "_")}",
                    isPendingRequest = false,
                    isOutgoingRequest = false
                )
                repository.saveContact(newContact)
                contact = newContact
            }

            val publicKey = contact.publicKey
            val finalMediaPayload = if (!publicKey.isNullOrBlank()) {
                try {
                    cryptoManager.encryptMessage(base64Image, publicKey)
                } catch (_: Exception) {
                    base64Image
                }
            } else {
                base64Image
            }

            val sentMsg = repository.sendMessage(
                content = finalMediaPayload,
                type = MessageType.IMAGE_FILE,
                recipientId = contactId
            )

            // Send via Cloud RTDB only for remote (non-Mesh) Pro users; offline Mesh images/files stay strictly local/Bluetooth
            val isMeshConnected = isPartnerConnectedOnMesh()
            val canUseCloud = !isMeshConnected &&
                (isPremium.value || runCatching { repository.isPremiumFlow.first() }.getOrDefault(false)) &&
                cloudRepository.isSignedIn
            if (canUseCloud) {
                val user = userProfile.value.takeIf { it.id.isNotBlank() } ?: repository.userProfileFlow.first()
                val cloudMsg = MeshMessage(
                    id = sentMsg.id,
                    senderId = user.id,
                    senderName = user.name,
                    recipientId = contactId,
                    content = finalMediaPayload,
                    timestamp = sentMsg.timestamp,
                    type = MessageType.IMAGE_FILE,
                    isCloud = true,
                    senderPhotoUrl = user.photoUrl?.takeIf { it.isNotBlank() } ?: cloudRepository.currentAuthPhotoUrl
                )
                cloudRepository.sendCloudMessage(cloudMsg)
            }
        }
    }

    fun sendLocationMessage() {
        viewModelScope.launch {
            val contact = repository.getContact(contactId)
            if (contact?.isBlocked == true) return@launch

            if (contact == null) {
                val resolvedName = if (contactName.isNotBlank() && !contactName.startsWith("User ") && !contactName.startsWith("User_")) {
                    contactName
                } else {
                    "User ${contactId.take(4)}"
                }
                repository.saveContact(
                    ContactEntity(
                        id = contactId,
                        name = resolvedName,
                        username = "@${resolvedName.lowercase().replace(" ", "_")}",
                        isPendingRequest = false,
                        isOutgoingRequest = false
                    )
                )
            }
            repository.sendLocationMessage(recipientId = contactId)
        }
    }

    fun markAsSeen(messageId: String, messageTimestamp: Long = 0L) {
        viewModelScope.launch {
            repository.markMessageAsSeen(messageId)
            if (!isPartnerConnectedOnMesh() && cloudRepository.isSignedIn) {
                cloudRepository.markPrivateRead(contactId, maxOf(System.currentTimeMillis(), messageTimestamp))
            }
        }
    }

    fun markConversationReadOnline(latestIncomingTimestamp: Long) {
        if (isPartnerConnectedOnMesh() || !cloudRepository.isSignedIn || latestIncomingTimestamp <= 0L) return
        cloudRepository.markPrivateRead(contactId, maxOf(System.currentTimeMillis(), latestIncomingTimestamp))
    }

    fun deleteMessage(messageId: String) {
        deleteMessageForMe(messageId)
    }

    fun deleteMessageForMe(messageId: String) {
        viewModelScope.launch {
            repository.deleteMessageForMe(messageId)
        }
    }

    fun deleteMessageForEveryone(messageId: String) {
        viewModelScope.launch {
            val isCloudMsg = messages.value.find { it.id == messageId }?.isCloud == true
            repository.deleteMessageForEveryone(messageId)
            if (isCloudMsg) {
                cloudRepository.deleteCloudMessage(messageId, isPrivate = true)
            }
        }
    }

    fun deleteConversation() {
        viewModelScope.launch {
            repository.deletePrivateConversation(contactId)
        }
    }
}

class PrivateChatViewModelFactory(
    private val repository: MeshRepository,
    private val cloudRepository: CloudRepository,
    private val contactId: String,
    private val contactName: String = "",
    private val voiceNoteManager: com.visentastudio.fichat.data.media.VoiceNoteManager? = null,
    private val voiceNotePlayer: com.visentastudio.fichat.data.media.VoiceNotePlayer? = null,
    private val intercomManager: com.visentastudio.fichat.data.media.BleIntercomManager? = null
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(PrivateChatViewModel::class.java)) {
            return PrivateChatViewModel(repository, cloudRepository, contactId, contactName, voiceNoteManager, voiceNotePlayer, intercomManager) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
