package com.visentastudio.fichat.ui.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.visentastudio.fichat.R
import com.visentastudio.fichat.ui.components.ProminentDisclosureDialog
import com.visentastudio.fichat.ui.localization.CountryFlagIcon
import com.visentastudio.fichat.ui.localization.LanguageManager
import com.visentastudio.fichat.ui.localization.LanguagePickerDialog
import com.visentastudio.fichat.ui.localization.LocalAppStrings
import com.visentastudio.fichat.ui.theme.FiBackground
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiButtonContainer
import com.visentastudio.fichat.ui.theme.FiButtonContent
import com.visentastudio.fichat.ui.theme.FiMeshConnected
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiTypography
import com.visentastudio.fichat.ui.theme.MeshCobalt
import com.visentastudio.fichat.ui.theme.SosCrimson
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class WelcomeSlide(
    val eyebrow: String,
    val title: String,
    val description: String,
    val accent: Color
)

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
    val ts = com.visentastudio.fichat.ui.localization.LocalToolsStrings.current
    val scope = rememberCoroutineScope()
    var showProminentDisclosure by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var userInteracted by remember { mutableStateOf(false) }
    val activeLanguage = remember(selectedLanguageCode) { LanguageManager.findLanguage(selectedLanguageCode) }

    val slides = remember(strings, ts) {
        listOf(
            WelcomeSlide(
                eyebrow = ts.eyebrowMesh,
                title = strings.onboardingTitle1,
                description = strings.onboardingDesc1,
                accent = FiMeshConnected
            ),
            WelcomeSlide(
                eyebrow = ts.eyebrowHybrid,
                title = strings.onboardingTitle2,
                description = strings.onboardingDesc2,
                accent = MeshCobalt
            ),
            WelcomeSlide(
                eyebrow = ts.eyebrowPrivacy,
                title = strings.onboardingTitle4,
                description = strings.onboardingDesc4,
                accent = FiMeshConnected
            ),
            WelcomeSlide(
                eyebrow = ts.eyebrowEmergency,
                title = strings.onboardingTitle3,
                description = strings.onboardingDesc3,
                accent = SosCrimson
            )
        )
    }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { slides.size })
    val isDragged by pagerState.interactionSource.collectIsDraggedAsState()

    LaunchedEffect(isDragged) {
        if (isDragged) userInteracted = true
    }

    // Gentle auto-advance until the user drags/taps manually
    LaunchedEffect(userInteracted, showProminentDisclosure, showLanguageDialog) {
        while (!userInteracted && !showProminentDisclosure && !showLanguageDialog) {
            delay(4500L)
            if (!userInteracted && !showProminentDisclosure && !showLanguageDialog) {
                val nextPage = (pagerState.currentPage + 1) % slides.size
                pagerState.animateScrollToPage(nextPage)
            }
        }
    }

    val activeAccent by animateColorAsState(
        targetValue = slides[pagerState.currentPage].accent,
        animationSpec = tween(durationMillis = 450),
        label = "welcome_accent"
    )

    if (showLanguageDialog) {
        LanguagePickerDialog(
            selectedLanguageCode = selectedLanguageCode,
            onSelectLanguage = onSelectLanguage,
            onDismissRequest = { showLanguageDialog = false }
        )
    }

    if (showProminentDisclosure) {
        ProminentDisclosureDialog(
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
            .background(FiBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        OnboardingAmbientBackdrop(accentColor = activeAccent)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: FiChat Brand Wordmark + Language Selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
                val logoRes = if (isDark) R.drawable.white else R.drawable.black

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = logoRes),
                        contentDescription = "FiChat Logo",
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "FiChat",
                        style = FiTypography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = FiPrimary,
                        letterSpacing = (-0.4).sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(activeAccent)
                    )
                }

                Surface(
                    onClick = { showLanguageDialog = true },
                    shape = RoundedCornerShape(24.dp),
                    color = FiSurface.copy(alpha = 0.94f),
                    border = BorderStroke(0.75.dp, FiBorder),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("onboarding_language_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CountryFlagIcon(
                            languageCode = activeLanguage.code,
                            size = 18.dp,
                            contentDescriptionText = strings.appLanguage
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = activeLanguage.nativeName,
                            style = FiTypography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = FiPrimary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Center Scroll-Safe Showcase Area
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxWidth()
                ) { page ->
                    val slide = slides[page]
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            when (page) {
                                0 -> MeshTopologyVisual()
                                1 -> HybridBridgeVisual()
                                2 -> E2eeShieldVisual()
                                else -> SosRadioVisual()
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // Eyebrow pill
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(slide.accent.copy(alpha = 0.13f))
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = slide.eyebrow,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = slide.accent,
                                letterSpacing = 1.2.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = slide.title,
                            style = FiTypography.headlineLarge,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 26.sp,
                            lineHeight = 32.sp,
                            color = FiPrimary,
                            textAlign = TextAlign.Center,
                            letterSpacing = (-0.5).sp
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = slide.description,
                            style = FiTypography.bodyMedium,
                            color = FiSecondaryText,
                            fontSize = 14.sp,
                            lineHeight = 21.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(max = 340.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Spring-animated Pill Page Indicators
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    slides.forEachIndexed { index, slide ->
                        val isSelected = pagerState.currentPage == index
                        val dotWidth by animateDpAsState(
                            targetValue = if (isSelected) 24.dp else 7.dp,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "pager_dot_width"
                        )
                        val dotColor by animateColorAsState(
                            targetValue = if (isSelected) slide.accent else FiBorder,
                            animationSpec = tween(durationMillis = 250),
                            label = "pager_dot_color"
                        )
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable {
                                    userInteracted = true
                                    scope.launch { pagerState.animateScrollToPage(index) }
                                }
                                .padding(horizontal = 4.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(dotWidth)
                                    .height(7.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Compact Permissions Summary Strip (opens full Prominent Disclosure dialog or settings)
                CompactPermissionStrip(
                    title = "${strings.disclosureTitle} • ${strings.disclosureBleTitle}",
                    onClick = { showProminentDisclosure = true },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("onboarding_permissions_strip")
                )
            }

            // Bottom Fixed Action Area
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Button(
                    onClick = { showProminentDisclosure = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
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
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = FiButtonContent,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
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
                    border = BorderStroke(1.dp, FiBorder)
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
                        fontWeight = FontWeight.SemiBold,
                        color = FiPrimary,
                        fontSize = 14.5.sp
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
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
                    Text(
                        text = "•",
                        color = FiBorder,
                        fontSize = 12.sp
                    )
                    TextButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("onboarding_settings_button")
                    ) {
                        Text(
                            text = strings.profileTitle,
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
}
