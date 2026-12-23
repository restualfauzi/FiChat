package com.visentastudio.fichat.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.visentastudio.fichat.ui.localization.LocalAppStrings
import com.visentastudio.fichat.ui.theme.FiBackground
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiButtonContainer
import com.visentastudio.fichat.ui.theme.FiButtonContent
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiTypography
import com.visentastudio.fichat.ui.theme.IosSystemBlue

data class CoachMarkStep(
    val title: String,
    val description: String,
    val targetTab: Int, // 0 = Chats, 1 = Community, 2 = Tools, 3 = Maps, 4 = Profile
    val highlightName: String
)

@Composable
fun CoachMarksOverlay(
    onComplete: () -> Unit,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val helpStrings = com.visentastudio.fichat.ui.localization.LocalHelpContentStrings.current
    val steps = remember(helpStrings) {
        helpStrings.tourSteps.map { step ->
            CoachMarkStep(
                title = step.title,
                description = step.description,
                targetTab = step.targetTab,
                highlightName = step.badgeLabel
            )
        }
    }

    var currentStepIndex by remember { mutableIntStateOf(0) }
    val safeStepIndex = currentStepIndex.coerceIn(0, (steps.size - 1).coerceAtLeast(0))
    val currentStep = steps[safeStepIndex]

    // Automatically switch active navigation tab to match step
    androidx.compose.runtime.LaunchedEffect(safeStepIndex) {
        onTabSelected(currentStep.targetTab)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f))
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Spotlight Glass Card at Bottom
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .shadow(16.dp, RoundedCornerShape(24.dp))
                .clip(RoundedCornerShape(24.dp))
                .border(0.5.dp, FiBorder, RoundedCornerShape(24.dp)),
            color = FiSurface
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.Start
            ) {
                // Step Indicator Badge, Feature Pill & Close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(IosSystemBlue.copy(alpha = 0.15f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${safeStepIndex + 1} / ${steps.size}",
                                style = FiTypography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = IosSystemBlue,
                                fontSize = 11.sp,
                                letterSpacing = 0.5.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(FiPrimary.copy(alpha = 0.08f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = currentStep.highlightName,
                                style = FiTypography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = FiPrimary,
                                fontSize = 11.sp
                            )
                        }
                    }

                    IconButton(
                        onClick = onComplete
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = strings.coachSkip,
                            tint = FiSecondaryText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Progress Dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    steps.indices.forEach { index ->
                        val isActive = index == safeStepIndex
                        Box(
                            modifier = Modifier
                                .height(5.dp)
                                .width(if (isActive) 18.dp else 6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    if (isActive) IosSystemBlue
                                    else if (index < safeStepIndex) IosSystemBlue.copy(alpha = 0.45f)
                                    else FiBorder
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = currentStep.title,
                    style = FiTypography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = FiPrimary
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = currentStep.description,
                    style = FiTypography.bodyMedium,
                    color = FiSecondaryText,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Navigation Buttons (Prev / Next / Finish)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (currentStepIndex > 0) {
                        TextButton(
                            onClick = { currentStepIndex-- }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = strings.back,
                                tint = FiSecondaryText,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = strings.back,
                                style = FiTypography.bodyMedium,
                                color = FiSecondaryText,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                        TextButton(onClick = onComplete) {
                            Text(
                                text = strings.coachSkip,
                                style = FiTypography.bodyMedium,
                                color = FiSecondaryText
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (currentStepIndex < steps.size - 1) {
                                currentStepIndex++
                            } else {
                                onComplete()
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FiButtonContainer,
                            contentColor = FiButtonContent
                        )
                    ) {
                        Text(
                            text = if (currentStepIndex == steps.size - 1) strings.coachDone else strings.coachNext,
                            style = FiTypography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = FiButtonContent,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = if (currentStepIndex == steps.size - 1) Icons.Default.Check else Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = strings.coachNext,
                            tint = FiButtonContent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
