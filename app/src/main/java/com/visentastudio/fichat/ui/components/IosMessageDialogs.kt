package com.visentastudio.fichat.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Reply
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.visentastudio.fichat.domain.model.MeshMessage
import com.visentastudio.fichat.ui.localization.LocalAppStrings
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiChatBubbleOther
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiTextOnPrimary
import com.visentastudio.fichat.ui.theme.FiTypography

val IosRed = Color(0xFFFF3B30)
val IosBlue = Color(0xFF007AFF)

@Composable
fun IosMessageContextMenu(
    message: MeshMessage,
    isCurrentUser: Boolean,
    onDismissRequest: () -> Unit,
    onReply: () -> Unit,
    onCopy: () -> Unit,
    onPrivateMessage: () -> Unit = {},
    onQuickReact: ((String) -> Unit)? = null,
    selectedEmoji: String? = null,
    onDeleteClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.38f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    onDismissRequest()
                },
            contentAlignment = Alignment.Center
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = scaleIn(
                    initialScale = 0.88f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                ) + fadeIn(tween(150))
            ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 310.dp)
                    .padding(16.dp),
                horizontalAlignment = if (isCurrentUser) Alignment.End else Alignment.Start
            ) {
                if (onQuickReact != null) {
                    val quickEmojis = remember { listOf("❤️", "😂", "👍", "🔥", "😮", "🙏") }
                    Surface(
                        modifier = Modifier
                            .shadow(14.dp, RoundedCornerShape(28.dp))
                            .clip(RoundedCornerShape(28.dp))
                            .border(0.5.dp, FiBorder, RoundedCornerShape(28.dp)),
                        color = FiSurface
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            quickEmojis.forEach { emoji ->
                                val isSelected = selectedEmoji == emoji
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) IosBlue.copy(alpha = 0.16f) else Color.Transparent
                                        )
                                        .bounceClick(scaleDown = 0.82f, enableHaptics = false) {
                                            com.visentastudio.fichat.ui.tools.HapticFeedbackHelper.performTick(context)
                                            onDismissRequest()
                                            onQuickReact(emoji)
                                        }
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = emoji,
                                        fontSize = 21.sp
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // Message Preview Bubble (iOS Glass Effect)
                Surface(
                    modifier = Modifier
                        .widthIn(max = 280.dp)
                        .shadow(8.dp, RoundedCornerShape(18.dp))
                        .clip(RoundedCornerShape(18.dp)),
                    color = if (isCurrentUser) FiPrimary else FiChatBubbleOther
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text(
                            text = message.senderName,
                            style = FiTypography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isCurrentUser) FiTextOnPrimary.copy(alpha = 0.8f) else FiPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = message.content,
                            style = FiTypography.bodyMedium,
                            color = if (isCurrentUser) FiTextOnPrimary else FiPrimary,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (message.hopCount > 0) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "🔄 Routed via ${message.hopCount} hop(s)",
                                style = FiTypography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isCurrentUser) FiTextOnPrimary.copy(alpha = 0.7f) else FiSecondaryText
                            )
                            if (message.routeTrace.isNotEmpty()) {
                                Text(
                                    text = message.routeTrace.joinToString(" → "),
                                    style = FiTypography.labelSmall,
                                    color = if (isCurrentUser) FiTextOnPrimary.copy(alpha = 0.5f) else FiSecondaryText.copy(alpha = 0.7f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // iOS Action Card Menu
                Surface(
                    modifier = Modifier
                        .width(220.dp)
                        .shadow(16.dp, RoundedCornerShape(16.dp))
                        .clip(RoundedCornerShape(16.dp)),
                    color = FiSurface
                ) {
                    Column {
                        IosMenuItem(
                            title = strings.reply,
                            icon = Icons.AutoMirrored.Outlined.Reply,
                            textColor = FiPrimary,
                            onClick = {
                                onDismissRequest()
                                onReply()
                            }
                        )
                        HorizontalDivider(color = FiBorder, thickness = 0.5.dp)

                        IosMenuItem(
                            title = strings.copyText,
                            icon = Icons.Outlined.ContentCopy,
                            textColor = FiPrimary,
                            onClick = {
                                onDismissRequest()
                                onCopy()
                            }
                        )
                        HorizontalDivider(color = FiBorder, thickness = 0.5.dp)

                        if (!isCurrentUser) {
                            IosMenuItem(
                                title = strings.privateMessageDm,
                                icon = Icons.Outlined.Lock,
                                textColor = IosBlue,
                                onClick = {
                                    onDismissRequest()
                                    onPrivateMessage()
                                }
                            )
                            HorizontalDivider(color = FiBorder, thickness = 0.5.dp)
                        }

                        IosMenuItem(
                            title = strings.deleteMessage,
                            icon = Icons.Outlined.Delete,
                            textColor = IosRed,
                            isDestructive = true,
                            onClick = {
                                onDismissRequest()
                                onDeleteClick()
                            }
                        )
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun IosMenuItem(
    title: String,
    icon: ImageVector,
    textColor: Color,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bounceClick { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = FiTypography.bodyMedium,
            fontWeight = if (isDestructive) FontWeight.SemiBold else FontWeight.Normal,
            color = textColor
        )
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = textColor,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun IosDeleteConfirmationDialog(
    isSender: Boolean = false,
    onDismissRequest: () -> Unit,
    onDeleteForMe: () -> Unit,
    onDeleteForEveryone: (() -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Surface(
            modifier = Modifier
                .width(280.dp)
                .shadow(24.dp, RoundedCornerShape(20.dp))
                .clip(RoundedCornerShape(20.dp))
                .border(0.5.dp, FiBorder, RoundedCornerShape(20.dp)),
            color = FiSurface
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = strings.deleteMessageTitle,
                        style = FiTypography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = FiPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isSender && onDeleteForEveryone != null)
                            strings.deleteMessagePromptSender
                        else
                            strings.deleteMessagePromptReceiver,
                        style = FiTypography.bodySmall,
                        color = FiSecondaryText,
                        textAlign = TextAlign.Center,
                        lineHeight = 16.sp
                    )
                }

                HorizontalDivider(color = FiBorder, thickness = 0.5.dp)

                if (isSender && onDeleteForEveryone != null) {
                    // Option 1: Delete for Everyone
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clickable {
                                onDeleteForEveryone()
                                onDismissRequest()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.deleteForEveryone,
                            style = FiTypography.bodyMedium,
                            color = IosRed,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    HorizontalDivider(color = FiBorder, thickness = 0.5.dp)

                    // Option 2: Delete for Me
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clickable {
                                onDeleteForMe()
                                onDismissRequest()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.deleteForMe,
                            style = FiTypography.bodyMedium,
                            color = IosRed,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    HorizontalDivider(color = FiBorder, thickness = 0.5.dp)

                    // Option 3: Cancel
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clickable { onDismissRequest() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.cancel,
                            style = FiTypography.bodyMedium,
                            color = IosBlue,
                            fontWeight = FontWeight.Medium
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clickable { onDismissRequest() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = strings.cancel,
                                style = FiTypography.bodyMedium,
                                color = IosBlue,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        VerticalDivider(color = FiBorder, thickness = 0.5.dp)

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clickable {
                                    onDeleteForMe()
                                    onDismissRequest()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = strings.deleteForMe,
                                style = FiTypography.bodyMedium,
                                color = IosRed,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
