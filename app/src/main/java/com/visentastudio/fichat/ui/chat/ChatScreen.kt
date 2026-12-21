@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class
)

package com.visentastudio.fichat.ui.chat

import android.content.Context
import androidx.compose.ui.platform.LocalContext
import com.visentastudio.fichat.data.local.entity.ContactEntity
import com.visentastudio.fichat.data.security.CryptoManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import com.visentastudio.fichat.ui.components.ChatDateHeaderItem
import com.visentastudio.fichat.ui.components.formatDateHeader
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import com.visentastudio.fichat.R
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
    val unreadCount: Int = 0
)

@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    onNavigateToContactList: () -> Unit,
    onNavigateToPrivateChat: (contactId: String, contactName: String) -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToOfflineAi: () -> Unit = {},
    offlineAiReady: Boolean = false,
    offlineAiLanguage: String = "system",
    isPremium: Boolean = false,
    onRequirePremium: (String?) -> Unit = {}
) {
    val messages by viewModel.messages.collectAsState()
    val contacts by viewModel.contacts.collectAsState()
    val meshStatus by viewModel.meshStatus.collectAsState()
    val connectedDevices by viewModel.connectedDevices.collectAsState()
    val userProfile by viewModel.userProfile.collectAsState()

    var selectedTabIndex by remember { mutableIntStateOf(0) }

    val context = LocalContext.current
    val strings = LocalAppStrings.current
    var myLocation by remember { mutableStateOf<android.location.Location?>(null) }

    LaunchedEffect(Unit) {
        try {
            val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? android.location.LocationManager
            val gpsLoc = locationManager?.getLastKnownLocation(android.location.LocationManager.GPS_PROVIDER)
            val netLoc = locationManager?.getLastKnownLocation(android.location.LocationManager.NETWORK_PROVIDER)
            myLocation = listOfNotNull(gpsLoc, netLoc).maxByOrNull { it.time }
        } catch (_: SecurityException) {}
    }

    val activeConnectedDevices = remember(connectedDevices) {
        connectedDevices.filter { it.isConnected }
            .sortedByDescending { it.lastSeen }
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

    var showGlobalChatRoom by remember { mutableStateOf(false) }
    var showGlobalCloudChatRoom by remember { mutableStateOf(false) }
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
    val directConversations = remember(messages, contacts, connectedDeviceIds, connectedDeviceMap, pinnedPartnerIds, userProfile.id, searchQuery, cryptoManager) {
        val currentUid = userProfile.id

        val privateMsgs = messages.filter { msg ->
            val isPrivate = !msg.recipientId.isNullOrBlank() || msg.type == MessageType.PRIVATE_ENCRYPTED
            val isMine = currentUid.isNotBlank() && (msg.senderId == currentUid || msg.recipientId == currentUid)
            val isNotPtt = msg.type != MessageType.WALKIE_TALKIE && !msg.content.startsWith("PTT_FRAME:")
            isPrivate && isMine && isNotPtt
        }

        val groupedByPartner = privateMsgs.groupBy { msg ->
            val senderIsMe = msg.senderId == currentUid
            if (senderIsMe) msg.recipientId ?: "" else msg.senderId
        }.filterKeys { it.isNotBlank() && it != currentUid }

        val allPartnerIds = (contacts.map { it.id } + groupedByPartner.keys).toSet()

        allPartnerIds.mapNotNull { partnerId ->
            if (partnerId.isBlank() || (currentUid.isNotBlank() && partnerId == currentUid)) return@mapNotNull null
            val contact = contacts.find { it.id == partnerId }
            val partnerMsgs = groupedByPartner[partnerId] ?: emptyList()
            val isPinned = pinnedPartnerIds.contains(partnerId)

            // Hide conversation from list if empty and not pinned
            if (partnerMsgs.isEmpty() && !isPinned) return@mapNotNull null

            val rawLastMsg = partnerMsgs.lastOrNull()
            val unreadMsgs = partnerMsgs.filter { it.senderId == partnerId && it.seenTimestamp == null }
            val hasUnread = unreadMsgs.isNotEmpty()
            val unreadCount = unreadMsgs.size

            val lastMsg = if (rawLastMsg != null && rawLastMsg.type == MessageType.PRIVATE_ENCRYPTED && contact?.publicKey != null) {
                try {
                    val decrypted = cryptoManager.decryptMessage(rawLastMsg.content, contact.publicKey)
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
                ?: rawLastMsg?.takeIf { it.senderId != currentUid && it.senderName.isNotBlank() }?.senderName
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

            DirectConversationItemData(
                partnerId = partnerId,
                partnerName = partnerName,
                partnerUsername = partnerUsername,
                lastMessage = lastMsg,
                isConnected = isConnected,
                photoUrl = contact?.photoUrl,
                isPinned = isPinned,
                hasUnread = hasUnread,
                unreadCount = unreadCount
            )
        }.sortedWith(
            compareByDescending<DirectConversationItemData> { it.isPinned }
                .thenByDescending { it.lastMessage?.timestamp ?: 0L }
        )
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
        // iOS Large Title Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = strings.chatsTitle,
                    style = FiTypography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    fontSize = 32.sp,
                    color = FiPrimary,
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = if (activeConnectedDevices.isNotEmpty()) "${activeConnectedDevices.size} ${strings.activeConnected}" else strings.mapNearbyNetwork,
                    style = FiTypography.bodySmall,
                    color = FiSecondaryText,
                    fontSize = 12.sp
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                val aiStringsHeader = remember(offlineAiLanguage) {
                    com.visentastudio.fichat.ui.ai.offlineAiStringsFor(offlineAiLanguage)
                }
                IconButton(
                    onClick = { onNavigateToOfflineAi() },
                    modifier = Modifier.testTag("open_offline_ai_header_button")
                ) {
                    com.visentastudio.fichat.ui.ai.OfflineAiBrandIcon(
                        contentDescription = aiStringsHeader.title,
                        modifier = Modifier.size(24.dp)
                    )
                }
                // New Direct Message / Contact List Button
                IconButton(
                    onClick = { onNavigateToContactList() },
                    modifier = Modifier.testTag("open_contact_list_button")
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.message),
                        contentDescription = strings.dmAndContactsTitle,
                        tint = FiPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        // Search Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                placeholder = { Text(strings.searchContactsHint, fontSize = 13.sp, color = FiSecondaryText) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = strings.search,
                        tint = FiSecondaryText,
                        modifier = Modifier.size(20.dp)
                    )
                },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = FiSurface,
                    unfocusedContainerColor = FiSurface,
                    focusedBorderColor = IosSystemBlue,
                    unfocusedBorderColor = FiBorder
                ),
                singleLine = true
            )
        }

        val hardwareStatus by viewModel.networkHardwareStatus.collectAsState()

        val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
        ) { _ ->
            viewModel.rescanMesh()
        }

        if (hardwareStatus.needsAttention) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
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
        } else if (meshStatus != MeshStatus.CONNECTED) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                MeshConnectionCard(
                    connectedCount = connectedDevices.size,
                    meshStatus = meshStatus,
                    onClick = { viewModel.rescanMesh() }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Segmented Tab for Offline vs Online
            item {
                androidx.compose.foundation.layout.Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(FiSurfaceVariant)
                        .padding(3.dp)
                ) {
                    listOf(strings.publicMeshTab, strings.cloudGlobalTab).forEachIndexed { index, title ->
                        androidx.compose.foundation.layout.Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selectedTabIndex == index) FiSurface else Color.Transparent)
                                .clickable { selectedTabIndex = index }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = title,
                                style = FiTypography.bodySmall,
                                fontWeight = if (selectedTabIndex == index) FontWeight.Bold else FontWeight.Medium,
                                color = if (selectedTabIndex == index) FiPrimary else FiSecondaryText
                            )
                        }
                    }
                }
            }

            // 1. PINNED HERO CARD: GLOBAL CHAT BAR (Conditional on tab)
            item {
                Text(
                    text = if (selectedTabIndex == 0) strings.publicMeshTab.uppercase() else strings.cloudGlobalTab.uppercase(),
                    style = FiTypography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = FiSecondaryText,
                    modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                )

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(2.dp, RoundedCornerShape(20.dp))
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { 
                            if (selectedTabIndex == 0) showGlobalChatRoom = true else showGlobalCloudChatRoom = true 
                        },
                    color = FiSurface
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Global Chat Icon
                        Icon(
                            painter = painterResource(id = R.drawable.messages),
                            contentDescription = strings.chatsTitle,
                            tint = if (selectedTabIndex == 0) FiPrimary else Color(0xFF34C759),
                            modifier = Modifier.size(28.dp)
                        )

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (selectedTabIndex == 0) strings.publicMeshTab else strings.cloudGlobalTab,
                                    style = FiTypography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = FiPrimary
                                )
                                if (selectedTabIndex == 0) {
                                    Spacer(modifier = Modifier.width(6.dp))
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
                                            color = IosSystemBlue
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(3.dp))

                            Text(
                                text = if (selectedTabIndex == 0) {
                                    if (latestOfflineMessage != null) {
                                        "${latestOfflineMessage.senderName}: ${formatConversationPreview(latestOfflineMessage)}"
                                    } else {
                                        strings.noMessagesSubtitle
                                    }
                                } else {
                                    if (latestCloudMessage != null) {
                                        "${latestCloudMessage.senderName}: ${formatConversationPreview(latestCloudMessage)}"
                                    } else {
                                        strings.noMessagesSubtitle
                                    }
                                },
                                style = FiTypography.bodySmall,
                                color = FiSecondaryText,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                            contentDescription = strings.openChat,
                            tint = FiSecondaryText.copy(alpha = 0.5f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // 2. FEATURED OFFLINE AI ASSISTANT CARD
            item {
                val aiStrings = remember(offlineAiLanguage) {
                    com.visentastudio.fichat.ui.ai.offlineAiStringsFor(offlineAiLanguage)
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(2.dp, RoundedCornerShape(20.dp))
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onNavigateToOfflineAi() }
                        .testTag("offline_ai_chat_card"),
                    color = FiSurface
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        com.visentastudio.fichat.ui.ai.OfflineAiBrandIcon(
                            contentDescription = aiStrings.title,
                            modifier = Modifier.size(30.dp)
                        )

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = aiStrings.title,
                                    style = FiTypography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = FiPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(FiSurfaceVariant)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = aiStrings.badgeOffline,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = FiSecondaryText
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = if (offlineAiReady) aiStrings.cardSubtitleReady else aiStrings.cardSubtitleDownload,
                                style = FiTypography.bodySmall,
                                color = FiSecondaryText,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                            contentDescription = aiStrings.title,
                            tint = FiSecondaryText.copy(alpha = 0.5f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // 3. ACTIVE MESH NODES NEARBY HORIZONTAL AVATAR ROW
            if (activeConnectedDevices.isNotEmpty()) {
                item {
                    Text(
                        text = "${strings.activeUsersTitle.uppercase()} (${activeConnectedDevices.size})",
                        style = FiTypography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = FiSecondaryText,
                        modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                    )

                    LazyRow(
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
                                        text = "View All",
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

            // 4. PRIVATE CHATS LIST SECTION (OBROLAN PRIBADI)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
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
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = FiPrimary,
                        modifier = Modifier.clickable { onNavigateToContactList() }
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                if (directConversations.isEmpty()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(1.dp, RoundedCornerShape(18.dp))
                            .clip(RoundedCornerShape(18.dp)),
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
                                modifier = Modifier.size(36.dp)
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
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(FiButtonContainer)
                                    .bounceClick { onNavigateToContactList() }
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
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
                } else {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(1.dp, RoundedCornerShape(18.dp))
                            .clip(RoundedCornerShape(18.dp)),
                        color = FiSurface
                    ) {
                        Column {
                            directConversations.forEachIndexed { index, conversation ->
                                PrivateConversationRowItem(
                                    conversation = conversation,
                                    onClick = {
                                        onNavigateToPrivateChat(conversation.partnerId, conversation.partnerName)
                                    },
                                    onTogglePin = {
                                        viewModel.togglePinChat(conversation.partnerId)
                                    },
                                    onDeleteChat = {
                                        deletingConversationPartnerId = conversation.partnerId to conversation.partnerName
                                    }
                                )
                                if (index < directConversations.size - 1) {
                                    HorizontalDivider(color = FiBorder, thickness = 0.5.dp, modifier = Modifier.padding(start = 64.dp))
                                }
                            }
                        }
                    }
                }
            }

            // 5. END-TO-END ENCRYPTION FOOTER BADGE
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = "End-to-End Encrypted",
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

    // Full Public Global Offline Mesh Chat Room Sheet/Dialog
    if (showGlobalChatRoom) {
        GlobalMeshChatRoomDialog(
            title = strings.publicMeshTab,
            viewModel = viewModel,
            publicMessages = offlineMeshMessages,
            userProfileId = userProfile.id,
            connectedCount = connectedDevices.size,
            onDismissRequest = { showGlobalChatRoom = false },
            onNavigateToPrivateChat = onNavigateToPrivateChat,
            isPremium = isPremium,
            onRequirePremium = onRequirePremium
        )
    }

    if (showGlobalCloudChatRoom) {
        GlobalMeshChatRoomDialog(
            title = strings.cloudGlobalTab,
            viewModel = viewModel,
            publicMessages = filteredCloudMessages,
            userProfileId = userProfile.id,
            connectedCount = -1,
            onDismissRequest = { showGlobalCloudChatRoom = false },
            isCloud = true,
            onNavigateToPrivateChat = onNavigateToPrivateChat,
            isPremium = isPremium,
            onRequirePremium = onRequirePremium
        )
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
            // Realtime Status Dot: Green if active connected, Grey if offline
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(FiSurface)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(if (device.isConnected) Color(0xFF34C759) else Color(0xFF8E8E93))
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

        // Fast Distance / Status Label
        val distText = remember(device.distanceKm, device.isConnected, device.isCloud) {
            if (!device.isConnected) {
                "Offline"
            } else if (device.isCloud) {
                "Cloud"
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
            color = if (device.isConnected) FiSecondaryText else Color(0xFF8E8E93)
        )
    }
}

@Composable
private fun PrivateConversationRowItem(
    conversation: DirectConversationItemData,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onDeleteChat: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    val lastMsg = conversation.lastMessage
    val timeString = remember(lastMsg?.timestamp) {
        if (lastMsg == null) "" else {
            val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
            sdf.format(Date(lastMsg.timestamp))
        }
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { showMenu = true }
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                UserAvatar(
                    name = conversation.partnerName,
                    avatarUrl = conversation.photoUrl,
                    identifier = conversation.partnerId,
                    modifier = Modifier.size(44.dp),
                    fontSize = 16.sp
                )
                MeshStatusDot(
                    status = if (conversation.isConnected) MeshStatus.CONNECTED else MeshStatus.DISCONNECTED,
                    size = 12.dp,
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
                                contentDescription = "Sematkan",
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
                            overflow = TextOverflow.Ellipsis
                        )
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
                    Text(
                        text = if (lastMsg != null) {
                            formatConversationPreview(lastMsg)
                        } else {
                            conversation.partnerUsername
                        },
                        style = FiTypography.bodySmall,
                        color = if (conversation.hasUnread) FiPrimary else (if (lastMsg != null) FiPrimary.copy(alpha = 0.8f) else FiSecondaryText),
                        fontWeight = if (conversation.hasUnread) FontWeight.SemiBold else FontWeight.Normal,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (conversation.hasUnread) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF34C759))
                        )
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
                    contentDescription = "Chat Options",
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
                        text = if (conversation.isPinned) "Unpin Chat" else "Pin Chat",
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
                    Text(
                        text = "Delete Chat",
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
private fun GlobalMeshChatRoomDialog(
    title: String,
    viewModel: ChatViewModel,
    publicMessages: List<MeshMessage>,
    userProfileId: String,
    connectedCount: Int,
    onDismissRequest: () -> Unit,
    isCloud: Boolean = false,
    onNavigateToPrivateChat: (String, String) -> Unit = { _, _ -> },
    isPremium: Boolean = false,
    onRequirePremium: (String?) -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val strings = LocalAppStrings.current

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
    val isRecordingVoiceNote by viewModel.isRecordingVoiceNote.collectAsState()
    val playingVoiceNoteId by viewModel.playingVoiceNoteId.collectAsState()
    val listState = rememberLazyListState()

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

    LaunchedEffect(publicMessages.size) {
        if (publicMessages.isNotEmpty()) {
            listState.animateScrollToItem(publicMessages.size - 1)
        }
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(FiBackground)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(FiBackground)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // Top App Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(FiSurface)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(IosSystemBlue),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Forum,
                                contentDescription = null,
                                tint = FiBackground,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = title,
                                style = FiTypography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = FiPrimary
                            )
                            Text(
                                text = if (connectedCount >= 0) "$connectedCount ${strings.activeNodes}" else strings.cloudGlobalTab,
                                style = FiTypography.bodySmall,
                                fontSize = 11.sp,
                                color = FiSecondaryText
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { showClearConfirmDialog = true }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = strings.delete,
                                tint = IosSystemRed,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IconButton(onClick = onDismissRequest) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = strings.close,
                                tint = FiSecondaryText
                            )
                        }
                    }
                }

                HorizontalDivider(color = FiBorder, thickness = 0.5.dp)

                // Message List Area
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (publicMessages.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${strings.noMessagesTitle}\n${strings.noMessagesSubtitle}",
                                style = FiTypography.bodyMedium,
                                color = FiSecondaryText,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 8.dp)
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
                                PublicChatMessageItem(
                                    message = message,
                                    currentUserId = userProfileId,
                                    playingMessageId = playingVoiceNoteId,
                                    onPlayVoiceNote = { msgId, base64Audio -> viewModel.playVoiceNote(msgId, base64Audio) },
                                    onStopVoiceNote = { viewModel.stopPlayingVoiceNote() },
                                    onReply = { msg -> replyingToMessage = msg },
                                    onDeleteForMe = { messageId -> viewModel.deleteMessageForMe(messageId, isCloud = isCloud) },
                                    onDeleteForEveryone = { messageId -> viewModel.deleteMessageForEveryone(messageId, isCloud = isCloud) },
                                    onPrivateMessage = { senderId, senderName ->
                                        onDismissRequest()
                                        onNavigateToPrivateChat(senderId, senderName)
                                    }
                                )
                            }
                        }
                    }
                }

                ChatInput(
                    replyingToMessage = replyingToMessage,
                    onCancelReply = { replyingToMessage = null },
                    isRecordingVoiceNote = isRecordingVoiceNote,
                    isCloud = isCloud,
                    isPremium = isPremium,
                    onRequirePremium = { onRequirePremium(null) },
                    onStartVoiceNote = {
                        if (androidx.core.content.ContextCompat.checkSelfPermission(
                                context,
                                android.Manifest.permission.RECORD_AUDIO
                            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                        ) {
                            viewModel.startRecordingVoiceNote()
                        } else {
                            audioPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    onStopVoiceNote = { viewModel.stopRecordingAndSendVoiceNote(replyingToMessage); replyingToMessage = null },
                    onDiscardVoiceNote = { viewModel.discardVoiceNote() },
                    onSendMessage = { text, isSelfDestruct ->
                        if (isCloud) {
                            viewModel.sendCloudMessage(
                                content = text,
                                replyToMessage = replyingToMessage
                            )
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
                        if (!isCloud) viewModel.sendLocationMessage()
                    },
                    onSendImage = { base64Image ->
                        if (isCloud) {
                            viewModel.sendCloudMessage(
                                content = base64Image,
                                type = MessageType.IMAGE_FILE
                            )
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

private fun formatConversationPreview(lastMsg: MeshMessage?): String {
    if (lastMsg == null) return ""
    return when (lastMsg.type) {
        MessageType.AUDIO_VOICE_NOTE -> "🎤 Voice Note"
        MessageType.IMAGE_FILE -> "📷 Photo"
        MessageType.LOCATION -> "📍 Location Share"
        MessageType.FILE_ATTACHMENT -> "📄 File Document"
        MessageType.SOS_BEACON -> "🚨 Emergency SOS Signal"
        MessageType.WALKIE_TALKIE -> "🎙️ Radio Intercom"
        else -> {
            val content = lastMsg.content.trim()
            if (content.startsWith("PTT_FRAME:")) {
                "🎙️ Radio Intercom"
            } else if (lastMsg.type == MessageType.PRIVATE_ENCRYPTED) {
                if (isRawBase64Payload(content)) "🔒 Encrypted Message" else content
            } else if (isRawBase64Payload(content)) {
                "📷 Photo Attachment"
            } else {
                content
            }
        }
    }
}

private fun isRawBase64Payload(text: String): Boolean {
    if (text.length < 30) return false
    if (text.startsWith("AAAA") || text.startsWith("/9j/") || text.startsWith("iVBORw") || text.startsWith("eyJ") || text.startsWith("MII")) return true
    val noSpace = !text.contains(" ")
    return noSpace && text.all { it.isLetterOrDigit() || it == '+' || it == '/' || it == '=' }
}
