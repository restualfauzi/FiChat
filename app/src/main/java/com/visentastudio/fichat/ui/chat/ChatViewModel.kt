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

    val cloudMessages: StateFlow<List<MeshMessage>> = kotlinx.coroutines.flow.combine(
        cloudRepository.getCloudMessagesFlow(),
        repository.deletedMessageIdsFlow
    ) { msgs, deletedIds ->
        if (deletedIds.isEmpty()) msgs else msgs.filter { it.id !in deletedIds }
    }.stateIn(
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

    val isCloudSignedIn: StateFlow<Boolean> = cloudRepository.isSignedInFlow().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = cloudRepository.isSignedIn
    )

    val cloudUserId: StateFlow<String?> = cloudRepository.currentAuthUidFlow().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = cloudRepository.currentAuthUid
    )

    val isCloudConnected: StateFlow<Boolean> = cloudRepository.isConnectedFlow().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val cloudErrorMessage: StateFlow<com.visentastudio.fichat.data.repository.CloudErrorState?> = cloudRepository.cloudError

    val publicTypingUsers: StateFlow<List<String>> = cloudRepository.observePublicTyping().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val publicReadTimestamps: StateFlow<Map<String, Long>> = cloudRepository.observePublicReadTimestamps().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyMap()
    )

    val privateReadTimestamps: StateFlow<Map<String, Long>> = cloudRepository.observeAllPrivateReadTimestamps().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyMap()
    )

    fun markPublicChatRead(latestMessageTimestamp: Long) {
        if (!cloudRepository.isSignedIn || latestMessageTimestamp <= 0L) return
        cloudRepository.markPublicRead(maxOf(System.currentTimeMillis(), latestMessageTimestamp))
    }

    val privateTypingUsers: StateFlow<Map<String, String>> = cloudRepository.observeAllPrivateTyping().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyMap()
    )

    private var typingTimeoutJob: kotlinx.coroutines.Job? = null
    private var lastPublicTypingSent = false
    private var lastPublicTypingRefreshAt = 0L

    fun onCloudTypingChanged(text: String) {
        if (!isPremium.value || !cloudRepository.isSignedIn) return
        val shouldType = text.isNotBlank()
        typingTimeoutJob?.cancel()
        if (!shouldType) {
            if (lastPublicTypingSent) {
                lastPublicTypingSent = false
                lastPublicTypingRefreshAt = 0L
                cloudRepository.setPublicTyping(false, "")
            }
            return
        }
        val senderName = userProfile.value.name.ifBlank { cloudRepository.currentAuthDisplayName ?: "FiChat User" }
        val now = System.currentTimeMillis()
        if (!lastPublicTypingSent || now - lastPublicTypingRefreshAt >= 2_500L) {
            lastPublicTypingSent = true
            lastPublicTypingRefreshAt = now
            cloudRepository.setPublicTyping(true, senderName)
        }
        typingTimeoutJob = viewModelScope.launch {
            kotlinx.coroutines.delay(3_000L)
            lastPublicTypingSent = false
            lastPublicTypingRefreshAt = 0L
            cloudRepository.setPublicTyping(false, "")
        }
    }

    override fun onCleared() {
        typingTimeoutJob?.cancel()
        if (lastPublicTypingSent && cloudRepository.isSignedIn) {
            lastPublicTypingSent = false
            cloudRepository.setPublicTyping(false, "")
        }
        super.onCleared()
    }

    fun clearCloudError() {
        cloudRepository.clearCloudError()
    }

    fun refreshCloudConnection() {
        cloudRepository.clearCloudError()
        cloudRepository.refreshConnection()
        val profile = userProfile.value
        val uid = cloudRepository.currentAuthUid
        if (uid != null) {
            cloudRepository.updateUserPresence(
                userId = uid,
                userName = profile.name.ifBlank { cloudRepository.currentAuthDisplayName ?: "FiChat User" },
                photoUrl = profile.photoUrl?.takeIf { it.isNotBlank() } ?: cloudRepository.currentAuthPhotoUrl
            )
        }
    }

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
        started = SharingStarted.Eagerly,
        initialValue = false
    )

    val pinnedPartnerIds: StateFlow<Set<String>> = repository.pinnedChatPartnerIdsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptySet()
    )

    val isRecordingVoiceNote: StateFlow<Boolean> = voiceNoteManager.isRecording
    val recordingDurationMs: StateFlow<Long> = voiceNoteManager.recordingDurationMs
    val recordingAmplitudes: StateFlow<List<Float>> = voiceNoteManager.recordingAmplitudes
    val selectedVoiceFilter: StateFlow<com.visentastudio.fichat.data.media.VoiceFilterType> = voiceNoteManager.selectedVoiceFilter
    val playingVoiceNoteId: StateFlow<String?> = voiceNotePlayer.playingMessageId
    val playbackProgress: StateFlow<Float> = voiceNotePlayer.playbackProgress
    val playbackPositionMs: StateFlow<Long> = voiceNotePlayer.playbackPositionMs
    val playbackDurationMs: StateFlow<Long> = voiceNotePlayer.playbackDurationMs

    fun setVoiceFilter(filter: com.visentastudio.fichat.data.media.VoiceFilterType) {
        voiceNoteManager.setVoiceFilter(filter)
    }

    fun startRecordingVoiceNote(): Boolean {
        return voiceNoteManager.startRecording()
    }

    fun stopRecordingAndSendVoiceNote(
        replyToMessage: MeshMessage? = null,
        isCloud: Boolean = false
    ): com.visentastudio.fichat.data.media.VoiceNoteStopResult {
        val result = voiceNoteManager.stopRecording()
        if (result is com.visentastudio.fichat.data.media.VoiceNoteStopResult.Success) {
            if (isCloud) {
                sendCloudMessage(
                    content = result.base64Audio,
                    replyToMessage = replyToMessage,
                    type = MessageType.AUDIO_VOICE_NOTE
                )
            } else {
                viewModelScope.launch(errorHandler) {
                    repository.sendVoiceNote(result.base64Audio, replyToMessage)
                }
            }
        }
        return result
    }

    fun discardVoiceNote() {
        voiceNoteManager.discardRecording()
    }

    fun playVoiceNote(messageId: String, base64Audio: String) {
        voiceNotePlayer.playVoiceNote(messageId, base64Audio)
    }

    fun seekVoiceNote(messageId: String, progress: Float) {
        voiceNotePlayer.seekTo(messageId, progress)
    }

    fun resolveVoiceNoteDurationMs(messageId: String, base64Audio: String): Long {
        return voiceNotePlayer.resolveCachedDurationMs(messageId, base64Audio)
    }

    fun stopPlayingVoiceNote() {
        voiceNotePlayer.stopPlaying()
    }

    fun sendCloudMessage(
        content: String,
        replyToMessage: MeshMessage? = null,
        type: MessageType = MessageType.TEXT,
        isSelfDestruct: Boolean = false
    ) {
        if (content.isBlank()) return
        viewModelScope.launch(errorHandler) {
            try {
                val cachedProfile = userProfile.value.takeIf { it.id.isNotBlank() || it.name.isNotBlank() }
                    ?: runCatching { repository.userProfileFlow.first() }.getOrNull()
                val senderId = cloudRepository.currentAuthUid
                    ?: cachedProfile?.id?.takeIf { it.isNotBlank() }
                    ?: ""
                val senderName = cachedProfile?.name?.takeIf { it.isNotBlank() }
                    ?: cloudRepository.currentAuthDisplayName?.takeIf { it.isNotBlank() }
                    ?: "FiChat User"
                val senderPhotoUrl = cachedProfile?.photoUrl?.takeIf { it.isNotBlank() }
                    ?: cloudRepository.currentAuthPhotoUrl
                val newMessage = MeshMessage(
                    id = java.util.UUID.randomUUID().toString(),
                    senderId = senderId,
                    senderName = senderName,
                    content = content.trim(),
                    timestamp = System.currentTimeMillis(),
                    type = type,
                    replyToId = replyToMessage?.id,
                    replyToSenderName = replyToMessage?.senderName,
                    replyToContent = replyToMessage?.content,
                    isSelfDestruct = isSelfDestruct,
                    isCloud = true,
                    senderPhotoUrl = senderPhotoUrl
                )
                cloudRepository.sendCloudMessage(newMessage)
                onCloudTypingChanged("")
            } catch (e: Exception) {
                android.util.Log.e("ChatViewModel", "Failed to send cloud message", e)
            }
        }
    }

    fun sendCloudLocationMessage(latitude: Double, longitude: Double) {
        val payload = "LAT:$latitude|LON:$longitude"
        sendCloudMessage(content = payload, type = MessageType.LOCATION)
    }

    fun reactToMessage(targetMessage: MeshMessage, emoji: String, isCloud: Boolean) {
        if (targetMessage.id.isBlank() || emoji.isBlank()) return
        viewModelScope.launch(errorHandler) {
            repository.toggleMessageReaction(
                targetMessageId = targetMessage.id,
                emoji = emoji,
                recipientId = null,
                isCloud = isCloud,
                currentReactions = targetMessage.reactions
            )
        }
    }

    fun sendMessage(content: String, replyToMessage: MeshMessage? = null, type: MessageType = MessageType.TEXT, isSelfDestruct: Boolean = false) {
        if (content.isBlank()) return
        viewModelScope.launch(errorHandler) {
            try {
                // Offline Mesh room: keep strictly on Bluetooth Mesh + local Room DB, never write to Firebase
                repository.sendMessage(content.trim(), replyToMessage, type = type, isSelfDestruct = isSelfDestruct)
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
                // Delete/hide locally on this device only (never delete from RTDB so other users' messages never trigger PERMISSION_DENIED)
                repository.deleteMessageForMe(messageId)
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
                    cloudRepository.deleteCloudMessage(messageId, isPrivate = false)
                } else {
                    val msg = cloudMessages.value.find { it.id == messageId }
                    if (msg != null) {
                        cloudRepository.deleteCloudMessage(messageId, isPrivate = false)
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
                    cloudMessages.value.forEach { msg ->
                        repository.deleteMessageForMe(msg.id)
                    }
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

    fun ensureContactSaved(
        user: com.visentastudio.fichat.domain.model.RegisteredUser,
        onReady: (String, String) -> Unit
    ) {
        if (user.uid.isBlank()) return
        val resolvedName = user.name.ifBlank { "User ${user.shortUid}" }
        viewModelScope.launch(errorHandler) {
            val existing = repository.getContact(user.uid)
            val updated = if (existing != null) {
                existing.copy(
                    name = if (existing.name.isBlank() || existing.name.startsWith("User ") || existing.name.startsWith("User_")) resolvedName else existing.name,
                    username = if (existing.username.isBlank()) user.username else existing.username,
                    photoUrl = existing.photoUrl?.takeIf { it.isNotBlank() } ?: user.photoUrl,
                    publicKey = existing.publicKey?.takeIf { it.isNotBlank() } ?: user.publicKey,
                    lastSeenTimestamp = maxOf(existing.lastSeenTimestamp, user.lastActive)
                )
            } else {
                ContactEntity(
                    id = user.uid,
                    name = resolvedName,
                    username = user.username,
                    lastSeenTimestamp = if (user.lastActive > 0L) user.lastActive else System.currentTimeMillis(),
                    isPendingRequest = false,
                    isOutgoingRequest = false,
                    photoUrl = user.photoUrl,
                    publicKey = user.publicKey
                )
            }
            if (existing?.isBlocked != true) {
                repository.saveContact(updated)
            }
            onReady(user.uid, updated.name)
        }
    }

    fun rescanMesh() {
        viewModelScope.launch(errorHandler) {
            try {
                repository.startMeshService()
                val user = userProfile.value
                if (user.id.isNotBlank() && cloudRepository.isSignedIn) {
                    cloudRepository.updateUserPresence(
                        user.id,
                        user.name,
                        user.photoUrl?.takeIf { it.isNotBlank() } ?: cloudRepository.currentAuthPhotoUrl
                    )
                }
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
