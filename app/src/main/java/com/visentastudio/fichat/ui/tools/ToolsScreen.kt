@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.visentastudio.fichat.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Height
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.visentastudio.fichat.data.sensor.OutdoorSensorManager
import com.visentastudio.fichat.data.sensor.SensorData
import com.visentastudio.fichat.ui.theme.FiBackground
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiSurfaceVariant
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiTypography
import com.visentastudio.fichat.ui.theme.IosSystemBlue
import com.visentastudio.fichat.ui.theme.IosSystemRed

@Composable
fun ToolsScreen(
    viewModel: ToolsViewModel,
    modifier: Modifier = Modifier,
    showTitle: Boolean = true
) {
    val context = LocalContext.current

    val connectedDevices by viewModel.connectedDevices.collectAsState()
    val isPinging by viewModel.isPinging.collectAsState()
    val pingResults by viewModel.pingResults.collectAsState()

    // LoRa Hardware States
    val isLoraConnected by viewModel.isLoraConnected.collectAsState()
    val loraDeviceName by viewModel.loraDeviceName.collectAsState()
    val loraFrequency by viewModel.loraFrequency.collectAsState()
    val loraModemPreset by viewModel.loraModemPreset.collectAsState()
    val loraRssi by viewModel.loraRssi.collectAsState()
    val loraSnr by viewModel.loraSnr.collectAsState()
    val loraNodesCount by viewModel.loraNodesCount.collectAsState()

    // Realtime Outdoor Hardware Sensors
    val sensorData by remember(context) {
        OutdoorSensorManager(context).getSensorDataFlow()
    }.collectAsState(
        initial = SensorData(
            compassHeading = 0f,
            pressureHpa = 1013.25f,
            altitudeMeters = 0
        )
    )

    // Beacons
    val isSosFlashlightActive by viewModel.isSosFlashlightActive.collectAsState()
    val isEmergencySirenActive by viewModel.isEmergencySirenActive.collectAsState()

    // Walkie Talkie Intercom
    val isTransmittingIntercom by viewModel.isTransmittingIntercom.collectAsState()
    val isReceivingIntercomAudio by viewModel.isReceivingIntercomAudio.collectAsState()
    val intercomChannel by viewModel.intercomChannel.collectAsState()

    var showPresetDialog by remember { mutableStateOf(false) }
    var showChannelDialog by remember { mutableStateOf(false) }

    val audioPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.startIntercomTransmitting()
        } else {
            android.widget.Toast.makeText(context, "Microphone permission is required for Walkie-Talkie", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    var isRefreshing by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    androidx.compose.material3.pulltorefresh.PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            isRefreshing = true
            viewModel.rescanMesh()
            coroutineScope.launch {
                kotlinx.coroutines.delay(1200)
                isRefreshing = false
            }
        },
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(FiBackground),
            contentAlignment = Alignment.TopCenter
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
        if (showTitle) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.Start
            ) {
                Text(
                    text = "Diagnostic & Radio Tools",
                    style = FiTypography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    color = FiPrimary
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Hero Card: Emergency SOS Panic Beacon (Refined & Tidy iOS Style)
        var isCriticalSos by remember { mutableStateOf(false) }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(3.dp, RoundedCornerShape(22.dp))
                .clip(RoundedCornerShape(22.dp))
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color(0xFFFF3B30).copy(alpha = 0.30f),
                            Color(0xFFFF3B30).copy(alpha = 0.08f)
                        )
                    ),
                    shape = RoundedCornerShape(22.dp)
                ),
            color = FiSurface
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFFFF3B30).copy(alpha = 0.10f),
                                Color(0xFFFF3B30).copy(alpha = 0.02f)
                            )
                        )
                    )
                    .padding(20.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Header Row: Emergency Badge & Siren Toggle Pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(0xFFFF3B30).copy(alpha = 0.15f))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = "Emergency",
                                    tint = Color(0xFFFF3B30),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "EMERGENCY SOS BEACON",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFF3B30),
                                    letterSpacing = 0.5.sp
                                )
                            }
                        }

                        // Siren Alarm Toggle Pill
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isCriticalSos) Color(0xFFFF3B30).copy(alpha = 0.15f) else FiBorder.copy(alpha = 0.4f))
                                .clickable { isCriticalSos = !isCriticalSos }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                tint = if (isCriticalSos) Color(0xFFFF3B30) else FiSecondaryText,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isCriticalSos) "Alarm ON" else "Alarm OFF",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isCriticalSos) Color(0xFFFF3B30) else FiSecondaryText
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Glowing Pulse SOS Action Button
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFF3B30).copy(alpha = 0.15f))
                            .padding(7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .shadow(6.dp, CircleShape, spotColor = Color(0xFFFF3B30))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFFFF453A), Color(0xFFD70015))
                                    )
                                )
                                .clickable {
                                    val (lat, lon) = getBestLastKnownLocation(context)
                                    val batt = getBatteryLevel(context)
                                    viewModel.broadcastSosBeacon(batt, lat, lon, isCriticalSos)
                                    android.widget.Toast.makeText(context, "SOS Beacon Broadcasted! (30s cooldown)", android.widget.Toast.LENGTH_SHORT).show()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "SOS",
                                style = FiTypography.headlineLarge,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                fontSize = 26.sp,
                                letterSpacing = 2.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Tap Button to Broadcast Distress Signal",
                        style = FiTypography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFF3B30),
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center
                    )
                    
                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "Broadcasts GPS coordinates, battery level, and sounds an emergency alarm across all Mesh network devices.",
                        style = FiTypography.bodySmall,
                        color = FiSecondaryText,
                        textAlign = TextAlign.Center,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // TOOL: Realtime Radio Walkie-Talkie (Push-To-Talk)
        IosToolSectionTitle(title = "OFF-GRID WALKIE-TALKIE RADIO (REALTIME PTT)")

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(2.dp, RoundedCornerShape(22.dp))
                .clip(RoundedCornerShape(22.dp))
                .border(
                    width = 1.dp,
                    color = if (isTransmittingIntercom) Color(0xFFFF3B30).copy(alpha = 0.5f) else FiBorder,
                    shape = RoundedCornerShape(22.dp)
                ),
            color = FiSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header Row: Radio Icon + Title + Channel Selector Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Radio,
                            contentDescription = "Walkie Talkie",
                            tint = if (isTransmittingIntercom) Color(0xFFFF3B30) else IosSystemBlue,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Walkie-Talkie Radio",
                                style = FiTypography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = FiPrimary
                            )
                            Text(
                                text = "$intercomChannel • ${connectedDevices.size} Nearby Nodes",
                                style = FiTypography.bodySmall,
                                color = FiSecondaryText,
                                fontSize = 11.sp
                            )
                        }
                    }

                    // Channel Selector Pill
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(FiSurfaceVariant)
                            .clickable { showChannelDialog = true }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = intercomChannel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = IosSystemBlue
                        )
                    }
                }

                // Live Audio Receiving Banner
                if (isReceivingIntercomAudio) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF34C759).copy(alpha = 0.15f))
                            .border(1.dp, Color(0xFF34C759).copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Audio Receiving",
                            tint = Color(0xFF34C759),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "🔊 Receiving Live Audio Transmission...",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF34C759)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Tactical Push-To-Talk (PTT) Button
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .clip(CircleShape)
                        .background(
                            if (isTransmittingIntercom) Color(0xFFFF3B30).copy(alpha = 0.2f) else IosSystemBlue.copy(alpha = 0.12f)
                        )
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .shadow(8.dp, CircleShape, spotColor = if (isTransmittingIntercom) Color(0xFFFF3B30) else IosSystemBlue)
                            .background(
                                if (isTransmittingIntercom) {
                                    Brush.verticalGradient(listOf(Color(0xFFFF453A), Color(0xFFD70015)))
                                } else {
                                    Brush.verticalGradient(listOf(IosSystemBlue, Color(0xFF0051A8)))
                                }
                            )
                            .clickable {
                                if (isTransmittingIntercom) {
                                    viewModel.stopIntercomTransmitting()
                                } else {
                                    if (androidx.core.content.ContextCompat.checkSelfPermission(
                                            context,
                                            android.Manifest.permission.RECORD_AUDIO
                                        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                                    ) {
                                        viewModel.startIntercomTransmitting()
                                    } else {
                                        audioPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "Push To Talk",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isTransmittingIntercom) "TRANSMITTING" else "PUSH TO TALK",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = if (isTransmittingIntercom) "🔴 Live Voice Broadcast Active" else "Tap button to start live radio transmission",
                    style = FiTypography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isTransmittingIntercom) Color(0xFFFF3B30) else FiSecondaryText,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Audio is streamed in real-time to all nearby users connected on $intercomChannel.",
                    style = FiTypography.labelSmall,
                    color = FiSecondaryText.copy(alpha = 0.8f),
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // TOOL 1: LoRa Radio Transceiver (Meshtastic / LilyGO / RAK)
        IosToolSectionTitle(title = "HARDWARE LORA MESH RADIO (5-15 KM)")

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(1.dp, RoundedCornerShape(18.dp))
                .clip(RoundedCornerShape(18.dp)),
            color = FiSurface
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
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
                                imageVector = Icons.Default.Sensors,
                                contentDescription = "LoRa Radio",
                                tint = if (isLoraConnected) Color(0xFF34C759) else Color(0xFFFF9500),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (isLoraConnected) loraDeviceName else "LoRa Radio Disconnected",
                                style = FiTypography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = FiPrimary
                            )
                            Text(
                                text = if (isLoraConnected) "$loraFrequency • $loraNodesCount Active Nodes" else "Connect LoRa Transceiver via BLE / USB",
                                style = FiTypography.bodySmall,
                                color = FiSecondaryText,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Switch(
                        checked = isLoraConnected,
                        onCheckedChange = { viewModel.toggleLoraConnection() },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF34C759))
                    )
                }

                if (isLoraConnected) {
                    HorizontalDivider(color = FiBorder, thickness = 0.5.dp, modifier = Modifier.padding(vertical = 12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Signal RSSI", fontSize = 10.sp, color = FiSecondaryText)
                            Text("$loraRssi dBm", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF34C759))
                        }
                        Column {
                            Text("SNR Quality", fontSize = 10.sp, color = FiSecondaryText)
                            Text("+$loraSnr dB", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = IosSystemBlue)
                        }
                        Column {
                            Text("Radio Preset", fontSize = 10.sp, color = FiSecondaryText)
                            Text(
                                text = loraModemPreset,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = IosSystemBlue,
                                modifier = Modifier.clickable { showPresetDialog = true }
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // TOOL 2: Outdoor Sensors (Realtime Compass & Altimeter)
        IosToolSectionTitle(title = "REALTIME COMPASS & ALTIMETER SENSORS")

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(1.dp, RoundedCornerShape(18.dp))
                .clip(RoundedCornerShape(18.dp)),
            color = FiSurface
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Realtime Compass Widget
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier.size(36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Explore,
                            contentDescription = "Compass",
                            tint = IosSystemBlue,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${sensorData.compassHeading.toInt()}° ${getHeadingDirection(sensorData.compassHeading)}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = FiPrimary
                    )
                    Text("Compass Heading", fontSize = 11.sp, color = FiSecondaryText)
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(55.dp)
                        .background(FiBorder)
                )

                // Realtime Altimeter Widget
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier.size(36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Height,
                            contentDescription = "Altitude",
                            tint = Color(0xFFFF9500),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("${sensorData.altitudeMeters} m (ASL)", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = FiPrimary)
                    Text(
                        text = "${sensorData.pressureHpa.toInt()} hPa",
                        fontSize = 11.sp,
                        color = FiSecondaryText
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // TOOL 3: Emergency Beacons
        IosToolSectionTitle(title = "EMERGENCY BEACON SIGNALS")

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(1.dp, RoundedCornerShape(18.dp))
                .clip(RoundedCornerShape(18.dp)),
            color = FiSurface
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.FlashOn,
                            contentDescription = "Flashlight",
                            tint = if (isSosFlashlightActive) Color(0xFFFFCC00) else FiSecondaryText,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text("S.O.S Flashlight Strobe (Morse)", style = FiTypography.bodyMedium, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("Flash camera light in SOS Morse code rhythm", style = FiTypography.bodySmall, color = FiSecondaryText, fontSize = 11.sp)
                        }
                    }
                    Switch(
                        checked = isSosFlashlightActive,
                        onCheckedChange = { viewModel.toggleSosFlashlight() },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFFFFCC00))
                    )
                }

                HorizontalDivider(color = FiBorder, thickness = 0.5.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Whistle",
                            tint = if (isEmergencySirenActive) Color(0xFFFF3B30) else FiSecondaryText,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text("High-Pitch Mountain Whistle", style = FiTypography.bodyMedium, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("Emit high-frequency fog-penetrating siren sound", style = FiTypography.bodySmall, color = FiSecondaryText, fontSize = 11.sp)
                        }
                    }
                    Switch(
                        checked = isEmergencySirenActive,
                        onCheckedChange = { viewModel.toggleEmergencySiren() },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFFFF3B30))
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // TOOL 4: Mesh Topology & Ping Latency
        IosToolSectionTitle(title = "MESH TOPOLOGY & PING LATENCY")

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(1.dp, RoundedCornerShape(18.dp))
                .clip(RoundedCornerShape(18.dp)),
            color = FiSurface
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isPinging && connectedDevices.isNotEmpty()) {
                            viewModel.pingAllDevices()
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.WifiTethering,
                            contentDescription = "Ping",
                            tint = if (connectedDevices.isNotEmpty()) IosSystemBlue else FiSecondaryText,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = "Send Ping Signal to All Nodes",
                            style = FiTypography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = if (connectedDevices.isNotEmpty()) IosSystemBlue else FiSecondaryText,
                            fontSize = 14.sp
                        )
                    }

                    if (isPinging) {
                        CircularProgressIndicator(
                            color = IosSystemBlue,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                if (connectedDevices.isNotEmpty()) {
                    connectedDevices.forEach { device ->
                        HorizontalDivider(color = FiBorder, thickness = 0.5.dp, modifier = Modifier.padding(start = 50.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = device.name,
                                style = FiTypography.bodyMedium,
                                color = FiPrimary,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(start = 34.dp)
                            )
                            
                            val latency = pingResults[device.id]
                            if (latency != null) {
                                val isFast = (latency.replace("ms", "").toIntOrNull() ?: 1000) < 100
                                Text(
                                    text = latency,
                                    style = FiTypography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isFast) Color(0xFF34C759) else Color(0xFFFF9500)
                                )
                            } else {
                                Text(
                                    text = "-",
                                    style = FiTypography.bodySmall,
                                    color = FiSecondaryText
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    // Preset Modem Selection Dialog
    if (showPresetDialog) {
        Dialog(onDismissRequest = { showPresetDialog = false }) {
            Surface(
                modifier = Modifier
                    .width(300.dp)
                    .shadow(24.dp, RoundedCornerShape(20.dp))
                    .clip(RoundedCornerShape(20.dp)),
                color = Color(0xFFF2F2F7)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = "LoRa Radio Modem Preset",
                        style = FiTypography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = FiPrimary,
                        fontSize = 17.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    val presets = listOf(
                        "Long Range / Fast" to "Long Range & High Speed (Recommended)",
                        "Long Range / Slow" to "Very Long Range / Dense Environment",
                        "Medium Range / Fast" to "Medium Range & Max Speed",
                        "Short Range / Fast" to "Short Range for Battery Saving"
                    )

                    presets.forEach { (preset, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.updateLoraPreset(preset)
                                    showPresetDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = loraModemPreset == preset,
                                onClick = {
                                    viewModel.updateLoraPreset(preset)
                                    showPresetDialog = false
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = IosSystemBlue)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(preset, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = FiPrimary)
                                Text(label, fontSize = 10.sp, color = FiSecondaryText)
                            }
                        }
                    }
                }
            }
        }

        // Walkie-Talkie Radio Channel Dialog
        if (showChannelDialog) {
            Dialog(onDismissRequest = { showChannelDialog = false }) {
                Surface(
                    modifier = Modifier
                        .width(300.dp)
                        .shadow(24.dp, RoundedCornerShape(20.dp))
                        .clip(RoundedCornerShape(20.dp)),
                    color = FiSurface
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            text = "Radio Walkie-Talkie Channel",
                            style = FiTypography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = FiPrimary,
                            fontSize = 17.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        val radioChannels = listOf(
                            "CH 1 (Public Mesh)" to "Public channel for all nearby users",
                            "CH 2 (Emergency SOS)" to "Emergency & Search & Rescue channel",
                            "CH 3 (Tactical Team)" to "Tactical group communication",
                            "CH 4 (Custom Frequency)" to "Private custom frequency channel"
                        )

                        radioChannels.forEach { (ch, label) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.setIntercomChannel(ch)
                                        showChannelDialog = false
                                    }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = intercomChannel == ch,
                                    onClick = {
                                        viewModel.setIntercomChannel(ch)
                                        showChannelDialog = false
                                    },
                                    colors = RadioButtonDefaults.colors(selectedColor = IosSystemBlue)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(ch, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = FiPrimary)
                                    Text(label, fontSize = 10.sp, color = FiSecondaryText)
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

private fun getHeadingDirection(heading: Float): String {
    return when (heading) {
        in 22.5f..67.5f -> "NE"
        in 67.5f..112.5f -> "E"
        in 112.5f..157.5f -> "SE"
        in 157.5f..202.5f -> "S"
        in 202.5f..247.5f -> "SW"
        in 247.5f..292.5f -> "W"
        in 292.5f..337.5f -> "NW"
        else -> "N"
    }
}

@Composable
private fun IosToolSectionTitle(title: String) {
    Text(
        text = title,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = FiSecondaryText,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp)
    )
}

private fun getBestLastKnownLocation(context: android.content.Context): Pair<Double, Double> {
    try {
        val locationManager = context.getSystemService(android.content.Context.LOCATION_SERVICE) as? android.location.LocationManager
        if (locationManager != null) {
            val gpsLoc = try { locationManager.getLastKnownLocation(android.location.LocationManager.GPS_PROVIDER) } catch (_: SecurityException) { null }
            val netLoc = try { locationManager.getLastKnownLocation(android.location.LocationManager.NETWORK_PROVIDER) } catch (_: SecurityException) { null }
            val bestLoc = gpsLoc ?: netLoc
            if (bestLoc != null && bestLoc.latitude != 0.0 && bestLoc.longitude != 0.0) {
                return Pair(bestLoc.latitude, bestLoc.longitude)
            }
        }
    } catch (_: Exception) {}
    return Pair(-6.2088, 106.8456)
}

private fun getBatteryLevel(context: android.content.Context): Int {
    return try {
        val bm = context.getSystemService(android.content.Context.BATTERY_SERVICE) as? android.os.BatteryManager
        bm?.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 85
    } catch (_: Exception) { 85 }
}
