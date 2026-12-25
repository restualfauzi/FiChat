package com.visentastudio.fichat.domain.repository

import com.visentastudio.fichat.data.local.entity.ContactEntity
import com.visentastudio.fichat.domain.model.MeshDevice
import com.visentastudio.fichat.domain.model.MeshMessage
import com.visentastudio.fichat.domain.model.MeshStatus
import com.visentastudio.fichat.domain.model.MessageType
import com.visentastudio.fichat.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

sealed interface DeleteAccountResult {
    data object Success : DeleteAccountResult
    data object RequiresRecentLogin : DeleteAccountResult
    data object NetworkError : DeleteAccountResult
    data class Failed(val message: String? = null) : DeleteAccountResult
}

interface MeshRepository {
    val messagesFlow: Flow<List<MeshMessage>>
    val pttAudioFlow: Flow<MeshMessage>
    val meshStatusState: StateFlow<MeshStatus>
    val connectedDevicesState: StateFlow<List<MeshDevice>>
    val transferProgress: StateFlow<com.visentastudio.fichat.domain.model.MeshTransferProgress?>
    val networkHardwareStatusFlow: StateFlow<com.visentastudio.fichat.domain.model.MeshHardwareStatus>
    val userProfileFlow: Flow<UserProfile>
    val isOnboardingCompletedFlow: Flow<Boolean>
    val isPowerSaverEnabledFlow: Flow<Boolean>
    val isPremiumFlow: Flow<Boolean>
    suspend fun setPremium(isPremium: Boolean)
    val contactsFlow: Flow<List<ContactEntity>>
    val allRawContactsFlow: Flow<List<ContactEntity>>
    val pendingFriendRequestsFlow: Flow<List<ContactEntity>>
    val pendingOutgoingRequestsFlow: Flow<List<ContactEntity>>
    val blockedContactsFlow: Flow<List<ContactEntity>>
    
    // Config flows
    val appLockEnabledFlow: Flow<Boolean>
    val darkModePrefFlow: Flow<String>
    val appLanguageFlow: Flow<String>
    val notifPublicEnabledFlow: Flow<Boolean>
    val notifPrivateEnabledFlow: Flow<Boolean>
    val notifSoundEnabledFlow: Flow<Boolean>

    // Outdoor & Mesh settings
    val meshTransmitPowerFlow: Flow<String>
    val meshBatteryModeFlow: Flow<String>
    val autoResponderMessageFlow: Flow<String?>
    val autoGpsBroadcastFlow: Flow<Boolean>
    val showOnMapEnabledFlow: Flow<Boolean>
    val gpsIntervalMinutesFlow: Flow<Int>
    val messageExpirationDaysFlow: Flow<Int>
    val pinnedChatPartnerIdsFlow: Flow<Set<String>>
    val deletedMessageIdsFlow: Flow<Set<String>>

    fun getPrivateMessagesFlow(contactId: String): Flow<List<MeshMessage>>

    suspend fun sendMessage(
        content: String,
        replyToMessage: MeshMessage? = null,
        type: MessageType = MessageType.TEXT,
        isCloud: Boolean = false,
        recipientId: String? = null,
        isSelfDestruct: Boolean = false,
        isCriticalSos: Boolean = false
    ): MeshMessage

    suspend fun sendLocationMessage(recipientId: String? = null)

    suspend fun sendVoiceNote(
        base64Audio: String,
        replyToMessage: MeshMessage? = null,
        recipientId: String? = null,
        isSelfDestruct: Boolean = false
    ): MeshMessage

    fun sendPttAudioFrame(
        content: String,
        senderId: String,
        senderName: String,
        recipientId: String? = null
    ): MeshMessage

    suspend fun markMessageAsSeen(messageId: String)
    suspend fun markConversationAsSeen(partnerId: String)
    suspend fun toggleMessageReaction(
        targetMessageId: String,
        emoji: String,
        recipientId: String? = null,
        isCloud: Boolean = false,
        currentReactions: Map<String, String> = emptyMap()
    )
    suspend fun togglePinChat(partnerId: String)
    suspend fun deleteMessage(messageId: String)
    suspend fun deleteMessageForMe(messageId: String)
    suspend fun deleteMessageForEveryone(messageId: String)
    suspend fun deletePrivateConversation(contactId: String)
    suspend fun checkUsernameAvailable(username: String): Boolean
    suspend fun pingDevices(devices: List<MeshDevice>): Map<String, String>
    suspend fun clearPublicMessages()
    suspend fun clearAllMessages()
    suspend fun panicWipeData()
    suspend fun deleteAccountAndData(): DeleteAccountResult
    suspend fun updateUserProfile(name: String, username: String, photoUrl: String? = null, userId: String? = null)
    suspend fun setOnboardingCompleted(completed: Boolean)
    val isCoachMarksCompletedFlow: Flow<Boolean>
    suspend fun setCoachMarksCompleted(completed: Boolean)
    suspend fun setPowerSaverEnabled(enabled: Boolean)
    suspend fun setAppLockEnabled(enabled: Boolean)
    suspend fun setDarkModePref(pref: String)
    suspend fun setAppLanguage(languageCode: String)
    suspend fun setNotifPublicEnabled(enabled: Boolean)
    suspend fun setNotifPrivateEnabled(enabled: Boolean)
    suspend fun setNotifSoundEnabled(enabled: Boolean)

    suspend fun setMeshTransmitPower(power: String)
    suspend fun setMeshBatteryMode(mode: String)
    suspend fun setAutoResponderMessage(message: String?)
    suspend fun setAutoGpsBroadcast(enabled: Boolean)
    suspend fun setShowOnMapEnabled(enabled: Boolean)
    suspend fun setGpsIntervalMinutes(minutes: Int)
    suspend fun setMessageExpirationDays(days: Int)
    
    suspend fun saveContact(contact: ContactEntity)
    suspend fun sendFriendRequest(targetUserId: String, targetUserName: String, targetPhotoUrl: String? = null, targetPublicKey: String? = null)
    suspend fun acceptFriendRequest(contactId: String)
    suspend fun declineFriendRequest(contactId: String)
    suspend fun deleteContact(contactId: String)
    suspend fun blockContact(contactId: String)
    suspend fun unblockContact(contactId: String)
    suspend fun getContact(contactId: String): ContactEntity?
    fun startMeshService()
    fun stopMeshService()
    fun isBluetoothEnabled(): Boolean
    fun isLocationEnabled(): Boolean
    fun hasBluetoothPermissions(): Boolean
}
