package com.visentastudio.fichat.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SpatialAudioOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.visentastudio.fichat.data.media.VoiceFilterType
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurfaceVariant
import com.visentastudio.fichat.ui.theme.FiTypography
import com.visentastudio.fichat.ui.tools.HapticFeedbackHelper

fun voiceFilterIcon(filter: VoiceFilterType): ImageVector = when (filter) {
    VoiceFilterType.NORMAL -> Icons.Default.GraphicEq
    VoiceFilterType.RADIO -> Icons.Default.Radio
    VoiceFilterType.ROBOT -> Icons.Default.SmartToy
    VoiceFilterType.DEEP -> Icons.Default.RecordVoiceOver
    VoiceFilterType.CHIPMUNK -> Icons.Default.Mood
    VoiceFilterType.ECHO -> Icons.Default.SpatialAudioOff
    VoiceFilterType.MEGAPHONE -> Icons.Default.Campaign
}

/**
 * Tactile horizontal chip bar for choosing or switching real-time audio voice filters
 * in Chat Voice Notes and Walkie-Talkie PTT streams.
 */
@Composable
fun VoiceFilterChipBar(
    selectedFilter: VoiceFilterType,
    onSelectFilter: (VoiceFilterType) -> Unit,
    modifier: Modifier = Modifier,
    isLiveActive: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp)
) {
    val context = LocalContext.current

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(VoiceFilterType.entries, key = { it.id }) { filter ->
            val selected = filter == selectedFilter
            val accent = Color(filter.accentHex)

            val containerColor by animateColorAsState(
                targetValue = if (selected) accent.copy(alpha = 0.16f) else FiSurfaceVariant.copy(alpha = 0.72f),
                animationSpec = tween(180),
                label = "vf_bg_${filter.id}"
            )
            val borderColor by animateColorAsState(
                targetValue = if (selected) accent.copy(alpha = 0.75f) else FiBorder.copy(alpha = 0.7f),
                animationSpec = tween(180),
                label = "vf_border_${filter.id}"
            )
            val contentColor by animateColorAsState(
                targetValue = if (selected) accent else FiSecondaryText,
                animationSpec = tween(180),
                label = "vf_content_${filter.id}"
            )

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("voice_filter_${filter.id}")
                    .clip(RoundedCornerShape(16.dp))
                    .background(containerColor)
                    .border(
                        width = if (selected) 1.25.dp else 0.75.dp,
                        color = borderColor,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .bounceClick(
                        scaleDown = 0.94f,
                        showRipple = true,
                        onClick = {
                            HapticFeedbackHelper.performTick(context)
                            onSelectFilter(filter)
                        }
                    )
                    .padding(horizontal = 11.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (selected && isLiveActive && filter != VoiceFilterType.NORMAL) {
                        PulsingHaloDot(
                            color = accent,
                            size = 6.dp,
                            pulseActive = true
                        )
                    } else {
                        Icon(
                            imageVector = voiceFilterIcon(filter),
                            contentDescription = filter.displayName,
                            tint = contentColor,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = filter.shortLabel,
                        style = FiTypography.labelSmall,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) FiPrimary else FiSecondaryText,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Compact 48dp touch-target button to toggle the real-time voice effect bar in chat inputs.
 */
@Composable
fun VoiceFilterToggleButton(
    selectedFilter: VoiceFilterType,
    isExpanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isFilterArmed = selectedFilter != VoiceFilterType.NORMAL
    val accent = Color(selectedFilter.accentHex)

    IconButton(
        onClick = {
            HapticFeedbackHelper.performTick(context)
            onClick()
        },
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("voice_filter_toggle_button")
    ) {
        Box(
            modifier = Modifier.size(26.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isFilterArmed) voiceFilterIcon(selectedFilter) else Icons.Default.AutoFixHigh,
                contentDescription = "Voice Effects (${selectedFilter.displayName})",
                tint = when {
                    isFilterArmed -> accent
                    isExpanded -> FiPrimary
                    else -> FiSecondaryText
                },
                modifier = Modifier.size(20.dp)
            )
            if (isFilterArmed) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accent)
                        .align(Alignment.TopEnd)
                )
            }
        }
    }
}

/**
 * Compact inline status pill displaying the currently active voice filter effect.
 */
@Composable
fun VoiceFilterActivePill(
    filter: VoiceFilterType,
    modifier: Modifier = Modifier,
    showRogerHint: Boolean = false
) {
    val accent = Color(filter.accentHex)
    val label = if (showRogerHint && filter == VoiceFilterType.RADIO) {
        "FX: ${filter.displayName} + Roger Beep"
    } else {
        "FX: ${filter.displayName}"
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(0.75.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = voiceFilterIcon(filter),
            contentDescription = filter.displayName,
            tint = accent,
            modifier = Modifier.size(12.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = FiTypography.labelSmall,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1
        )
    }
}
