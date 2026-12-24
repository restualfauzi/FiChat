package com.visentastudio.fichat.ui.tools

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.visentastudio.fichat.domain.model.MeshDevice
import com.visentastudio.fichat.domain.model.MeshHardwareStatus
import com.visentastudio.fichat.domain.model.MeshMessage
import com.visentastudio.fichat.domain.model.MeshStatus
import com.visentastudio.fichat.domain.model.MeshTransferProgress
import com.visentastudio.fichat.domain.model.MessageType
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ---- TOOL 4: OFFLINE DROP (BROADCAST PHOTO/FILE KE SEMUA NODE MESH) ----
@Composable
fun OfflineDropDialog(
    connectedDevices: List<MeshDevice>,
    transferProgress: MeshTransferProgress?,
    onBroadcastPayload: (String, MessageType) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val ts = com.visentastudio.fichat.ui.localization.LocalToolsStrings.current
    val scope = rememberCoroutineScope()
    val meshCount = remember(connectedDevices) { connectedDevices.count { !it.isCloud && it.isConnected } }
    var isCompressing by remember { mutableStateOf(false) }
    var lastStatus by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isCompressing = true
        lastStatus = null
        scope.launch {
            val base64 = withContext(Dispatchers.IO) { ImageUtils.uriToBase64(context, uri) }
            isCompressing = false
            if (!base64.isNullOrBlank()) {
                onBroadcastPayload(base64, MessageType.IMAGE_FILE)
                lastStatus = ts.dropPhotoSent(meshCount)
                Toast.makeText(context, lastStatus, Toast.LENGTH_SHORT).show()
            } else {
                lastStatus = ts.dropPhotoFailed
            }
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isCompressing = true
        lastStatus = null
        scope.launch {
            val payload = withContext(Dispatchers.IO) { ImageUtils.fileUriToMeshPayload(context, uri) }
            isCompressing = false
            if (!payload.isNullOrBlank()) {
                onBroadcastPayload(payload, MessageType.IMAGE_FILE)
                lastStatus = ts.dropFileSent(meshCount)
                Toast.makeText(context, lastStatus, Toast.LENGTH_SHORT).show()
            } else {
                lastStatus = ts.dropFileFailed
            }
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
                .testTag("offline_drop_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = FiSurface,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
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
                            Icon(Icons.Rounded.FileUpload, contentDescription = null, tint = MeshCobalt, modifier = Modifier.size(24.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(ts.dropTitle, style = FiTypography.titleMedium, fontWeight = FontWeight.Bold, color = FiPrimary)
                            Text(ts.dropSubtitle, style = FiTypography.labelSmall, color = FiSecondaryText)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = ts.close, tint = FiSecondaryText)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = FiSurfaceVariant.copy(alpha = 0.6f)
                ) {
                    Text(
                        text = if (meshCount > 0) ts.dropConnectedDesc(meshCount) else ts.dropIdleDesc,
                        fontSize = 12.sp,
                        color = FiSecondaryText,
                        modifier = Modifier.padding(12.dp),
                        lineHeight = 16.sp
                    )
                }

                if (isCompressing || transferProgress != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    val label = if (isCompressing) {
                        ts.dropCompressing
                    } else {
                        ts.dropSendingVia(
                            transferProgress?.transport ?: "BLE",
                            ((transferProgress?.progress ?: 0f) * 100).toInt()
                        )
                    }
                    Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = MeshCobalt)
                    Spacer(modifier = Modifier.height(4.dp))
                    if (transferProgress != null && !isCompressing) {
                        LinearProgressIndicator(
                            progress = { transferProgress.progress.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                            color = MeshCobalt,
                            trackColor = FiBorder
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                            color = MeshCobalt,
                            trackColor = FiBorder
                        )
                    }
                }

                if (lastStatus != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(lastStatus.orEmpty(), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = FiMeshConnected)
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    enabled = !isCompressing,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("offline_drop_photo_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = FiButtonContainer, contentColor = FiButtonContent)
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(ts.dropSendPhotoButton, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = { filePicker.launch(arrayOf("*/*")) },
                    enabled = !isCompressing,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("offline_drop_file_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, FiBorder)
                ) {
                    Icon(Icons.Rounded.AttachFile, contentDescription = null, tint = FiPrimary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(ts.dropSendFileButton, fontWeight = FontWeight.SemiBold, color = FiPrimary)
                }
            }
        }
    }
}

// ---- TOOL 5: DIAGNOSTIK MESH & ANTREAN PESAN ----
@Composable
fun MeshDiagnosticsDialog(
    meshStatus: MeshStatus,
    hardwareStatus: MeshHardwareStatus,
    connectedDevices: List<MeshDevice>,
    transferProgress: MeshTransferProgress?,
    recentOfflineMessages: List<MeshMessage>,
    onResendMessage: (MeshMessage) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val ts = com.visentastudio.fichat.ui.localization.LocalToolsStrings.current
    val bleCount = remember(connectedDevices) { connectedDevices.count { !it.isCloud && it.isConnected } }
    val cloudCount = remember(connectedDevices) { connectedDevices.count { it.isCloud } }
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .testTag("mesh_diagnostics_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = FiSurface,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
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
                            Icon(Icons.Rounded.MonitorHeart, contentDescription = null, tint = FiMeshConnected, modifier = Modifier.size(24.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(ts.diagTitle, style = FiTypography.titleMedium, fontWeight = FontWeight.Bold, color = FiPrimary)
                            Text(ts.diagStatusLabel(meshStatus.name), style = FiTypography.labelSmall, color = FiSecondaryText)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = ts.close, tint = FiSecondaryText)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = FiBorder, thickness = 0.5.dp)
                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Hardware status grid
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = FiSurfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(0.5.dp, FiBorder)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            DiagRow("Bluetooth", hardwareStatus.isBluetoothEnabled, ts.active, ts.inactive)
                            DiagRow(ts.diagLocationLabel, hardwareStatus.isLocationEnabled, ts.active, ts.inactive)
                            DiagRow(ts.diagPermissionsLabel, hardwareStatus.hasPermissions, ts.active, ts.inactive)
                            HorizontalDivider(color = FiBorder, thickness = 0.5.dp)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(ts.diagBleNodesLabel, fontSize = 12.sp, color = FiSecondaryText)
                                Text(ts.diagActiveCount(bleCount), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = FiPrimary)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(ts.diagCloudNodesLabel, fontSize = 12.sp, color = FiSecondaryText)
                                Text(ts.diagOnlineCount(cloudCount), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = FiPrimary)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(ts.diagTransferPathLabel, fontSize = 12.sp, color = FiSecondaryText)
                                Text(
                                    text = transferProgress?.let { "${it.transport} (${(it.progress * 100).toInt()}%)" } ?: ts.diagBleStandby,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = MeshCobalt
                                )
                            }
                        }
                    }

                    Text(
                        text = ts.diagRecentOfflineTitle(recentOfflineMessages.size),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = FiSecondaryText
                    )

                    if (recentOfflineMessages.isEmpty()) {
                        Text(
                            text = ts.diagEmptyHistory,
                            fontSize = 12.sp,
                            color = FiSecondaryText,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        recentOfflineMessages.forEach { msg ->
                            val preview = when {
                                msg.type == MessageType.IMAGE_FILE && msg.content.startsWith("FILE:") -> ts.diagPreviewFile
                                msg.type == MessageType.IMAGE_FILE -> ts.diagPreviewPhoto
                                msg.type == MessageType.AUDIO_VOICE_NOTE -> ts.diagPreviewVoice
                                msg.type == MessageType.SOS_BEACON -> ts.diagPreviewSos
                                msg.type == MessageType.PRIVATE_ENCRYPTED &&
                                    (msg.content.startsWith("E2E1:") || msg.content.startsWith("E2E2:")) -> ts.diagPreviewE2ee
                                else -> msg.content
                            }
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = FiSurfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(0.5.dp, FiBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = preview,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = FiPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${timeFormat.format(Date(msg.timestamp))} • Hop: ${msg.hopCount}",
                                            fontSize = 10.sp,
                                            color = FiSecondaryText
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            onResendMessage(msg)
                                            Toast.makeText(context, ts.diagResendToast, Toast.LENGTH_SHORT).show()
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Replay,
                                            contentDescription = ts.diagResendDesc,
                                            tint = MeshCobalt,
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

@Composable
private fun DiagRow(label: String, isOk: Boolean, activeLabel: String, inactiveLabel: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 12.sp, color = FiSecondaryText)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (isOk) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = if (isOk) FiMeshConnected else MeshAmber,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = if (isOk) activeLabel else inactiveLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (isOk) FiMeshConnected else MeshAmber
            )
        }
    }
}

// ---- TOOL 6: PANDUAN SURVIVAL & P3K OFFLINE ----
private data class SurvivalCardData(
    val title: String,
    val tag: String,
    val accent: Color,
    val steps: List<String>
)

@Composable
fun SurvivalGuideDialog(
    languageCode: String = "SYSTEM",
    onDismiss: () -> Unit
) {
    val ts = com.visentastudio.fichat.ui.localization.LocalToolsStrings.current
    val localizedEntries = remember(languageCode) {
        com.visentastudio.fichat.ui.localization.survivalGuidesFor(languageCode)
    }
    val accents = remember {
        listOf(MeshCobalt, SosCrimson, MeshAmber, MeshAmber, SosCrimson, FiMeshConnected)
    }
    val guides = remember(localizedEntries) {
        localizedEntries.mapIndexed { idx, entry ->
            SurvivalCardData(
                title = entry.title,
                tag = entry.tag,
                accent = accents.getOrElse(idx) { MeshCobalt },
                steps = entry.steps
            )
        }
    }

    var searchQuery by remember { mutableStateOf("") }
    var expandedIndex by remember { mutableStateOf<Int?>(0) }
    val filtered = remember(searchQuery, guides) {
        guides.mapIndexed { idx, g -> idx to g }.filter { (_, g) ->
            if (searchQuery.isBlank()) true
            else g.title.contains(searchQuery, ignoreCase = true) ||
                g.tag.contains(searchQuery, ignoreCase = true) ||
                g.steps.any { it.contains(searchQuery, ignoreCase = true) }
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
                .testTag("survival_guide_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = FiSurface,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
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
                            Icon(Icons.Rounded.MedicalServices, contentDescription = null, tint = SosCrimson, modifier = Modifier.size(24.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(ts.survivalTitle, style = FiTypography.titleMedium, fontWeight = FontWeight.Bold, color = FiPrimary)
                            Text(ts.survivalSubtitle, style = FiTypography.labelSmall, color = FiSecondaryText)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = ts.close, tint = FiSecondaryText)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(ts.survivalSearchHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("survival_search_input")
                )
                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 390.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filtered.forEach { (origIdx, card) ->
                        val isExpanded = expandedIndex == origIdx
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { expandedIndex = if (isExpanded) null else origIdx },
                            shape = RoundedCornerShape(14.dp),
                            color = FiSurfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(0.5.dp, FiBorder)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(card.accent.copy(alpha = 0.14f))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(card.tag, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = card.accent)
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(card.title, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = FiPrimary)
                                    }
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        tint = FiSecondaryText
                                    )
                                }
                                AnimatedVisibility(visible = isExpanded) {
                                    Column(
                                        modifier = Modifier.padding(top = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        card.steps.forEachIndexed { idx, step ->
                                            Text(
                                                text = "${idx + 1}. $step",
                                                fontSize = 12.sp,
                                                color = FiSecondaryText,
                                                lineHeight = 16.5.sp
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
}
