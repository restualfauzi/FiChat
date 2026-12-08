package com.visentastudio.fichat.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import com.visentastudio.fichat.ui.components.FiChatIcons
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.visentastudio.fichat.data.model.FiChatTab
import com.visentastudio.fichat.data.model.MeshPeer
import com.visentastudio.fichat.data.repository.FiChatState
import com.visentastudio.fichat.ui.components.LetterAvatar
import com.visentastudio.fichat.ui.components.RssiSignalBars
import com.visentastudio.fichat.ui.theme.MeshCobalt
import com.visentastudio.fichat.ui.theme.MeshEmerald
import com.visentastudio.fichat.ui.theme.NavyDark
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun RadarScreen(state: FiChatState) {
    val infiniteTransition = rememberInfiniteTransition(label = "radar")
    val sweepAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = NavyDark,
                border = BorderStroke(1.dp, MeshCobalt.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Mesh Peer Radar",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = "BLE + Wi-Fi Direct • ${state.peers.size} perangkat terdeteksi",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF94A3B8)
                            )
                        }
                        Button(
                            onClick = { state.discoverNearbyNode() },
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = FiChatIcons.Radar,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Scan")
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Box(
                        modifier = Modifier.size(210.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val radius = size.minDimension / 2f - 8f

                            listOf(1f, 0.68f, 0.36f).forEach { factor ->
                                drawCircle(
                                    color = MeshCobalt.copy(alpha = 0.28f),
                                    radius = radius * factor,
                                    center = center,
                                    style = Stroke(width = 1.5f)
                                )
                            }

                            drawLine(
                                color = MeshCobalt.copy(alpha = 0.2f),
                                start = Offset(center.x - radius, center.y),
                                end = Offset(center.x + radius, center.y),
                                strokeWidth = 1f
                            )
                            drawLine(
                                color = MeshCobalt.copy(alpha = 0.2f),
                                start = Offset(center.x, center.y - radius),
                                end = Offset(center.x, center.y + radius),
                                strokeWidth = 1f
                            )

                            rotate(degrees = sweepAngle, pivot = center) {
                                drawArc(
                                    brush = Brush.sweepGradient(
                                        0f to Color.Transparent,
                                        0.75f to Color.Transparent,
                                        1f to MeshEmerald.copy(alpha = 0.42f)
                                    ),
                                    startAngle = -90f,
                                    sweepAngle = 70f,
                                    useCenter = true
                                )
                            }

                            state.peers.forEach { peer ->
                                val distFactor = (peer.distanceMeters.coerceIn(20, 240) / 250f)
                                val rad = Math.toRadians(peer.angleDeg.toDouble())
                                val px = center.x + (cos(rad) * radius * distFactor).toFloat()
                                val py = center.y + (sin(rad) * radius * distFactor).toFloat()
                                val dotColor = if (peer.hops == 1) MeshEmerald else Color(0xFF60A5FA)
                                drawCircle(
                                    color = dotColor.copy(alpha = 0.28f),
                                    radius = 14f,
                                    center = Offset(px, py)
                                )
                                drawCircle(
                                    color = dotColor,
                                    radius = 6f,
                                    center = Offset(px, py)
                                )
                            }

                            drawCircle(
                                color = Color.White,
                                radius = 7f,
                                center = center
                            )
                        }
                    }
                }
            }
        }

        items(state.peers, key = { it.id }) { peer ->
            PeerRowCard(
                peer = peer,
                onOpenChat = {
                    state.activePrivatePeerId = peer.id
                    state.selectedTab = FiChatTab.MESH
                },
                onTransferFile = {
                    state.startQuickFileTransfer(peer)
                    state.showTransfersSheet = true
                }
            )
        }
    }
}

@Composable
private fun PeerRowCard(
    peer: MeshPeer,
    onOpenChat: () -> Unit,
    onTransferFile: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LetterAvatar(
                initial = peer.callsign,
                accentColor = if (peer.hops == 1) MeshEmerald else MeshCobalt,
                sizeDp = 42
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = peer.callsign,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (peer.isBridgeOnline) {
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MeshCobalt.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "BRIDGE",
                                style = MaterialTheme.typography.labelMedium,
                                color = MeshCobalt,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "${peer.transport.badge} • ${peer.hops} hop • ~${peer.distanceMeters}m • ${peer.rssiDbm} dBm",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            RssiSignalBars(rssiDbm = peer.rssiDbm)
            Spacer(Modifier.width(6.dp))
            IconButton(onClick = onTransferFile) {
                Icon(
                    imageVector = FiChatIcons.AttachFile,
                    contentDescription = "Transfer File",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onOpenChat) {
                Icon(
                    imageVector = FiChatIcons.ChatBubble,
                    contentDescription = "Private E2EE Chat",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
