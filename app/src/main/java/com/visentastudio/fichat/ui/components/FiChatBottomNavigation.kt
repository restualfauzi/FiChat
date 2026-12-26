package com.visentastudio.fichat.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.visentastudio.fichat.ui.localization.LocalAppStrings
import com.visentastudio.fichat.ui.navigation.BottomNavItem
import com.visentastudio.fichat.ui.theme.FiBackground
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiButtonContainer
import com.visentastudio.fichat.ui.theme.FiButtonContent
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import kotlin.math.abs

@Composable
fun FiChatBottomNavigation(
    currentRoute: String,
    onItemSelected: (BottomNavItem) -> Unit,
    chatBadgeCount: Int = 0,
    activeUsersBadgeCount: Int = 0,
    userPhotoUrl: String? = null,
    userName: String = "",
    pagePosition: Float? = null,
    visible: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val isDark = FiBackground.luminance() < 0.5f
    val pillContainerColor = FiButtonContainer
    val pillContentColor = FiButtonContent
    val navSurfaceColor = FiSurface.copy(alpha = if (isDark) 0.94f else 0.96f)
    val navItems = BottomNavItem.items
    val selectedIndex = navItems.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)

    val animatedFallbackPosition by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "navPillFallbackPos"
    )
    val effectivePosition = (pagePosition ?: animatedFallbackPosition)
        .coerceIn(0f, (navItems.size - 1).coerceAtLeast(0).toFloat())
    val motionFraction = abs(effectivePosition - kotlin.math.round(effectivePosition))

    // High-Contrast Solid Monochrome Floating Capsule Navigation Bar
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            initialOffsetY = { it },
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        ) + fadeIn(tween(180)),
        exit = slideOutVertically(
            targetOffsetY = { it },
            animationSpec = tween(200)
        ) + fadeOut(tween(160)),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 540.dp)
                    .shadow(
                        elevation = if (isDark) 12.dp else 8.dp,
                        shape = RoundedCornerShape(30.dp),
                        spotColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.14f)
                    ),
                shape = RoundedCornerShape(30.dp),
                color = navSurfaceColor,
                border = BorderStroke(
                    width = 0.75.dp,
                    color = FiBorder.copy(alpha = if (isDark) 0.55f else 0.72f)
                )
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 5.dp, vertical = 5.dp)
                ) {
                    val slotWidth = maxWidth / navItems.size.coerceAtLeast(1)

                    // Continuous Sliding Solid Monochrome Capsule (Inverted High-Contrast)
                    Box(
                        modifier = Modifier
                            .offset(x = slotWidth * effectivePosition)
                            .width(slotWidth)
                            .height(52.dp)
                            .padding(horizontal = 2.dp)
                            .graphicsLayer {
                                scaleX = 1f + (motionFraction * 0.08f)
                                scaleY = 1f - (motionFraction * 0.03f)
                            }
                            .clip(RoundedCornerShape(26.dp))
                            .background(pillContainerColor)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        navItems.forEachIndexed { index, item ->
                            val proximity = (1f - abs(effectivePosition - index)).coerceIn(0f, 1f)
                            val selected = proximity > 0.5f
                            val label = when (item) {
                                BottomNavItem.Chat -> strings.navChats
                                BottomNavItem.ActiveUsers -> strings.navUsers
                                BottomNavItem.Maps -> strings.navMap
                                BottomNavItem.Tools -> strings.navTools
                                BottomNavItem.Profile -> strings.navProfile
                            }

                            val interactionSource = remember { MutableInteractionSource() }
                            val isPressed by interactionSource.collectIsPressedAsState()

                            val scaleState by animateFloatAsState(
                                targetValue = if (isPressed) 0.92f else 1.0f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                label = "navItemScale"
                            )

                            val itemColor by animateColorAsState(
                                targetValue = if (selected) pillContentColor else FiSecondaryText.copy(alpha = 0.86f),
                                animationSpec = tween(durationMillis = 150),
                                label = "navItemColor"
                            )

                            val badgeOutlineColor by animateColorAsState(
                                targetValue = if (selected) pillContainerColor else FiSurface,
                                animationSpec = tween(durationMillis = 150),
                                label = "navBadgeOutline"
                            )

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .scale(scaleState)
                                    .clip(RoundedCornerShape(26.dp))
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = null
                                    ) {
                                        com.visentastudio.fichat.ui.tools.HapticFeedbackHelper.performTick(context)
                                        onItemSelected(item)
                                    }
                                    .testTag("bottom_nav_${item.route}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    val badgeCount = when (item) {
                                        BottomNavItem.Chat -> chatBadgeCount
                                        BottomNavItem.ActiveUsers -> activeUsersBadgeCount
                                        else -> 0
                                    }
                                    Box(contentAlignment = Alignment.Center) {
                                        if (item == BottomNavItem.Profile && !userPhotoUrl.isNullOrBlank()) {
                                            UserAvatar(
                                                name = userName.ifBlank { label },
                                                avatarUrl = userPhotoUrl,
                                                identifier = userName,
                                                modifier = Modifier
                                                    .size(21.dp)
                                                    .border(
                                                        width = if (selected) 1.5.dp else 0.8.dp,
                                                        color = if (selected) pillContentColor else FiBorder,
                                                        shape = CircleShape
                                                    ),
                                                fontSize = 9.sp
                                            )
                                        } else if (item.iconVector != null) {
                                            Icon(
                                                imageVector = item.iconVector,
                                                contentDescription = label,
                                                tint = itemColor,
                                                modifier = Modifier.size(21.dp)
                                            )
                                        } else if (item.iconResId != null) {
                                            Icon(
                                                painter = painterResource(id = item.iconResId),
                                                contentDescription = label,
                                                tint = itemColor,
                                                modifier = Modifier.size(21.dp)
                                            )
                                        }

                                        // Crisp outlined notification badge
                                        androidx.compose.animation.AnimatedVisibility(
                                            visible = badgeCount > 0,
                                            enter = scaleIn(
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                                    stiffness = Spring.StiffnessMedium
                                                )
                                            ) + fadeIn(tween(150)),
                                            exit = scaleOut(tween(120)) + fadeOut(tween(120)),
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .offset(x = 8.dp, y = (-5).dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(if (badgeCount > 9) 17.dp else 15.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFFFF3B30))
                                                    .border(1.5.dp, badgeOutlineColor, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = if (badgeCount > 9) "9+" else badgeCount.toString(),
                                                    color = Color.White,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    lineHeight = 8.sp
                                                )
                                            }
                                        }
                                    }

                                    // Steady active label inside the solid monochrome capsule
                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = selected,
                                        enter = expandVertically(tween(150)) + fadeIn(tween(150)),
                                        exit = shrinkVertically(tween(120)) + fadeOut(tween(100))
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = itemColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(top = 2.dp)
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
