package com.visentastudio.fichat.ui.onboarding

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiMeshConnected
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.MeshCobalt
import com.visentastudio.fichat.ui.theme.SosCrimson
import kotlin.math.sin

@Composable
internal fun OnboardingAmbientBackdrop(
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "ambient_mesh")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambient_pulse"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val center = Offset(size.width * 0.5f, size.height * 0.27f)
        val maxRadius = size.minDimension * 0.65f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accentColor.copy(alpha = 0.14f), Color.Transparent),
                center = center,
                radius = maxRadius * 0.9f
            ),
            center = center,
            radius = maxRadius * 0.9f
        )

        val ring1 = (pulse % 1f)
        val ring2 = ((pulse + 0.5f) % 1f)
        drawCircle(
            color = accentColor.copy(alpha = (1f - ring1) * 0.12f),
            radius = maxRadius * (0.25f + ring1 * 0.65f),
            center = center,
            style = Stroke(width = 1.5.dp.toPx())
        )
        drawCircle(
            color = accentColor.copy(alpha = (1f - ring2) * 0.12f),
            radius = maxRadius * (0.25f + ring2 * 0.65f),
            center = center,
            style = Stroke(width = 1.5.dp.toPx())
        )
    }
}

@Composable
internal fun MeshTopologyVisual(modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "mesh_topo")
    val dashPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 40f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mesh_dash"
    )
    val glow by infinite.animateFloat(
        initialValue = 0.7f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mesh_glow"
    )

    Box(
        modifier = modifier.size(210.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val nodeA = Offset(size.width * 0.18f, size.height * 0.28f)
            val nodeB = Offset(size.width * 0.82f, size.height * 0.28f)
            val nodeC = Offset(size.width * 0.22f, size.height * 0.74f)
            val nodeD = Offset(size.width * 0.78f, size.height * 0.74f)

            drawCircle(
                color = FiMeshConnected.copy(alpha = 0.12f * glow),
                radius = size.minDimension * 0.44f,
                center = c,
                style = Stroke(width = 1.dp.toPx())
            )
            drawCircle(
                color = FiMeshConnected.copy(alpha = 0.18f * glow),
                radius = size.minDimension * 0.28f,
                center = c,
                style = Stroke(width = 1.dp.toPx())
            )

            val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), dashPhase)
            listOf(nodeA, nodeB, nodeC, nodeD).forEach { target ->
                drawLine(
                    color = FiMeshConnected.copy(alpha = 0.55f),
                    start = c,
                    end = target,
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = dash
                )
            }
            drawLine(
                color = MeshCobalt.copy(alpha = 0.30f),
                start = nodeA,
                end = nodeB,
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = dash
            )
            drawLine(
                color = MeshCobalt.copy(alpha = 0.30f),
                start = nodeC,
                end = nodeD,
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = dash
            )
        }

        // Center Bluetooth Hub
        Surface(
            modifier = Modifier.size(64.dp),
            shape = CircleShape,
            color = FiMeshConnected,
            shadowElevation = 10.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Bluetooth,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }
        }

        // Surrounding Peer Nodes
        PeerNodeBadge(modifier = Modifier.align(Alignment.TopStart).offset(x = 18.dp, y = 36.dp), tint = FiMeshConnected)
        PeerNodeBadge(modifier = Modifier.align(Alignment.TopEnd).offset(x = (-18).dp, y = 36.dp), tint = MeshCobalt)
        PeerNodeBadge(modifier = Modifier.align(Alignment.BottomStart).offset(x = 26.dp, y = (-34).dp), tint = MeshCobalt)
        PeerNodeBadge(modifier = Modifier.align(Alignment.BottomEnd).offset(x = (-26).dp, y = (-34).dp), tint = FiMeshConnected)

        HeroChipPill(
            text = "P2P • 0 DATA",
            accent = FiMeshConnected,
            modifier = Modifier.align(Alignment.BottomCenter).offset(y = 4.dp)
        )
    }
}

@Composable
private fun PeerNodeBadge(tint: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.size(36.dp),
        shape = CircleShape,
        color = FiSurface,
        border = BorderStroke(1.5.dp, tint.copy(alpha = 0.6f)),
        shadowElevation = 4.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.Smartphone,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
internal fun HybridBridgeVisual(modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "hybrid_bridge")
    val flow by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "hybrid_flow"
    )

    Box(
        modifier = modifier.size(210.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val left = Offset(size.width * 0.27f, size.height * 0.48f)
            val right = Offset(size.width * 0.73f, size.height * 0.48f)

            drawLine(
                brush = Brush.horizontalGradient(listOf(FiMeshConnected, MeshCobalt)),
                start = left,
                end = right,
                strokeWidth = 3.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), flow * 44f)
            )

            val packetX = left.x + (right.x - left.x) * flow
            drawCircle(
                color = FiMeshConnected.copy(alpha = 0.25f),
                radius = 10.dp.toPx(),
                center = Offset(packetX, left.y)
            )
            drawCircle(
                color = Color.White,
                radius = 4.5.dp.toPx(),
                center = Offset(packetX, left.y)
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .width(184.dp)
                .offset(y = (-4).dp)
        ) {
            Surface(
                modifier = Modifier.size(68.dp),
                shape = RoundedCornerShape(20.dp),
                color = FiMeshConnected,
                shadowElevation = 8.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Bluetooth,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Surface(
                modifier = Modifier.size(68.dp),
                shape = RoundedCornerShape(20.dp),
                color = MeshCobalt,
                shadowElevation = 8.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Cloud,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }

        HeroChipPill(
            text = "MESH ⇄ CLOUD",
            accent = MeshCobalt,
            modifier = Modifier.align(Alignment.BottomCenter).offset(y = (-8).dp)
        )
    }
}

@Composable
internal fun E2eeShieldVisual(modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "e2ee_shield")
    val pulse by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shield_pulse"
    )

    Box(
        modifier = modifier.size(210.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height * 0.45f)
            drawCircle(
                color = FiMeshConnected.copy(alpha = 0.14f),
                radius = size.minDimension * 0.30f * pulse,
                center = c
            )
            drawCircle(
                color = FiMeshConnected.copy(alpha = 0.25f),
                radius = size.minDimension * 0.37f,
                center = c,
                style = Stroke(
                    width = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                )
            )
        }

        Surface(
            modifier = Modifier
                .offset(y = (-10).dp)
                .size(76.dp),
            shape = CircleShape,
            color = FiMeshConnected,
            shadowElevation = 12.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(38.dp)
                )
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-32).dp, y = 26.dp)
                .size(36.dp),
            shape = CircleShape,
            color = FiSurface,
            border = BorderStroke(1.dp, FiMeshConnected.copy(alpha = 0.5f)),
            shadowElevation = 4.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = FiMeshConnected,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        HeroChipPill(
            text = "AES-256-GCM • P-256",
            accent = FiMeshConnected,
            monospace = true,
            modifier = Modifier.align(Alignment.BottomCenter).offset(y = (-8).dp)
        )
    }
}

@Composable
internal fun SosRadioVisual(modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "sos_radio")
    val wave by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.283185f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radio_wave"
    )
    val ring by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sos_ring"
    )

    Box(
        modifier = modifier.size(210.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height * 0.44f)
            drawCircle(
                color = SosCrimson.copy(alpha = (1f - ring) * 0.35f),
                radius = size.minDimension * (0.18f + ring * 0.28f),
                center = c,
                style = Stroke(width = 2.dp.toPx())
            )
            drawCircle(
                color = SosCrimson.copy(alpha = 0.10f),
                radius = size.minDimension * 0.32f,
                center = c
            )
        }

        Surface(
            modifier = Modifier
                .offset(y = (-12).dp)
                .size(72.dp),
            shape = CircleShape,
            color = SosCrimson,
            shadowElevation = 10.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Radio,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = 28.dp, y = 26.dp)
                .size(36.dp),
            shape = CircleShape,
            color = FiSurface,
            border = BorderStroke(1.dp, SosCrimson.copy(alpha = 0.45f)),
            shadowElevation = 4.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.MyLocation,
                    contentDescription = null,
                    tint = SosCrimson,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Animated audio bars + badge
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = (-8).dp)
                .clip(RoundedCornerShape(20.dp))
                .background(FiSurface)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.GraphicEq,
                contentDescription = null,
                tint = SosCrimson,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(2.dp))
            repeat(5) { idx ->
                val h = 6f + 8f * ((sin(wave + idx * 0.9f) + 1f) * 0.5f)
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(h.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(SosCrimson)
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "SOS • PTT",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = SosCrimson,
                letterSpacing = 0.4.sp
            )
        }
    }
}

@Composable
private fun HeroChipPill(
    text: String,
    accent: Color,
    modifier: Modifier = Modifier,
    monospace: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = FiSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = text,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = if (monospace) FontFamily.Monospace else FontFamily.Default,
                color = FiPrimary,
                letterSpacing = 0.5.sp
            )
        }
    }
}

@Composable
internal fun CompactPermissionStrip(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = FiSurface.copy(alpha = 0.92f),
        border = BorderStroke(0.5.dp, FiBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.VerifiedUser,
                contentDescription = null,
                tint = FiSecondaryText,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = FiSecondaryText
            )
        }
    }
}
