package com.visentastudio.fichat.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.widget.Toast
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Height
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.visentastudio.fichat.domain.model.MeshMessage
import com.visentastudio.fichat.ui.localization.LocalAppStrings
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurfaceVariant
import com.visentastudio.fichat.ui.theme.FiTypography
import com.visentastudio.fichat.ui.theme.IosSystemBlue
import com.visentastudio.fichat.ui.theme.IosSystemRed
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SosEmergencyOverlay(
    message: MeshMessage,
    onDismiss: () -> Unit,
    onOpenMap: (Double, Double) -> Unit = { _, _ -> },
    onOpenChat: (String, String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current

    // Play Loud Alarm using Default Alarm Ringtone
    val mediaPlayer = remember {
        try {
            val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            MediaPlayer.create(context, alarmUri)?.apply {
                isLooping = true
            }
        } catch (_: Exception) {
            null
        }
    }

    DisposableEffect(Unit) {
        mediaPlayer?.start()
        onDispose {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
    }

    // Parsing Content (Format: "BATTERY:85|LAT:-6.2088|LON:106.8456|ALT:2850")
    val parts = message.content.split("|")
    val battery = parts.find { it.startsWith("BATTERY:") }?.removePrefix("BATTERY:") ?: "85"
    val lat = parts.find { it.startsWith("LAT:") }?.removePrefix("LAT:") ?: "-6.2088"
    val lon = parts.find { it.startsWith("LON:") }?.removePrefix("LON:") ?: "106.8456"
    val alt = parts.find { it.startsWith("ALT:") }?.removePrefix("ALT:") ?: "0"

    val latDouble = lat.toDoubleOrNull() ?: -6.2088
    val lonDouble = lon.toDoubleOrNull() ?: 106.8456

    val timeString = remember(message.timestamp) {
        val sdf = SimpleDateFormat("HH:mm:ss 'WIB'", Locale.getDefault())
        sdf.format(Date(message.timestamp))
    }

    // Flashing Animation
    val infiniteTransition = rememberInfiniteTransition(label = "SosFlashing")
    val flashAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(450),
            repeatMode = RepeatMode.Reverse
        ),
        label = "Alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.7f)),
        contentAlignment = Alignment.Center
    ) {
        // Red Flashing Emergency Aura
        Box(
            modifier = Modifier
                .fillMaxSize()
                .alpha(flashAlpha)
                .background(IosSystemRed.copy(alpha = 0.38f))
        )

        // Main SOS Alert Card
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .shadow(28.dp, RoundedCornerShape(24.dp))
                .clip(RoundedCornerShape(24.dp)),
            color = Color.White
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Animated Glowing SOS Icon
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .alpha(flashAlpha)
                        .background(IosSystemRed),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "SOS",
                        tint = Color.White,
                        modifier = Modifier.size(42.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = strings.emergencySosBeacon,
                    style = FiTypography.headlineSmall,
                    fontWeight = FontWeight.Black,
                    color = IosSystemRed,
                    fontSize = 18.sp,
                    letterSpacing = 1.sp
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "${strings.sosSenderPrefix} ${message.senderName}",
                    style = FiTypography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = FiPrimary,
                    fontSize = 16.sp
                )

                Text(
                    text = "${strings.sosReceivedAt} $timeString",
                    style = FiTypography.bodySmall,
                    color = FiSecondaryText,
                    fontSize = 11.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Info Board Card
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp)),
                    color = FiSurfaceVariant
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // GPS Location Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(IosSystemRed.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocationOn,
                                        contentDescription = "GPS",
                                        tint = IosSystemRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(strings.sosGpsCoords, fontSize = 10.sp, color = FiSecondaryText)
                                    Text("$lat, $lon", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = FiPrimary)
                                }
                            }

                            // Copy Button
                            IconButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clip = ClipData.newPlainText("GPS SOS", "$lat, $lon")
                                    @Suppress("UsePropertyAccessSyntax")
                                    clipboard.setPrimaryClip(clip)
                                    Toast.makeText(context, strings.sosCoordsCopied, Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = strings.copyText,
                                    tint = IosSystemBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        HorizontalDivider(color = FiBorder, thickness = 0.5.dp)

                        // Battery & Altitude Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFFF9500).copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.BatteryAlert,
                                        contentDescription = "Baterai",
                                        tint = Color(0xFFFF9500),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(strings.sosBatteryRemaining, fontSize = 10.sp, color = FiSecondaryText)
                                    Text("$battery%", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = FiPrimary)
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(IosSystemBlue.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Height,
                                        contentDescription = strings.sosAltitude,
                                        tint = IosSystemBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(strings.sosAltitude, fontSize = 10.sp, color = FiSecondaryText)
                                    Text("$alt m (ASL)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = FiPrimary)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Action Buttons Row (Open Map & Open Private Chat)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onOpenMap(latDouble, lonDouble) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Map,
                            contentDescription = strings.openMap,
                            tint = IosSystemBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.openMap, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = IosSystemBlue)
                    }

                    OutlinedButton(
                        onClick = { onOpenChat(message.senderId, message.senderName) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Chat,
                            contentDescription = strings.openChat,
                            tint = IosSystemBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.openChat, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = IosSystemBlue)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Big Dismiss Button
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = IosSystemRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(
                        text = strings.muteSirenAndDismiss,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 13.sp,
                        letterSpacing = 0.5.sp
                    )
                }
            }
        }
    }
}
