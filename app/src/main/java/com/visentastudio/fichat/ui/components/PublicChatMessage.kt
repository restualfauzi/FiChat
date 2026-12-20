package com.visentastudio.fichat.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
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
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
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
    onReply: (MeshMessage) -> Unit = {},
    onDeleteForMe: (String) -> Unit = {},
    onDeleteForEveryone: (String) -> Unit = {},
    onPrivateMessage: (String, String) -> Unit = { _, _ -> },
    playingMessageId: String? = null,
    onPlayVoiceNote: (String, String) -> Unit = { _, _ -> },
    onStopVoiceNote: () -> Unit = {}
) {
    val isCurrentUser = message.senderId == currentUserId

    if (message.type == MessageType.SYSTEM) {
        SystemMessageItem(message = message, modifier = modifier)
    } else if (isCurrentUser) {
        CurrentUserMessageItem(
            message = message,
            currentUserId = currentUserId,
            modifier = modifier,
            onReply = onReply,
            onDeleteForMe = onDeleteForMe,
            onDeleteForEveryone = onDeleteForEveryone,
            playingMessageId = playingMessageId,
            onPlayVoiceNote = onPlayVoiceNote,
            onStopVoiceNote = onStopVoiceNote
        )
    } else {
        OtherUserMessageItem(
            message = message,
            modifier = modifier,
            onReply = onReply,
            onDeleteForMe = onDeleteForMe,
            onPrivateMessage = onPrivateMessage,
            playingMessageId = playingMessageId,
            onPlayVoiceNote = onPlayVoiceNote,
            onStopVoiceNote = onStopVoiceNote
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
    modifier: Modifier = Modifier,
    onReply: (MeshMessage) -> Unit,
    onDeleteForMe: (String) -> Unit,
    onPrivateMessage: (String, String) -> Unit = { _, _ -> },
    playingMessageId: String? = null,
    onPlayVoiceNote: (String, String) -> Unit = { _, _ -> },
    onStopVoiceNote: () -> Unit = {}
) {
    val context = LocalContext.current
    val timeFormatted = formatTime(message.timestamp)
    var showContextMenu by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    var countdownSeconds by remember { androidx.compose.runtime.mutableIntStateOf(10) }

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
            onCopy = { copyToClipboard(context, message.content) },
            onPrivateMessage = { onPrivateMessage(message.senderId, message.senderName) },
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
                modifier = Modifier.widthIn(max = 250.dp),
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
                    if (message.hopCount > 0) {
                        Text(
                            text = "🔄",
                            style = FiTypography.labelSmall,
                            color = FiSecondaryText
                        )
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
                    .widthIn(max = 250.dp)
                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 16.dp))
                    .background(
                        if (message.isSelfDestruct) Color(0xFFFFE5E5)
                        else if (message.type == MessageType.SOS_BEACON) Color(0xFFFF3B30).copy(alpha = 0.12f)
                        else FiChatBubbleOther
                    )
                    .border(
                        width = if (message.type == MessageType.SOS_BEACON) 1.dp else 0.dp,
                        color = if (message.type == MessageType.SOS_BEACON) Color(0xFFFF3B30).copy(alpha = 0.5f) else Color.Transparent,
                        shape = RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 16.dp)
                    )
                    .combinedClickable(
                        onClick = { showContextMenu = true },
                        onLongClick = { showContextMenu = true }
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
                            onPlayVoiceNote = onPlayVoiceNote,
                            onStopVoiceNote = onStopVoiceNote
                        )
                    } else if (message.type == MessageType.IMAGE_FILE || isRawBase64Image(message.content)) {
                        ImageMessageBubble(content = message.content)
                    } else if (message.type == MessageType.PRIVATE_ENCRYPTED && isRawBase64Cipher(message.content)) {
                        Text(
                            text = "🔒 Encrypted Message",
                            style = FiTypography.bodyLarge,
                            color = FiPrimary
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
        }
    }
}
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CurrentUserMessageItem(
    message: MeshMessage,
    currentUserId: String,
    modifier: Modifier = Modifier,
    onReply: (MeshMessage) -> Unit,
    onDeleteForMe: (String) -> Unit,
    onDeleteForEveryone: (String) -> Unit,
    playingMessageId: String? = null,
    onPlayVoiceNote: (String, String) -> Unit = { _, _ -> },
    onStopVoiceNote: () -> Unit = {}
) {
    val context = LocalContext.current
    val timeFormatted = formatTime(message.timestamp)
    var showContextMenu by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    var countdownSeconds by remember { androidx.compose.runtime.mutableIntStateOf(10) }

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
            onCopy = { copyToClipboard(context, message.content) },
            onPrivateMessage = { Toast.makeText(context, "Private Message (Coming Soon)", Toast.LENGTH_SHORT).show() },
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
                    Text(
                        text = "🔄",
                        style = FiTypography.labelSmall,
                        color = FiSecondaryText
                    )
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
                    text = "You",
                    style = FiTypography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = FiSecondaryText
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = timeFormatted,
                    style = FiTypography.labelSmall,
                    color = FiSecondaryText
                )
                Spacer(modifier = Modifier.width(4.dp))
                val isSeen = message.seenTimestamp != null
                if (isSeen) {
                    Icon(
                        imageVector = Icons.Default.DoneAll,
                        contentDescription = "Seen",
                        tint = IosSystemBlue,
                        modifier = Modifier.size(13.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Delivered",
                        tint = FiSecondaryText,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Box(
                modifier = Modifier
                    .widthIn(max = 250.dp)
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 4.dp, bottomEnd = 16.dp, bottomStart = 16.dp))
                    .background(
                        if (message.isSelfDestruct) Color(0xFFFF3B30)
                        else if (message.type == MessageType.SOS_BEACON) Color(0xFFFF3B30).copy(alpha = 0.20f)
                        else FiChatBubbleSelf
                    )
                    .border(
                        width = if (message.type == MessageType.SOS_BEACON) 1.dp else 0.dp,
                        color = if (message.type == MessageType.SOS_BEACON) Color(0xFFFF3B30) else Color.Transparent,
                        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 4.dp, bottomEnd = 16.dp, bottomStart = 16.dp)
                    )
                    .combinedClickable(
                        onClick = { showContextMenu = true },
                        onLongClick = { showContextMenu = true }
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
                            onPlayVoiceNote = onPlayVoiceNote,
                            onStopVoiceNote = onStopVoiceNote
                        )
                    } else if (message.type == MessageType.IMAGE_FILE || isRawBase64Image(message.content)) {
                        ImageMessageBubble(content = message.content)
                    } else if (message.type == MessageType.PRIVATE_ENCRYPTED && isRawBase64Cipher(message.content)) {
                        Text(
                            text = "🔒 Encrypted Message",
                            style = FiTypography.bodyLarge,
                            color = FiTextOnPrimary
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
        }
    }
}

@Composable
private fun LocationMessageBubble(
    message: MeshMessage,
    isCurrentUser: Boolean,
    modifier: Modifier = Modifier
) {
    val lat = message.latitude ?: message.content.split("|").find { it.startsWith("LAT:") }?.removePrefix("LAT:")?.toDoubleOrNull() ?: 0.0
    val lon = message.longitude ?: message.content.split("|").find { it.startsWith("LON:") }?.removePrefix("LON:")?.toDoubleOrNull() ?: 0.0
    val batt = message.content.split("|").find { it.startsWith("BATTERY:") }?.removePrefix("BATTERY:")
    
    val isSos = message.type == MessageType.SOS_BEACON
    val title = if (isSos) "SOS Emergency Beacon!" else "Shared Location"
    val icon = if (isSos) "🚨" else "📍"

    val contentColor = if (isSos) Color(0xFFFF3B30) else (if (isCurrentUser) Color.White else FiPrimary)
    val subColor = if (isSos) Color(0xFFFF3B30).copy(alpha = 0.85f) else (if (isCurrentUser) Color.White.copy(alpha = 0.7f) else FiSecondaryText)
    val boxBg = if (isSos) Color(0xFFFF3B30).copy(alpha = 0.15f) else (if (isCurrentUser) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.05f))
    val boxBorderColor = if (isSos) Color(0xFFFF3B30).copy(alpha = 0.5f) else Color.Transparent

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(boxBg)
            .border(width = if (isSos) 1.dp else 0.dp, color = boxBorderColor, shape = RoundedCornerShape(10.dp))
            .padding(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = icon, fontSize = 18.sp)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = title,
                style = FiTypography.bodyMedium,
                fontWeight = FontWeight.ExtraBold,
                color = contentColor
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Lat: ${String.format(Locale.US, "%.4f", lat)}, Lon: ${String.format(Locale.US, "%.4f", lon)}",
            style = FiTypography.labelSmall,
            fontWeight = if (isSos) FontWeight.Bold else FontWeight.Normal,
            color = contentColor
        )
        if (batt != null) {
            Text(
                text = "Battery: $batt%",
                style = FiTypography.labelSmall,
                fontWeight = if (isSos) FontWeight.Bold else FontWeight.Normal,
                color = subColor
            )
        }
    }
}

@Composable
private fun ImageMessageBubble(
    content: String,
    modifier: Modifier = Modifier
) {
    var showFullScreenViewer by remember { mutableStateOf(false) }

    val bitmap = remember(content) {
        try {
            if (content.startsWith("http://") || content.startsWith("https://") || content.startsWith("content://") || content.startsWith("file://")) {
                null
            } else {
                val cleanBase64 = when {
                    content.startsWith("FILE:") -> {
                        val firstColon = content.indexOf(':')
                        val secondColon = content.indexOf(':', firstColon + 1)
                        if (secondColon != -1) content.substring(secondColon + 1) else content
                    }
                    content.contains(",") -> content.substringAfter(",")
                    else -> content
                }
                val decodedBytes = android.util.Base64.decode(cleanBase64.trim(), android.util.Base64.DEFAULT)
                android.graphics.BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
            }
        } catch (_: Throwable) {
            null
        }
    }

    if (showFullScreenViewer && bitmap != null) {
        IosFullScreenImageViewer(
            bitmap = bitmap,
            onDismissRequest = { showFullScreenViewer = false }
        )
    }

    if (bitmap != null) {
        androidx.compose.foundation.Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "Chat Image",
            contentScale = ContentScale.Crop,
            modifier = modifier
                .fillMaxWidth()
                .heightIn(max = 240.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { showFullScreenViewer = true }
        )
    } else if (content.startsWith("http://") || content.startsWith("https://") || content.startsWith("content://") || content.startsWith("file://")) {
        coil.compose.AsyncImage(
            model = content,
            contentDescription = "Chat Image",
            contentScale = ContentScale.Crop,
            modifier = modifier
                .fillMaxWidth()
                .heightIn(max = 240.dp)
                .clip(RoundedCornerShape(12.dp))
        )
    } else {
        Text(
            text = "📷 [Chat Image]",
            style = FiTypography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun IosFullScreenImageViewer(
    bitmap: android.graphics.Bitmap,
    onDismissRequest: () -> Unit
) {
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
                contentDescription = "Full Screen Photo",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            )

            IconButton(
                onClick = onDismissRequest,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 40.dp, end = 20.dp)
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.2f))
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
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
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }

    val triggerThresholdPx = with(density) { 56.dp.toPx() }
    val maxDragPx = with(density) { 90.dp.toPx() }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.CenterStart
    ) {
        // Icon Indicator behind content (Left side)
        val progress = (offsetX.value / triggerThresholdPx).coerceIn(0f, 1f)
        val isTriggered = offsetX.value >= triggerThresholdPx

        if (progress > 0f) {
            Box(
                modifier = Modifier
                    .padding(start = 16.dp)
                    .size(36.dp)
                    .graphicsLayer {
                        scaleX = 0.5f + (progress * 0.5f)
                        scaleY = 0.5f + (progress * 0.5f)
                        alpha = progress
                    }
                    .clip(CircleShape)
                    .background(if (isTriggered) IosSystemBlue else Color(0xFFE5E5EA)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Reply,
                    contentDescription = "Balas",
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
                            scope.launch {
                                offsetX.animateTo(0f, spring())
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                offsetX.animateTo(0f, spring())
                            }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            if ((dragAmount > 0) || (offsetX.value > 0)) {
                                change.consume()
                                val newOffset = (offsetX.value + dragAmount).coerceIn(0f, maxDragPx)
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
            Text(
                text = content,
                style = FiTypography.bodySmall,
                color = if (isCurrentUser) FiTextOnPrimary.copy(alpha = 0.85f) else FiSecondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText("FiChat Message", text)
    clipboard.setPrimaryClip(clip)
    Toast.makeText(context, "Message copied", Toast.LENGTH_SHORT).show()
}

private fun formatTime(timestamp: Long): String {
    val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

@Composable
private fun VoiceNoteMessageBubble(
    message: MeshMessage,
    isCurrentUser: Boolean,
    playingMessageId: String?,
    onPlayVoiceNote: (String, String) -> Unit,
    onStopVoiceNote: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPlaying = playingMessageId == message.id
    val contentColor = if (isCurrentUser) Color.White else FiPrimary
    val iconColor = if (isCurrentUser) Color.White else IosSystemBlue

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isCurrentUser) Color.White.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.05f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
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
                .size(36.dp)
                .clip(CircleShape)
                .background(if (isCurrentUser) Color.White.copy(alpha = 0.25f) else IosSystemBlue.copy(alpha = 0.15f))
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (isPlaying) "Stop Voice Note" else "Play Voice Note",
                tint = iconColor,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (isPlaying) "Playing Voice Note..." else "Voice Note",
                style = FiTypography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
            Text(
                text = "Tap to listen • Offline Audio",
                style = FiTypography.labelSmall,
                fontSize = 11.sp,
                color = if (isCurrentUser) Color.White.copy(alpha = 0.7f) else FiSecondaryText
            )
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
            color = Color(0xFFE5E5EA).copy(alpha = 0.85f),
            modifier = Modifier.shadow(1.dp, RoundedCornerShape(12.dp))
        ) {
            Text(
                text = dateText,
                style = FiTypography.labelSmall,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                color = Color(0xFF3A3A3C),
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
    if (trimmed.length < 30) return false
    if (trimmed.startsWith("AAAA") || trimmed.startsWith("eyJ") || trimmed.startsWith("MII")) return true
    val noSpace = !trimmed.contains(" ")
    return noSpace && trimmed.all { it.isLetterOrDigit() || it == '+' || it == '/' || it == '=' }
}
