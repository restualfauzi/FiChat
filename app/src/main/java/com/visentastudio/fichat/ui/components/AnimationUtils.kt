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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

/**
 * Smooth spring pop-in wrapper for custom dialogs (scale 0.90 -> 1.0, fade 0 -> 1, lift 12dp -> 0dp).
 */
@Composable
fun SpringDialogContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val visible = remember { androidx.compose.runtime.mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        visible.value = true
    }
    val scale by animateFloatAsState(
        targetValue = if (visible.value) 1f else 0.91f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "dialogPopScale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (visible.value) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "dialogPopAlpha"
    )
    val offsetY by animateFloatAsState(
        targetValue = if (visible.value) 0f else 18f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "dialogPopOffsetY"
    )
    Box(
        modifier = modifier
            .scale(scale)
            .alpha(alpha)
            .graphicsLayer {
                translationY = offsetY
            }
    ) {
        content()
    }
}

/**
 * Smoothly transitions changing status strings or numeric counts with a subtle slide + fade.
 */
@Composable
fun AnimatedStatusText(
    text: String,
    color: Color,
    fontSize: androidx.compose.ui.unit.TextUnit = 12.sp,
    fontWeight: androidx.compose.ui.text.font.FontWeight = androidx.compose.ui.text.font.FontWeight.Normal,
    maxLines: Int = 1,
    modifier: Modifier = Modifier
) {
    androidx.compose.animation.AnimatedContent(
        targetState = text,
        transitionSpec = {
            (androidx.compose.animation.fadeIn(tween(170)) +
                androidx.compose.animation.slideInVertically(tween(170)) { it / 3 }) togetherWith
                (androidx.compose.animation.fadeOut(tween(130)) +
                    androidx.compose.animation.slideOutVertically(tween(130)) { -it / 3 })
        },
        label = "animatedStatusText",
        modifier = modifier
    ) { target ->
        androidx.compose.material3.Text(
            text = target,
            color = color,
            fontSize = fontSize,
            fontWeight = fontWeight,
            maxLines = maxLines,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
    }
}

/**
 * Subtle animated top header separator that smoothly fades in as the list scrolls beneath it.
 */
@Composable
fun ScrollReactiveHeaderDivider(
    isScrolled: Boolean,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    val dividerAlpha by animateFloatAsState(
        targetValue = if (isScrolled) 1f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "headerScrollDividerAlpha"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(0.8.dp)
            .alpha(dividerAlpha)
            .background(borderColor)
    )
}

/**
 * Floating Scroll-to-Bottom button with spring pop-in and an optional bouncing unread badge.
 */
@Composable
fun ChatScrollToBottomFab(
    visible: Boolean,
    unreadCount: Int,
    contentDescription: String,
    testTagName: String,
    surfaceColor: Color,
    borderColor: Color,
    iconTint: Color,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    androidx.compose.animation.AnimatedVisibility(
        visible = visible,
        enter = androidx.compose.animation.scaleIn(
            initialScale = 0.76f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        ) + androidx.compose.animation.fadeIn(tween(160)),
        exit = androidx.compose.animation.scaleOut(
            targetScale = 0.76f,
            animationSpec = tween(140)
        ) + androidx.compose.animation.fadeOut(tween(140)),
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            androidx.compose.material3.Surface(
                shape = CircleShape,
                color = surfaceColor,
                shadowElevation = 6.dp,
                border = androidx.compose.foundation.BorderStroke(0.6.dp, borderColor),
                modifier = Modifier.padding(top = 6.dp, end = 4.dp)
            ) {
                androidx.compose.material3.IconButton(
                    onClick = {
                        HapticFeedbackHelper.performTick(context)
                        onClick()
                    },
                    modifier = Modifier.testTag(testTagName)
                ) {
                    androidx.compose.material3.Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = contentDescription,
                        tint = iconTint
                    )
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = unreadCount > 0,
                enter = androidx.compose.animation.scaleIn(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                ) + androidx.compose.animation.fadeIn(tween(140)),
                exit = androidx.compose.animation.scaleOut(tween(110)) + androidx.compose.animation.fadeOut(tween(110))
            ) {
                Box(
                    modifier = Modifier
                        .size(if (unreadCount > 9) 22.dp else 19.dp)
                        .background(accentColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.material3.Text(
                        text = if (unreadCount > 99) "99+" else unreadCount.toString(),
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                    )
                }
            }
        }
    }
}
