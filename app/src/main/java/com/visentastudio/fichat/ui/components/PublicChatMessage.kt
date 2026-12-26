package com.visentastudio.fichat.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Reply
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.AltRoute
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.visentastudio.fichat.domain.model.MeshMessage
import com.visentastudio.fichat.domain.model.MessageType
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiChatBubbleOther
import com.visentastudio.fichat.ui.theme.FiChatBubbleSelf
import com.visentastudio.fichat.ui.theme.FiMeshConnected
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiSurfaceVariant
import com.visentastudio.fichat.ui.theme.FiTextOnPrimary
import com.visentastudio.fichat.ui.theme.FiTypography
import com.visentastudio.fichat.ui.theme.IosSystemBlue
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun PublicChatMessageItem(
    message: MeshMessage,
    currentUserId: String,
    modifier: Modifier = Modifier,
    secondaryUserId: String? = null,
    onReply: (MeshMessage) -> Unit = {},
    onDeleteForMe: (String) -> Unit = {},
    onDeleteForEveryone: (String) -> Unit = {},
    onPrivateMessage: (String, String) -> Unit = { _, _ -> },
    playingMessageId: String? = null,
    playbackProgress: Float = 0f,
    playbackPositionMs: Long = 0L,
    playbackDurationMs: Long = 0L,
    onPlayVoiceNote: (String, String) -> Unit = { _, _ -> },
    onStopVoiceNote: () -> Unit = {},
    onSeekVoiceNote: (String, Float) -> Unit = { _, _ -> },
    resolveVoiceNoteDurationMs: (String, String) -> Long = { _, _ -> 0L },
    partnerLastReadTimestamp: Long = 0L,
    readByCount: Int = 0,
    isGroupChat: Boolean = false,
    isE2eeEncrypted: Boolean = false,
    showMeshIndicator: Boolean = false,
    onQuickReact: ((MeshMessage, String) -> Unit)? = null
) {
    val isCurrentUser = (currentUserId.isNotBlank() && message.senderId == currentUserId) ||
        (!secondaryUserId.isNullOrBlank() && message.senderId == secondaryUserId)

    if (message.type == MessageType.SYSTEM) {
        SystemMessageItem(message = message, modifier = modifier)
    } else if (isCurrentUser) {
        CurrentUserMessageItem(
            message = message,
            currentUserId = currentUserId,
            secondaryUserId = secondaryUserId,
            modifier = modifier,
            onReply = onReply,
            onDeleteForMe = onDeleteForMe,
            onDeleteForEveryone = onDeleteForEveryone,
            playingMessageId = playingMessageId,
            playbackProgress = playbackProgress,
            playbackPositionMs = playbackPositionMs,
            playbackDurationMs = playbackDurationMs,
            onPlayVoiceNote = onPlayVoiceNote,
            onStopVoiceNote = onStopVoiceNote,
            onSeekVoiceNote = onSeekVoiceNote,
            resolveVoiceNoteDurationMs = resolveVoiceNoteDurationMs,
            partnerLastReadTimestamp = partnerLastReadTimestamp,
            readByCount = readByCount,
            isGroupChat = isGroupChat,
            isE2eeEncrypted = isE2eeEncrypted,
            showMeshIndicator = showMeshIndicator,
            onQuickReact = onQuickReact
        )
    } else {
        OtherUserMessageItem(
            message = message,
            currentUserId = currentUserId,
            secondaryUserId = secondaryUserId,
            modifier = modifier,
            onReply = onReply,
            onDeleteForMe = onDeleteForMe,
            onPrivateMessage = onPrivateMessage,
            playingMessageId = playingMessageId,
            playbackProgress = playbackProgress,
            playbackPositionMs = playbackPositionMs,
            playbackDurationMs = playbackDurationMs,
            onPlayVoiceNote = onPlayVoiceNote,
            onStopVoiceNote = onStopVoiceNote,
            onSeekVoiceNote = onSeekVoiceNote,
            resolveVoiceNoteDurationMs = resolveVoiceNoteDurationMs,
            isE2eeEncrypted = isE2eeEncrypted,
            showMeshIndicator = showMeshIndicator,
            onQuickReact = onQuickReact
        )
    }
}

@Composable
private fun SystemMessageItem(
    message: MeshMessage,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "── ${message.content} ──",
            style = FiTypography.bodySmall,
            color = FiSecondaryText,
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun OtherUserMessageItem(
    message: MeshMessage,
    currentUserId: String = "",
    secondaryUserId: String? = null,
    modifier: Modifier = Modifier,
    onReply: (MeshMessage) -> Unit,
    onDeleteForMe: (String) -> Unit,
    onPrivateMessage: (String, String) -> Unit = { _, _ -> },
    playingMessageId: String? = null,
    playbackProgress: Float = 0f,
    playbackPositionMs: Long = 0L,
    playbackDurationMs: Long = 0L,
    onPlayVoiceNote: (String, String) -> Unit = { _, _ -> },
    onStopVoiceNote: () -> Unit = {},
    onSeekVoiceNote: (String, Float) -> Unit = { _, _ -> },
    resolveVoiceNoteDurationMs: (String, String) -> Long = { _, _ -> 0L },
    isE2eeEncrypted: Boolean = false,
    showMeshIndicator: Boolean = false,
    onQuickReact: ((MeshMessage, String) -> Unit)? = null
) {
    val context = LocalContext.current
    val commonStrings = com.visentastudio.fichat.ui.localization.LocalCommonUiStrings.current
    val timeFormatted = formatTime(message.timestamp)
    var showContextMenu by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    var countdownSeconds by remember { androidx.compose.runtime.mutableIntStateOf(10) }

    val myReactionEmoji = remember(message.reactions, currentUserId, secondaryUserId) {
        message.reactions[currentUserId]
            ?: secondaryUserId?.takeIf { it.isNotBlank() }?.let { message.reactions[it] }
    }

    if (message.isSelfDestruct) {
        androidx.compose.runtime.LaunchedEffect(message.id) {
            val workRequest = androidx.work.OneTimeWorkRequestBuilder<com.visentastudio.fichat.data.worker.SelfDestructWorker>()
                .setInitialDelay(10, java.util.concurrent.TimeUnit.SECONDS)
                .build()
            androidx.work.WorkManager.getInstance(context).enqueue(workRequest)

            while (countdownSeconds > 0) {
                kotlinx.coroutines.delay(1000)
                countdownSeconds--
            }
            onDeleteForMe(message.id)
        }
    }

    if (showContextMenu) {
        IosMessageContextMenu(
            message = message,
            isCurrentUser = false,
            onDismissRequest = { showContextMenu = false },
            onReply = { onReply(message) },
            onCopy = { copyToClipboard(context, message.content, commonStrings.messageCopied) },
            onPrivateMessage = { onPrivateMessage(message.senderId, message.senderName) },
            onQuickReact = onQuickReact?.let { cb -> { emoji -> cb(message, emoji) } },
            selectedEmoji = myReactionEmoji,
            onDeleteClick = { showDeleteDialog = true }
        )
    }

    if (showDeleteDialog) {
        IosDeleteConfirmationDialog(
            isSender = false,
            onDismissRequest = { showDeleteDialog = false },
            onDeleteForMe = { onDeleteForMe(message.id) }
        )
    }

    SwipeToReplyContainer(
        onSwipeToReply = { onReply(message) },
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp, horizontal = 16.dp),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.Top
        ) {
            UserAvatar(
                name = message.senderName,
                avatarUrl = message.senderPhotoUrl,
                identifier = message.senderId,
                modifier = Modifier.size(32.dp),
                fontSize = 13.sp
            )

            Spacer(modifier = Modifier.width(8.dp))

            Column(
                horizontalAlignment = Alignment.Start
            ) {
            Row(
                modifier = Modifier.widthIn(max = 290.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = message.senderName,
                    style = FiTypography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = FiPrimary
                )
                Spacer(modifier = Modifier.width(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val ts = com.visentastudio.fichat.ui.localization.LocalToolsStrings.current
                    if (showMeshIndicator && !message.isCloud) {
                        Icon(
                            imageVector = Icons.Rounded.Bluetooth,
                            contentDescription = ts.offlineMeshMessageDesc,
                            tint = FiSecondaryText.copy(alpha = 0.7f),
                            modifier = Modifier
                                .size(11.dp)
                                .testTag("message_mesh_indicator")
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                    }
                    if (message.hopCount > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AltRoute,
                                contentDescription = ts.relayedViaHops(message.hopCount),
                                tint = FiSecondaryText,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "${message.hopCount}",
                                style = FiTypography.labelSmall,
                                color = FiSecondaryText,
                                fontSize = 9.5.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    if (message.isSelfDestruct) {
                        Text(
                            text = "🔥 ${countdownSeconds}s",
                            style = FiTypography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFF3B30)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = timeFormatted,
                        style = FiTypography.labelSmall,
                        color = FiSecondaryText
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Box(
                modifier = Modifier
                    .widthIn(max = 290.dp)
                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 18.dp))
                    .background(
                        if (message.isSelfDestruct) Color(0xFFFFE5E5)
                        else if (message.type == MessageType.SOS_BEACON) Color(0xFFFF3B30).copy(alpha = 0.12f)
                        else FiChatBubbleOther
                    )
                    .border(
                        width = if (message.type == MessageType.SOS_BEACON) 1.dp else 0.dp,
                        color = if (message.type == MessageType.SOS_BEACON) Color(0xFFFF3B30).copy(alpha = 0.5f) else Color.Transparent,
                        shape = RoundedCornerShape(topStart = 4.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 18.dp)
                    )
                    .combinedClickable(
                        onClick = { showContextMenu = true },
                        onLongClick = {
                            com.visentastudio.fichat.ui.tools.HapticFeedbackHelper.performTick(context)
                            showContextMenu = true
                        }
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Column {
                    val hasReply = !message.replyToContent.isNullOrBlank() || !message.replyToSenderName.isNullOrBlank()
                    if (hasReply) {
                        QuotedReplyHeader(
                            senderName = message.replyToSenderName ?: "User",
                            content = message.replyToContent ?: "",
                            isCurrentUser = false
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    if (message.type == MessageType.LOCATION || message.type == MessageType.SOS_BEACON) {
                        LocationMessageBubble(message = message, isCurrentUser = false)
                    } else if (message.type == MessageType.AUDIO_VOICE_NOTE) {
                        VoiceNoteMessageBubble(
                            message = message,
                            isCurrentUser = false,
                            playingMessageId = playingMessageId,
                            playbackProgress = playbackProgress,
                            playbackPositionMs = playbackPositionMs,
                            playbackDurationMs = playbackDurationMs,
                            onPlayVoiceNote = onPlayVoiceNote,
                            onStopVoiceNote = onStopVoiceNote,
                            onSeekVoiceNote = onSeekVoiceNote,
                            resolveVoiceNoteDurationMs = resolveVoiceNoteDurationMs
                        )
                    } else if (message.type == MessageType.IMAGE_FILE || isRawBase64Image(message.content)) {
                        ImageMessageBubble(
                            content = message.content,
                            onLongClick = {
                                com.visentastudio.fichat.ui.tools.HapticFeedbackHelper.performTick(context)
                                showContextMenu = true
                            },
                            onDeleteClick = { showDeleteDialog = true }
                        )
                    } else if ((message.type == MessageType.PRIVATE_ENCRYPTED && isRawBase64Cipher(message.content)) ||
                        message.content.trim().startsWith("E2E1:") ||
                        message.content.trim().startsWith("E2E2:")
                    ) {
                        val ts = com.visentastudio.fichat.ui.localization.LocalToolsStrings.current
                        val crypto = remember { com.visentastudio.fichat.data.security.CryptoManager() }
                        val inlineDecrypted = remember(message.content) {
                            runCatching { crypto.decryptMessage(message.content, "") }.getOrNull()
                        }
                        val isStillEncrypted = inlineDecrypted.isNullOrBlank() ||
                            inlineDecrypted.trim().startsWith("E2E1:") ||
                            inlineDecrypted.trim().startsWith("E2E2:") ||
                            isRawBase64Cipher(inlineDecrypted)
                        Text(
                            text = if (isStillEncrypted) ts.encryptedMessageLabel else inlineDecrypted,
                            style = FiTypography.bodyLarge,
                            color = if (isStillEncrypted) FiSecondaryText else FiPrimary
                        )
                    } else {
                        Text(
                            text = message.content,
                            style = FiTypography.bodyLarge,
                            color = FiPrimary
                        )
                    }
                }
            }
            if (message.reactions.isNotEmpty()) {
                MessageReactionsRow(
                    reactions = message.reactions,
                    myReactionEmoji = myReactionEmoji,
                    alignEnd = false,
                    onToggleReaction = onQuickReact?.let { cb -> { emoji -> cb(message, emoji) } }
                )
            }
        }
    }
}
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CurrentUserMessageItem(
    message: MeshMessage,
    currentUserId: String,
    secondaryUserId: String? = null,
    modifier: Modifier = Modifier,
    onReply: (MeshMessage) -> Unit,
    onDeleteForMe: (String) -> Unit,
    onDeleteForEveryone: (String) -> Unit,
    playingMessageId: String? = null,
    playbackProgress: Float = 0f,
    playbackPositionMs: Long = 0L,
    playbackDurationMs: Long = 0L,
    onPlayVoiceNote: (String, String) -> Unit = { _, _ -> },
    onStopVoiceNote: () -> Unit = {},
    onSeekVoiceNote: (String, Float) -> Unit = { _, _ -> },
    resolveVoiceNoteDurationMs: (String, String) -> Long = { _, _ -> 0L },
    partnerLastReadTimestamp: Long = 0L,
    readByCount: Int = 0,
    isGroupChat: Boolean = false,
    isE2eeEncrypted: Boolean = false,
    showMeshIndicator: Boolean = false,
    onQuickReact: ((MeshMessage, String) -> Unit)? = null
) {
    val context = LocalContext.current
    val commonStrings = com.visentastudio.fichat.ui.localization.LocalCommonUiStrings.current
    val timeFormatted = formatTime(message.timestamp)
    var showContextMenu by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    var countdownSeconds by remember { androidx.compose.runtime.mutableIntStateOf(10) }

    val myReactionEmoji = remember(message.reactions, currentUserId, secondaryUserId) {
        message.reactions[currentUserId]
            ?: secondaryUserId?.takeIf { it.isNotBlank() }?.let { message.reactions[it] }
    }

    if (message.isSelfDestruct) {
        androidx.compose.runtime.LaunchedEffect(message.id) {
            val workRequest = androidx.work.OneTimeWorkRequestBuilder<com.visentastudio.fichat.data.worker.SelfDestructWorker>()
                .setInitialDelay(10, java.util.concurrent.TimeUnit.SECONDS)
                .build()
            androidx.work.WorkManager.getInstance(context).enqueue(workRequest)

            while (countdownSeconds > 0) {
                kotlinx.coroutines.delay(1000)
                countdownSeconds--
            }
            onDeleteForMe(message.id)
        }
    }

    if (showContextMenu) {
        IosMessageContextMenu(
            message = message,
            isCurrentUser = true,
            onDismissRequest = { showContextMenu = false },
            onReply = { onReply(message) },
            onCopy = { copyToClipboard(context, message.content, commonStrings.messageCopied) },
            onPrivateMessage = {},
            onQuickReact = onQuickReact?.let { cb -> { emoji -> cb(message, emoji) } },
            selectedEmoji = myReactionEmoji,
            onDeleteClick = { showDeleteDialog = true }
        )
    }

    if (showDeleteDialog) {
        IosDeleteConfirmationDialog(
            isSender = true,
            onDismissRequest = { showDeleteDialog = false },
            onDeleteForMe = { onDeleteForMe(message.id) },
            onDeleteForEveryone = { onDeleteForEveryone(message.id) }
        )
    }

    SwipeToReplyContainer(
        onSwipeToReply = { onReply(message) },
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.End
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (message.hopCount > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AltRoute,
                            contentDescription = "Relayed via ${message.hopCount} hop(s)",
                            tint = FiSecondaryText,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = "${message.hopCount}",
                            style = FiTypography.labelSmall,
                            color = FiSecondaryText,
                            fontSize = 9.5.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
                if (message.isSelfDestruct) {
                    Text(
                        text = "🔥 ${countdownSeconds}s",
                        style = FiTypography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFF3B30)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                val ts = com.visentastudio.fichat.ui.localization.LocalToolsStrings.current
                Text(
                    text = ts.youLabel,
                    style = FiTypography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = FiSecondaryText
                )
                Spacer(modifier = Modifier.width(6.dp))
                if (showMeshIndicator && !message.isCloud) {
                    Icon(
                        imageVector = Icons.Rounded.Bluetooth,
                        contentDescription = ts.offlineMeshMessageDesc,
                        tint = FiSecondaryText.copy(alpha = 0.7f),
                        modifier = Modifier
                            .size(11.dp)
                            .testTag("message_mesh_indicator")
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                }
                Text(
                    text = timeFormatted,
                    style = FiTypography.labelSmall,
                    color = FiSecondaryText
                )
                Spacer(modifier = Modifier.width(4.dp))
                val isSeen = message.seenTimestamp != null ||
                    (partnerLastReadTimestamp > 0L && message.timestamp <= partnerLastReadTimestamp) ||
                    readByCount > 0
                val isDelivered = message.isCloud
                val receiptTint by androidx.compose.animation.animateColorAsState(
                    targetValue = if (isSeen) IosSystemBlue else FiSecondaryText,
                    animationSpec = androidx.compose.animation.core.tween(durationMillis = 220),
                    label = "read_receipt_tint"
                )
                val receiptDescription = when {
                    isGroupChat && readByCount > 0 -> "Read by $readByCount"
                    isSeen -> "Seen"
                    isDelivered -> "Delivered"
                    else -> "Sent"
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = if (isSeen || isDelivered) Icons.Default.DoneAll else Icons.Default.Check,
                        contentDescription = receiptDescription,
                        tint = receiptTint,
                        modifier = Modifier.size(if (isSeen || isDelivered) 15.dp else 13.dp)
                    )
                    if (isGroupChat && readByCount > 0) {
                        Text(
                            text = "$readByCount",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = IosSystemBlue
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Box(
                modifier = Modifier
                    .widthIn(max = 290.dp)
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 4.dp, bottomEnd = 18.dp, bottomStart = 18.dp))
                    .background(
                        if (message.isSelfDestruct) Color(0xFFFF3B30)
                        else if (message.type == MessageType.SOS_BEACON) Color(0xFFFF3B30).copy(alpha = 0.20f)
                        else FiChatBubbleSelf
                    )
                    .border(
                        width = if (message.type == MessageType.SOS_BEACON) 1.dp else 0.dp,
                        color = if (message.type == MessageType.SOS_BEACON) Color(0xFFFF3B30) else Color.Transparent,
                        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 4.dp, bottomEnd = 18.dp, bottomStart = 18.dp)
                    )
                    .combinedClickable(
                        onClick = { showContextMenu = true },
                        onLongClick = {
                            com.visentastudio.fichat.ui.tools.HapticFeedbackHelper.performTick(context)
                            showContextMenu = true
                        }
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Column {
                    val hasReply = !message.replyToContent.isNullOrBlank() || !message.replyToSenderName.isNullOrBlank()
                    if (hasReply) {
                        QuotedReplyHeader(
                            senderName = message.replyToSenderName ?: "User",
                            content = message.replyToContent ?: "",
                            isCurrentUser = true
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    if (message.type == MessageType.LOCATION || message.type == MessageType.SOS_BEACON) {
                        LocationMessageBubble(message = message, isCurrentUser = true)
                    } else if (message.type == MessageType.AUDIO_VOICE_NOTE) {
                        VoiceNoteMessageBubble(
                            message = message,
                            isCurrentUser = true,
                            playingMessageId = playingMessageId,
                            playbackProgress = playbackProgress,
                            playbackPositionMs = playbackPositionMs,
                            playbackDurationMs = playbackDurationMs,
                            onPlayVoiceNote = onPlayVoiceNote,
                            onStopVoiceNote = onStopVoiceNote,
                            onSeekVoiceNote = onSeekVoiceNote,
                            resolveVoiceNoteDurationMs = resolveVoiceNoteDurationMs
                        )
                    } else if (message.type == MessageType.IMAGE_FILE || isRawBase64Image(message.content)) {
                        ImageMessageBubble(
                            content = message.content,
                            onLongClick = {
                                com.visentastudio.fichat.ui.tools.HapticFeedbackHelper.performTick(context)
                                showContextMenu = true
                            },
                            onDeleteClick = { showDeleteDialog = true }
                        )
                    } else if ((message.type == MessageType.PRIVATE_ENCRYPTED && isRawBase64Cipher(message.content)) ||
                        message.content.trim().startsWith("E2E1:") ||
                        message.content.trim().startsWith("E2E2:")
                    ) {
                        val ts = com.visentastudio.fichat.ui.localization.LocalToolsStrings.current
                        val crypto = remember { com.visentastudio.fichat.data.security.CryptoManager() }
                        val inlineDecrypted = remember(message.content) {
                            runCatching { crypto.decryptMessage(message.content, "") }.getOrNull()
                        }
                        val isStillEncrypted = inlineDecrypted.isNullOrBlank() ||
                            inlineDecrypted.trim().startsWith("E2E1:") ||
                            inlineDecrypted.trim().startsWith("E2E2:") ||
                            isRawBase64Cipher(inlineDecrypted)
                        Text(
                            text = if (isStillEncrypted) ts.encryptedMessageLabel else inlineDecrypted,
                            style = FiTypography.bodyLarge,
                            color = if (isStillEncrypted) FiTextOnPrimary.copy(alpha = 0.78f) else FiTextOnPrimary
                        )
                    } else {
                        Text(
                            text = message.content,
                            style = FiTypography.bodyLarge,
                            color = FiTextOnPrimary
                        )
                    }
                }
            }
            if (message.reactions.isNotEmpty()) {
                MessageReactionsRow(
                    reactions = message.reactions,
                    myReactionEmoji = myReactionEmoji,
                    alignEnd = true,
                    onToggleReaction = onQuickReact?.let { cb -> { emoji -> cb(message, emoji) } }
                )
            }
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun MessageReactionsRow(
    reactions: Map<String, String>,
    myReactionEmoji: String?,
    alignEnd: Boolean,
    onToggleReaction: ((String) -> Unit)?
) {
    val context = LocalContext.current
    val grouped = remember(reactions) {
        reactions.values
            .filter { it.isNotBlank() }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
    }
    if (grouped.isEmpty()) return

    androidx.compose.foundation.layout.FlowRow(
        modifier = Modifier
            .widthIn(max = 250.dp)
            .padding(top = 4.dp)
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            ),
        horizontalArrangement = if (alignEnd) Arrangement.spacedBy(4.dp, Alignment.End) else Arrangement.spacedBy(4.dp, Alignment.Start),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        grouped.forEach { (emoji, count) ->
            androidx.compose.runtime.key(emoji) {
                val isMine = myReactionEmoji == emoji
                val pillShape = RoundedCornerShape(14.dp)
                val popScale = remember { Animatable(0.72f) }
                LaunchedEffect(Unit) {
                    popScale.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                }
                val bgColor by animateColorAsState(
                    targetValue = if (isMine) IosSystemBlue.copy(alpha = 0.14f) else FiSurface,
                    animationSpec = tween(180),
                    label = "reactionBg"
                )
                val strokeColor by animateColorAsState(
                    targetValue = if (isMine) IosSystemBlue.copy(alpha = 0.55f) else FiBorder,
                    animationSpec = tween(180),
                    label = "reactionBorder"
                )
                val countColor by animateColorAsState(
                    targetValue = if (isMine) IosSystemBlue else FiSecondaryText,
                    animationSpec = tween(180),
                    label = "reactionCountColor"
                )
                Surface(
                    shape = pillShape,
                    color = bgColor,
                    border = androidx.compose.foundation.BorderStroke(
                        width = if (isMine) 1.dp else 0.6.dp,
                        color = strokeColor
                    ),
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = popScale.value
                            scaleY = popScale.value
                        }
                        .clip(pillShape)
                        .bounceClick(
                            scaleDown = 0.88f,
                            enableHaptics = true,
                            showRipple = true,
                            enabled = onToggleReaction != null
                        ) {
                            onToggleReaction?.invoke(emoji)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = emoji,
                            fontSize = 14.sp
                        )
                        if (count > 1) {
                            AnimatedStatusText(
                                text = count.toString(),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = countColor
                            )
                        }
                    }
                }
            }
        }
    }
}


@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ImageMessageBubble(
    content: String,
    modifier: Modifier = Modifier,
    onLongClick: () -> Unit = {},
    onDeleteClick: (() -> Unit)? = null
) {
    val ts = com.visentastudio.fichat.ui.localization.LocalToolsStrings.current
    var showFullScreenViewer by remember { mutableStateOf(false) }

    val isPreviewImage = remember(content) { content.startsWith("PREVIEW:") }
    val isFileAttachment = remember(content) { content.startsWith("FILE:") }
    val fileName = remember(content) {
        if (isFileAttachment) content.removePrefix("FILE:").substringBefore(":").ifBlank { "file" } else ""
    }
    val isGzipFile = remember(content) {
        isFileAttachment && content.removePrefix("FILE:").substringAfter(":", "").startsWith("GZIP:")
    }

    val bitmap = remember(content) {
        try {
            if (content.startsWith("http://") || content.startsWith("https://") || content.startsWith("content://") || content.startsWith("file://")) {
                null
            } else {
                val (cleanBase64, decompressGzip) = when {
                    content.startsWith("PREVIEW:") -> {
                        content.removePrefix("PREVIEW:") to false
                    }
                    content.startsWith("FILE:") -> {
                        val afterPrefix = content.removePrefix("FILE:")
                        val payload = afterPrefix.substringAfter(":", "")
                        if (payload.startsWith("GZIP:")) {
                            payload.removePrefix("GZIP:") to true
                        } else {
                            payload to false
                        }
                    }
                    content.contains(",") -> content.substringAfter(",") to false
                    else -> content to false
                }
                val rawBytes = android.util.Base64.decode(cleanBase64.trim(), android.util.Base64.DEFAULT)
                val decodedBytes = if (decompressGzip) {
                    java.util.zip.GZIPInputStream(java.io.ByteArrayInputStream(rawBytes)).use { it.readBytes() }
                } else {
                    rawBytes
                }
                android.graphics.BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
            }
        } catch (_: Throwable) {
            null
        }
    }

    val context = LocalContext.current
    val socialExtra = com.visentastudio.fichat.ui.localization.LocalSocialExtraStrings.current
    val saveImageAction: () -> Unit = {
        val savedName = if (isFileAttachment) {
            com.visentastudio.fichat.ui.tools.AttachmentOpener.saveAttachmentToDownloads(context, content)
        } else if (bitmap != null) {
            com.visentastudio.fichat.ui.tools.AttachmentOpener.saveBitmapToGallery(context, bitmap)
        } else {
            null
        }
        val msg = if (savedName != null) socialExtra.fileSavedToast(savedName) else socialExtra.fileOpenErrorToast
        android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
    }

    if (showFullScreenViewer && bitmap != null && !isPreviewImage) {
        IosFullScreenImageViewer(
            bitmap = bitmap,
            onDismissRequest = { showFullScreenViewer = false },
            onSaveClick = saveImageAction,
            onDeleteClick = onDeleteClick?.let { callback ->
                {
                    showFullScreenViewer = false
                    callback()
                }
            }
        )
    }

    if (bitmap != null) {
        val blurRadius by androidx.compose.animation.core.animateDpAsState(
            targetValue = if (isPreviewImage) 12.dp else 0.dp,
            animationSpec = androidx.compose.animation.core.tween(durationMillis = 320),
            label = "image_preview_blur"
        )
        Box(
            modifier = modifier
                .fillMaxWidth()
                .heightIn(max = 240.dp)
                .clip(RoundedCornerShape(12.dp))
                .combinedClickable(
                    onClick = { if (!isPreviewImage) showFullScreenViewer = true },
                    onLongClick = onLongClick
                ),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.foundation.Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = if (isPreviewImage) ts.loadingPhoto else ts.chatImageDesc,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 240.dp)
                    .then(
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S && blurRadius > 0.dp) {
                            Modifier.blur(blurRadius)
                        } else {
                            Modifier
                        }
                    )
            )
            if (!isPreviewImage) {
                IconButton(
                    onClick = saveImageAction,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .testTag("bubble_download_photo_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.58f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Rounded.Download,
                            contentDescription = socialExtra.saveFile,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = isPreviewImage,
                enter = androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.fadeOut(
                    animationSpec = androidx.compose.animation.core.tween(durationMillis = 260)
                )
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    androidx.compose.material3.CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = ts.loadingPhoto,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White
                    )
                }
            }
        }
    } else if (content.startsWith("http://") || content.startsWith("https://") || content.startsWith("content://") || content.startsWith("file://")) {
        coil.compose.AsyncImage(
            model = content,
            contentDescription = ts.chatImageDesc,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .fillMaxWidth()
                .heightIn(max = 240.dp)
                .clip(RoundedCornerShape(12.dp))
                .combinedClickable(
                    onClick = onLongClick,
                    onLongClick = onLongClick
                )
        )
    } else if (isFileAttachment) {
        val context = LocalContext.current
        val socialExtra = com.visentastudio.fichat.ui.localization.LocalSocialExtraStrings.current
        var showFileMenu by remember { mutableStateOf(false) }

        Box {
            Row(
                modifier = modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.08f))
                    .clickable { showFileMenu = true }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "📎 $fileName",
                    style = FiTypography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isGzipFile) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(IosSystemBlue.copy(alpha = 0.16f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "ZIP",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = IosSystemBlue
                        )
                    }
                }
            }

            androidx.compose.material3.DropdownMenu(
                expanded = showFileMenu,
                onDismissRequest = { showFileMenu = false }
            ) {
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text(socialExtra.openFile) },
                    onClick = {
                        showFileMenu = false
                        val opened = com.visentastudio.fichat.ui.tools.AttachmentOpener.openAttachment(context, content)
                        if (!opened) {
                            android.widget.Toast.makeText(context, socialExtra.fileOpenErrorToast, android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }
                )
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text(socialExtra.saveFile) },
                    onClick = {
                        showFileMenu = false
                        val savedName = com.visentastudio.fichat.ui.tools.AttachmentOpener.saveAttachmentToDownloads(context, content)
                        val msg = if (savedName != null) socialExtra.fileSavedToast(savedName) else socialExtra.fileOpenErrorToast
                        android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
    } else {
        Text(
            text = com.visentastudio.fichat.ui.localization.LocalToolsStrings.current.photoLabel,
            style = FiTypography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun IosFullScreenImageViewer(
    bitmap: android.graphics.Bitmap,
    onDismissRequest: () -> Unit,
    onSaveClick: (() -> Unit)? = null,
    onDeleteClick: (() -> Unit)? = null
) {
    val tsViewer = com.visentastudio.fichat.ui.localization.LocalToolsStrings.current
    val socialExtra = com.visentastudio.fichat.ui.localization.LocalSocialExtraStrings.current
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismissRequest,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.95f))
                .clickable { onDismissRequest() },
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.foundation.Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = tsViewer.fullScreenPhoto,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            )

            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 36.dp, end = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onSaveClick != null) {
                    IconButton(
                        onClick = onSaveClick,
                        modifier = Modifier.testTag("fullscreen_download_photo_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = androidx.compose.material.icons.Icons.Rounded.Download,
                                contentDescription = socialExtra.saveFile,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                if (onDeleteClick != null) {
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier.testTag("fullscreen_delete_photo_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = tsViewer.deletePhoto,
                                tint = Color(0xFFFF453A),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onDismissRequest,
                    modifier = Modifier.testTag("fullscreen_close_photo_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = tsViewer.close,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SwipeToReplyContainer(
    onSwipeToReply: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }
    var hapticTriggered by remember { mutableStateOf(false) }

    val triggerThresholdPx = with(density) { 56.dp.toPx() }
    val maxDragPx = with(density) { 90.dp.toPx() }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.CenterStart
    ) {
        // Icon Indicator behind content (Left side)
        val progress = (offsetX.value / triggerThresholdPx).coerceIn(0f, 1f)
        val isTriggered = offsetX.value >= triggerThresholdPx
        val popScale by animateFloatAsState(
            targetValue = if (isTriggered) 1.15f else 0.55f + (progress * 0.45f),
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            ),
            label = "swipeReplyPopScale"
        )

        if (progress > 0f) {
            Box(
                modifier = Modifier
                    .padding(start = 16.dp)
                    .size(36.dp)
                    .graphicsLayer {
                        scaleX = popScale
                        scaleY = popScale
                        alpha = progress
                    }
                    .clip(CircleShape)
                    .background(if (isTriggered) IosSystemBlue else FiSurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Reply,
                    contentDescription = com.visentastudio.fichat.ui.localization.LocalToolsStrings.current.replyDesc,
                    tint = if (isTriggered) Color.White else FiPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Draggable Content
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (offsetX.value >= triggerThresholdPx) {
                                onSwipeToReply()
                            }
                            hapticTriggered = false
                            scope.launch {
                                offsetX.animateTo(
                                    0f,
                                    spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                        },
                        onDragCancel = {
                            hapticTriggered = false
                            scope.launch {
                                offsetX.animateTo(
                                    0f,
                                    spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            if ((dragAmount > 0) || (offsetX.value > 0)) {
                                change.consume()
                                val newOffset = (offsetX.value + dragAmount).coerceIn(0f, maxDragPx)
                                if (newOffset >= triggerThresholdPx && !hapticTriggered) {
                                    hapticTriggered = true
                                    com.visentastudio.fichat.ui.tools.HapticFeedbackHelper.performTick(context)
                                } else if (newOffset < triggerThresholdPx * 0.85f) {
                                    hapticTriggered = false
                                }
                                scope.launch {
                                    offsetX.snapTo(newOffset)
                                }
                            }
                        }
                    )
                }
        ) {
            content()
        }
    }
}

@Composable
private fun QuotedReplyHeader(
    senderName: String,
    content: String,
    isCurrentUser: Boolean
) {
    Row(
        modifier = Modifier
            .widthIn(max = 220.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(
                if (isCurrentUser) FiSurface.copy(alpha = 0.25f) else FiBorder.copy(alpha = 0.4f)
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(20.dp)
                .background(if (isCurrentUser) FiTextOnPrimary else FiPrimary)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Column(
            modifier = Modifier.weight(1f, fill = false)
        ) {
            Text(
                text = senderName,
                style = FiTypography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (isCurrentUser) FiTextOnPrimary else FiPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val ts = com.visentastudio.fichat.ui.localization.LocalToolsStrings.current
            val safeReplyText = remember(content, ts.encryptedMessageLabel) {
                val trimmed = content.trim()
                if (trimmed.startsWith("E2E1:") || trimmed.startsWith("E2E2:")) {
                    val decrypted = runCatching {
                        com.visentastudio.fichat.data.security.CryptoManager().decryptMessage(trimmed, "")
                    }.getOrNull()
                    if (decrypted.isNullOrBlank() ||
                        decrypted.trim().startsWith("E2E1:") ||
                        decrypted.trim().startsWith("E2E2:")
                    ) {
                        ts.encryptedMessageLabel
                    } else {
                        decrypted
                    }
                } else {
                    content
                }
            }
            Text(
                text = safeReplyText,
                style = FiTypography.bodySmall,
                color = if (isCurrentUser) FiTextOnPrimary.copy(alpha = 0.85f) else FiSecondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun copyToClipboard(
    context: Context,
    text: String,
    copiedMessage: String = com.visentastudio.fichat.ui.localization.commonUiStringsFor(com.visentastudio.fichat.ui.localization.LanguageManager.SYSTEM_CODE).messageCopied
) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText("FiChat Message", text)
    clipboard.setPrimaryClip(clip)
    Toast.makeText(context, copiedMessage, Toast.LENGTH_SHORT).show()
}

private fun formatTime(timestamp: Long): String {
    val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

internal fun formatVoiceDuration(durationMs: Long): String {
    val totalSec = (durationMs.coerceAtLeast(0L) / 1000L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

@Composable
private fun VoiceNoteMessageBubble(
    message: MeshMessage,
    isCurrentUser: Boolean,
    playingMessageId: String?,
    playbackProgress: Float,
    playbackPositionMs: Long,
    playbackDurationMs: Long,
    onPlayVoiceNote: (String, String) -> Unit,
    onStopVoiceNote: () -> Unit,
    onSeekVoiceNote: (String, Float) -> Unit,
    resolveVoiceNoteDurationMs: (String, String) -> Long,
    modifier: Modifier = Modifier
) {
    val isPlaying = playingMessageId == message.id
    val contentColor = if (isCurrentUser) Color.White else FiPrimary
    val mutedColor = if (isCurrentUser) Color.White.copy(alpha = 0.65f) else FiSecondaryText
    val activeBarColor = if (isCurrentUser) Color.White else IosSystemBlue
    val inactiveBarColor = if (isCurrentUser) Color.White.copy(alpha = 0.30f) else FiPrimary.copy(alpha = 0.18f)
    val iconColor = if (isCurrentUser) Color.White else IosSystemBlue
    val tsVoice = com.visentastudio.fichat.ui.localization.LocalToolsStrings.current

    val cachedDurationMs by androidx.compose.runtime.produceState(
        initialValue = 0L,
        key1 = message.id,
        key2 = message.content.length
    ) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            resolveVoiceNoteDurationMs(message.id, message.content)
        }
    }

    val effectiveDurationMs = when {
        isPlaying && playbackDurationMs > 0L -> playbackDurationMs
        cachedDurationMs > 0L -> cachedDurationMs
        else -> 0L
    }
    val progress = if (isPlaying) playbackProgress.coerceIn(0f, 1f) else 0f

    val bars = remember(message.id) {
        val rng = java.util.Random(message.id.hashCode().toLong())
        List(24) { 0.25f + rng.nextFloat() * 0.75f }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isCurrentUser) Color.White.copy(alpha = 0.14f) else FiPrimary.copy(alpha = 0.06f))
            .padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = {
                if (isPlaying) {
                    onStopVoiceNote()
                } else {
                    onPlayVoiceNote(message.id, message.content)
                }
            },
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("voice_note_play_button_${message.id}")
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (isCurrentUser) Color.White.copy(alpha = 0.24f) else IosSystemBlue.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) tsVoice.stopVoiceNoteDesc else tsVoice.playVoiceNoteDesc,
                    tint = iconColor,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .pointerInput(message.id, isPlaying) {
                        detectTapGestures(
                            onTap = { offset ->
                                if (size.width > 0) {
                                    val fraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    if (isPlaying) {
                                        onSeekVoiceNote(message.id, fraction)
                                    } else {
                                        onPlayVoiceNote(message.id, message.content)
                                    }
                                }
                            }
                        )
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                bars.forEachIndexed { index, amp ->
                    val threshold = (index + 1).toFloat() / bars.size.toFloat()
                    val played = isPlaying && threshold <= progress + 0.02f
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height((5f + 19f * amp).dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (played) activeBarColor else inactiveBarColor)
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
                    text = if (isPlaying) tsVoice.playingVoiceNoteLabel else tsVoice.voiceNoteLabel,
                    style = FiTypography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    color = contentColor,
                    maxLines = 1
                )
                Text(
                    text = when {
                        isPlaying && effectiveDurationMs > 0L ->
                            "${formatVoiceDuration(playbackPositionMs)} / ${formatVoiceDuration(effectiveDurationMs)}"
                        effectiveDurationMs > 0L -> formatVoiceDuration(effectiveDurationMs)
                        else -> "0:00"
                    },
                    style = FiTypography.labelSmall,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = mutedColor
                )
            }
        }
    }
}

@Composable
fun ChatDateHeaderItem(dateText: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = FiSurfaceVariant.copy(alpha = 0.92f),
            modifier = Modifier.shadow(1.dp, RoundedCornerShape(12.dp))
        ) {
            Text(
                text = dateText,
                style = FiTypography.labelSmall,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                color = FiSecondaryText,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }
}

fun formatDateHeader(timestamp: Long): String {
    val messageCalendar = java.util.Calendar.getInstance().apply { timeInMillis = timestamp }
    val todayCalendar = java.util.Calendar.getInstance()
    
    val isToday = messageCalendar.get(java.util.Calendar.YEAR) == todayCalendar.get(java.util.Calendar.YEAR) &&
            messageCalendar.get(java.util.Calendar.DAY_OF_YEAR) == todayCalendar.get(java.util.Calendar.DAY_OF_YEAR)
            
    if (isToday) return "Hari Ini"
    
    val yesterdayCalendar = java.util.Calendar.getInstance().apply { add(java.util.Calendar.DAY_OF_YEAR, -1) }
    val isYesterday = messageCalendar.get(java.util.Calendar.YEAR) == yesterdayCalendar.get(java.util.Calendar.YEAR) &&
            messageCalendar.get(java.util.Calendar.DAY_OF_YEAR) == yesterdayCalendar.get(java.util.Calendar.DAY_OF_YEAR)
            
    if (isYesterday) return "Kemarin"
    
    val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

private fun isRawBase64Image(content: String): Boolean {
    val trimmed = content.trim()
    if (trimmed.length < 50) return false
    return trimmed.startsWith("/9j/") ||
           trimmed.startsWith("iVBORw") ||
           trimmed.startsWith("AAAA") ||
           trimmed.startsWith("data:image/") ||
           (trimmed.length > 150 && !trimmed.contains(" ") && trimmed.all { it.isLetterOrDigit() || it == '+' || it == '/' || it == '=' })
}

private fun isRawBase64Cipher(text: String): Boolean {
    val trimmed = text.trim()
    if (trimmed.startsWith("E2E1:") || trimmed.startsWith("E2E2:")) return true
    if (trimmed.length < 30) return false
    if (trimmed.startsWith("AAAA") || trimmed.startsWith("eyJ") || trimmed.startsWith("MII")) return true
    val noSpace = !trimmed.contains(" ")
    return noSpace && trimmed.all { it.isLetterOrDigit() || it == '+' || it == '/' || it == '=' }
}
