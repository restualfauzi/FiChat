package com.visentastudio.fichat.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.visentastudio.fichat.ui.localization.LocalAppStrings
import com.visentastudio.fichat.ui.localization.LocalHelpContentStrings
import com.visentastudio.fichat.ui.navigation.BottomNavItem
import com.visentastudio.fichat.ui.theme.FiBackground
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiButtonContainer
import com.visentastudio.fichat.ui.theme.FiButtonContent
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiSurfaceVariant
import com.visentastudio.fichat.ui.theme.FiTypography
import com.visentastudio.fichat.ui.tools.HapticFeedbackHelper

data class CoachMarkStep(
    val title: String,
    val description: String,
    val targetTab: Int, // 0 = Chat, 1 = ActiveUsers, 2 = Maps, 3 = Tools, 4 = Profile
    val highlightName: String
)

@Composable
fun CoachMarksOverlay(
    onComplete: () -> Unit,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val helpStrings = LocalHelpContentStrings.current
    val navItems = BottomNavItem.items
    val isDark = FiBackground.luminance() < 0.5f

    val steps = remember(helpStrings) {
        helpStrings.tourSteps.map { step ->
            CoachMarkStep(
                title = step.title,
                description = step.description,
                targetTab = step.targetTab.coerceIn(0, (navItems.size - 1).coerceAtLeast(0)),
                highlightName = step.badgeLabel
            )
        }
    }

    var currentStepIndex by remember { mutableIntStateOf(0) }
    val safeStepIndex = currentStepIndex.coerceIn(0, (steps.size - 1).coerceAtLeast(0))
    val currentStep = steps[safeStepIndex]
    val isLastStep = safeStepIndex == steps.size - 1
    val isPrivacyStep = safeStepIndex == 4 && currentStep.targetTab == 0

    // Keep live underlying screen synchronized with current tour step
    LaunchedEffect(safeStepIndex) {
        onTabSelected(currentStep.targetTab)
    }

    BackHandler {
        if (currentStepIndex > 0) {
            HapticFeedbackHelper.performTick(context)
            currentStepIndex--
        } else {
            onComplete()
        }
    }

    val spotlightPosition by animateFloatAsState(
        targetValue = currentStep.targetTab.toFloat(),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "tourSpotlightPosition"
    )

    val pulseTransition = rememberInfiniteTransition(label = "tourSpotlightPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tourPulseScale"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tourPulseAlpha"
    )

    val backdropColor = Color.Black.copy(alpha = if (isDark) 0.62f else 0.52f)
    val cardBorderColor = FiBorder.copy(alpha = if (isDark) 0.72f else 0.85f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backdropColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 540.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Sleek Monochrome Hairline Tour Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(26.dp),
                color = FiSurface,
                border = BorderStroke(0.75.dp, cardBorderColor),
                shadowElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 16.dp)
                ) {
                    // Header: Step Emblem + Feature Label + Counter + Close
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val emblemItem = navItems.getOrNull(currentStep.targetTab) ?: navItems.first()
                        Surface(
                            shape = CircleShape,
                            color = FiSurfaceVariant,
                            border = BorderStroke(0.6.dp, FiBorder),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                when {
                                    isPrivacyStep -> Icon(
                                        imageVector = Icons.Outlined.Lock,
                                        contentDescription = null,
                                        tint = FiPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    emblemItem.iconVector != null -> Icon(
                                        imageVector = emblemItem.iconVector,
                                        contentDescription = null,
                                        tint = FiPrimary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    emblemItem.iconResId != null -> Icon(
                                        painter = painterResource(id = emblemItem.iconResId),
                                        contentDescription = null,
                                        tint = FiPrimary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = FiSurfaceVariant,
                                border = BorderStroke(0.6.dp, FiBorder)
                            ) {
                                Text(
                                    text = currentStep.highlightName,
                                    style = FiTypography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = FiPrimary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = "${safeStepIndex + 1} / ${steps.size}",
                                style = FiTypography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Medium,
                                color = FiSecondaryText,
                                fontSize = 12.sp
                            )
                        }

                        IconButton(
                            onClick = onComplete,
                            modifier = Modifier.testTag("coach_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = strings.coachSkip,
                                tint = FiSecondaryText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Smooth Animated Step Content
                    AnimatedContent(
                        targetState = safeStepIndex,
                        transitionSpec = {
                            val forward = targetState >= initialState
                            val slideIn = slideInHorizontally(
                                animationSpec = tween(220, easing = FastOutSlowInEasing)
                            ) { if (forward) it / 5 else -it / 5 } + fadeIn(tween(180))
                            val slideOut = slideOutHorizontally(
                                animationSpec = tween(180, easing = FastOutSlowInEasing)
                            ) { if (forward) -it / 5 else it / 5 } + fadeOut(tween(140))
                            slideIn togetherWith slideOut
                        },
                        label = "tourStepContent",
                        modifier = Modifier.padding(end = 8.dp)
                    ) { index ->
                        val step = steps[index]
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = step.title,
                                style = FiTypography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = FiPrimary,
                                lineHeight = 23.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = step.description,
                                style = FiTypography.bodyMedium,
                                color = FiSecondaryText,
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Monochrome Segmented Progress Indicator
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        steps.indices.forEach { index ->
                            val isActive = index == safeStepIndex
                            val isCompleted = index < safeStepIndex
                            val segmentWeight by animateFloatAsState(
                                targetValue = if (isActive) 2.1f else 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                label = "tourSegmentWeight_$index"
                            )
                            val segmentColor by animateColorAsState(
                                targetValue = when {
                                    isActive -> FiPrimary
                                    isCompleted -> FiPrimary.copy(alpha = 0.35f)
                                    else -> FiBorder.copy(alpha = 0.7f)
                                },
                                animationSpec = tween(200),
                                label = "tourSegmentColor_$index"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(segmentWeight)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(segmentColor)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Navigation Controls Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (safeStepIndex > 0) {
                            TextButton(
                                onClick = {
                                    HapticFeedbackHelper.performTick(context)
                                    currentStepIndex--
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("coach_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = strings.back,
                                    tint = FiSecondaryText,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = strings.back,
                                    style = FiTypography.bodyMedium,
                                    color = FiSecondaryText,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                            }
                        } else {
                            TextButton(
                                onClick = onComplete,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("coach_skip_button")
                            ) {
                                Text(
                                    text = strings.coachSkip,
                                    style = FiTypography.bodyMedium,
                                    color = FiSecondaryText,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 14.sp
                                )
                            }
                        }

                        Button(
                            onClick = {
                                HapticFeedbackHelper.performTick(context)
                                if (isLastStep) {
                                    onComplete()
                                } else {
                                    currentStepIndex++
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FiButtonContainer,
                                contentColor = FiButtonContent
                            ),
                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("coach_next_button")
                        ) {
                            Text(
                                text = if (isLastStep) strings.coachDone else strings.coachNext,
                                style = FiTypography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = FiButtonContent,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = if (isLastStep) Icons.Default.Check else Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = FiButtonContent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Gliding Pointer Caret aligned over the active Bottom Capsule Tab
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 21.dp)
                    .height(10.dp)
            ) {
                val slotWidth = maxWidth / navItems.size.coerceAtLeast(1)
                val pointerWidth = 16.dp
                val pointerOffset by animateDpAsState(
                    targetValue = (slotWidth * (currentStep.targetTab + 0.5f)) - (pointerWidth / 2),
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "tourPointerOffset"
                )
                val pointerColor = FiSurface
                Canvas(
                    modifier = Modifier
                        .offset(x = pointerOffset)
                        .size(width = pointerWidth, height = 8.dp)
                ) {
                    val path = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(size.width, 0f)
                        lineTo(size.width / 2f, size.height)
                        close()
                    }
                    drawPath(path = path, color = pointerColor)
                }
            }

            // Interactive Tab Spotlight aligned pixel-for-pixel with FiChatBottomNavigation
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(29.dp),
                    color = Color(0xFF141416).copy(alpha = 0.84f),
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.16f)),
                    shadowElevation = 0.dp
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 5.dp, vertical = 5.dp)
                    ) {
                        val slotWidth = maxWidth / navItems.size.coerceAtLeast(1)

                        // Soft pulsing outer halo behind active tab spotlight
                        Box(
                            modifier = Modifier
                                .offset(x = slotWidth * spotlightPosition)
                                .width(slotWidth)
                                .height(48.dp)
                                .padding(horizontal = 2.dp)
                                .graphicsLayer {
                                    scaleX = pulseScale
                                    scaleY = pulseScale
                                    alpha = pulseAlpha
                                }
                                .clip(RoundedCornerShape(24.dp))
                                .border(1.2.dp, Color.White, RoundedCornerShape(24.dp))
                        )

                        // Active crisp spotlight capsule
                        Box(
                            modifier = Modifier
                                .offset(x = slotWidth * spotlightPosition)
                                .width(slotWidth)
                                .height(48.dp)
                                .padding(horizontal = 2.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(Color.White)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            navItems.forEachIndexed { index, item ->
                                val isSpotlighted = index == currentStep.targetTab
                                val tabLabel = when (item) {
                                    BottomNavItem.Chat -> strings.navChats
                                    BottomNavItem.ActiveUsers -> strings.navUsers
                                    BottomNavItem.Maps -> strings.navMap
                                    BottomNavItem.Tools -> strings.navTools
                                    BottomNavItem.Profile -> strings.navProfile
                                }
                                val iconTint by animateColorAsState(
                                    targetValue = if (isSpotlighted) Color(0xFF111113) else Color.White.copy(alpha = 0.55f),
                                    animationSpec = tween(160),
                                    label = "tourTabIconTint_$index"
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                        .semantics {
                                            this.contentDescription = tabLabel
                                            this.role = Role.Tab
                                            this.selected = isSpotlighted
                                        }
                                        .clickable {
                                            val targetStepIdx = steps.indexOfFirst { it.targetTab == index }
                                            if (targetStepIdx >= 0 && targetStepIdx != safeStepIndex) {
                                                HapticFeedbackHelper.performTick(context)
                                                currentStepIndex = targetStepIdx
                                            }
                                        }
                                        .testTag("coach_tab_${item.route}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (item.iconVector != null) {
                                        Icon(
                                            imageVector = item.iconVector,
                                            contentDescription = null,
                                            tint = iconTint,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    } else if (item.iconResId != null) {
                                        Icon(
                                            painter = painterResource(id = item.iconResId),
                                            contentDescription = null,
                                            tint = iconTint,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
