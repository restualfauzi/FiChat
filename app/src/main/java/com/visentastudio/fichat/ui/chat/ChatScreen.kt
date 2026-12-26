@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class
)

package com.visentastudio.fichat.ui.chat

import android.content.Context
import androidx.compose.ui.platform.LocalContext
import com.visentastudio.fichat.data.local.entity.ContactEntity
import com.visentastudio.fichat.data.security.CryptoManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeNestedScroll
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import com.visentastudio.fichat.ui.components.AnimatedStatusText
import com.visentastudio.fichat.ui.components.ChatDateHeaderItem
import com.visentastudio.fichat.ui.components.ChatScrollToBottomFab
import com.visentastudio.fichat.ui.components.ScrollReactiveHeaderDivider
import com.visentastudio.fichat.ui.components.bounceClick
import com.visentastudio.fichat.ui.components.formatDateHeader
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import com.visentastudio.fichat.R
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.visentastudio.fichat.domain.model.MeshDevice
import com.visentastudio.fichat.domain.model.MeshMessage
import com.visentastudio.fichat.domain.model.MeshStatus
import com.visentastudio.fichat.domain.model.MessageType
import com.visentastudio.fichat.domain.model.formatDisplayUid
import com.visentastudio.fichat.ui.components.bounceClick
import com.visentastudio.fichat.ui.components.ChatInput
import com.visentastudio.fichat.ui.components.UserAvatar
import com.visentastudio.fichat.ui.components.MeshConnectionCard
import com.visentastudio.fichat.ui.components.MeshStatusDot
import com.visentastudio.fichat.ui.components.PublicChatMessageItem
import com.visentastudio.fichat.ui.localization.LocalAppStrings
import com.visentastudio.fichat.ui.theme.FiBackground
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiButtonContainer
import com.visentastudio.fichat.ui.theme.FiButtonContent
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiSurfaceVariant
import com.visentastudio.fichat.ui.theme.FiTypography
import com.visentastudio.fichat.ui.theme.IosSystemBlue
import com.visentastudio.fichat.ui.theme.IosSystemRed
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class DirectConversationItemData(
    val partnerId: String,
    val partnerName: String,
    val partnerUsername: String,
    val lastMessage: MeshMessage?,
    val isConnected: Boolean,
    val photoUrl: String? = null,
    val isPinned: Boolean = false,
    val hasUnread: Boolean = false,
    val unreadCount: Int = 0,
    val lastMessageIsMine: Boolean = false,
    val lastMessageSeen: Boolean = false,
    val typingText: String? = null,
    val hasE2eeKey: Boolean = false,
    val isLastMessageEncrypted: Boolean = false
)

@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    onNavigateToContactList: () -> Unit,
    onNavigateToPrivateChat: (contactId: String, contactName: String) -> Unit,
    modifier: Modifier = Modifier,
    onOpenPublicChat: (isCloud: Boolean) -> Unit = {},
    onNavigateToOfflineAi: () -> Unit = {},
    offlineAiReady: Boolean = false,
    offlineAiLanguage: String = "system",
    isPremium: Boolean = false,
    onRequirePremium: (String?) -> Unit = {},
    onGoogleSignIn: () -> Unit = {},
    onNavbarVisibilityChange: (Boolean) -> Unit = {}
) {
    val messages by viewModel.messages.collectAsState()
    val contacts by viewModel.contacts.collectAsState()
    val meshStatus by viewModel.meshStatus.collectAsState()
    val connectedDevices by viewModel.connectedDevices.collectAsState()
    val userProfile by viewModel.userProfile.collectAsState()
    val cloudUsers by viewModel.cloudUsers.collectAsState()
    val registeredUsers by viewModel.registeredUsers.collectAsState()
    val cloudUserId by viewModel.cloudUserId.collectAsState()
    val privateReadTimestamps by viewModel.privateReadTimestamps.collectAsState()
    val publicTypingUsers by viewModel.publicTypingUsers.collectAsState()
    val privateTypingUsers by viewModel.privateTypingUsers.collectAsState()
    val isCloudSignedIn by viewModel.isCloudSignedIn.collectAsState()
    val isCloudConnected by viewModel.isCloudConnected.collectAsState()

    var selectedTabIndex by remember { mutableIntStateOf(0) }

    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val cloudStrings = remember(offlineAiLanguage) {
        cloudChatStringsFor(offlineAiLanguage)
    }
    val e2eeStrings = remember(offlineAiLanguage) {
        com.visentastudio.fichat.ui.components.e2eeUiStringsFor(offlineAiLanguage)
    }
    val socialStrings = com.visentastudio.fichat.ui.localization.LocalSocialStrings.current
    val socialExtraStrings = com.visentastudio.fichat.ui.localization.LocalSocialExtraStrings.current
    val chatsTabLabels = com.visentastudio.fichat.ui.localization.LocalChatsTabLabels.current
    val psChat = com.visentastudio.fichat.ui.localization.LocalProFeaturesStrings.current
    val proStoreChat = remember(context) { com.visentastudio.fichat.data.pro.ProFeaturesStore(context) }
    val lockedChatIds by proStoreChat.lockedChatIdsFlow.collectAsState()
    var myLocation by remember { mutableStateOf<android.location.Location?>(null) }

    LaunchedEffect(Unit) {
        try {
            val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? android.location.LocationManager
            val gpsLoc = locationManager?.getLastKnownLocation(android.location.LocationManager.GPS_PROVIDER)
            val netLoc = locationManager?.getLastKnownLocation(android.location.LocationManager.NETWORK_PROVIDER)
            myLocation = listOfNotNull(gpsLoc, netLoc).maxByOrNull { it.time }
        } catch (_: SecurityException) {}
    }

    val activeConnectedDevices = remember(connectedDevices, cloudUsers, contacts, userProfile.id, cloudUserId) {
        val currentUid = userProfile.id.trim()
        val myCloudUid = cloudUserId.orEmpty().trim()
        val currentShortUid = if (currentUid.isNotEmpty()) {
            formatDisplayUid(currentUid).takeIf { it != "FC-00000000" }.orEmpty()
        } else ""
        val myCloudShortUid = if (myCloudUid.isNotEmpty()) {
            formatDisplayUid(myCloudUid).takeIf { it != "FC-00000000" }.orEmpty()
        } else ""
        val currentPrefix = if (currentUid.length >= 8) currentUid.take(8) else ""
        val myCloudPrefix = if (myCloudUid.length >= 8) myCloudUid.take(8) else ""
        val genericNames = setOf("user", "fichat user", "cloud user", "google user", "unknown")

        fun isMe(candidateId: String?): Boolean {
            val clean = candidateId?.trim().orEmpty()
            if (clean.isEmpty()) return false
            if (currentUid.isNotEmpty() && clean == currentUid) return true
            if (myCloudUid.isNotEmpty() && clean == myCloudUid) return true
            val shortId = formatDisplayUid(clean)
            if (shortId != "FC-00000000") {
                if (currentShortUid.isNotEmpty() && shortId == currentShortUid) return true
                if (myCloudShortUid.isNotEmpty() && shortId == myCloudShortUid) return true
            }
            if (clean.length >= 8) {
                val cleanPrefix = clean.take(8)
                if (currentPrefix.isNotEmpty() && cleanPrefix == currentPrefix) return true
                if (myCloudPrefix.isNotEmpty() && cleanPrefix == myCloudPrefix) return true
            }
            return false
        }

        fun normalizeName(name: String): String = name.trim().lowercase(Locale.ROOT)

        fun isSameUser(a: MeshDevice, b: MeshDevice): Boolean {
            if (a.id.isNotBlank() && a.id == b.id) return true
            val aShort = formatDisplayUid(a.id)
            val bShort = formatDisplayUid(b.id)
            if (aShort != "FC-00000000" && aShort == bShort) return true
            if (a.id.length >= 8 && b.id.length >= 8 && a.id.take(8) == b.id.take(8)) return true
            val aName = normalizeName(a.name)
            val bName = normalizeName(b.name)
            if (aName.length >= 3 && aName == bName && aName !in genericNames) return true
            return false
        }

        fun findContactPhoto(device: MeshDevice): String? {
            val shortId = formatDisplayUid(device.id)
            return contacts.find { contact ->
                contact.id == device.id ||
                    (shortId != "FC-00000000" && formatDisplayUid(contact.id) == shortId) ||
                    (contact.id.length >= 8 && device.id.length >= 8 && contact.id.take(8) == device.id.take(8))
            }?.photoUrl?.takeIf { it.isNotBlank() }
        }

        val merged = mutableListOf<MeshDevice>()

        // BLE Mesh connected peers first
        connectedDevices
            .filter { it.isConnected && !isMe(it.id) }
            .forEach { meshDev ->
                val resolvedPhoto = meshDev.photoUrl?.takeIf { it.isNotBlank() } ?: findContactPhoto(meshDev)
                val normalized = meshDev.copy(
                    isMesh = true,
                    photoUrl = resolvedPhoto
                )
                val existingIdx = merged.indexOfFirst { isSameUser(it, normalized) }
                if (existingIdx >= 0) {
                    val existing = merged[existingIdx]
                    merged[existingIdx] = existing.copy(
                        isMesh = true,
                        isCloud = existing.isCloud || normalized.isCloud,
                        lastSeen = maxOf(existing.lastSeen, normalized.lastSeen),
                        photoUrl = existing.photoUrl?.takeIf { it.isNotBlank() } ?: normalized.photoUrl,
                        latitude = existing.latitude ?: normalized.latitude,
                        longitude = existing.longitude ?: normalized.longitude
                    )
                } else {
                    merged.add(normalized)
                }
            }

        // Merge Cloud users
        cloudUsers
            .filter { it.isConnected && !isMe(it.id) }
            .forEach { cloudDev ->
                val resolvedPhoto = cloudDev.photoUrl?.takeIf { it.isNotBlank() } ?: findContactPhoto(cloudDev)
                val normalized = cloudDev.copy(
                    isCloud = true,
                    photoUrl = resolvedPhoto
                )
                val existingIdx = merged.indexOfFirst { isSameUser(it, normalized) }
                if (existingIdx >= 0) {
                    val existing = merged[existingIdx]
                    val existingNameIsGeneric = existing.name.isBlank() || normalizeName(existing.name) in genericNames
                    val cloudNameIsBetter = normalized.name.isNotBlank() && normalizeName(normalized.name) !in genericNames
                    merged[existingIdx] = existing.copy(
                        name = if (existingNameIsGeneric && cloudNameIsBetter) normalized.name else existing.name,
                        isMesh = existing.isMesh || normalized.isMesh,
                        isCloud = true,
                        lastSeen = maxOf(existing.lastSeen, normalized.lastSeen),
                        photoUrl = existing.photoUrl?.takeIf { it.isNotBlank() } ?: normalized.photoUrl,
                        latitude = existing.latitude ?: normalized.latitude,
                        longitude = existing.longitude ?: normalized.longitude
                    )
                } else {
                    merged.add(normalized)
                }
            }

        merged.sortedWith(
            compareByDescending<MeshDevice> { it.isConnected }
                .thenByDescending { it.lastSeen }
        )
    }

    val maxDisplayedActive = 10
    val displayedActiveDevices = remember(activeConnectedDevices) {
        activeConnectedDevices.take(maxDisplayedActive)
    }
    val remainingActiveCount = remember(activeConnectedDevices) {
        (activeConnectedDevices.size - maxDisplayedActive).coerceAtLeast(0)
    }

    val activeMeshCount = remember(connectedDevices) {
        connectedDevices.count { !it.isCloud && it.isConnected }
    }

    val connectedDeviceIds = remember(connectedDevices) {
        connectedDevices.filter { it.isConnected }.map { it.id }.toSet()
    }
    val connectedDeviceMap = remember(connectedDevices) {
        connectedDevices.associateBy { it.id }
    }

    var searchQuery by remember { mutableStateOf("") }

    val cloudMessages by viewModel.cloudMessages.collectAsState()

    // Offline Mesh messages
    val offlineMeshMessages = remember(messages) {
        messages.filter { msg ->
            msg.recipientId.isNullOrBlank() &&
                    !msg.isCloud &&
                    msg.type != MessageType.CLOUD_PUBLIC &&
                    msg.type != MessageType.PRIVATE_ENCRYPTED &&
                    msg.type != MessageType.WALKIE_TALKIE &&
                    !msg.content.startsWith("PTT_FRAME:") &&
                    !msg.content.startsWith("DELETE_MSG:") &&
                    !msg.content.startsWith("REACTION")
        }
    }

    val filteredCloudMessages = remember(cloudMessages) {
        cloudMessages.filter { msg ->
            msg.type != MessageType.WALKIE_TALKIE && !msg.content.startsWith("PTT_FRAME:")
        }
    }

    val latestOfflineMessage = offlineMeshMessages.lastOrNull()
    val latestCloudMessage = filteredCloudMessages.lastOrNull()

    val pinnedPartnerIds by viewModel.pinnedPartnerIds.collectAsState()
    var deletingConversationPartnerId by remember { mutableStateOf<Pair<String, String>?>(null) } // partnerId to partnerName

    val cryptoManager = remember { CryptoManager() }

    // Derive Direct Conversations (Private Chats)
    val directConversations = remember(messages, contacts, connectedDevices, connectedDeviceIds, connectedDeviceMap, cloudUsers, privateReadTimestamps, privateTypingUsers, pinnedPartnerIds, userProfile.id, cloudUserId, searchQuery, cryptoManager, socialStrings) {
        val currentUid = userProfile.id.trim()
        val myCloudUid = cloudUserId.orEmpty().trim()
        val currentShortUid = if (currentUid.isNotEmpty()) formatDisplayUid(currentUid).takeIf { it != "FC-00000000" }.orEmpty() else ""
        val myCloudShortUid = if (myCloudUid.isNotEmpty()) formatDisplayUid(myCloudUid).takeIf { it != "FC-00000000" }.orEmpty() else ""
        val currentPrefix = if (currentUid.length >= 8) currentUid.take(8) else ""
        val myCloudPrefix = if (myCloudUid.length >= 8) myCloudUid.take(8) else ""

        fun idMatchesMe(candidateId: String?): Boolean {
            val clean = candidateId?.trim().orEmpty()
            if (clean.isEmpty()) return false
            if (currentUid.isNotEmpty() && clean == currentUid) return true
            if (myCloudUid.isNotEmpty() && clean == myCloudUid) return true
            val shortId = formatDisplayUid(clean)
            if (shortId != "FC-00000000") {
                if (currentShortUid.isNotEmpty() && shortId == currentShortUid) return true
                if (myCloudShortUid.isNotEmpty() && shortId == myCloudShortUid) return true
            }
            if (clean.length >= 8) {
                val cleanPrefix = clean.take(8)
                if (currentPrefix.isNotEmpty() && cleanPrefix == currentPrefix) return true
                if (myCloudPrefix.isNotEmpty() && cleanPrefix == myCloudPrefix) return true
            }
            return false
        }

        val privateMsgs = messages.filter { msg ->
            val isPrivate = !msg.recipientId.isNullOrBlank() || msg.type == MessageType.PRIVATE_ENCRYPTED
            val isMine = idMatchesMe(msg.senderId) || idMatchesMe(msg.recipientId)
            val isNotPtt = msg.type != MessageType.WALKIE_TALKIE && !msg.content.startsWith("PTT_FRAME:")
            isPrivate && isMine && isNotPtt
        }

        val groupedByPartner = privateMsgs.groupBy { msg ->
            val senderIsMe = idMatchesMe(msg.senderId)
            if (senderIsMe) msg.recipientId ?: "" else msg.senderId
        }.filterKeys { it.isNotBlank() && !idMatchesMe(it) }

        val allPartnerIds = (contacts.map { it.id } + groupedByPartner.keys).toSet()

        allPartnerIds.mapNotNull { partnerId ->
            if (partnerId.isBlank() || idMatchesMe(partnerId)) return@mapNotNull null
            val contact = contacts.find {
                it.id == partnerId ||
                    com.visentastudio.fichat.domain.model.formatDisplayUid(it.id) ==
                    com.visentastudio.fichat.domain.model.formatDisplayUid(partnerId)
            }
            val partnerMsgs = groupedByPartner[partnerId] ?: emptyList()
            val isPinned = pinnedPartnerIds.contains(partnerId)

            // Hide conversation from list if empty and not pinned
            if (partnerMsgs.isEmpty() && !isPinned) return@mapNotNull null

            val rawLastMsg = partnerMsgs.lastOrNull()
            val unreadMsgs = partnerMsgs.filter { !idMatchesMe(it.senderId) && it.seenTimestamp == null }
            val hasUnread = unreadMsgs.isNotEmpty()
            val unreadCount = unreadMsgs.size

            val lastMsg = if (rawLastMsg != null && rawLastMsg.type == MessageType.PRIVATE_ENCRYPTED) {
                try {
                    val decrypted = cryptoManager.decryptMessage(rawLastMsg.content, contact?.publicKey.orEmpty())
                    rawLastMsg.copy(content = decrypted)
                } catch (_: Exception) {
                    rawLastMsg
                }
            } else {
                rawLastMsg
            }

            val partnerDevice = connectedDevices.find { dev ->
                isDeviceMatchingPartner(dev, partnerId, contact?.name ?: "", contact)
            }
            val msgFromPartner = partnerMsgs.find { it.senderId == partnerId && it.senderName.isNotEmpty() && it.senderName.isNotBlank() }

            val partnerName = contact?.name
                ?.takeIf { it.isNotBlank() }
                ?: partnerDevice?.name?.takeIf { it.isNotBlank() }
                ?: msgFromPartner?.senderName?.takeIf { it.isNotBlank() }
                ?: rawLastMsg?.takeIf { !idMatchesMe(it.senderId) && it.senderName.isNotBlank() }?.senderName
                ?: "User ${partnerId.take(8)}"
            
            val partnerUsername = contact?.username?.takeIf { it.isNotBlank() } 
                ?: "@${partnerName.lowercase().replace(" ", "_")}"
            val isConnected = partnerDevice != null

            if (searchQuery.isNotBlank()) {
                val query = searchQuery.trim().lowercase()
                val matches = partnerName.lowercase().contains(query) ||
                        partnerUsername.lowercase().contains(query) ||
                        (lastMsg?.content?.lowercase()?.contains(query) == true)
                if (!matches) return@mapNotNull null
            }

            val cloudPartner = cloudUsers.find { dev ->
                isDeviceMatchingPartner(dev, partnerId, contact?.name ?: "", contact)
            }
            val resolvedPhotoUrl = contact?.photoUrl?.takeIf { it.isNotBlank() }
                ?: partnerDevice?.photoUrl?.takeIf { it.isNotBlank() }
                ?: cloudPartner?.photoUrl?.takeIf { it.isNotBlank() }
                ?: partnerMsgs.firstOrNull { !it.senderPhotoUrl.isNullOrBlank() && !idMatchesMe(it.senderId) }?.senderPhotoUrl

            val safePartnerId = partnerId.trim().replace(Regex("[.#$\\[\\]/]"), "_")
            val partnerReadTs = privateReadTimestamps[safePartnerId] ?: privateReadTimestamps[partnerId] ?: 0L
            val lastMessageIsMine = rawLastMsg != null && idMatchesMe(rawLastMsg.senderId)
            val lastMessageSeen = lastMessageIsMine && (
                rawLastMsg!!.seenTimestamp != null ||
                    (partnerReadTs > 0L && rawLastMsg.timestamp <= partnerReadTs)
                )

            val typingName = privateTypingUsers[safePartnerId] ?: privateTypingUsers[partnerId]
            val typingText = typingName?.takeIf { it.isNotBlank() }?.let { socialStrings.typingOne(partnerName) }

            DirectConversationItemData(
                partnerId = partnerId,
                partnerName = partnerName,
                partnerUsername = partnerUsername,
                lastMessage = lastMsg,
                isConnected = isConnected,
                photoUrl = resolvedPhotoUrl,
                isPinned = isPinned,
                hasUnread = hasUnread,
                unreadCount = unreadCount,
                lastMessageIsMine = lastMessageIsMine,
                lastMessageSeen = lastMessageSeen,
                typingText = typingText,
                hasE2eeKey = !contact?.publicKey.isNullOrBlank(),
                isLastMessageEncrypted = (rawLastMsg?.type == MessageType.PRIVATE_ENCRYPTED ||
                    rawLastMsg?.type == MessageType.IMAGE_FILE ||
                    rawLastMsg?.type == MessageType.FILE_ATTACHMENT ||
                    rawLastMsg?.type == MessageType.AUDIO_VOICE_NOTE) &&
                    cryptoManager.isEncryptedPayload(rawLastMsg.content)
            )
        }.sortedWith(
            compareByDescending<DirectConversationItemData> { it.isPinned }
                .thenByDescending { it.lastMessage?.timestamp ?: 0L }
        )
    }

    val filteredRegisteredUsers = remember(registeredUsers, searchQuery, userProfile.id, cloudUserId) {
        if (searchQuery.isBlank()) {
            emptyList()
        } else {
            val eligible = registeredUsers.filter { user ->
                user.uid.isNotBlank() &&
                    user.uid != userProfile.id &&
                    (cloudUserId.isNullOrBlank() || user.uid != cloudUserId)
            }
            com.visentastudio.fichat.domain.model.filterAndRankRegisteredUsers(eligible, searchQuery)
        }
    }

    val resolveUserAvatar: (String, String, String?) -> String? = remember(cloudUsers, contacts, connectedDevices) {
        { uid, name, primary ->
            primary?.takeIf { it.isNotBlank() }
                ?: contacts.find { it.id == uid }?.photoUrl?.takeIf { it.isNotBlank() }
                ?: cloudUsers.find { it.id == uid || (name.isNotBlank() && it.name.equals(name, ignoreCase = true)) }?.photoUrl?.takeIf { it.isNotBlank() }
                ?: connectedDevices.find { it.id == uid }?.photoUrl?.takeIf { it.isNotBlank() }
        }
    }

    var isRefreshing by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    androidx.compose.material3.pulltorefresh.PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            isRefreshing = true
            viewModel.rescanMesh()
            coroutineScope.launch {
                kotlinx.coroutines.delay(1200)
                isRefreshing = false
            }
        },
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(FiBackground),
            contentAlignment = Alignment.TopCenter
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
        ) {
        var isSearchExpanded by remember { mutableStateOf(false) }
        val chatListState = rememberLazyListState()
        val isChatListScrolled by remember {
            derivedStateOf {
                chatListState.firstVisibleItemIndex > 0 || chatListState.firstVisibleItemScrollOffset > 8
            }
        }
        val nestedScrollConnection = remember {
            object : NestedScrollConnection {
                private var scrollDeltaAccumulator = 0f
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    val dy = available.y
                    if (dy < -2f) {
                        scrollDeltaAccumulator = (scrollDeltaAccumulator + dy).coerceAtLeast(-60f)
                        if (scrollDeltaAccumulator <= -32f &&
                            (chatListState.firstVisibleItemIndex > 0 || chatListState.firstVisibleItemScrollOffset > 24)
                        ) {
                            onNavbarVisibilityChange(false)
                        }
                    } else if (dy > 2f) {
                        scrollDeltaAccumulator = (scrollDeltaAccumulator + dy).coerceAtMost(40f)
                        if (scrollDeltaAccumulator >= 14f) {
                            onNavbarVisibilityChange(true)
                        }
                    }
                    return Offset.Zero
                }
            }
        }
        LaunchedEffect(isChatListScrolled) {
            if (!isChatListScrolled) {
                onNavbarVisibilityChange(true)
            }
        }

        // Clean Compact Header Bar (frees ~60dp vertical space by collapsing Search)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.chatsTitle,
                    style = FiTypography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp,
                    color = FiPrimary,
                    letterSpacing = (-0.5).sp
                )
                AnimatedStatusText(
                    text = if (activeConnectedDevices.isNotEmpty()) "${activeConnectedDevices.size} ${strings.activeConnected}" else strings.mapNearbyNetwork,
                    color = FiSecondaryText,
                    fontSize = 12.sp
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        com.visentastudio.fichat.ui.tools.HapticFeedbackHelper.performTick(context)
                        if (isSearchExpanded) {
                            searchQuery = ""
                            isSearchExpanded = false
                        } else {
                            isSearchExpanded = true
                            onNavbarVisibilityChange(true)
                        }
                    },
                    modifier = Modifier.testTag("toggle_chats_search_button")
                ) {
                    Icon(
                        imageVector = if (isSearchExpanded || searchQuery.isNotEmpty()) Icons.Default.Close else Icons.Default.Search,
                        contentDescription = strings.search,
                        tint = if (isSearchExpanded || searchQuery.isNotEmpty()) IosSystemBlue else FiPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                val aiStringsHeader = remember(offlineAiLanguage) {
                    com.visentastudio.fichat.ui.ai.offlineAiStringsFor(offlineAiLanguage)
                }
                IconButton(
                    onClick = {
                        com.visentastudio.fichat.ui.tools.HapticFeedbackHelper.performClick(context)
                        onNavigateToOfflineAi()
                    },
                    modifier = Modifier.testTag("open_offline_ai_header_button")
                ) {
                    com.visentastudio.fichat.ui.ai.OfflineAiBrandIcon(
                        contentDescription = aiStringsHeader.title,
                        modifier = Modifier.size(23.dp)
                    )
                }

                // New Direct Message / Contact List Button
                IconButton(
                    onClick = {
                        com.visentastudio.fichat.ui.tools.HapticFeedbackHelper.performClick(context)
                        onNavigateToContactList()
                    },
                    modifier = Modifier.testTag("open_contact_list_button")
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_new_chat),
                        contentDescription = strings.dmAndContactsTitle,
                        tint = FiPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Collapsible Search Bar (expands smoothly on demand)
        AnimatedVisibility(
            visible = isSearchExpanded || searchQuery.isNotEmpty(),
            enter = expandVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            ) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(160)) + fadeOut(tween(140))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("chats_search_input"),
                    placeholder = {
                        Text(
                            socialExtraStrings.searchUsersHint,
                            fontSize = 13.sp,
                            color = FiSecondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = strings.search,
                            tint = FiSecondaryText,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.testTag("clear_chats_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = socialExtraStrings.clearSearchDesc,
                                    tint = FiSecondaryText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else null,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = FiSurfaceVariant.copy(alpha = 0.5f),
                        unfocusedContainerColor = FiSurfaceVariant.copy(alpha = 0.35f),
                        focusedBorderColor = IosSystemBlue.copy(alpha = 0.6f),
                        unfocusedBorderColor = Color.Transparent
                    ),
                    singleLine = true
                )
            }
        }

        val hardwareStatus by viewModel.networkHardwareStatus.collectAsState()

        val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
        ) { _ ->
            viewModel.rescanMesh()
        }

        ScrollReactiveHeaderDivider(
            isScrolled = isChatListScrolled,
            borderColor = FiBorder
        )

        LazyColumn(
            state = chatListState,
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(nestedScrollConnection)
                .animateContentSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Scrollable Hardware / Mesh Status Banner (does not permanently crowd top area)
            if (hardwareStatus.needsAttention) {
                item(key = "hardware_status_banner") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        com.visentastudio.fichat.ui.components.HardwareStatusBannerCard(
                            status = hardwareStatus,
                            onRequestPermissions = {
                                val permissionsToRequest = mutableListOf<String>()
                                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                                    permissionsToRequest.add(android.Manifest.permission.BLUETOOTH_SCAN)
                                    permissionsToRequest.add(android.Manifest.permission.BLUETOOTH_CONNECT)
                                    permissionsToRequest.add(android.Manifest.permission.BLUETOOTH_ADVERTISE)
                                }
                                permissionsToRequest.add(android.Manifest.permission.ACCESS_FINE_LOCATION)
                                permissionsToRequest.add(android.Manifest.permission.ACCESS_COARSE_LOCATION)
                                permissionLauncher.launch(permissionsToRequest.toTypedArray())
                            }
                        )
                    }
                }
            } else if (meshStatus != MeshStatus.CONNECTED) {
                item(key = "mesh_status_banner") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        MeshConnectionCard(
                            connectedCount = connectedDevices.size,
                            meshStatus = meshStatus,
                            onClick = { viewModel.rescanMesh() }
                        )
                    }
                }
            }

            // Segmented Tab for Offline vs Online
            item(key = "chats_mode_tabs") {
                androidx.compose.foundation.layout.Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(FiSurfaceVariant.copy(alpha = 0.55f))
                        .padding(3.dp)
                ) {
                    listOf(chatsTabLabels.tabOffline, chatsTabLabels.tabOnline).forEachIndexed { index, title ->
                        val isSelected = selectedTabIndex == index
                        val tabBg by animateColorAsState(
                            targetValue = if (isSelected) FiSurface else Color.Transparent,
                            animationSpec = tween(180),
                            label = "segmentedTabBg"
                        )
                        val tabTextColor by animateColorAsState(
                            targetValue = if (isSelected) FiPrimary else FiSecondaryText,
                            animationSpec = tween(180),
                            label = "segmentedTabText"
                        )
                        androidx.compose.foundation.layout.Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(15.dp))
                                .background(tabBg)
                                .bounceClick(scaleDown = 0.96f, enableHaptics = true) {
                                    if (!isSelected) {
                                        selectedTabIndex = index
                                    }
                                }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = title,
                                style = FiTypography.bodySmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = tabTextColor
                            )
                        }
                    }
                }
            }

            // 1. PINNED HERO CARD: GLOBAL CHAT BAR (Conditional on tab)
            item(key = "public_room_hero") {
                val isCloudTab = selectedTabIndex == 1
                val cloudEmerald = Color(0xFF10B981)
                val cloudAmber = Color(0xFFF59E0B)
                val latestTabMessage = if (isCloudTab) latestCloudMessage else latestOfflineMessage

                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = chatsTabLabels.publicRoomSection.uppercase(),
                    style = FiTypography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = FiSecondaryText,
                    modifier = Modifier.padding(start = 4.dp, bottom = 5.dp)
                )

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .border(0.6.dp, FiBorder.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                        .bounceClick(scaleDown = 0.97f, showRipple = true) {
                            if (!isCloudTab) {
                                onOpenPublicChat(false)
                            } else if (isPremium) {
                                onOpenPublicChat(true)
                            } else {
                                onRequirePremium(socialStrings.cloudProOnlyDesc)
                            }
                        }
                        .testTag(if (isCloudTab) "cloud_global_chat_card" else "mesh_global_chat_card"),
                    color = FiSurface
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Clean Icon without background box
                        Box(
                            modifier = Modifier.size(34.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val iconTint = when {
                                !isCloudTab -> IosSystemBlue
                                !isCloudSignedIn -> cloudAmber
                                else -> cloudEmerald
                            }
                            if (!isCloudTab) {
                                Icon(
                                    painter = painterResource(id = R.drawable.messages),
                                    contentDescription = chatsTabLabels.offlineRoomTitle,
                                    tint = IosSystemBlue,
                                    modifier = Modifier.size(28.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = if (isCloudSignedIn) Icons.Default.Public else Icons.Default.CloudOff,
                                    contentDescription = chatsTabLabels.onlineRoomTitle,
                                    tint = iconTint,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            if (isCloudTab && isCloudSignedIn) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .align(Alignment.BottomEnd)
                                        .clip(CircleShape)
                                        .background(if (isCloudConnected) cloudEmerald else cloudAmber)
                                        .border(1.5.dp, FiSurface, CircleShape)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (!isCloudTab) chatsTabLabels.offlineRoomTitle else chatsTabLabels.onlineRoomTitle,
                                    style = FiTypography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = FiPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )

                                if (!isCloudTab) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(IosSystemBlue.copy(alpha = 0.12f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "$activeMeshCount ${strings.active}",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = IosSystemBlue,
                                            maxLines = 1
                                        )
                                    }
                                } else if (!isPremium) {
                                    com.visentastudio.fichat.ui.subscription.PremiumLockBadge(
                                        label = "PRO",
                                        compact = true
                                    )
                                } else {
                                    val pillColor = when {
                                        !isCloudSignedIn -> cloudAmber
                                        isCloudConnected -> cloudEmerald
                                        else -> FiSecondaryText
                                    }
                                    val pillText = when {
                                        !isCloudSignedIn -> cloudStrings.loginRequired
                                        isCloudConnected && cloudUsers.isNotEmpty() -> cloudStrings.onlineWithCount(cloudUsers.size)
                                        isCloudConnected -> cloudStrings.onlineLabel
                                        else -> cloudStrings.connectingShort
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(pillColor.copy(alpha = 0.13f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = pillText,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = pillColor,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(3.dp))

                            val cloudCardTyping = isCloudTab && isCloudSignedIn && publicTypingUsers.isNotEmpty()
                            Text(
                                text = when {
                                    isCloudTab && !isPremium ->
                                        socialStrings.cloudProOnlyTitle
                                    isCloudTab && !isCloudSignedIn ->
                                        cloudStrings.cardSignInSubtitle
                                    cloudCardTyping ->
                                        if (publicTypingUsers.size == 1) socialStrings.typingOne(publicTypingUsers.first())
                                        else socialStrings.typingMultiple(publicTypingUsers.size)
                                    latestTabMessage != null ->
                                        "${latestTabMessage.senderName}: ${formatConversationPreview(latestTabMessage, com.visentastudio.fichat.ui.localization.LocalToolsStrings.current)}"
                                    else ->
                                        strings.noMessagesSubtitle
                                },
                                style = FiTypography.bodySmall,
                                color = if (cloudCardTyping) IosSystemBlue else FiSecondaryText,
                                fontWeight = if (cloudCardTyping) FontWeight.SemiBold else FontWeight.Normal,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (latestTabMessage != null && latestTabMessage.timestamp > 0L) {
                                val formattedTime = remember(latestTabMessage.timestamp) {
                                    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(latestTabMessage.timestamp))
                                }
                                Text(
                                    text = formattedTime,
                                    fontSize = 10.sp,
                                    color = FiSecondaryText.copy(alpha = 0.75f),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                contentDescription = strings.openChat,
                                tint = FiSecondaryText.copy(alpha = 0.5f),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
                }
            }

            // 2. ACTIVE MESH NODES NEARBY HORIZONTAL AVATAR ROW
            if (activeConnectedDevices.isNotEmpty()) {
                item(key = "active_mesh_nodes_row") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "${strings.activeUsersTitle.uppercase()} (${activeConnectedDevices.size})",
                        style = FiTypography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = FiSecondaryText,
                        modifier = Modifier.padding(start = 20.dp, bottom = 6.dp)
                    )

                    LazyRow(
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(
                            items = displayedActiveDevices,
                            key = { it.id }
                        ) { device ->
                            ActiveMeshNodeItem(
                                device = device,
                                onClick = {
                                    onNavigateToPrivateChat(device.id, device.name)
                                }
                            )
                        }

                        if (remainingActiveCount > 0) {
                            item(key = "more_active_users") {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clickable { onNavigateToContactList() }
                                        .padding(vertical = 4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(CircleShape)
                                            .background(IosSystemBlue.copy(alpha = 0.15f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "+$remainingActiveCount",
                                            style = FiTypography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = IosSystemBlue
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Text(
                                        text = com.visentastudio.fichat.ui.localization.LocalToolsStrings.current.viewAll,
                                        style = FiTypography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp,
                                        color = IosSystemBlue,
                                        maxLines = 1,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                    }
                }
            }

            // 3. REGISTERED ACCOUNTS SEARCH RESULTS (while searching on Chats tab)
            if (searchQuery.isNotBlank()) {
                item(key = "chats_registered_user_search") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        com.visentastudio.fichat.ui.components.RegisteredAccountsSection(
                            users = filteredRegisteredUsers,
                            isCloudSignedIn = isCloudSignedIn,
                            searchQuery = searchQuery,
                            resolveAvatar = resolveUserAvatar,
                            onStartChat = { user ->
                                viewModel.ensureContactSaved(user) { uid, name ->
                                    onNavigateToPrivateChat(uid, name)
                                }
                            },
                            onSignInClick = onGoogleSignIn,
                            onAddByIdClick = onNavigateToContactList,
                            maxVisible = 15
                        )
                    }
                }
            }

            // 4. PRIVATE CHATS SECTION HEADER (Spacious Edge-to-Edge Layout)
            item(key = "direct_messages_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.directMessagesTab.uppercase(),
                        style = FiTypography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = FiSecondaryText
                    )

                    Text(
                        text = "${strings.contactListSection} (${contacts.size})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = IosSystemBlue,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .bounceClick(scaleDown = 0.95f) { onNavigateToContactList() }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
            }

            if (directConversations.isEmpty()) {
                item(key = "direct_messages_empty") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .border(0.6.dp, FiBorder.copy(alpha = 0.65f), RoundedCornerShape(18.dp)),
                        color = FiSurface
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Chat,
                                contentDescription = strings.directMessagesTab,
                                tint = FiPrimary,
                                modifier = Modifier.size(34.dp)
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = if (searchQuery.isNotEmpty()) strings.noFriendsFound else strings.noMessagesTitle,
                                style = FiTypography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = FiPrimary,
                                fontSize = 15.sp
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = strings.contactsEmptyDesc,
                                style = FiTypography.bodySmall,
                                color = FiSecondaryText,
                                fontSize = 12.sp,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                lineHeight = 16.sp
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(FiButtonContainer)
                                    .bounceClick { onNavigateToContactList() }
                                    .padding(horizontal = 18.dp, vertical = 11.dp)
                            ) {
                                Text(
                                    text = "+ ${strings.chatNow}",
                                    color = FiButtonContent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = directConversations,
                    key = { _, conv -> "dm_${conv.partnerId}" }
                ) { index, conversation ->
                    val isLockedChat = conversation.partnerId in lockedChatIds
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(
                                fadeInSpec = tween(200),
                                placementSpec = spring(
                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                    ) {
                        PrivateConversationRowItem(
                            conversation = conversation,
                            isLocked = isLockedChat,
                            onClick = {
                                if (isLockedChat) {
                                    val act = context as? androidx.fragment.app.FragmentActivity
                                    if (act != null && com.visentastudio.fichat.data.security.BiometricHelper.isBiometricAvailable(act)) {
                                        com.visentastudio.fichat.data.security.BiometricHelper.promptBiometricAuth(
                                            activity = act,
                                            onSuccess = { onNavigateToPrivateChat(conversation.partnerId, conversation.partnerName) },
                                            onFailed = {}
                                        )
                                    } else {
                                        onNavigateToPrivateChat(conversation.partnerId, conversation.partnerName)
                                    }
                                } else {
                                    onNavigateToPrivateChat(conversation.partnerId, conversation.partnerName)
                                }
                            },
                            onTogglePin = {
                                viewModel.togglePinChat(conversation.partnerId)
                            },
                            onToggleLock = {
                                if (isPremium) {
                                    val next = proStoreChat.toggleLockedChat(conversation.partnerId)
                                    val msg = if (conversation.partnerId in next) psChat.vaultLockedToast else psChat.vaultUnlockedToast
                                    android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
                                } else {
                                    onRequirePremium(psChat.proGateNotice)
                                }
                            },
                            isLockProGated = !isPremium,
                            onDeleteChat = {
                                deletingConversationPartnerId = conversation.partnerId to conversation.partnerName
                            }
                        )
                        if (index < directConversations.size - 1) {
                            HorizontalDivider(
                                color = FiBorder.copy(alpha = 0.55f),
                                thickness = 0.5.dp,
                                modifier = Modifier.padding(start = 78.dp, end = 16.dp)
                            )
                        }
                    }
                }
            }

            // 5. END-TO-END ENCRYPTION FOOTER BADGE
            item(key = "chats_e2ee_footer") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(top = 14.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = com.visentastudio.fichat.ui.localization.LocalE2eeStrings.current.bannerVerifiedTitle,
                        tint = FiSecondaryText.copy(alpha = 0.65f),
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.offlineEncrypted,
                        style = FiTypography.labelSmall,
                        color = FiSecondaryText.copy(alpha = 0.65f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }

    // Delete Conversation Confirmation Dialog
    if (deletingConversationPartnerId != null) {
        val (partnerId, partnerName) = deletingConversationPartnerId!!
        Dialog(onDismissRequest = { deletingConversationPartnerId = null }) {
            Surface(
                modifier = Modifier
                    .width(300.dp)
                    .shadow(24.dp, RoundedCornerShape(20.dp))
                    .clip(RoundedCornerShape(20.dp)),
                color = FiSurface
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = strings.deleteConversationTitle,
                        style = FiTypography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = FiPrimary,
                        fontSize = 17.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = strings.deleteConversationDesc.replace("%s", partnerName),
                        style = FiTypography.bodySmall,
                        color = FiSecondaryText,
                        fontSize = 12.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        lineHeight = 16.sp
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.cancel,
                            color = IosSystemBlue,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .clickable { deletingConversationPartnerId = null }
                                .padding(8.dp)
                        )

                        Text(
                            text = strings.delete,
                            color = IosSystemRed,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable {
                                    viewModel.deleteConversation(partnerId)
                                    deletingConversationPartnerId = null
                                }
                                .padding(8.dp)
                        )
                    }
                }
            }
        }
    }
    }
    }
}

@Composable
private fun ActiveMeshNodeItem(
    device: MeshDevice,
    onClick: () -> Unit
) {
    val displayName = remember(device.name, device.id) {
        if (device.name.isNotBlank()) device.name else "User_${device.id.takeLast(4)}"
    }

    val isCloudOnly = device.isCloud && !device.isMesh
    val statusDotColor = when {
        !device.isConnected -> Color(0xFF8E8E93)
        isCloudOnly -> IosSystemBlue
        else -> Color(0xFF34C759)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .bounceClick { onClick() }
            .padding(vertical = 4.dp)
    ) {
        Box {
            UserAvatar(
                name = displayName,
                avatarUrl = device.photoUrl,
                identifier = device.id,
                modifier = Modifier.size(52.dp),
                fontSize = 18.sp
            )
            // Realtime Status Dot: Green for BLE Mesh, Blue for Cloud-only, Grey if offline
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(FiSurface)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(statusDotColor)
                    .align(Alignment.BottomEnd)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = displayName,
            style = FiTypography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            color = FiPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(60.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )

        val tsNode = com.visentastudio.fichat.ui.localization.LocalToolsStrings.current
        // Fast Distance / Status Label
        val distText = remember(device.distanceKm, device.isConnected, isCloudOnly, tsNode) {
            if (!device.isConnected) {
                tsNode.offlineLabel
            } else if (isCloudOnly) {
                tsNode.cloudLabel
            } else if (device.distanceKm > 0) {
                val meters = (device.distanceKm * 1000.0).toInt()
                if (meters < 100) "<100m"
                else if (meters < 1000) "${meters}m"
                else "${String.format(Locale.US, "%.1f", device.distanceKm)}km"
            } else {
                "<100m"
            }
        }

        Text(
            text = distText,
            fontSize = 10.sp,
            fontWeight = if (device.isConnected && isCloudOnly) FontWeight.Medium else FontWeight.Normal,
            maxLines = 1,
            color = when {
                !device.isConnected -> Color(0xFF8E8E93)
                isCloudOnly -> IosSystemBlue
                else -> FiSecondaryText
            }
        )
    }
}

@Composable
private fun PrivateConversationRowItem(
    conversation: DirectConversationItemData,
    isLocked: Boolean = false,
    isLockProGated: Boolean = false,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleLock: () -> Unit = {},
    onDeleteChat: () -> Unit
) {
    val psItem = com.visentastudio.fichat.ui.localization.LocalProFeaturesStrings.current
    val ts = com.visentastudio.fichat.ui.localization.LocalToolsStrings.current
    val e2eeStrings = com.visentastudio.fichat.ui.localization.LocalE2eeStrings.current
    var showMenu by remember { mutableStateOf(false) }
    val lastMsg = conversation.lastMessage
    val timeString = remember(lastMsg?.timestamp) {
        if (lastMsg == null) "" else {
            val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
            sdf.format(Date(lastMsg.timestamp))
        }
    }

    val rowContext = LocalContext.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "conversationRowPressScale"
    )

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .scale(pressScale)
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(),
                    onClick = {
                        com.visentastudio.fichat.ui.tools.HapticFeedbackHelper.performClick(rowContext)
                        onClick()
                    },
                    onLongClick = {
                        com.visentastudio.fichat.ui.tools.HapticFeedbackHelper.performTick(rowContext)
                        showMenu = true
                    }
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                UserAvatar(
                    name = conversation.partnerName,
                    avatarUrl = conversation.photoUrl,
                    identifier = conversation.partnerId,
                    modifier = Modifier.size(48.dp),
                    fontSize = 17.sp
                )
                MeshStatusDot(
                    status = if (conversation.isConnected) MeshStatus.CONNECTED else MeshStatus.DISCONNECTED,
                    size = 13.dp,
                    modifier = Modifier.align(Alignment.BottomEnd)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (conversation.isPinned) {
                            Icon(
                                imageVector = Icons.Default.PushPin,
                                contentDescription = ts.pinnedDesc,
                                tint = IosSystemBlue,
                                modifier = Modifier
                                    .size(14.dp)
                                    .padding(end = 4.dp)
                            )
                        }

                        Text(
                            text = conversation.partnerName,
                            style = FiTypography.titleMedium,
                            fontWeight = if (conversation.hasUnread) FontWeight.ExtraBold else FontWeight.Bold,
                            fontSize = 15.sp,
                            color = FiPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        if (isLocked) {
                            Spacer(modifier = Modifier.width(5.dp))
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = psItem.vaultTitle,
                                tint = com.visentastudio.fichat.ui.theme.MeshAmber,
                                modifier = Modifier
                                    .size(13.dp)
                                    .testTag("conversation_vault_lock_badge")
                            )
                        }

                        if (conversation.hasE2eeKey) {
                            Spacer(modifier = Modifier.width(5.dp))
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = e2eeStrings.bannerVerifiedTitle,
                                tint = com.visentastudio.fichat.ui.theme.FiMeshConnected,
                                modifier = Modifier
                                    .size(13.dp)
                                    .testTag("conversation_e2ee_badge")
                            )
                        } else if (conversation.lastMessage?.type == MessageType.PRIVATE_ENCRYPTED) {
                            Spacer(modifier = Modifier.width(5.dp))
                            Icon(
                                imageVector = Icons.Outlined.LockOpen,
                                contentDescription = e2eeStrings.dialogNoKeyTitle,
                                tint = com.visentastudio.fichat.ui.theme.MeshAmber,
                                modifier = Modifier.size(13.dp)
                            )
                        }

                        if (conversation.isConnected) {
                            Spacer(modifier = Modifier.width(6.dp))
                            com.visentastudio.fichat.ui.components.OfflineMeshBadge(
                                label = "MESH",
                                tint = com.visentastudio.fichat.ui.theme.FiMeshConnected
                            )
                        }
                    }

                    if (timeString.isNotEmpty()) {
                        Text(
                            text = timeString,
                            style = FiTypography.bodySmall,
                            color = if (conversation.hasUnread) Color(0xFF34C759) else FiSecondaryText,
                            fontWeight = if (conversation.hasUnread) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 11.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isTypingPreview = !conversation.typingText.isNullOrBlank()
                    if (!isTypingPreview && conversation.lastMessageIsMine && lastMsg != null) {
                        Icon(
                            imageVector = if (conversation.lastMessageSeen || lastMsg.isCloud) {
                                androidx.compose.material.icons.Icons.Default.DoneAll
                            } else {
                                androidx.compose.material.icons.Icons.Default.Check
                            },
                            contentDescription = when {
                                conversation.lastMessageSeen -> ts.seenDesc
                                lastMsg.isCloud -> ts.deliveredDesc
                                else -> ts.sentDesc
                            },
                            tint = if (conversation.lastMessageSeen) IosSystemBlue else FiSecondaryText,
                            modifier = Modifier
                                .size(14.dp)
                                .padding(end = 1.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                    }
                    Text(
                        text = when {
                            isLocked -> psItem.vaultTitle
                            isTypingPreview -> conversation.typingText.orEmpty()
                            lastMsg != null -> formatConversationPreview(lastMsg, ts)
                            else -> conversation.partnerUsername
                        },
                        style = FiTypography.bodySmall,
                        color = when {
                            isTypingPreview -> IosSystemBlue
                            conversation.hasUnread -> FiPrimary
                            lastMsg != null -> FiPrimary.copy(alpha = 0.8f)
                            else -> FiSecondaryText
                        },
                        fontWeight = if (isTypingPreview || conversation.hasUnread) FontWeight.SemiBold else FontWeight.Normal,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (conversation.hasUnread) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(IosSystemBlue)
                                .padding(horizontal = if (conversation.unreadCount > 9) 6.dp else 5.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (conversation.unreadCount > 99) "99+" else conversation.unreadCount.coerceAtLeast(1).toString(),
                                style = FiTypography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(
                onClick = { showMenu = true },
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = ts.chatOptions,
                    tint = FiSecondaryText.copy(alpha = 0.6f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false }
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = if (conversation.isPinned) ts.unpinChat else ts.pinChat,
                        fontSize = 13.sp,
                        color = FiPrimary
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.PushPin,
                        contentDescription = null,
                        tint = IosSystemBlue,
                        modifier = Modifier.size(16.dp)
                    )
                },
                onClick = {
                    showMenu = false
                    onTogglePin()
                }
            )

            DropdownMenuItem(
                text = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isLocked) psItem.vaultUnlockAction else psItem.vaultLockAction,
                            fontSize = 13.sp,
                            color = FiPrimary
                        )
                        if (isLockProGated) {
                            com.visentastudio.fichat.ui.subscription.PremiumLockBadge(
                                label = "PRO",
                                compact = true
                            )
                        }
                    }
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = com.visentastudio.fichat.ui.theme.MeshAmber,
                        modifier = Modifier.size(16.dp)
                    )
                },
                onClick = {
                    showMenu = false
                    onToggleLock()
                }
            )

            DropdownMenuItem(
                text = {
                    Text(
                        text = ts.deleteChat,
                        fontSize = 13.sp,
                        color = IosSystemRed
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        tint = IosSystemRed,
                        modifier = Modifier.size(16.dp)
                    )
                },
                onClick = {
                    showMenu = false
                    onDeleteChat()
                }
            )
        }
    }
}

@Composable
fun PublicChatRoomScreen(
    viewModel: ChatViewModel,
    isCloud: Boolean,
    onNavigateBack: () -> Unit,
    onNavigateToPrivateChat: (String, String) -> Unit = { _, _ -> },
    isPremium: Boolean = false,
    onRequirePremium: (String?) -> Unit = {},
    onGoogleSignIn: () -> Unit = {},
    languageCode: String = "SYSTEM"
) {
    val context = LocalContext.current
    val chatsTabLabels = com.visentastudio.fichat.ui.localization.LocalChatsTabLabels.current
    val cloudStrings = remember(languageCode) { cloudChatStringsFor(languageCode) }
    val e2eeStrings = remember(languageCode) {
        com.visentastudio.fichat.ui.components.e2eeUiStringsFor(languageCode)
    }
    val messages by viewModel.messages.collectAsState()
    val cloudMessages by viewModel.cloudMessages.collectAsState()
    val connectedDevices by viewModel.connectedDevices.collectAsState()
    val cloudUsers by viewModel.cloudUsers.collectAsState()
    val userProfile by viewModel.userProfile.collectAsState()
    var myLocation by remember { mutableStateOf<android.location.Location?>(null) }

    LaunchedEffect(Unit) {
        try {
            val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? android.location.LocationManager
            val gpsLoc = locationManager?.getLastKnownLocation(android.location.LocationManager.GPS_PROVIDER)
            val netLoc = locationManager?.getLastKnownLocation(android.location.LocationManager.NETWORK_PROVIDER)
            myLocation = listOfNotNull(gpsLoc, netLoc).maxByOrNull { it.time }
        } catch (_: SecurityException) {}
    }

    val offlineMeshMessages = remember(messages) {
        messages.filter { msg ->
            msg.recipientId.isNullOrBlank() &&
                !msg.isCloud &&
                msg.type != MessageType.CLOUD_PUBLIC &&
                msg.type != MessageType.PRIVATE_ENCRYPTED &&
                msg.type != MessageType.WALKIE_TALKIE &&
                !msg.content.startsWith("PTT_FRAME:") &&
                !msg.content.startsWith("DELETE_MSG:") &&
                !msg.content.startsWith("REACTION")
        }
    }

    val filteredCloudMessages = remember(cloudMessages) {
        cloudMessages.filter { msg ->
            msg.type != MessageType.WALKIE_TALKIE &&
                !msg.content.startsWith("PTT_FRAME:") &&
                !msg.content.startsWith("REACTION:")
        }
    }

    GlobalMeshChatRoomContent(
        title = if (isCloud) chatsTabLabels.onlineRoomTitle else chatsTabLabels.offlineRoomTitle,
        viewModel = viewModel,
        publicMessages = if (isCloud) filteredCloudMessages else offlineMeshMessages,
        userProfileId = userProfile.id,
        connectedCount = if (isCloud) cloudUsers.size else connectedDevices.size,
        onDismissRequest = onNavigateBack,
        isCloud = isCloud,
        onNavigateToPrivateChat = onNavigateToPrivateChat,
        isPremium = isPremium,
        onRequirePremium = onRequirePremium,
        onGoogleSignIn = onGoogleSignIn,
        myLocation = myLocation,
        cloudStrings = cloudStrings,
        e2eeStrings = e2eeStrings,
        languageCode = languageCode
    )
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun GlobalMeshChatRoomContent(
    title: String,
    viewModel: ChatViewModel,
    publicMessages: List<MeshMessage>,
    userProfileId: String,
    connectedCount: Int,
    onDismissRequest: () -> Unit,
    isCloud: Boolean = false,
    onNavigateToPrivateChat: (String, String) -> Unit = { _, _ -> },
    isPremium: Boolean = false,
    onRequirePremium: (String?) -> Unit = {},
    onGoogleSignIn: () -> Unit = {},
    myLocation: android.location.Location? = null,
    cloudStrings: CloudChatStrings = cloudChatStringsFor("SYSTEM"),
    e2eeStrings: com.visentastudio.fichat.ui.components.E2eeUiStrings = com.visentastudio.fichat.ui.components.e2eeUiStringsFor("SYSTEM"),
    languageCode: String = "SYSTEM"
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val coroutineScope = rememberCoroutineScope()

    val isCloudSignedIn by viewModel.isCloudSignedIn.collectAsState()
    val cloudUserId by viewModel.cloudUserId.collectAsState()
    val isCloudConnected by viewModel.isCloudConnected.collectAsState()
    val cloudErrorState by viewModel.cloudErrorMessage.collectAsState()
    val publicTypingUsers by viewModel.publicTypingUsers.collectAsState()
    val publicReadTimestamps by viewModel.publicReadTimestamps.collectAsState()
    val cloudUsers by viewModel.cloudUsers.collectAsState()
    val contacts by viewModel.contacts.collectAsState()
    val connectedDevices by viewModel.connectedDevices.collectAsState()
    val myUserProfile by viewModel.userProfile.collectAsState()
    val avatarLookup = remember(cloudUsers, contacts, connectedDevices, myUserProfile, cloudUserId) {
        val map = mutableMapOf<String, String>()
        connectedDevices.forEach { d ->
            val u = d.photoUrl?.takeIf { it.isNotBlank() }
            if (u != null && d.id.isNotBlank()) map[d.id] = u
        }
        contacts.forEach { c ->
            val u = c.photoUrl?.takeIf { it.isNotBlank() }
            if (u != null && c.id.isNotBlank()) map[c.id] = u
        }
        cloudUsers.forEach { d ->
            val u = d.photoUrl?.takeIf { it.isNotBlank() }
            if (u != null && d.id.isNotBlank()) map[d.id] = u
        }
        val myPhoto = myUserProfile.photoUrl?.takeIf { it.isNotBlank() }
            ?: runCatching { com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.photoUrl?.toString() }.getOrNull()?.takeIf { it.isNotBlank() }
        if (myPhoto != null) {
            if (myUserProfile.id.isNotBlank()) map[myUserProfile.id] = myPhoto
            if (!cloudUserId.isNullOrBlank()) map[cloudUserId!!] = myPhoto
        }
        map
    }
    val socialStrings = com.visentastudio.fichat.ui.localization.LocalSocialStrings.current

    val audioPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.startRecordingVoiceNote()
        } else {
            android.widget.Toast.makeText(context, strings.micPermissionVoiceNote, android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    var replyingToMessage by remember { mutableStateOf<MeshMessage?>(null) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }
    var showRoomMenu by remember { mutableStateOf(false) }
    val isRecordingVoiceNote by viewModel.isRecordingVoiceNote.collectAsState()
    val recordingDurationMs by viewModel.recordingDurationMs.collectAsState()
    val recordingAmplitudes by viewModel.recordingAmplitudes.collectAsState()
    val selectedVoiceFilter by viewModel.selectedVoiceFilter.collectAsState()
    val playingVoiceNoteId by viewModel.playingVoiceNoteId.collectAsState()
    val playbackProgress by viewModel.playbackProgress.collectAsState()
    val playbackPositionMs by viewModel.playbackPositionMs.collectAsState()
    val playbackDurationMs by viewModel.playbackDurationMs.collectAsState()
    val vnFeedback = remember(languageCode) {
        com.visentastudio.fichat.ui.localization.voiceNoteFeedbackFor(languageCode)
    }
    DisposableEffect(Unit) {
        onDispose {
            viewModel.stopPlayingVoiceNote()
            viewModel.discardVoiceNote()
        }
    }
    val listState = rememberLazyListState()

    val showScrollToBottom by remember {
        derivedStateOf { listState.canScrollForward }
    }
    var unreadWhileScrolled by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    var lastObservedPublicCount by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    var hasInitialPublicScrolled by remember { mutableStateOf(false) }

    LaunchedEffect(showScrollToBottom) {
        if (!showScrollToBottom) {
            unreadWhileScrolled = 0
        }
    }

    val cloudEmerald = Color(0xFF10B981)
    val cloudAmber = Color(0xFFF59E0B)

    if (showClearConfirmDialog) {
        com.visentastudio.fichat.ui.components.IosDeleteConfirmationDialog(
            isSender = false,
            onDismissRequest = { showClearConfirmDialog = false },
            onDeleteForMe = {
                viewModel.clearChat(isCloud = isCloud)
                showClearConfirmDialog = false
            }
        )
    }

    androidx.compose.runtime.DisposableEffect(isCloud) {
        onDispose {
            if (isCloud) {
                viewModel.onCloudTypingChanged("")
            }
        }
    }

    LaunchedEffect(publicMessages.size, isCloud, isCloudSignedIn) {
        if (publicMessages.isEmpty()) {
            lastObservedPublicCount = 0
            unreadWhileScrolled = 0
            return@LaunchedEffect
        }
        val latest = publicMessages.last()
        val isMine = (userProfileId.isNotBlank() && latest.senderId == userProfileId) ||
            (!cloudUserId.isNullOrBlank() && latest.senderId == cloudUserId)
        val addedCount = (publicMessages.size - lastObservedPublicCount).coerceAtLeast(0)

        if (!hasInitialPublicScrolled || !showScrollToBottom || isMine) {
            hasInitialPublicScrolled = true
            unreadWhileScrolled = 0
            listState.animateScrollToItem(publicMessages.size - 1)
        } else if (addedCount > 0) {
            unreadWhileScrolled += addedCount
        }
        lastObservedPublicCount = publicMessages.size

        if (isCloud && isCloudSignedIn) {
            val latestTs = publicMessages.maxOfOrNull { it.timestamp } ?: 0L
            if (latestTs > 0L) {
                viewModel.markPublicChatRead(latestTs)
            }
        }
    }

    BackHandler { onDismissRequest() }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = FiBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(FiBackground)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
        ) {
            // Seamless Edge-to-Edge Top App Bar
            Surface(
                color = FiSurface,
                shadowElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Top)
                    )
                ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 4.dp, end = 6.dp, top = 6.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onDismissRequest,
                                modifier = Modifier.testTag("cloud_chat_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = strings.back,
                                    tint = FiPrimary
                                )
                            }

                            // Clean Room Icon without background box
                            Box(
                                modifier = Modifier.size(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                val badgeColor = when {
                                    !isCloud -> IosSystemBlue
                                    !isCloudSignedIn -> cloudAmber
                                    else -> cloudEmerald
                                }
                                Icon(
                                    imageVector = when {
                                        !isCloud -> Icons.Default.Forum
                                        isCloudSignedIn -> Icons.Default.Public
                                        else -> Icons.Default.CloudOff
                                    },
                                    contentDescription = null,
                                    tint = badgeColor,
                                    modifier = Modifier.size(26.dp)
                                )
                                if (isCloud) {
                                    val dotColor = when {
                                        !isCloudSignedIn -> cloudAmber
                                        isCloudConnected -> cloudEmerald
                                        else -> cloudAmber
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .align(Alignment.BottomEnd)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                            .border(1.5.dp, FiSurface, CircleShape)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    style = FiTypography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = FiPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                                val subtitleText = when {
                                    !isCloud -> "$connectedCount ${strings.activeNodes}"
                                    !isCloudSignedIn -> cloudStrings.notSignedInGoogle
                                    isCloudConnected && connectedCount > 0 -> cloudStrings.connectedWithCount(connectedCount)
                                    isCloudConnected -> cloudStrings.connectedRealtime
                                    else -> cloudStrings.connectingServer
                                }
                                val subtitleColor = when {
                                    !isCloud -> FiSecondaryText
                                    !isCloudSignedIn -> cloudAmber
                                    isCloudConnected -> cloudEmerald
                                    else -> FiSecondaryText
                                }
                                Text(
                                    text = subtitleText,
                                    style = FiTypography.bodySmall,
                                    fontSize = 12.sp,
                                    fontWeight = if (isCloud && isCloudConnected) FontWeight.Medium else FontWeight.Normal,
                                    color = subtitleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Box {
                                IconButton(
                                    onClick = { showRoomMenu = true },
                                    modifier = Modifier.testTag("cloud_chat_menu_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = cloudStrings.menuDesc,
                                        tint = FiSecondaryText
                                    )
                                }

                                DropdownMenu(
                                    expanded = showRoomMenu,
                                    onDismissRequest = { showRoomMenu = false },
                                    containerColor = FiSurface
                                ) {
                                    if (isCloud) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = cloudStrings.refreshConnection,
                                                    color = FiPrimary,
                                                    fontSize = 14.sp
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.Refresh,
                                                    contentDescription = null,
                                                    tint = cloudEmerald,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            onClick = {
                                                showRoomMenu = false
                                                viewModel.refreshCloudConnection()
                                            }
                                        )
                                        if (!isCloudSignedIn) {
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = cloudStrings.signInWithGoogle,
                                                        color = IosSystemBlue,
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 14.sp
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Filled.Login,
                                                        contentDescription = null,
                                                        tint = IosSystemBlue,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                },
                                                onClick = {
                                                    showRoomMenu = false
                                                    onGoogleSignIn()
                                                }
                                            )
                                        }
                                    } else {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = strings.delete,
                                                    color = IosSystemRed,
                                                    fontSize = 14.sp
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = null,
                                                    tint = IosSystemRed,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            onClick = {
                                                showRoomMenu = false
                                                showClearConfirmDialog = true
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = FiBorder.copy(alpha = 0.65f), thickness = 0.5.dp)
                    }
                }

                // Offline Mesh Info Banner (clarifies local no-Firebase broadcast vs private E2EE)
                if (!isCloud) {
                    com.visentastudio.fichat.ui.components.PublicOfflineMeshBanner(
                        strings = e2eeStrings
                    )
                }

                // Sign-In Banner for Cloud Chat when logged out
                AnimatedVisibility(visible = isCloud && !isCloudSignedIn) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = cloudAmber.copy(alpha = 0.11f),
                        border = BorderStroke(1.dp, cloudAmber.copy(alpha = 0.30f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudOff,
                                contentDescription = null,
                                tint = cloudAmber,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = cloudStrings.signInBannerDesc,
                                style = FiTypography.bodySmall,
                                color = FiPrimary,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = onGoogleSignIn,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = IosSystemBlue,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 36.dp)
                                    .testTag("cloud_chat_signin_button")
                            ) {
                                Text(
                                    text = cloudStrings.signInButton,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Dismissible Error Banner for Cloud RTDB failures
                AnimatedVisibility(visible = isCloud && cloudErrorState != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = IosSystemRed.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, IosSystemRed.copy(alpha = 0.30f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = IosSystemRed,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = cloudErrorState?.let { cloudStrings.formatError(it) }.orEmpty(),
                                style = FiTypography.bodySmall,
                                color = FiPrimary,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { viewModel.clearCloudError() },
                                modifier = Modifier.testTag("cloud_error_dismiss_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = strings.close,
                                    tint = FiSecondaryText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Message List Area
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (publicMessages.isEmpty() && isCloud && isCloudSignedIn && !isCloudConnected) {
                        com.visentastudio.fichat.ui.components.ShimmerMessageList(
                            count = 6,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (publicMessages.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .widthIn(max = 320.dp)
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val accent = when {
                                !isCloud -> IosSystemBlue
                                !isCloudSignedIn -> cloudAmber
                                else -> cloudEmerald
                            }
                            Icon(
                                imageVector = when {
                                    !isCloud -> Icons.Default.Forum
                                    isCloudSignedIn -> Icons.Default.Public
                                    else -> Icons.Default.CloudOff
                                },
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = if (isCloud && !isCloudSignedIn) cloudStrings.emptySignInTitle else strings.noMessagesTitle,
                                style = FiTypography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = FiPrimary,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = when {
                                    isCloud && !isCloudSignedIn ->
                                        cloudStrings.emptySignInSubtitle
                                    isCloud ->
                                        cloudStrings.emptyCloudSubtitle
                                    else ->
                                        strings.noMessagesSubtitle
                                },
                                style = FiTypography.bodySmall,
                                color = FiSecondaryText,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            if (isCloud && !isCloudSignedIn) {
                                Spacer(modifier = Modifier.height(18.dp))
                                Button(
                                    onClick = onGoogleSignIn,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = IosSystemBlue,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("cloud_empty_signin_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Login,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = cloudStrings.signInWithGoogle,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .imeNestedScroll(),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            itemsIndexed(
                                items = publicMessages,
                                key = { _, msg -> msg.id },
                                contentType = { _, msg -> msg.type }
                            ) { index, message ->
                                val showDateHeader = index == 0 || formatDateHeader(publicMessages[index - 1].timestamp) != formatDateHeader(message.timestamp)
                                if (showDateHeader) {
                                    ChatDateHeaderItem(dateText = formatDateHeader(message.timestamp))
                                }
                                val enrichedMessage = remember(message, avatarLookup) {
                                    if (!message.senderPhotoUrl.isNullOrBlank()) {
                                        message
                                    } else {
                                        val fallbackUrl = avatarLookup[message.senderId]
                                            ?: avatarLookup.entries.firstOrNull { (k, _) ->
                                                com.visentastudio.fichat.domain.model.formatDisplayUid(k) ==
                                                    com.visentastudio.fichat.domain.model.formatDisplayUid(message.senderId)
                                            }?.value
                                        if (fallbackUrl != null) message.copy(senderPhotoUrl = fallbackUrl) else message
                                    }
                                }
                                val groupReadCount = remember(isCloud, publicReadTimestamps, message.timestamp, message.senderId, cloudUserId, userProfileId) {
                                    if (!isCloud || publicReadTimestamps.isEmpty()) {
                                        0
                                    } else {
                                        publicReadTimestamps.count { (readerUid, readTs) ->
                                            readerUid != cloudUserId &&
                                                readerUid != userProfileId &&
                                                readerUid != message.senderId &&
                                                readTs >= message.timestamp
                                        }
                                    }
                                }
                                PublicChatMessageItem(
                                    message = enrichedMessage,
                                    currentUserId = if (isCloud) (cloudUserId ?: userProfileId) else userProfileId,
                                    secondaryUserId = userProfileId,
                                    modifier = Modifier.animateItem(
                                        fadeInSpec = tween(220),
                                        placementSpec = spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    ),
                                    playingMessageId = playingVoiceNoteId,
                                    playbackProgress = playbackProgress,
                                    playbackPositionMs = playbackPositionMs,
                                    playbackDurationMs = playbackDurationMs,
                                    onPlayVoiceNote = { msgId, base64Audio -> viewModel.playVoiceNote(msgId, base64Audio) },
                                    onStopVoiceNote = { viewModel.stopPlayingVoiceNote() },
                                    onSeekVoiceNote = { msgId, progress -> viewModel.seekVoiceNote(msgId, progress) },
                                    resolveVoiceNoteDurationMs = { msgId, base64Audio -> viewModel.resolveVoiceNoteDurationMs(msgId, base64Audio) },
                                    onReply = { msg -> replyingToMessage = msg },
                                    onQuickReact = { targetMsg, emoji ->
                                        if (isCloud && !isCloudSignedIn) {
                                            onGoogleSignIn()
                                        } else {
                                            viewModel.reactToMessage(
                                                targetMessage = targetMsg,
                                                emoji = emoji,
                                                isCloud = isCloud
                                            )
                                        }
                                    },
                                    onDeleteForMe = { messageId -> viewModel.deleteMessageForMe(messageId, isCloud = isCloud) },
                                    onDeleteForEveryone = { messageId -> viewModel.deleteMessageForEveryone(messageId, isCloud = isCloud) },
                                    onPrivateMessage = { senderId, senderName ->
                                        onDismissRequest()
                                        onNavigateToPrivateChat(senderId, senderName)
                                    },
                                    readByCount = groupReadCount,
                                    isGroupChat = isCloud,
                                    showMeshIndicator = !isCloud
                                )
                            }
                        }

                        // Floating Scroll-to-Bottom Button with bouncing unread badge
                        ChatScrollToBottomFab(
                            visible = showScrollToBottom,
                            unreadCount = unreadWhileScrolled,
                            contentDescription = cloudStrings.scrollToBottom,
                            testTagName = "cloud_chat_scroll_bottom_button",
                            surfaceColor = FiSurface,
                            borderColor = FiBorder,
                            iconTint = FiPrimary,
                            accentColor = if (isCloud) cloudEmerald else IosSystemBlue,
                            onClick = {
                                unreadWhileScrolled = 0
                                coroutineScope.launch {
                                    if (publicMessages.isNotEmpty()) {
                                        listState.animateScrollToItem(publicMessages.size - 1)
                                    }
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 14.dp, bottom = 12.dp)
                        )
                    }
                }

                // Bottom Chat Input wrapped in FiSurface with union(navigationBars, ime) so it always
                // stays visible above both soft keyboard and 3-button/gesture navigation bars on all phones
                Surface(
                    color = FiSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(
                                WindowInsets.navigationBars
                                    .union(WindowInsets.navigationBarsIgnoringVisibility)
                                    .union(WindowInsets.ime)
                                    .only(WindowInsetsSides.Bottom)
                            )
                    ) {
                        AnimatedVisibility(visible = isCloud && publicTypingUsers.isNotEmpty()) {
                            val label = if (publicTypingUsers.size == 1) {
                                socialStrings.typingOne(publicTypingUsers.first())
                            } else {
                                socialStrings.typingMultiple(publicTypingUsers.size)
                            }
                            com.visentastudio.fichat.ui.components.TypingIndicatorBubble(label = label)
                        }

                        ChatInput(
                            replyingToMessage = replyingToMessage,
                            onCancelReply = { replyingToMessage = null },
                            isRecordingVoiceNote = isRecordingVoiceNote,
                            recordingDurationMs = recordingDurationMs,
                            recordingAmplitudes = recordingAmplitudes,
                            selectedVoiceFilter = selectedVoiceFilter,
                            onSelectVoiceFilter = { viewModel.setVoiceFilter(it) },
                            isCloud = isCloud,
                            isPremium = isPremium,
                            languageCode = languageCode,
                            onRequirePremium = { onRequirePremium(socialStrings.cloudProOnlyDesc) },
                            onTextChanged = { if (isCloud) viewModel.onCloudTypingChanged(it) },
                            onStartVoiceNote = {
                                if (isCloud && !isCloudSignedIn) {
                                    android.widget.Toast.makeText(
                                        context,
                                        cloudStrings.voiceNoteSignInToast,
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                    onGoogleSignIn()
                                    return@ChatInput
                                }
                                if (androidx.core.content.ContextCompat.checkSelfPermission(
                                        context,
                                        android.Manifest.permission.RECORD_AUDIO
                                    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                                ) {
                                    if (!viewModel.startRecordingVoiceNote()) {
                                        android.widget.Toast.makeText(
                                            context,
                                            vnFeedback.recordFailedToast,
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                } else {
                                    audioPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            onStopVoiceNote = {
                                when (viewModel.stopRecordingAndSendVoiceNote(replyingToMessage, isCloud = isCloud)) {
                                    is com.visentastudio.fichat.data.media.VoiceNoteStopResult.TooShort -> {
                                        android.widget.Toast.makeText(
                                            context,
                                            vnFeedback.tooShortToast,
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                    is com.visentastudio.fichat.data.media.VoiceNoteStopResult.Failed -> {
                                        android.widget.Toast.makeText(
                                            context,
                                            vnFeedback.recordFailedToast,
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                    else -> Unit
                                }
                                replyingToMessage = null
                            },
                            onMaxVoiceNoteReached = {
                                android.widget.Toast.makeText(
                                    context,
                                    vnFeedback.maxDurationToast,
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            },
                            onDiscardVoiceNote = { viewModel.discardVoiceNote() },
                            onSendMessage = { text, isSelfDestruct ->
                                if (isCloud) {
                                    if (!isCloudSignedIn) {
                                        viewModel.sendCloudMessage(
                                            content = text,
                                            replyToMessage = replyingToMessage,
                                            isSelfDestruct = isSelfDestruct
                                        )
                                        onGoogleSignIn()
                                    } else {
                                        viewModel.sendCloudMessage(
                                            content = text,
                                            replyToMessage = replyingToMessage,
                                            isSelfDestruct = isSelfDestruct
                                        )
                                    }
                                } else {
                                    viewModel.sendMessage(
                                        content = text,
                                        replyToMessage = replyingToMessage,
                                        isSelfDestruct = isSelfDestruct
                                    )
                                }
                                replyingToMessage = null
                            },
                            onSendLocation = {
                                if (!isCloud) {
                                    viewModel.sendLocationMessage()
                                } else {
                                    if (!isCloudSignedIn) {
                                        onGoogleSignIn()
                                        return@ChatInput
                                    }
                                    val resolvedLoc = myLocation ?: run {
                                        try {
                                            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? android.location.LocationManager
                                            val gps = lm?.getLastKnownLocation(android.location.LocationManager.GPS_PROVIDER)
                                            val net = lm?.getLastKnownLocation(android.location.LocationManager.NETWORK_PROVIDER)
                                            listOfNotNull(gps, net).maxByOrNull { it.time }
                                        } catch (_: SecurityException) {
                                            null
                                        }
                                    }
                                    if (resolvedLoc != null) {
                                        viewModel.sendCloudLocationMessage(resolvedLoc.latitude, resolvedLoc.longitude)
                                    } else {
                                        android.widget.Toast.makeText(
                                            context,
                                            cloudStrings.locationUnavailableToast,
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            },
                            onSendImage = { base64Image ->
                                if (isCloud) {
                                    if (!isCloudSignedIn) {
                                        viewModel.sendCloudMessage(
                                            content = base64Image,
                                            type = MessageType.IMAGE_FILE
                                        )
                                        onGoogleSignIn()
                                    } else {
                                        viewModel.sendCloudMessage(
                                            content = base64Image,
                                            type = MessageType.IMAGE_FILE
                                        )
                                    }
                                } else {
                                    viewModel.sendMessage(
                                        content = base64Image,
                                        type = MessageType.IMAGE_FILE
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }
}

private fun isDeviceMatchingPartner(
    dev: MeshDevice,
    partnerId: String,
    partnerName: String,
    contact: ContactEntity?
): Boolean {
    if (!dev.isConnected) return false
    val devId = dev.id.trim()
    val cleanPartnerId = partnerId.trim()
    val cleanPartnerName = partnerName.trim().lowercase()
    val cleanDevName = dev.name.trim().lowercase()

    // 1. Exact ID match
    if (devId == cleanPartnerId) return true

    // 2. ID prefix or display UID match (e.g. 8-char short ID vs 36-char UUID)
    if (devId.length >= 8 && cleanPartnerId.length >= 8 && (devId.startsWith(cleanPartnerId) || cleanPartnerId.startsWith(devId))) return true
    if (com.visentastudio.fichat.domain.model.formatDisplayUid(devId) == com.visentastudio.fichat.domain.model.formatDisplayUid(cleanPartnerId)) return true

    // 3. Name match (if name is valid and not generic fallback)
    if (cleanDevName.isNotBlank() && !cleanDevName.startsWith("fichat node")) {
        if (cleanPartnerName.isNotBlank() && cleanDevName == cleanPartnerName) return true
        if (contact != null && contact.name.isNotBlank() && cleanDevName == contact.name.trim().lowercase()) return true
    }

    return false
}

private fun formatConversationPreview(
    lastMsg: MeshMessage?,
    ts: com.visentastudio.fichat.ui.localization.ToolsStrings
): String {
    if (lastMsg == null) return ""
    return when (lastMsg.type) {
        MessageType.AUDIO_VOICE_NOTE -> "🎤 ${ts.voiceNoteLabel}"
        MessageType.IMAGE_FILE -> ts.photoLabel
        MessageType.LOCATION -> ts.locationShareLabel
        MessageType.FILE_ATTACHMENT -> ts.fileDocumentLabel
        MessageType.SOS_BEACON -> ts.sosSignalLabel
        MessageType.WALKIE_TALKIE -> ts.radioIntercomLabel
        else -> {
            val content = lastMsg.content.trim()
            if (content.startsWith("PTT_FRAME:")) {
                ts.radioIntercomLabel
            } else if (lastMsg.type == MessageType.PRIVATE_ENCRYPTED) {
                if (isRawBase64Payload(content)) ts.encryptedMessageLabel else content
            } else if (isRawBase64Payload(content)) {
                ts.photoAttachmentLabel
            } else {
                content
            }
        }
    }
}

private fun isRawBase64Payload(text: String): Boolean {
    val trimmed = text.trim()
    if (trimmed.startsWith("E2E1:") || trimmed.startsWith("E2E2:")) return true
    if (trimmed.length < 30) return false
    if (trimmed.startsWith("AAAA") || trimmed.startsWith("/9j/") || trimmed.startsWith("iVBORw") || trimmed.startsWith("eyJ") || trimmed.startsWith("MII")) return true
    val noSpace = !trimmed.contains(" ")
    return noSpace && trimmed.all { it.isLetterOrDigit() || it == '+' || it == '/' || it == '=' }
}
