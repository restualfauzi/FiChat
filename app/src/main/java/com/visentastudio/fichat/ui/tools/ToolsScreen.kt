@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.visentastudio.fichat.ui.tools

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import com.visentastudio.fichat.ui.components.ScrollReactiveHeaderDivider
import com.visentastudio.fichat.ui.components.SpringDialogContainer
import com.visentastudio.fichat.ui.components.bounceClick
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Height
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Backpack
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MedicalInformation
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.visentastudio.fichat.data.sensor.OutdoorSensorManager
import com.visentastudio.fichat.data.sensor.SensorData
import com.visentastudio.fichat.ui.localization.LanguageManager
import com.visentastudio.fichat.ui.localization.LocalAppStrings
import com.visentastudio.fichat.ui.localization.LocalHikingStrings
import com.visentastudio.fichat.ui.theme.FiBackground
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiSurfaceVariant
import com.visentastudio.fichat.ui.theme.FiTypography
import com.visentastudio.fichat.ui.theme.FiMeshConnected
import com.visentastudio.fichat.ui.theme.IosSystemBlue
import com.visentastudio.fichat.ui.theme.IosSystemRed
import com.visentastudio.fichat.ui.theme.MeshAmber
import com.visentastudio.fichat.ui.theme.MeshCobalt
import com.visentastudio.fichat.ui.theme.SosCrimson

@Composable
fun ToolsScreen(
    viewModel: ToolsViewModel,
    modifier: Modifier = Modifier,
    showTitle: Boolean = true,
    onNavigateToOfflineAi: () -> Unit = {},
    offlineAiReady: Boolean = false,
    offlineAiLanguage: String = "system",
    isPremium: Boolean = false,
    onRequirePremium: (String?) -> Unit = {},
    onNavbarVisibilityChange: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val ts = com.visentastudio.fichat.ui.localization.LocalToolsStrings.current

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
    val selectedIntercomVoiceFilter by viewModel.selectedIntercomVoiceFilter.collectAsState()

    var showPresetDialog by remember { mutableStateOf(false) }
    var showChannelDialog by remember { mutableStateOf(false) }
    var showSignalDialog by remember { mutableStateOf(false) }
    var showMorseDialog by remember { mutableStateOf(false) }
    var showFieldNavDialog by remember { mutableStateOf(false) }
    var showOfflineDropDialog by remember { mutableStateOf(false) }
    var showDiagnosticsDialog by remember { mutableStateOf(false) }
    var showSurvivalGuideDialog by remember { mutableStateOf(false) }

    val hs = LocalHikingStrings.current
    val hikingStore = remember(context) { HikingDataStore(context) }
    var showWhistleDialog by remember { mutableStateOf(false) }
    var showPackingDialog by remember { mutableStateOf(false) }
    var showCheckInDialog by remember { mutableStateOf(false) }
    var showHikePlannerDialog by remember { mutableStateOf(false) }
    var showNightVisionDialog by remember { mutableStateOf(false) }
    var showHikeLogDialog by remember { mutableStateOf(false) }

    var hikeLogCount by remember { mutableStateOf(hikingStore.loadHikeLogs().size) }
    val checkInState by hikingStore.checkInStateFlow.collectAsState()
    val checkInTargetMs = checkInState.targetEpochMs
    val checkInIntervalMin = checkInState.intervalMinutes
    val checkInAutoSos = checkInState.autoSos
    var checkInRemainingMs by remember(checkInTargetMs) { mutableStateOf((checkInTargetMs - System.currentTimeMillis()).coerceAtLeast(0L)) }
    var checkInExpired by remember(checkInTargetMs) { mutableStateOf(checkInTargetMs > 0L && checkInTargetMs <= System.currentTimeMillis()) }

    val ps = com.visentastudio.fichat.ui.localization.LocalProFeaturesStrings.current
    val proStore = remember(context) { com.visentastudio.fichat.data.pro.ProFeaturesStore(context) }
    var showGpxDialog by remember { mutableStateOf(false) }
    var showMedicalDialog by remember { mutableStateOf(false) }
    var showRepeaterDialog by remember { mutableStateOf(false) }
    var showVaultDialog by remember { mutableStateOf(false) }
    var gpxRouteCount by remember { mutableStateOf(proStore.loadGpxRoutes().size) }
    val lockedChatIds by proStore.lockedChatIdsFlow.collectAsState()
    val lockedChatCount = lockedChatIds.size
    val contactNames by viewModel.contactNames.collectAsState()
    val repeaterConfig by proStore.repeaterConfigFlow.collectAsState()

    // UI-only countdown ticker; actual expiration auto-SOS & Repeater run in MainScreen so they survive tab switches.
    androidx.compose.runtime.LaunchedEffect(checkInTargetMs) {
        if (checkInTargetMs <= 0L) {
            checkInRemainingMs = 0L
            checkInExpired = false
            return@LaunchedEffect
        }
        while (checkInTargetMs > 0L) {
            val rem = checkInTargetMs - System.currentTimeMillis()
            if (rem <= 0L) {
                checkInRemainingMs = 0L
                checkInExpired = true
                break
            }
            checkInRemainingMs = rem
            checkInExpired = false
            kotlinx.coroutines.delay(1000L)
        }
    }

    val meshStatus by viewModel.meshStatus.collectAsState()
    val transferProgress by viewModel.transferProgress.collectAsState()
    val networkHardwareStatus by viewModel.networkHardwareStatus.collectAsState()
    val recentOfflineMessages by viewModel.recentOfflineMessages.collectAsState()
    val bleMeshCount = remember(connectedDevices) { connectedDevices.count { !it.isCloud && it.isConnected } }

    val audioPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            HapticFeedbackHelper.performPttPress(context)
            viewModel.startIntercomTransmitting()
        } else {
            HapticFeedbackHelper.performPttDenied(context)
            android.widget.Toast.makeText(context, strings.micPermissionWalkieTalkie, android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    androidx.compose.runtime.LaunchedEffect(isReceivingIntercomAudio) {
        if (isReceivingIntercomAudio) {
            HapticFeedbackHelper.performPttIncomingCarrier(context)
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
        val scrollState = rememberScrollState()
        // 0 = All, 1 = Emergency & Radio, 2 = Hiking, 3 = Utilities & Mesh, 4 = Pro
        var selectedCategory by remember { mutableIntStateOf(0) }
        val categoryLabels = remember(offlineAiLanguage) {
            when (LanguageManager.resolveEffectiveCode(offlineAiLanguage)) {
                "id" -> listOf("Semua", "Darurat & Radio", "Pendakian", "Utilitas & Mesh", "Pro")
                "ms" -> listOf("Semua", "Kecemasan & Radio", "Pendakian", "Utiliti & Mesh", "Pro")
                "es" -> listOf("Todos", "SOS y Radio", "Senderismo", "Utilidades", "Pro")
                "fr" -> listOf("Tous", "Urgence & Radio", "Rando", "Utilitaires", "Pro")
                "de" -> listOf("Alle", "Notfall & Funk", "Wandern", "Werkzeuge", "Pro")
                else -> listOf("All", "Emergency & Radio", "Hiking", "Utilities & Mesh", "Pro")
            }
        }
        val nestedScrollConnection = remember {
            object : NestedScrollConnection {
                private var scrollDeltaAccumulator = 0f
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    val dy = available.y
                    if (dy < -2f) {
                        scrollDeltaAccumulator = (scrollDeltaAccumulator + dy).coerceAtLeast(-60f)
                        if (scrollDeltaAccumulator <= -32f && scrollState.value > 24) {
                            onNavbarVisibilityChange(false)
                        }
                    } else if (dy > 2f) {
                        scrollDeltaAccumulator = (scrollDeltaAccumulator + dy).coerceAtMost(40f)
                        if (scrollDeltaAccumulator >= 14f) {
                            onNavbarVisibilityChange(true)
                        }
                    }
                    return Offset.Zero
                }
            }
        }
        LaunchedEffect(scrollState.value <= 8) {
            if (scrollState.value <= 8) {
                onNavbarVisibilityChange(true)
            }
        }
        LaunchedEffect(selectedCategory) {
            onNavbarVisibilityChange(true)
            if (scrollState.value > 0) {
                scrollState.animateScrollTo(0)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
        if (showTitle) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.toolsTitle,
                        style = FiTypography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        fontSize = 28.sp,
                        color = FiPrimary,
                        letterSpacing = (-0.5).sp
                    )
                    val headingDeg = (kotlin.math.round(sensorData.compassHeading).toInt() % 360 + 360) % 360
                    Text(
                        text = "${connectedDevices.size} ${strings.nearbyNodes} • ${headingDeg}° ${getHeadingDirection(headingDeg.toFloat())} • ${ts.altitudeAslFormat(sensorData.altitudeMeters)}",
                        color = FiSecondaryText,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = FiTypography.bodySmall.copy(fontFeatureSettings = "tnum")
                    )
                }
            }
            ScrollReactiveHeaderDivider(
                isScrolled = scrollState.value > 8,
                borderColor = FiBorder
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(nestedScrollConnection)
                .verticalScroll(scrollState)
                .animateContentSize()
                .padding(top = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
        // Horizontally Scrollable Category Filter Pill Chips (matches Users screen)
        val categoryIcons = listOf(
            null,
            Icons.Default.Warning,
            Icons.Rounded.Terrain,
            Icons.Rounded.Build,
            Icons.Rounded.WorkspacePremium
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
        ) {
            itemsIndexed(categoryLabels) { index, label ->
                val isSelected = selectedCategory == index
                val chipBg by animateColorAsState(
                    targetValue = if (isSelected) IosSystemBlue else FiSurfaceVariant.copy(alpha = 0.55f),
                    animationSpec = tween(180),
                    label = "toolsCatBg"
                )
                val chipTextColor by animateColorAsState(
                    targetValue = if (isSelected) Color.White else FiPrimary,
                    animationSpec = tween(180),
                    label = "toolsCatText"
                )
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("tools_category_chip_$index")
                        .clip(RoundedCornerShape(20.dp))
                        .background(chipBg)
                        .border(
                            width = if (isSelected) 0.dp else 0.5.dp,
                            color = if (isSelected) Color.Transparent else FiBorder.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .bounceClick(scaleDown = 0.95f, enableHaptics = true) {
                            selectedCategory = index
                        }
                        .padding(horizontal = 13.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        val icon = categoryIcons.getOrNull(index)
                        if (icon != null) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = when {
                                    isSelected -> Color.White
                                    index == 1 -> IosSystemRed
                                    index == 4 -> MeshAmber
                                    else -> IosSystemBlue
                                },
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = label,
                            fontSize = 12.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = chipTextColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        val showOfflineAi = selectedCategory == 0 || selectedCategory == 3
        val showEmergencyAndRadio = selectedCategory == 0 || selectedCategory == 1
        val showSensors = selectedCategory == 0 || selectedCategory == 2
        val showUtilitiesAndMesh = selectedCategory == 0 || selectedCategory == 3
        val showHiking = selectedCategory == 0 || selectedCategory == 2
        val showProSuite = selectedCategory == 0 || selectedCategory == 4
        val cardBorderColor = FiBorder.copy(alpha = 0.65f)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
        // Offline AI Assistant Quick Card
        if (showOfflineAi) {
            val aiStrings = remember(offlineAiLanguage) {
                com.visentastudio.fichat.ui.ai.offlineAiStringsFor(offlineAiLanguage)
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .border(0.6.dp, cardBorderColor, RoundedCornerShape(18.dp))
                    .bounceClick(scaleDown = 0.98f, enableHaptics = true, showRipple = true) {
                        onNavigateToOfflineAi()
                    }
                    .testTag("tools_offline_ai_card"),
                color = FiSurface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    com.visentastudio.fichat.ui.ai.OfflineAiBrandIcon(
                        contentDescription = aiStrings.title,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = aiStrings.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp,
                                color = FiPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(FiSurfaceVariant)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = aiStrings.badgeOffline,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = FiSecondaryText
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (offlineAiReady) aiStrings.cardSubtitleReady else aiStrings.cardSubtitleDownload,
                            fontSize = 12.sp,
                            color = FiSecondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                        contentDescription = aiStrings.title,
                        tint = FiSecondaryText.copy(alpha = 0.55f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }

        // EMERGENCY & RADIO SECTION
        if (showEmergencyAndRadio) {
            // Compact Horizontal Hero Card: Emergency SOS Panic Beacon
            var isCriticalSos by remember { mutableStateOf(false) }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .border(
                        width = 0.8.dp,
                        color = Color(0xFFFF3B30).copy(alpha = 0.28f),
                        shape = RoundedCornerShape(20.dp)
                    ),
                color = FiSurface
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xFFFF3B30).copy(alpha = 0.08f),
                                    Color(0xFFFF3B30).copy(alpha = 0.02f)
                                )
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFFFF3B30).copy(alpha = 0.14f))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Warning,
                                            contentDescription = "Emergency",
                                            tint = Color(0xFFFF3B30),
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = strings.emergencySosBeacon,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFFF3B30),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = strings.sosTapToBroadcast,
                                style = FiTypography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFF3B30),
                                fontSize = 14.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = strings.sosDescription,
                                style = FiTypography.bodySmall,
                                color = FiSecondaryText,
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            // Alarm Siren Toggle Pill
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("tools_sos_alarm_toggle")
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isCriticalSos) Color(0xFFFF3B30).copy(alpha = 0.16f) else FiSurfaceVariant.copy(alpha = 0.7f))
                                    .bounceClick(scaleDown = 0.95f, enableHaptics = true) {
                                        isCriticalSos = !isCriticalSos
                                    }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = null,
                                        tint = if (isCriticalSos) Color(0xFFFF3B30) else FiSecondaryText,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isCriticalSos) strings.alarmOn else strings.alarmOff,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isCriticalSos) Color(0xFFFF3B30) else FiSecondaryText
                                    )
                                }
                            }
                        }

                        // Compact Glowing SOS Panic Button
                        Box(
                            modifier = Modifier
                                .size(78.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFF3B30).copy(alpha = 0.14f))
                                .padding(6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("tools_sos_panic_button")
                                    .clip(CircleShape)
                                    .shadow(5.dp, CircleShape, spotColor = Color(0xFFFF3B30))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color(0xFFFF453A), Color(0xFFD70015))
                                        )
                                    )
                                    .bounceClick(scaleDown = 0.92f, enableHaptics = true, showRipple = true) {
                                        val (lat, lon) = getBestLastKnownLocation(context)
                                        val batt = getBatteryLevel(context)
                                        val medTag = if (isPremium) {
                                            proStore.loadMedicalProfile().takeIf { it.includeInSos }?.toCompactSosTag().orEmpty()
                                        } else ""
                                        viewModel.broadcastSosBeacon(batt, lat, lon, isCriticalSos, medTag)
                                        android.widget.Toast.makeText(context, strings.sosBroadcastToast, android.widget.Toast.LENGTH_SHORT).show()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "SOS",
                                    style = FiTypography.headlineMedium,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                    fontSize = 21.sp,
                                    letterSpacing = 1.5.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Integrated 2-Column Quick Emergency Beacons (SOS Flashlight + Siren right under SOS!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickBeaconTile(
                    icon = Icons.Default.FlashOn,
                    title = strings.sosFlashlightTitle,
                    statusLabel = if (isSosFlashlightActive) ts.active else ts.inactive,
                    isActive = isSosFlashlightActive,
                    activeColor = Color(0xFFEAB308),
                    testTag = "tools_sos_flashlight_tile",
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.toggleSosFlashlight() }
                )
                QuickBeaconTile(
                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                    title = strings.mountainWhistleTitle,
                    statusLabel = if (isEmergencySirenActive) ts.active else ts.inactive,
                    isActive = isEmergencySirenActive,
                    activeColor = Color(0xFFFF3B30),
                    testTag = "tools_emergency_siren_tile",
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.toggleEmergencySiren() }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // TOOL: Realtime Radio Walkie-Talkie (Push-To-Talk)
            IosToolSectionTitle(title = strings.walkieTalkieSection)

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .border(
                        width = if (isTransmittingIntercom) 1.dp else 0.6.dp,
                        color = if (isTransmittingIntercom) Color(0xFFFF3B30).copy(alpha = 0.55f) else cardBorderColor,
                        shape = RoundedCornerShape(20.dp)
                    ),
                color = FiSurface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(15.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Header Row: Radio Icon + Title + Channel Selector Pill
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
                                imageVector = Icons.Default.Radio,
                                contentDescription = "Walkie Talkie",
                                tint = if (isTransmittingIntercom) Color(0xFFFF3B30) else IosSystemBlue,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = strings.walkieTalkieTitle,
                                        style = FiTypography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp,
                                        color = FiPrimary
                                    )
                                    if (!isPremium) {
                                        com.visentastudio.fichat.ui.subscription.PremiumLockBadge(
                                            label = "PRO",
                                            compact = true,
                                            modifier = Modifier.testTag("tools_walkie_lock_badge")
                                        )
                                    }
                                }
                                Text(
                                    text = "$intercomChannel • ${connectedDevices.size} ${strings.nearbyNodes}",
                                    style = FiTypography.bodySmall,
                                    color = FiSecondaryText,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        // Channel Selector Pill
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("tools_walkie_channel_button")
                                .clip(RoundedCornerShape(14.dp))
                                .background(FiSurfaceVariant.copy(alpha = 0.7f))
                                .bounceClick(scaleDown = 0.95f, enableHaptics = true) {
                                    if (isPremium) showChannelDialog = true else onRequirePremium(null)
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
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
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF34C759).copy(alpha = 0.14f))
                                .border(0.8.dp, Color(0xFF34C759).copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = strings.receivingLiveAudio,
                                tint = Color(0xFF34C759),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.receivingLiveAudio,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF34C759)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Real-time Walkie-Talkie Voice Effect Selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isTransmittingIntercom) "LIVE VOICE FX" else "VOICE EFFECT",
                            style = FiTypography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = FiSecondaryText
                        )
                        if (selectedIntercomVoiceFilter != com.visentastudio.fichat.data.media.VoiceFilterType.NORMAL) {
                            com.visentastudio.fichat.ui.components.VoiceFilterActivePill(
                                filter = selectedIntercomVoiceFilter,
                                showRogerHint = true
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    com.visentastudio.fichat.ui.components.VoiceFilterChipBar(
                        selectedFilter = selectedIntercomVoiceFilter,
                        onSelectFilter = { viewModel.setIntercomVoiceFilter(it) },
                        isLiveActive = isTransmittingIntercom,
                        contentPadding = PaddingValues(horizontal = 0.dp)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Tactical Push-To-Talk (PTT) Button
                    var isPttPhysicallyPressed by remember { mutableStateOf(false) }
                    val latestIsPremium by androidx.compose.runtime.rememberUpdatedState(isPremium)
                    val latestIsTransmitting by androidx.compose.runtime.rememberUpdatedState(isTransmittingIntercom)
                    val pttScale by androidx.compose.animation.core.animateFloatAsState(
                        targetValue = when {
                            isPttPhysicallyPressed -> 0.90f
                            isTransmittingIntercom -> 0.96f
                            else -> 1f
                        },
                        animationSpec = androidx.compose.animation.core.spring(
                            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                            stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
                        ),
                        label = "walkie_ptt_press_scale"
                    )

                    Box(
                        modifier = Modifier
                            .size(98.dp)
                            .graphicsLayer {
                                scaleX = pttScale
                                scaleY = pttScale
                            }
                            .clip(CircleShape)
                            .background(
                                if (isTransmittingIntercom) Color(0xFFFF3B30).copy(alpha = 0.22f) else IosSystemBlue.copy(alpha = 0.12f)
                            )
                            .border(
                                width = if (isTransmittingIntercom || isPttPhysicallyPressed) 2.dp else 1.dp,
                                color = if (isTransmittingIntercom) Color(0xFFFF3B30).copy(alpha = 0.55f) else IosSystemBlue.copy(alpha = 0.25f),
                                shape = CircleShape
                            )
                            .padding(7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .shadow(
                                    elevation = if (isPttPhysicallyPressed) 2.dp else 6.dp,
                                    shape = CircleShape,
                                    spotColor = if (isTransmittingIntercom) Color(0xFFFF3B30) else IosSystemBlue
                                )
                                .background(
                                    if (isTransmittingIntercom) {
                                        Brush.verticalGradient(listOf(Color(0xFFFF453A), Color(0xFFD70015)))
                                    } else {
                                        Brush.verticalGradient(listOf(IosSystemBlue, Color(0xFF0051A8)))
                                    }
                                )
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onPress = {
                                            isPttPhysicallyPressed = true
                                            if (!latestIsPremium) {
                                                HapticFeedbackHelper.performPttDenied(context)
                                                try {
                                                    tryAwaitRelease()
                                                } finally {
                                                    isPttPhysicallyPressed = false
                                                }
                                                onRequirePremium(null)
                                                return@detectTapGestures
                                            }

                                            val hasMicPermission = androidx.core.content.ContextCompat.checkSelfPermission(
                                                context,
                                                android.Manifest.permission.RECORD_AUDIO
                                            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                                            if (!hasMicPermission) {
                                                HapticFeedbackHelper.performPttDenied(context)
                                                try {
                                                    tryAwaitRelease()
                                                } finally {
                                                    isPttPhysicallyPressed = false
                                                }
                                                audioPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                                                return@detectTapGestures
                                            }

                                            if (latestIsTransmitting) {
                                                try {
                                                    tryAwaitRelease()
                                                } finally {
                                                    isPttPhysicallyPressed = false
                                                }
                                                HapticFeedbackHelper.performPttRelease(context)
                                                viewModel.stopIntercomTransmitting()
                                                return@detectTapGestures
                                            }

                                            val pressStartMs = System.currentTimeMillis()
                                            HapticFeedbackHelper.performPttPress(context)
                                            viewModel.startIntercomTransmitting()
                                            try {
                                                tryAwaitRelease()
                                            } finally {
                                                isPttPhysicallyPressed = false
                                            }

                                            if (System.currentTimeMillis() - pressStartMs >= 260L) {
                                                HapticFeedbackHelper.performPttRelease(context)
                                                viewModel.stopIntercomTransmitting()
                                            }
                                        }
                                    )
                                }
                                .testTag("tools_walkie_ptt_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = if (isPremium) Icons.Default.Mic else Icons.Default.Lock,
                                    contentDescription = if (isPremium) "Push To Talk" else "FiChat Pro",
                                    tint = Color.White,
                                    modifier = Modifier.size(25.dp)
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = when {
                                        !isPremium -> "FICHAT PRO"
                                        isTransmittingIntercom -> strings.transmitting
                                        else -> strings.pushToTalk
                                    },
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                    letterSpacing = 0.4.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = if (isTransmittingIntercom) strings.liveVoiceBroadcastActive else strings.tapToStartTransmission,
                        style = FiTypography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isTransmittingIntercom) Color(0xFFFF3B30) else FiSecondaryText,
                        fontSize = 11.5.sp,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "${strings.audioStreamedOn} $intercomChannel.",
                        style = FiTypography.labelSmall,
                        color = FiSecondaryText.copy(alpha = 0.8f),
                        fontSize = 10.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 1.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // TOOL 1: LoRa Radio Transceiver (Meshtastic / LilyGO / RAK)
            IosToolSectionTitle(title = strings.loraSection)

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .border(0.6.dp, cardBorderColor, RoundedCornerShape(18.dp)),
                color = FiSurface
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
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
                                modifier = Modifier.size(28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Sensors,
                                    contentDescription = "LoRa Radio",
                                    tint = if (isLoraConnected) Color(0xFF34C759) else Color(0xFFFF9500),
                                    modifier = Modifier.size(23.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (isLoraConnected) loraDeviceName else strings.loraDisconnected,
                                        style = FiTypography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp,
                                        color = FiPrimary
                                    )
                                    if (!isPremium) {
                                        com.visentastudio.fichat.ui.subscription.PremiumLockBadge(
                                            label = "PRO",
                                            compact = true,
                                            modifier = Modifier.testTag("tools_lora_lock_badge")
                                        )
                                    }
                                }
                                Text(
                                    text = if (isLoraConnected) "$loraFrequency • $loraNodesCount ${strings.activeNodes}" else strings.loraConnectHint,
                                    style = FiTypography.bodySmall,
                                    color = FiSecondaryText,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Switch(
                            checked = isLoraConnected && isPremium,
                            onCheckedChange = {
                                if (isPremium) viewModel.toggleLoraConnection() else onRequirePremium(null)
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF34C759)),
                            modifier = Modifier.testTag("tools_lora_switch")
                        )
                    }

                    if (isLoraConnected) {
                        HorizontalDivider(color = FiBorder.copy(alpha = 0.6f), thickness = 0.5.dp, modifier = Modifier.padding(vertical = 10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(strings.signalRssi, fontSize = 10.sp, color = FiSecondaryText)
                                Text("$loraRssi dBm", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF34C759))
                            }
                            Column {
                                Text(strings.snrQuality, fontSize = 10.sp, color = FiSecondaryText)
                                Text("+$loraSnr dB", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = IosSystemBlue)
                            }
                            Column {
                                Text(strings.radioPreset, fontSize = 10.sp, color = FiSecondaryText)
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

            Spacer(modifier = Modifier.height(16.dp))
        }

        // OUTDOOR SENSORS (2-Column Bento Sensor Tiles)
        if (showSensors) {
            IosToolSectionTitle(title = strings.sensorsSection)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BentoSensorTile(
                    icon = Icons.Default.Explore,
                    iconTint = IosSystemBlue,
                    metric = "${sensorData.compassHeading.toInt()}° ${getHeadingDirection(sensorData.compassHeading)}",
                    label = strings.compassHeading,
                    modifier = Modifier.weight(1f)
                )
                BentoSensorTile(
                    icon = Icons.Default.Height,
                    iconTint = Color(0xFFFF9500),
                    metric = ts.altitudeAslFormat(sensorData.altitudeMeters),
                    label = "${sensorData.pressureHpa.toInt()} hPa",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // HIKING & EXPEDITION
        if (showHiking) {
            IosToolSectionTitle(title = hs.sectionHiking)

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .border(0.6.dp, cardBorderColor, RoundedCornerShape(18.dp)),
                color = FiSurface
            ) {
                Column {
                    ToolLauncherRow(
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        iconTint = SosCrimson,
                        title = hs.toolWhistleTitle,
                        subtitle = hs.toolWhistleSubtitle,
                        testTag = "tool_whistle_row",
                        onClick = { showWhistleDialog = true }
                    )
                    HorizontalDivider(color = FiBorder.copy(alpha = 0.55f), thickness = 0.5.dp, modifier = Modifier.padding(start = 58.dp))
                    ToolLauncherRow(
                        icon = Icons.Rounded.Backpack,
                        iconTint = FiMeshConnected,
                        title = hs.toolPackingTitle,
                        subtitle = hs.toolPackingSubtitle,
                        testTag = "tool_packing_list_row",
                        onClick = { showPackingDialog = true }
                    )
                    HorizontalDivider(color = FiBorder.copy(alpha = 0.55f), thickness = 0.5.dp, modifier = Modifier.padding(start = 58.dp))
                    ToolLauncherRow(
                        icon = Icons.Rounded.Timer,
                        iconTint = if (checkInExpired) SosCrimson else if (checkInTargetMs > 0L) FiMeshConnected else IosSystemBlue,
                        title = hs.toolCheckInTitle,
                        subtitle = when {
                            checkInExpired -> hs.checkInExpiredTitle
                            checkInTargetMs > 0L -> hs.toolCheckInSubtitleActive(formatCountdownMs(checkInRemainingMs))
                            else -> hs.toolCheckInSubtitleIdle
                        },
                        testTag = "tool_checkin_timer_row",
                        onClick = { showCheckInDialog = true }
                    )
                    HorizontalDivider(color = FiBorder.copy(alpha = 0.55f), thickness = 0.5.dp, modifier = Modifier.padding(start = 58.dp))
                    ToolLauncherRow(
                        icon = Icons.Rounded.Calculate,
                        iconTint = MeshCobalt,
                        title = hs.toolPlannerTitle,
                        subtitle = hs.toolPlannerSubtitle,
                        testTag = "tool_hike_planner_row",
                        onClick = { showHikePlannerDialog = true }
                    )
                    HorizontalDivider(color = FiBorder.copy(alpha = 0.55f), thickness = 0.5.dp, modifier = Modifier.padding(start = 58.dp))
                    ToolLauncherRow(
                        icon = Icons.Rounded.Nightlight,
                        iconTint = IosSystemRed,
                        title = hs.toolNightVisionTitle,
                        subtitle = hs.toolNightVisionSubtitle,
                        testTag = "tool_night_vision_row",
                        onClick = { showNightVisionDialog = true }
                    )
                    HorizontalDivider(color = FiBorder.copy(alpha = 0.55f), thickness = 0.5.dp, modifier = Modifier.padding(start = 58.dp))
                    ToolLauncherRow(
                        icon = Icons.Rounded.HistoryEdu,
                        iconTint = MeshAmber,
                        title = hs.toolHikeLogTitle,
                        subtitle = hs.toolHikeLogSubtitle(hikeLogCount),
                        testTag = "tool_hike_log_row",
                        onClick = { showHikeLogDialog = true }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // FIELD UTILITIES, OFFLINE MESH OPS & MESH TOPOLOGY
        if (showUtilitiesAndMesh) {
            IosToolSectionTitle(title = ts.sectionFieldUtilities)

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .border(0.6.dp, cardBorderColor, RoundedCornerShape(18.dp)),
                color = FiSurface
            ) {
                Column {
                    ToolLauncherRow(
                        icon = Icons.Rounded.SignalCellularAlt,
                        iconTint = MeshCobalt,
                        title = ts.toolSignalTitle,
                        subtitle = if (bleMeshCount > 0) ts.toolSignalSubtitleActive(bleMeshCount) else ts.toolSignalSubtitleIdle,
                        testTag = "tool_signal_meter_row",
                        onClick = { showSignalDialog = true }
                    )
                    HorizontalDivider(color = FiBorder.copy(alpha = 0.55f), thickness = 0.5.dp, modifier = Modifier.padding(start = 58.dp))
                    ToolLauncherRow(
                        icon = Icons.Rounded.FlashlightOn,
                        iconTint = MeshAmber,
                        title = ts.toolMorseTitle,
                        subtitle = ts.toolMorseSubtitle,
                        testTag = "tool_morse_row",
                        onClick = { showMorseDialog = true }
                    )
                    HorizontalDivider(color = FiBorder.copy(alpha = 0.55f), thickness = 0.5.dp, modifier = Modifier.padding(start = 58.dp))
                    ToolLauncherRow(
                        icon = Icons.Rounded.Explore,
                        iconTint = FiMeshConnected,
                        title = ts.toolFieldNavTitle,
                        subtitle = ts.toolFieldNavSubtitle,
                        testTag = "tool_field_nav_row",
                        onClick = { showFieldNavDialog = true }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            IosToolSectionTitle(title = ts.sectionMeshAndSurvival)

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .border(0.6.dp, cardBorderColor, RoundedCornerShape(18.dp)),
                color = FiSurface
            ) {
                Column {
                    ToolLauncherRow(
                        icon = Icons.Rounded.FileUpload,
                        iconTint = MeshCobalt,
                        title = ts.toolOfflineDropTitle,
                        subtitle = ts.toolOfflineDropSubtitle,
                        testTag = "tool_offline_drop_row",
                        onClick = { showOfflineDropDialog = true }
                    )
                    HorizontalDivider(color = FiBorder.copy(alpha = 0.55f), thickness = 0.5.dp, modifier = Modifier.padding(start = 58.dp))
                    ToolLauncherRow(
                        icon = Icons.Rounded.MonitorHeart,
                        iconTint = FiMeshConnected,
                        title = ts.toolDiagnosticsTitle,
                        subtitle = ts.toolDiagnosticsSubtitle(meshStatus.name, recentOfflineMessages.size),
                        testTag = "tool_diagnostics_row",
                        onClick = { showDiagnosticsDialog = true }
                    )
                    HorizontalDivider(color = FiBorder.copy(alpha = 0.55f), thickness = 0.5.dp, modifier = Modifier.padding(start = 58.dp))
                    ToolLauncherRow(
                        icon = Icons.Rounded.MedicalServices,
                        iconTint = SosCrimson,
                        title = ts.toolSurvivalTitle,
                        subtitle = ts.toolSurvivalSubtitle,
                        testTag = "tool_survival_guide_row",
                        onClick = { showSurvivalGuideDialog = true }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            IosToolSectionTitle(title = strings.meshTopologySection)

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .border(0.6.dp, cardBorderColor, RoundedCornerShape(18.dp)),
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
                                text = strings.sendPingAllNodes,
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
                            HorizontalDivider(color = FiBorder.copy(alpha = 0.55f), thickness = 0.5.dp, modifier = Modifier.padding(start = 50.dp))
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

            Spacer(modifier = Modifier.height(16.dp))
        }

        // FICHAT PRO SUITE
        if (showProSuite) {
            IosToolSectionTitle(title = ps.sectionProSuite)

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .border(0.6.dp, cardBorderColor, RoundedCornerShape(18.dp)),
                color = FiSurface
            ) {
                Column {
                    ToolLauncherRow(
                        icon = Icons.Rounded.Route,
                        iconTint = IosSystemBlue,
                        title = ps.rowGpxTitle,
                        subtitle = ps.rowGpxSubtitle(gpxRouteCount),
                        testTag = "tool_pro_gpx_row",
                        showProLock = !isPremium,
                        onClick = {
                            if (isPremium) showGpxDialog = true
                            else onRequirePremium(ps.proGateNotice)
                        }
                    )
                    HorizontalDivider(color = FiBorder.copy(alpha = 0.55f), thickness = 0.5.dp, modifier = Modifier.padding(start = 58.dp))
                    ToolLauncherRow(
                        icon = Icons.Rounded.MedicalInformation,
                        iconTint = SosCrimson,
                        title = ps.rowMedicalTitle,
                        subtitle = ps.rowMedicalSubtitle,
                        testTag = "tool_pro_medical_row",
                        showProLock = !isPremium,
                        onClick = {
                            if (isPremium) showMedicalDialog = true
                            else onRequirePremium(ps.proGateNotice)
                        }
                    )
                    HorizontalDivider(color = FiBorder.copy(alpha = 0.55f), thickness = 0.5.dp, modifier = Modifier.padding(start = 58.dp))
                    ToolLauncherRow(
                        icon = Icons.Rounded.CellTower,
                        iconTint = FiMeshConnected,
                        title = ps.rowRepeaterTitle,
                        subtitle = if (repeaterConfig.enabled && isPremium) {
                            ps.rowRepeaterSubtitleActive(repeaterConfig.intervalMinutes)
                        } else {
                            ps.rowRepeaterSubtitleIdle
                        },
                        testTag = "tool_pro_repeater_row",
                        showProLock = !isPremium,
                        onClick = {
                            if (isPremium) showRepeaterDialog = true
                            else onRequirePremium(ps.proGateNotice)
                        }
                    )
                    HorizontalDivider(color = FiBorder.copy(alpha = 0.55f), thickness = 0.5.dp, modifier = Modifier.padding(start = 58.dp))
                    ToolLauncherRow(
                        icon = Icons.Rounded.Lock,
                        iconTint = MeshAmber,
                        title = ps.rowVaultTitle,
                        subtitle = ps.rowVaultSubtitle(lockedChatCount),
                        testTag = "tool_pro_vault_row",
                        showProLock = !isPremium,
                        onClick = {
                            if (isPremium) showVaultDialog = true
                            else onRequirePremium(ps.proGateNotice)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        Spacer(modifier = Modifier.navigationBarsPadding().height(92.dp))
        }
    }

    if (showSignalDialog) {
        SignalRangeToolDialog(
            connectedDevices = connectedDevices,
            onRescan = { viewModel.rescanMesh() },
            onDismiss = { showSignalDialog = false }
        )
    }

    if (showMorseDialog) {
        MorseToolDialog(onDismiss = { showMorseDialog = false })
    }

    if (showFieldNavDialog) {
        FieldNavToolsDialog(onDismiss = { showFieldNavDialog = false })
    }

    if (showOfflineDropDialog) {
        OfflineDropDialog(
            connectedDevices = connectedDevices,
            transferProgress = transferProgress,
            onBroadcastPayload = { payload, type -> viewModel.broadcastOfflineDrop(payload, type) },
            onDismiss = { showOfflineDropDialog = false }
        )
    }

    if (showDiagnosticsDialog) {
        MeshDiagnosticsDialog(
            meshStatus = meshStatus,
            hardwareStatus = networkHardwareStatus,
            connectedDevices = connectedDevices,
            transferProgress = transferProgress,
            recentOfflineMessages = recentOfflineMessages,
            onResendMessage = { msg -> viewModel.resendOfflineMessage(msg) },
            onDismiss = { showDiagnosticsDialog = false }
        )
    }

    if (showSurvivalGuideDialog) {
        SurvivalGuideDialog(
            languageCode = offlineAiLanguage,
            onDismiss = { showSurvivalGuideDialog = false }
        )
    }

    if (showWhistleDialog) {
        EmergencyWhistleDialog(
            onDismiss = { showWhistleDialog = false }
        )
    }

    if (showPackingDialog) {
        PackingListDialog(
            store = hikingStore,
            isPremium = isPremium,
            onRequirePremium = { onRequirePremium(ps.proGateNotice) },
            onDismiss = { showPackingDialog = false }
        )
    }

    if (showCheckInDialog) {
        SafetyCheckInDialog(
            targetEpochMs = checkInTargetMs,
            remainingMs = checkInRemainingMs,
            intervalMinutes = checkInIntervalMin,
            autoSos = checkInAutoSos,
            isExpired = checkInExpired,
            onSelectInterval = { min ->
                hikingStore.saveCheckInState(checkInTargetMs, min, checkInAutoSos)
            },
            onToggleAutoSos = { enabled ->
                hikingStore.saveCheckInState(checkInTargetMs, checkInIntervalMin, enabled)
            },
            onStart = {
                val target = System.currentTimeMillis() + (checkInIntervalMin * 60_000L)
                hikingStore.saveCheckInState(target, checkInIntervalMin, checkInAutoSos)
            },
            onCheckInSafe = {
                val target = System.currentTimeMillis() + (checkInIntervalMin * 60_000L)
                if (isEmergencySirenActive) viewModel.toggleEmergencySiren()
                hikingStore.saveCheckInState(target, checkInIntervalMin, checkInAutoSos)
                android.widget.Toast.makeText(context, hs.checkInSafeToast, android.widget.Toast.LENGTH_SHORT).show()
            },
            onStop = {
                if (isEmergencySirenActive) viewModel.toggleEmergencySiren()
                hikingStore.saveCheckInState(0L, checkInIntervalMin, checkInAutoSos)
            },
            onDismiss = { showCheckInDialog = false }
        )
    }

    if (showHikePlannerDialog) {
        HikePlannerDialog(
            onDismiss = { showHikePlannerDialog = false }
        )
    }

    if (showNightVisionDialog) {
        NightVisionDialog(
            onDismiss = { showNightVisionDialog = false }
        )
    }

    if (showHikeLogDialog) {
        HikeLogDialog(
            store = hikingStore,
            isPremium = isPremium,
            onRequirePremium = { onRequirePremium(ps.proGateNotice) },
            onLogCountChanged = { count -> hikeLogCount = count },
            onDismiss = { showHikeLogDialog = false }
        )
    }

    if (showGpxDialog) {
        GpxRoutesDialog(
            store = proStore,
            currentLocation = remember { getBestLastKnownLocation(context) },
            onRouteCountChanged = { count -> gpxRouteCount = count },
            onDismiss = { showGpxDialog = false }
        )
    }

    if (showMedicalDialog) {
        MedicalIdDialog(
            store = proStore,
            onDismiss = { showMedicalDialog = false }
        )
    }

    if (showRepeaterDialog) {
        MeshRepeaterDialog(
            config = repeaterConfig,
            onSave = { next ->
                proStore.saveRepeaterConfig(next)
            },
            onSendNow = { msg ->
                viewModel.broadcastOfflineDrop(
                    msg,
                    com.visentastudio.fichat.domain.model.MessageType.TEXT
                )
            },
            onDismiss = { showRepeaterDialog = false }
        )
    }

    if (showVaultDialog) {
        ChatVaultDialog(
            store = proStore,
            partnerNames = contactNames,
            onDismiss = { showVaultDialog = false }
        )
    }

    // Preset Modem Selection Dialog
    if (showPresetDialog) {
        Dialog(onDismissRequest = { showPresetDialog = false }) {
            SpringDialogContainer {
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
                        text = strings.loraPresetDialogTitle,
                        style = FiTypography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = FiPrimary,
                        fontSize = 17.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    val presets = listOf(
                        "Long Range / Fast" to "${ts.loraPresetLongFast} (${strings.recommended})",
                        "Long Range / Slow" to ts.loraPresetLongSlow,
                        "Medium Range / Fast" to ts.loraPresetMediumFast,
                        "Short Range / Fast" to ts.loraPresetShortFast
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
        }
    }

    // Walkie-Talkie Radio Channel Dialog
    if (showChannelDialog) {
        Dialog(onDismissRequest = { showChannelDialog = false }) {
            SpringDialogContainer {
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
                        text = strings.radioChannelDialogTitle,
                        style = FiTypography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = FiPrimary,
                        fontSize = 17.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    val radioChannels = listOf(
                        "CH 1 (Public Mesh)" to strings.publicMeshTab,
                        "CH 2 (Emergency SOS)" to strings.emergencySosBeacon,
                        "CH 3 (Tactical Team)" to strings.walkieTalkieTitle,
                        "CH 4 (Custom Frequency)" to strings.radioPreset
                    )

                    radioChannels.forEach { (ch, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    HapticFeedbackHelper.performChannelDetent(context)
                                    viewModel.setIntercomChannel(ch)
                                    showChannelDialog = false
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = intercomChannel == ch,
                                onClick = {
                                    HapticFeedbackHelper.performChannelDetent(context)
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
private fun ToolLauncherRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    testTag: String,
    showProLock: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bounceClick(scaleDown = 0.98f, enableHaptics = true, showRipple = true, onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(28.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    style = FiTypography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = FiPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (showProLock) {
                    com.visentastudio.fichat.ui.subscription.PremiumLockBadge(
                        label = "PRO",
                        compact = true,
                        modifier = Modifier.testTag("${testTag}_lock_badge")
                    )
                }
            }
            Text(
                text = subtitle,
                style = FiTypography.bodySmall,
                color = FiSecondaryText,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
            contentDescription = null,
            tint = FiSecondaryText.copy(alpha = 0.55f),
            modifier = Modifier.size(14.dp)
        )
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

@Composable
private fun QuickBeaconTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    statusLabel: String,
    isActive: Boolean,
    activeColor: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (isActive) activeColor.copy(alpha = 0.14f) else FiSurface,
        label = "beaconBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isActive) activeColor.copy(alpha = 0.55f) else FiBorder.copy(alpha = 0.65f),
        label = "beaconBorder"
    )

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .bounceClick(scaleDown = 0.96f, enableHaptics = true, showRipple = true, onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(if (isActive) 1.dp else 0.6.dp, borderColor),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(28.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = activeColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = FiTypography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = FiPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (isActive) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(activeColor)
                        )
                    }
                    Text(
                        text = statusLabel,
                        style = FiTypography.bodySmall,
                        fontSize = 11.sp,
                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isActive) activeColor else FiSecondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun BentoSensorTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    metric: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = FiSurface,
        border = BorderStroke(0.6.dp, FiBorder.copy(alpha = 0.65f)),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = metric,
                    style = FiTypography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = FiPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = label,
                    style = FiTypography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    fontSize = 11.5.sp,
                    color = FiSecondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

internal fun getBestLastKnownLocation(context: android.content.Context): Pair<Double, Double> {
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

internal fun getBatteryLevel(context: android.content.Context): Int {
    return try {
        val bm = context.getSystemService(android.content.Context.BATTERY_SERVICE) as? android.os.BatteryManager
        bm?.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 85
    } catch (_: Exception) { 85 }
}
