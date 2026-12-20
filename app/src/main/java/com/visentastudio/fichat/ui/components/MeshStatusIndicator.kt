package com.visentastudio.fichat.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import com.visentastudio.fichat.R
import com.visentastudio.fichat.domain.model.MeshStatus
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiTypography

@Composable
fun MeshStatusDot(
    status: MeshStatus,
    modifier: Modifier = Modifier,
    size: Dp = 8.dp,
    showRadioIcon: Boolean = false
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    val color = when (status) {
        MeshStatus.CONNECTED -> Color(0xFF34C759) // Green for Realtime Active / Connected
        MeshStatus.CONNECTING, MeshStatus.SEARCHING -> Color(0xFF34C759)
        MeshStatus.DISCONNECTED -> Color(0xFF8E8E93) // Grey for Offline
    }

    val currentAlpha = if (status == MeshStatus.SEARCHING || status == MeshStatus.CONNECTING) alpha else 1.0f

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        if (showRadioIcon) {
            Icon(
                painter = painterResource(id = R.drawable.radio),
                contentDescription = "Radio Mesh",
                tint = if (status == MeshStatus.DISCONNECTED) Color(0xFF8E8E93) else FiPrimary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
        }

        Box(
            modifier = Modifier
                .size(size)
                .alpha(currentAlpha)
                .background(color, CircleShape)
        )
    }
}

@Composable
fun MeshStatusText(
    status: MeshStatus,
    connectedCount: Int,
    modifier: Modifier = Modifier
) {
    val text = when (status) {
        MeshStatus.CONNECTED -> "Mesh Network Connected"
        MeshStatus.CONNECTING -> "Connecting to Mesh..."
        MeshStatus.SEARCHING -> "Searching for devices..."
        MeshStatus.DISCONNECTED -> "Mesh Disconnected"
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = FiTypography.bodySmall,
            color = FiSecondaryText
        )
        if (status == MeshStatus.CONNECTED) {
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "($connectedCount)",
                style = FiTypography.bodySmall,
                color = FiSecondaryText
            )
        }
    }
}
