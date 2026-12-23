package com.visentastudio.fichat.ui.tools

import android.widget.Toast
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backpack
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.visentastudio.fichat.data.pro.ProFeaturesStore
import com.visentastudio.fichat.ui.localization.LocalHikingStrings
import com.visentastudio.fichat.ui.localization.LocalProFeaturesStrings
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiMeshConnected
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiSurfaceVariant
import com.visentastudio.fichat.ui.theme.IosSystemBlue
import com.visentastudio.fichat.ui.theme.IosSystemRed
import com.visentastudio.fichat.ui.theme.MeshAmber
import com.visentastudio.fichat.ui.theme.SosCrimson
import java.util.Locale

@Composable
fun PackingListDialog(
    store: HikingDataStore,
    isPremium: Boolean = false,
    onRequirePremium: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val hs = LocalHikingStrings.current
    val ps = LocalProFeaturesStrings.current
    val context = LocalContext.current
    var items by remember { mutableStateOf(store.loadPackingItems(hs.packingDefaults)) }
    var newItemText by remember { mutableStateOf("") }

    val checkedCount = items.count { it.checked }
    val progress = if (items.isNotEmpty()) checkedCount.toFloat() / items.size.toFloat() else 0f

    fun persist(next: List<PackingItem>) {
        items = next
        store.savePackingItems(next)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(20.dp, RoundedCornerShape(22.dp))
                .clip(RoundedCornerShape(22.dp)),
            color = FiSurface
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Backpack,
                            contentDescription = hs.packingTitle,
                            tint = FiMeshConnected,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = hs.packingTitle,
                            color = FiPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                if (isPremium) {
                                    val text = buildString {
                                        appendLine(hs.packingTitle)
                                        items.forEach { appendLine("${if (it.checked) "[x]" else "[ ]"} ${it.label}") }
                                    }
                                    ProFeaturesStore.sharePlainText(context, hs.packingTitle, text)
                                } else {
                                    onRequirePremium()
                                }
                            },
                            modifier = Modifier.testTag("packing_export_button")
                        ) {
                            if (isPremium) {
                                Icon(Icons.Rounded.Share, contentDescription = ps.exportShareButton, tint = IosSystemBlue, modifier = Modifier.size(19.dp))
                            } else {
                                Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Share, contentDescription = ps.exportShareButton, tint = FiSecondaryText, modifier = Modifier.size(18.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = "PRO",
                                        tint = MeshAmber,
                                        modifier = Modifier.size(11.dp).align(Alignment.BottomEnd)
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("packing_close_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = hs.nightClose, tint = FiSecondaryText)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = hs.packingProgress(checkedCount, items.size),
                        color = FiSecondaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    TextButton(
                        onClick = { persist(items.map { it.copy(checked = false) }) },
                        modifier = Modifier.testTag("packing_reset_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = IosSystemBlue)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(hs.packingResetChecks, fontSize = 12.sp, color = IosSystemBlue)
                    }
                }

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(6.dp)),
                    color = FiMeshConnected,
                    trackColor = FiSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newItemText,
                        onValueChange = { newItemText = it },
                        placeholder = { Text(hs.packingAddHint, fontSize = 13.sp) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("packing_add_input")
                    )
                    Button(
                        onClick = {
                            val trimmed = newItemText.trim()
                            if (trimmed.isNotEmpty()) {
                                persist(listOf(PackingItem(label = trimmed, checked = false)) + items)
                                newItemText = ""
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IosSystemBlue),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("packing_add_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = hs.packingAddButton)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 310.dp)
                ) {
                    items(items, key = { it.id }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    persist(items.map { if (it.id == item.id) it.copy(checked = !it.checked) else it })
                                }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = item.checked,
                                onCheckedChange = { checked ->
                                    persist(items.map { if (it.id == item.id) it.copy(checked = checked) else it })
                                },
                                colors = CheckboxDefaults.colors(checkedColor = FiMeshConnected)
                            )
                            Text(
                                text = item.label,
                                color = if (item.checked) FiSecondaryText else FiPrimary,
                                textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
                                fontSize = 14.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { persist(items.filterNot { it.id == item.id }) }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete",
                                    tint = FiSecondaryText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        HorizontalDivider(color = FiBorder, thickness = 0.5.dp)
                    }
                }
            }
        }
    }
}

@Composable
fun HikePlannerDialog(
    onDismiss: () -> Unit
) {
    val hs = LocalHikingStrings.current
    var distStr by remember { mutableStateOf("6.5") }
    var elevStr by remember { mutableStateOf("850") }
    var startStr by remember { mutableStateOf("7") }
    var sunsetStr by remember { mutableStateOf("18") }
    var hotWeather by remember { mutableStateOf(false) }

    val distance = distStr.replace(",", ".").toDoubleOrNull() ?: 5.0
    val elevation = elevStr.toIntOrNull() ?: 600
    val startHour = (startStr.toIntOrNull() ?: 7).coerceIn(0, 23)
    val sunsetHour = (sunsetStr.toIntOrNull() ?: 18).coerceIn(12, 22)
    val result = remember(distance, elevation, startHour, sunsetHour, hotWeather) {
        calculateHikePlan(distance, elevation, startHour, sunsetHour, hotWeather)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(20.dp, RoundedCornerShape(22.dp))
                .clip(RoundedCornerShape(22.dp)),
            color = FiSurface
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Calculate,
                            contentDescription = hs.plannerTitle,
                            tint = IosSystemBlue,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = hs.plannerTitle,
                            color = FiPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("planner_close_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = hs.nightClose, tint = FiSecondaryText)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = distStr,
                        onValueChange = { distStr = it },
                        label = { Text(hs.plannerDistanceLabel, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("planner_distance_input")
                    )
                    OutlinedTextField(
                        value = elevStr,
                        onValueChange = { elevStr = it },
                        label = { Text(hs.plannerElevationLabel, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("planner_elevation_input")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = startStr,
                        onValueChange = { startStr = it },
                        label = { Text(hs.plannerStartHourLabel, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("planner_start_input")
                    )
                    OutlinedTextField(
                        value = sunsetStr,
                        onValueChange = { sunsetStr = it },
                        label = { Text(hs.plannerSunsetHourLabel, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("planner_sunset_input")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(hs.plannerHotWeatherLabel, color = FiPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Switch(
                        checked = hotWeather,
                        onCheckedChange = { hotWeather = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = MeshAmber),
                        modifier = Modifier.testTag("planner_hot_switch")
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    color = FiSurfaceVariant,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PlannerResultRow(
                            label = hs.plannerAscentLabel,
                            value = hs.plannerDurationFormat(result.ascentMinutes / 60, result.ascentMinutes % 60),
                            valueColor = FiPrimary
                        )
                        PlannerResultRow(
                            label = hs.plannerRoundTripLabel,
                            value = hs.plannerDurationFormat(result.roundTripMinutes / 60, result.roundTripMinutes % 60),
                            valueColor = FiPrimary
                        )
                        PlannerResultRow(
                            label = hs.plannerWaterLabel,
                            value = hs.plannerWaterFormat(String.format(Locale.US, "%.1f", result.waterLiters)),
                            valueColor = IosSystemBlue
                        )
                        PlannerResultRow(
                            label = hs.plannerTurnaroundLabel,
                            value = String.format(Locale.US, "%02d:%02d", result.turnaroundHour, result.turnaroundMinute),
                            valueColor = if (result.exceedsSunset) SosCrimson else FiMeshConnected
                        )
                    }
                }

                if (result.exceedsSunset) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SosCrimson.copy(alpha = 0.12f))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = SosCrimson,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(hs.plannerSunsetWarning, color = SosCrimson, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlannerResultRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = FiSecondaryText, fontSize = 13.sp)
        Text(value, color = valueColor, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun HikeLogDialog(
    store: HikingDataStore,
    isPremium: Boolean = false,
    onRequirePremium: () -> Unit = {},
    onLogCountChanged: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val hs = LocalHikingStrings.current
    val ps = LocalProFeaturesStrings.current
    val context = LocalContext.current
    var logs by remember { mutableStateOf(store.loadHikeLogs()) }
    var showForm by remember { mutableStateOf(false) }

    var trailName by remember { mutableStateOf("") }
    var distStr by remember { mutableStateOf("") }
    var elevStr by remember { mutableStateOf("") }
    var durStr by remember { mutableStateOf("") }
    var notesStr by remember { mutableStateOf("") }

    val totalKm = logs.sumOf { it.distanceKm }
    val highestM = logs.maxOfOrNull { it.maxElevationM } ?: 0

    fun persist(next: List<HikeLogEntry>) {
        logs = next
        store.saveHikeLogs(next)
        onLogCountChanged(next.size)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(20.dp, RoundedCornerShape(22.dp))
                .clip(RoundedCornerShape(22.dp)),
            color = FiSurface
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.HistoryEdu,
                            contentDescription = hs.logTitle,
                            tint = MeshAmber,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = hs.logTitle,
                            color = FiPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                if (isPremium) {
                                    val report = buildString {
                                        appendLine("${hs.logTitle} (${hs.logSummary(logs.size, String.format(Locale.US, "%.1f", totalKm), highestM)})")
                                        logs.forEach { e ->
                                            appendLine("- ${e.trailName}: ${String.format(Locale.US, "%.1f", e.distanceKm)} km, ${e.maxElevationM} m, ${String.format(Locale.US, "%.1f", e.durationHours)} h${if (e.notes.isNotBlank()) " — ${e.notes}" else ""}")
                                        }
                                    }
                                    ProFeaturesStore.sharePlainText(context, hs.logTitle, report)
                                } else {
                                    onRequirePremium()
                                }
                            },
                            modifier = Modifier.testTag("hike_log_export_button")
                        ) {
                            if (isPremium) {
                                Icon(Icons.Rounded.Share, contentDescription = ps.exportShareButton, tint = IosSystemBlue, modifier = Modifier.size(19.dp))
                            } else {
                                Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Share, contentDescription = ps.exportShareButton, tint = FiSecondaryText, modifier = Modifier.size(18.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = "PRO",
                                        tint = MeshAmber,
                                        modifier = Modifier.size(11.dp).align(Alignment.BottomEnd)
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("hike_log_close_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = hs.nightClose, tint = FiSecondaryText)
                        }
                    }
                }

                Text(
                    text = hs.logSummary(logs.size, String.format(Locale.US, "%.1f", totalKm), highestM),
                    color = FiSecondaryText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(10.dp))

                if (showForm) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = trailName,
                            onValueChange = { trailName = it },
                            label = { Text(hs.logTrailNameLabel, fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("hike_log_trail_input")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = distStr,
                                onValueChange = { distStr = it },
                                label = { Text(hs.logDistanceLabel, fontSize = 11.sp, maxLines = 1) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = elevStr,
                                onValueChange = { elevStr = it },
                                label = { Text(hs.logMaxElevLabel, fontSize = 11.sp, maxLines = 1) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = durStr,
                                onValueChange = { durStr = it },
                                label = { Text(hs.logDurationLabel, fontSize = 11.sp, maxLines = 1) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = notesStr,
                            onValueChange = { notesStr = it },
                            label = { Text(hs.logNotesLabel, fontSize = 12.sp) },
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TextButton(
                                onClick = { showForm = false },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text(hs.nightClose, color = FiSecondaryText)
                            }
                            Button(
                                onClick = {
                                    val name = trailName.trim()
                                    if (name.isNotEmpty()) {
                                        val entry = HikeLogEntry(
                                            trailName = name,
                                            distanceKm = distStr.replace(",", ".").toDoubleOrNull() ?: 0.0,
                                            maxElevationM = elevStr.toIntOrNull() ?: 0,
                                            durationHours = durStr.replace(",", ".").toDoubleOrNull() ?: 0.0,
                                            notes = notesStr.trim()
                                        )
                                        persist(listOf(entry) + logs)
                                        trailName = ""
                                        distStr = ""
                                        elevStr = ""
                                        durStr = ""
                                        notesStr = ""
                                        showForm = false
                                        Toast.makeText(context, hs.logSavedToast, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = IosSystemBlue),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("hike_log_save_button")
                            ) {
                                Text(hs.logSave, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    Button(
                        onClick = { showForm = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IosSystemBlue),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("hike_log_add_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(hs.logAddButton, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (logs.isEmpty()) {
                    Text(
                        text = hs.logEmpty,
                        color = FiSecondaryText,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(logs, key = { it.id }) { entry ->
                            Surface(
                                color = FiSurfaceVariant,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.trailName,
                                            color = FiPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "${String.format(Locale.US, "%.1f", entry.distanceKm)} km • ${entry.maxElevationM} m • ${String.format(Locale.US, "%.1f", entry.durationHours)} h",
                                            color = FiSecondaryText,
                                            fontSize = 11.sp
                                        )
                                        if (entry.notes.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = entry.notes,
                                                color = FiPrimary.copy(alpha = 0.85f),
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { persist(logs.filterNot { it.id == entry.id }) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete",
                                            tint = IosSystemRed,
                                            modifier = Modifier.size(18.dp)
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
