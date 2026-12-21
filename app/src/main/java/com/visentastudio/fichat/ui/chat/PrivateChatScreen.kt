package com.visentastudio.fichat.ui.chat

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import com.visentastudio.fichat.ui.components.ChatDateHeaderItem
import com.visentastudio.fichat.ui.components.formatDateHeader
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.visentastudio.fichat.domain.model.MeshMessage
import com.visentastudio.fichat.ui.components.ChatInput
import com.visentastudio.fichat.ui.components.NoMessagesEmptyState
import com.visentastudio.fichat.ui.components.PublicChatMessageItem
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

@Composable
fun PrivateChatScreen(
    contactId: String,
    contactName: String,
    viewModel: PrivateChatViewModel,
    onNavigateBack: () -> Unit,
    isPremium: Boolean = false,
    onRequirePremium: (String?) -> Unit = {},
    modifier: Modifier = Modifier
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

    val messages by viewModel.messages.collectAsState()
    val userProfile by viewModel.userProfile.collectAsState()
    val connectedDevices by viewModel.connectedDevices.collectAsState()
    val isRecordingVoiceNote by viewModel.isRecordingVoiceNote.collectAsState()
    val playingVoiceNoteId by viewModel.playingVoiceNoteId.collectAsState()

    val connectedDevice = remember(connectedDevices, contactId, contactName) {
        connectedDevices.find { dev ->
            if (!dev.isConnected) return@find false
            val devId = dev.id.trim()
            val cId = contactId.trim()
            val cName = contactName.trim().lowercase()
            val dName = dev.name.trim().lowercase()

            devId == cId ||
            (devId.length >= 8 && cId.length >= 8 && (devId.startsWith(cId) || cId.startsWith(devId))) ||
            com.visentastudio.fichat.domain.model.formatDisplayUid(devId) == com.visentastudio.fichat.domain.model.formatDisplayUid(cId) ||
            (dName.isNotBlank() && !dName.startsWith("fichat node") && cName.isNotBlank() && dName == cName)
        }
    }
    val isConnected = connectedDevice != null

    var replyingToMessage by remember { mutableStateOf<MeshMessage?>(null) }
    var isSelfDestructMode by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    BackHandler { onNavigateBack() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FiBackground)
            .navigationBarsPadding()
            .imePadding()
    ) {
        // iOS Style Top Bar for Private Chat
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(FiSurfaceVariant)
                .statusBarsPadding()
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
                
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = contactName,
                        style = FiTypography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelfDestructMode) IosSystemRed else FiPrimary,
                        fontSize = 17.sp
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.foundation.layout.Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(if (isConnected) Color(0xFF34C759) else Color(0xFF8E8E93))
                        )
                        Spacer(modifier = Modifier.width(6.dp))

                        val rssi = connectedDevice?.rssi
                        val signalStatusText = when {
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
                            color = if (isSelfDestructMode) IosSystemRed else if (isConnected) Color(0xFF34C759) else FiSecondaryText,
                            fontSize = 11.sp
                        )
                    }
                }

                // Secret Message Toggle Button
                IconButton(onClick = { isSelfDestructMode = !isSelfDestructMode }) {
                    Icon(
                        imageVector = Icons.Default.LocalFireDepartment,
                        contentDescription = strings.secretModeActive,
                        tint = if (isSelfDestructMode) IosSystemRed else FiSecondaryText
                    )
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

        LaunchedEffect(messages.size) {
            if (messages.isNotEmpty()) {
                listState.animateScrollToItem(messages.size - 1)
            }
        }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (messages.isEmpty()) {
                NoMessagesEmptyState(modifier = Modifier.align(Alignment.Center))
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 8.dp)
                ) {
                    itemsIndexed(
                        items = messages,
                        key = { _, msg -> msg.id },
                        contentType = { _, msg -> msg.type }
                    ) { index, message ->
                        val showDateHeader = index == 0 || formatDateHeader(messages[index - 1].timestamp) != formatDateHeader(message.timestamp)
                        if (showDateHeader) {
                            ChatDateHeaderItem(dateText = formatDateHeader(message.timestamp))
                        }
                        
                        // Mark as seen automatically when rendered if not seen yet
                        if (!message.isSelfDestruct || message.seenTimestamp == null) {
                            LaunchedEffect(message.id) {
                                if (message.isSelfDestruct && message.senderId != userProfile.id) {
                                    viewModel.markAsSeen(message.id)
                                }
                            }
                        }

                        PublicChatMessageItem(
                            message = message,
                            currentUserId = userProfile.id,
                            playingMessageId = playingVoiceNoteId,
                            onPlayVoiceNote = { msgId, base64Audio -> viewModel.playVoiceNote(msgId, base64Audio) },
                            onStopVoiceNote = { viewModel.stopPlayingVoiceNote() },
                            onReply = { msg -> replyingToMessage = msg },
                            onDeleteForMe = { messageId -> viewModel.deleteMessageForMe(messageId) },
                            onDeleteForEveryone = { messageId -> viewModel.deleteMessageForEveryone(messageId) }
                        )
                    }
                }
            }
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
            isCloud = false,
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
            onDiscardVoiceNote = { viewModel.discardVoiceNote() }
        )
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
}
