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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import kotlinx.coroutines.flow.map

import com.visentastudio.fichat.data.repository.CloudRepository

class PrivateChatViewModel(
    private val repository: MeshRepository,
    private val cloudRepository: CloudRepository,
    private val contactId: String,
    private val contactName: String = "",
    private val voiceNoteManager: com.visentastudio.fichat.data.media.VoiceNoteManager? = null,
    private val voiceNotePlayer: com.visentastudio.fichat.data.media.VoiceNotePlayer? = null
) : ViewModel() {

    private val cryptoManager = CryptoManager()

    val isPremium: StateFlow<Boolean> = repository.isPremiumFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val isRecordingVoiceNote: StateFlow<Boolean> = voiceNoteManager?.isRecording ?: kotlinx.coroutines.flow.MutableStateFlow(false)
    val playingVoiceNoteId: StateFlow<String?> = voiceNotePlayer?.playingMessageId ?: kotlinx.coroutines.flow.MutableStateFlow(null)

    fun startRecordingVoiceNote() {
        voiceNoteManager?.startRecording()
    }

    fun stopRecordingAndSendVoiceNote(replyToMessage: MeshMessage? = null) {
        val base64Audio = voiceNoteManager?.stopRecordingAndGetBase64()
        if (base64Audio != null) {
            viewModelScope.launch {
                val sentMsg = repository.sendVoiceNote(base64Audio, replyToMessage, recipientId = contactId)

                // Send via Cloud Firestore for instant internet delivery
                val user = userProfile.value
                val cloudMsg = MeshMessage(
                    id = sentMsg.id,
                    senderId = user.id,
                    senderName = user.name,
                    recipientId = contactId,
                    content = base64Audio,
                    timestamp = sentMsg.timestamp,
                    type = MessageType.AUDIO_VOICE_NOTE,
                    replyToId = replyToMessage?.id,
                    replyToSenderName = replyToMessage?.senderName,
                    replyToContent = replyToMessage?.content,
                    isCloud = true
                )
                cloudRepository.sendCloudMessage(cloudMsg)
            }
        }
    }

    fun discardVoiceNote() {
        voiceNoteManager?.discardRecording()
    }

    fun playVoiceNote(messageId: String, base64Audio: String) {
        voiceNotePlayer?.playVoiceNote(messageId, base64Audio)
    }

    fun stopPlayingVoiceNote() {
        voiceNotePlayer?.stopPlaying()
    }

    init {
        viewModelScope.launch {
            repository.markConversationAsSeen(contactId)
        }
    }

    val connectedDevices: StateFlow<List<com.visentastudio.fichat.domain.model.MeshDevice>> = repository.connectedDevicesState

    val messages: StateFlow<List<MeshMessage>> = repository.getPrivateMessagesFlow(contactId)
        .map { list ->
            val contact = repository.getContact(contactId)
            val publicKey = contact?.publicKey
            if (publicKey.isNullOrBlank()) {
                list
            } else {
                list.map { msg ->
                    if (msg.type == MessageType.PRIVATE_ENCRYPTED) {
                        val decryptedContent = try {
                            cryptoManager.decryptMessage(msg.content, publicKey)
                        } catch (_: Exception) {
                            msg.content
                        }
                        val decryptedReplyContent = if (!msg.replyToContent.isNullOrBlank()) {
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
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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

            val publicKey = contact.publicKey

            val finalContent = if (!publicKey.isNullOrBlank()) {
                try {
                    // E2E Encryption
                    cryptoManager.encryptMessage(content, publicKey)
                } catch (_: Exception) {
                    content
                }
            } else {
                // Fallback to plaintext if we don't have their public key yet
                content
            }

            val sentMsg = repository.sendMessage(
                content = finalContent,
                replyToMessage = replyToMessage,
                type = MessageType.PRIVATE_ENCRYPTED,
                recipientId = contactId,
                isSelfDestruct = isSelfDestruct
            )

            // Write to Cloud Firestore for long-distance internet delivery
            val user = userProfile.value
            val cloudMsg = MeshMessage(
                id = sentMsg.id,
                senderId = user.id,
                senderName = user.name,
                recipientId = contactId,
                content = finalContent,
                timestamp = sentMsg.timestamp,
                type = MessageType.PRIVATE_ENCRYPTED,
                replyToId = replyToMessage?.id,
                replyToSenderName = replyToMessage?.senderName,
                replyToContent = replyToMessage?.content,
                isCloud = true,
                isSelfDestruct = isSelfDestruct
            )
            cloudRepository.sendCloudMessage(cloudMsg)
        }
    }

    fun sendImageMessage(base64Image: String) {
        if (base64Image.isBlank()) return
        viewModelScope.launch {
            val contact = repository.getContact(contactId)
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
            }

            val sentMsg = repository.sendMessage(
                content = base64Image,
                type = MessageType.IMAGE_FILE,
                recipientId = contactId
            )

            // Send via Cloud Firestore for instant internet delivery
            val user = userProfile.value
            val cloudMsg = MeshMessage(
                id = sentMsg.id,
                senderId = user.id,
                senderName = user.name,
                recipientId = contactId,
                content = base64Image,
                timestamp = sentMsg.timestamp,
                type = MessageType.IMAGE_FILE,
                isCloud = true
            )
            cloudRepository.sendCloudMessage(cloudMsg)
        }
    }

    fun sendLocationMessage() {
        viewModelScope.launch {
            repository.sendLocationMessage(recipientId = contactId)
        }
    }

    fun markAsSeen(messageId: String) {
        viewModelScope.launch {
            repository.markMessageAsSeen(messageId)
        }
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
            repository.deleteMessageForEveryone(messageId)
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
    private val voiceNotePlayer: com.visentastudio.fichat.data.media.VoiceNotePlayer? = null
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(PrivateChatViewModel::class.java)) {
            return PrivateChatViewModel(repository, cloudRepository, contactId, contactName, voiceNoteManager, voiceNotePlayer) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
