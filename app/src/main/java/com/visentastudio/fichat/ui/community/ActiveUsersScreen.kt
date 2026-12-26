@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class
)

package com.visentastudio.fichat.ui.community

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.visentastudio.fichat.data.local.entity.ContactEntity
import com.visentastudio.fichat.domain.model.MeshDevice
import com.visentastudio.fichat.domain.model.MeshStatus
import com.visentastudio.fichat.domain.model.formatDisplayUid
import com.visentastudio.fichat.ui.components.AnimatedStatusText
import com.visentastudio.fichat.ui.components.MeshConnectionCard
import com.visentastudio.fichat.ui.components.ScrollReactiveHeaderDivider
import com.visentastudio.fichat.ui.components.UserAvatar
import com.visentastudio.fichat.ui.components.bounceClick
import com.visentastudio.fichat.ui.localization.LocalAppStrings
import com.visentastudio.fichat.ui.localization.LocalSocialExtraStrings
import com.visentastudio.fichat.ui.localization.LocalSocialStrings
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ActiveUsersScreen(
    viewModel: CommunityViewModel,
    onNavigateToPrivateChat: (contactId: String, contactName: String) -> Unit,
    modifier: Modifier = Modifier,
    onNavbarVisibilityChange: (Boolean) -> Unit = {}
) {
    val connectedDevices by viewModel.connectedDevices.collectAsState()
    val cloudMessages by viewModel.cloudMessages.collectAsState()
    val cloudUsers by viewModel.cloudUsers.collectAsState()
    val registeredUsers by viewModel.registeredUsers.collectAsState()
    val cloudUserId by viewModel.cloudUserId.collectAsState()
    val cloudPhotoUrls by viewModel.cloudPhotoUrls.collectAsState()
    val meshStatus by viewModel.meshStatus.collectAsState()
    val allContacts by viewModel.allContacts.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()

    val context = LocalContext.current
    val strings = LocalAppStrings.current
    var myLocation by remember { mutableStateOf<android.location.Location?>(null) }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        try {
            val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? android.location.LocationManager
            val gpsLoc = locationManager?.getLastKnownLocation(android.location.LocationManager.GPS_PROVIDER)
            val netLoc = locationManager?.getLastKnownLocation(android.location.LocationManager.NETWORK_PROVIDER)
            myLocation = listOfNotNull(gpsLoc, netLoc).maxByOrNull { it.time }
        } catch (_: SecurityException) {}
    }

    var searchQuery by remember { mutableStateOf("") }
    // Filter index: 0 = Semua, 1 = Cloud Online, 2 = Mesh Nearby, 3 = Offline Users
    var selectedFilterIndex by remember { mutableIntStateOf(0) }

    // Combine active connected devices (Cloud/BLE), registered directory users (online & offline), and saved contacts
    val allDisplayDevices = remember(connectedDevices, cloudMessages, cloudUsers, registeredUsers, cloudPhotoUrls, allContacts, currentUser, cloudUserId) {
        val myId = currentUser.id.trim()
        val myDisplayUid = formatDisplayUid(myId)
        val myCloudId = cloudUserId.orEmpty().trim()
        val myCloudDisplayUid = formatDisplayUid(myCloudId)
        val ignoredNames = setOf("user", "fichat user", "cloud user", "google user", "unknown")
        val blockedIds = allContacts.filter { it.isBlocked }.map { it.id.trim() }.toSet()

        fun isSelf(id: String): Boolean {
            val clean = id.trim()
            if (clean.isBlank()) return false
            if (myId.isNotBlank() && clean == myId) return true
            if (myCloudId.isNotBlank() && clean == myCloudId) return true
            val shortUid = formatDisplayUid(clean)
            if (shortUid.isNotBlank() && shortUid != "00000000") {
                if (myDisplayUid.isNotBlank() && myDisplayUid != "00000000" && shortUid == myDisplayUid) return true
                if (myCloudDisplayUid.isNotBlank() && myCloudDisplayUid != "00000000" && shortUid == myCloudDisplayUid) return true
            }
            return false
        }

        fun resolvePhoto(id: String, name: String, primary: String? = null): String? {
            primary?.trim()?.takeIf { it.isNotBlank() }?.let { return it }
            val cleanId = id.trim()
            if (cleanId.isNotBlank()) {
                cloudPhotoUrls[cleanId]?.takeIf { it.isNotBlank() }?.let { return it }
                val shortUid = formatDisplayUid(cleanId)
                if (shortUid.isNotBlank() && shortUid != "00000000") {
                    cloudPhotoUrls[shortUid]?.takeIf { it.isNotBlank() }?.let { return it }
                }
            }
            val cleanName = name.trim().lowercase()
            if (cleanName.length >= 3 && cleanName !in ignoredNames) {
                cloudPhotoUrls["name:$cleanName"]?.takeIf { it.isNotBlank() }?.let { return it }
            }
            return null
        }

        fun findExistingKey(map: Map<String, MeshDevice>, id: String, name: String): String? {
            val cleanId = id.trim()
            if (cleanId.isNotBlank() && map.containsKey(cleanId)) return cleanId
            val shortUid = formatDisplayUid(cleanId)
            val cleanName = name.trim().lowercase()
            return map.keys.find { k ->
                val dev = map[k] ?: return@find false
                (shortUid.isNotBlank() && shortUid != "00000000" && formatDisplayUid(k) == shortUid) ||
                    (cleanName.length >= 3 && cleanName !in ignoredNames && dev.name.trim().equals(name.trim(), ignoreCase = true))
            }
        }

        val map = LinkedHashMap<String, MeshDevice>()

        val now = System.currentTimeMillis()
        val fiveMinsAgo = now - (5 * 60 * 1000L)

        // 1. Connected devices (Mesh Bluetooth)
        connectedDevices.forEach { dev ->
            if (!isSelf(dev.id) && dev.id.trim() !in blockedIds) {
                map[dev.id.trim()] = dev.copy(
                    isMesh = true,
                    isCloud = dev.isCloud,
                    photoUrl = resolvePhoto(dev.id, dev.name, dev.photoUrl)
                )
            }
        }

        // 1.b. Realtime Active Cloud Users from RTDB (Cloud Wifi)
        cloudUsers.forEach { user ->
            if (!isSelf(user.id) && user.id.trim() !in blockedIds) {
                val isStillOnline = user.lastSeen >= fiveMinsAgo
                val existingKey = findExistingKey(map, user.id, user.name)
                if (existingKey == null) {
                    map[user.id.trim()] = user.copy(
                        isMesh = false,
                        isCloud = true,
                        isConnected = isStillOnline,
                        photoUrl = resolvePhoto(user.id, user.name, user.photoUrl)
                    )
                } else {
                    val existing = map[existingKey]!!
                    val maxLastSeen = maxOf(existing.lastSeen, user.lastSeen)
                    map[existingKey] = existing.copy(
                        isMesh = existing.isMesh,
                        isCloud = true,
                        isConnected = existing.isMesh || maxLastSeen >= fiveMinsAgo,
                        lastSeen = maxLastSeen,
                        photoUrl = resolvePhoto(user.id, user.name, user.photoUrl)
                            ?: resolvePhoto(existing.id, existing.name, existing.photoUrl)
                    )
                }
            }
        }

        // 1.c. Persistent Registered Cloud Users (includes ALL offline registered accounts, excludes deleted users)
        registeredUsers.forEach { reg ->
            if (reg.uid.isNotBlank() && !isSelf(reg.uid) && reg.uid.trim() !in blockedIds) {
                val isOnlineNow = reg.isOnline || reg.lastActive >= fiveMinsAgo
                val existingKey = findExistingKey(map, reg.uid, reg.name)
                if (existingKey == null) {
                    map[reg.uid.trim()] = MeshDevice(
                        id = reg.uid,
                        name = reg.name.ifBlank { "User ${reg.shortUid}" },
                        rssi = if (isOnlineNow) -55 else -100,
                        distanceKm = 0.0,
                        isConnected = isOnlineNow,
                        lastSeen = reg.lastActive,
                        isMesh = false,
                        isCloud = isOnlineNow,
                        photoUrl = resolvePhoto(reg.uid, reg.name, reg.photoUrl)
                    )
                } else {
                    val existing = map[existingKey]!!
                    val maxLastSeen = maxOf(existing.lastSeen, reg.lastActive)
                    map[existingKey] = existing.copy(
                        isCloud = existing.isCloud || isOnlineNow,
                        isConnected = existing.isConnected || isOnlineNow,
                        lastSeen = maxLastSeen,
                        photoUrl = resolvePhoto(reg.uid, reg.name, reg.photoUrl)
                            ?: resolvePhoto(existing.id, existing.name, existing.photoUrl)
                    )
                }
            }
        }

        // 1.d. Fallback from Cloud Messages ONLY when registeredUsers directory hasn't populated yet
        if (registeredUsers.isEmpty()) {
            cloudMessages.forEach { msg ->
                if (!isSelf(msg.senderId) && msg.senderId.trim() !in blockedIds) {
                    val isStillOnline = msg.timestamp >= fiveMinsAgo
                    val existingKey = findExistingKey(map, msg.senderId, msg.senderName)
                    if (existingKey == null) {
                        map[msg.senderId.trim()] = MeshDevice(
                            id = msg.senderId,
                            name = msg.senderName,
                            rssi = -50,
                            distanceKm = 0.0,
                            isConnected = isStillOnline,
                            lastSeen = msg.timestamp,
                            isMesh = false,
                            isCloud = isStillOnline,
                            photoUrl = resolvePhoto(msg.senderId, msg.senderName, msg.senderPhotoUrl)
                        )
                    } else {
                        val existing = map[existingKey]!!
                        val maxLastSeen = maxOf(existing.lastSeen, msg.timestamp)
                        map[existingKey] = existing.copy(
                            isCloud = existing.isCloud || isStillOnline,
                            isConnected = existing.isMesh || maxLastSeen >= fiveMinsAgo,
                            lastSeen = maxLastSeen,
                            photoUrl = resolvePhoto(msg.senderId, msg.senderName, msg.senderPhotoUrl)
                                ?: resolvePhoto(existing.id, existing.name, existing.photoUrl)
                        )
                    }
                }
            }
        }

        // 2. Offline saved contacts (also backfill photoUrl onto matching existing cards)
        allContacts.forEach { contact ->
            if (!contact.isBlocked && !isSelf(contact.id)) {
                val existingKey = findExistingKey(map, contact.id, contact.name)
                if (existingKey == null) {
                    map[contact.id.trim()] = MeshDevice(
                        id = contact.id,
                        name = contact.name,
                        rssi = -100,
                        distanceKm = 0.0,
                        isConnected = false, // OFFLINE USER
                        lastSeen = contact.lastSeenTimestamp,
                        isMesh = false,
                        isCloud = false,
                        photoUrl = resolvePhoto(contact.id, contact.name, contact.photoUrl)
                    )
                } else {
                    val existing = map[existingKey]!!
                    if (existing.photoUrl.isNullOrBlank()) {
                        val filled = resolvePhoto(contact.id, contact.name, contact.photoUrl)
                        if (!filled.isNullOrBlank()) {
                            map[existingKey] = existing.copy(photoUrl = filled)
                        }
                    }
                }
            }
        }

        map.values.sortedWith(
            compareByDescending<MeshDevice> { it.isConnected }
                .thenByDescending { it.isMesh }
                .thenByDescending { it.lastSeen }
                .thenBy { it.name.lowercase() }
        )
    }

    val onlineCount = remember(allDisplayDevices) { allDisplayDevices.count { it.isConnected } }
    val meshCount = remember(allDisplayDevices) { allDisplayDevices.count { it.isConnected && it.isMesh } }
    val cloudCount = remember(allDisplayDevices) { allDisplayDevices.count { it.isConnected && it.isCloud } }
    val offlineCount = remember(allDisplayDevices) { allDisplayDevices.count { !it.isConnected } }

    val filteredDevices = remember(allDisplayDevices, currentUser, cloudUserId, searchQuery, selectedFilterIndex) {
        allDisplayDevices.filter { device ->
            val cleanId = device.id.trim()
            val isNotSelf = (currentUser.id.isBlank() || cleanId != currentUser.id.trim()) &&
                (cloudUserId.isNullOrBlank() || cleanId != cloudUserId!!.trim())

            val matchesQuery = searchQuery.isEmpty() ||
                    device.name.contains(searchQuery, ignoreCase = true) ||
                    device.id.contains(searchQuery, ignoreCase = true) ||
                    formatDisplayUid(device.id).contains(searchQuery, ignoreCase = true)

            val matchesFilter = when (selectedFilterIndex) {
                1 -> device.isConnected && device.isCloud // Cloud Online
                2 -> device.isConnected && device.isMesh  // Mesh Nearby
                3 -> !device.isConnected // Disconnected/Offline
                else -> true             // Semua
            }

            isNotSelf && matchesQuery && matchesFilter
        }
    }

    val socialExtraStrings = LocalSocialExtraStrings.current
    val hardwareStatus by viewModel.networkHardwareStatus.collectAsState()
    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        viewModel.rescanMesh()
    }

    var isRefreshing by remember { mutableStateOf(false) }
    var isSearchExpanded by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val usersListState = rememberLazyListState()
    val isUsersListScrolled by remember {
        derivedStateOf {
            usersListState.firstVisibleItemIndex > 0 || usersListState.firstVisibleItemScrollOffset > 8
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
                        (usersListState.firstVisibleItemIndex > 0 || usersListState.firstVisibleItemScrollOffset > 24)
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
    LaunchedEffect(isUsersListScrolled) {
        if (!isUsersListScrolled) {
            onNavbarVisibilityChange(true)
        }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            isRefreshing = true
            viewModel.rescanMesh()
            coroutineScope.launch {
                delay(1200)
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
                // Clean Compact Header Bar (matches Chats header rhythm)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.activeUsersTitle,
                            style = FiTypography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            fontSize = 28.sp,
                            color = FiPrimary,
                            letterSpacing = (-0.5).sp
                        )
                        AnimatedStatusText(
                            text = "${allDisplayDevices.size} ($onlineCount ${strings.online} • $offlineCount ${strings.offline})",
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
                            modifier = Modifier.testTag("toggle_users_search_button")
                        ) {
                            Icon(
                                imageVector = if (isSearchExpanded || searchQuery.isNotEmpty()) Icons.Default.Close else Icons.Default.Search,
                                contentDescription = strings.search,
                                tint = if (isSearchExpanded || searchQuery.isNotEmpty()) IosSystemBlue else FiPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                com.visentastudio.fichat.ui.tools.HapticFeedbackHelper.performClick(context)
                                viewModel.rescanMesh()
                            },
                            modifier = Modifier.testTag("rescan_users_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = strings.rescanMesh,
                                tint = IosSystemBlue,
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
                                .testTag("users_search_input"),
                            placeholder = {
                                Text(
                                    strings.searchUsersHint,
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
                                        modifier = Modifier.testTag("clear_users_search_button")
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

                ScrollReactiveHeaderDivider(
                    isScrolled = isUsersListScrolled,
                    borderColor = FiBorder
                )

                LazyColumn(
                    state = usersListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(nestedScrollConnection)
                        .animateContentSize(),
                    contentPadding = PaddingValues(top = 8.dp)
                ) {
                    // Scrollable Hardware / Mesh Status Banner (does not freeze top viewport)
                    if (hardwareStatus.needsAttention) {
                        item(key = "users_hardware_banner") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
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
                        }
                    } else if (meshStatus != MeshStatus.CONNECTED && selectedFilterIndex == 2) {
                        item(key = "users_mesh_banner") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
                            ) {
                                MeshConnectionCard(
                                    connectedCount = meshCount,
                                    meshStatus = meshStatus,
                                    onClick = { viewModel.rescanMesh() }
                                )
                            }
                        }
                    }

                    // Horizontally Scrollable Pill Filter Chips (never truncates labels)
                    item(key = "users_filter_chips") {
                        val filters = listOf(
                            Triple(strings.navUsers, allDisplayDevices.size, null),
                            Triple(strings.globalCloudTab, cloudCount, Icons.Default.Wifi),
                            Triple(strings.meshNearbyTab, meshCount, Icons.Default.Bluetooth),
                            Triple(strings.offline, offlineCount, null)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                        ) {
                            itemsIndexed(filters) { index, (label, count, icon) ->
                                val isSelected = selectedFilterIndex == index
                                val chipBg by animateColorAsState(
                                    targetValue = if (isSelected) IosSystemBlue else FiSurfaceVariant.copy(alpha = 0.55f),
                                    animationSpec = tween(180),
                                    label = "userFilterChipBg"
                                )
                                val chipTextColor by animateColorAsState(
                                    targetValue = if (isSelected) Color.White else FiPrimary,
                                    animationSpec = tween(180),
                                    label = "userFilterChipText"
                                )
                                val countBg by animateColorAsState(
                                    targetValue = if (isSelected) Color.White.copy(alpha = 0.22f) else FiBackground.copy(alpha = 0.65f),
                                    animationSpec = tween(180),
                                    label = "userFilterCountBg"
                                )
                                val countTextColor by animateColorAsState(
                                    targetValue = if (isSelected) Color.White else FiSecondaryText,
                                    animationSpec = tween(180),
                                    label = "userFilterCountText"
                                )

                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("users_filter_chip_$index")
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(chipBg)
                                        .border(
                                            width = if (isSelected) 0.dp else 0.5.dp,
                                            color = if (isSelected) Color.Transparent else FiBorder.copy(alpha = 0.7f),
                                            shape = RoundedCornerShape(20.dp)
                                        )
                                        .bounceClick(scaleDown = 0.95f, enableHaptics = true) {
                                            selectedFilterIndex = index
                                        }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (icon != null) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                tint = if (isSelected) Color.White else IosSystemBlue,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                        Text(
                                            text = label,
                                            fontSize = 12.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = chipTextColor,
                                            maxLines = 1
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(countBg)
                                                .padding(horizontal = 6.dp, vertical = 1.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = count.toString(),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = countTextColor,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (filteredDevices.isEmpty()) {
                        item(key = "users_empty_state") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 20.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(FiSurface)
                                    .border(0.6.dp, FiBorder.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
                                    .padding(horizontal = 24.dp, vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(IosSystemBlue.copy(alpha = 0.1f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.WifiTethering,
                                            contentDescription = strings.rescanMesh,
                                            tint = IosSystemBlue,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))

                                    Text(
                                        text = if (searchQuery.isNotEmpty()) strings.noFriendsFound else strings.mapSearchingDevices,
                                        style = FiTypography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = FiPrimary,
                                        fontSize = 16.sp,
                                        textAlign = TextAlign.Center
                                    )

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Text(
                                        text = strings.noMeshUsersSubtitle,
                                        style = FiTypography.bodySmall,
                                        color = FiSecondaryText,
                                        fontSize = 12.5.sp,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 17.sp
                                    )

                                    Spacer(modifier = Modifier.height(18.dp))

                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("empty_rescan_users_button")
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(FiButtonContainer)
                                            .bounceClick(scaleDown = 0.96f, enableHaptics = true) {
                                                viewModel.rescanMesh()
                                            }
                                            .padding(horizontal = 18.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = strings.rescanMesh,
                                                tint = FiButtonContent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = strings.rescanMesh,
                                                color = FiButtonContent,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = filteredDevices,
                            key = { _, device -> device.id }
                        ) { index, device ->
                            val matchedContact = remember(allContacts, device.id) {
                                val devUid = formatDisplayUid(device.id)
                                allContacts.firstOrNull { c ->
                                    !c.isBlocked && (c.id == device.id ||
                                        (devUid.isNotBlank() && devUid != "00000000" && formatDisplayUid(c.id) == devUid))
                                }
                            }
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
                                ActiveUserRowItem(
                                    device = device,
                                    matchedContact = matchedContact,
                                    myLocation = myLocation,
                                    onAddFriend = { viewModel.sendFriendRequest(device) },
                                    onAcceptFriend = { contactId -> viewModel.acceptFriendRequest(contactId) },
                                    onChatClick = {
                                        onNavigateToPrivateChat(device.id, device.name)
                                    }
                                )
                                if (index < filteredDevices.size - 1) {
                                    HorizontalDivider(
                                        color = FiBorder.copy(alpha = 0.55f),
                                        thickness = 0.5.dp,
                                        modifier = Modifier.padding(start = 78.dp, end = 16.dp)
                                    )
                                }
                            }
                        }
                    }

                    item(key = "users_bottom_spacer") {
                        Spacer(modifier = Modifier.navigationBarsPadding().height(96.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveUserRowItem(
    device: MeshDevice,
    matchedContact: ContactEntity? = null,
    myLocation: android.location.Location? = null,
    modifier: Modifier = Modifier,
    onAddFriend: () -> Unit = {},
    onAcceptFriend: (String) -> Unit = {},
    onChatClick: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val socialStrings = LocalSocialStrings.current
    val commonStrings = com.visentastudio.fichat.ui.localization.LocalCommonUiStrings.current
    val displayUid = remember(device.id) { formatDisplayUid(device.id) }

    val distanceText = remember(device.distanceKm, device.latitude, device.longitude, myLocation) {
        if (myLocation != null && device.latitude != null && device.longitude != null && device.latitude != 0.0 && device.longitude != 0.0 && myLocation.latitude != 0.0 && myLocation.longitude != 0.0) {
            val results = FloatArray(1)
            android.location.Location.distanceBetween(
                myLocation.latitude, myLocation.longitude,
                device.latitude, device.longitude,
                results
            )
            val meters = results[0].toInt()
            if (meters <= 0) "Very Close"
            else if (meters < 1000) "${meters}m"
            else if (meters > 5_000_000) null
            else "${String.format(java.util.Locale.US, "%.1f", meters / 1000.0)} km"
        } else if (device.distanceKm > 0) {
            val meters = (device.distanceKm * 1000.0).toInt()
            if (meters <= 0) "Very Close"
            else if (meters < 1000) "${meters}m"
            else "${String.format(java.util.Locale.US, "%.1f", device.distanceKm)} km"
        } else {
            null
        }
    }

    val timeAgoStr = remember(device.lastSeen) {
        if (device.lastSeen <= 0L) {
            ""
        } else {
            val diffMins = ((System.currentTimeMillis() - device.lastSeen) / 60000L).coerceAtLeast(1)
            when {
                diffMins < 60 -> "${diffMins}m"
                diffMins < 60 * 24 -> "${diffMins / 60}h"
                else -> "${diffMins / (60 * 24)}d"
            }
        }
    }

    val statusMetaText = remember(device.isConnected, device.isCloud, device.isMesh, distanceText, timeAgoStr, strings.offline) {
        if (!device.isConnected) {
            if (timeAgoStr.isNotEmpty()) "${strings.offline} • $timeAgoStr" else strings.offline
        } else if (distanceText != null) {
            distanceText
        } else if (device.isCloud && device.isMesh) {
            "Mesh & Cloud"
        } else if (device.isCloud) {
            "Cloud"
        } else {
            "Mesh"
        }
    }

    val resolvedPhoto = device.photoUrl?.takeIf { it.isNotBlank() }
        ?: matchedContact?.photoUrl?.takeIf { it.isNotBlank() }
    val onlineGreen = Color(0xFF34C759)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("user_row_${device.id}")
            .combinedClickable(
                onClick = {
                    com.visentastudio.fichat.ui.tools.HapticFeedbackHelper.performTick(context)
                    onChatClick()
                },
                onLongClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                    val clip = android.content.ClipData.newPlainText("ID", displayUid)
                    clipboard?.setPrimaryClip(clip)
                    android.widget.Toast.makeText(
                        context,
                        commonStrings.idCopied(displayUid),
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
            )
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Avatar + Online/Offline Dot
        Box {
            UserAvatar(
                name = device.name,
                avatarUrl = resolvedPhoto,
                identifier = device.id,
                modifier = Modifier.size(48.dp),
                fontSize = 18.sp
            )
            Box(
                modifier = Modifier
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(FiBackground)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(if (device.isConnected) onlineGreen else Color(0xFF8E8E93))
                    .align(Alignment.BottomEnd)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        // Name + Compact Single-Line Metadata
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = device.name,
                    style = FiTypography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.5.sp,
                    color = FiPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (device.isConnected) {
                    if (device.isCloud) {
                        Icon(
                            imageVector = Icons.Default.Wifi,
                            contentDescription = "Cloud",
                            tint = onlineGreen,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    if (device.isMesh) {
                        Icon(
                            imageVector = Icons.Default.Bluetooth,
                            contentDescription = "Mesh",
                            tint = IosSystemBlue,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = statusMetaText,
                    style = FiTypography.bodySmall,
                    color = if (device.isConnected) onlineGreen else FiSecondaryText,
                    fontWeight = if (device.isConnected) FontWeight.Medium else FontWeight.Normal,
                    fontSize = 12.sp,
                    maxLines = 1
                )
                Text(
                    text = "• $displayUid",
                    style = FiTypography.bodySmall,
                    color = FiSecondaryText,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        // Single Compact Friend Action / Status Pill (tapping anywhere on the row opens Direct Chat)
        when {
            matchedContact == null -> {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("add_friend_${device.id}")
                        .clip(RoundedCornerShape(18.dp))
                        .background(IosSystemBlue.copy(alpha = 0.12f))
                        .bounceClick(scaleDown = 0.94f, enableHaptics = true) {
                            onAddFriend()
                            android.widget.Toast.makeText(
                                context,
                                socialStrings.friendRequestSentToast(device.name),
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PersonAdd,
                            contentDescription = socialStrings.addFriend,
                            tint = IosSystemBlue,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = socialStrings.addFriend,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = IosSystemBlue,
                            maxLines = 1
                        )
                    }
                }
            }
            matchedContact.isPendingRequest && !matchedContact.isOutgoingRequest -> {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("accept_friend_${device.id}")
                        .clip(RoundedCornerShape(18.dp))
                        .background(onlineGreen)
                        .bounceClick(scaleDown = 0.94f, enableHaptics = true) {
                            onAcceptFriend(matchedContact.id)
                            android.widget.Toast.makeText(
                                context,
                                socialStrings.friendRequestAcceptedToast(device.name),
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = socialStrings.accept,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = socialStrings.accept,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
            }
            matchedContact.isPendingRequest && matchedContact.isOutgoingRequest -> {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(FiSurfaceVariant.copy(alpha = 0.65f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.HourglassTop,
                            contentDescription = socialStrings.friendRequestSent,
                            tint = FiSecondaryText,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = socialStrings.friendRequestSent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = FiSecondaryText,
                            maxLines = 1
                        )
                    }
                }
            }
            else -> {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(onlineGreen.copy(alpha = 0.12f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = socialStrings.alreadyFriend,
                            tint = onlineGreen,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = socialStrings.alreadyFriend,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = onlineGreen,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
