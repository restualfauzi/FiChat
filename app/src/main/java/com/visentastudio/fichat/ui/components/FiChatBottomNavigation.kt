package com.visentastudio.fichat.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.visentastudio.fichat.ui.localization.LocalAppStrings
import com.visentastudio.fichat.ui.navigation.BottomNavItem
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface

@Composable
fun FiChatBottomNavigation(
    currentRoute: String,
    onItemSelected: (BottomNavItem) -> Unit,
    chatBadgeCount: Int = 0,
    activeUsersBadgeCount: Int = 0,
    userPhotoUrl: String? = null,
    userName: String = "",
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val strings = LocalAppStrings.current
    val activeColor = FiPrimary

    // Apple Liquid Glass Floating Navigation Bar (Monochrome Gray & White Aesthetic)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(32.dp),
                    spotColor = Color.Black.copy(alpha = 0.25f)
                )
                .clip(RoundedCornerShape(32.dp))
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.55f),
                            FiBorder.copy(alpha = 0.30f),
                            activeColor.copy(alpha = 0.15f)
                        )
                    ),
                    shape = RoundedCornerShape(32.dp)
                ),
            color = FiSurface.copy(alpha = 0.82f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.12f),
                                Color.Transparent
                            )
                        )
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BottomNavItem.items.forEach { item ->
                        val selected = currentRoute == item.route
                        val label = when (item) {
                            BottomNavItem.Chat -> strings.navChats
                            BottomNavItem.ActiveUsers -> strings.navUsers
                            BottomNavItem.Maps -> strings.navMap
                            BottomNavItem.Tools -> strings.navTools
                            BottomNavItem.Profile -> strings.navProfile
                        }

                        val interactionSource = remember { MutableInteractionSource() }
                        val isPressed by interactionSource.collectIsPressedAsState()

                        // Spring press-scale + subtle selected lift
                        val scaleState by animateFloatAsState(
                            targetValue = when {
                                isPressed -> 0.92f
                                selected -> 1.04f
                                else -> 1.0f
                            },
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "liquidScale"
                        )

                        val itemColor by animateColorAsState(
                            targetValue = if (selected) activeColor else FiSecondaryText,
                            animationSpec = tween(durationMillis = 160),
                            label = "itemColor"
                        )

                        // Liquid Glass Lens Capsule (Monochrome Gray & White)
                        Box(
                            modifier = Modifier
                                .scale(scaleState)
                                .clip(RoundedCornerShape(22.dp))
                                .background(
                                    if (selected) {
                                        Brush.verticalGradient(
                                            listOf(
                                                activeColor.copy(alpha = 0.16f),
                                                activeColor.copy(alpha = 0.05f)
                                            )
                                        )
                                    } else {
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color.Transparent)
                                        )
                                    }
                                )
                                .border(
                                    width = if (selected) 1.dp else 0.dp,
                                    brush = if (selected) {
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.White.copy(alpha = 0.50f),
                                                activeColor.copy(alpha = 0.25f)
                                            )
                                        )
                                    } else {
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color.Transparent)
                                        )
                                    },
                                    shape = RoundedCornerShape(22.dp)
                                )
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null
                                ) {
                                    com.visentastudio.fichat.ui.tools.HapticFeedbackHelper.performTick(context)
                                    onItemSelected(item)
                                }
                                .padding(horizontal = 13.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                val badgeCount = when (item) {
                                    BottomNavItem.Chat -> chatBadgeCount
                                    BottomNavItem.ActiveUsers -> activeUsersBadgeCount
                                    else -> 0
                                }
                                Box {
                                    if (item == BottomNavItem.Profile && !userPhotoUrl.isNullOrBlank()) {
                                        UserAvatar(
                                            name = userName.ifBlank { label },
                                            avatarUrl = userPhotoUrl,
                                            identifier = userName,
                                            modifier = Modifier
                                                .size(22.dp)
                                                .border(
                                                    width = if (selected) 1.5.dp else 0.75.dp,
                                                    color = if (selected) activeColor else FiBorder,
                                                    shape = androidx.compose.foundation.shape.CircleShape
                                                ),
                                            fontSize = 10.sp
                                        )
                                    } else if (item.iconVector != null) {
                                        Icon(
                                            imageVector = item.iconVector,
                                            contentDescription = label,
                                            tint = itemColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    } else if (item.iconResId != null) {
                                        Icon(
                                            painter = androidx.compose.ui.res.painterResource(id = item.iconResId),
                                            contentDescription = label,
                                            tint = itemColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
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
                                            .padding(start = 10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(if (badgeCount > 9) 16.dp else 14.dp)
                                                .clip(androidx.compose.foundation.shape.CircleShape)
                                                .background(Color(0xFFFF3B30)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (badgeCount > 9) "9+" else badgeCount.toString(),
                                                color = Color.White,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = label,
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = itemColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
