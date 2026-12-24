package com.visentastudio.fichat.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.visentastudio.fichat.ui.tools.HapticFeedbackHelper

/**
 * Reusable press click modifier that scales the element down slightly (e.g. 100% -> 96% -> 100%)
 * with smooth spring physics, optional Material ripple, and subtle haptic feedback.
 */
fun Modifier.bounceClick(
    scaleDown: Float = 0.96f,
    enableHaptics: Boolean = true,
    showRipple: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val context = LocalContext.current

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) scaleDown else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bounceClickScale"
    )

    this
        .scale(scale)
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = if (showRipple) ripple() else null
        ) {
            if (enableHaptics) {
                HapticFeedbackHelper.performClick(context)
            }
            onClick()
        }
}

/**
 * Live pulsing dot with an expanding soft radar halo ring for active Mesh / Online indicators.
 */
@Composable
fun PulsingHaloDot(
    color: Color,
    size: Dp = 8.dp,
    pulseActive: Boolean = true,
    modifier: Modifier = Modifier
) {
    val haloSize = size * 2.1f
    Box(
        modifier = modifier.size(if (pulseActive) haloSize else size),
        contentAlignment = Alignment.Center
    ) {
        if (pulseActive) {
            val transition = rememberInfiniteTransition(label = "pulsingHalo")
            val haloScale by transition.animateFloat(
                initialValue = 0.55f,
                targetValue = 1.0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1500, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "haloScale"
            )
            val haloAlpha by transition.animateFloat(
                initialValue = 0.52f,
                targetValue = 0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1500, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "haloAlpha"
            )
            Box(
                modifier = Modifier
                    .size(haloSize)
                    .scale(haloScale)
                    .alpha(haloAlpha)
                    .background(color, CircleShape)
            )
        }
        Box(
            modifier = Modifier
                .size(size)
                .background(color, CircleShape)
        )
    }
}
