package com.visentastudio.fichat.ui.chat

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.visentastudio.fichat.data.local.entity.ContactEntity
import com.visentastudio.fichat.domain.model.MeshDevice
import com.visentastudio.fichat.domain.model.MeshStatus
import com.visentastudio.fichat.domain.model.formatDisplayUid
import com.visentastudio.fichat.ui.components.FriendQrHelper
import com.visentastudio.fichat.ui.components.MeshStatusDot
import com.visentastudio.fichat.ui.components.MyFriendQrDialog
import com.visentastudio.fichat.ui.components.RegisteredAccountsSection
import com.visentastudio.fichat.ui.components.ScrollReactiveHeaderDivider
import com.visentastudio.fichat.ui.components.UserAvatar
import com.visentastudio.fichat.ui.components.UserFriendStatus
import com.visentastudio.fichat.ui.components.bounceClick
import com.visentastudio.fichat.ui.localization.LocalAppStrings
import com.visentastudio.fichat.ui.localization.LocalSocialExtraStrings
import com.visentastudio.fichat.ui.localization.LocalSocialStrings
import com.visentastudio.fichat.ui.theme.FiBackground
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiButtonContainer
import com.visentastudio.fichat.ui.theme.FiButtonContent
import com.visentastudio.fichat.ui.theme.FiMeshConnected
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiSurfaceVariant
import com.visentastudio.fichat.ui.theme.FiTypography
import com.visentastudio.fichat.ui.theme.IosSystemRed
import com.visentastudio.fichat.ui.tools.HapticFeedbackHelper

private enum class ContactFilter {
    ALL,
    CONTACTS,
    REQUESTS,
    BLOCKED
}

private fun isContactConnected(
    contact: ContactEntity,
    connectedDevices: List<MeshDevice>
): Boolean {
    val cId = contact.id.trim()
    val cName = contact.name.trim().lowercase()
    val cShort = formatDisplayUid(cId)
    return connectedDevices.any { dev ->
        if (!dev.isConnected) return@any false
        val devId = dev.id.trim()
        val dName = dev.name.trim().lowercase()
        devId == cId ||
            (devId.length >= 8 && cId.length >= 8 && (devId.startsWith(cId) || cId.startsWith(devId))) ||
            formatDisplayUid(devId) == cShort ||
            (dName.isNotBlank() && !dName.startsWith("fichat node") && cName.isNotBlank() && dName == cName)
    }
}

private fun resolveAllChipLabel(incomingRequestsTitle: String): String {
    val lower = incomingRequestsTitle.lowercase()
    return when {
        lower.contains("permintaan") -> "Semua"
        lower.contains("solicitud") -> "Todos"
        lower.contains("pedido") -> "Todos"
        lower.contains("demande") -> "Tous"
        lower.contains("anfrage") -> "Alle"
        else -> "All"
    }
}

private fun resolveRequestsChipLabel(incomingRequestsTitle: String): String {
    val lower = incomingRequestsTitle.lowercase()
    return when {
        lower.contains("permintaan") -> "Permintaan"
        lower.contains("solicitud") -> "Solicitudes"
        lower.contains("pedido") -> "Pedidos"
        lower.contains("demande") -> "Demandes"
        lower.contains("anfrage") -> "Anfragen"
        else -> "Requests"
    }
}

@Composable
fun ContactListScreen(
    viewModel: ContactListViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToPrivateChat: (String, String) -> Unit,
    onGoogleSignIn: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val socialStrings = LocalSocialStrings.current
    val socialExtraStrings = LocalSocialExtraStrings.current
    val currentUser by viewModel.currentUser.collectAsState()
    val localContacts by viewModel.contacts.collectAsState()
    val pendingIncoming by viewModel.pendingFriendRequests.collectAsState()
    val pendingOutgoing by viewModel.pendingOutgoingRequests.collectAsState()
    val blockedContacts by viewModel.blockedContacts.collectAsState()
    val connectedDevices by viewModel.connectedDevices.collectAsState()
    val cloudUsers by viewModel.cloudUsers.collectAsState()
    val cloudPhotoUrls by viewModel.cloudPhotoUrls.collectAsState()
    val registeredUsers by viewModel.registeredUsers.collectAsState()
    val isCloudSignedIn by viewModel.isCloudSignedIn.collectAsState()
    val cloudUserId by viewModel.cloudUserId.collectAsState()

    val allActiveDevices = remember(connectedDevices, cloudUsers) {
        connectedDevices + cloudUsers
    }

    val resolveAvatar: (String, String, String?) -> String? = remember(cloudPhotoUrls, cloudUsers, connectedDevices) {
        val ignoredNames = setOf("user", "fichat user", "cloud user", "google user", "unknown")
        val resolver: (String, String, String?) -> String? = { id, name, primary ->
            val cleanId = id.trim()
            val shortUid = formatDisplayUid(cleanId)
            val cleanName = name.trim().lowercase()
            primary?.trim()?.takeIf { it.isNotBlank() }
                ?: cloudPhotoUrls[cleanId]?.takeIf { it.isNotBlank() }
                ?: (if (shortUid.isNotBlank() && shortUid != "00000000") cloudPhotoUrls[shortUid]?.takeIf { it.isNotBlank() } else null)
                ?: (if (cleanName.length >= 3 && cleanName !in ignoredNames) cloudPhotoUrls["name:$cleanName"]?.takeIf { it.isNotBlank() } else null)
                ?: cloudUsers.firstOrNull { dev ->
                    dev.id.trim() == cleanId ||
                        (shortUid.isNotBlank() && shortUid != "00000000" && formatDisplayUid(dev.id) == shortUid) ||
                        (cleanName.length >= 3 && cleanName !in ignoredNames && dev.name.trim().equals(name.trim(), ignoreCase = true))
                }?.photoUrl?.takeIf { it.isNotBlank() }
                ?: connectedDevices.firstOrNull { dev ->
                    dev.id.trim() == cleanId ||
                        (shortUid.isNotBlank() && shortUid != "00000000" && formatDisplayUid(dev.id) == shortUid)
                }?.photoUrl?.takeIf { it.isNotBlank() }
        }
        resolver
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(ContactFilter.ALL) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showMyQrDialog by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val isHeaderScrolled by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 8
        }
    }

    val qrScanLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        val rawContent = result.contents ?: return@rememberLauncherForActivityResult
        val parsed = FriendQrHelper.parse(rawContent)
        if (parsed != null && parsed.id != currentUser.id) {
            viewModel.sendFriendRequestByUid(
                id = parsed.id,
                name = parsed.name,
                publicKey = parsed.publicKey
            )
            Toast.makeText(
                context,
                socialStrings.friendRequestSentToast(parsed.name),
                Toast.LENGTH_SHORT
            ).show()
        } else {
            Toast.makeText(context, socialExtraStrings.qrScanInvalidToast, Toast.LENGTH_SHORT).show()
        }
    }

    val launchQrScanner: () -> Unit = {
        val options = ScanOptions().apply {
            setDesiredBarcodeFormats(ScanOptions.QR_CODE)
            setPrompt(socialExtraStrings.scanQrCode)
            setBeepEnabled(true)
            setOrientationLocked(false)
        }
        qrScanLauncher.launch(options)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchQrScanner()
        } else {
            Toast.makeText(context, socialExtraStrings.cameraPermissionQr, Toast.LENGTH_SHORT).show()
        }
    }

    val requestScanQr: () -> Unit = {
        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.CAMERA) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            launchQrScanner()
        } else {
            cameraPermissionLauncher.launch(android.Manifest.permission.CAMERA)
        }
    }

    val displayContacts = remember(localContacts, currentUser, cloudUserId) {
        localContacts.filter { it.id != currentUser.id && (cloudUserId.isNullOrBlank() || it.id != cloudUserId) }
    }

    // Filter + prioritize online/connected contacts at the top
    val filteredContacts = remember(displayContacts, searchQuery, allActiveDevices) {
        val base = if (searchQuery.isBlank()) {
            displayContacts
        } else {
            val query = searchQuery.trim().lowercase()
            displayContacts.filter { contact ->
                contact.name.lowercase().contains(query) ||
                    contact.username.lowercase().contains(query) ||
                    contact.id.lowercase().contains(query)
            }
        }
        base.sortedWith(
            compareByDescending<ContactEntity> { isContactConnected(it, allActiveDevices) }
                .thenBy { it.name.lowercase() }
        )
    }

    val filteredRegisteredUsers = remember(registeredUsers, searchQuery, currentUser.id, cloudUserId, blockedContacts) {
        val blockedIds = blockedContacts.map { it.id.trim() }.toSet()
        val eligible = registeredUsers.filter { user ->
            user.uid.isNotBlank() &&
                user.uid != currentUser.id &&
                (cloudUserId.isNullOrBlank() || user.uid != cloudUserId) &&
                user.uid !in blockedIds
        }
        com.visentastudio.fichat.domain.model.filterAndRankRegisteredUsers(eligible, searchQuery)
    }

    val resolveFriendStatus: (com.visentastudio.fichat.domain.model.RegisteredUser) -> UserFriendStatus =
        remember(localContacts, pendingIncoming, pendingOutgoing) {
            { user ->
                val shortUid = user.shortUid
                fun matches(c: ContactEntity): Boolean =
                    c.id == user.uid ||
                        (shortUid.isNotBlank() && shortUid != "00000000" && formatDisplayUid(c.id) == shortUid)
                when {
                    localContacts.any(::matches) -> UserFriendStatus.FRIEND
                    pendingOutgoing.any(::matches) -> UserFriendStatus.PENDING_OUTGOING
                    pendingIncoming.any(::matches) -> UserFriendStatus.PENDING_INCOMING
                    else -> UserFriendStatus.NONE
                }
            }
        }

    val effectiveFilter = if (selectedFilter == ContactFilter.BLOCKED && blockedContacts.isEmpty()) {
        ContactFilter.ALL
    } else {
        selectedFilter
    }
    val totalRequestsCount = pendingIncoming.size + pendingOutgoing.size
    val allChipLabel = remember(socialStrings.incomingRequests) {
        resolveAllChipLabel(socialStrings.incomingRequests)
    }
    val requestsChipLabel = remember(socialStrings.incomingRequests) {
        resolveRequestsChipLabel(socialStrings.incomingRequests)
    }

    val isSearching = searchQuery.isNotBlank()
    val showRequestsSection = (isSearching || effectiveFilter == ContactFilter.ALL || effectiveFilter == ContactFilter.REQUESTS)
    val showContactsSection = (isSearching || effectiveFilter == ContactFilter.ALL || effectiveFilter == ContactFilter.CONTACTS)
    val showDiscoverSection = !isSearching &&
        (effectiveFilter == ContactFilter.ALL || effectiveFilter == ContactFilter.CONTACTS) &&
        (!isCloudSignedIn || filteredRegisteredUsers.isNotEmpty())
    val showBlockedSection = !isSearching &&
        blockedContacts.isNotEmpty() &&
        (effectiveFilter == ContactFilter.ALL || effectiveFilter == ContactFilter.BLOCKED)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(FiBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
        ) {
            // Minimal Monochrome Top Bar with QR and Add Friend icon actions
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(FiBackground)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            HapticFeedbackHelper.performTick(context)
                            onNavigateBack()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.back,
                            tint = FiPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Text(
                        text = strings.dmAndContactsTitle,
                        style = FiTypography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = FiPrimary,
                        fontSize = 19.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp)
                    )

                    IconButton(
                        onClick = {
                            HapticFeedbackHelper.performClick(context)
                            showMyQrDialog = true
                        },
                        modifier = Modifier.testTag("friend_qr_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCode,
                            contentDescription = socialExtraStrings.myQrCode,
                            tint = FiPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            HapticFeedbackHelper.performClick(context)
                            showAddDialog = true
                        },
                        modifier = Modifier.testTag("add_friend_by_id_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PersonAdd,
                            contentDescription = socialStrings.addFriend,
                            tint = FiPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Full-width capsule Search Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .height(44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(FiSurface)
                        .border(
                            width = 0.75.dp,
                            color = if (searchQuery.isNotEmpty()) FiPrimary.copy(alpha = 0.4f) else FiBorder.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(22.dp)
                        ),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = strings.search,
                            tint = FiSecondaryText,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = socialExtraStrings.searchUsersHint,
                                    style = FiTypography.bodyMedium,
                                    color = FiSecondaryText,
                                    fontSize = 13.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                textStyle = FiTypography.bodyMedium.copy(
                                    color = FiPrimary,
                                    fontSize = 13.5.sp
                                ),
                                singleLine = true,
                                cursorBrush = SolidColor(FiPrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("user_search_input")
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.testTag("clear_user_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = socialExtraStrings.clearSearchDesc,
                                    tint = FiSecondaryText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(12.dp))
                        }
                    }
                }

                // Compact Filter Pills Row
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 10.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "filter_all") {
                        ContactFilterPill(
                            label = allChipLabel,
                            selected = effectiveFilter == ContactFilter.ALL,
                            onClick = { selectedFilter = ContactFilter.ALL },
                            testTag = "contact_filter_all"
                        )
                    }
                    item(key = "filter_contacts") {
                        ContactFilterPill(
                            label = strings.friendsTab,
                            count = displayContacts.size.takeIf { it > 0 },
                            selected = effectiveFilter == ContactFilter.CONTACTS,
                            onClick = { selectedFilter = ContactFilter.CONTACTS },
                            testTag = "contact_filter_contacts"
                        )
                    }
                    item(key = "filter_requests") {
                        ContactFilterPill(
                            label = requestsChipLabel,
                            count = totalRequestsCount.takeIf { it > 0 },
                            highlightCount = pendingIncoming.isNotEmpty(),
                            selected = effectiveFilter == ContactFilter.REQUESTS,
                            onClick = { selectedFilter = ContactFilter.REQUESTS },
                            testTag = "contact_filter_requests"
                        )
                    }
                    if (blockedContacts.isNotEmpty()) {
                        item(key = "filter_blocked") {
                            ContactFilterPill(
                                label = strings.blockedLabel,
                                count = blockedContacts.size,
                                selected = effectiveFilter == ContactFilter.BLOCKED,
                                onClick = { selectedFilter = ContactFilter.BLOCKED },
                                testTag = "contact_filter_blocked"
                            )
                        }
                    }
                }

                ScrollReactiveHeaderDivider(
                    isScrolled = isHeaderScrolled,
                    borderColor = FiBorder.copy(alpha = 0.7f)
                )
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(
                        WindowInsets.navigationBars.union(WindowInsets.ime)
                            .only(WindowInsetsSides.Bottom)
                    ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // SECTION: REGISTERED ACCOUNTS SEARCH RESULTS (prioritized while searching)
                if (isSearching) {
                    item(key = "registered_users_search_top") {
                        RegisteredAccountsSection(
                            users = filteredRegisteredUsers,
                            isCloudSignedIn = isCloudSignedIn,
                            searchQuery = searchQuery,
                            resolveAvatar = resolveAvatar,
                            friendStatusFor = resolveFriendStatus,
                            onStartChat = { user ->
                                viewModel.ensureContactSaved(user) { uid, name ->
                                    onNavigateToPrivateChat(uid, name)
                                }
                            },
                            onAddFriend = { user ->
                                viewModel.sendFriendRequestToUser(user)
                                Toast.makeText(
                                    context,
                                    socialStrings.friendRequestSentToast(user.name),
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            onSignInClick = onGoogleSignIn,
                            onAddByIdClick = { showAddDialog = true }
                        )
                    }
                }

                // SECTION: INCOMING FRIEND REQUESTS
                if (showRequestsSection && pendingIncoming.isNotEmpty()) {
                    item(key = "incoming_requests_section") {
                        SectionHeaderLabel(
                            title = socialStrings.incomingRequests.uppercase(),
                            count = pendingIncoming.size,
                            accentColor = FiPrimary
                        )

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = FiSurface,
                            border = BorderStroke(0.75.dp, FiBorder.copy(alpha = 0.65f))
                        ) {
                            Column {
                                pendingIncoming.forEachIndexed { index, req ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        UserAvatar(
                                            name = req.name,
                                            avatarUrl = resolveAvatar(req.id, req.name, req.photoUrl),
                                            identifier = req.id,
                                            modifier = Modifier.size(42.dp),
                                            fontSize = 15.sp
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = req.name,
                                                style = FiTypography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 15.sp,
                                                color = FiPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = req.username,
                                                style = FiTypography.bodySmall,
                                                color = FiSecondaryText,
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        IconButton(
                                            onClick = { viewModel.declineFriendRequest(req.id) },
                                            modifier = Modifier.testTag("decline_request_${req.id}")
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(IosSystemRed.copy(alpha = 0.12f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = socialStrings.decline,
                                                    tint = IosSystemRed,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("accept_request_${req.id}")
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(FiMeshConnected)
                                                .bounceClick(scaleDown = 0.95f, showRipple = true) {
                                                    viewModel.acceptFriendRequest(req.id)
                                                    Toast.makeText(
                                                        context,
                                                        socialStrings.friendRequestAcceptedToast(req.name),
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = socialStrings.accept,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = socialStrings.accept,
                                                    color = Color.White,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                    if (index < pendingIncoming.size - 1) {
                                        HorizontalDivider(
                                            color = FiBorder.copy(alpha = 0.6f),
                                            thickness = 0.5.dp,
                                            modifier = Modifier.padding(start = 68.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // SECTION: SENT FRIEND REQUESTS
                if (showRequestsSection && pendingOutgoing.isNotEmpty()) {
                    item(key = "outgoing_requests_section") {
                        SectionHeaderLabel(
                            title = socialStrings.sentRequests.uppercase(),
                            count = pendingOutgoing.size
                        )

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = FiSurface,
                            border = BorderStroke(0.75.dp, FiBorder.copy(alpha = 0.65f))
                        ) {
                            Column {
                                pendingOutgoing.forEachIndexed { index, req ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        UserAvatar(
                                            name = req.name,
                                            avatarUrl = resolveAvatar(req.id, req.name, req.photoUrl),
                                            identifier = req.id,
                                            modifier = Modifier.size(40.dp),
                                            fontSize = 14.sp
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = req.name,
                                                style = FiTypography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp,
                                                color = FiPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = socialStrings.friendRequestSent,
                                                style = FiTypography.bodySmall,
                                                color = FiSecondaryText,
                                                fontSize = 11.5.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Icon(
                                            imageVector = Icons.Default.HourglassTop,
                                            contentDescription = socialStrings.friendRequestPending,
                                            tint = FiSecondaryText,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    if (index < pendingOutgoing.size - 1) {
                                        HorizontalDivider(
                                            color = FiBorder.copy(alpha = 0.6f),
                                            thickness = 0.5.dp,
                                            modifier = Modifier.padding(start = 66.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Empty state when user selects Requests tab and has no requests
                if (!isSearching && effectiveFilter == ContactFilter.REQUESTS && totalRequestsCount == 0) {
                    item(key = "empty_requests_state") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = FiSurface,
                            border = BorderStroke(0.75.dp, FiBorder.copy(alpha = 0.65f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.HourglassTop,
                                    contentDescription = requestsChipLabel,
                                    tint = FiSecondaryText,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = requestsChipLabel,
                                    style = FiTypography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = FiPrimary,
                                    fontSize = 15.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = strings.contactsEmptyDesc,
                                    style = FiTypography.bodySmall,
                                    color = FiSecondaryText,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }

                // SECTION: ALL SAVED CONTACTS LIST (online-first sorted)
                if (showContactsSection) {
                    item(key = "saved_contacts_section") {
                        SectionHeaderLabel(
                            title = strings.contactListSection,
                            count = filteredContacts.size
                        )

                        if (filteredContacts.isEmpty()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = FiSurface,
                                border = BorderStroke(0.75.dp, FiBorder.copy(alpha = 0.65f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = if (isSearching) strings.noFriendsFound else strings.noSavedContacts,
                                        style = FiTypography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = FiPrimary,
                                        fontSize = 15.sp
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = strings.contactsEmptyDesc,
                                        style = FiTypography.bodySmall,
                                        color = FiSecondaryText,
                                        fontSize = 12.sp,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                        } else {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = FiSurface,
                                border = BorderStroke(0.75.dp, FiBorder.copy(alpha = 0.65f))
                            ) {
                                Column {
                                    filteredContacts.forEachIndexed { index, contact ->
                                        val connected = isContactConnected(contact, allActiveDevices)
                                        SavedContactItem(
                                            contact = contact,
                                            isConnected = connected,
                                            avatarUrl = resolveAvatar(contact.id, contact.name, contact.photoUrl),
                                            onClick = { onNavigateToPrivateChat(contact.id, contact.name) },
                                            onDeleteContact = { viewModel.deleteContact(contact.id) },
                                            onBlockContact = { viewModel.blockContact(contact.id) }
                                        )
                                        if (index < filteredContacts.size - 1) {
                                            HorizontalDivider(
                                                color = FiBorder.copy(alpha = 0.6f),
                                                thickness = 0.5.dp,
                                                modifier = Modifier.padding(start = 70.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // SECTION: DISCOVER REGISTERED ACCOUNTS (when not actively searching)
                if (showDiscoverSection) {
                    item(key = "registered_users_discover") {
                        RegisteredAccountsSection(
                            users = filteredRegisteredUsers,
                            isCloudSignedIn = isCloudSignedIn,
                            searchQuery = searchQuery,
                            resolveAvatar = resolveAvatar,
                            friendStatusFor = resolveFriendStatus,
                            onStartChat = { user ->
                                viewModel.ensureContactSaved(user) { uid, name ->
                                    onNavigateToPrivateChat(uid, name)
                                }
                            },
                            onAddFriend = { user ->
                                viewModel.sendFriendRequestToUser(user)
                                Toast.makeText(
                                    context,
                                    socialStrings.friendRequestSentToast(user.name),
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            onSignInClick = onGoogleSignIn,
                            onAddByIdClick = { showAddDialog = true },
                            maxVisible = 15
                        )
                    }
                }

                // SECTION: BLOCKED USERS
                if (showBlockedSection) {
                    item(key = "blocked_users_section") {
                        SectionHeaderLabel(
                            title = strings.blockedUsersSection,
                            count = blockedContacts.size,
                            accentColor = IosSystemRed
                        )

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = FiSurface,
                            border = BorderStroke(0.75.dp, FiBorder.copy(alpha = 0.65f))
                        ) {
                            Column {
                                blockedContacts.forEachIndexed { index, contact ->
                                    BlockedContactItem(
                                        contact = contact,
                                        avatarUrl = resolveAvatar(contact.id, contact.name, contact.photoUrl),
                                        onUnblock = { viewModel.unblockContact(contact.id) }
                                    )
                                    if (index < blockedContacts.size - 1) {
                                        HorizontalDivider(
                                            color = FiBorder.copy(alpha = 0.6f),
                                            thickness = 0.5.dp,
                                            modifier = Modifier.padding(start = 70.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Modal Add Contact By ID Dialog
        if (showAddDialog) {
            AddContactManualDialog(
                onDismissRequest = { showAddDialog = false },
                onAdd = { id, name, _ ->
                    viewModel.sendFriendRequestByUid(id, name)
                    Toast.makeText(
                        context,
                        socialStrings.friendRequestSentToast(name),
                        Toast.LENGTH_SHORT
                    ).show()
                    showAddDialog = false
                }
            )
        }

        if (showMyQrDialog) {
            MyFriendQrDialog(
                userId = currentUser.id,
                userName = currentUser.name,
                publicKey = viewModel.myPublicKey,
                onDismissRequest = { showMyQrDialog = false },
                onScanQrClick = requestScanQr
            )
        }
    }
}

@Composable
private fun SectionHeaderLabel(
    title: String,
    count: Int,
    accentColor: Color? = null
) {
    val color = accentColor ?: FiSecondaryText
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 4.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            letterSpacing = 0.6.sp
        )
        Text(
            text = "$count",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
    }
}

@Composable
private fun ContactFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    count: Int? = null,
    highlightCount: Boolean = false
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) FiButtonContainer else FiSurface,
        animationSpec = tween(160),
        label = "contactFilterBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) FiButtonContent else FiSecondaryText,
        animationSpec = tween(160),
        label = "contactFilterContent"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) FiButtonContainer else FiBorder.copy(alpha = 0.7f),
        animationSpec = tween(160),
        label = "contactFilterBorder"
    )

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clip(RoundedCornerShape(18.dp))
            .background(bgColor)
            .border(0.7.dp, borderColor, RoundedCornerShape(18.dp))
            .bounceClick(scaleDown = 0.96f, enableHaptics = true) { onClick() }
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                fontSize = 12.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1
            )
            if (count != null) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            when {
                                highlightCount -> FiMeshConnected
                                selected -> FiButtonContent.copy(alpha = 0.18f)
                                else -> FiSurfaceVariant
                            }
                        )
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$count",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            highlightCount -> Color.White
                            selected -> FiButtonContent
                            else -> FiPrimary
                        },
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedContactItem(
    contact: ContactEntity,
    isConnected: Boolean,
    avatarUrl: String? = contact.photoUrl,
    onClick: () -> Unit,
    onDeleteContact: () -> Unit,
    onBlockContact: () -> Unit
) {
    val strings = LocalAppStrings.current
    var showMenu by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(start = 14.dp, end = 6.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            UserAvatar(
                name = contact.name,
                avatarUrl = avatarUrl,
                identifier = contact.id,
                modifier = Modifier.size(44.dp),
                fontSize = 16.sp
            )
            MeshStatusDot(
                status = if (isConnected) MeshStatus.CONNECTED else MeshStatus.DISCONNECTED,
                size = 12.dp,
                modifier = Modifier.align(Alignment.BottomEnd)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = contact.name,
                style = FiTypography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = FiPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (isConnected) {
                    "${contact.username} • ${strings.activeConnected}"
                } else {
                    "${contact.username} • ${strings.offline}"
                },
                style = FiTypography.bodySmall,
                color = if (isConnected) FiMeshConnected else FiSecondaryText,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box {
            IconButton(onClick = { showMenu = true }) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = strings.editProfile,
                    tint = FiSecondaryText,
                    modifier = Modifier.size(20.dp)
                )
            }

            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false }
            ) {
                DropdownMenuItem(
                    text = { Text(strings.removeFriend, color = IosSystemRed, fontSize = 13.sp) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = null,
                            tint = IosSystemRed,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    onClick = {
                        showMenu = false
                        onDeleteContact()
                    }
                )

                DropdownMenuItem(
                    text = { Text(strings.blockUser, color = IosSystemRed, fontSize = 13.sp) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Block,
                            contentDescription = null,
                            tint = IosSystemRed,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    onClick = {
                        showMenu = false
                        onBlockContact()
                    }
                )
            }
        }
    }
}

@Composable
private fun BlockedContactItem(
    contact: ContactEntity,
    avatarUrl: String? = contact.photoUrl,
    onUnblock: () -> Unit
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        UserAvatar(
            name = contact.name,
            avatarUrl = avatarUrl,
            identifier = contact.id,
            modifier = Modifier.size(44.dp),
            fontSize = 16.sp
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = contact.name,
                style = FiTypography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = FiPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${contact.username} • ${strings.blockedLabel}",
                style = FiTypography.bodySmall,
                color = IosSystemRed,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(12.dp))
                .background(FiButtonContainer)
                .bounceClick(scaleDown = 0.96f, showRipple = true) { onUnblock() }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = strings.unblock,
                color = FiButtonContent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AddContactManualDialog(
    onDismissRequest: () -> Unit,
    onAdd: (id: String, name: String, username: String) -> Unit
) {
    val strings = LocalAppStrings.current
    val socialStrings = LocalSocialStrings.current
    var idInput by remember { mutableStateOf("") }
    var nameInput by remember { mutableStateOf("") }
    val canSubmit = idInput.isNotBlank() && nameInput.isNotBlank()

    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            modifier = Modifier.width(316.dp),
            shape = RoundedCornerShape(22.dp),
            color = FiSurface,
            border = BorderStroke(0.75.dp, FiBorder.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = socialStrings.sendFriendRequestTitle,
                    style = FiTypography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = FiPrimary,
                    fontSize = 17.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = idInput,
                    onValueChange = { idInput = it },
                    label = { Text(strings.nodeIdLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = FiPrimary,
                        unfocusedBorderColor = FiBorder,
                        focusedLabelColor = FiPrimary,
                        cursorColor = FiPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text(strings.friendNameLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = FiPrimary,
                        unfocusedBorderColor = FiBorder,
                        focusedLabelColor = FiPrimary,
                        cursorColor = FiPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(FiSurfaceVariant)
                            .border(0.7.dp, FiBorder.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                            .bounceClick(scaleDown = 0.96f, showRipple = true) { onDismissRequest() }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.cancel,
                            color = FiPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("submit_friend_request_button")
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (canSubmit) FiButtonContainer else FiSurfaceVariant)
                            .bounceClick(
                                scaleDown = 0.96f,
                                showRipple = true,
                                enabled = canSubmit
                            ) {
                                onAdd(
                                    idInput.trim(),
                                    nameInput.trim(),
                                    "@${nameInput.trim().lowercase().replace(" ", "_")}"
                                )
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = socialStrings.sendRequestButton,
                            color = if (canSubmit) FiButtonContent else FiSecondaryText,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
