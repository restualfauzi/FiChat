package com.visentastudio.fichat.ui.tools

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.visentastudio.fichat.ui.localization.LocalHikingStrings
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiMeshConnected
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiSurfaceVariant
import com.visentastudio.fichat.ui.theme.IosSystemBlue
import com.visentastudio.fichat.ui.theme.IosSystemRed
import com.visentastudio.fichat.ui.theme.SosCrimson
import java.util.Locale

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

internal fun formatCountdownMs(remainingMs: Long): String {
    val totalSec = (remainingMs.coerceAtLeast(0L) / 1000L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0L) {
        String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.US, "%02d:%02d", m, s)
    }
}

@Composable
fun EmergencyWhistleDialog(
    onDismiss: () -> Unit
) {
    val hs = LocalHikingStrings.current
    val player = remember { EmergencyWhistlePlayer() }
    var isPlaying by remember { mutableStateOf(false) }
    var sosMode by remember { mutableStateOf(true) }

    DisposableEffect(Unit) {
        onDispose { player.stop() }
    }

    Dialog(onDismissRequest = {
        player.stop()
        onDismiss()
    }) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(20.dp, RoundedCornerShape(22.dp))
                .clip(RoundedCornerShape(22.dp)),
            color = FiSurface
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = hs.whistleTitle,
                            tint = SosCrimson,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = hs.whistleTitle,
                            color = FiPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }
                    IconButton(
                        onClick = {
                            player.stop()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("whistle_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = hs.nightClose,
                            tint = FiSecondaryText
                        )
                    }
                }

                Text(
                    text = hs.whistleSubtitle,
                    color = FiSecondaryText,
                    fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilterChip(
                        selected = sosMode,
                        onClick = {
                            sosMode = true
                            if (isPlaying) player.start(sosPattern = true)
                        },
                        label = {
                            Text(hs.whistleModeSos, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SosCrimson.copy(alpha = 0.14f),
                            selectedLabelColor = SosCrimson
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("whistle_mode_sos")
                    )
                    FilterChip(
                        selected = !sosMode,
                        onClick = {
                            sosMode = false
                            if (isPlaying) player.start(sosPattern = false)
                        },
                        label = {
                            Text(hs.whistleModeContinuous, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = IosSystemBlue.copy(alpha = 0.14f),
                            selectedLabelColor = IosSystemBlue
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("whistle_mode_continuous")
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .clip(CircleShape)
                        .background(if (isPlaying) SosCrimson else FiSurfaceVariant)
                        .testTag("whistle_toggle_button")
                        .clickable {
                            if (isPlaying) {
                                player.stop()
                                isPlaying = false
                            } else {
                                player.start(sosPattern = sosMode)
                                isPlaying = true
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) hs.whistleStop else hs.whistlePlay,
                            tint = if (isPlaying) Color.White else SosCrimson,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = if (isPlaying) hs.whistleStop else hs.whistlePlay,
                            color = if (isPlaying) Color.White else FiPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = hs.whistleNote,
                    color = FiSecondaryText,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun NightVisionDialog(
    onDismiss: () -> Unit
) {
    val hs = LocalHikingStrings.current
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var intensityLevel by remember { mutableIntStateOf(1) } // 0=low, 1=med, 2=high
    var brightness by remember { mutableFloatStateOf(0.25f) }

    val screenColor = when (intensityLevel) {
        0 -> Color(0xFF3B0000)
        2 -> Color(0xFFC40000)
        else -> Color(0xFF7A0000)
    }

    DisposableEffect(activity) {
        val window = activity?.window
        val originalBrightness = window?.attributes?.screenBrightness ?: -1f
        onDispose {
            if (window != null) {
                val attrs = window.attributes
                attrs.screenBrightness = originalBrightness
                window.attributes = attrs
            }
        }
    }

    LaunchedEffect(brightness, activity) {
        val window = activity?.window ?: return@LaunchedEffect
        val attrs = window.attributes
        attrs.screenBrightness = brightness.coerceIn(0.05f, 1.0f)
        window.attributes = attrs
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(screenColor)
                .padding(24.dp)
        ) {
            Column(
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = hs.nightTitle,
                    color = Color(0xFFFFB4AB).copy(alpha = 0.85f),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = hs.nightHint,
                    color = Color(0xFFFFB4AB).copy(alpha = 0.65f),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val levels = listOf(0 to hs.nightLevelLow, 1 to hs.nightLevelMed, 2 to hs.nightLevelHigh)
                    levels.forEach { (level, label) ->
                        val selected = intensityLevel == level
                        OutlinedButton(
                            onClick = { intensityLevel = level },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("night_level_$level"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (selected) Color.White.copy(alpha = 0.16f) else Color.Transparent,
                                contentColor = Color(0xFFFFDAD6)
                            )
                        ) {
                            Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "${hs.nightBrightnessLabel}: ${(brightness * 100).toInt()}%",
                    color = Color(0xFFFFB4AB).copy(alpha = 0.8f),
                    fontSize = 12.sp
                )
                Slider(
                    value = brightness,
                    onValueChange = { brightness = it },
                    valueRange = 0.05f..1.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFFFFB4AB),
                        activeTrackColor = Color(0xFFFF8A80),
                        inactiveTrackColor = Color.Black.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.testTag("night_brightness_slider")
                )

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Black.copy(alpha = 0.45f),
                        contentColor = Color(0xFFFFDAD6)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("night_close_button")
                ) {
                    Text(hs.nightClose, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }
}

@Composable
fun SafetyCheckInDialog(
    targetEpochMs: Long,
    remainingMs: Long,
    intervalMinutes: Int,
    autoSos: Boolean,
    isExpired: Boolean,
    onSelectInterval: (Int) -> Unit,
    onToggleAutoSos: (Boolean) -> Unit,
    onStart: () -> Unit,
    onCheckInSafe: () -> Unit,
    onStop: () -> Unit,
    onDismiss: () -> Unit
) {
    val hs = LocalHikingStrings.current
    val isActive = targetEpochMs > 0L
    val options = listOf(30, 60, 120, 180)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(20.dp, RoundedCornerShape(22.dp))
                .clip(RoundedCornerShape(22.dp)),
            color = FiSurface
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isExpired) Icons.Rounded.NotificationsActive else Icons.Rounded.Timer,
                            contentDescription = hs.checkInTitle,
                            tint = if (isExpired) SosCrimson else IosSystemBlue,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = hs.checkInTitle,
                            color = FiPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("checkin_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = hs.nightClose,
                            tint = FiSecondaryText
                        )
                    }
                }

                Text(
                    text = hs.checkInDesc,
                    color = FiSecondaryText,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (isActive || isExpired) {
                    Surface(
                        color = if (isExpired) SosCrimson.copy(alpha = 0.12f) else FiSurfaceVariant,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 18.dp, horizontal = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (isExpired) hs.checkInExpiredTitle else hs.checkInRemainingLabel,
                                color = if (isExpired) SosCrimson else FiSecondaryText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = formatCountdownMs(remainingMs),
                                color = if (isExpired) SosCrimson else FiPrimary,
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                Text(
                    text = hs.checkInIntervalLabel,
                    color = FiSecondaryText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    options.forEach { min ->
                        val selected = intervalMinutes == min
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectInterval(min) },
                            label = {
                                Text(
                                    text = hs.checkInMinutesOption(min),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = IosSystemBlue.copy(alpha = 0.14f),
                                selectedLabelColor = IosSystemBlue
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("checkin_interval_$min")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = hs.checkInAutoSosLabel,
                        color = FiPrimary,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f).padding(end = 12.dp)
                    )
                    Switch(
                        checked = autoSos,
                        onCheckedChange = onToggleAutoSos,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = SosCrimson
                        ),
                        modifier = Modifier.testTag("checkin_auto_sos_switch")
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (isActive || isExpired) {
                    Button(
                        onClick = onCheckInSafe,
                        colors = ButtonDefaults.buttonColors(containerColor = FiMeshConnected),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("checkin_safe_button")
                    ) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(hs.checkInImSafe, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = onStop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("checkin_stop_button")
                    ) {
                        Text(hs.checkInStop, color = IosSystemRed, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    Button(
                        onClick = onStart,
                        colors = ButtonDefaults.buttonColors(containerColor = IosSystemBlue),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("checkin_start_button")
                    ) {
                        Text(hs.checkInStart, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
