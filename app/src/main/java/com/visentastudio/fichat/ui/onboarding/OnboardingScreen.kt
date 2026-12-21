package com.visentastudio.fichat.ui.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.visentastudio.fichat.R
import com.visentastudio.fichat.ui.localization.LanguageManager
import com.visentastudio.fichat.ui.localization.LanguagePickerDialog
import com.visentastudio.fichat.ui.localization.LocalAppStrings
import com.visentastudio.fichat.ui.theme.FiBackground
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiButtonContainer
import com.visentastudio.fichat.ui.theme.FiButtonContent
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiSurfaceVariant
import com.visentastudio.fichat.ui.theme.FiTypography
import com.visentastudio.fichat.ui.theme.IosSystemBlue

@Composable
fun OnboardingScreen(
    selectedLanguageCode: String = LanguageManager.SYSTEM_CODE,
    onSelectLanguage: (String) -> Unit = {},
    onRequestPermissions: (onComplete: () -> Unit) -> Unit,
    onOpenSettings: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onFinishOnboarding: () -> Unit
) {
    val strings = LocalAppStrings.current
    var showProminentDisclosure by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    val activeLanguage = remember(selectedLanguageCode) { LanguageManager.findLanguage(selectedLanguageCode) }

    if (showLanguageDialog) {
        LanguagePickerDialog(
            selectedLanguageCode = selectedLanguageCode,
            onSelectLanguage = onSelectLanguage,
            onDismissRequest = { showLanguageDialog = false }
        )
    }

    if (showProminentDisclosure) {
        com.visentastudio.fichat.ui.components.ProminentDisclosureDialog(
            onAgree = {
                showProminentDisclosure = false
                onRequestPermissions {
                    onFinishOnboarding()
                }
            },
            onDismiss = {
                showProminentDisclosure = false
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FiBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 480.dp)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar with Language Picker pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { showLanguageDialog = true },
                    shape = RoundedCornerShape(24.dp),
                    color = FiSurface,
                    border = androidx.compose.foundation.BorderStroke(0.5.dp, FiBorder),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("onboarding_language_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = strings.appLanguage,
                            tint = IosSystemBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = activeLanguage.nativeName,
                            style = FiTypography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = FiPrimary,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(12.dp))

                val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
                val logoRes = if (isDark) R.drawable.white else R.drawable.black

                Image(
                    painter = painterResource(id = logoRes),
                    contentDescription = "FiChat Logo",
                    modifier = Modifier.size(80.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = strings.chatsTitle,
                    style = FiTypography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    color = FiPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = strings.splashTagline,
                    style = FiTypography.bodyMedium,
                    color = FiSecondaryText,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(28.dp))

                // Feature Highlights (Clean & Monochrome)
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FeatureHighlightRow(
                        icon = Icons.AutoMirrored.Filled.Chat,
                        title = strings.onboardingTitle1,
                        description = strings.onboardingDesc1
                    )

                    FeatureHighlightRow(
                        icon = Icons.Default.Security,
                        title = strings.onboardingTitle4,
                        description = strings.onboardingDesc4
                    )

                    FeatureHighlightRow(
                        icon = Icons.Default.Radio,
                        title = strings.onboardingTitle3,
                        description = strings.onboardingDesc3
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Permissions Notice Card
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(1.dp, RoundedCornerShape(18.dp))
                        .clip(RoundedCornerShape(18.dp))
                        .border(0.5.dp, FiBorder, RoundedCornerShape(18.dp)),
                    color = FiSurface
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.disclosureTitle.uppercase(),
                                style = FiTypography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = FiSecondaryText,
                                fontSize = 11.sp,
                                letterSpacing = 0.5.sp
                            )

                            Text(
                                text = strings.profileTitle,
                                style = FiTypography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = FiPrimary,
                                fontSize = 11.sp,
                                modifier = Modifier.clickable { onOpenSettings() }
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        PermissionSummaryRow(title = strings.disclosureBleTitle, desc = strings.disclosureBleDesc)
                        PermissionSummaryRow(title = strings.disclosureLocationTitle, desc = strings.disclosureLocationDesc)
                        PermissionSummaryRow(title = strings.disclosureAudioTitle, desc = strings.disclosureAudioDesc)
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }

            // Bottom Fixed Action Area
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                androidx.compose.material3.OutlinedButton(
                    onClick = onGoogleSignIn,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("onboarding_google_signin_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = FiSurface,
                        contentColor = FiPrimary
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, FiBorder)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_google),
                        contentDescription = "Google Logo",
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = strings.signInWithGoogle,
                        style = FiTypography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = FiPrimary,
                        fontSize = 15.sp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = { showProminentDisclosure = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("onboarding_get_started_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FiButtonContainer,
                        contentColor = FiButtonContent
                    )
                ) {
                    Text(
                        text = strings.getStarted,
                        style = FiTypography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = FiButtonContent,
                        fontSize = 15.sp
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                TextButton(
                    onClick = { onFinishOnboarding() },
                    modifier = Modifier.testTag("onboarding_skip_button")
                ) {
                    Text(
                        text = strings.continueOffline,
                        style = FiTypography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = FiSecondaryText,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun FeatureHighlightRow(
    icon: ImageVector,
    title: String,
    description: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(FiSurfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = FiPrimary,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = FiTypography.titleMedium,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = FiPrimary
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = description,
                style = FiTypography.bodySmall,
                color = FiSecondaryText,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
private fun PermissionSummaryRow(
    title: String,
    desc: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = FiPrimary,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = title,
                style = FiTypography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = FiPrimary
            )
            Text(
                text = desc,
                style = FiTypography.labelSmall,
                fontSize = 10.sp,
                color = FiSecondaryText
            )
        }
    }
}
