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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.visentastudio.fichat.R
import com.visentastudio.fichat.ui.theme.FiBackground
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiButtonContainer
import com.visentastudio.fichat.ui.theme.FiButtonContent
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiSurfaceVariant
import com.visentastudio.fichat.ui.theme.FiTypography

@Composable
fun OnboardingScreen(
    onRequestPermissions: (onComplete: () -> Unit) -> Unit,
    onOpenSettings: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onFinishOnboarding: () -> Unit
) {
    var showProminentDisclosure by remember { mutableStateOf(false) }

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
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(24.dp))

                val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
                val logoRes = if (isDark) R.drawable.white else R.drawable.black

                Image(
                    painter = painterResource(id = logoRes),
                    contentDescription = "FiChat Logo",
                    modifier = Modifier.size(80.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Welcome to FiChat",
                    style = FiTypography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    color = FiPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Decentralized Off-Grid Mesh Communication",
                    style = FiTypography.bodyMedium,
                    color = FiSecondaryText,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(32.dp))

                // Feature Highlights (Clean & Monochrome)
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FeatureHighlightRow(
                        icon = Icons.AutoMirrored.Filled.Chat,
                        title = "Offline Mesh Messaging",
                        description = "Chat directly with nearby devices over Bluetooth LE without cellular data or internet."
                    )

                    FeatureHighlightRow(
                        icon = Icons.Default.Security,
                        title = "Zero Server Tracking",
                        description = "100% private peer-to-peer architecture. No central servers, tracking, or data collection."
                    )

                    FeatureHighlightRow(
                        icon = Icons.Default.Radio,
                        title = "Realtime Radio Walkie-Talkie",
                        description = "Instant Push-To-Talk voice intercom and emergency beacon broadcasting."
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))

                // Permissions Notice Card (Simple & Monochrome)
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
                                text = "REQUIRED PERMISSIONS",
                                style = FiTypography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = FiSecondaryText,
                                fontSize = 11.sp,
                                letterSpacing = 0.5.sp
                            )

                            Text(
                                text = "Settings ⚙️",
                                style = FiTypography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = FiPrimary,
                                fontSize = 11.sp,
                                modifier = Modifier.clickable { onOpenSettings() }
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        PermissionSummaryRow(title = "Bluetooth LE & Nearby Devices", desc = "Discover & connect nearby mesh nodes")
                        PermissionSummaryRow(title = "Location Access", desc = "Required for Android Bluetooth scanning")
                        PermissionSummaryRow(title = "Notifications & Audio", desc = "Receive incoming messages & voice intercom")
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
                // Google Sign In Button
                androidx.compose.material3.OutlinedButton(
                    onClick = onGoogleSignIn,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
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
                        text = "Sign in with Google",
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
                        .height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FiButtonContainer,
                        contentColor = FiButtonContent
                    )
                ) {
                    Text(
                        text = "Get Started & Allow Permissions",
                        style = FiTypography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = FiButtonContent,
                        fontSize = 15.sp
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                TextButton(onClick = { onFinishOnboarding() }) {
                    Text(
                        text = "Skip to Main Screen",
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
