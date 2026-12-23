package com.visentastudio.fichat.ui.subscription

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.visentastudio.fichat.R
import com.visentastudio.fichat.data.billing.BillingUiState
import com.visentastudio.fichat.data.billing.SubscriptionPlan
import com.visentastudio.fichat.ui.theme.FiBackground
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiButtonContainer
import com.visentastudio.fichat.ui.theme.FiButtonContent
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiSurfaceVariant
import com.visentastudio.fichat.ui.theme.IosSystemRed

@Composable
fun FiChatPaywallDialog(
    billingState: BillingUiState,
    languageCode: String,
    highlightNotice: String? = null,
    onDismiss: () -> Unit,
    onSubscribe: (Activity, SubscriptionPlan) -> Unit,
    onRestorePurchases: () -> Unit,
    rewardedAdState: com.visentastudio.fichat.data.ads.RewardedAdState = com.visentastudio.fichat.data.ads.RewardedAdState(),
    onWatchRewardedAd: (Activity) -> Unit = {}
) {
    val strings = remember(languageCode) { subscriptionStringsFor(languageCode) }
    val rewardedStrings = remember(languageCode) {
        com.visentastudio.fichat.ui.localization.rewardedAdStringsFor(languageCode)
    }
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var selectedPlan by remember { mutableStateOf(SubscriptionPlan.YEARLY) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .border(1.dp, FiBorder, RoundedCornerShape(28.dp))
                    .testTag("fichat_pro_paywall_dialog"),
                color = FiBackground
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                ) {
                    // Monochrome Grainy Gradient Hero Banner
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(216.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.bg_pro_banner),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Soft dark-to-background gradient fade for crisp legibility & seamless blend
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to Color.Black.copy(alpha = 0.28f),
                                        0.42f to Color.Black.copy(alpha = 0.42f),
                                        0.78f to Color.Black.copy(alpha = 0.68f),
                                        1.0f to FiBackground
                                    )
                                )
                        )

                        // Extra subtle bottom feather so banner melts cleanly into white/dark body
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Transparent, FiBackground)
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Top Bar: Brand pill + Close button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.Black.copy(alpha = 0.45f),
                                    modifier = Modifier.border(
                                        width = 0.8.dp,
                                        color = Color.White.copy(alpha = 0.28f),
                                        shape = RoundedCornerShape(50)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (billingState.isPremium) Icons.Default.Verified else Icons.Default.WorkspacePremium,
                                            contentDescription = strings.proBadge,
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = strings.proBadge.uppercase(),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 1.2.sp,
                                            color = Color.White
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.36f))
                                        .border(0.8.dp, Color.White.copy(alpha = 0.24f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    IconButton(
                                        onClick = onDismiss,
                                        modifier = Modifier.testTag("paywall_close_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = strings.closeContentDescription,
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            // Hero Headline & Subtitle
                            Column(
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(bottom = 14.dp, end = 8.dp)
                            ) {
                                Text(
                                    text = if (billingState.isPremium) strings.activeTitle else strings.brandTitle,
                                    fontSize = 27.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.5).sp,
                                    color = Color.White
                                )
                                Text(
                                    text = if (billingState.isPremium) strings.activeSubtitle else strings.brandSubtitle,
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp,
                                    color = Color.White.copy(alpha = 0.90f),
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Body Content
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (!highlightNotice.isNullOrBlank() && !billingState.isPremium) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = FiSurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, FiBorder, RoundedCornerShape(14.dp))
                            ) {
                                Text(
                                    text = highlightNotice,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = FiPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }

                        // Plan Selection Cards (1 Month, 3 Months, 1 Year)
                        if (!billingState.isPremium) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SubscriptionPlan.entries.forEach { plan ->
                                    val liveOffer = billingState.resolvedOffers[plan]
                                    val displayPrice = liveOffer?.formattedPrice ?: plan.fallbackPrice(strings)
                                    val isSelected = selectedPlan == plan

                                    SubscriptionPlanCard(
                                        plan = plan,
                                        title = plan.displayTitle(strings),
                                        price = displayPrice,
                                        periodSuffix = plan.periodSuffix(strings),
                                        badgeText = when (plan) {
                                            SubscriptionPlan.YEARLY -> "${strings.bestValueBadge} • ${strings.saveBadge(plan.savingsPercent ?: 45)}"
                                            SubscriptionPlan.QUARTERLY -> strings.saveBadge(plan.savingsPercent ?: 20)
                                            SubscriptionPlan.MONTHLY -> null
                                        },
                                        isSelected = isSelected,
                                        onSelect = { selectedPlan = plan }
                                    )
                                }
                            }
                        } else {
                            val activePlan = SubscriptionPlan.fromPlanId(billingState.activePlanId)
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = FiSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.5.dp, FiPrimary, RoundedCornerShape(18.dp))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = strings.activeTitle,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = FiPrimary
                                        )
                                        Text(
                                            text = if (!billingState.hasPaidSubscription && billingState.isRewardedPassActive) {
                                                val remaining = (billingState.rewardedProExpiryMs - System.currentTimeMillis()).coerceAtLeast(0L)
                                                "${rewardedStrings.rewardedPassActiveLabel} • ${rewardedStrings.formatRemaining(remaining)}"
                                            } else {
                                                activePlan?.displayTitle(strings) ?: strings.proBadge
                                            },
                                            fontSize = 12.5.sp,
                                            color = FiSecondaryText
                                        )
                                    }
                                    FiChatProActiveBadge(label = strings.proBadge)
                                }
                            }
                        }

                        // Feature Benefits List
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = FiSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, FiBorder, RoundedCornerShape(18.dp))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = strings.benefitsTitle.uppercase(),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    color = FiSecondaryText
                                )
                                strings.benefits.forEachIndexed { index, (title, desc) ->
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(FiButtonContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = FiButtonContent,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = title,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = FiPrimary
                                            )
                                            Text(
                                                text = desc,
                                                fontSize = 11.5.sp,
                                                lineHeight = 16.sp,
                                                color = FiSecondaryText
                                            )
                                        }
                                    }
                                    if (index < strings.benefits.lastIndex) {
                                        HorizontalDivider(
                                            color = FiBorder.copy(alpha = 0.55f),
                                            thickness = 0.5.dp
                                        )
                                    }
                                }
                            }
                        }

                        // Status / Error Banner
                        if (!billingState.statusMessage.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (billingState.isStatusError) IosSystemRed.copy(alpha = 0.10f) else FiSurfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = billingState.statusMessage,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    color = if (billingState.isStatusError) IosSystemRed else FiPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }

                        // Primary CTA
                        if (!billingState.isPremium) {
                            Button(
                                onClick = {
                                    if (activity != null) {
                                        onSubscribe(activity, selectedPlan)
                                    }
                                },
                                enabled = !billingState.isProcessingPurchase && activity != null,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = FiButtonContainer,
                                    contentColor = FiButtonContent
                                ),
                                contentPadding = PaddingValues(vertical = 15.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("paywall_subscribe_button")
                            ) {
                                if (billingState.isProcessingPurchase) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = FiButtonContent
                                    )
                                } else {
                                    val priceText = billingState.resolvedOffers[selectedPlan]?.formattedPrice
                                        ?: selectedPlan.fallbackPrice(strings)
                                    Text(
                                        text = "${strings.subscribeCta} • ${selectedPlan.displayTitle(strings)} ($priceText)",
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        } else if (billingState.hasPaidSubscription) {
                            OutlinedButton(
                                onClick = {
                                    val playUri = Uri.parse(
                                        "https://play.google.com/store/account/subscriptions?package=${context.packageName}"
                                    )
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, playUri))
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(vertical = 13.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("paywall_manage_play_button")
                            ) {
                                Text(
                                    text = strings.manageInPlayStore,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = FiPrimary
                                )
                            }
                        }

                        // Strictly opt-in Rewarded Ad option (hidden for paid Play Store subscribers)
                        if (!billingState.hasPaidSubscription) {
                            val hasQuota = billingState.remainingDailyRewards > 0
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                HorizontalDivider(modifier = Modifier.weight(1f), color = FiBorder, thickness = 0.5.dp)
                                Text(
                                    text = rewardedStrings.orDivider,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = FiSecondaryText
                                )
                                HorizontalDivider(modifier = Modifier.weight(1f), color = FiBorder, thickness = 0.5.dp)
                            }

                            OutlinedButton(
                                onClick = {
                                    if (activity != null && hasQuota) {
                                        onWatchRewardedAd(activity)
                                    }
                                },
                                enabled = hasQuota && !rewardedAdState.isShowing && activity != null,
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(vertical = 13.dp, horizontal = 14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("paywall_watch_rewarded_ad_button")
                            ) {
                                if (hasQuota && rewardedAdState.isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = FiPrimary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = rewardedStrings.watchAdLoading,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = FiPrimary
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayCircle,
                                        contentDescription = null,
                                        tint = if (hasQuota) FiPrimary else FiSecondaryText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = when {
                                            !hasQuota -> rewardedStrings.dailyLimitReached
                                            billingState.isRewardedPassActive -> rewardedStrings.extendPassCta
                                            else -> rewardedStrings.watchAdCta
                                        },
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (hasQuota) FiPrimary else FiSecondaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Text(
                                text = rewardedStrings.quotaLine(
                                    remaining = billingState.remainingDailyRewards,
                                    max = billingState.maxDailyRewards,
                                    languageCode = languageCode
                                ),
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                color = FiSecondaryText,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Restore Purchases
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            TextButton(
                                onClick = onRestorePurchases,
                                modifier = Modifier.testTag("paywall_restore_button")
                            ) {
                                Text(
                                    text = strings.restorePurchases,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = FiSecondaryText
                                )
                            }
                        }

                        // Auto-renew legal disclosure
                        Text(
                            text = strings.playStoreDisclaimer,
                            fontSize = 10.5.sp,
                            lineHeight = 15.sp,
                            color = FiSecondaryText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SubscriptionPlanCard(
    plan: SubscriptionPlan,
    title: String,
    price: String,
    periodSuffix: String,
    badgeText: String?,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) FiPrimary else FiBorder,
        animationSpec = tween(durationMillis = 180),
        label = "plan_border"
    )
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) FiSurfaceVariant else FiSurface,
        animationSpec = tween(durationMillis = 180),
        label = "plan_bg"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable { onSelect() }
            .testTag("paywall_plan_${plan.planId}"),
        color = containerColor
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 15.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = title,
                    tint = if (isSelected) FiPrimary else FiSecondaryText,
                    modifier = Modifier.size(22.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = FiPrimary
                        )
                        if (!badgeText.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (plan == SubscriptionPlan.YEARLY) FiButtonContainer else FiBackground)
                                    .border(
                                        width = if (plan == SubscriptionPlan.YEARLY) 0.dp else 1.dp,
                                        color = FiBorder,
                                        shape = RoundedCornerShape(50)
                                    )
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = badgeText,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (plan == SubscriptionPlan.YEARLY) FiButtonContent else FiPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Text(
                        text = periodSuffix,
                        fontSize = 11.5.sp,
                        color = FiSecondaryText
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = price,
                fontSize = 16.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = FiPrimary
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
