package com.visentastudio.fichat.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
    val color = when (status) {
        MeshStatus.CONNECTED -> Color(0xFF34C759)
        MeshStatus.CONNECTING, MeshStatus.SEARCHING -> Color(0xFF34C759)
        MeshStatus.DISCONNECTED -> Color(0xFF8E8E93)
    }

    val isPulseActive = status != MeshStatus.DISCONNECTED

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

        PulsingHaloDot(
            color = color,
            size = size,
            pulseActive = isPulseActive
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
