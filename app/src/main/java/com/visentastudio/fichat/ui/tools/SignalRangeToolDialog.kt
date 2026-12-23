package com.visentastudio.fichat.ui.tools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.visentastudio.fichat.domain.model.MeshDevice
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiButtonContainer
import com.visentastudio.fichat.ui.theme.FiButtonContent
import com.visentastudio.fichat.ui.theme.FiMeshConnected
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiSurfaceVariant
import com.visentastudio.fichat.ui.theme.FiTypography
import com.visentastudio.fichat.ui.theme.MeshAmber
import com.visentastudio.fichat.ui.theme.MeshCobalt
import com.visentastudio.fichat.ui.theme.SosCrimson
import java.util.Locale
import kotlin.math.pow

/**
 * Estimates rough free-space distance in meters from Bluetooth RSSI using log-distance path loss.
 * Note: walls, body absorption, and hardware transmit power cause variance.
 */
internal fun estimateDistanceMeters(rssiDbm: Int, txPowerDbm: Int = -59, pathLossExponent: Double = 2.4): Double {
    if (rssiDbm >= 0) return 0.5
    val ratio = (txPowerDbm - rssiDbm) / (10.0 * pathLossExponent)
    return 10.0.pow(ratio).coerceIn(0.3, 150.0)
}

@Composable
fun SignalRangeToolDialog(
    connectedDevices: List<MeshDevice>,
    onRescan: () -> Unit,
    onDismiss: () -> Unit
) {
    val ts = com.visentastudio.fichat.ui.localization.LocalToolsStrings.current
    val meshDevices = remember(connectedDevices) { connectedDevices.filter { !it.isCloud } }
    val history = remember { mutableStateMapOf<String, List<Int>>() }

    LaunchedEffect(meshDevices) {
        meshDevices.forEach { dev ->
            val current = history[dev.id].orEmpty()
            val updated = (current + dev.rssi).takeLast(16)
            history[dev.id] = updated
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .testTag("signal_range_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = FiSurface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SignalCellularAlt,
                                contentDescription = null,
                                tint = MeshCobalt,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = ts.signalDialogTitle,
                                style = FiTypography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = FiPrimary
                            )
                            Text(
                                text = ts.signalNodesCount(meshDevices.size),
                                style = FiTypography.labelSmall,
                                color = FiSecondaryText
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = ts.close, tint = FiSecondaryText)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = FiBorder, thickness = 0.5.dp)
                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (meshDevices.isEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = FiSurfaceVariant.copy(alpha = 0.65f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BluetoothSearching,
                                    contentDescription = null,
                                    tint = FiSecondaryText,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = ts.signalNoNodesTitle,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = FiPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = ts.signalNoNodesDesc,
                                    fontSize = 12.sp,
                                    color = FiSecondaryText,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        meshDevices.sortedByDescending { it.rssi }.forEach { device ->
                            val rssi = device.rssi
                            val distance = estimateDistanceMeters(rssi)
                            val samples = history[device.id] ?: listOf(rssi)
                            val qualityColor = when {
                                rssi >= -65 -> FiMeshConnected
                                rssi >= -82 -> MeshAmber
                                else -> SosCrimson
                            }
                            val qualityLabel = when {
                                rssi >= -65 -> ts.signalStrong
                                rssi >= -82 -> ts.signalMedium
                                else -> ts.signalWeak
                            }

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = FiSurfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(0.5.dp, FiBorder)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = device.name,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = FiPrimary
                                            )
                                            Text(
                                                text = ts.signalEstDistance(String.format(Locale.getDefault(), "%.1f", distance)),
                                                fontSize = 11.5.sp,
                                                color = FiSecondaryText
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(qualityColor.copy(alpha = 0.14f))
                                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                            ) {
                                                Text(
                                                    text = qualityLabel,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = qualityColor
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "$rssi dBm",
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = FiPrimary
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))
                                    val barFraction = ((rssi + 100) / 60f).coerceIn(0.05f, 1f)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(FiBorder)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(barFraction)
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(qualityColor)
                                        )
                                    }

                                    if (samples.size >= 2) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        SignalSparkline(
                                            samples = samples,
                                            lineColor = qualityColor,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(34.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = ts.signalDisclaimer,
                            fontSize = 10.5.sp,
                            color = FiSecondaryText,
                            lineHeight = 14.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = onRescan,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("signal_rescan_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FiButtonContainer,
                        contentColor = FiButtonContent
                    )
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(ts.signalRescanButton, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun SignalSparkline(
    samples: List<Int>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val minDbm = -100f
        val maxDbm = -40f
        val stepX = if (samples.size > 1) size.width / (samples.size - 1) else size.width

        val path = Path()
        samples.forEachIndexed { idx, value ->
            val norm = ((value.toFloat() - minDbm) / (maxDbm - minDbm)).coerceIn(0f, 1f)
            val x = idx * stepX
            val y = size.height * (1f - norm)
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
        val lastNorm = ((samples.last().toFloat() - minDbm) / (maxDbm - minDbm)).coerceIn(0f, 1f)
        drawCircle(
            color = lineColor,
            radius = 3.5.dp.toPx(),
            center = Offset(size.width, size.height * (1f - lastNorm))
        )
    }
}
