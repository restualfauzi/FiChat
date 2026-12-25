package com.visentastudio.fichat.ui.maps

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.visentastudio.fichat.ui.localization.LocalAppStrings
import com.visentastudio.fichat.ui.localization.LocalMapExtraStrings
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiTypography
import com.visentastudio.fichat.ui.theme.IosSystemBlue
import com.visentastudio.fichat.ui.theme.IosSystemRed
import org.osmdroid.tileprovider.cachemanager.CacheManager
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import java.util.Locale
import kotlin.math.cos

private fun copyCoords(context: Context, lat: Double, lon: Double, toastMsg: String) {
    val text = "${String.format(Locale.US, "%.6f", lat)}, ${String.format(Locale.US, "%.6f", lon)}"
    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cb.setPrimaryClip(ClipData.newPlainText("GPS Coordinates", text))
    Toast.makeText(context, toastMsg, Toast.LENGTH_SHORT).show()
}

private fun formatRelativeAge(timestamp: Long, ms: com.visentastudio.fichat.ui.localization.MapExtraStrings): String {
    val mins = ((System.currentTimeMillis() - timestamp) / 60_000L).coerceAtLeast(0L)
    return if (mins < 1L) ms.detailJustNow else ms.detailMinutesAgo(mins)
}

@Composable
fun SelectedMapItemDialog(
    item: SelectedMapItem,
    userCenter: GeoPoint,
    onDismiss: () -> Unit,
    onPrivateChat: (String, String) -> Unit,
    onDeleteWaypoint: (String) -> Unit
) {
    val context = LocalContext.current
    val appStrings = LocalAppStrings.current
    val ms = LocalMapExtraStrings.current

    Dialog(onDismissRequest = onDismiss) {
        com.visentastudio.fichat.ui.components.SpringDialogContainer {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = FiSurface,
                border = BorderStroke(0.8.dp, FiBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
            Column(modifier = Modifier.padding(18.dp)) {
                when (item) {
                    is SelectedMapItem.UserNode -> {
                        val dev = item.device
                        val lat = dev.latitude ?: 0.0
                        val lon = dev.longitude ?: 0.0
                        val target = GeoPoint(lat, lon)
                        val distKm = if (dev.distanceKm > 0) dev.distanceKm else userCenter.distanceToAsDouble(target) / 1000.0
                        val bearing = userCenter.bearingTo(target)
                        val mode = when {
                            dev.isCloud && dev.isMesh -> ms.modeDual
                            dev.isCloud -> ms.modeCloud
                            else -> ms.modeMesh
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(Color(getDeviceMarkerColor(dev.id)))
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = dev.name,
                                    style = FiTypography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = FiPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Default.Close, contentDescription = appStrings.close, tint = FiSecondaryText)
                            }
                        }
                        DetailRow(ms.detailDistance, formatDistanceText(distKm))
                        DetailRow(ms.detailBearing, "${getCardinalDirection(bearing, ms)} (${((bearing + 360) % 360).toInt()}°)")
                        DetailRow(ms.detailConnection, mode)
                        if (dev.isMesh && dev.rssi != 0) {
                            DetailRow(ms.detailSignal, "${dev.rssi} dBm")
                        }
                        DetailRow(ms.detailLastSeen, formatRelativeAge(dev.lastSeen, ms))
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { copyCoords(context, lat, lon, ms.coordsCopiedToast) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("map_copy_coords_button")
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(ms.detailCopyCoords, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Button(
                                onClick = {
                                    onDismiss()
                                    onPrivateChat(dev.id, dev.name)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = IosSystemBlue),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("map_private_chat_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(ms.detailPrivateChat, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }

                    is SelectedMapItem.Waypoint -> {
                        val wp = item.waypoint
                        val target = GeoPoint(wp.latitude, wp.longitude)
                        val distKm = userCenter.distanceToAsDouble(target) / 1000.0
                        val bearing = userCenter.bearingTo(target)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Place,
                                    contentDescription = null,
                                    tint = Color(waypointCategoryColor(wp.category)),
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = wp.name,
                                        style = FiTypography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = FiPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = waypointCategoryLabel(wp.category, ms),
                                        fontSize = 11.sp,
                                        color = Color(waypointCategoryColor(wp.category)),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Default.Close, contentDescription = appStrings.close, tint = FiSecondaryText)
                            }
                        }
                        if (wp.note.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(wp.note, style = FiTypography.bodySmall, color = FiSecondaryText)
                            Spacer(Modifier.height(6.dp))
                        }
                        DetailRow(ms.detailDistance, formatDistanceText(distKm))
                        DetailRow(ms.detailBearing, "${getCardinalDirection(bearing, ms)} (${((bearing + 360) % 360).toInt()}°)")
                        DetailRow("GPS", "${String.format(Locale.US, "%.5f", wp.latitude)}, ${String.format(Locale.US, "%.5f", wp.longitude)}")
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { copyCoords(context, wp.latitude, wp.longitude, ms.coordsCopiedToast) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("map_waypoint_copy_button")
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(ms.detailCopyCoords, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Button(
                                onClick = {
                                    onDeleteWaypoint(wp.id)
                                    onDismiss()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = IosSystemRed),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("map_waypoint_delete_button")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(ms.deleteWaypoint, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }

                    is SelectedMapItem.Sos -> {
                        val sos = item.sos
                        val target = GeoPoint(sos.latitude, sos.longitude)
                        val distKm = userCenter.distanceToAsDouble(target) / 1000.0
                        val bearing = userCenter.bearingTo(target)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = IosSystemRed,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = ms.sosBadgeTitle,
                                        style = FiTypography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = IosSystemRed,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(sos.senderName, fontSize = 12.sp, color = FiPrimary, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Default.Close, contentDescription = appStrings.close, tint = FiSecondaryText)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(ms.sosFallbackNote, style = FiTypography.bodySmall, color = FiSecondaryText)
                        Spacer(Modifier.height(6.dp))
                        DetailRow(ms.detailDistance, formatDistanceText(distKm))
                        DetailRow(ms.detailBearing, "${getCardinalDirection(bearing, ms)} (${((bearing + 360) % 360).toInt()}°)")
                        DetailRow(ms.detailLastSeen, formatRelativeAge(sos.timestamp, ms))
                        if (!sos.batteryPercent.isNullOrBlank()) {
                            DetailRow("⚡", ms.detailBattery(sos.batteryPercent))
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { copyCoords(context, sos.latitude, sos.longitude, ms.coordsCopiedToast) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(ms.detailCopyCoords, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (sos.senderId.isNotBlank()) {
                                Button(
                                    onClick = {
                                        onDismiss()
                                        onPrivateChat(sos.senderId, sos.senderName)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = IosSystemRed),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(ms.detailPrivateChat, maxLines = 1, overflow = TextOverflow.Ellipsis)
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

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 12.sp, color = FiSecondaryText)
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = FiPrimary)
    }
}

@Composable
fun AddWaypointDialog(
    coordinate: GeoPoint,
    onDismiss: () -> Unit,
    onSave: (name: String, note: String, category: WaypointCategory) -> Unit
) {
    val appStrings = LocalAppStrings.current
    val ms = LocalMapExtraStrings.current
    var name by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(WaypointCategory.MEETING) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FiSurface,
        title = { Text(ms.addWaypointTitle, fontWeight = FontWeight.Bold, color = FiPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(ms.addWaypointDesc, fontSize = 12.sp, color = FiSecondaryText)
                Text(
                    text = "${String.format(Locale.US, "%.5f", coordinate.latitude)}, ${String.format(Locale.US, "%.5f", coordinate.longitude)}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = IosSystemBlue
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(32) },
                    label = { Text(ms.waypointNameLabel) },
                    placeholder = { Text(ms.waypointNameHint) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("waypoint_name_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(100) },
                    label = { Text(ms.waypointNoteLabel) },
                    placeholder = { Text(ms.waypointNoteHint) },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("waypoint_note_input")
                )
                Text(ms.waypointCategoryLabel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = FiPrimary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WaypointCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(waypointCategoryLabel(cat, ms), maxLines = 1) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalName = name.trim().ifBlank { waypointCategoryLabel(selectedCategory, ms) }
                    onSave(finalName, note.trim(), selectedCategory)
                },
                colors = ButtonDefaults.buttonColors(containerColor = IosSystemBlue),
                modifier = Modifier.testTag("waypoint_save_button")
            ) {
                Text(ms.saveWaypoint)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(appStrings.cancel, color = FiSecondaryText)
            }
        }
    )
}

@Composable
fun WaypointsListDialog(
    waypoints: List<MapWaypoint>,
    userCenter: GeoPoint,
    onDismiss: () -> Unit,
    onFocusWaypoint: (MapWaypoint) -> Unit,
    onDeleteWaypoint: (String) -> Unit,
    onAddNewAtCenter: () -> Unit
) {
    val appStrings = LocalAppStrings.current
    val ms = LocalMapExtraStrings.current

    Dialog(onDismissRequest = onDismiss) {
        com.visentastudio.fichat.ui.components.SpringDialogContainer {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = FiSurface,
                border = BorderStroke(0.8.dp, FiBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(ms.waypointsListTitle, style = FiTypography.titleMedium, fontWeight = FontWeight.Bold, color = FiPrimary)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = appStrings.close, tint = FiSecondaryText)
                    }
                }
                Text(ms.longPressHint, fontSize = 11.sp, color = FiSecondaryText)
                Spacer(Modifier.height(10.dp))

                if (waypoints.isEmpty()) {
                    Text(
                        text = ms.waypointsEmpty,
                        style = FiTypography.bodySmall,
                        color = FiSecondaryText,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(waypoints, key = { it.id }) { wp ->
                            val target = GeoPoint(wp.latitude, wp.longitude)
                            val distKm = userCenter.distanceToAsDouble(target) / 1000.0
                            val bearing = userCenter.bearingTo(target)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        onFocusWaypoint(wp)
                                        onDismiss()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Place,
                                    contentDescription = null,
                                    tint = Color(waypointCategoryColor(wp.category)),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(wp.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = FiPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = "${waypointCategoryLabel(wp.category, ms)} • ${formatDistanceText(distKm)} ${getCardinalDirection(bearing, ms)}",
                                        fontSize = 11.sp,
                                        color = FiSecondaryText
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteWaypoint(wp.id) },
                                    modifier = Modifier.testTag("waypoint_item_delete_${wp.id}")
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = ms.deleteWaypoint, tint = IosSystemRed, modifier = Modifier.size(18.dp))
                                }
                            }
                            HorizontalDivider(color = FiBorder, thickness = 0.5.dp)
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        onDismiss()
                        onAddNewAtCenter()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IosSystemBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("waypoints_add_button")
                ) {
                    Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(ms.addWaypointTitle)
                }
            }
        }
        }
    }
}

@Composable
fun OfflineCacheDialog(
    mapView: MapView?,
    center: GeoPoint,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val ms = LocalMapExtraStrings.current
    var radiusKm by remember { mutableIntStateOf(2) }
    var isDownloading by remember { mutableStateOf(false) }
    var progressDone by remember { mutableIntStateOf(0) }
    var progressTotal by remember { mutableIntStateOf(0) }
    var activeTask by remember { mutableStateOf<CacheManager.CacheManagerTask?>(null) }

    val bbox = remember(center, radiusKm) {
        val latDelta = radiusKm / 111.0
        val cosLat = cos(Math.toRadians(center.latitude)).coerceAtLeast(0.1)
        val lonDelta = radiusKm / (111.0 * cosLat)
        BoundingBox(
            (center.latitude + latDelta).coerceAtMost(85.0),
            (center.longitude + lonDelta).coerceAtMost(180.0),
            (center.latitude - latDelta).coerceAtLeast(-85.0),
            (center.longitude - lonDelta).coerceAtLeast(-180.0)
        )
    }

    val estimatedTiles = remember(mapView, bbox) {
        runCatching {
            mapView?.let { CacheManager(it).possibleTilesInArea(bbox, 12, 16) } ?: (radiusKm * 55)
        }.getOrDefault(radiusKm * 55)
    }

    AlertDialog(
        onDismissRequest = {
            if (!isDownloading) onDismiss()
        },
        containerColor = FiSurface,
        title = { Text(ms.cacheDialogTitle, fontWeight = FontWeight.Bold, color = FiPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(ms.cacheDialogDesc, fontSize = 12.sp, color = FiSecondaryText)
                Text(ms.cacheRadiusLabel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = FiPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 2, 3).forEach { km ->
                        FilterChip(
                            selected = radiusKm == km,
                            enabled = !isDownloading,
                            onClick = { radiusKm = km },
                            label = { Text(ms.cacheRadiusOption(km)) }
                        )
                    }
                }
                Text(ms.cacheZoomInfo, fontSize = 11.sp, color = FiSecondaryText)
                Text(ms.cacheEstimatedTiles(estimatedTiles), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = IosSystemBlue)

                if (isDownloading) {
                    val fraction = if (progressTotal > 0) (progressDone.toFloat() / progressTotal).coerceIn(0f, 1f) else 0f
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(ms.cacheDownloading(progressDone, progressTotal.coerceAtLeast(1)), fontSize = 11.sp, color = FiSecondaryText)
                }
            }
        },
        confirmButton = {
            if (!isDownloading) {
                Button(
                    onClick = {
                        val mv = mapView ?: return@Button
                        isDownloading = true
                        progressDone = 0
                        progressTotal = estimatedTiles
                        runCatching {
                            val cacheManager = CacheManager(mv)
                            activeTask = cacheManager.downloadAreaAsync(
                                context,
                                bbox,
                                12,
                                16,
                                object : CacheManager.CacheManagerCallback {
                                    override fun onTaskComplete() {
                                        isDownloading = false
                                        activeTask = null
                                        Toast.makeText(context, ms.cacheCompletedToast(progressTotal), Toast.LENGTH_SHORT).show()
                                        onDismiss()
                                    }

                                    override fun updateProgress(progress: Int, currentZoomLevel: Int, zoomMin: Int, zoomMax: Int) {
                                        progressDone = progress
                                    }

                                    override fun downloadStarted() {
                                        isDownloading = true
                                    }

                                    override fun setPossibleTilesInArea(total: Int) {
                                        progressTotal = total
                                    }

                                    override fun onTaskFailed(errors: Int) {
                                        isDownloading = false
                                        activeTask = null
                                        val msg = if (progressDone > 0) ms.cachePartialToast(progressDone, errors) else ms.cacheErrorToast
                                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                        onDismiss()
                                    }
                                }
                            )
                        }.onFailure {
                            isDownloading = false
                            activeTask = null
                            Toast.makeText(context, ms.cacheErrorToast, Toast.LENGTH_LONG).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IosSystemBlue),
                    modifier = Modifier.testTag("map_cache_download_button")
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(ms.cacheStartButton)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    if (isDownloading) {
                        activeTask?.cancel(true)
                        activeTask = null
                        isDownloading = false
                    }
                    onDismiss()
                }
            ) {
                Text(ms.cacheCancelButton, color = FiSecondaryText)
            }
        }
    )
}

@Composable
fun SosConfirmDialog(
    onDismiss: () -> Unit,
    onConfirmSend: () -> Unit
) {
    val appStrings = LocalAppStrings.current
    val ms = LocalMapExtraStrings.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FiSurface,
        icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = IosSystemRed) },
        title = { Text(ms.sosConfirmTitle, fontWeight = FontWeight.Bold, color = IosSystemRed) },
        text = { Text(ms.sosConfirmDesc, fontSize = 13.sp, color = FiPrimary) },
        confirmButton = {
            Button(
                onClick = onConfirmSend,
                colors = ButtonDefaults.buttonColors(containerColor = IosSystemRed),
                modifier = Modifier.testTag("map_sos_confirm_button")
            ) {
                Text(ms.sosSendButton)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(appStrings.cancel, color = FiSecondaryText)
            }
        }
    )
}
