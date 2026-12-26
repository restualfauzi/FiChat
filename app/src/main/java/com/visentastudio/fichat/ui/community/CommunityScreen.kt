package com.visentastudio.fichat.ui.community

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import android.os.Build
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.visentastudio.fichat.domain.model.MeshMessage
import com.visentastudio.fichat.domain.model.MessageType
import com.visentastudio.fichat.ui.components.GradientAvatar
import com.visentastudio.fichat.ui.components.UserAvatar
import com.visentastudio.fichat.ui.theme.FiBackground
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiButtonContainer
import com.visentastudio.fichat.ui.theme.FiButtonContent
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiTypography
import com.visentastudio.fichat.ui.theme.IosSystemBlue
import com.visentastudio.fichat.ui.theme.IosSystemRed
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class GroupChannelInfo(
    val id: String,
    val title: String,
    val subtitle: String,
    val tag: String,
    val icon: ImageVector,
    val iconBgColor: Color
)

@Composable
fun CommunityScreen(
    viewModel: CommunityViewModel,
    modifier: Modifier = Modifier
) {
    val generalMessages by viewModel.generalGroupMessages.collectAsState()
    val sosMessages by viewModel.sosGroupMessages.collectAsState()
    val marketMessages by viewModel.marketGroupMessages.collectAsState()
    val walkieMessages by viewModel.walkieTalkieMessages.collectAsState()

    var activeChannel by remember { mutableStateOf<GroupChannelInfo?>(null) }

    val extraStrings = com.visentastudio.fichat.ui.localization.LocalExtraUiStrings.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FiBackground)
    ) {
        // Title Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.Start
        ) {
            Text(
                text = extraStrings.localGroupsTitle,
                style = FiTypography.headlineLarge,
                fontWeight = FontWeight.Bold,
                fontSize = 32.sp,
                color = FiPrimary,
                letterSpacing = (-0.5).sp
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                Text(
                    text = extraStrings.meshGroupChannelsHeader,
                    style = FiTypography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = FiSecondaryText,
                    modifier = Modifier.padding(start = 12.dp, bottom = 6.dp)
                )

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(2.dp, RoundedCornerShape(18.dp))
                        .clip(RoundedCornerShape(18.dp)),
                    color = FiSurface
                ) {
                    Column {
                        val generalChannel = GroupChannelInfo(
                            id = "general",
                            title = extraStrings.generalChannelTitle,
                            subtitle = if (generalMessages.isNotEmpty()) extraStrings.channelMessagesCount(generalMessages.size) else extraStrings.generalChannelEmptySubtitle,
                            tag = "#general",
                            icon = Icons.Default.Group,
                            iconBgColor = IosSystemBlue
                        )
                        GroupListItem(
                            channelInfo = generalChannel,
                            badgeCount = generalMessages.size,
                            onClick = { activeChannel = generalChannel }
                        )

                        HorizontalDivider(color = FiBorder, thickness = 0.5.dp, modifier = Modifier.padding(start = 64.dp))

                        val sosChannel = GroupChannelInfo(
                            id = "sos",
                            title = extraStrings.sosChannelTitle,
                            subtitle = if (sosMessages.isNotEmpty()) extraStrings.channelMessagesCount(sosMessages.size) else extraStrings.sosChannelEmptySubtitle,
                            tag = "#sos",
                            icon = Icons.Default.LocalHospital,
                            iconBgColor = IosSystemRed
                        )
                        GroupListItem(
                            channelInfo = sosChannel,
                            badgeCount = sosMessages.size,
                            onClick = { activeChannel = sosChannel }
                        )

                        HorizontalDivider(color = FiBorder, thickness = 0.5.dp, modifier = Modifier.padding(start = 64.dp))

                        val marketChannel = GroupChannelInfo(
                            id = "market",
                            title = extraStrings.marketChannelTitle,
                            subtitle = if (marketMessages.isNotEmpty()) extraStrings.channelMessagesCount(marketMessages.size) else extraStrings.marketChannelEmptySubtitle,
                            tag = "#market",
                            icon = Icons.Default.Storefront,
                            iconBgColor = Color(0xFFFF9500)
                        )
                        GroupListItem(
                            channelInfo = marketChannel,
                            badgeCount = marketMessages.size,
                            onClick = { activeChannel = marketChannel }
                        )

                        HorizontalDivider(color = FiBorder, thickness = 0.5.dp, modifier = Modifier.padding(start = 64.dp))

                        val walkieChannel = GroupChannelInfo(
                            id = "walkietalkie",
                            title = extraStrings.walkieChannelTitle,
                            subtitle = if (walkieMessages.isNotEmpty()) extraStrings.channelMessagesCount(walkieMessages.size) else extraStrings.walkieChannelEmptySubtitle,
                            tag = "#walkietalkie",
                            icon = Icons.Default.Radio,
                            iconBgColor = Color(0xFFAF52DE)
                        )
                        GroupListItem(
                            channelInfo = walkieChannel,
                            badgeCount = walkieMessages.size,
                            onClick = { activeChannel = walkieChannel }
                        )
                    }
                }
            }
        }
    }

    // Active Channel Chat Room Modal Dialog
    activeChannel?.let { channel ->
        val channelMessages = when (channel.id) {
            "general" -> generalMessages
            "sos" -> sosMessages
            "market" -> marketMessages
            "walkietalkie" -> walkieMessages
            else -> emptyList()
        }

        val context = androidx.compose.ui.platform.LocalContext.current
        ChannelChatRoomDialog(
            channelInfo = channel,
            messages = channelMessages,
            onDismissRequest = { activeChannel = null },
            onSendMessage = { text ->
                viewModel.sendMessageToChannel(channel.tag, text)
            },
            onSendSosBeacon = {
                val batteryManager = context.getSystemService(android.content.Context.BATTERY_SERVICE) as? android.os.BatteryManager
                val batteryLevel = batteryManager?.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY)
                    ?.takeIf { it in 0..100 }
                    ?: run {
                        val intent = context.registerReceiver(null, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED))
                        val level = intent?.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1) ?: -1
                        val scale = intent?.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, -1) ?: -1
                        if (level >= 0 && scale > 0) (level * 100) / scale else 0
                    }

                val hasFine = androidx.core.content.ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.ACCESS_FINE_LOCATION
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                val hasCoarse = androidx.core.content.ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.ACCESS_COARSE_LOCATION
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED

                fun resolveFallbackLocation(): android.location.Location? {
                    return try {
                        val lm = context.getSystemService(android.content.Context.LOCATION_SERVICE) as? android.location.LocationManager ?: return null
                        val gps = runCatching { lm.getLastKnownLocation(android.location.LocationManager.GPS_PROVIDER) }.getOrNull()
                        val net = runCatching { lm.getLastKnownLocation(android.location.LocationManager.NETWORK_PROVIDER) }.getOrNull()
                        val passive = runCatching { lm.getLastKnownLocation(android.location.LocationManager.PASSIVE_PROVIDER) }.getOrNull()
                        listOfNotNull(gps, net, passive).maxByOrNull { it.time }
                    } catch (_: SecurityException) {
                        null
                    }
                }

                if (hasFine || hasCoarse) {
                    try {
                        val fused = com.google.android.gms.location.LocationServices.getFusedLocationProviderClient(context)
                        fused.lastLocation
                            .addOnSuccessListener { loc ->
                                val resolved = loc ?: resolveFallbackLocation()
                                viewModel.broadcastEmergencySos(batteryLevel, resolved?.latitude, resolved?.longitude)
                            }
                            .addOnFailureListener {
                                val resolved = resolveFallbackLocation()
                                viewModel.broadcastEmergencySos(batteryLevel, resolved?.latitude, resolved?.longitude)
                            }
                    } catch (_: SecurityException) {
                        viewModel.broadcastEmergencySos(batteryLevel, null, null)
                    }
                } else {
                    viewModel.broadcastEmergencySos(batteryLevel, null, null)
                }
            }
        )
    }
}

@Composable
private fun GroupListItem(
    channelInfo: GroupChannelInfo,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(channelInfo.iconBgColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = channelInfo.icon,
                contentDescription = channelInfo.title,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = channelInfo.title,
                style = FiTypography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = FiPrimary,
                fontSize = 15.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = channelInfo.subtitle,
                style = FiTypography.bodySmall,
                color = FiSecondaryText,
                fontSize = 12.sp
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(channelInfo.iconBgColor)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "$badgeCount",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
            contentDescription = "Open Channel",
            tint = FiSecondaryText.copy(alpha = 0.5f),
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun ChannelChatRoomDialog(
    channelInfo: GroupChannelInfo,
    messages: List<MeshMessage>,
    onDismissRequest: () -> Unit,
    onSendMessage: (String) -> Unit,
    onSendSosBeacon: () -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    var showClearConfirmDialog by remember { mutableStateOf(false) }
    val extraStrings = com.visentastudio.fichat.ui.localization.LocalExtraUiStrings.current

    if (showClearConfirmDialog) {
        com.visentastudio.fichat.ui.components.IosDeleteConfirmationDialog(
            isSender = false,
            onDismissRequest = { showClearConfirmDialog = false },
            onDeleteForMe = {
                showClearConfirmDialog = false
            }
        )
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogView = LocalView.current
        val dialogWindow = (dialogView.parent as? DialogWindowProvider)?.window
        val isLightSurface = FiBackground.luminance() > 0.5f
        SideEffect {
            dialogWindow?.let { window ->
                WindowCompat.setDecorFitsSystemWindows(window, false)
                @Suppress("DEPRECATION")
                window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    window.attributes = window.attributes.apply {
                        layoutInDisplayCutoutMode =
                            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
                }
                window.setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                @Suppress("DEPRECATION")
                window.statusBarColor = android.graphics.Color.TRANSPARENT
                @Suppress("DEPRECATION")
                window.navigationBarColor = android.graphics.Color.TRANSPARENT
                val controller = WindowCompat.getInsetsController(window, dialogView)
                controller.isAppearanceLightStatusBars = isLightSurface
                controller.isAppearanceLightNavigationBars = isLightSurface
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(FiBackground),
            color = FiBackground
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(FiBackground)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            ) {
                // Top App Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(FiSurface)
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(channelInfo.iconBgColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = channelInfo.icon,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = channelInfo.title,
                                style = FiTypography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = FiPrimary
                            )
                            Text(
                                text = "${extraStrings.broadcastChannelPrefix} ${channelInfo.tag}",
                                style = FiTypography.bodySmall,
                                fontSize = 11.sp,
                                color = FiSecondaryText
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { showClearConfirmDialog = true }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = extraStrings.clearAllMessagesDesc,
                                tint = IosSystemRed,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IconButton(onClick = onDismissRequest) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = com.visentastudio.fichat.ui.localization.LocalAppStrings.current.close,
                                tint = FiSecondaryText
                            )
                        }
                    }
                }

                HorizontalDivider(color = FiBorder, thickness = 0.5.dp)

                // Quick Action Chips Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(FiSurface)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (channelInfo.id) {
                        "sos" -> {
                            AssistChip(
                                onClick = onSendSosBeacon,
                                label = { Text("🚨 ${extraStrings.chipBroadcastSos}", fontWeight = FontWeight.Bold, fontSize = 11.sp) },
                                colors = AssistChipDefaults.assistChipColors(containerColor = IosSystemRed.copy(alpha = 0.15f), labelColor = IosSystemRed)
                            )
                        }
                        "market" -> {
                            AssistChip(
                                onClick = { inputText = "[SELL] " },
                                label = { Text("🏷️ ${extraStrings.chipSellItem}", fontSize = 11.sp) }
                            )
                            AssistChip(
                                onClick = { inputText = "[TRADE] " },
                                label = { Text("🔄 ${extraStrings.chipTradeItem}", fontSize = 11.sp) }
                            )
                        }
                        "walkietalkie" -> {
                            AssistChip(
                                onClick = { onSendMessage("[PTT] ${extraStrings.chipPttTransmit}...") },
                                label = { Text("🎙️ ${extraStrings.chipPttTransmit}", fontSize = 11.sp) },
                                leadingIcon = { Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(14.dp)) }
                            )
                        }
                        else -> {
                            AssistChip(
                                onClick = { inputText = "Hello nearby users! " },
                                label = { Text("👋 ${extraStrings.chipGreetNearby}", fontSize = 11.sp) }
                            )
                            AssistChip(
                                onClick = { inputText = "[CAMP INFO] " },
                                label = { Text("🏕️ ${extraStrings.chipCampInfo}", fontSize = 11.sp) }
                            )
                        }
                    }
                }

                HorizontalDivider(color = FiBorder, thickness = 0.5.dp)

                // Message List
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    if (messages.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = channelInfo.icon,
                                contentDescription = null,
                                tint = FiSecondaryText.copy(alpha = 0.4f),
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = extraStrings.noMessagesInChannelYet(channelInfo.title),
                                style = FiTypography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = FiPrimary,
                                fontSize = 16.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = extraStrings.firstChannelMessageHint,
                                style = FiTypography.bodySmall,
                                color = FiSecondaryText,
                                fontSize = 12.sp,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                lineHeight = 16.sp
                            )
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(vertical = 12.dp)
                        ) {
                            items(messages) { message ->
                                GroupMessageBubble(message = message)
                            }
                        }
                    }
                }

                HorizontalDivider(color = FiBorder, thickness = 0.5.dp)

                // Input Bar
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = FiSurface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(
                                WindowInsets.navigationBars.union(WindowInsets.ime)
                                    .only(WindowInsetsSides.Bottom)
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = { Text(extraStrings.sendMessageToChannelHint(channelInfo.tag), fontSize = 13.sp, color = FiSecondaryText) },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp),
                            shape = RoundedCornerShape(20.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = IosSystemBlue,
                                unfocusedBorderColor = FiBorder,
                                focusedContainerColor = FiBackground,
                                unfocusedContainerColor = FiBackground
                            ),
                            singleLine = true
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(if (inputText.isNotBlank()) FiButtonContainer else FiBorder)
                                .clickable(enabled = inputText.isNotBlank()) {
                                    onSendMessage(inputText.trim())
                                    inputText = ""
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = extraStrings.sendDesc,
                                tint = if (inputText.isNotBlank()) FiButtonContent else FiSecondaryText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupMessageBubble(message: MeshMessage) {
    val formatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val timeString = formatter.format(Date(message.timestamp))

    val isSos = message.type == MessageType.SOS_BEACON

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp)),
        color = if (isSos) IosSystemRed.copy(alpha = 0.1f) else FiSurface
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    UserAvatar(
                        name = message.senderName,
                        avatarUrl = message.senderPhotoUrl,
                        identifier = message.senderId,
                        modifier = Modifier.size(28.dp),
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = message.senderName,
                        style = FiTypography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = FiPrimary
                    )
                }

                Text(
                    text = timeString,
                    fontSize = 10.sp,
                    color = FiSecondaryText
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (isSos) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "SOS",
                        tint = IosSystemRed,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = com.visentastudio.fichat.ui.localization.LocalExtraUiStrings.current.emergencySosBanner,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = IosSystemRed
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
            }

            Text(
                text = message.content,
                style = FiTypography.bodyMedium,
                fontSize = 13.sp,
                color = FiPrimary,
                lineHeight = 17.sp
            )
        }
    }
}
