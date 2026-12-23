package com.visentastudio.fichat.ui.tools

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.LocationManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiMeshConnected
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiSurfaceVariant
import com.visentastudio.fichat.ui.theme.FiTypography
import com.visentastudio.fichat.ui.theme.MeshAmber
import com.visentastudio.fichat.ui.theme.MeshCobalt
import com.visentastudio.fichat.ui.theme.SosCrimson
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

data class SolarTimes(
    val sunrise: String,
    val solarNoon: String,
    val sunset: String,
    val daylightDuration: String
)

/**
 * Pure offline NOAA-simplified sunrise/sunset calculator from real latitude/longitude & device date.
 */
internal fun calculateSolarTimes(
    lat: Double,
    lon: Double,
    calendar: Calendar,
    hourShort: String = "h",
    minShort: String = "m"
): SolarTimes {
    val tzOffsetHours = TimeZone.getDefault().getOffset(calendar.timeInMillis) / 3600000.0
    val dayOfYear = calendar.get(Calendar.DAY_OF_YEAR)

    fun calcSunEvent(isSunrise: Boolean): Double? {
        val zenith = 90.833
        val lngHour = lon / 15.0
        val t = dayOfYear + ((if (isSunrise) 6.0 else 18.0) - lngHour) / 24.0
        val m = (0.9856 * t) - 3.289
        val mRad = Math.toRadians(m)
        var l = m + (1.916 * sin(mRad)) + (0.020 * sin(2 * mRad)) + 282.634
        l = ((l % 360.0) + 360.0) % 360.0
        var ra = Math.toDegrees(atan2(0.91764 * sin(Math.toRadians(l)), cos(Math.toRadians(l))))
        ra = ((ra % 360.0) + 360.0) % 360.0
        val lQuad = floor(l / 90.0) * 90.0
        val raQuad = floor(ra / 90.0) * 90.0
        ra = (ra + (lQuad - raQuad)) / 15.0

        val sinDec = 0.39782 * sin(Math.toRadians(l))
        val cosDec = cos(Math.asin(sinDec))
        val cosH = (cos(Math.toRadians(zenith)) - (sinDec * sin(Math.toRadians(lat)))) /
            (cosDec * cos(Math.toRadians(lat)))

        if (cosH > 1.0 || cosH < -1.0) return null
        val hDeg = if (isSunrise) {
            360.0 - Math.toDegrees(acos(cosH))
        } else {
            Math.toDegrees(acos(cosH))
        }
        val h = hDeg / 15.0
        val localMeanTime = h + ra - (0.06571 * t) - 6.622
        val ut = ((localMeanTime - lngHour) % 24.0 + 24.0) % 24.0
        return ((ut + tzOffsetHours) % 24.0 + 24.0) % 24.0
    }

    fun formatHours(hours: Double?): String {
        if (hours == null) return "--:--"
        val totalMin = (hours * 60.0).toInt()
        val hh = (totalMin / 60) % 24
        val mm = totalMin % 60
        return String.format(Locale.getDefault(), "%02d:%02d", hh, mm)
    }

    val sr = calcSunEvent(true)
    val ss = calcSunEvent(false)
    val noon = if (sr != null && ss != null) {
        val diff = if (ss >= sr) ss - sr else (ss + 24.0) - sr
        (sr + diff / 2.0) % 24.0
    } else null
    val durText = if (sr != null && ss != null) {
        val diff = if (ss >= sr) ss - sr else (ss + 24.0) - sr
        val h = diff.toInt()
        val m = ((diff - h) * 60).toInt()
        "${h}${hourShort} ${m}${minShort}"
    } else "--"

    return SolarTimes(
        sunrise = formatHours(sr),
        solarNoon = formatHours(noon),
        sunset = formatHours(ss),
        daylightDuration = durText
    )
}

@Composable
fun FieldNavToolsDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val ts = com.visentastudio.fichat.ui.localization.LocalToolsStrings.current
    val sensorManager = remember(context) { context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager }
    val pressureSensor = remember(sensorManager) { sensorManager?.getDefaultSensor(Sensor.TYPE_PRESSURE) }
    val gravitySensor = remember(sensorManager) {
        sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    }

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Barometer, 1=Waterpass, 2=Matahari
    var pressureHpa by remember { mutableStateOf<Float?>(null) }
    var baselinePressure by remember { mutableStateOf<Float?>(null) }
    var pitchDeg by remember { mutableFloatStateOf(0f) }
    var rollDeg by remember { mutableFloatStateOf(0f) }

    DisposableEffect(sensorManager, pressureSensor, gravitySensor) {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event ?: return
                when (event.sensor.type) {
                    Sensor.TYPE_PRESSURE -> {
                        val p = event.values[0]
                        if (baselinePressure == null) baselinePressure = p
                        pressureHpa = p
                    }
                    Sensor.TYPE_GRAVITY, Sensor.TYPE_ACCELEROMETER -> {
                        val gx = event.values[0]
                        val gy = event.values[1]
                        val gz = event.values[2]
                        val newRoll = Math.toDegrees(atan2(gx.toDouble(), gz.toDouble())).toFloat()
                        val newPitch = Math.toDegrees(atan2(gy.toDouble(), sqrt((gx * gx + gz * gz).toDouble()))).toFloat()
                        // Low-pass filter for smooth bubble response
                        rollDeg = rollDeg * 0.8f + newRoll.coerceIn(-45f, 45f) * 0.2f
                        pitchDeg = pitchDeg * 0.8f + newPitch.coerceIn(-45f, 45f) * 0.2f
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        pressureSensor?.let { sensorManager?.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        gravitySensor?.let { sensorManager?.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }

        onDispose {
            sensorManager?.unregisterListener(listener)
        }
    }

    // Read real last-known GPS location (no fake coordinates)
    val lastLocation = remember(context) {
        try {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            val gps = lm?.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            val net = lm?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            listOfNotNull(gps, net).maxByOrNull { it.time }
        } catch (_: SecurityException) {
            null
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
                .testTag("field_nav_tools_dialog"),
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
                                imageVector = Icons.Rounded.Explore,
                                contentDescription = null,
                                tint = FiMeshConnected,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = ts.fieldNavDialogTitle,
                                style = FiTypography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = FiPrimary
                            )
                            Text(
                                text = ts.fieldNavSubtitle,
                                style = FiTypography.labelSmall,
                                color = FiSecondaryText
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = ts.close, tint = FiSecondaryText)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(FiSurfaceVariant)
                        .padding(3.dp)
                ) {
                    listOf(ts.fieldNavTabBarometer, ts.fieldNavTabLeveler, ts.fieldNavTabSun).forEachIndexed { idx, label ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selectedTab == idx) FiSurface else Color.Transparent)
                                .clickable { selectedTab = idx }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.5.sp,
                                fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium,
                                color = if (selectedTab == idx) FiPrimary else FiSecondaryText
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    when (selectedTab) {
                        0 -> BarometerTabContent(
                            hasSensor = pressureSensor != null,
                            pressureHpa = pressureHpa,
                            baselinePressure = baselinePressure
                        )
                        1 -> LevelerTabContent(
                            hasSensor = gravitySensor != null,
                            pitchDeg = pitchDeg,
                            rollDeg = rollDeg
                        )
                        else -> SunriseTabContent(
                            latitude = lastLocation?.latitude,
                            longitude = lastLocation?.longitude
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BarometerTabContent(
    hasSensor: Boolean,
    pressureHpa: Float?,
    baselinePressure: Float?
) {
    val ts = com.visentastudio.fichat.ui.localization.LocalToolsStrings.current
    if (!hasSensor) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = FiSurfaceVariant.copy(alpha = 0.65f)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Rounded.Air, contentDescription = null, tint = FiSecondaryText, modifier = Modifier.size(32.dp))
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = ts.baroUnavailableTitle,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = FiPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = ts.baroUnavailableDesc,
                    fontSize = 12.sp,
                    color = FiSecondaryText,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    val p = pressureHpa
    val delta = if (p != null && baselinePressure != null) p - baselinePressure else 0f
    val alt = if (p != null) {
        SensorManager.getAltitude(SensorManager.PRESSURE_STANDARD_ATMOSPHERE, p).toInt()
    } else null
    val (statusLabel, statusColor, statusHint) = when {
        p == null -> Triple(ts.baroReading, FiSecondaryText, ts.baroReadingHint)
        delta <= -2.0f -> Triple(ts.baroStorm, SosCrimson, ts.baroStormHint)
        p < 1005f -> Triple(ts.baroLow, MeshAmber, ts.baroLowHint)
        p > 1020f -> Triple(ts.baroClear, FiMeshConnected, ts.baroClearHint)
        else -> Triple(ts.baroNormal, MeshCobalt, ts.baroNormalHint)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = FiSurfaceVariant.copy(alpha = 0.6f),
        border = BorderStroke(0.5.dp, FiBorder)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (p != null) String.format(Locale.getDefault(), "%.1f hPa", p) else "-- hPa",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 28.sp,
                color = FiPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(statusColor.copy(alpha = 0.14f))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(statusLabel, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = statusColor)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(statusHint, fontSize = 12.sp, color = FiSecondaryText, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = FiBorder, thickness = 0.5.dp)
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(ts.baroDeltaLabel, fontSize = 10.sp, color = FiSecondaryText)
                    Text(
                        text = String.format(Locale.getDefault(), "%+.2f hPa", delta),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = FiPrimary
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(ts.baroEstAltLabel, fontSize = 10.sp, color = FiSecondaryText)
                    Text(
                        text = if (alt != null) "$alt m" else "--",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = FiPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun LevelerTabContent(
    hasSensor: Boolean,
    pitchDeg: Float,
    rollDeg: Float
) {
    val ts = com.visentastudio.fichat.ui.localization.LocalToolsStrings.current
    if (!hasSensor) {
        Text(
            text = ts.levelUnavailable,
            fontSize = 12.5.sp,
            color = FiSecondaryText,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(20.dp)
        )
        return
    }

    val isLevel = abs(pitchDeg) < 1.8f && abs(rollDeg) < 1.8f
    val accent = if (isLevel) FiMeshConnected else MeshCobalt
    val borderColor = FiBorder

    Box(
        modifier = Modifier
            .size(190.dp)
            .clip(CircleShape)
            .background(FiSurfaceVariant.copy(alpha = 0.7f)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(190.dp)) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension * 0.44f
            drawCircle(color = accent.copy(alpha = 0.25f), radius = maxR, center = c, style = Stroke(2.dp.toPx()))
            drawCircle(color = accent.copy(alpha = 0.45f), radius = 20.dp.toPx(), center = c, style = Stroke(1.5.dp.toPx()))
            drawLine(color = borderColor, start = Offset(c.x - maxR, c.y), end = Offset(c.x + maxR, c.y), strokeWidth = 1.dp.toPx())
            drawLine(color = borderColor, start = Offset(c.x, c.y - maxR), end = Offset(c.x, c.y + maxR), strokeWidth = 1.dp.toPx())

            val normX = (rollDeg / 45f).coerceIn(-1f, 1f)
            val normY = (-pitchDeg / 45f).coerceIn(-1f, 1f)
            val bubbleOffset = Offset(c.x + normX * (maxR - 18.dp.toPx()), c.y + normY * (maxR - 18.dp.toPx()))
            drawCircle(color = accent, radius = 16.dp.toPx(), center = bubbleOffset)
            drawCircle(color = Color.White.copy(alpha = 0.55f), radius = 5.dp.toPx(), center = Offset(bubbleOffset.x - 4.dp.toPx(), bubbleOffset.y - 4.dp.toPx()))
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(accent.copy(alpha = 0.14f))
            .padding(horizontal = 14.dp, vertical = 4.dp)
    ) {
        Text(
            text = if (isLevel) ts.levelPerfect else ts.levelTilted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = accent
        )
    }

    Spacer(modifier = Modifier.height(10.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(ts.levelPitchLabel, fontSize = 10.sp, color = FiSecondaryText)
            Text(
                text = String.format(Locale.getDefault(), "%.1f°", pitchDeg),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = FiPrimary
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(ts.levelRollLabel, fontSize = 10.sp, color = FiSecondaryText)
            Text(
                text = String.format(Locale.getDefault(), "%.1f°", rollDeg),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = FiPrimary
            )
        }
    }
}

@Composable
private fun SunriseTabContent(
    latitude: Double?,
    longitude: Double?
) {
    val ts = com.visentastudio.fichat.ui.localization.LocalToolsStrings.current
    if (latitude == null || longitude == null) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = FiSurfaceVariant.copy(alpha = 0.65f)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Rounded.WbTwilight, contentDescription = null, tint = MeshAmber, modifier = Modifier.size(34.dp))
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = ts.sunNoGpsTitle,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = FiPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = ts.sunNoGpsDesc,
                    fontSize = 12.sp,
                    color = FiSecondaryText,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    val solar = remember(latitude, longitude, ts.hourShort, ts.minShort) {
        calculateSolarTimes(latitude, longitude, Calendar.getInstance(), ts.hourShort, ts.minShort)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = FiSurfaceVariant.copy(alpha = 0.6f),
        border = BorderStroke(0.5.dp, FiBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.WbSunny, contentDescription = null, tint = MeshAmber, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(ts.sunSunriseLabel, fontSize = 11.sp, color = FiSecondaryText)
                    Text(solar.sunrise, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = FiPrimary)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.WbTwilight, contentDescription = null, tint = SosCrimson, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(ts.sunSunsetLabel, fontSize = 11.sp, color = FiSecondaryText)
                    Text(solar.sunset, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = FiPrimary)
                }
            }
            HorizontalDivider(color = FiBorder, thickness = 0.5.dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(ts.sunNoonLabel(solar.solarNoon), fontSize = 12.sp, color = FiSecondaryText)
                Text(ts.sunDurationLabel(solar.daylightDuration), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = FiPrimary)
            }
            Text(
                text = ts.sunOfflineFoot(String.format(Locale.getDefault(), "%.4f, %.4f", latitude, longitude)),
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = FiSecondaryText,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
