package com.visentastudio.fichat.ui.ai

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurfaceVariant
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

@Composable
fun OfflineAiTypingBubble(
    label: String,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "offline_ai_typing_bubble")
    val labelAlpha by transition.animateFloat(
        initialValue = 0.52f,
        targetValue = 0.96f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "typing_label_alpha"
    )

    Surface(
        modifier = modifier.testTag("offline_ai_typing_indicator"),
        shape = RoundedCornerShape(18.dp),
        color = FiSurfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OfflineAiTypingDots(
                dotSize = 7.dp,
                dotSpacing = 5.dp,
                bounceHeight = 4.5.dp
            )
            Text(
                text = label,
                fontSize = 13.sp,
                color = FiSecondaryText,
                modifier = Modifier.alpha(labelAlpha)
            )
        }
    }
}

@Composable
fun OfflineAiStreamingText(
    text: String,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "offline_ai_streaming_cursor")
    val cursorAlpha by transition.animateFloat(
        initialValue = 0.18f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cursor_alpha"
    )

    val primaryColor = FiPrimary
    val codeBgColor = FiSurfaceVariant.copy(alpha = 0.72f)
    val formattedBody = androidx.compose.runtime.remember(text, primaryColor, codeBgColor) {
        buildMarkdownAnnotatedString(text, primaryColor, codeBgColor)
    }
    val annotated = buildAnnotatedString {
        append(formattedBody)
        append(" ")
        withStyle(SpanStyle(color = primaryColor.copy(alpha = cursorAlpha))) {
            append("●")
        }
    }

    Column(
        modifier = modifier.testTag("offline_ai_streaming_indicator"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = annotated,
            color = FiPrimary,
            fontSize = 15.sp,
            lineHeight = 23.sp
        )
        OfflineAiTypingDots(
            dotSize = 5.dp,
            dotSpacing = 4.dp,
            bounceHeight = 2.5.dp,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
fun OfflineAiTypingDots(
    dotSize: Dp = 7.dp,
    dotSpacing: Dp = 5.dp,
    bounceHeight: Dp = 4.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "offline_ai_typing_wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(dotSpacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(3) { index ->
            // Smooth staggered wave envelope per dot (0f..1f) for natural organic bounce
            val angle = (phase * 2.0 * PI) - (index * 0.85)
            val rawWave = ((sin(angle) + 1.0) / 2.0).toFloat()
            val easedWave = rawWave.pow(2.2f)

            val verticalOffset = -bounceHeight * easedWave
            val dotScale = 0.78f + (0.34f * easedWave)
            val dotAlpha = 0.30f + (0.70f * easedWave)

            Box(
                modifier = Modifier
                    .offset(y = verticalOffset)
                    .size(dotSize)
                    .scale(dotScale)
                    .alpha(dotAlpha)
                    .clip(CircleShape)
                    .background(FiPrimary)
            )
        }
    }
}
