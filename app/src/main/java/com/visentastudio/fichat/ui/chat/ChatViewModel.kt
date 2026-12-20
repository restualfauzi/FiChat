package com.visentastudio.fichat.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.visentastudio.fichat.data.local.entity.ContactEntity
import com.visentastudio.fichat.data.repository.CloudRepository
import com.visentastudio.fichat.domain.model.MeshDevice
import com.visentastudio.fichat.domain.model.MeshMessage
import com.visentastudio.fichat.domain.model.MeshStatus
import com.visentastudio.fichat.domain.model.MessageType
import com.visentastudio.fichat.domain.model.UserProfile
import com.visentastudio.fichat.domain.repository.MeshRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ChatViewModel(
    private val repository: MeshRepository,
    private val cloudRepository: CloudRepository,
    private val voiceNoteManager: com.visentastudio.fichat.data.media.VoiceNoteManager,
    private val voiceNotePlayer: com.visentastudio.fichat.data.media.VoiceNotePlayer
) : ViewModel() {

    private val errorHandler = kotlinx.coroutines.CoroutineExceptionHandler { _, throwable ->
        android.util.Log.e("ChatViewModel", "Unhandled coroutine error", throwable)
    }

    val messages: StateFlow<List<MeshMessage>> = repository.messagesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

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

    val contacts: StateFlow<List<ContactEntity>> = repository.contactsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val connectedDevices: StateFlow<List<MeshDevice>> = repository.connectedDevicesState

    val meshStatus: StateFlow<MeshStatus> = repository.meshStatusState

    val networkHardwareStatus: StateFlow<com.visentastudio.fichat.domain.model.MeshHardwareStatus> = repository.networkHardwareStatusFlow

    val userProfile: StateFlow<UserProfile> = repository.userProfileFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserProfile(id = "", name = "", username = "")
    )

    val isPremium: StateFlow<Boolean> = repository.isPremiumFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val pinnedPartnerIds: StateFlow<Set<String>> = repository.pinnedChatPartnerIdsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptySet()
    )

    val isRecordingVoiceNote: StateFlow<Boolean> = voiceNoteManager.isRecording
    val playingVoiceNoteId: StateFlow<String?> = voiceNotePlayer.playingMessageId

    fun startRecordingVoiceNote() {
        voiceNoteManager.startRecording()
    }

    fun stopRecordingAndSendVoiceNote(replyToMessage: MeshMessage? = null) {
        val base64Audio = voiceNoteManager.stopRecordingAndGetBase64()
        if (base64Audio != null) {
            viewModelScope.launch(errorHandler) {
                repository.sendVoiceNote(base64Audio, replyToMessage)
            }
        }
    }

    fun discardVoiceNote() {
        voiceNoteManager.discardRecording()
    }

    fun playVoiceNote(messageId: String, base64Audio: String) {
        voiceNotePlayer.playVoiceNote(messageId, base64Audio)
    }

    fun stopPlayingVoiceNote() {
        voiceNotePlayer.stopPlaying()
    }

    fun sendCloudMessage(content: String, replyToMessage: MeshMessage? = null, type: MessageType = MessageType.TEXT) {
        if (content.isBlank()) return
        viewModelScope.launch(errorHandler) {
            try {
                val user = repository.userProfileFlow.first { it.id.isNotBlank() }
                val newMessage = MeshMessage(
                    id = java.util.UUID.randomUUID().toString(),
                    senderId = user.id,
                    senderName = user.name,
                    content = content.trim(),
                    timestamp = System.currentTimeMillis(),
                    type = type,
                    replyToId = replyToMessage?.id,
                    replyToSenderName = replyToMessage?.senderName,
                    replyToContent = replyToMessage?.content,
                    isCloud = true
                )
                cloudRepository.sendCloudMessage(newMessage)
            } catch (e: Exception) {
                android.util.Log.e("ChatViewModel", "Failed to send cloud message", e)
            }
        }
    }

    fun sendMessage(content: String, replyToMessage: MeshMessage? = null, type: MessageType = MessageType.TEXT, isSelfDestruct: Boolean = false) {
        if (content.isBlank()) return
        viewModelScope.launch(errorHandler) {
            try {
                val sentMsg = repository.sendMessage(content.trim(), replyToMessage, type = type, isSelfDestruct = isSelfDestruct)

                // Also send to Public Cloud Firestore for instant online delivery
                val cloudMsg = MeshMessage(
                    id = sentMsg.id,
                    senderId = sentMsg.senderId,
                    senderName = sentMsg.senderName,
                    content = content.trim(),
                    timestamp = sentMsg.timestamp,
                    type = type,
                    replyToId = replyToMessage?.id,
                    replyToSenderName = replyToMessage?.senderName,
                    replyToContent = replyToMessage?.content,
                    isCloud = true,
                    isSelfDestruct = isSelfDestruct
                )
                cloudRepository.sendCloudMessage(cloudMsg)
            } catch (e: Exception) {
                android.util.Log.e("ChatViewModel", "Failed to send message", e)
            }
        }
    }

    fun sendLocationMessage() {
        viewModelScope.launch(errorHandler) {
            try {
                repository.sendLocationMessage()
            } catch (e: Exception) {
                android.util.Log.e("ChatViewModel", "Failed to send location message", e)
            }
        }
    }

    fun deleteMessage(messageId: String) {
        deleteMessageForMe(messageId)
    }

    fun deleteMessageForMe(messageId: String, isCloud: Boolean = false) {
        viewModelScope.launch(errorHandler) {
            try {
                // Delete from local DB (Mesh Offline)
                repository.deleteMessageForMe(messageId)
                
                if (isCloud) {
                    cloudRepository.deleteCloudMessage(messageId)
                } else {
                    val msg = cloudMessages.value.find { it.id == messageId }
                    if (msg != null) {
                        cloudRepository.deleteCloudMessage(messageId)
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("ChatViewModel", "Failed to delete message for me", e)
            }
        }
    }

    fun deleteMessageForEveryone(messageId: String, isCloud: Boolean = false) {
        viewModelScope.launch(errorHandler) {
            try {
                repository.deleteMessageForEveryone(messageId)
                
                if (isCloud) {
                    cloudRepository.deleteCloudMessage(messageId)
                } else {
                    val msg = cloudMessages.value.find { it.id == messageId }
                    if (msg != null) {
                        cloudRepository.deleteCloudMessage(messageId)
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("ChatViewModel", "Failed to delete message for everyone", e)
            }
        }
    }

    fun clearChat(isCloud: Boolean = false) {
        viewModelScope.launch(errorHandler) {
            try {
                repository.clearPublicMessages()
                if (isCloud) {
                    cloudRepository.clearAllCloudMessages()
                }
            } catch (e: Exception) {
                android.util.Log.e("ChatViewModel", "Failed to clear public chat", e)
            }
        }
    }

    fun deleteConversation(partnerId: String) {
        viewModelScope.launch(errorHandler) {
            try {
                repository.deletePrivateConversation(partnerId)
            } catch (e: Exception) {
                android.util.Log.e("ChatViewModel", "Failed to delete conversation", e)
            }
        }
    }

    fun togglePinChat(partnerId: String) {
        viewModelScope.launch(errorHandler) {
            try {
                repository.togglePinChat(partnerId)
            } catch (e: Exception) {
                android.util.Log.e("ChatViewModel", "Failed to toggle pin chat", e)
            }
        }
    }

    fun rescanMesh() {
        viewModelScope.launch(errorHandler) {
            try {
                // Rescan mesh network
            } catch (e: Exception) {
                android.util.Log.e("ChatViewModel", "Failed to rescan mesh", e)
            }
        }
    }
}

class ChatViewModelFactory(
    private val repository: MeshRepository,
    private val cloudRepository: CloudRepository,
    private val voiceNoteManager: com.visentastudio.fichat.data.media.VoiceNoteManager,
    private val voiceNotePlayer: com.visentastudio.fichat.data.media.VoiceNotePlayer
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ChatViewModel::class.java)) {
            return ChatViewModel(repository, cloudRepository, voiceNoteManager, voiceNotePlayer) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
