package com.visentastudio.fichat.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.visentastudio.fichat.R
import com.visentastudio.fichat.ui.localization.LocalAppStrings
import com.visentastudio.fichat.ui.theme.FiBackground
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiMeshConnected
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiTypography
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(
    onNavigateNext: () -> Unit
) {
    val strings = LocalAppStrings.current
    val ts = com.visentastudio.fichat.ui.localization.LocalToolsStrings.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val logoRes = if (isDark) R.drawable.white else R.drawable.black

    val alphaAnim = remember { Animatable(0f) }
    val logoScaleAnim = remember { Animatable(0.90f) }

    LaunchedEffect(Unit) {
        launch {
            alphaAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing)
            )
        }
        launch {
            logoScaleAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        delay(1900L)
        onNavigateNext()
    }

    val infiniteTransition = rememberInfiniteTransition(label = "splashMeshMotion")

    // Three staggered concentric radar pulse phases (0f..1f)
    val pulseA by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radarPulseA"
    )
    val pulseB = (pulseA + 0.33f) % 1f
    val pulseC = (pulseA + 0.66f) % 1f

    // Smooth sweeping indeterminate progress bar position
    val sweepProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "splashBarSweep"
    )

    // Subtle live status dot breathing animation
    val dotPulse by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "statusDotPulse"
    )

    val ringBaseColor = FiPrimary
    val trackColor = FiBorder.copy(alpha = if (isDark) 0.50f else 0.72f)
    val pillBorderColor = FiBorder.copy(alpha = if (isDark) 0.55f else 0.75f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FiBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp)
            .alpha(alphaAnim.value)
    ) {
        // Centered Brand Hero with delicate expanding mesh radar rings
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 64.dp)
        ) {
            Box(
                modifier = Modifier.size(220.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val minRadius = size.minDimension * 0.24f
                    val maxRadius = size.minDimension * 0.50f

                    // Subtle static inner guide circle
                    drawCircle(
                        color = ringBaseColor.copy(alpha = if (isDark) 0.08f else 0.06f),
                        radius = minRadius + (maxRadius - minRadius) * 0.22f,
                        center = center,
                        style = Stroke(width = 1.dp.toPx())
                    )

                    listOf(pulseA, pulseB, pulseC).forEach { phase ->
                        val radius = minRadius + (maxRadius - minRadius) * phase
                        val ringAlpha = (1f - phase) * (if (isDark) 0.22f else 0.14f)
                        drawCircle(
                            color = ringBaseColor.copy(alpha = ringAlpha),
                            radius = radius,
                            center = center,
                            style = Stroke(width = 1.15.dp.toPx())
                        )
                    }
                }

                // Clean circular emblem container holding the monochrome FiChat mark
                Surface(
                    shape = CircleShape,
                    color = FiSurface,
                    border = BorderStroke(0.75.dp, pillBorderColor),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .size(96.dp)
                        .scale(logoScaleAnim.value)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(id = logoRes),
                            contentDescription = "FiChat Logo",
                            modifier = Modifier.size(64.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "FiChat",
                style = FiTypography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 32.sp,
                letterSpacing = (-0.8).sp,
                color = FiPrimary
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = strings.splashTagline,
                style = FiTypography.bodyMedium,
                fontWeight = FontWeight.Normal,
                color = FiSecondaryText,
                fontSize = 13.5.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 280.dp)
            )
        }

        // Sleek Bottom-Anchored Mesh Scanning Status Strip (minimal hairline pill + sweeping bar)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .padding(bottom = 12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = FiSurface,
                border = BorderStroke(0.75.dp, pillBorderColor),
                shadowElevation = 0.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                ) {
                    Box(
                        modifier = Modifier.size(14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .scale(0.6f + 0.4f * dotPulse)
                                .alpha(0.32f * (1.25f - dotPulse).coerceIn(0f, 1f))
                                .clip(CircleShape)
                                .background(FiMeshConnected)
                        )
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(FiMeshConnected)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = strings.meshScanning,
                        style = FiTypography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                        color = FiPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Slim monochrome sweeping progress indicator
            Canvas(
                modifier = Modifier
                    .width(156.dp)
                    .height(2.5.dp)
            ) {
                val radius = CornerRadius(size.height / 2f, size.height / 2f)
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = radius
                )
                val barWidth = size.width * 0.36f
                val maxTravel = size.width - barWidth
                drawRoundRect(
                    color = ringBaseColor.copy(alpha = 0.85f),
                    topLeft = Offset(x = maxTravel * sweepProgress, y = 0f),
                    size = Size(width = barWidth, height = size.height),
                    cornerRadius = radius
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = ts.splashTakesSeconds,
                style = FiTypography.bodySmall,
                color = FiSecondaryText.copy(alpha = 0.82f),
                fontSize = 11.5.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = ts.splashPoweredBy,
                style = FiTypography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = FiSecondaryText.copy(alpha = 0.62f),
                fontSize = 11.sp,
                letterSpacing = 0.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
