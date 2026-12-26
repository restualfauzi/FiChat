package com.visentastudio.fichat.data.repository

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import com.visentastudio.fichat.data.bluetooth.BluetoothMeshManager
import com.visentastudio.fichat.data.local.database.FiChatDatabase
import com.visentastudio.fichat.data.local.entity.ContactEntity
import com.visentastudio.fichat.data.local.entity.MessageEntity
import com.visentastudio.fichat.data.local.entity.UserEntity
import com.visentastudio.fichat.data.local.preference.UserPreferencesRepository
import com.visentastudio.fichat.domain.model.MeshDevice
import com.visentastudio.fichat.domain.model.MeshMessage
import com.visentastudio.fichat.domain.model.MeshStatus
import com.visentastudio.fichat.domain.model.MessageType
import com.visentastudio.fichat.domain.model.UserProfile
import com.visentastudio.fichat.domain.model.formatDisplayUid
import com.visentastudio.fichat.domain.repository.MeshRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.time.Duration.Companion.seconds

class MeshRepositoryImpl(
    private val context: Context,
    private val db: FiChatDatabase,
    private val preferencesRepository: UserPreferencesRepository,
    private val meshManager: BluetoothMeshManager,
    private val cloudRepository: CloudRepository? = null,
    private val loraHardwareManager: com.visentastudio.fichat.data.hardware.LoraHardwareManager? = null
) : MeshRepository {

    private val networkMonitor = NetworkMonitor(context)
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val deletedConversationsMap = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private val deletedMessageIdsSet = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private val deletedCloudUidsSet = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private val autoRepliedMessageIds = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private val lastAutoReplyBySender = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private val activePingSessions = java.util.concurrent.ConcurrentHashMap<String, java.util.concurrent.ConcurrentHashMap<String, Long>>()

    private fun isLikelyFirebaseUid(id: String): Boolean {
        val trimmed = id.trim()
        return trimmed.length in 20..36 && trimmed.all { it.isLetterOrDigit() }
    }

    private fun isDeletedCloudUid(id: String): Boolean {
        val clean = id.trim()
        if (clean.isEmpty() || deletedCloudUidsSet.isEmpty()) return false
        val safeKey = clean.replace(Regex("[.#$\\[\\]/]"), "_")
        if (clean in deletedCloudUidsSet || safeKey in deletedCloudUidsSet) return true
        val cleanShort = formatDisplayUid(clean)
        if (cleanShort != "FC-00000000") {
            return deletedCloudUidsSet.any { del ->
                val delShort = formatDisplayUid(del)
                delShort != "FC-00000000" && delShort == cleanShort
            }
        }
        return false
    }

    private val cachedUserProfileState: StateFlow<UserProfile> = preferencesRepository.userProfileFlow.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = UserProfile("", "User", "@user")
    )

    init {
        com.visentastudio.fichat.data.security.CryptoManager.init(context)
        scope.launch {
            preferencesRepository.userProfileFlow.collect { profile ->
                meshManager.localDeviceId = profile.id
                if (profile.photoUrl.isNullOrBlank() && profile.name.isNotBlank()) {
                    val cachedPhoto = cloudRepository?.peekCurrentAuthPhotoUrl()?.takeIf { it.isNotBlank() }
                    if (!cachedPhoto.isNullOrBlank()) {
                        preferencesRepository.saveUserProfile(
                            name = profile.name,
                            username = profile.username,
                            photoUrl = cachedPhoto
                        )
                    } else {
                        launch {
                            delay(2500L)
                            val authPhoto = cloudRepository?.currentAuthPhotoUrl?.takeIf { it.isNotBlank() }
                            if (!authPhoto.isNullOrBlank()) {
                                preferencesRepository.saveUserProfile(
                                    name = profile.name,
                                    username = profile.username,
                                    photoUrl = authPhoto
                                )
                            }
                        }
                    }
                }
            }
        }
        scope.launch {
            combine(
                preferencesRepository.meshBatteryModeFlow,
                preferencesRepository.meshTransmitPowerFlow,
                preferencesRepository.isPowerSaverEnabledFlow
            ) { mode, txPower, powerSaver ->
                Triple(mode, txPower, powerSaver)
            }.distinctUntilChanged().collect { (mode, txPower, powerSaver) ->
                val changed = meshManager.batteryMode != mode ||
                    meshManager.transmitPower != txPower ||
                    meshManager.isPowerSaverEnabled != powerSaver
                meshManager.batteryMode = mode
                meshManager.transmitPower = txPower
                meshManager.isPowerSaverEnabled = powerSaver
                if (changed) {
                    meshManager.refreshRadioSettings()
                }
            }
        }
        scope.launch {
            preferencesRepository.deletedMessageIdsFlow.collect { ids ->
                deletedMessageIdsSet.addAll(ids)
            }
        }
        loraHardwareManager?.let { lora ->
            scope.launch {
                lora.incomingPackets.collect { rawBytes ->
                    handleIncomingLoraPacket(rawBytes)
                }
            }
        }
    }

    override val messagesFlow: Flow<List<MeshMessage>> =
        db.messageDao().getAllMessages().map { list ->
            list.filter { !deletedMessageIdsSet.contains(it.id) }
                .map { it.toDomain() }
                .filter {
                    it.type != MessageType.FRIEND_REQUEST &&
                    it.type != MessageType.FRIEND_ACCEPT &&
                    it.type != MessageType.ROUTING_PING &&
                    !it.content.contains("|PK:")
                }
        }

    override val meshStatusState: StateFlow<MeshStatus> = meshManager.meshStatus
    override val transferProgress: StateFlow<com.visentastudio.fichat.domain.model.MeshTransferProgress?> = meshManager.transferProgress

    override val networkHardwareStatusFlow: StateFlow<com.visentastudio.fichat.domain.model.MeshHardwareStatus> = kotlinx.coroutines.flow.callbackFlow {
        fun getStatus() = com.visentastudio.fichat.domain.model.MeshHardwareStatus(
            isBluetoothEnabled = isBluetoothEnabled(),
            isLocationEnabled = isLocationEnabled(),
            hasPermissions = hasBluetoothPermissions() && hasLocationPermissions()
        )
        trySend(getStatus())
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                trySend(getStatus())
            }
        }
        val filter = IntentFilter().apply {
            addAction(android.bluetooth.BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(android.location.LocationManager.PROVIDERS_CHANGED_ACTION)
            addAction(android.location.LocationManager.MODE_CHANGED_ACTION)
        }
        androidx.core.content.ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED
        )
        awaitClose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {}
        }
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.WhileSubscribed(5000), com.visentastudio.fichat.domain.model.MeshHardwareStatus())

    // Filter local BLE Mesh devices into connectedDevicesState
    override val connectedDevicesState: StateFlow<List<MeshDevice>> = combine(
        meshManager.connectedDevices,
        db.meshDeviceDao().getAllDevices(),
        preferencesRepository.userProfileFlow
    ) { meshDevices, dbDevices, currentUser ->
        val myId = currentUser.id.trim()
        val myName = currentUser.name.lowercase().trim()
        val myDisplayUid = com.visentastudio.fichat.domain.model.formatDisplayUid(myId)
        
        val dbDeviceMap = dbDevices.associateBy { it.id }

        meshDevices.filter { dev ->
            if (myId.isBlank()) true else {
                val devDisplayUid = com.visentastudio.fichat.domain.model.formatDisplayUid(dev.id)
                dev.id.trim() != myId &&
                        devDisplayUid != myDisplayUid &&
                        !dev.name.equals(myName, ignoreCase = true)
            }
        }.map { dev ->
            val cached = dbDeviceMap[dev.id]
            if (cached != null && cached.latitude != null && cached.longitude != null) {
                dev.copy(latitude = cached.latitude, longitude = cached.longitude)
            } else {
                dev
            }
        }.sortedBy { it.id }
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    override val userProfileFlow: Flow<UserProfile> = preferencesRepository.userProfileFlow

    override val pttAudioFlow: Flow<MeshMessage> = meshManager.pttAudioFlow

    override val isOnboardingCompletedFlow: Flow<Boolean> = preferencesRepository.isOnboardingCompletedFlow

    override val isCoachMarksCompletedFlow: Flow<Boolean> = preferencesRepository.isCoachMarksCompletedFlow

    override suspend fun setCoachMarksCompleted(completed: Boolean) {
        preferencesRepository.setCoachMarksCompleted(completed)
    }

    override val isPowerSaverEnabledFlow: Flow<Boolean> = preferencesRepository.isPowerSaverEnabledFlow

    override val isPremiumFlow: Flow<Boolean> = preferencesRepository.isPremiumFlow

    override suspend fun setPremium(isPremium: Boolean) {
        preferencesRepository.setPremium(isPremium)
    }

    override val contactsFlow: Flow<List<ContactEntity>> = db.contactDao().getAllContacts()

    override val allRawContactsFlow: Flow<List<ContactEntity>> = db.contactDao().getAllContactEntitiesFlow()

    override val pendingFriendRequestsFlow: Flow<List<ContactEntity>> = db.contactDao().getPendingFriendRequests()

    override val pendingOutgoingRequestsFlow: Flow<List<ContactEntity>> = db.contactDao().getPendingOutgoingRequests()

    override val blockedContactsFlow: Flow<List<ContactEntity>> = db.contactDao().getBlockedContacts()

    override val appLockEnabledFlow: Flow<Boolean> = preferencesRepository.appLockEnabledFlow
    override val darkModePrefFlow: Flow<String> = preferencesRepository.darkModePrefFlow
    override val appLanguageFlow: Flow<String> = preferencesRepository.appLanguageFlow
    override val notifPublicEnabledFlow: Flow<Boolean> = preferencesRepository.notifPublicEnabledFlow
    override val notifPrivateEnabledFlow: Flow<Boolean> = preferencesRepository.notifPrivateEnabledFlow
    override val notifSoundEnabledFlow: Flow<Boolean> = preferencesRepository.notifSoundEnabledFlow

    override val meshTransmitPowerFlow: Flow<String> = preferencesRepository.meshTransmitPowerFlow
    override val meshBatteryModeFlow: Flow<String> = preferencesRepository.meshBatteryModeFlow
    override val autoResponderMessageFlow: Flow<String?> = preferencesRepository.autoResponderMessageFlow
    override val autoGpsBroadcastFlow: Flow<Boolean> = preferencesRepository.autoGpsBroadcastFlow
    override val showOnMapEnabledFlow: Flow<Boolean> = preferencesRepository.showOnMapEnabledFlow
    override val gpsIntervalMinutesFlow: Flow<Int> = preferencesRepository.gpsIntervalMinutesFlow
    override val messageExpirationDaysFlow: Flow<Int> = preferencesRepository.messageExpirationDaysFlow
    override val pinnedChatPartnerIdsFlow: Flow<Set<String>> = preferencesRepository.pinnedChatPartnerIdsFlow
    override val deletedMessageIdsFlow: Flow<Set<String>> = preferencesRepository.deletedMessageIdsFlow

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun getPrivateMessagesFlow(contactId: String): Flow<List<MeshMessage>> {
        val cloudUidFlow = cloudRepository?.currentAuthUidFlow() ?: flowOf(null)
        return combine(userProfileFlow, cloudUidFlow) { user, cloudUid -> user to cloudUid }
            .flatMapLatest { (user, cloudUid) ->
                if (user.id.isBlank() && cloudUid.isNullOrBlank()) {
                    flowOf(emptyList())
                } else {
                    val myDisplayUid = formatDisplayUid(user.id).takeIf { it != "FC-00000000" }.orEmpty()
                    val myCloudDisplayUid = formatDisplayUid(cloudUid.orEmpty()).takeIf { it != "FC-00000000" }.orEmpty()
                    val contactDisplayUid = formatDisplayUid(contactId).takeIf { it != "FC-00000000" }.orEmpty()
                    val myPrefix = user.id.trim().takeIf { it.length >= 8 }?.take(8).orEmpty()
                    val myCloudPrefix = cloudUid.orEmpty().trim().takeIf { it.length >= 8 }?.take(8).orEmpty()
                    val contactPrefix = contactId.trim().takeIf { it.length >= 8 }?.take(8).orEmpty()
                    db.messageDao().getPrivateMessages(
                        myId = user.id,
                        contactId = contactId,
                        myAltId = myDisplayUid,
                        contactAltId = contactDisplayUid,
                        myCloudId = cloudUid.orEmpty(),
                        myCloudAltId = myCloudDisplayUid,
                        myPrefix = myPrefix,
                        contactPrefix = contactPrefix,
                        myCloudPrefix = myCloudPrefix
                    ).map { list ->
                        list.map { it.toDomain() }
                            .filter {
                                it.type != MessageType.WALKIE_TALKIE &&
                                it.type != MessageType.FRIEND_REQUEST &&
                                it.type != MessageType.FRIEND_ACCEPT &&
                                it.type != MessageType.ROUTING_PING &&
                                !it.content.startsWith("PTT_FRAME:") &&
                                !it.content.startsWith("DELETE_MSG:") &&
                                !it.content.startsWith("REACTION") &&
                                !it.content.contains("|PK:")
                            }
                    }
                }
            }
    }

    init {
        // Purge historical control messages on startup
        scope.launch {
            try {
                db.messageDao().purgeControlMessages()
            } catch (_: Exception) {}
        }

        // Observe incoming BLE mesh messages and save to Room
        scope.launch {
            meshManager.incomingMessages.collect { meshMessage ->
                saveIncomingMessageToLocalDb(meshMessage)

                // Critical SOS Alarm Trigger
                if (meshMessage.isCriticalSos && meshMessage.type == MessageType.SOS_BEACON) {
                    playCriticalSosAlarm()
                }

                // Auto-Responder logic (supports both plain TEXT and E2EE PRIVATE_ENCRYPTED)
                maybeTriggerAutoResponder(meshMessage, viaCloud = false)

                // Process Live Location Updates
                if (meshMessage.type == MessageType.LOCATION && meshMessage.latitude != null && meshMessage.longitude != null) {
                    val existingDevice = db.meshDeviceDao().getMeshDeviceById(meshMessage.senderId)
                    if (existingDevice != null) {
                        db.meshDeviceDao().insertOrUpdateDevice(
                            existingDevice.copy(
                                latitude = meshMessage.latitude,
                                longitude = meshMessage.longitude,
                                lastSeen = meshMessage.timestamp
                            )
                        )
                    }
                }
            }
        }

        // Observe incoming Public Cloud messages (long-distance internet) and save to Room
        scope.launch {
            try {
                cloudRepository?.getCloudMessagesFlow()?.collect { cloudMsgs ->
                    cloudMsgs.forEach { cloudMsg ->
                        if (cloudMsg.recipientId.isNullOrBlank()) {
                            saveIncomingMessageToLocalDb(cloudMsg)
                        }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("MeshRepositoryImpl", "Error observing public cloud messages", e)
            }
        }

        // Observe incoming Private Cloud messages (long-distance internet) and save to Room
        scope.launch {
            try {
                cloudRepository?.getPrivateCloudMessagesFlow()?.collect { cloudMsgs ->
                    cloudMsgs.forEach { cloudMsg ->
                        if (!cloudMsg.recipientId.isNullOrBlank()) {
                            val alreadySaved = db.messageDao().exists(cloudMsg.id)
                            saveIncomingMessageToLocalDb(cloudMsg)
                            if (!alreadySaved &&
                                cloudMsg.type != MessageType.SYSTEM &&
                                !cloudMsg.content.startsWith("REACTION:") &&
                                !cloudMsg.content.startsWith("DELETE_MSG:")
                            ) {
                                maybeTriggerAutoResponder(cloudMsg, viaCloud = true)
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("MeshRepositoryImpl", "Error observing private cloud messages", e)
            }
        }

        // Observe deleted cloud accounts & authoritative directory to purge deleted users from local Room Contact List
        scope.launch {
            try {
                cloudRepository?.observeAccountDirectorySyncFlow()?.collect { syncState ->
                    if (syncState.deletedUids.isNotEmpty()) {
                        deletedCloudUidsSet.addAll(syncState.deletedUids)
                    }
                    val myLocalId = cachedUserProfileState.value.id.trim()
                    val myCloudUid = cloudRepository.currentAuthUid.orEmpty().trim()
                    val localContacts = db.contactDao().getAllContactsList()
                    localContacts.forEach { contact ->
                        val cid = contact.id.trim()
                        if (cid.isEmpty() || cid == myLocalId || (myCloudUid.isNotEmpty() && cid == myCloudUid)) {
                            return@forEach
                        }
                        val explicitlyDeleted = isDeletedCloudUid(cid)
                        val missingFromAuthoritativeDir = syncState.isDirectoryAuthoritative &&
                            isLikelyFirebaseUid(cid) &&
                            cid !in syncState.activeOrRegisteredUids &&
                            !isDeviceConnectedOnLocalMesh(cid)
                        if (explicitlyDeleted || missingFromAuthoritativeDir) {
                            deletedCloudUidsSet.add(cid)
                            db.contactDao().deleteContactById(contact.id)
                        }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("MeshRepositoryImpl", "Error syncing deleted cloud accounts", e)
            }
        }

        // Observe incoming Online Cloud Friend Requests and sync into Room
        scope.launch {
            try {
                cloudRepository?.observeIncomingCloudFriendRequests()?.collect { requests ->
                    requests.forEach { req ->
                        if (req.senderId.isBlank() || isDeletedCloudUid(req.senderId)) return@forEach
                        when (req.status) {
                            "pending" -> {
                                val existing = db.contactDao().getContactById(req.senderId)
                                val isBrandNew = existing == null
                                if (existing == null || existing.isPendingRequest) {
                                    db.contactDao().insertOrUpdateContact(
                                        ContactEntity(
                                            id = req.senderId,
                                            name = req.senderName,
                                            username = "@${req.senderName.lowercase().replace(" ", "_")}",
                                            lastSeenTimestamp = req.timestamp,
                                            isPendingRequest = true,
                                            isOutgoingRequest = false,
                                            photoUrl = req.senderPhotoUrl ?: existing?.photoUrl,
                                            publicKey = req.senderPublicKey ?: existing?.publicKey
                                        )
                                    )
                                    if (isBrandNew) {
                                        val notifEnabled = notifPrivateEnabledFlow.first()
                                        val soundEnabled = notifSoundEnabledFlow.first()
                                        com.visentastudio.fichat.data.notification.ChatNotificationHelper.showFriendRequestNotification(
                                            context = context,
                                            senderId = req.senderId,
                                            senderName = req.senderName,
                                            notifEnabled = notifEnabled,
                                            soundEnabled = soundEnabled
                                        )
                                    }
                                }
                            }
                            "accepted" -> {
                                val existing = db.contactDao().getContactById(req.senderId)
                                db.contactDao().insertOrUpdateContact(
                                    (existing ?: ContactEntity(
                                        id = req.senderId,
                                        name = req.senderName,
                                        username = "@${req.senderName.lowercase().replace(" ", "_")}"
                                    )).copy(
                                        name = req.senderName.ifBlank { existing?.name ?: "FiChat User" },
                                        lastSeenTimestamp = req.timestamp,
                                        isPendingRequest = false,
                                        isOutgoingRequest = false,
                                        photoUrl = req.senderPhotoUrl ?: existing?.photoUrl,
                                        publicKey = req.senderPublicKey ?: existing?.publicKey
                                    )
                                )
                            }
                            "declined" -> {
                                val existing = db.contactDao().getContactById(req.senderId)
                                if (existing != null && existing.isPendingRequest && existing.isOutgoingRequest) {
                                    db.contactDao().deleteContactById(req.senderId)
                                }
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("MeshRepositoryImpl", "Error observing cloud friend requests", e)
            }
        }

        // Automatically backfill missing contact photoUrl in Room from Cloud directory/messages
        scope.launch {
            try {
                cloudRepository?.getCloudUserPhotosFlow()?.collect { photoMap ->
                    if (photoMap.isEmpty()) return@collect
                    val rawContacts = db.contactDao().getAllContactEntitiesFlow().first()
                    rawContacts.forEach { contact ->
                        if (contact.photoUrl.isNullOrBlank() && !isDeletedCloudUid(contact.id)) {
                            val shortUid = formatDisplayUid(contact.id)
                            val nameKey = "name:${contact.name.trim().lowercase()}"
                            val resolved = photoMap[contact.id.trim()]
                                ?: (if (shortUid.isNotBlank() && shortUid != "00000000") photoMap[shortUid] else null)
                                ?: photoMap[nameKey]
                            if (!resolved.isNullOrBlank()) {
                                db.contactDao().insertOrUpdateContact(contact.copy(photoUrl = resolved))
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("MeshRepositoryImpl", "Error backfilling contact photos from cloud", e)
            }
        }

        // Periodic Cloud RTDB auto-cleanup (keeps DB lean for Pro users)
        scope.launch {
            while (true) {
                delay(15.seconds)
                try {
                    if (networkMonitor.isOnline.value && cloudRepository?.isSignedIn == true) {
                        val days = messageExpirationDaysFlow.first().takeIf { it > 0 } ?: 7
                        cloudRepository.cleanupOldCloudData(maxAgeDays = days.coerceAtMost(14), maxPublicMessages = 100)
                    }
                } catch (_: Exception) {}
                delay(6L * 60L * 60L * 1000L) // Run every 6 hours
            }
        }

        // Update BLE Self Identity
        scope.launch {
            userProfileFlow.collect { currentUser ->
                if (currentUser.id.isNotBlank()) {
                    meshManager.updateSelfIdentity(currentUser.id, currentUser.name)
                }
            }
        }

        // Observe deleted conversations map
        scope.launch {
            preferencesRepository.deletedConversationsMapFlow.collect { map ->
                deletedConversationsMap.clear()
                deletedConversationsMap.putAll(map)
            }
        }

        // Cleanup Expired Messages Periodically
        scope.launch {
            while (true) {
                try {
                    val days = messageExpirationDaysFlow.first()
                    if (days > 0) {
                        val maxAgeMillis = days * 24L * 60L * 60L * 1000L
                        db.messageDao().deleteExpiredMessages(System.currentTimeMillis(), maxAgeMillis)
                    }
                } catch (_: Exception) {}
                delay(60.seconds)
            }
        }

        // Location Broadcasting (respects both Auto GPS toggle and Show on Map privacy toggle)
        scope.launch {
            combine(
                autoGpsBroadcastFlow,
                gpsIntervalMinutesFlow,
                showOnMapEnabledFlow
            ) { auto, interval, showOnMap ->
                Triple(auto, interval, showOnMap)
            }.collect { (auto, interval, showOnMap) ->
                while (auto && showOnMap && isLocationEnabled() && hasLocationPermissions()) {
                    delay((interval * 60 * 1000).toLong())
                    broadcastCurrentLocation()
                }
            }
        }
    }

    private fun maybeTriggerAutoResponder(incomingMsg: MeshMessage, viaCloud: Boolean) {
        if (incomingMsg.type != MessageType.TEXT && incomingMsg.type != MessageType.PRIVATE_ENCRYPTED) return
        val recipientTrim = (incomingMsg.recipientId ?: "").trim()
        val senderTrim = incomingMsg.senderId.trim()
        if (recipientTrim.isEmpty() || senderTrim.isEmpty()) return

        // Only auto-reply to fresh live messages (within 2 minutes) so historical sync never triggers spam
        val now = System.currentTimeMillis()
        if (incomingMsg.timestamp > 0L && (now - incomingMsg.timestamp) > 120_000L) return

        val currentUser = cachedUserProfileState.value
        val myUidTrim = currentUser.id.trim()
        val myCloudUid = cloudRepository?.currentAuthUid.orEmpty().trim()
        fun matchesSelf(id: String): Boolean {
            if (id.isEmpty()) return false
            if (myUidTrim.isNotEmpty() && (id == myUidTrim ||
                    (id.length >= 8 && myUidTrim.length >= 8 && id.take(8) == myUidTrim.take(8)) ||
                    (formatDisplayUid(id) != "FC-00000000" && formatDisplayUid(id) == formatDisplayUid(myUidTrim)))) {
                return true
            }
            if (myCloudUid.isNotEmpty() && (id == myCloudUid ||
                    (id.length >= 8 && myCloudUid.length >= 8 && id.take(8) == myCloudUid.take(8)) ||
                    (formatDisplayUid(id) != "FC-00000000" && formatDisplayUid(id) == formatDisplayUid(myCloudUid)))) {
                return true
            }
            return false
        }

        if (matchesSelf(senderTrim) || !matchesSelf(recipientTrim)) return
        if (!autoRepliedMessageIds.add(incomingMsg.id)) return

        scope.launch {
            try {
                val autoReplyContent = autoResponderMessageFlow.first()?.trim()
                if (autoReplyContent.isNullOrBlank()) return@launch

                val senderContact = db.contactDao().getContactById(senderTrim)
                if (senderContact?.isBlocked == true) return@launch

                val crypto = com.visentastudio.fichat.data.security.CryptoManager()
                val senderPubKey = senderContact?.publicKey?.takeIf { it.isNotBlank() }
                    ?: runCatching { crypto.extractEmbeddedSenderPublicKey(incomingMsg.content) }.getOrNull()
                val plainIncoming = if (incomingMsg.type == MessageType.PRIVATE_ENCRYPTED) {
                    runCatching { crypto.decryptMessage(incomingMsg.content, senderPubKey.orEmpty()) }
                        .getOrDefault(incomingMsg.content)
                } else {
                    incomingMsg.content
                }
                if (plainIncoming.startsWith("[Auto-Reply]", ignoreCase = true)) return@launch

                // Anti-loop cooldown: at most 1 auto-reply per sender every 60 seconds
                val lastSentAt = lastAutoReplyBySender[senderTrim] ?: 0L
                val sendNow = System.currentTimeMillis()
                if (sendNow - lastSentAt < 60_000L) return@launch
                lastAutoReplyBySender[senderTrim] = sendNow

                delay(1500)

                val replyPlain = "[Auto-Reply] $autoReplyContent"
                val shouldEncrypt = incomingMsg.type == MessageType.PRIVATE_ENCRYPTED && !senderPubKey.isNullOrBlank()
                val outgoingType = if (shouldEncrypt) MessageType.PRIVATE_ENCRYPTED else MessageType.TEXT
                val outgoingContent = if (shouldEncrypt) {
                    runCatching { crypto.encryptMessage(replyPlain, senderPubKey!!) }.getOrDefault(replyPlain)
                } else {
                    replyPlain
                }

                val sentMsg = sendMessage(
                    content = outgoingContent,
                    replyToMessage = incomingMsg,
                    type = outgoingType,
                    isCloud = false,
                    recipientId = senderTrim
                )

                val shouldSendCloud = (viaCloud || !isDeviceConnectedOnLocalMesh(senderTrim)) &&
                    cloudRepository != null &&
                    cloudRepository.isSignedIn &&
                    networkMonitor.isOnline.value
                if (shouldSendCloud) {
                    val user = cachedUserProfileState.value.takeIf { it.id.isNotBlank() } ?: userProfileFlow.first()
                    val photoUrl = user.photoUrl?.takeIf { it.isNotBlank() } ?: cloudRepository?.currentAuthPhotoUrl
                    cloudRepository?.sendCloudMessage(
                        sentMsg.copy(
                            isCloud = true,
                            senderPhotoUrl = photoUrl
                        )
                    )
                }
            } catch (e: Exception) {
                android.util.Log.w("MeshRepositoryImpl", "Auto-responder failed", e)
            }
        }
    }

    private fun playCriticalSosAlarm() {
        try {
            val alarmUri = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_ALARM)
            val ringtone = android.media.RingtoneManager.getRingtone(context, alarmUri)
            if (ringtone != null && !ringtone.isPlaying) {
                ringtone.play()
                // Auto stop after 10 seconds to avoid infinite ringing if user doesn't notice
                scope.launch {
                    delay(10000)
                    if (ringtone.isPlaying) ringtone.stop()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private suspend fun saveIncomingMessageToLocalDb(meshMessage: MeshMessage) {
        if (deletedMessageIdsSet.contains(meshMessage.id)) {
            return
        }

        val currentUser = userProfileFlow.first()

        // Check if sender is blocked
        val senderContact = db.contactDao().getContactById(meshMessage.senderId)
        if (senderContact?.isBlocked == true) {
            return
        }

        // Handle incoming Delete Message Command
        if (meshMessage.type == MessageType.SYSTEM && meshMessage.content.startsWith("DELETE_MSG:")) {
            val targetMsgId = meshMessage.content.removePrefix("DELETE_MSG:").trim()
            if (targetMsgId.isNotBlank()) {
                val existingTarget = db.messageDao().getMessageById(targetMsgId)
                val senderClean = meshMessage.senderId.trim()
                val senderShort = formatDisplayUid(senderClean)
                val canDelete = existingTarget == null ||
                    existingTarget.senderId.trim() == senderClean ||
                    (senderShort != "FC-00000000" && formatDisplayUid(existingTarget.senderId) == senderShort)
                if (canDelete) {
                    deletedMessageIdsSet.add(targetMsgId)
                    scope.launch {
                        preferencesRepository.recordDeletedMessageId(targetMsgId)
                    }
                    db.messageDao().deleteMessageById(targetMsgId)
                }
            }
            return
        }

        // Handle incoming Delivery Receipt (Read ACK)
        if (meshMessage.type == MessageType.SYSTEM && meshMessage.content.startsWith("READ_ACK:")) {
            val targetMsgId = meshMessage.content.removePrefix("READ_ACK:").trim()
            if (targetMsgId.isNotBlank()) {
                val existing = db.messageDao().getMessageById(targetMsgId)
                if (existing != null && existing.seenTimestamp == null) {
                    db.messageDao().markMessageAsSeen(targetMsgId, meshMessage.timestamp)
                }
            }
            return
        }

        // Handle incoming Routing Ping / Pong packets for real Mesh RTT measurement
        if (meshMessage.type == MessageType.ROUTING_PING) {
            val content = meshMessage.content.trim()
            val myProfile = userProfileFlow.first()
            val myId = myProfile.id
            if (content.startsWith("PING:")) {
                val parts = content.split(":")
                if (parts.size >= 3 && meshMessage.senderId != myId) {
                    val pingId = parts[1]
                    val sentTs = parts[2]
                    val pongMsg = MeshMessage(
                        id = UUID.randomUUID().toString(),
                        senderId = myId,
                        senderName = myProfile.name,
                        content = "PONG:$pingId:$sentTs",
                        timestamp = System.currentTimeMillis(),
                        type = MessageType.ROUTING_PING,
                        recipientId = meshMessage.senderId
                    )
                    meshManager.sendMessage(pongMsg)
                }
            } else if (content.startsWith("PONG:")) {
                val parts = content.split(":")
                if (parts.size >= 3) {
                    val pingId = parts[1]
                    val sentTs = parts[2].toLongOrNull()
                    if (sentTs != null) {
                        val rttMs = (System.currentTimeMillis() - sentTs).coerceAtLeast(1L)
                        activePingSessions[pingId]?.let { sessionMap ->
                            val responderId = meshMessage.senderId.trim()
                            if (responderId.isNotBlank()) {
                                sessionMap[responderId] = rttMs
                                val shortId = formatDisplayUid(responderId)
                                if (shortId != "FC-00000000") {
                                    sessionMap[shortId] = rttMs
                                }
                            }
                        }
                    }
                }
            }
            return
        }

        // Handle incoming Emoji Reaction Command ("REACTION:<targetMsgId>|<emoji>")
        if (meshMessage.content.startsWith("REACTION:")) {
            val payload = meshMessage.content.removePrefix("REACTION:")
            val sepIdx = payload.indexOf('|')
            if (sepIdx > 0) {
                val targetMsgId = payload.substring(0, sepIdx).trim()
                val emoji = payload.substring(sepIdx + 1).trim()
                val reactorId = meshMessage.senderId.trim()
                if (targetMsgId.isNotBlank() && reactorId.isNotBlank()) {
                    val targetMsg = db.messageDao().getMessageById(targetMsgId)
                    if (targetMsg != null) {
                        val updatedReactions = MessageEntity.parseReactions(targetMsg.reactionsJson).toMutableMap()
                        if (emoji.isBlank()) {
                            updatedReactions.remove(reactorId)
                        } else {
                            updatedReactions[reactorId] = emoji
                        }
                        db.messageDao().updateMessageReactions(
                            targetMsgId,
                            MessageEntity.serializeReactions(updatedReactions)
                        )
                    }
                }
            }
            return
        }

        // Handle incoming Decline Friend Command
        if (meshMessage.type == MessageType.SYSTEM && meshMessage.content.startsWith("DECLINE_FRIEND:")) {
            val contactId = meshMessage.senderId
            if (contactId.isNotBlank()) {
                db.contactDao().deleteContactById(contactId)
            }
            return
        }

        // Handle incoming Name Update / Identity Command
        if (meshMessage.type == MessageType.SYSTEM && meshMessage.content.startsWith("NAME_UPDATE:")) {
            val newName = meshMessage.content.removePrefix("NAME_UPDATE:").trim()
            val senderId = meshMessage.senderId
            if (senderId.isNotBlank() && newName.isNotBlank()) {
                val existingContact = db.contactDao().getContactById(senderId)
                if (existingContact != null && existingContact.name != newName) {
                    val updated = existingContact.copy(
                        name = newName,
                        username = "@${newName.lowercase().replace(" ", "_")}"
                    )
                    db.contactDao().insertOrUpdateContact(updated)
                }
            }
            return
        }

        // Handle incoming Automated Location Update Command (For Map Updates, not Chat)
        if (meshMessage.type == MessageType.SYSTEM && meshMessage.content.startsWith("LOCATION_UPDATE:")) {
            val senderId = meshMessage.senderId
            if (senderId.isNotBlank() && meshMessage.latitude != null && meshMessage.longitude != null) {
                val existingDevice = db.meshDeviceDao().getMeshDeviceById(senderId)
                if (existingDevice != null) {
                    db.meshDeviceDao().insertOrUpdateDevice(
                        existingDevice.copy(
                            latitude = meshMessage.latitude,
                            longitude = meshMessage.longitude,
                            lastSeen = meshMessage.timestamp
                        )
                    )
                }
            }
            return
        }

        // Handle incoming Location Hide Command (Clear cached map coordinates for peer)
        if (meshMessage.type == MessageType.SYSTEM && meshMessage.content == "LOCATION_HIDE") {
            val senderId = meshMessage.senderId
            if (senderId.isNotBlank()) {
                val existingDevice = db.meshDeviceDao().getMeshDeviceById(senderId)
                if (existingDevice != null) {
                    db.meshDeviceDao().insertOrUpdateDevice(
                        existingDevice.copy(
                            latitude = null,
                            longitude = null,
                            lastSeen = meshMessage.timestamp
                        )
                    )
                }
            }
            return
        }

        val myUid = currentUser.id.trim()
        val myShortUid = if (myUid.isNotEmpty()) formatDisplayUid(myUid).takeIf { it != "FC-00000000" }.orEmpty() else ""
        val myPrefix = if (myUid.length >= 8) myUid.take(8) else ""
        val myCloudUid = cloudRepository?.currentAuthUid.orEmpty().trim()
        val myCloudShortUid = if (myCloudUid.isNotEmpty()) formatDisplayUid(myCloudUid).takeIf { it != "FC-00000000" }.orEmpty() else ""
        val myCloudPrefix = if (myCloudUid.length >= 8) myCloudUid.take(8) else ""

        fun isMe(candidateId: String): Boolean {
            val clean = candidateId.trim()
            if (clean.isEmpty()) return false
            if (myUid.isNotEmpty() && clean == myUid) return true
            if (myCloudUid.isNotEmpty() && clean == myCloudUid) return true
            val cleanShort = formatDisplayUid(clean)
            if (cleanShort != "FC-00000000") {
                if (myShortUid.isNotEmpty() && cleanShort == myShortUid) return true
                if (myCloudShortUid.isNotEmpty() && cleanShort == myCloudShortUid) return true
            }
            // Match 8-character BLE beacon short IDs (e.g. "ID|<uuid.take(8)>|<name>")
            if (clean.length >= 8) {
                val cleanPrefix = clean.take(8)
                if (myPrefix.isNotEmpty() && cleanPrefix == myPrefix) return true
                if (myCloudPrefix.isNotEmpty() && cleanPrefix == myCloudPrefix) return true
            }
            return false
        }

        // Discard messages from conversations that were deleted by user before this message's timestamp
        val partnerId = if (isMe(meshMessage.senderId)) meshMessage.recipientId else meshMessage.senderId
        if (!partnerId.isNullOrBlank()) {
            val deletedAt = deletedConversationsMap[partnerId]
            if (deletedAt != null && meshMessage.timestamp <= deletedAt) {
                return
            }
        }

        val isRecipientMe = !meshMessage.recipientId.isNullOrBlank() && isMe(meshMessage.recipientId)

        // Handle incoming Friend Request
        if (meshMessage.type == MessageType.FRIEND_REQUEST && isRecipientMe) {
            if (isDeletedCloudUid(meshMessage.senderId)) return
            val existing = db.contactDao().getContactById(meshMessage.senderId)
            val embeddedPubKey = extractPublicKeyFromControlPayload(meshMessage.content)
            val isBrandNew = existing == null
            if (existing == null || existing.isPendingRequest) {
                val contact = ContactEntity(
                    id = meshMessage.senderId,
                    name = meshMessage.senderName,
                    username = "@${meshMessage.senderName.lowercase().replace(" ", "_")}",
                    lastSeenTimestamp = System.currentTimeMillis(),
                    isPendingRequest = true,
                    isOutgoingRequest = false,
                    photoUrl = meshMessage.senderPhotoUrl ?: existing?.photoUrl,
                    publicKey = embeddedPubKey ?: existing?.publicKey
                )
                db.contactDao().insertOrUpdateContact(contact)
                if (isBrandNew) {
                    val notifEnabled = notifPrivateEnabledFlow.first()
                    val soundEnabled = notifSoundEnabledFlow.first()
                    com.visentastudio.fichat.data.notification.ChatNotificationHelper.showFriendRequestNotification(
                        context = context,
                        senderId = meshMessage.senderId,
                        senderName = meshMessage.senderName,
                        notifEnabled = notifEnabled,
                        soundEnabled = soundEnabled
                    )
                }
            } else if (!embeddedPubKey.isNullOrBlank() && existing.publicKey != embeddedPubKey) {
                db.contactDao().insertOrUpdateContact(existing.copy(publicKey = embeddedPubKey))
            }
            return
        }

        // Handle incoming Friend Accept
        if (meshMessage.type == MessageType.FRIEND_ACCEPT && isRecipientMe) {
            if (isDeletedCloudUid(meshMessage.senderId)) return
            val existing = db.contactDao().getContactById(meshMessage.senderId)
            val embeddedPubKey = extractPublicKeyFromControlPayload(meshMessage.content)
            val updated = if (existing != null) {
                existing.copy(
                    isPendingRequest = false,
                    isOutgoingRequest = false,
                    name = if (meshMessage.senderName.isNotBlank() && meshMessage.senderName != "User") meshMessage.senderName else existing.name,
                    photoUrl = meshMessage.senderPhotoUrl ?: existing.photoUrl,
                    publicKey = embeddedPubKey ?: existing.publicKey
                )
            } else {
                val pendingOutList = db.contactDao().getPendingOutgoingRequestsList()
                val matched = pendingOutList.find { it.id == meshMessage.senderId } ?: ContactEntity(
                    id = meshMessage.senderId,
                    name = meshMessage.senderName,
                    username = "@${meshMessage.senderName.lowercase().replace(" ", "_")}",
                    lastSeenTimestamp = System.currentTimeMillis(),
                    isPendingRequest = false,
                    isOutgoingRequest = false,
                    photoUrl = meshMessage.senderPhotoUrl,
                    publicKey = embeddedPubKey
                )
                matched.copy(
                    id = meshMessage.senderId,
                    name = meshMessage.senderName,
                    isPendingRequest = false,
                    isOutgoingRequest = false,
                    photoUrl = meshMessage.senderPhotoUrl ?: matched.photoUrl,
                    publicKey = embeddedPubKey ?: matched.publicKey
                )
            }
            db.contactDao().insertOrUpdateContact(updated)
            return
        }

        // Never persist relayed or non-addressed friend control frames into chat messages
        if (meshMessage.type == MessageType.FRIEND_REQUEST || meshMessage.type == MessageType.FRIEND_ACCEPT) {
            return
        }

        // Auto-learn / refresh sender's E2EE public key from incoming E2E2 private messages & media
        val isE2eeCapableType = meshMessage.type == MessageType.PRIVATE_ENCRYPTED ||
            meshMessage.type == MessageType.IMAGE_FILE ||
            meshMessage.type == MessageType.FILE_ATTACHMENT ||
            meshMessage.type == MessageType.AUDIO_VOICE_NOTE
        if (isE2eeCapableType &&
            !isMe(meshMessage.senderId) &&
            meshMessage.content.startsWith(com.visentastudio.fichat.data.security.CryptoManager.PREFIX_V2)
        ) {
            val senderEmbeddedKey = runCatching {
                com.visentastudio.fichat.data.security.CryptoManager().extractEmbeddedSenderPublicKey(meshMessage.content)
            }.getOrNull()
            if (!senderEmbeddedKey.isNullOrBlank() && !isDeletedCloudUid(meshMessage.senderId)) {
                val existingSender = db.contactDao().getContactById(meshMessage.senderId)
                if (existingSender != null && existingSender.publicKey != senderEmbeddedKey) {
                    db.contactDao().insertOrUpdateContact(existingSender.copy(publicKey = senderEmbeddedKey))
                } else if (existingSender == null && meshMessage.senderId.isNotBlank()) {
                    val safeName = meshMessage.senderName.takeIf { it.isNotBlank() && it != "User" }
                        ?: "User_${meshMessage.senderId.takeLast(4)}"
                    db.contactDao().insertOrUpdateContact(
                        ContactEntity(
                            id = meshMessage.senderId,
                            name = safeName,
                            username = "@${safeName.lowercase().replace(" ", "_")}",
                            lastSeenTimestamp = System.currentTimeMillis(),
                            isPendingRequest = false,
                            isOutgoingRequest = false,
                            photoUrl = meshMessage.senderPhotoUrl,
                            publicKey = senderEmbeddedKey
                        )
                    )
                }
            }
        }

        // Private message isolation check (Store and Forward Relay logic)
        val isPrivateMessage = !meshMessage.recipientId.isNullOrBlank() || meshMessage.type == MessageType.PRIVATE_ENCRYPTED
        if (isPrivateMessage && (myUid.isNotEmpty() || myCloudUid.isNotEmpty())) {
            val recipient = (meshMessage.recipientId ?: "").trim()
            val isForMe = recipient.isEmpty() || isMe(recipient) || isMe(meshMessage.senderId)
            if (!isForMe) {
                // If it's not for us, we DO NOT save it to the local UI database.
                // However, MeshMessageRouter has already forwarded it via BLE if TTL > 1.
                // This acts as the "Relay Node" for true mesh networking!
                return
            }
        }

        // Auto-create / Auto-heal contact for direct messages (never resurrect deleted accounts or strangers from public chat)
        if ((isPrivateMessage || senderContact != null) &&
            !isMe(meshMessage.senderId) &&
            meshMessage.senderId.isNotBlank() &&
            !isDeletedCloudUid(meshMessage.senderId)
        ) {
            val contactName = if (meshMessage.senderName.isNotBlank() && meshMessage.senderName != "User") meshMessage.senderName else "FiChat User"
            val contactToSave = senderContact?.copy(
                name = contactName,
                username = "@${contactName.lowercase().replace(" ", "_")}",
                isPendingRequest = false,
                isOutgoingRequest = false,
                photoUrl = meshMessage.senderPhotoUrl?.takeIf { it.isNotBlank() } ?: senderContact.photoUrl
            ) ?: ContactEntity(
                id = meshMessage.senderId,
                name = contactName,
                username = "@${contactName.lowercase().replace(" ", "_")}",
                lastSeenTimestamp = meshMessage.timestamp,
                isPendingRequest = false,
                isOutgoingRequest = false,
                photoUrl = meshMessage.senderPhotoUrl
            )
            db.contactDao().insertOrUpdateContact(contactToSave)
        }

        // Map instant preview packets ("<id>:preview") onto the real message ID so the full photo upgrades the same bubble
        val isPreviewPacket = meshMessage.content.startsWith("PREVIEW:")
        val effectiveMessage = if (isPreviewPacket && meshMessage.id.endsWith(":preview")) {
            meshMessage.copy(id = meshMessage.id.removeSuffix(":preview"))
        } else {
            meshMessage
        }

        if (db.messageDao().exists(effectiveMessage.id)) {
            val existing = db.messageDao().getMessageById(effectiveMessage.id)
            if (existing != null) {
                // Upgrade blurred preview to full crisp image in place
                if (existing.content.startsWith("PREVIEW:") && !isPreviewPacket && effectiveMessage.content.isNotBlank()) {
                    db.messageDao().updateMessageContent(effectiveMessage.id, effectiveMessage.content)
                }
                val incomingReactions = MessageEntity.serializeReactions(effectiveMessage.reactions)
                if (existing.reactionsJson != incomingReactions) {
                    db.messageDao().updateMessageReactions(effectiveMessage.id, incomingReactions)
                }
            }
            return
        }

        val maxTsInDb = db.messageDao().getLatestTimestamp() ?: 0L
        val now = System.currentTimeMillis()
        val validMaxTs = if (maxTsInDb <= now + 60_000L) maxTsInDb else now
        val safeTs = if (!isMe(effectiveMessage.senderId) && effectiveMessage.timestamp <= validMaxTs) {
            validMaxTs + 1L
        } else {
            effectiveMessage.timestamp
        }

        val safeMessage = effectiveMessage.copy(timestamp = safeTs)
        db.messageDao().insertMessage(MessageEntity.fromDomain(safeMessage))

        // Trigger WhatsApp-style heads-up notification for incoming messages
        if (!isMe(safeMessage.senderId) && safeMessage.type != MessageType.SYSTEM && safeMessage.type != MessageType.ROUTING_PING) {
            try {
                val notifPublicEnabled = preferencesRepository.notifPublicEnabledFlow.first()
                val notifPrivateEnabled = preferencesRepository.notifPrivateEnabledFlow.first()
                val notifSoundEnabled = preferencesRepository.notifSoundEnabledFlow.first()

                val isPrivate = !safeMessage.recipientId.isNullOrBlank() || safeMessage.type == MessageType.PRIVATE_ENCRYPTED
                val isAllowed = if (isPrivate) notifPrivateEnabled else notifPublicEnabled

                com.visentastudio.fichat.data.notification.ChatNotificationHelper.showIncomingMessageNotification(
                    context = context,
                    message = safeMessage,
                    currentUserId = currentUser.id,
                    notifEnabled = isAllowed,
                    soundEnabled = notifSoundEnabled
                )
            } catch (e: Exception) {
                android.util.Log.e("MeshRepositoryImpl", "Error triggering notification", e)
            }
        }
    }

    override suspend fun sendMessage(
        content: String,
        replyToMessage: MeshMessage?,
        type: MessageType,
        isCloud: Boolean,
        recipientId: String?,
        isSelfDestruct: Boolean,
        isCriticalSos: Boolean
    ): MeshMessage {
        val user = cachedUserProfileState.value.takeIf { it.id.isNotBlank() } ?: userProfileFlow.first()
        val currentTs = System.currentTimeMillis()
        val finalTs = if (replyToMessage != null && currentTs <= replyToMessage.timestamp) {
            replyToMessage.timestamp + 1000L
        } else {
            currentTs
        }

        val isOnline = networkMonitor.isOnline.value

        val newMessage = MeshMessage(
            id = UUID.randomUUID().toString(),
            senderId = user.id,
            senderName = user.name,
            content = content,
            timestamp = finalTs,
            type = type,
            recipientId = recipientId,
            replyToId = replyToMessage?.id,
            replyToSenderName = replyToMessage?.senderName?.ifBlank { null } ?: if (replyToMessage != null) "Pengguna" else null,
            replyToContent = replyToMessage?.content,
            isSelfDestruct = isSelfDestruct,
            senderPhotoUrl = user.photoUrl,
            isCloud = isCloud,
            isCriticalSos = isCriticalSos
        )

        // Save locally & broadcast via BLE Mesh (+ LoRa Radio if connected)
        db.messageDao().insertMessage(MessageEntity.fromDomain(newMessage))
        meshManager.sendMessage(newMessage)
        if (!isCloud) {
            bridgeOutboundToLora(newMessage)
        }

        // Only send to Cloud if explicitly requested as a Cloud message (isCloud == true)
        if (isCloud && isOnline && cloudRepository != null) {
            scope.launch {
                try {
                    cloudRepository.sendCloudMessage(newMessage)
                } catch (_: Exception) {}
            }
        }

        return newMessage
    }

    override suspend fun sendVoiceNote(
        base64Audio: String,
        replyToMessage: MeshMessage?,
        recipientId: String?,
        isSelfDestruct: Boolean
    ): MeshMessage {
        val user = userProfileFlow.first()
        val currentTs = System.currentTimeMillis()
        val finalTs = if (replyToMessage != null && currentTs <= replyToMessage.timestamp) {
            replyToMessage.timestamp + 1000L
        } else {
            currentTs
        }

        val newMessage = MeshMessage(
            id = UUID.randomUUID().toString(),
            senderId = user.id,
            senderName = user.name,
            content = base64Audio,
            timestamp = finalTs,
            type = MessageType.AUDIO_VOICE_NOTE,
            recipientId = recipientId,
            replyToId = replyToMessage?.id,
            replyToSenderName = replyToMessage?.senderName?.ifBlank { null } ?: if (replyToMessage != null) "Pengguna" else null,
            replyToContent = replyToMessage?.content,
            isSelfDestruct = isSelfDestruct,
            senderPhotoUrl = user.photoUrl,
            isCloud = false
        )

        db.messageDao().insertMessage(MessageEntity.fromDomain(newMessage))
        meshManager.sendMessage(newMessage)

        return newMessage
    }

    override fun sendPttAudioFrame(
        content: String,
        senderId: String,
        senderName: String,
        recipientId: String?
    ): MeshMessage {
        val newMessage = MeshMessage(
            id = UUID.randomUUID().toString(),
            senderId = senderId,
            senderName = senderName,
            recipientId = recipientId,
            content = content,
            timestamp = System.currentTimeMillis(),
            type = MessageType.WALKIE_TALKIE
        )

        meshManager.sendPttAudioFrame(newMessage)

        return newMessage
    }

    private fun bridgeOutboundToLora(message: MeshMessage) {
        val lora = loraHardwareManager ?: return
        if (!lora.isConnected.value) return

        val typeCode = when (message.type) {
            MessageType.TEXT -> "T"
            MessageType.PRIVATE_ENCRYPTED -> "P"
            MessageType.LOCATION -> "L"
            MessageType.SOS_BEACON -> "S"
            else -> return
        }

        val safeId = message.id.replace("|", "").take(12)
        val safeSenderId = message.senderId.replace("|", "").take(24)
        val safeSenderName = message.senderName.replace("|", "/").replace("\n", " ").replace("\r", " ").take(24)
        val safeRecipientId = (message.recipientId ?: "").replace("|", "").take(24)
        val safeContent = message.content.replace("\n", " ").replace("\r", " ")

        val header = "FC1|$typeCode|$safeId|$safeSenderId|$safeSenderName|$safeRecipientId|"
        val maxFrameBytes = 220
        val headerBytes = header.toByteArray(Charsets.UTF_8)
        val remainingBytes = (maxFrameBytes - headerBytes.size).coerceAtLeast(0)
        if (remainingBytes == 0) return

        // Trim content cleanly at character boundaries so UTF-8 payload stays within LoRa MTU
        val contentBuilder = StringBuilder()
        var usedBytes = 0
        for (ch in safeContent) {
            val chBytes = ch.toString().toByteArray(Charsets.UTF_8).size
            if (usedBytes + chBytes > remainingBytes) break
            contentBuilder.append(ch)
            usedBytes += chBytes
        }

        val frameBytes = (header + contentBuilder.toString()).toByteArray(Charsets.UTF_8)
        lora.sendPacket(frameBytes)
    }

    private suspend fun handleIncomingLoraPacket(rawBytes: ByteArray) {
        if (rawBytes.isEmpty()) return
        val decoded = rawBytes.toString(Charsets.UTF_8).trim()
        if (decoded.isBlank()) return
        // Ignore radio AT command echoes or hardware preset acknowledgements
        if (decoded.startsWith("AT+") || decoded.startsWith("PRESET:") || decoded.equals("OK", ignoreCase = true) || decoded.equals("ERROR", ignoreCase = true)) {
            return
        }

        val incomingMsg: MeshMessage = if (decoded.startsWith("FC1|")) {
            val parts = decoded.split("|", limit = 7)
            if (parts.size < 7) return
            val typeCode = parts[1]
            val msgIdShort = parts[2].ifBlank { UUID.randomUUID().toString().take(12) }
            val senderId = parts[3].ifBlank { "lora_node" }
            val senderName = parts[4].ifBlank { "LoRa Node" }
            val recipientId = parts[5].takeIf { it.isNotBlank() }
            val content = parts[6]
            if (content.isBlank()) return

            val type = when (typeCode) {
                "P" -> MessageType.PRIVATE_ENCRYPTED
                "L" -> MessageType.LOCATION
                "S" -> MessageType.SOS_BEACON
                else -> MessageType.TEXT
            }

            var lat: Double? = null
            var lon: Double? = null
            if (type == MessageType.LOCATION || content.startsWith("LAT:")) {
                val locParts = content.split("|")
                lat = locParts.find { it.startsWith("LAT:") }?.removePrefix("LAT:")?.toDoubleOrNull()
                lon = locParts.find { it.startsWith("LON:") }?.removePrefix("LON:")?.toDoubleOrNull()
            }

            if (type == MessageType.SOS_BEACON) {
                playCriticalSosAlarm()
            }

            MeshMessage(
                id = "lora_$msgIdShort",
                senderId = senderId,
                senderName = senderName,
                recipientId = recipientId,
                content = content,
                timestamp = System.currentTimeMillis(),
                type = type,
                latitude = lat,
                longitude = lon,
                isCloud = false,
                isCriticalSos = type == MessageType.SOS_BEACON
            )
        } else {
            // Plain-text packet from third-party Meshtastic / LoRa UART radio
            if (!decoded.any { it.isLetterOrDigit() }) return
            MeshMessage(
                id = "lora_raw_${System.currentTimeMillis()}_${decoded.hashCode()}",
                senderId = "lora_radio_node",
                senderName = "LoRa Radio",
                content = "[LoRa] $decoded",
                timestamp = System.currentTimeMillis(),
                type = MessageType.TEXT,
                isCloud = false
            )
        }

        try {
            saveIncomingMessageToLocalDb(incomingMsg)
        } catch (e: Exception) {
            android.util.Log.w("MeshRepositoryImpl", "Failed to save incoming LoRa packet", e)
        }
    }

    private fun isDeviceConnectedOnLocalMesh(targetId: String): Boolean {
        val cleanTarget = targetId.trim()
        if (cleanTarget.isEmpty()) return false
        val targetShort = formatDisplayUid(cleanTarget)
        return meshManager.connectedDevices.value.any { dev ->
            if (!dev.isConnected || dev.isCloud) return@any false
            val devId = dev.id.trim()
            devId == cleanTarget ||
                (devId.length >= 8 && cleanTarget.length >= 8 &&
                    (devId.startsWith(cleanTarget) || cleanTarget.startsWith(devId) || devId.take(8) == cleanTarget.take(8))) ||
                (targetShort != "FC-00000000" && formatDisplayUid(devId) == targetShort)
        }
    }

    private fun resolveFallbackLastKnownLocation(): android.location.Location? {
        return try {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? android.location.LocationManager ?: return null
            val gps = runCatching { lm.getLastKnownLocation(android.location.LocationManager.GPS_PROVIDER) }.getOrNull()
            val net = runCatching { lm.getLastKnownLocation(android.location.LocationManager.NETWORK_PROVIDER) }.getOrNull()
            val passive = runCatching { lm.getLastKnownLocation(android.location.LocationManager.PASSIVE_PROVIDER) }.getOrNull()
            listOfNotNull(gps, net, passive).maxByOrNull { it.time }
        } catch (_: SecurityException) {
            null
        }
    }

    private fun dispatchLocationMessage(location: android.location.Location, recipientId: String?) {
        scope.launch {
            val content = "LAT:${location.latitude}|LON:${location.longitude}"
            val user = cachedUserProfileState.value.takeIf { it.id.isNotBlank() } ?: userProfileFlow.first()
            val resolvedPhotoUrl = user.photoUrl?.takeIf { it.isNotBlank() } ?: cloudRepository?.currentAuthPhotoUrl
            val newMessage = MeshMessage(
                id = UUID.randomUUID().toString(),
                senderId = user.id,
                senderName = user.name,
                content = content,
                timestamp = System.currentTimeMillis(),
                type = MessageType.LOCATION,
                recipientId = recipientId,
                latitude = location.latitude,
                longitude = location.longitude,
                senderPhotoUrl = resolvedPhotoUrl
            )
            db.messageDao().insertMessage(MessageEntity.fromDomain(newMessage))
            meshManager.sendMessage(newMessage)
            bridgeOutboundToLora(newMessage)

            // Deliver private chat location via Cloud RTDB when partner is remote (not on local BLE Mesh)
            if (!recipientId.isNullOrBlank() &&
                cloudRepository != null &&
                cloudRepository.isSignedIn &&
                networkMonitor.isOnline.value &&
                !isDeviceConnectedOnLocalMesh(recipientId)
            ) {
                try {
                    cloudRepository.sendCloudMessage(newMessage.copy(isCloud = true))
                } catch (_: Exception) {}
            }
        }
    }

    override suspend fun sendLocationMessage(recipientId: String?) {
        if (!hasLocationPermissions() || !isLocationEnabled()) return
        try {
            val fusedLocationClient = com.google.android.gms.location.LocationServices.getFusedLocationProviderClient(context)
            fusedLocationClient.lastLocation
                .addOnSuccessListener { location ->
                    val resolved = location ?: resolveFallbackLastKnownLocation()
                    if (resolved != null) {
                        dispatchLocationMessage(resolved, recipientId)
                    }
                }
                .addOnFailureListener {
                    val fallback = resolveFallbackLastKnownLocation()
                    if (fallback != null) {
                        dispatchLocationMessage(fallback, recipientId)
                    }
                }
        } catch (_: SecurityException) {}
    }

    override suspend fun markMessageAsSeen(messageId: String) {
        val message = db.messageDao().getMessageById(messageId)
        if (message != null && message.seenTimestamp == null) {
            val now = System.currentTimeMillis()
            db.messageDao().markMessageAsSeen(messageId, now)
            
            // Broadcast Delivery Receipt (Read ACK) back to sender over Mesh
            val user = userProfileFlow.first()
            if (message.senderId != user.id) {
                val ackMsg = MeshMessage(
                    id = UUID.randomUUID().toString(),
                    senderId = user.id,
                    senderName = user.name,
                    content = "READ_ACK:$messageId",
                    timestamp = now,
                    type = MessageType.SYSTEM,
                    recipientId = message.senderId // Route directly back to original sender
                )
                meshManager.sendMessage(ackMsg)
            }
        }
    }

    override suspend fun markConversationAsSeen(partnerId: String) {
        val now = System.currentTimeMillis()
        db.messageDao().markConversationAsSeen(partnerId, now)
    }

    override suspend fun toggleMessageReaction(
        targetMessageId: String,
        emoji: String,
        recipientId: String?,
        isCloud: Boolean,
        currentReactions: Map<String, String>
    ) {
        val cleanTargetId = targetMessageId.trim()
        val cleanEmoji = emoji.trim()
        if (cleanTargetId.isBlank() || cleanEmoji.isBlank()) return

        val user = cachedUserProfileState.value.takeIf { it.id.isNotBlank() }
            ?: preferencesRepository.userProfileFlow.first()
        val cloudUid = cloudRepository?.currentAuthUid?.trim().orEmpty()
        val cleanRecipient = recipientId?.trim()?.takeIf { it.isNotBlank() }

        val existingEntity = db.messageDao().getMessageById(cleanTargetId)
        val mergedReactions = if (existingEntity != null) {
            MessageEntity.parseReactions(existingEntity.reactionsJson).toMutableMap()
        } else {
            currentReactions.toMutableMap()
        }

        val actorId = when {
            isCloud && cloudUid.isNotBlank() -> cloudUid
            cleanRecipient != null && cloudUid.isNotBlank() && !isDeviceConnectedOnLocalMesh(cleanRecipient) -> cloudUid
            else -> user.id.ifBlank { cloudUid }
        }
        if (actorId.isBlank()) return

        val previousEmoji = mergedReactions[actorId]
            ?: mergedReactions[user.id]
            ?: cloudUid.takeIf { it.isNotBlank() }?.let { mergedReactions[it] }
        val nextEmoji = if (previousEmoji == cleanEmoji) "" else cleanEmoji

        if (user.id.isNotBlank()) mergedReactions.remove(user.id)
        if (cloudUid.isNotBlank()) mergedReactions.remove(cloudUid)
        if (nextEmoji.isNotBlank()) {
            mergedReactions[actorId] = nextEmoji
        }

        if (existingEntity != null) {
            db.messageDao().updateMessageReactions(
                cleanTargetId,
                MessageEntity.serializeReactions(mergedReactions)
            )
        }

        val controlPayload = "REACTION:$cleanTargetId|$nextEmoji"
        if (isCloud) {
            cloudRepository?.sendCloudReaction(
                targetMessageId = cleanTargetId,
                emoji = nextEmoji,
                recipientId = null,
                senderName = user.name
            )
        } else if (cleanRecipient != null) {
            // Send via BLE Mesh so nearby offline devices receive the reaction immediately
            val meshControlMsg = MeshMessage(
                id = UUID.randomUUID().toString(),
                senderId = user.id.ifBlank { actorId },
                senderName = user.name.ifBlank { "FiChat User" },
                content = controlPayload,
                timestamp = System.currentTimeMillis(),
                type = MessageType.SYSTEM,
                recipientId = cleanRecipient
            )
            meshManager.sendMessage(meshControlMsg)

            // Also sync via Cloud RTDB when signed in and peer is remote or message originated via cloud
            val shouldSyncCloud = cloudRepository?.isSignedIn == true &&
                (!isDeviceConnectedOnLocalMesh(cleanRecipient) || existingEntity?.isCloud == true)
            if (shouldSyncCloud) {
                cloudRepository?.sendCloudReaction(
                    targetMessageId = cleanTargetId,
                    emoji = nextEmoji,
                    recipientId = cleanRecipient,
                    senderName = user.name
                )
            }
        } else {
            // Offline Mesh Public Chat
            val meshControlMsg = MeshMessage(
                id = UUID.randomUUID().toString(),
                senderId = user.id.ifBlank { actorId },
                senderName = user.name.ifBlank { "FiChat User" },
                content = controlPayload,
                timestamp = System.currentTimeMillis(),
                type = MessageType.SYSTEM,
                recipientId = null
            )
            meshManager.sendMessage(meshControlMsg)
        }
    }

    override suspend fun togglePinChat(partnerId: String) {
        preferencesRepository.togglePinChat(partnerId)
    }

    override suspend fun deleteMessage(messageId: String) {
        deleteMessageForMe(messageId)
    }

    override suspend fun deleteMessageForMe(messageId: String) {
        deletedMessageIdsSet.add(messageId)
        preferencesRepository.recordDeletedMessageId(messageId)
        db.messageDao().deleteMessageById(messageId)
    }

    override suspend fun deleteMessageForEveryone(messageId: String) {
        val user = userProfileFlow.first()
        val messageEntity = db.messageDao().getMessageById(messageId)
        val recipientId = messageEntity?.recipientId

        deletedMessageIdsSet.add(messageId)
        preferencesRepository.recordDeletedMessageId(messageId)
        db.messageDao().deleteMessageById(messageId)
        if (!recipientId.isNullOrBlank()) {
            cloudRepository?.deletePrivateCloudMessage(messageId)
            cloudRepository?.sendPrivateCloudDeleteCommand(
                targetMessageId = messageId,
                recipientId = recipientId,
                senderName = user.name
            )
        }

        val controlMsg = MeshMessage(
            id = UUID.randomUUID().toString(),
            senderId = user.id,
            senderName = user.name,
            content = "DELETE_MSG:$messageId",
            timestamp = System.currentTimeMillis(),
            type = MessageType.SYSTEM,
            recipientId = recipientId
        )
        meshManager.sendMessage(controlMsg)
    }

    override suspend fun deletePrivateConversation(contactId: String) {
        val user = userProfileFlow.first()
        val now = System.currentTimeMillis()
        preferencesRepository.recordDeletedConversation(contactId, now)
        deletedConversationsMap[contactId] = now

        val myCloudId = cloudRepository?.currentAuthUid.orEmpty()
        db.messageDao().deletePrivateConversation(
            myId = user.id,
            contactId = contactId,
            myAltId = formatDisplayUid(user.id),
            contactAltId = formatDisplayUid(contactId),
            myCloudId = myCloudId
        )
        if (myCloudId.isNotBlank()) {
            cloudRepository?.deletePrivateCloudConversation(myCloudId, contactId)
        } else {
            cloudRepository?.deletePrivateCloudConversation(user.id, contactId)
        }
    }

    override suspend fun checkUsernameAvailable(username: String): Boolean {
        val clean = username.trim().removePrefix("@")
        if (clean.isBlank()) return false
        val cloud = cloudRepository ?: return true
        val localUid = userProfileFlow.first().id
        val excludeIds = buildSet {
            if (localUid.isNotBlank()) add(localUid)
            cloud.currentAuthUid?.takeIf { it.isNotBlank() }?.let { add(it) }
        }
        return cloud.isUsernameAvailable(clean, excludeIds)
    }

    override suspend fun pingDevices(devices: List<MeshDevice>): Map<String, String> {
        if (devices.isEmpty()) return emptyMap()
        val results = java.util.concurrent.ConcurrentHashMap<String, String>()
        val meshTargets = devices.filter { it.isMesh || !it.isCloud }
        val cloudOnlyTargets = devices.filter { it.isCloud && !it.isMesh }

        val pingId = UUID.randomUUID().toString().take(8)
        val sessionMap = java.util.concurrent.ConcurrentHashMap<String, Long>()
        if (meshTargets.isNotEmpty()) {
            activePingSessions[pingId] = sessionMap
            val myProfile = userProfileFlow.first()
            val sentTs = System.currentTimeMillis()
            val pingMsg = MeshMessage(
                id = UUID.randomUUID().toString(),
                senderId = myProfile.id,
                senderName = myProfile.name,
                content = "PING:$pingId:$sentTs",
                timestamp = sentTs,
                type = MessageType.ROUTING_PING,
                recipientId = null
            )
            meshManager.sendMessage(pingMsg)
        }

        kotlinx.coroutines.coroutineScope {
            val cloudJob = launch {
                val cloud = cloudRepository
                cloudOnlyTargets.forEach { dev ->
                    if (!dev.isConnected) {
                        results[dev.id] = "Timeout"
                    } else if (cloud != null && cloud.isSignedIn) {
                        val rtt = cloud.measureCloudPingMs(dev.id)
                        results[dev.id] = if (rtt != null) "${rtt}ms" else "Timeout"
                    } else {
                        results[dev.id] = "Offline"
                    }
                }
            }

            if (meshTargets.isNotEmpty()) {
                val deadline = System.currentTimeMillis() + 2800L
                while (System.currentTimeMillis() < deadline) {
                    val allAnswered = meshTargets.all { dev ->
                        val shortId = formatDisplayUid(dev.id)
                        sessionMap.containsKey(dev.id.trim()) ||
                            (shortId != "FC-00000000" && sessionMap.containsKey(shortId))
                    }
                    if (allAnswered) break
                    delay(100L)
                }
                activePingSessions.remove(pingId)

                meshTargets.forEach { dev ->
                    val shortId = formatDisplayUid(dev.id)
                    val measured = sessionMap[dev.id.trim()]
                        ?: shortId.takeIf { it != "FC-00000000" }?.let { sessionMap[it] }
                        ?: sessionMap.entries.firstOrNull { (k, _) ->
                            dev.id.length >= 8 && k.length >= 8 && k.take(8) == dev.id.take(8)
                        }?.value
                    results[dev.id] = if (measured != null) "${measured}ms" else "Timeout"
                }
            }
            cloudJob.join()
        }

        return results.toMap()
    }

    override suspend fun clearPublicMessages() {
        db.messageDao().clearPublicMessages()
    }

    override suspend fun clearAllMessages() {
        db.messageDao().deleteAllMessages()
    }

    private suspend fun wipeAllLocalStores(preserveUserId: Boolean) {
        // Clear all Room tables
        db.messageDao().deleteAllMessages()
        db.contactDao().deleteAllContacts()
        db.meshDeviceDao().clearAll()
        db.userDao().deleteAllUsers()

        // Clear DataStore preferences
        preferencesRepository.clearAllPreferences(preserveUserId = preserveUserId)

        // Clear auxiliary SharedPreferences and local history files
        runCatching { com.visentastudio.fichat.data.pro.ProFeaturesStore(context).clearAll() }
        runCatching { com.visentastudio.fichat.ui.tools.HikingDataStore(context).clearAll() }
        runCatching { com.visentastudio.fichat.ui.maps.MapOfflineStore(context).clearAll() }
        runCatching { com.visentastudio.fichat.data.ai.OfflineAiHistoryStore(context).clearAll() }

        // Clear in-memory delete trackers
        deletedConversationsMap.clear()
        deletedMessageIdsSet.clear()

        // Wipe cached media and exported GPX files
        runCatching {
            com.visentastudio.fichat.data.security.SecureCacheEraser.wipeTempMediaCache(context, maxAgeMillis = 0L)
        }
        runCatching { java.io.File(context.cacheDir, "gpx").deleteRecursively() }
    }

    override suspend fun panicWipeData() {
        meshManager.stopMeshService()
        wipeAllLocalStores(preserveUserId = true)
        meshManager.startMeshService()
    }

    override suspend fun deleteAccountAndData(): com.visentastudio.fichat.domain.repository.DeleteAccountResult {
        val currentUser = runCatching { com.google.firebase.auth.FirebaseAuth.getInstance().currentUser }.getOrNull()
        if (currentUser != null) {
            cloudRepository?.isAccountDeletionInProgress = true
            val cloudResult = cloudRepository?.purgeUserCloudData(currentUser.uid)
            if (cloudResult != null && !cloudResult.success && cloudResult.networkError) {
                cloudRepository.isAccountDeletionInProgress = false
                return com.visentastudio.fichat.domain.repository.DeleteAccountResult.NetworkError
            }

            val deleteOutcome = kotlinx.coroutines.withTimeoutOrNull(15_000L) {
                kotlinx.coroutines.suspendCancellableCoroutine<Result<Unit>> { cont ->
                    currentUser.delete()
                        .addOnSuccessListener {
                            if (cont.isActive) cont.resumeWith(Result.success(Result.success(Unit)))
                        }
                        .addOnFailureListener { e ->
                            if (cont.isActive) cont.resumeWith(Result.success(Result.failure(e)))
                        }
                }
            }

            if (deleteOutcome == null) {
                cloudRepository?.isAccountDeletionInProgress = false
                return com.visentastudio.fichat.domain.repository.DeleteAccountResult.NetworkError
            }

            val authError = deleteOutcome.exceptionOrNull()
            if (authError != null) {
                return when (authError) {
                    is com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException ->
                        com.visentastudio.fichat.domain.repository.DeleteAccountResult.RequiresRecentLogin
                    is com.google.firebase.FirebaseNetworkException -> {
                        cloudRepository?.isAccountDeletionInProgress = false
                        com.visentastudio.fichat.domain.repository.DeleteAccountResult.NetworkError
                    }
                    else -> {
                        cloudRepository?.isAccountDeletionInProgress = false
                        com.visentastudio.fichat.domain.repository.DeleteAccountResult.Failed(authError.localizedMessage)
                    }
                }
            }

            runCatching { com.google.firebase.auth.FirebaseAuth.getInstance().signOut() }
        }

        meshManager.stopMeshService()
        wipeAllLocalStores(preserveUserId = false)
        preferencesRepository.setOnboardingCompleted(false)
        cloudRepository?.isAccountDeletionInProgress = false
        meshManager.startMeshService()
        return com.visentastudio.fichat.domain.repository.DeleteAccountResult.Success
    }

    override suspend fun updateUserProfile(name: String, username: String, photoUrl: String?, userId: String?) {
        val oldUser = userProfileFlow.first()
        val cleanName = name.trim().ifBlank { "User_${oldUser.id.takeLast(4)}" }
        val formattedUsername = if (username.isBlank()) "@user_${oldUser.id.takeLast(4).lowercase()}" else if (username.startsWith("@")) username.trim() else "@${username.trim()}"

        preferencesRepository.saveUserProfile(cleanName, formattedUsername, photoUrl, userId)

        val user = userProfileFlow.first()
        db.userDao().saveUserProfile(
            UserEntity(
                id = user.id,
                name = cleanName,
                username = formattedUsername
            )
        )
        meshManager.updateSelfIdentity(user.id, cleanName)
        cloudRepository?.updateRegisteredUserProfile(
            name = cleanName,
            username = formattedUsername,
            photoUrl = photoUrl ?: user.photoUrl
        )
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        preferencesRepository.setOnboardingCompleted(completed)
    }

    override suspend fun setPowerSaverEnabled(enabled: Boolean) {
        preferencesRepository.setPowerSaverEnabled(enabled)
    }

    override suspend fun setAppLockEnabled(enabled: Boolean) {
        preferencesRepository.setAppLockEnabled(enabled)
    }

    override suspend fun setDarkModePref(pref: String) {
        preferencesRepository.setDarkModePref(pref)
    }

    override suspend fun setAppLanguage(languageCode: String) {
        preferencesRepository.setAppLanguage(languageCode)
    }

    override suspend fun setNotifPublicEnabled(enabled: Boolean) {
        preferencesRepository.setNotifPublicEnabled(enabled)
    }

    override suspend fun setNotifPrivateEnabled(enabled: Boolean) {
        preferencesRepository.setNotifPrivateEnabled(enabled)
    }

    override suspend fun setNotifSoundEnabled(enabled: Boolean) {
        preferencesRepository.setNotifSoundEnabled(enabled)
    }

    override suspend fun setMeshTransmitPower(power: String) {
        preferencesRepository.setMeshTransmitPower(power)
    }

    override suspend fun setMeshBatteryMode(mode: String) {
        preferencesRepository.setMeshBatteryMode(mode)
    }

    override suspend fun setAutoResponderMessage(message: String?) {
        preferencesRepository.setAutoResponderMessage(message)
    }

    override suspend fun setAutoGpsBroadcast(enabled: Boolean) {
        preferencesRepository.setAutoGpsBroadcast(enabled)
    }

    override suspend fun setShowOnMapEnabled(enabled: Boolean) {
        preferencesRepository.setShowOnMapEnabled(enabled)
        cloudRepository?.setUserMapVisibility(showOnMap = enabled)
        if (!enabled) {
            runCatching {
                val user = cachedUserProfileState.value.takeIf { it.id.isNotBlank() } ?: userProfileFlow.first()
                if (user.id.isNotBlank()) {
                    val hideMsg = MeshMessage(
                        id = UUID.randomUUID().toString(),
                        senderId = user.id,
                        senderName = user.name,
                        content = "LOCATION_HIDE",
                        timestamp = System.currentTimeMillis(),
                        type = MessageType.SYSTEM
                    )
                    meshManager.sendMessage(hideMsg)
                }
            }
        }
    }

    override suspend fun setGpsIntervalMinutes(minutes: Int) {
        preferencesRepository.setGpsIntervalMinutes(minutes)
    }

    override suspend fun setMessageExpirationDays(days: Int) {
        preferencesRepository.setMessageExpirationDays(days)
    }

    override suspend fun saveContact(contact: ContactEntity) {
        db.contactDao().insertOrUpdateContact(contact)
    }

    private fun getMyPublicKeySafe(): String? {
        return try {
            com.visentastudio.fichat.data.security.CryptoManager().getMyPublicKeyBase64()
        } catch (_: Throwable) {
            null
        }
    }

    override suspend fun sendFriendRequest(
        targetUserId: String,
        targetUserName: String,
        targetPhotoUrl: String?,
        targetPublicKey: String?
    ) {
        val user = userProfileFlow.first()
        val cleanTargetId = targetUserId.trim()
        if (cleanTargetId.isBlank() || cleanTargetId == user.id || cleanTargetId == cloudRepository?.currentAuthUid) return

        val existing = db.contactDao().getContactById(cleanTargetId)
        // If they already sent us a request, accept it immediately (and save their public key if scanned via QR)!
        if (existing != null && existing.isPendingRequest && !existing.isOutgoingRequest) {
            if (!targetPublicKey.isNullOrBlank()) {
                db.contactDao().insertOrUpdateContact(existing.copy(publicKey = targetPublicKey))
            }
            acceptFriendRequest(cleanTargetId)
            return
        }

        val resolvedName = targetUserName.trim().ifBlank { "User_${cleanTargetId.takeLast(4)}" }
        val contact = ContactEntity(
            id = cleanTargetId,
            name = resolvedName,
            username = "@${resolvedName.lowercase().replace(" ", "_")}",
            lastSeenTimestamp = System.currentTimeMillis(),
            isPendingRequest = existing?.let { it.isPendingRequest } ?: true,
            isOutgoingRequest = existing?.let { it.isOutgoingRequest } ?: true,
            photoUrl = targetPhotoUrl ?: existing?.photoUrl,
            publicKey = targetPublicKey ?: existing?.publicKey
        )
        db.contactDao().insertOrUpdateContact(contact)

        val myPubKey = getMyPublicKeySafe()

        val myPhoto = user.photoUrl?.takeIf { it.isNotBlank() } ?: cloudRepository?.currentAuthPhotoUrl

        // 1. Offline BLE Mesh delivery (include local E2EE public key so offline contacts can decrypt immediately)
        val reqPayload = if (!myPubKey.isNullOrBlank()) {
            "FRIEND_REQUEST:${user.name}|PK:$myPubKey"
        } else {
            "FRIEND_REQUEST:${user.name}"
        }
        val reqMsg = MeshMessage(
            id = UUID.randomUUID().toString(),
            senderId = user.id,
            senderName = user.name,
            recipientId = cleanTargetId,
            content = reqPayload,
            timestamp = System.currentTimeMillis(),
            type = MessageType.FRIEND_REQUEST,
            senderPhotoUrl = myPhoto
        )
        meshManager.sendMessage(reqMsg)

        // 2. Online Cloud RTDB delivery (when signed in)
        cloudRepository?.sendCloudFriendRequest(
            targetUserId = cleanTargetId,
            senderName = user.name,
            senderPhotoUrl = myPhoto,
            senderPublicKey = myPubKey
        )
    }

    private fun extractPublicKeyFromControlPayload(content: String): String? {
        val marker = "|PK:"
        val idx = content.indexOf(marker)
        if (idx < 0) return null
        return content.substring(idx + marker.length).trim().takeIf { it.length >= 32 }
    }

    override suspend fun acceptFriendRequest(contactId: String) {
        val user = userProfileFlow.first()
        db.contactDao().acceptPendingRequest(contactId)

        val existing = db.contactDao().getContactById(contactId)
        val updated = if (existing != null) {
            existing.copy(isPendingRequest = false, isOutgoingRequest = false)
        } else {
            ContactEntity(
                id = contactId,
                name = "User_${contactId.takeLast(4)}",
                username = "@user_${contactId.takeLast(4).lowercase()}",
                isPendingRequest = false,
                isOutgoingRequest = false
            )
        }
        db.contactDao().insertOrUpdateContact(updated)

        val myPubKey = getMyPublicKeySafe()
        val myPhoto = user.photoUrl?.takeIf { it.isNotBlank() } ?: cloudRepository?.currentAuthPhotoUrl
        val acceptPayload = if (!myPubKey.isNullOrBlank()) {
            "Friend Request Accepted|PK:$myPubKey"
        } else {
            "Friend Request Accepted"
        }
        // Send FRIEND_ACCEPT as a silent control packet over BLE Mesh (do NOT insert into local chat history)
        val acceptMsg = MeshMessage(
            id = UUID.randomUUID().toString(),
            senderId = user.id,
            senderName = user.name,
            recipientId = contactId,
            content = acceptPayload,
            timestamp = System.currentTimeMillis(),
            type = MessageType.FRIEND_ACCEPT,
            senderPhotoUrl = myPhoto
        )
        meshManager.sendMessage(acceptMsg)

        cloudRepository?.respondCloudFriendRequest(
            senderUserId = contactId,
            accepted = true,
            myName = user.name,
            myPhotoUrl = myPhoto,
            myPublicKey = myPubKey
        )
    }

    override suspend fun declineFriendRequest(contactId: String) {
        val user = userProfileFlow.first()
        db.contactDao().deleteContactById(contactId)

        val controlMsg = MeshMessage(
            id = UUID.randomUUID().toString(),
            senderId = user.id,
            senderName = user.name,
            content = "DECLINE_FRIEND:$contactId",
            timestamp = System.currentTimeMillis(),
            type = MessageType.SYSTEM,
            recipientId = contactId
        )
        meshManager.sendMessage(controlMsg)

        val myPhoto = user.photoUrl?.takeIf { it.isNotBlank() } ?: cloudRepository?.currentAuthPhotoUrl
        cloudRepository?.respondCloudFriendRequest(
            senderUserId = contactId,
            accepted = false,
            myName = user.name,
            myPhotoUrl = myPhoto
        )
    }

    override suspend fun deleteContact(contactId: String) {
        db.contactDao().deleteContactById(contactId)
    }

    override suspend fun blockContact(contactId: String) {
        val user = userProfileFlow.first()
        val existing = db.contactDao().getContactById(contactId)
        if (existing != null) {
            db.contactDao().setContactBlockedStatus(contactId, true)
        } else {
            val blocked = ContactEntity(
                id = contactId,
                name = "User ${contactId.take(4)}",
                username = "@user_${contactId.take(4)}",
                isBlocked = true
            )
            db.contactDao().insertOrUpdateContact(blocked)
        }
        db.messageDao().deletePrivateConversation(
            myId = user.id,
            contactId = contactId,
            myAltId = formatDisplayUid(user.id),
            contactAltId = formatDisplayUid(contactId),
            myCloudId = cloudRepository?.currentAuthUid.orEmpty()
        )
    }

    override suspend fun unblockContact(contactId: String) {
        db.contactDao().setContactBlockedStatus(contactId, false)
    }

    override suspend fun getContact(contactId: String): ContactEntity? {
        return db.contactDao().getContactById(contactId)
    }

    override fun startMeshService() {
        meshManager.startMeshService()
    }

    override fun stopMeshService() {
        meshManager.stopMeshService()
    }

    override fun isBluetoothEnabled(): Boolean {
        val adapter = (context.getSystemService(Context.BLUETOOTH_SERVICE) as? android.bluetooth.BluetoothManager)?.adapter
        return adapter?.isEnabled == true
    }

    override fun isLocationEnabled(): Boolean {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? android.location.LocationManager ?: return false
        return locationManager.isProviderEnabled(android.location.LocationManager.GPS_PROVIDER) ||
                locationManager.isProviderEnabled(android.location.LocationManager.NETWORK_PROVIDER)
    }

    override fun hasBluetoothPermissions(): Boolean {
        return meshManager.hasPermissions()
    }

    private fun hasLocationPermissions(): Boolean {
        return androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED ||
               androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_COARSE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED
    }

    private suspend fun broadcastCurrentLocation() {
        if (!showOnMapEnabledFlow.first()) return
        if (!hasLocationPermissions() || !isLocationEnabled()) return
        try {
            val fusedLocationClient = com.google.android.gms.location.LocationServices.getFusedLocationProviderClient(context)
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                if (location != null) {
                    scope.launch {
                        val content = "LOCATION_UPDATE:LAT:${location.latitude}|LON:${location.longitude}"
                        val user = cachedUserProfileState.value.takeIf { it.id.isNotBlank() } ?: userProfileFlow.first()
                        val updateMsg = MeshMessage(
                            id = UUID.randomUUID().toString(),
                            senderId = user.id,
                            senderName = user.name,
                            content = content,
                            timestamp = System.currentTimeMillis(),
                            type = MessageType.SYSTEM,
                            latitude = location.latitude,
                            longitude = location.longitude
                        )
                        // Broadcast location update over BLE Mesh without storing as a chat message in Room DB
                        meshManager.sendMessage(updateMsg)
                    }
                }
            }
        } catch (_: SecurityException) {}
    }
}
