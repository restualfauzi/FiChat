@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.visentastudio.fichat.ui.chat

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeNestedScroll
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.visentastudio.fichat.ui.components.ChatDateHeaderItem
import com.visentastudio.fichat.ui.components.ChatScrollToBottomFab
import com.visentastudio.fichat.ui.components.formatDateHeader
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.ui.platform.testTag
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.visentastudio.fichat.domain.model.MeshMessage
import com.visentastudio.fichat.ui.components.ChatInput
import com.visentastudio.fichat.ui.components.E2eeEncryptionBanner
import com.visentastudio.fichat.ui.components.E2eeHeaderBadge
import com.visentastudio.fichat.ui.components.E2eeVerificationDialog
import com.visentastudio.fichat.ui.components.NoMessagesEmptyState
import com.visentastudio.fichat.ui.components.PublicChatMessageItem
import com.visentastudio.fichat.ui.components.UserAvatar
import com.visentastudio.fichat.ui.components.e2eeUiStringsFor
import com.visentastudio.fichat.ui.localization.LocalAppStrings
import com.visentastudio.fichat.ui.theme.FiBackground
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiSurfaceVariant
import com.visentastudio.fichat.ui.theme.FiTypography
import com.visentastudio.fichat.ui.theme.IosSystemBlue
import com.visentastudio.fichat.ui.theme.IosSystemRed

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun PrivateChatScreen(
    contactId: String,
    contactName: String,
    viewModel: PrivateChatViewModel,
    onNavigateBack: () -> Unit,
    isPremium: Boolean = false,
    onRequirePremium: (String?) -> Unit = {},
    languageCode: String = "SYSTEM",
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val strings = LocalAppStrings.current
    val cloudStrings = remember(languageCode) { cloudChatStringsFor(languageCode) }

    val audioPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.startRecordingVoiceNote()
        } else {
            android.widget.Toast.makeText(context, strings.micPermissionVoiceNote, android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    val messages by viewModel.messages.collectAsState()
    val userProfile by viewModel.userProfile.collectAsState()
    val connectedDevices by viewModel.connectedDevices.collectAsState()
    val isRecordingVoiceNote by viewModel.isRecordingVoiceNote.collectAsState()
    val recordingDurationMs by viewModel.recordingDurationMs.collectAsState()
    val recordingAmplitudes by viewModel.recordingAmplitudes.collectAsState()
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
    val transferProgress by viewModel.transferProgress.collectAsState()
    val cloudErrorState by viewModel.cloudErrorMessage.collectAsState()
    val cloudUserId by viewModel.cloudUserId.collectAsState()
    val isPartnerTyping by viewModel.isPartnerTyping.collectAsState()
    val partnerLastReadTimestamp by viewModel.partnerLastReadTimestamp.collectAsState()
    val contactState by viewModel.contactState.collectAsState()
    val isBlocked by viewModel.isBlockedState.collectAsState()
    val pendingRequestState by viewModel.pendingRequestState.collectAsState()
    val pendingOutgoingState by viewModel.pendingOutgoingState.collectAsState()
    val isFriendshipResolved by viewModel.isFriendshipResolved.collectAsState()
    val isPttTransmitting by viewModel.isPttTransmitting.collectAsState()
    val isPttReceiving by viewModel.isPttReceiving.collectAsState()
    val selectedVoiceFilter by viewModel.selectedVoiceFilter.collectAsState()

    LaunchedEffect(isPttReceiving) {
        if (isPttReceiving) {
            com.visentastudio.fichat.ui.tools.HapticFeedbackHelper.performPttIncomingCarrier(context)
        }
    }
    val socialStrings = com.visentastudio.fichat.ui.localization.LocalSocialStrings.current
    val socialExtraStrings = com.visentastudio.fichat.ui.localization.LocalSocialExtraStrings.current
    val e2eeStrings = remember(languageCode) { e2eeUiStringsFor(languageCode) }
    val encryptedMessageIds by viewModel.encryptedMessageIds.collectAsState()
    val myPublicKey by viewModel.myPublicKey.collectAsState()
    val hasE2eeKey = !contactState?.publicKey.isNullOrBlank()
    var showE2eeDialog by remember { mutableStateOf(false) }

    val pttPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (!isGranted) {
            android.widget.Toast.makeText(context, strings.micPermissionVoiceNote, android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    val connectedDevice = remember(connectedDevices, contactId, contactName) {
        connectedDevices.find { dev ->
            if (!dev.isConnected) return@find false
            val devId = dev.id.trim()
            val cId = contactId.trim()
            val cName = contactName.trim().lowercase()
            val dName = dev.name.trim().lowercase()
            val cShort = com.visentastudio.fichat.domain.model.formatDisplayUid(cId)

            devId == cId ||
            (devId.length >= 8 && cId.length >= 8 && (devId.startsWith(cId) || cId.startsWith(devId))) ||
            (cShort != "FC-00000000" && com.visentastudio.fichat.domain.model.formatDisplayUid(devId) == cShort) ||
            (dName.isNotBlank() && !dName.startsWith("fichat node") && cName.isNotBlank() && dName == cName)
        }
    }
    val isConnected = connectedDevice != null
    val isMeshConnected = connectedDevice != null && !connectedDevice.isCloud
    val isFriend = contactState != null && !isBlocked
    val canSendMessages = !isBlocked && (isFriend || isMeshConnected)
    val partnerAvatarUrl = remember(contactState?.photoUrl, connectedDevice?.photoUrl, messages, userProfile.id, cloudUserId) {
        contactState?.photoUrl?.takeIf { it.isNotBlank() }
            ?: connectedDevice?.photoUrl?.takeIf { it.isNotBlank() }
            ?: messages.lastOrNull {
                it.senderId != userProfile.id &&
                    it.senderId != cloudUserId &&
                    !it.senderPhotoUrl.isNullOrBlank()
            }?.senderPhotoUrl
    }

    var replyingToMessage by remember { mutableStateOf<MeshMessage?>(null) }
    var isSelfDestructMode by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val showScrollToBottom by remember {
        derivedStateOf { listState.canScrollForward }
    }
    var unreadWhileScrolled by remember { mutableIntStateOf(0) }
    var lastObservedMsgCount by remember { mutableIntStateOf(0) }
    var hasInitialScrolled by remember { mutableStateOf(false) }

    LaunchedEffect(showScrollToBottom) {
        if (!showScrollToBottom) {
            unreadWhileScrolled = 0
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isEmpty()) {
            lastObservedMsgCount = 0
            unreadWhileScrolled = 0
            return@LaunchedEffect
        }
        val latest = messages.last()
        val isMine = (userProfile.id.isNotBlank() && latest.senderId == userProfile.id) ||
            (!cloudUserId.isNullOrBlank() && latest.senderId == cloudUserId)
        val addedCount = (messages.size - lastObservedMsgCount).coerceAtLeast(0)

        if (!hasInitialScrolled || !showScrollToBottom || isMine) {
            hasInitialScrolled = true
            unreadWhileScrolled = 0
            listState.animateScrollToItem(messages.size - 1)
        } else if (addedCount > 0) {
            unreadWhileScrolled += addedCount
        }
        lastObservedMsgCount = messages.size
    }

    BackHandler { onNavigateBack() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FiBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
    ) {
        // iOS Style Top Bar for Private Chat
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(FiSurfaceVariant)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.back,
                        tint = IosSystemBlue
                    )
                }

                UserAvatar(
                    name = contactName,
                    avatarUrl = partnerAvatarUrl,
                    identifier = contactId,
                    modifier = Modifier.size(34.dp),
                    fontSize = 14.sp
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = contactName,
                        style = FiTypography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelfDestructMode) IosSystemRed else FiPrimary,
                        fontSize = 17.sp
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        com.visentastudio.fichat.ui.components.PulsingHaloDot(
                            color = if (isConnected) Color(0xFF34C759) else Color(0xFF8E8E93),
                            size = 8.dp,
                            pulseActive = isConnected
                        )
                        Spacer(modifier = Modifier.width(6.dp))

                        val rssi = connectedDevice?.rssi
                        val signalStatusText = when {
                            isPartnerTyping -> socialStrings.typingOne(contactName)
                            isSelfDestructMode -> strings.secretModeActive
                            !isConnected -> strings.offlineEncrypted
                            rssi != null && rssi >= -65 -> "${strings.meshStrongSignal} (${rssi} dBm)"
                            rssi != null && rssi >= -85 -> "${strings.meshMediumSignal} (${rssi} dBm)"
                            rssi != null -> "${strings.meshWeakSignal} (${rssi} dBm)"
                            else -> strings.activeConnectedMesh
                        }

                        Text(
                            text = signalStatusText,
                            style = FiTypography.bodySmall,
                            fontWeight = if (isPartnerTyping) FontWeight.SemiBold else FontWeight.Normal,
                            color = when {
                                isPartnerTyping -> IosSystemBlue
                                isSelfDestructMode -> IosSystemRed
                                isConnected -> Color(0xFF34C759)
                                else -> FiSecondaryText
                            },
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        E2eeHeaderBadge(
                            isVerified = hasE2eeKey,
                            strings = e2eeStrings,
                            onClick = { showE2eeDialog = true }
                        )
                    }
                }

                if (canSendMessages) {
                    // Private Push-to-Talk (Hold to talk) Button with walkie-talkie press/release haptics
                    var isPrivatePttPressed by remember { mutableStateOf(false) }
                    val privatePttScale by androidx.compose.animation.core.animateFloatAsState(
                        targetValue = if (isPrivatePttPressed || isPttTransmitting) 0.88f else 1f,
                        animationSpec = androidx.compose.animation.core.spring(
                            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                            stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
                        ),
                        label = "private_ptt_scale"
                    )
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .graphicsLayer {
                                scaleX = privatePttScale
                                scaleY = privatePttScale
                            }
                            .testTag("private_ptt_button")
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(
                                when {
                                    isPttTransmitting -> Color(0xFF34C759).copy(alpha = 0.22f)
                                    isPttReceiving -> IosSystemBlue.copy(alpha = 0.18f)
                                    else -> Color.Transparent
                                }
                            )
                            .pointerInput(canSendMessages) {
                                detectTapGestures(
                                    onPress = {
                                        val hasMic = androidx.core.content.ContextCompat.checkSelfPermission(
                                            context, android.Manifest.permission.RECORD_AUDIO
                                        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                                        if (!hasMic) {
                                            com.visentastudio.fichat.ui.tools.HapticFeedbackHelper.performPttDenied(context)
                                            pttPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                                            return@detectTapGestures
                                        }
                                        isPrivatePttPressed = true
                                        com.visentastudio.fichat.ui.tools.HapticFeedbackHelper.performPttPress(context)
                                        viewModel.startPrivatePtt()
                                        try {
                                            tryAwaitRelease()
                                        } finally {
                                            isPrivatePttPressed = false
                                            com.visentastudio.fichat.ui.tools.HapticFeedbackHelper.performPttRelease(context)
                                            viewModel.stopPrivatePtt()
                                        }
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPttTransmitting || isPttReceiving)
                                Icons.Default.GraphicEq
                            else
                                Icons.Default.RecordVoiceOver,
                            contentDescription = socialExtraStrings.privatePttLabel,
                            tint = when {
                                isPttTransmitting -> Color(0xFF34C759)
                                isPttReceiving -> IosSystemBlue
                                else -> FiSecondaryText
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    // Secret Message Toggle Button
                    IconButton(onClick = { isSelfDestructMode = !isSelfDestructMode }) {
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = strings.secretModeActive,
                            tint = if (isSelfDestructMode) IosSystemRed else FiSecondaryText
                        )
                    }
                }

                // Delete Entire Conversation Button
                IconButton(onClick = { showDeleteConfirmDialog = true }) {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = strings.delete,
                        tint = IosSystemRed
                    )
                }
            }
            HorizontalDivider(color = FiBorder, thickness = 0.5.dp)

            androidx.compose.animation.AnimatedVisibility(visible = isPttTransmitting || isPttReceiving) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isPttTransmitting) Color(0xFF34C759).copy(alpha = 0.14f)
                            else IosSystemBlue.copy(alpha = 0.14f)
                        )
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = null,
                        tint = if (isPttTransmitting) Color(0xFF34C759) else IosSystemBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isPttTransmitting) socialExtraStrings.pttTransmitting else socialExtraStrings.pttReceiving,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isPttTransmitting) Color(0xFF34C759) else IosSystemBlue
                    )
                    if (isPttTransmitting && selectedVoiceFilter != com.visentastudio.fichat.data.media.VoiceFilterType.NORMAL) {
                        Spacer(modifier = Modifier.width(8.dp))
                        com.visentastudio.fichat.ui.components.VoiceFilterActivePill(
                            filter = selectedVoiceFilter
                        )
                    }
                }
            }

        LaunchedEffect(messages.size, cloudUserId) {
            if (messages.isNotEmpty()) {
                listState.animateScrollToItem(messages.size - 1)
                val latestIncomingTs = messages.filter { msg ->
                    val isMine = (userProfile.id.isNotBlank() && msg.senderId == userProfile.id) ||
                        (!cloudUserId.isNullOrBlank() && msg.senderId == cloudUserId)
                    !isMine
                }.maxOfOrNull { it.timestamp } ?: 0L
                if (latestIncomingTs > 0L) {
                    viewModel.markConversationReadOnline(latestIncomingTs)
                }
            }
        }
        }

        androidx.compose.animation.AnimatedVisibility(visible = cloudErrorState != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(12.dp),
                color = IosSystemRed.copy(alpha = 0.12f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = cloudErrorState?.let { cloudStrings.formatError(it) }.orEmpty(),
                        color = IosSystemRed,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
                    )
                    androidx.compose.material3.TextButton(onClick = { viewModel.clearCloudError() }) {
                        Text(text = strings.close, color = IosSystemRed, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (messages.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    E2eeEncryptionBanner(
                        isVerified = hasE2eeKey,
                        isConnectedOnMesh = isConnected,
                        strings = e2eeStrings,
                        onClick = { showE2eeDialog = true }
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        NoMessagesEmptyState()
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .imeNestedScroll(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 8.dp)
                ) {
                    item(key = "e2ee_security_banner") {
                        E2eeEncryptionBanner(
                            isVerified = hasE2eeKey,
                            isConnectedOnMesh = isConnected,
                            strings = e2eeStrings,
                            onClick = { showE2eeDialog = true }
                        )
                    }
                    itemsIndexed(
                        items = messages,
                        key = { _, msg -> msg.id },
                        contentType = { _, msg -> msg.type }
                    ) { index, message ->
                        val showDateHeader = index == 0 || formatDateHeader(messages[index - 1].timestamp) != formatDateHeader(message.timestamp)
                        if (showDateHeader) {
                            ChatDateHeaderItem(dateText = formatDateHeader(message.timestamp))
                        }
                        
                        // Mark ALL incoming unread messages as seen so sender receives blue double-ticks (Mesh & Cloud)
                        if (message.seenTimestamp == null) {
                            LaunchedEffect(message.id) {
                                val isMine = (userProfile.id.isNotBlank() && message.senderId == userProfile.id) ||
                                    (!cloudUserId.isNullOrBlank() && message.senderId == cloudUserId)
                                if (!isMine) {
                                    viewModel.markAsSeen(message.id, message.timestamp)
                                }
                            }
                        }

                        val enrichedMessage = if (message.senderPhotoUrl.isNullOrBlank() &&
                            message.senderId != userProfile.id &&
                            message.senderId != cloudUserId &&
                            !partnerAvatarUrl.isNullOrBlank()
                        ) {
                            message.copy(senderPhotoUrl = partnerAvatarUrl)
                        } else {
                            message
                        }
                        val isMsgE2ee = encryptedMessageIds.contains(enrichedMessage.id) ||
                            enrichedMessage.content.startsWith("E2E1:") ||
                            enrichedMessage.content.startsWith("E2E2:")
                        PublicChatMessageItem(
                            message = enrichedMessage,
                            currentUserId = userProfile.id,
                            secondaryUserId = cloudUserId,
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
                                viewModel.reactToMessage(
                                    targetMessage = targetMsg,
                                    emoji = emoji
                                )
                            },
                            onDeleteForMe = { messageId -> viewModel.deleteMessageForMe(messageId) },
                            onDeleteForEveryone = { messageId -> viewModel.deleteMessageForEveryone(messageId) },
                            partnerLastReadTimestamp = partnerLastReadTimestamp,
                            isE2eeEncrypted = isMsgE2ee,
                            showMeshIndicator = true
                        )
                    }
                }

                // Floating Scroll-to-Bottom Button with bouncing unread badge
                ChatScrollToBottomFab(
                    visible = showScrollToBottom,
                    unreadCount = unreadWhileScrolled,
                    contentDescription = strings.back,
                    testTagName = "private_chat_scroll_bottom_button",
                    surfaceColor = FiSurface,
                    borderColor = FiBorder,
                    iconTint = FiPrimary,
                    accentColor = IosSystemBlue,
                    onClick = {
                        unreadWhileScrolled = 0
                        coroutineScope.launch {
                            if (messages.isNotEmpty()) {
                                listState.animateScrollToItem(messages.size - 1)
                            }
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 14.dp, bottom = 12.dp)
                )
            }
        }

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
        androidx.compose.animation.AnimatedVisibility(visible = isPartnerTyping) {
            com.visentastudio.fichat.ui.components.TypingIndicatorBubble(
                label = socialStrings.typingOne(contactName)
            )
        }

        androidx.compose.animation.AnimatedVisibility(visible = transferProgress != null) {
            val tp = transferProgress
            if (tp != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(FiSurface)
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val ts = com.visentastudio.fichat.ui.localization.LocalToolsStrings.current
                        val actionLabel = if (tp.isSending) ts.sendingLabel else ts.receivingLabel
                        Text(
                            text = "$actionLabel via ${tp.transport}",
                            style = FiTypography.labelSmall,
                            color = FiSecondaryText,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "${(tp.progress * 100).toInt()}%",
                            style = FiTypography.labelSmall,
                            color = FiPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = { tp.progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = IosSystemBlue,
                        trackColor = FiBorder
                    )
                }
            }
        }

        if (isFriendshipResolved && !canSendMessages) {
            PrivateChatFriendGateBar(
                contactName = contactName,
                isBlocked = isBlocked,
                hasIncomingRequest = pendingRequestState != null,
                hasOutgoingRequest = pendingOutgoingState != null,
                socialStrings = socialStrings,
                languageCode = languageCode,
                onAddFriend = {
                    viewModel.sendFriendRequest(contactName)
                    android.widget.Toast.makeText(
                        context,
                        socialStrings.friendRequestSentToast(contactName),
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                },
                onAcceptRequest = {
                    viewModel.acceptFriendRequest()
                    android.widget.Toast.makeText(
                        context,
                        socialStrings.friendRequestAcceptedToast(contactName),
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                },
                onDeclineRequest = {
                    viewModel.declineFriendRequest()
                }
            )
        } else if (isFriendshipResolved) {
            if (!isFriend && isMeshConnected) {
                OfflineMeshNonFriendNoticeStrip(
                    hasIncomingRequest = pendingRequestState != null,
                    hasOutgoingRequest = pendingOutgoingState != null,
                    socialStrings = socialStrings,
                    languageCode = languageCode,
                    onAddFriend = {
                        viewModel.sendFriendRequest(contactName)
                        android.widget.Toast.makeText(
                            context,
                            socialStrings.friendRequestSentToast(contactName),
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    },
                    onAcceptRequest = {
                        viewModel.acceptFriendRequest()
                        android.widget.Toast.makeText(
                            context,
                            socialStrings.friendRequestAcceptedToast(contactName),
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                )
            }
            ChatInput(
                onSendMessage = { text, isSelfDestruct ->
                    viewModel.sendMessage(text, replyingToMessage, isSelfDestruct = isSelfDestruct || isSelfDestructMode)
                    replyingToMessage = null
                },
                onSendImage = { base64Image ->
                    viewModel.sendImageMessage(base64Image)
                },
                onSendLocation = {
                    viewModel.sendLocationMessage()
                },
                replyingToMessage = replyingToMessage,
                onCancelReply = { replyingToMessage = null },
                isRecordingVoiceNote = isRecordingVoiceNote,
                recordingDurationMs = recordingDurationMs,
                recordingAmplitudes = recordingAmplitudes,
                selectedVoiceFilter = selectedVoiceFilter,
                onSelectVoiceFilter = { viewModel.setVoiceFilter(it) },
                isCloud = false,
                isPremium = isPremium,
                languageCode = languageCode,
                lockMediaForPro = !isConnected,
                onRequirePremium = { onRequirePremium(socialStrings.cloudProOnlyDesc) },
                onTextChanged = { viewModel.onTypingChanged(it) },
                onStartVoiceNote = {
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
                    when (viewModel.stopRecordingAndSendVoiceNote(replyingToMessage)) {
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
                onDiscardVoiceNote = { viewModel.discardVoiceNote() }
            )
        }
            }
        }
    }

    // Delete Conversation Dialog
    if (showDeleteConfirmDialog) {
        Dialog(onDismissRequest = { showDeleteConfirmDialog = false }) {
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
                        text = strings.deleteConversationDesc.replace("%s", contactName),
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
                                .clickable { showDeleteConfirmDialog = false }
                                .padding(8.dp)
                        )

                        Text(
                            text = strings.delete,
                            color = IosSystemRed,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable {
                                    showDeleteConfirmDialog = false
                                    viewModel.deleteConversation()
                                    onNavigateBack()
                                }
                                .padding(8.dp)
                        )
                    }
                }
            }
        }
    }

    if (showE2eeDialog) {
        E2eeVerificationDialog(
            partnerName = contactName,
            isVerified = hasE2eeKey,
            isConnectedOnMesh = isConnected,
            myPublicKey = myPublicKey,
            partnerPublicKey = contactState?.publicKey,
            strings = e2eeStrings,
            onDismissRequest = { showE2eeDialog = false }
        )
    }
}
