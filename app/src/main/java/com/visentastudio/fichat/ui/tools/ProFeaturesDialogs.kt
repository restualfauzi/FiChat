package com.visentastudio.fichat.ui.tools

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import com.visentastudio.fichat.ui.components.bounceClick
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MedicalInformation
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.visentastudio.fichat.data.pro.MedicalProfile
import com.visentastudio.fichat.data.pro.ProFeaturesStore
import com.visentastudio.fichat.data.pro.RepeaterConfig
import com.visentastudio.fichat.data.pro.SavedGpxRoute
import com.visentastudio.fichat.ui.localization.LocalAppStrings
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

@Composable
fun GpxRoutesDialog(
    store: ProFeaturesStore,
    currentLocation: Pair<Double, Double>,
    onRouteCountChanged: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val ps = LocalProFeaturesStrings.current
    val context = LocalContext.current
    var routes by remember { mutableStateOf(store.loadGpxRoutes()) }
    var routeName by remember { mutableStateOf("") }

    fun persist(next: List<SavedGpxRoute>) {
        routes = next
        store.saveGpxRoutes(next)
        onRouteCountChanged(next.size)
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val parsed = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull()?.let { ProFeaturesStore.parseGpxXml(it) }
        if (parsed != null) {
            persist(listOf(parsed) + routes)
            Toast.makeText(context, ps.gpxImportedToast(parsed.name, parsed.pointCount), Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, ps.gpxImportFailedToast, Toast.LENGTH_SHORT).show()
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        com.visentastudio.fichat.ui.components.SpringDialogContainer {
            Surface(
                modifier = Modifier.fillMaxWidth().shadow(20.dp, RoundedCornerShape(22.dp)).clip(RoundedCornerShape(22.dp)),
                color = FiSurface
            ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Route, contentDescription = ps.gpxTitle, tint = IosSystemBlue, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(ps.gpxTitle, color = FiPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("gpx_close_button")) {
                        Icon(Icons.Rounded.Close, contentDescription = ps.close, tint = FiSecondaryText)
                    }
                }
                Text(ps.gpxDesc, color = FiSecondaryText, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(10.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = routeName,
                        onValueChange = { routeName = it },
                        placeholder = { Text(ps.gpxRouteNameHint, fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("gpx_route_name_input")
                    )
                    Button(
                        onClick = {
                            val name = routeName.trim().ifBlank { "Track ${routes.size + 1}" }
                            val newRoute = SavedGpxRoute(
                                name = name,
                                pointCount = 1,
                                points = listOf(currentLocation)
                            )
                            persist(listOf(newRoute) + routes)
                            routeName = ""
                            Toast.makeText(context, ps.gpxSavedToast, Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IosSystemBlue),
                        modifier = Modifier.height(52.dp).testTag("gpx_save_pin_button")
                    ) {
                        Icon(Icons.Rounded.AddLocationAlt, contentDescription = ps.gpxSaveCurrentButton)
                    }
                }

                val recordedTrack = remember(context) {
                    com.visentastudio.fichat.ui.maps.MapOfflineStore(context).loadTrackPoints()
                }
                if (recordedTrack.size >= 2) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val stamp = java.text.SimpleDateFormat("dd MMM HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
                            val name = routeName.trim().ifBlank { "Map Track $stamp" }
                            val trackRoute = SavedGpxRoute(
                                name = name,
                                pointCount = recordedTrack.size,
                                points = recordedTrack.map { it.latitude to it.longitude }
                            )
                            persist(listOf(trackRoute) + routes)
                            routeName = ""
                            Toast.makeText(context, ps.gpxSavedToast, Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = FiMeshConnected),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("gpx_save_recorded_track_button")
                    ) {
                        Icon(Icons.Rounded.Route, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${ps.gpxSaveCurrentButton} (${ps.gpxPointsLabel(recordedTrack.size)})",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("*/*")) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("gpx_import_button")
                ) {
                    Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(ps.gpxImportButton, fontWeight = FontWeight.SemiBold)
                }

                Spacer(modifier = Modifier.height(12.dp))
                if (routes.isEmpty()) {
                    Text(ps.gpxEmpty, color = FiSecondaryText, fontSize = 13.sp, modifier = Modifier.padding(vertical = 18.dp))
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(routes, key = { it.id }) { route ->
                            Surface(color = FiSurfaceVariant, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(route.name, color = FiPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(ps.gpxPointsLabel(route.pointCount), color = FiSecondaryText, fontSize = 11.sp)
                                    }
                                    IconButton(onClick = {
                                        ProFeaturesStore.shareGpxFile(context, route.name, ProFeaturesStore.buildGpxXml(route))
                                    }) {
                                        Icon(Icons.Rounded.Share, contentDescription = ps.exportShareButton, tint = IosSystemBlue, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { persist(routes.filterNot { it.id == route.id }) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = IosSystemRed, modifier = Modifier.size(18.dp))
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
}

@Composable
fun MedicalIdDialog(
    store: ProFeaturesStore,
    onDismiss: () -> Unit
) {
    val ps = LocalProFeaturesStrings.current
    val context = LocalContext.current
    val initial = remember { store.loadMedicalProfile() }
    var bloodType by remember { mutableStateOf(initial.bloodType) }
    var allergies by remember { mutableStateOf(initial.allergies) }
    var emergencyContact by remember { mutableStateOf(initial.emergencyContact) }
    var customSosMsg by remember { mutableStateOf(initial.customSosMessage) }
    var includeInSos by remember { mutableStateOf(initial.includeInSos) }

    Dialog(onDismissRequest = onDismiss) {
        com.visentastudio.fichat.ui.components.SpringDialogContainer {
            Surface(
                modifier = Modifier.fillMaxWidth().shadow(20.dp, RoundedCornerShape(22.dp)).clip(RoundedCornerShape(22.dp)),
                color = FiSurface
            ) {
            Column(modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState())) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.MedicalInformation, contentDescription = ps.medTitle, tint = SosCrimson, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(ps.medTitle, color = FiPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("medical_close_button")) {
                        Icon(Icons.Rounded.Close, contentDescription = ps.close, tint = FiSecondaryText)
                    }
                }
                Text(ps.medDesc, color = FiSecondaryText, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = bloodType, onValueChange = { bloodType = it },
                    label = { Text(ps.medBloodTypeLabel, fontSize = 12.sp) }, singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("medical_blood_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = allergies, onValueChange = { allergies = it },
                    label = { Text(ps.medAllergiesLabel, fontSize = 12.sp) }, maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = emergencyContact, onValueChange = { emergencyContact = it },
                    label = { Text(ps.medEmergencyContactLabel, fontSize = 12.sp) }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = customSosMsg, onValueChange = { customSosMsg = it },
                    label = { Text(ps.medCustomSosLabel, fontSize = 12.sp) }, maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(ps.medIncludeToggle, color = FiPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Switch(
                        checked = includeInSos,
                        onCheckedChange = { includeInSos = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = SosCrimson)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = {
                        store.saveMedicalProfile(MedicalProfile(bloodType, allergies, emergencyContact, customSosMsg, includeInSos))
                        Toast.makeText(context, ps.medSavedToast, Toast.LENGTH_SHORT).show()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = IosSystemBlue),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("medical_save_button")
                ) {
                    Text(ps.medSave, fontWeight = FontWeight.Bold)
                }
            }
        }
        }
    }
}

@Composable
fun MeshRepeaterDialog(
    config: RepeaterConfig,
    onSave: (RepeaterConfig) -> Unit,
    onSendNow: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val ps = LocalProFeaturesStrings.current
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(config.enabled) }
    var intervalMin by remember { mutableIntStateOf(config.intervalMinutes) }
    var message by remember { mutableStateOf(config.message.ifBlank { ps.repDefaultMessage }) }
    val intervals = listOf(5, 15, 30, 60)

    Dialog(onDismissRequest = onDismiss) {
        com.visentastudio.fichat.ui.components.SpringDialogContainer {
            Surface(
                modifier = Modifier.fillMaxWidth().shadow(20.dp, RoundedCornerShape(22.dp)).clip(RoundedCornerShape(22.dp)),
                color = FiSurface
            ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CellTower, contentDescription = ps.repTitle, tint = FiMeshConnected, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(ps.repTitle, color = FiPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("repeater_close_button")) {
                        Icon(Icons.Rounded.Close, contentDescription = ps.close, tint = FiSecondaryText)
                    }
                }
                Text(ps.repDesc, color = FiSecondaryText, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(ps.repEnableToggle, color = FiPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Switch(
                        checked = enabled,
                        onCheckedChange = {
                            enabled = it
                            onSave(RepeaterConfig(it, intervalMin, message))
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = FiMeshConnected),
                        modifier = Modifier.testTag("repeater_enable_switch")
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(ps.repIntervalLabel, color = FiSecondaryText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    intervals.forEach { m ->
                        val selected = intervalMin == m
                        FilterChip(
                            selected = selected,
                            onClick = {
                                intervalMin = m
                                onSave(RepeaterConfig(enabled, m, message))
                            },
                            label = { Text(ps.repMinutesOption(m), fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = IosSystemBlue.copy(alpha = 0.16f),
                                selectedLabelColor = IosSystemBlue
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = message, onValueChange = { message = it },
                    label = { Text(ps.repMessageLabel, fontSize = 12.sp) }, maxLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("repeater_message_input")
                )

                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = {
                        val trimmed = message.trim().ifBlank { ps.repDefaultMessage }
                        onSave(RepeaterConfig(enabled, intervalMin, trimmed))
                        onSendNow(trimmed)
                        Toast.makeText(context, ps.repSentToast, Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = IosSystemBlue),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("repeater_send_now_button")
                ) {
                    Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(ps.repSendNow, fontWeight = FontWeight.Bold)
                }
            }
        }
        }
    }
}

@Composable
fun ChatVaultDialog(
    store: ProFeaturesStore,
    partnerNames: Map<String, String> = emptyMap(),
    onLockedCountChanged: (Int) -> Unit = {},
    onDismiss: () -> Unit
) {
    val ps = LocalProFeaturesStrings.current
    val context = LocalContext.current
    var lockedIds by remember { mutableStateOf(store.loadLockedChatIds().toList()) }
    var showBadge by remember { mutableStateOf(store.isProBadgeVisible()) }

    Dialog(onDismissRequest = onDismiss) {
        com.visentastudio.fichat.ui.components.SpringDialogContainer {
            Surface(
                modifier = Modifier.fillMaxWidth().shadow(20.dp, RoundedCornerShape(22.dp)).clip(RoundedCornerShape(22.dp)),
                color = FiSurface
            ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Lock, contentDescription = ps.vaultTitle, tint = MeshAmber, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(ps.vaultTitle, color = FiPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("vault_close_button")) {
                        Icon(Icons.Rounded.Close, contentDescription = ps.close, tint = FiSecondaryText)
                    }
                }
                Text(ps.vaultDesc, color = FiSecondaryText, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(ps.vaultShowProBadge, color = FiPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Switch(
                        checked = showBadge,
                        onCheckedChange = {
                            showBadge = it
                            store.setProBadgeVisible(it)
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = MeshAmber),
                        modifier = Modifier.testTag("vault_pro_badge_switch")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = FiBorder, thickness = 0.5.dp)
                Spacer(modifier = Modifier.height(10.dp))

                if (lockedIds.isEmpty()) {
                    Text(ps.vaultEmpty, color = FiSecondaryText, fontSize = 12.sp, modifier = Modifier.padding(vertical = 12.dp))
                } else {
                    lockedIds.forEach { partnerId ->
                        val resolvedName = partnerNames[partnerId]?.takeIf { it.isNotBlank() }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = resolvedName ?: partnerId.take(22),
                                    color = FiPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                                if (resolvedName != null) {
                                    Text(
                                        text = partnerId.take(22),
                                        color = FiSecondaryText,
                                        fontSize = 10.5.sp,
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = {
                                    val next = store.toggleLockedChat(partnerId).toList()
                                    lockedIds = next
                                    onLockedCountChanged(next.size)
                                    Toast.makeText(context, ps.vaultUnlockedToast, Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(ps.vaultUnlockAction, fontSize = 11.sp)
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
fun OutdoorThemePickerDialog(
    currentPref: String,
    isPremium: Boolean,
    onSelectTheme: (String) -> Unit,
    onRequirePremium: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val ps = LocalProFeaturesStrings.current

    val standardOptions = listOf(
        Triple("LIGHT", strings.themeLight, Color(0xFFF6F8FB)),
        Triple("DARK", strings.themeDark, Color(0xFF05080F)),
        Triple("SYSTEM", strings.themeSystem, Color(0xFF475569))
    )
    val proOptions = listOf(
        Triple("AMOLED", ps.themeAmoled, Color(0xFF000000)),
        Triple("TACTICAL_OLIVE", ps.themeTacticalOlive, Color(0xFF24301E)),
        Triple("SLATE_NIGHT", ps.themeSlateNight, Color(0xFF1E293B))
    )

    Dialog(onDismissRequest = onDismiss) {
        com.visentastudio.fichat.ui.components.SpringDialogContainer {
            Surface(
                modifier = Modifier.fillMaxWidth().shadow(20.dp, RoundedCornerShape(22.dp)).clip(RoundedCornerShape(22.dp)),
                color = FiSurface
            ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Palette, contentDescription = ps.themeDialogTitle, tint = IosSystemBlue, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(ps.themeDialogTitle, color = FiPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = ps.close, tint = FiSecondaryText)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(ps.themeFreeGroup, color = FiSecondaryText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                standardOptions.forEach { (key, label, swatch) ->
                    ThemeOptionRow(label = label, swatch = swatch, selected = currentPref == key, locked = false) {
                        onSelectTheme(key)
                        onDismiss()
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(ps.themeProGroup, color = MeshAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                proOptions.forEach { (key, label, swatch) ->
                    ThemeOptionRow(label = label, swatch = swatch, selected = currentPref == key, locked = !isPremium) {
                        if (isPremium) {
                            onSelectTheme(key)
                            onDismiss()
                        } else {
                            onDismiss()
                            onRequirePremium()
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun ThemeOptionRow(
    label: String,
    swatch: Color,
    selected: Boolean,
    locked: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .bounceClick(scaleDown = 0.97f, enableHaptics = true, showRipple = true, onClick = onClick)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(swatch)
                .border(1.dp, FiBorder, CircleShape)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(label, color = FiPrimary, fontSize = 14.sp, modifier = Modifier.weight(1f))
        if (locked) {
            com.visentastudio.fichat.ui.subscription.PremiumLockBadge(
                label = "PRO",
                compact = true
            )
        } else {
            RadioButton(
                selected = selected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(selectedColor = IosSystemBlue)
            )
        }
    }
}
