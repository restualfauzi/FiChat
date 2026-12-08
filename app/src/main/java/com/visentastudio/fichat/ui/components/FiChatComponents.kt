package com.visentastudio.fichat.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.visentastudio.fichat.data.model.MeshMessage
import com.visentastudio.fichat.ui.theme.MeshAmber
import com.visentastudio.fichat.ui.theme.MeshCobalt
import com.visentastudio.fichat.ui.theme.MeshEmerald
import com.visentastudio.fichat.ui.theme.SosCrimson

@Composable
fun FiChatTopBar(
    title: String,
    subtitle: String,
    peerCount: Int,
    sosActive: Boolean,
    onOpenTransfers: () -> Unit,
    onOpenProfile: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        tonalElevation = 1.dp,
        shadowElevation = 0.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (sosActive) SosCrimson else MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (sosActive) Icons.Rounded.Warning else FiChatIcons.MeshSignal,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MeshEmerald.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(MeshEmerald)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "$peerCount nodes",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MeshEmerald
                                )
                            }
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onOpenTransfers) {
                    Icon(
                        imageVector = FiChatIcons.Transfers,
                        contentDescription = "Transfers",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onOpenProfile) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = "Profile & Settings",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outline)
            )
        }
    }
}

@Composable
fun LetterAvatar(
    initial: String,
    accentColor: Color,
    sizeDp: Int = 36
) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(accentColor.copy(alpha = 0.14f))
            .border(1.dp, accentColor.copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial.take(1).uppercase(),
            style = MaterialTheme.typography.titleMedium,
            color = accentColor,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun CommandChip(
    label: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun MeshMessageCard(
    message: MeshMessage
) {
    val containerColor = when {
        message.isSos -> SosCrimson.copy(alpha = 0.12f)
        message.isMine -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.surface
    }
    val textColor = when {
        message.isSos -> SosCrimson
        message.isMine -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }
    val subTextColor = when {
        message.isSos -> SosCrimson.copy(alpha = 0.8f)
        message.isMine -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isMine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        if (!message.isMine) {
            LetterAvatar(
                initial = message.senderInitial,
                accentColor = if (message.isSos) SosCrimson else MeshCobalt,
                sizeDp = 34
            )
            Spacer(Modifier.width(8.dp))
        }

        Surface(
            shape = RoundedCornerShape(
                topStart = if (message.isMine) 18.dp else 6.dp,
                topEnd = if (message.isMine) 6.dp else 18.dp,
                bottomStart = 18.dp,
                bottomEnd = 18.dp
            ),
            color = containerColor,
            border = if (message.isMine) null else BorderStroke(
                1.dp,
                if (message.isSos) SosCrimson.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outline
            ),
            modifier = Modifier.fillMaxWidth(0.84f)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = message.senderName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (message.isMine) MaterialTheme.colorScheme.onPrimary else if (message.isSos) SosCrimson else MeshCobalt
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (message.hops > 0) {
                            Text(
                                text = if (message.hops == 1) "Direct" else "${message.hops} hops",
                                style = MaterialTheme.typography.labelMedium,
                                color = subTextColor
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        if (message.isEncrypted) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "E2EE",
                                tint = subTextColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                        }
                        Text(
                            text = message.timestamp,
                            style = MaterialTheme.typography.labelMedium,
                            color = subTextColor
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                if (message.isVoiceNote) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = FiChatIcons.VoiceWave,
                            contentDescription = "Voice Note",
                            tint = textColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = message.content,
                            style = MaterialTheme.typography.bodyMedium,
                            color = textColor,
                            fontWeight = FontWeight.Medium
                        )
                    }
                } else {
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodyLarge,
                        color = textColor
                    )
                }

                if (message.selfDestructSec != null || message.isMine) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (message.selfDestructSec != null) {
                            Icon(
                                imageVector = FiChatIcons.Timer,
                                contentDescription = null,
                                tint = MeshAmber,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "Self-destruct ${message.selfDestructSec}s",
                                style = MaterialTheme.typography.labelMedium,
                                color = MeshAmber
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        if (message.isMine) {
                            Icon(
                                imageVector = Icons.Rounded.Done,
                                contentDescription = "Relayed",
                                tint = subTextColor,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RssiSignalBars(rssiDbm: Int) {
    val activeBars = when {
        rssiDbm >= -58 -> 4
        rssiDbm >= -70 -> 3
        rssiDbm >= -80 -> 2
        else -> 1
    }
    val barColor = when (activeBars) {
        4, 3 -> MeshEmerald
        2 -> MeshAmber
        else -> SosCrimson
    }
    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        listOf(6, 10, 14, 18).forEachIndexed { idx, heightDp ->
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(heightDp.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (idx < activeBars) barColor else MaterialTheme.colorScheme.outline)
            )
        }
    }
}
