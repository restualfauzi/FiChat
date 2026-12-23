package com.visentastudio.fichat.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.visentastudio.fichat.domain.model.MeshMessage
import com.visentastudio.fichat.domain.model.MessageType
import com.visentastudio.fichat.ui.localization.LocalLocationBubbleStrings
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.IosSystemBlue
import com.visentastudio.fichat.ui.theme.IosSystemRed
import com.visentastudio.fichat.ui.theme.MeshAmber
import com.visentastudio.fichat.ui.theme.SosCrimson
import java.util.Locale

@Composable
internal fun LocationMessageBubble(
    message: MeshMessage,
    isCurrentUser: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lbs = LocalLocationBubbleStrings.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val parts = message.content.split("|")
    val lat = message.latitude ?: parts.find { it.startsWith("LAT:") }?.removePrefix("LAT:")?.toDoubleOrNull() ?: 0.0
    val lon = message.longitude ?: parts.find { it.startsWith("LON:") }?.removePrefix("LON:")?.toDoubleOrNull() ?: 0.0
    val battInt = parts.find { it.startsWith("BATTERY:") }?.removePrefix("BATTERY:")?.filter { it.isDigit() }?.toIntOrNull()
    val altStr = parts.find { it.startsWith("ALT:") }?.removePrefix("ALT:")?.trim()?.takeIf { it.isNotEmpty() }

    val isSos = message.type == MessageType.SOS_BEACON
    val accentColor = when {
        isSos -> IosSystemRed
        isCurrentUser -> Color(0xFF60A5FA)
        else -> IosSystemBlue
    }
    val titleColor = when {
        isSos && isCurrentUser && !isDark -> Color(0xFFB91C1C)
        isSos -> Color(0xFFFF453A)
        isCurrentUser -> Color.White
        else -> FiPrimary
    }
    val subColor = when {
        isSos && !isDark -> Color(0xFF991B1B).copy(alpha = 0.85f)
        isSos -> Color(0xFFFFDAD6).copy(alpha = 0.9f)
        isCurrentUser -> Color.White.copy(alpha = 0.78f)
        else -> FiSecondaryText
    }
    val cardBg = when {
        isSos -> Color(0xFFFF3B30).copy(alpha = if (isDark) 0.14f else 0.08f)
        isCurrentUser -> Color.White.copy(alpha = 0.11f)
        else -> FiPrimary.copy(alpha = 0.05f)
    }
    val mapBg = when {
        isSos -> Color(0xFF2D0A0A).copy(alpha = if (isDark) 0.65f else 0.10f)
        isCurrentUser -> Color.Black.copy(alpha = 0.24f)
        isDark -> Color(0xFF0A1628)
        else -> Color(0xFFEAF1FB)
    }
    val gridColor = when {
        isSos -> accentColor.copy(alpha = if (isDark) 0.22f else 0.18f)
        isCurrentUser -> Color.White.copy(alpha = 0.14f)
        else -> accentColor.copy(alpha = if (isDark) 0.20f else 0.16f)
    }
    val chipBg = when {
        isSos -> accentColor.copy(alpha = 0.18f)
        isCurrentUser -> Color.White.copy(alpha = 0.16f)
        else -> FiPrimary.copy(alpha = 0.08f)
    }

    val pulseAlpha = if (isSos) {
        val transition = rememberInfiniteTransition(label = "sosPulse")
        val a by transition.animateFloat(
            initialValue = 0.25f,
            targetValue = 0.95f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
            label = "sosAlpha"
        )
        a
    } else 0f

    val coordText = String.format(Locale.US, "%.5f, %.5f", lat, lon)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(cardBg)
    ) {
        // Top accent bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(accentColor)
        )

        Column(modifier = Modifier.padding(10.dp)) {
            // Header row: icon + title + status badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isSos) Icons.Rounded.WarningAmber else Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isSos) lbs.sosTitle else lbs.locationTitle,
                        color = titleColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(accentColor.copy(alpha = if (isSos) 0.22f else 0.16f))
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isSos) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(accentColor.copy(alpha = pulseAlpha))
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = if (isSos) lbs.sosBadge else lbs.gpsBadge,
                        color = if (isSos) titleColor else accentColor,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Offline tactical mini-map grid preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(mapBg)
                    .clickable { openLocationInMap(context, lat, lon, if (isSos) lbs.sosTitle else lbs.locationTitle, lbs.noMapApp) },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 18.dp.toPx()
                    var x = step
                    while (x < size.width) {
                        drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                        x += step
                    }
                    var y = step
                    while (y < size.height) {
                        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                        y += step
                    }
                    val c = Offset(size.width / 2f, size.height / 2f)
                    // Subtle contour rings
                    drawCircle(gridColor, radius = 28.dp.toPx(), center = c, style = Stroke(width = 1.2f))
                    drawCircle(gridColor, radius = 44.dp.toPx(), center = c, style = Stroke(width = 0.9f))
                    if (isSos) {
                        drawCircle(
                            color = accentColor.copy(alpha = 0.25f * pulseAlpha),
                            radius = (18f + 16f * pulseAlpha).dp.toPx().coerceAtMost(size.height * 0.48f),
                            center = c
                        )
                    } else {
                        drawCircle(
                            color = accentColor.copy(alpha = 0.16f),
                            radius = 16.dp.toPx(),
                            center = c
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isSos) Icons.Rounded.WarningAmber else Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Monospace coordinates line
            Text(
                text = coordText,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.5.sp,
                color = if (isSos) titleColor else (if (isCurrentUser) Color.White else FiPrimary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Optional Medical ID & Custom SOS info
            if (isSos) {
                val bloodType = parts.find { it.startsWith("BT:") }?.removePrefix("BT:")?.trim().orEmpty()
                val allergies = parts.find { it.startsWith("ALG:") }?.removePrefix("ALG:")?.trim().orEmpty()
                val ec = parts.find { it.startsWith("EC:") }?.removePrefix("EC:")?.trim().orEmpty()
                val customMsg = parts.find { it.startsWith("MSG:") }?.removePrefix("MSG:")?.trim().orEmpty()
                val medSummary = buildList {
                    if (bloodType.isNotEmpty()) add(bloodType)
                    if (allergies.isNotEmpty()) add(allergies)
                    if (ec.isNotEmpty()) add(ec)
                }.joinToString(" • ")
                if (customMsg.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = customMsg,
                        color = subColor,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                if (medSummary.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = medSummary,
                        color = titleColor.copy(alpha = 0.9f),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Battery & Altitude telemetry chips
            if (battInt != null || altStr != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (battInt != null) {
                        val isLowBatt = battInt <= 20
                        val battTint = if (isLowBatt) SosCrimson else subColor
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isLowBatt) SosCrimson.copy(alpha = 0.16f) else chipBg)
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isLowBatt) Icons.Rounded.BatteryAlert else Icons.Rounded.BatteryStd,
                                contentDescription = null,
                                tint = if (isLowBatt) Color(0xFFFF453A) else subColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = lbs.batteryLabel(battInt),
                                color = if (isLowBatt) Color(0xFFFF453A) else battTint,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    if (altStr != null) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(chipBg)
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Height,
                                contentDescription = null,
                                tint = if (isCurrentUser) Color.White.copy(alpha = 0.85f) else MeshAmber,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = lbs.altitudeLabel(altStr),
                                color = subColor,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Quick action buttons: Copy + Open Map
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = chipBg,
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .testTag("copy_location_coords_button")
                        .clickable {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("GPS", coordText))
                            Toast.makeText(context, lbs.coordsCopied, Toast.LENGTH_SHORT).show()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = lbs.copyCoords,
                            tint = if (isSos) titleColor else (if (isCurrentUser) Color.White else FiPrimary),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = lbs.copyCoords,
                            color = if (isSos) titleColor else (if (isCurrentUser) Color.White else FiPrimary),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSos) accentColor else (if (isCurrentUser) Color.White.copy(alpha = 0.24f) else accentColor),
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .testTag("open_location_map_button")
                        .clickable {
                            openLocationInMap(context, lat, lon, if (isSos) lbs.sosTitle else lbs.locationTitle, lbs.noMapApp)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Map,
                            contentDescription = lbs.openMap,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = lbs.openMap,
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

private fun openLocationInMap(
    context: Context,
    lat: Double,
    lon: Double,
    label: String,
    fallbackToast: String
) {
    val encodedLabel = Uri.encode(label)
    val uri = Uri.parse("geo:$lat,$lon?q=$lat,$lon($encodedLabel)")
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, fallbackToast, Toast.LENGTH_SHORT).show()
    }
}
