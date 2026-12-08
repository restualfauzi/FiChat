package com.visentastudio.fichat.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.visentastudio.fichat.data.repository.FiChatState
import com.visentastudio.fichat.ui.theme.MeshAmber
import com.visentastudio.fichat.ui.theme.MeshCobalt
import com.visentastudio.fichat.ui.theme.MeshEmerald
import com.visentastudio.fichat.ui.theme.NavyDark
import com.visentastudio.fichat.ui.theme.SosCrimson
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CompassMapScreen(state: FiChatState) {
    val heading = state.compassHeadingDeg.toInt()
    val cardinal = when {
        heading < 23 || heading >= 338 -> "N"
        heading < 68 -> "NE"
        heading < 113 -> "E"
        heading < 158 -> "SE"
        heading < 203 -> "S"
        heading < 248 -> "SW"
        heading < 293 -> "W"
        else -> "NW"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = NavyDark,
                border = BorderStroke(1.dp, MeshCobalt.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Tactical Compass",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = "Elev 1,420m • 1012 hPa • Offline GPS",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF94A3B8)
                            )
                        }
                        Text(
                            text = "${heading}° $cardinal",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MeshEmerald
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    Box(
                        modifier = Modifier.size(196.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val radius = size.minDimension / 2f - 10f

                            drawCircle(
                                color = Color(0xFF17253D),
                                radius = radius,
                                center = center
                            )
                            drawCircle(
                                color = MeshCobalt.copy(alpha = 0.45f),
                                radius = radius,
                                center = center,
                                style = Stroke(width = 3f)
                            )

                            rotate(degrees = -state.compassHeadingDeg, pivot = center) {
                                for (deg in 0 until 360 step 15) {
                                    val rad = Math.toRadians(deg.toDouble() - 90.0)
                                    val isMajor = deg % 90 == 0
                                    val inner = radius - if (isMajor) 18f else 9f
                                    drawLine(
                                        color = if (deg == 0) SosCrimson else Color(0xFF94A3B8),
                                        start = Offset(
                                            center.x + (cos(rad) * inner).toFloat(),
                                            center.y + (sin(rad) * inner).toFloat()
                                        ),
                                        end = Offset(
                                            center.x + (cos(rad) * (radius - 2f)).toFloat(),
                                            center.y + (sin(rad) * (radius - 2f)).toFloat()
                                        ),
                                        strokeWidth = if (isMajor) 3.5f else 1.5f,
                                        cap = StrokeCap.Round
                                    )
                                }

                                val northTip = Path().apply {
                                    moveTo(center.x, center.y - radius * 0.62f)
                                    lineTo(center.x - 10f, center.y)
                                    lineTo(center.x + 10f, center.y)
                                    close()
                                }
                                drawPath(northTip, color = SosCrimson)

                                val southTip = Path().apply {
                                    moveTo(center.x, center.y + radius * 0.62f)
                                    lineTo(center.x - 10f, center.y)
                                    lineTo(center.x + 10f, center.y)
                                    close()
                                }
                                drawPath(southTip, color = Color(0xFFCBD5E1))
                            }

                            drawCircle(color = NavyDark, radius = 9f, center = center)
                            drawCircle(color = Color.White, radius = 4f, center = center)
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Slider(
                        value = state.compassHeadingDeg,
                        onValueChange = { state.compassHeadingDeg = it },
                        valueRange = 0f..359f
                    )
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Offline Mesh Grid Map",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "-6.7421° S, 107.6190° E • osmdroid cache",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = state.profile.offlineMapCached,
                            onCheckedChange = {
                                state.profile = state.profile.copy(offlineMapCached = it)
                            }
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFF0B1628),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(175.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val step = 36f
                            var x = 0f
                            while (x < size.width) {
                                drawLine(
                                    color = MeshCobalt.copy(alpha = 0.14f),
                                    start = Offset(x, 0f),
                                    end = Offset(x, size.height),
                                    strokeWidth = 1f
                                )
                                x += step
                            }
                            var y = 0f
                            while (y < size.height) {
                                drawLine(
                                    color = MeshCobalt.copy(alpha = 0.14f),
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 1f
                                )
                                y += step
                            }

                            val you = Offset(size.width * 0.5f, size.height * 0.5f)
                            state.peers.forEach { peer ->
                                val px = size.width * (0.5f + peer.lonOffset * 0.7f)
                                val py = size.height * (0.5f - peer.latOffset * 0.7f)
                                val peerPt = Offset(px, py)
                                drawLine(
                                    color = if (peer.hops == 1) MeshEmerald.copy(alpha = 0.55f) else MeshAmber.copy(alpha = 0.5f),
                                    start = you,
                                    end = peerPt,
                                    strokeWidth = 2f
                                )
                                drawCircle(
                                    color = if (peer.isBridgeOnline) MeshCobalt else MeshEmerald,
                                    radius = 7f,
                                    center = peerPt
                                )
                            }

                            drawCircle(
                                color = MeshCobalt.copy(alpha = 0.28f),
                                radius = 20f,
                                center = you
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 7f,
                                center = you
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MetricPill("Active Relays", "${state.peers.count { it.isRelay }}")
                        MetricPill("Max Hops", "3")
                        MetricPill("Tile Cache", if (state.profile.offlineMapCached) "Ready" else "Off")
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricPill(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
