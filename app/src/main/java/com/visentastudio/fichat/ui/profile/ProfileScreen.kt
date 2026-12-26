@file:Suppress("UsePropertyAccessSyntax")
@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.visentastudio.fichat.ui.profile

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import com.visentastudio.fichat.ui.components.AnimatedStatusText
import com.visentastudio.fichat.ui.components.ScrollReactiveHeaderDivider
import com.visentastudio.fichat.ui.components.SpringDialogContainer
import com.visentastudio.fichat.ui.components.bounceClick
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoDelete
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.visentastudio.fichat.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.platform.testTag
import com.visentastudio.fichat.domain.model.MeshStatus
import com.visentastudio.fichat.domain.model.UserProfile
import com.visentastudio.fichat.ui.components.UserAvatar
import com.visentastudio.fichat.ui.localization.LanguageManager
import com.visentastudio.fichat.ui.localization.LanguagePickerDialog
import com.visentastudio.fichat.ui.localization.LocalAppStrings
import com.visentastudio.fichat.ui.theme.FiBackground
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiButtonContainer
import com.visentastudio.fichat.ui.theme.FiButtonContent
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiSurfaceVariant
import com.visentastudio.fichat.ui.theme.FiTypography
import com.visentastudio.fichat.ui.theme.IosSystemBlue
import com.visentastudio.fichat.ui.theme.IosSystemRed

import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.SystemUpdate

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    onGoogleSignIn: () -> Unit = {},
    onReauthenticateForDelete: (((Boolean, String?) -> Unit) -> Unit)? = null,
    onGoogleSignOutCleanup: () -> Unit = {},
    isPremium: Boolean = false,
    activePlanId: String? = null,
    onOpenPaywall: (String?) -> Unit = {},
    onCheckForUpdate: (() -> Unit)? = null,
    onNavbarVisibilityChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val commonStrings = com.visentastudio.fichat.ui.localization.LocalCommonUiStrings.current
    val appLanguageForSub by viewModel.appLanguage.collectAsState()
    val subStrings = remember(appLanguageForSub) {
        com.visentastudio.fichat.ui.subscription.subscriptionStringsFor(appLanguageForSub)
    }
    val userProfile by viewModel.userProfile.collectAsState()
    val meshStatus by viewModel.meshStatus.collectAsState()
    val firebaseUser by viewModel.firebaseUser.collectAsState()
    val isGoogleLinked = firebaseUser != null && !firebaseUser!!.isAnonymous

    val isPowerSaverEnabled by viewModel.isPowerSaverEnabled.collectAsState()
    val isAppLockEnabled by viewModel.isAppLockEnabled.collectAsState()
    val darkModePref by viewModel.darkModePref.collectAsState()
    val proStore = remember(context) { com.visentastudio.fichat.data.pro.ProFeaturesStore(context) }
    val psProfile = com.visentastudio.fichat.ui.localization.LocalProFeaturesStrings.current
    var showThemePickerDialog by remember { mutableStateOf(false) }
    val appLanguage by viewModel.appLanguage.collectAsState()

    val notifPublicEnabled by viewModel.notifPublicEnabled.collectAsState()
    val notifPrivateEnabled by viewModel.notifPrivateEnabled.collectAsState()
    val notifSoundEnabled by viewModel.notifSoundEnabled.collectAsState()

    val meshTransmitPower by viewModel.meshTransmitPower.collectAsState()
    val autoGpsBroadcast by viewModel.autoGpsBroadcast.collectAsState()
    val gpsIntervalMinutes by viewModel.gpsIntervalMinutes.collectAsState()
    val messageExpirationDays by viewModel.messageExpirationDays.collectAsState()
    val meshBatteryMode by viewModel.meshBatteryMode.collectAsState()
    val autoResponderMessage by viewModel.autoResponderMessage.collectAsState()

    val connectedDevices by viewModel.connectedDevices.collectAsState()

    var showEditDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showPanicDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }

    var showPowerDialog by remember { mutableStateOf(false) }
    var showBatteryModeDialog by remember { mutableStateOf(false) }
    var showAutoResponderDialog by remember { mutableStateOf(false) }
    var showGpsIntervalDialog by remember { mutableStateOf(false) }
    var showExpirationDialog by remember { mutableStateOf(false) }
    var showPrivacyPolicyDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var showUserGuideDialog by remember { mutableStateOf(false) }
    var showFaqDialog by remember { mutableStateOf(false) }
    var showReportBugDialog by remember { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    val isDeletingAccount by viewModel.isDeletingAccount.collectAsState()
    val deleteFeedbackStrings = remember(appLanguage) {
        com.visentastudio.fichat.ui.localization.accountDeleteFeedbackFor(appLanguage)
    }

    var isRefreshing by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val isIndonesian = remember(appLanguage) {
        val code = if (appLanguage == LanguageManager.SYSTEM_CODE) {
            java.util.Locale.getDefault().language
        } else {
            appLanguage
        }
        code.equals("id", ignoreCase = true)
    }

    var showExportBackupDialog by remember { mutableStateOf(false) }
    var showRestoreBackupDialog by remember { mutableStateOf(false) }
    var pendingBackupPassphrase by remember { mutableStateOf("") }
    var pendingRestoreUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var isProcessingBackup by remember { mutableStateOf(false) }
    val backupManager = remember(context) { com.visentastudio.fichat.data.security.BackupManager(context.applicationContext) }

    val exportBackupLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: android.net.Uri? ->
        val passphrase = pendingBackupPassphrase
        pendingBackupPassphrase = ""
        if (uri != null && passphrase.length >= 4) {
            isProcessingBackup = true
            coroutineScope.launch {
                val success = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    try {
                        val encrypted = backupManager.createEncryptedBackup(passphrase)
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(encrypted.toByteArray(Charsets.UTF_8))
                            out.flush()
                        } ?: return@withContext false
                        true
                    } catch (_: Exception) {
                        false
                    }
                }
                isProcessingBackup = false
                val msg = if (success) {
                    if (isIndonesian) "Cadangan terenkripsi berhasil disimpan" else "Encrypted backup saved successfully"
                } else {
                    if (isIndonesian) "Gagal menyimpan file cadangan" else "Failed to save encrypted backup"
                }
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
        }
    }

    val restoreBackupLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri: android.net.Uri? ->
        if (uri != null) {
            pendingRestoreUri = uri
            showRestoreBackupDialog = true
        }
    }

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
        val profileScrollState = rememberScrollState()
        val effectiveLang = remember(appLanguage) { LanguageManager.resolveEffectiveCode(appLanguage) }
        // 0 = All, 1 = Account, 2 = Network & GPS, 3 = Privacy & Data, 4 = Display & Help
        var selectedCategory by remember { mutableIntStateOf(0) }
        val categoryLabels = remember(effectiveLang) {
            when (effectiveLang) {
                "id" -> listOf("Semua", "Akun", "Jaringan & GPS", "Privasi & Data", "Tampilan & Bantuan")
                "ms" -> listOf("Semua", "Akaun", "Rangkaian & GPS", "Privasi & Data", "Paparan & Bantuan")
                "es" -> listOf("Todos", "Cuenta", "Red y GPS", "Privacidad", "Pantalla y Ayuda")
                "fr" -> listOf("Tous", "Compte", "Réseau & GPS", "Confidentialité", "Affichage & Aide")
                "de" -> listOf("Alle", "Konto", "Netz & GPS", "Datenschutz", "Anzeige & Hilfe")
                else -> listOf("All", "Account", "Network & GPS", "Privacy & Data", "Display & Help")
            }
        }
        val rescanLabel = remember(effectiveLang) {
            when (effectiveLang) {
                "id" -> "Pindai Ulang"
                "ms" -> "Imbas Semula"
                "es" -> "Reescanear"
                "fr" -> "Rescanner"
                "de" -> "Neu scannen"
                else -> "Rescan"
            }
        }
        val dangerZoneTitle = remember(effectiveLang) {
            when (effectiveLang) {
                "id" -> "ZONA BAHAYA"
                "ms" -> "ZON BAHAYA"
                "es" -> "ZONA DE PELIGRO"
                "fr" -> "ZONE DANGEREUSE"
                "de" -> "GEFAHRENZONE"
                else -> "DANGER ZONE"
            }
        }
        val meshStatusLabel = when (meshStatus) {
            MeshStatus.CONNECTED -> if (isIndonesian) "Mesh Aktif" else "Mesh Active"
            MeshStatus.CONNECTING, MeshStatus.SEARCHING -> if (isIndonesian) "Memindai Mesh..." else "Scanning Mesh..."
            MeshStatus.DISCONNECTED -> if (isIndonesian) "Mesh Terputus" else "Mesh Offline"
        }
        val meshStatusColor = when (meshStatus) {
            MeshStatus.CONNECTED -> Color(0xFF34C759)
            MeshStatus.CONNECTING, MeshStatus.SEARCHING -> Color(0xFFFF9500)
            MeshStatus.DISCONNECTED -> IosSystemRed
        }

        val nestedScrollConnection = remember {
            object : NestedScrollConnection {
                private var scrollDeltaAccumulator = 0f
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    val dy = available.y
                    if (dy < -2f) {
                        scrollDeltaAccumulator = (scrollDeltaAccumulator + dy).coerceAtLeast(-60f)
                        if (scrollDeltaAccumulator <= -32f && profileScrollState.value > 24) {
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
        LaunchedEffect(profileScrollState.value <= 8) {
            if (profileScrollState.value <= 8) {
                onNavbarVisibilityChange(true)
            }
        }
        LaunchedEffect(selectedCategory) {
            onNavbarVisibilityChange(true)
            if (profileScrollState.value > 0) {
                profileScrollState.animateScrollTo(0)
            }
        }

        val showAccount = selectedCategory == 0 || selectedCategory == 1
        val showNetwork = selectedCategory == 0 || selectedCategory == 2
        val showPrivacyData = selectedCategory == 0 || selectedCategory == 3
        val showDisplayHelp = selectedCategory == 0 || selectedCategory == 4

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(FiBackground)
        ) {
            // Compact Sticky Header with live sync & Mesh status subtitle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.profileTitle,
                        style = FiTypography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        fontSize = 28.sp,
                        color = FiPrimary,
                        letterSpacing = (-0.5).sp
                    )
                    AnimatedStatusText(
                        text = "${if (isGoogleLinked) "Cloud ${strings.online}" else strings.offline} • $meshStatusLabel (${connectedDevices.size} ${strings.nearbyNodes})",
                        color = FiSecondaryText,
                        fontSize = 12.sp
                    )
                }
            }
            ScrollReactiveHeaderDivider(
                isScrolled = profileScrollState.value > 8,
                borderColor = FiBorder
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(nestedScrollConnection)
                    .verticalScroll(profileScrollState)
                    .animateContentSize()
                    .padding(top = 8.dp)
            ) {
                // Horizontally Scrollable Category Filter Pill Chips
                val categoryIcons = listOf(
                    null,
                    Icons.Default.Person,
                    Icons.Default.Radio,
                    Icons.Default.Shield,
                    Icons.Default.Tune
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
                            label = "profileCatBg"
                        )
                        val chipTextColor by animateColorAsState(
                            targetValue = if (isSelected) Color.White else FiPrimary,
                            animationSpec = tween(180),
                            label = "profileCatText"
                        )
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("profile_category_chip_$index")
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
                                        tint = if (isSelected) Color.White else FiSecondaryText,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = label,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = chipTextColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    // Compact Horizontal Profile Hero + Integrated Mesh Status Strip
                    if (showAccount) {
                        ProfileSectionCard(cornerRadius = 20.dp) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                val googlePhoto = firebaseUser?.photoUrl?.toString()
                                val avatarDisplayUrl = userProfile.photoUrl?.takeIf { it.isNotBlank() }
                                    ?: if (isGoogleLinked) googlePhoto else null

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clickable { showEditDialog = true }
                                            .testTag("profile_avatar_edit_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        UserAvatar(
                                            name = userProfile.name,
                                            avatarUrl = avatarDisplayUrl,
                                            identifier = userProfile.id,
                                            modifier = Modifier.size(60.dp),
                                            fontSize = 24.sp
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(IosSystemBlue)
                                                .border(2.dp, FiSurface, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CameraAlt,
                                                contentDescription = strings.editProfile,
                                                tint = Color.White,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = userProfile.name,
                                                style = FiTypography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 17.sp,
                                                color = FiPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            val showProBadge by proStore.proBadgeVisibleFlow.collectAsState()
                                            if (isPremium && showProBadge) {
                                                Surface(
                                                    color = com.visentastudio.fichat.ui.theme.MeshAmber.copy(alpha = 0.2f),
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        text = "PRO",
                                                        color = com.visentastudio.fichat.ui.theme.MeshAmber,
                                                        fontSize = 9.5.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Text(
                                            text = userProfile.username,
                                            style = FiTypography.bodySmall,
                                            color = FiSecondaryText,
                                            fontSize = 12.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        Spacer(modifier = Modifier.height(2.dp))

                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(FiSurfaceVariant.copy(alpha = 0.7f))
                                                .clickable {
                                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                                    val clip = android.content.ClipData.newPlainText("UID", userProfile.displayUid)
                                                    clipboard?.setPrimaryClip(clip)
                                                    Toast.makeText(context, commonStrings.uidCopied(userProfile.displayUid), Toast.LENGTH_SHORT).show()
                                                }
                                                .testTag("profile_copy_uid_pill")
                                                .padding(horizontal = 9.dp, vertical = 4.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Text(
                                                    text = "UID: ${userProfile.displayUid}",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = FiPrimary,
                                                    maxLines = 1
                                                )
                                                Icon(
                                                    imageVector = Icons.Default.ContentCopy,
                                                    contentDescription = "Copy UID",
                                                    tint = FiSecondaryText,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                            }
                                        }
                                    }

                                    IconButton(
                                        onClick = { showEditDialog = true },
                                        modifier = Modifier.testTag("profile_edit_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = strings.editProfile,
                                            tint = FiPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                HorizontalDivider(color = FiBorder.copy(alpha = 0.55f), thickness = 0.5.dp)

                                // Compact interactive Mesh Status & Rescan strip
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            viewModel.rescanMesh()
                                            Toast.makeText(
                                                context,
                                                if (isIndonesian) "Memindai ulang jaringan Mesh..." else "Rescanning Mesh network...",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                        .testTag("profile_mesh_rescan_strip")
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(meshStatusColor)
                                        )
                                        Text(
                                            text = "$meshStatusLabel • ${connectedDevices.size} ${strings.nearbyNodes}",
                                            style = FiTypography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 12.5.sp,
                                            color = FiPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(IosSystemBlue.copy(alpha = 0.1f))
                                            .padding(horizontal = 9.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = rescanLabel,
                                            tint = IosSystemBlue,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = rescanLabel,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = IosSystemBlue
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // FiChat Pro Subscription Banner Card (Hairline border, zero heavy shadow)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .bounceClick(scaleDown = 0.98f, enableHaptics = true, showRipple = true) {
                                    onOpenPaywall(null)
                                }
                                .testTag("profile_fichat_pro_card"),
                            shape = RoundedCornerShape(18.dp),
                            color = FiSurface,
                            border = BorderStroke(
                                width = if (isPremium) 1.dp else 0.6.dp,
                                color = if (isPremium) IosSystemBlue.copy(alpha = 0.55f) else FiBorder.copy(alpha = 0.65f)
                            ),
                            shadowElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = if (isPremium) subStrings.activeTitle else subStrings.profileCardFreeTitle,
                                            style = FiTypography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.5.sp,
                                            color = FiPrimary
                                        )
                                        if (isPremium) {
                                            com.visentastudio.fichat.ui.subscription.FiChatProActiveBadge(
                                                label = subStrings.proBadge
                                            )
                                        } else {
                                            com.visentastudio.fichat.ui.subscription.PremiumLockBadge(
                                                label = subStrings.proBadge,
                                                compact = true
                                            )
                                        }
                                    }
                                    val activePlanLabel = remember(activePlanId, subStrings) {
                                        val plan = com.visentastudio.fichat.data.billing.SubscriptionPlan.fromPlanId(activePlanId)
                                        if (plan != null) {
                                            when (plan) {
                                                com.visentastudio.fichat.data.billing.SubscriptionPlan.MONTHLY -> subStrings.plan1Month
                                                com.visentastudio.fichat.data.billing.SubscriptionPlan.QUARTERLY -> subStrings.plan3Months
                                                com.visentastudio.fichat.data.billing.SubscriptionPlan.YEARLY -> subStrings.plan1Year
                                            }
                                        } else {
                                            subStrings.proBadge
                                        }
                                    }
                                    Text(
                                        text = if (isPremium) {
                                            subStrings.profileCardActiveSubtitle(activePlanLabel)
                                        } else {
                                            subStrings.profileCardFreeSubtitle
                                        },
                                        style = FiTypography.bodySmall,
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp,
                                        color = FiSecondaryText
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                if (!isPremium) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(FiButtonContainer)
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = subStrings.profileCardUpgradeCta,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = FiButtonContent
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = subStrings.manageInPlayStore,
                                        tint = FiSecondaryText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Group: Cloud & Google Account
                        IosSectionTitle(title = strings.accountSection)
                        ProfileSectionCard {
                            Column {
                                IosProfileMenuItem(
                                    icon = Icons.Default.Cloud,
                                    title = "Firebase Realtime Sync",
                                    value = if (isGoogleLinked) strings.online else strings.offline,
                                    onClick = {
                                        Toast.makeText(
                                            context,
                                            commonStrings.cloudRtdbStatus(if (isGoogleLinked) strings.online else strings.offline),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                )
                                HorizontalDivider(color = FiBorder.copy(alpha = 0.55f), thickness = 0.5.dp)

                                if (isGoogleLinked) {
                                    IosProfileMenuItem(
                                        icon = Icons.Default.AccountCircle,
                                        title = strings.googleAccount,
                                        value = firebaseUser?.email ?: strings.active,
                                        onClick = { showSignOutDialog = true }
                                    )
                                    HorizontalDivider(color = FiBorder.copy(alpha = 0.55f), thickness = 0.5.dp)
                                    IosProfileMenuItem(
                                        icon = Icons.Default.ExitToApp,
                                        title = strings.signOutAccount,
                                        value = strings.signOutAction,
                                        valueColor = IosSystemRed,
                                        iconTint = IosSystemRed,
                                        onClick = { showSignOutDialog = true }
                                    )
                                } else {
                                    IosProfileMenuItem(
                                        icon = Icons.Default.AccountCircle,
                                        title = strings.googleAccount,
                                        value = strings.offline,
                                        onClick = { onGoogleSignIn() }
                                    )
                                    HorizontalDivider(color = FiBorder.copy(alpha = 0.55f), thickness = 0.5.dp)

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onGoogleSignIn() }
                                            .testTag("profile_google_signin_row")
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier.size(26.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            androidx.compose.foundation.Image(
                                                painter = painterResource(id = R.drawable.ic_google),
                                                contentDescription = "Google Logo",
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = strings.signInWithGoogle,
                                                style = FiTypography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = FiPrimary,
                                                fontSize = 14.5.sp
                                            )
                                            Text(
                                                text = strings.connectGoogleSync,
                                                style = FiTypography.bodySmall,
                                                color = IosSystemBlue,
                                                fontSize = 11.5.sp
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = FiSecondaryText.copy(alpha = 0.5f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // Group: Mesh Radio, GPS & Notifications
                    if (showNetwork) {
                        IosSectionTitle(title = strings.meshNetworkSection)
                        ProfileSectionCard {
                            Column {
                                IosProfileMenuItem(
                                    icon = Icons.Default.SignalCellularAlt,
                                    title = strings.transmitPower,
                                    value = when (meshTransmitPower) {
                                        "HIGH" -> strings.powerHigh
                                        "BALANCED" -> strings.powerBalanced
                                        else -> strings.powerLow
                                    },
                                    onClick = { showPowerDialog = true }
                                )
                                HorizontalDivider(color = FiBorder.copy(alpha = 0.55f), thickness = 0.5.dp)
                                IosProfileMenuItem(
                                    icon = Icons.Default.BatteryStd,
                                    title = strings.batteryMode,
                                    value = when (meshBatteryMode) {
                                        "HIGH_PERFORMANCE" -> strings.batteryHighPerf
                                        "STEALTH" -> strings.batteryStealth
                                        else -> strings.batteryBalanced
                                    },
                                    onClick = { showBatteryModeDialog = true }
                                )
                                HorizontalDivider(color = FiBorder.copy(alpha = 0.55f), thickness = 0.5.dp)
                                IosProfileMenuItem(
                                    icon = Icons.Default.CheckCircle,
                                    title = strings.autoResponder,
                                    value = if (autoResponderMessage.isNullOrBlank()) strings.disabled else strings.active,
                                    isLocked = !isPremium,
                                    onClick = {
                                        if (isPremium) showAutoResponderDialog = true else onOpenPaywall(null)
                                    },
                                    modifier = Modifier.testTag("profile_auto_responder_item")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        IosSectionTitle(title = strings.gpsSettingsSection)
                        ProfileSectionCard {
                            Column {
                                ProfileSwitchItem(
                                    icon = Icons.Default.GpsFixed,
                                    title = strings.autoGpsBroadcast,
                                    checked = autoGpsBroadcast,
                                    onCheckedChange = { viewModel.toggleAutoGpsBroadcast(it) },
                                    modifier = Modifier.testTag("profile_auto_gps_switch")
                                )

                                HorizontalDivider(color = FiBorder.copy(alpha = 0.55f), thickness = 0.5.dp)

                                val showOnMapEnabled by viewModel.showOnMapEnabled.collectAsState()
                                ProfileSwitchItem(
                                    icon = Icons.Default.LocationOn,
                                    title = strings.showOnMap,
                                    checked = showOnMapEnabled,
                                    onCheckedChange = { viewModel.toggleShowOnMap(it) },
                                    modifier = Modifier.testTag("profile_show_on_map_switch")
                                )

                                if (autoGpsBroadcast) {
                                    HorizontalDivider(color = FiBorder.copy(alpha = 0.55f), thickness = 0.5.dp)
                                    IosProfileMenuItem(
                                        icon = Icons.Default.GpsFixed,
                                        title = strings.gpsUpdateInterval,
                                        value = strings.everyMinutes.replace("%d", gpsIntervalMinutes.toString()),
                                        onClick = { showGpsIntervalDialog = true }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        IosSectionTitle(title = strings.notificationsSection)
                        ProfileSectionCard {
                            Column {
                                ProfileSwitchItem(
                                    icon = Icons.Default.Notifications,
                                    title = strings.publicChatNotif,
                                    checked = notifPublicEnabled,
                                    onCheckedChange = { viewModel.toggleNotifPublic(it) }
                                )
                                HorizontalDivider(color = FiBorder.copy(alpha = 0.55f), thickness = 0.5.dp)
                                ProfileSwitchItem(
                                    icon = Icons.AutoMirrored.Filled.Chat,
                                    title = strings.privateChatNotif,
                                    checked = notifPrivateEnabled,
                                    onCheckedChange = { viewModel.toggleNotifPrivate(it) }
                                )
                                HorizontalDivider(color = FiBorder.copy(alpha = 0.55f), thickness = 0.5.dp)
                                ProfileSwitchItem(
                                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                                    title = strings.notifSound,
                                    checked = notifSoundEnabled,
                                    onCheckedChange = { viewModel.toggleNotifSound(it) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // Group: Privacy, Security & Merged Data Management + Danger Zone
                    if (showPrivacyData) {
                        IosSectionTitle(title = strings.privacySecuritySection)
                        ProfileSectionCard {
                            Column {
                                ProfileSwitchItem(
                                    icon = Icons.Default.Lock,
                                    title = strings.biometricAppLock,
                                    checked = isAppLockEnabled && isPremium,
                                    isLocked = !isPremium,
                                    onRowClick = if (!isPremium) { { onOpenPaywall(null) } } else null,
                                    onCheckedChange = {
                                        if (isPremium) viewModel.toggleAppLock(it) else onOpenPaywall(null)
                                    },
                                    modifier = Modifier.testTag("profile_biometric_lock_row")
                                )
                                HorizontalDivider(color = FiBorder.copy(alpha = 0.55f), thickness = 0.5.dp)
                                ProfileSwitchItem(
                                    icon = Icons.Default.BatteryStd,
                                    title = strings.powerLow,
                                    checked = isPowerSaverEnabled,
                                    onCheckedChange = { viewModel.togglePowerSaver(it) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Unified Data Management & Encrypted Backup (eliminates duplicate section!)
                        IosSectionTitle(title = strings.dataManagementSection)
                        ProfileSectionCard {
                            Column {
                                IosProfileMenuItem(
                                    icon = Icons.Default.AutoDelete,
                                    title = strings.messageExpiration,
                                    value = if (messageExpirationDays == 0) {
                                        strings.neverAutoDelete
                                    } else {
                                        strings.autoDeleteAfterDays.replace("%d", messageExpirationDays.toString())
                                    },
                                    isLocked = !isPremium,
                                    onClick = {
                                        if (isPremium) showExpirationDialog = true else onOpenPaywall(null)
                                    },
                                    modifier = Modifier.testTag("profile_message_expiration_item")
                                )
                                HorizontalDivider(color = FiBorder.copy(alpha = 0.55f), thickness = 0.5.dp)
                                IosProfileMenuItem(
                                    icon = Icons.Default.Backup,
                                    title = if (isIndonesian) "Ekspor Cadangan Terenkripsi" else "Export Encrypted Backup",
                                    value = "AES-256",
                                    onClick = {
                                        if (!isProcessingBackup) {
                                            showExportBackupDialog = true
                                        }
                                    },
                                    modifier = Modifier.testTag("export_backup_item")
                                )
                                HorizontalDivider(color = FiBorder.copy(alpha = 0.55f), thickness = 0.5.dp)
                                IosProfileMenuItem(
                                    icon = Icons.Default.Restore,
                                    title = if (isIndonesian) "Pulihkan Cadangan Terenkripsi" else "Restore Encrypted Backup",
                                    value = ".fcbak",
                                    onClick = {
                                        if (!isProcessingBackup) {
                                            restoreBackupLauncher.launch(arrayOf("*/*"))
                                        }
                                    },
                                    modifier = Modifier.testTag("restore_backup_item")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // Group: Appearance, Help & Legal
                    if (showDisplayHelp) {
                        IosSectionTitle(title = strings.appAppearanceSection)
                        ProfileSectionCard {
                            Column {
                                IosProfileMenuItem(
                                    icon = Icons.Default.Palette,
                                    title = strings.appTheme,
                                    value = when (darkModePref) {
                                        "DARK" -> strings.themeDark
                                        "LIGHT" -> strings.themeLight
                                        "AMOLED" -> psProfile.themeAmoled
                                        "TACTICAL_OLIVE" -> psProfile.themeTacticalOlive
                                        "SLATE_NIGHT" -> psProfile.themeSlateNight
                                        else -> strings.themeSystem
                                    },
                                    onClick = { showThemePickerDialog = true }
                                )
                                HorizontalDivider(color = FiBorder.copy(alpha = 0.55f), thickness = 0.5.dp)
                                val resolvedLanguage = remember(appLanguage) { LanguageManager.findLanguage(appLanguage) }
                                val languageDisplayValue = if (appLanguage == LanguageManager.SYSTEM_CODE) {
                                    "${strings.languageSystemDefault} (${resolvedLanguage.nativeName})"
                                } else {
                                    resolvedLanguage.nativeName
                                }
                                IosProfileMenuItem(
                                    icon = Icons.Default.Language,
                                    title = strings.appLanguage,
                                    value = languageDisplayValue,
                                    onClick = { showLanguageDialog = true },
                                    modifier = Modifier.testTag("language_selector_item")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        val helpStrings = com.visentastudio.fichat.ui.localization.LocalHelpContentStrings.current
                        IosSectionTitle(title = helpStrings.sectionTitle)
                        ProfileSectionCard {
                            Column {
                                IosProfileMenuItem(
                                    icon = Icons.Default.MenuBook,
                                    title = helpStrings.userGuideTitle,
                                    value = helpStrings.userGuideSubtitle,
                                    onClick = { showUserGuideDialog = true }
                                )
                                HorizontalDivider(color = FiBorder.copy(alpha = 0.55f), thickness = 0.5.dp)
                                IosProfileMenuItem(
                                    icon = Icons.Default.MenuBook,
                                    title = helpStrings.replayTourTitle,
                                    value = helpStrings.replayTourSubtitle,
                                    onClick = {
                                        viewModel.restartCoachMarks()
                                        Toast.makeText(context, commonStrings.tourRestarted, Toast.LENGTH_SHORT).show()
                                    }
                                )
                                HorizontalDivider(color = FiBorder.copy(alpha = 0.55f), thickness = 0.5.dp)
                                IosProfileMenuItem(
                                    icon = Icons.Default.HelpOutline,
                                    title = helpStrings.faqTitle,
                                    value = helpStrings.faqSubtitle,
                                    onClick = { showFaqDialog = true }
                                )
                                HorizontalDivider(color = FiBorder.copy(alpha = 0.55f), thickness = 0.5.dp)
                                IosProfileMenuItem(
                                    icon = Icons.Default.BugReport,
                                    title = helpStrings.reportBugTitle,
                                    value = helpStrings.reportBugSubtitle,
                                    onClick = { showReportBugDialog = true }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        IosSectionTitle(title = strings.aboutSupportSection)
                        ProfileSectionCard {
                            Column {
                                IosProfileMenuItem(
                                    icon = Icons.Default.Security,
                                    title = strings.privacyPolicy,
                                    value = "circlemesh.site",
                                    onClick = {
                                        openWebUrl(context, "https://circlemesh.site/fichatprivacy")
                                    }
                                )
                                HorizontalDivider(color = FiBorder.copy(alpha = 0.55f), thickness = 0.5.dp)
                                IosProfileMenuItem(
                                    icon = Icons.Default.Description,
                                    title = strings.termsOfService,
                                    value = "circlemesh.site",
                                    onClick = {
                                        openWebUrl(context, "https://circlemesh.site/fichatterms")
                                    }
                                )
                                if (onCheckForUpdate != null) {
                                    HorizontalDivider(color = FiBorder.copy(alpha = 0.55f), thickness = 0.5.dp)
                                    val updateStrings = remember(appLanguageForSub) {
                                        com.visentastudio.fichat.ui.localization.inAppUpdateStringsFor(appLanguageForSub)
                                    }
                                    IosProfileMenuItem(
                                        icon = Icons.Default.SystemUpdate,
                                        title = updateStrings.checkForUpdatesLabel,
                                        value = "Google Play",
                                        onClick = onCheckForUpdate
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // Isolated Danger Zone (shown in All & Privacy/Data)
                    if (showPrivacyData) {
                        IosSectionTitle(title = dangerZoneTitle, color = IosSystemRed.copy(alpha = 0.85f))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = IosSystemRed.copy(alpha = 0.04f),
                            border = BorderStroke(0.6.dp, IosSystemRed.copy(alpha = 0.28f)),
                            shadowElevation = 0.dp
                        ) {
                            Column {
                                IosProfileMenuItem(
                                    icon = Icons.Default.Warning,
                                    title = strings.panicWipeButton,
                                    value = if (isIndonesian) "Hapus cepat semua pesan & jejak lokal" else "Instant wipe of local chats & traces",
                                    titleColor = IosSystemRed,
                                    iconTint = IosSystemRed,
                                    onClick = { showPanicDialog = true },
                                    modifier = Modifier.testTag("profile_panic_wipe_row")
                                )
                                HorizontalDivider(color = IosSystemRed.copy(alpha = 0.16f), thickness = 0.5.dp)
                                IosProfileMenuItem(
                                    icon = Icons.Default.AutoDelete,
                                    title = strings.clearLocalData,
                                    value = if (isIndonesian) "Reset database & cache perangkat" else "Reset local database & cache",
                                    titleColor = IosSystemRed,
                                    iconTint = IosSystemRed,
                                    onClick = { showResetDialog = true },
                                    modifier = Modifier.testTag("profile_clear_local_data_row")
                                )
                                HorizontalDivider(color = IosSystemRed.copy(alpha = 0.16f), thickness = 0.5.dp)
                                IosProfileMenuItem(
                                    icon = Icons.Default.DeleteForever,
                                    title = strings.deleteAccountPermanent,
                                    value = strings.delete,
                                    titleColor = IosSystemRed,
                                    valueColor = IosSystemRed.copy(alpha = 0.85f),
                                    iconTint = IosSystemRed,
                                    onClick = { showDeleteAccountDialog = true },
                                    modifier = Modifier.testTag("profile_delete_account_row")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Footer: Powered by Circle Mesh Technology
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "FiChat v${com.visentastudio.fichat.BuildConfig.VERSION_NAME}",
                            style = FiTypography.bodySmall,
                            color = FiSecondaryText,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = com.visentastudio.fichat.ui.localization.LocalExtraUiStrings.current.poweredByTagline,
                            style = FiTypography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = IosSystemBlue,
                            fontSize = 13.sp,
                            letterSpacing = 0.3.sp
                        )
                    }

                    Spacer(modifier = Modifier.navigationBarsPadding().height(96.dp))
                }
            }
        }
    }

    // Dialogs
    if (showUserGuideDialog) {
        IosUserGuideDialog(onDismissRequest = { showUserGuideDialog = false })
    }

    if (showFaqDialog) {
        IosFaqDialog(onDismissRequest = { showFaqDialog = false })
    }

    if (showReportBugDialog) {
        IosReportBugDialog(onDismissRequest = { showReportBugDialog = false })
    }

    if (showPrivacyPolicyDialog) {
        IosPrivacyPolicyDialog(onDismissRequest = { showPrivacyPolicyDialog = false })
    }

    if (showTermsDialog) {
        IosTermsOfServiceDialog(onDismissRequest = { showTermsDialog = false })
    }

    if (showThemePickerDialog) {
        com.visentastudio.fichat.ui.tools.OutdoorThemePickerDialog(
            currentPref = darkModePref,
            isPremium = isPremium,
            onSelectTheme = { pref ->
                viewModel.updateDarkModePref(pref)
            },
            onRequirePremium = {
                onOpenPaywall(psProfile.proGateNotice)
            },
            onDismiss = { showThemePickerDialog = false }
        )
    }

    // Language Picker Dialog
    if (showLanguageDialog) {
        LanguagePickerDialog(
            selectedLanguageCode = appLanguage,
            onSelectLanguage = { code ->
                viewModel.updateAppLanguage(code)
                LanguageManager.applyLocale(code)
            },
            onDismissRequest = { showLanguageDialog = false }
        )
    }

    // Dialogs
    if (showEditDialog) {
        val currentEffectivePhoto = userProfile.photoUrl?.takeIf { it.isNotBlank() }
            ?: if (isGoogleLinked) firebaseUser?.photoUrl?.toString() else null
        IosEditProfileDialog(
            currentName = userProfile.name,
            currentUsername = userProfile.username.removePrefix("@"),
            currentPhotoUrl = currentEffectivePhoto,
            hasCustomPhoto = userProfile.photoUrl?.startsWith("data:image/", ignoreCase = true) == true,
            fallbackPhotoUrl = if (isGoogleLinked) firebaseUser?.photoUrl?.toString() else null,
            uid = userProfile.id,
            isIndonesian = isIndonesian,
            onDismissRequest = { showEditDialog = false },
            onSave = { name, username, updatedPhotoUrl ->
                viewModel.updateProfileWithCheck(name, username, updatedPhotoUrl) { success, errorMessage ->
                    if (success) {
                        showEditDialog = false
                        Toast.makeText(context, strings.profileSaved, Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, errorMessage ?: "Error", Toast.LENGTH_LONG).show()
                    }
                }
            }
        )
    }

    if (showResetDialog) {
        IosResetConfirmationDialog(
            onDismissRequest = { showResetDialog = false },
            onConfirmReset = {
                viewModel.resetData()
                showResetDialog = false
                Toast.makeText(context, strings.localDataCleared, Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showPanicDialog) {
        PanicWipeDialog(
            onDismissRequest = { showPanicDialog = false },
            onConfirmWipe = {
                viewModel.executePanicWipe()
                showPanicDialog = false
                Toast.makeText(context, strings.panicWipeDone, Toast.LENGTH_LONG).show()
            }
        )
    }

    if (showPowerDialog) {
        IosSelectionDialog(
            title = strings.transmitPower,
            options = listOf(
                "HIGH" to strings.powerHigh,
                "BALANCED" to strings.powerBalanced,
                "LOW" to strings.powerLow
            ),
            selectedOption = meshTransmitPower,
            onDismissRequest = { showPowerDialog = false },
            onSelect = { power ->
                viewModel.updateMeshTransmitPower(power)
                showPowerDialog = false
            }
        )
    }

    if (showBatteryModeDialog) {
        IosSelectionDialog(
            title = strings.batteryMode,
            options = listOf(
                "HIGH_PERFORMANCE" to strings.batteryHighPerf,
                "BALANCED" to strings.batteryBalanced,
                "STEALTH" to strings.batteryStealth
            ),
            selectedOption = meshBatteryMode,
            onDismissRequest = { showBatteryModeDialog = false },
            onSelect = { mode ->
                viewModel.updateMeshBatteryMode(mode)
                showBatteryModeDialog = false
            }
        )
    }

    if (showAutoResponderDialog) {
        IosSingleInputDialog(
            initialValue = autoResponderMessage ?: "",
            onDismissRequest = { showAutoResponderDialog = false },
            onSave = { msg ->
                viewModel.updateAutoResponderMessage(msg.ifBlank { null })
                showAutoResponderDialog = false
            },
            title = strings.autoResponder,
            placeholder = strings.autoResponderHint
        )
    }

    if (showGpsIntervalDialog) {
        IosSelectionDialog(
            title = strings.gpsUpdateInterval,
            options = listOf(
                "1" to strings.everyMinutes.replace("%d", "1"),
                "5" to strings.everyMinutes.replace("%d", "5"),
                "15" to strings.everyMinutes.replace("%d", "15"),
                "30" to strings.everyMinutes.replace("%d", "30")
            ),
            selectedOption = gpsIntervalMinutes.toString(),
            onDismissRequest = { showGpsIntervalDialog = false },
            onSelect = { intervalStr ->
                viewModel.updateGpsInterval(intervalStr.toIntOrNull() ?: 5)
                showGpsIntervalDialog = false
            }
        )
    }

    if (showExpirationDialog) {
        IosSelectionDialog(
            title = strings.messageExpiration,
            options = listOf(
                "1" to strings.autoDeleteAfterDays.replace("%d", "1"),
                "3" to strings.autoDeleteAfterDays.replace("%d", "3"),
                "7" to strings.autoDeleteAfterDays.replace("%d", "7"),
                "30" to strings.autoDeleteAfterDays.replace("%d", "30"),
                "0" to strings.neverAutoDelete
            ),
            selectedOption = messageExpirationDays.toString(),
            onDismissRequest = { showExpirationDialog = false },
            onSelect = { daysStr ->
                viewModel.updateMessageExpiration(daysStr.toIntOrNull() ?: 7)
                showExpirationDialog = false
            }
        )
    }

    if (showSignOutDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = {
                Text(strings.signOutConfirmTitle, fontWeight = FontWeight.Bold, color = FiPrimary)
            },
            text = {
                Text(strings.signOutConfirmMsg, color = FiSecondaryText)
            },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        showSignOutDialog = false
                        viewModel.signOutAccount {
                            onGoogleSignOutCleanup()
                            Toast.makeText(context, strings.signedOutSuccess, Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text(strings.signOutAction, fontWeight = FontWeight.Bold, color = IosSystemRed)
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(
                    onClick = { showSignOutDialog = false }
                ) {
                    Text(strings.cancel, color = FiPrimary)
                }
            },
            containerColor = FiSurface
        )
    }

    if (showDeleteAccountDialog) {
        var isReauthenticating by remember { mutableStateOf(false) }

        fun executePermanentDelete(allowAutoReauth: Boolean) {
            viewModel.deleteAccount { result ->
                when (result) {
                    com.visentastudio.fichat.domain.repository.DeleteAccountResult.Success -> {
                        isReauthenticating = false
                        showDeleteAccountDialog = false
                        onGoogleSignOutCleanup()
                        Toast.makeText(context, strings.accountDeletedSuccess, Toast.LENGTH_LONG).show()
                    }
                    com.visentastudio.fichat.domain.repository.DeleteAccountResult.RequiresRecentLogin -> {
                        if (allowAutoReauth && onReauthenticateForDelete != null) {
                            isReauthenticating = true
                            val verifyToast = if (isIndonesian) {
                                "Verifikasi ulang akun Google untuk menyelesaikan penghapusan..."
                            } else {
                                "Verify your Google account to finish deleting..."
                            }
                            Toast.makeText(context, verifyToast, Toast.LENGTH_SHORT).show()
                            onReauthenticateForDelete.invoke { reauthOk, errMsg ->
                                isReauthenticating = false
                                if (reauthOk) {
                                    executePermanentDelete(allowAutoReauth = false)
                                } else {
                                    showDeleteAccountDialog = false
                                    val msg = errMsg?.takeIf { it.isNotBlank() }
                                        ?: deleteFeedbackStrings.requiresRecentLogin
                                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                }
                            }
                        } else {
                            isReauthenticating = false
                            showDeleteAccountDialog = false
                            Toast.makeText(context, deleteFeedbackStrings.requiresRecentLogin, Toast.LENGTH_LONG).show()
                        }
                    }
                    com.visentastudio.fichat.domain.repository.DeleteAccountResult.NetworkError -> {
                        isReauthenticating = false
                        showDeleteAccountDialog = false
                        Toast.makeText(context, deleteFeedbackStrings.networkError, Toast.LENGTH_LONG).show()
                    }
                    is com.visentastudio.fichat.domain.repository.DeleteAccountResult.Failed -> {
                        isReauthenticating = false
                        showDeleteAccountDialog = false
                        val msg = result.message?.takeIf { it.isNotBlank() }
                            ?.let { "${deleteFeedbackStrings.genericFailed} ($it)" }
                            ?: deleteFeedbackStrings.genericFailed
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                    }
                }
            }
        }

        val busy = isDeletingAccount || isReauthenticating
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { if (!busy) showDeleteAccountDialog = false },
            title = {
                Text(strings.deleteAccountPermanent, fontWeight = FontWeight.Bold, color = IosSystemRed)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        strings.deleteAccountConfirmMsg,
                        color = FiSecondaryText
                    )
                    if (busy) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            androidx.compose.material3.CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = IosSystemRed
                            )
                            Text(
                                text = deleteFeedbackStrings.deletingProgress,
                                color = FiPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            },
            confirmButton = {
                androidx.compose.material3.Button(
                    enabled = !busy,
                    onClick = { executePermanentDelete(allowAutoReauth = true) },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = IosSystemRed)
                ) {
                    Text(strings.deletePermanentAction, fontWeight = FontWeight.Bold, color = Color.White)
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(
                    enabled = !busy,
                    onClick = { showDeleteAccountDialog = false }
                ) {
                    Text(strings.cancel, color = FiPrimary)
                }
            },
            containerColor = FiSurface
        )
    }

    if (showExportBackupDialog) {
        var passphraseInput by remember { mutableStateOf("") }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showExportBackupDialog = false },
            title = {
                Text(
                    text = if (isIndonesian) "Ekspor Cadangan Terenkripsi" else "Export Encrypted Backup",
                    fontWeight = FontWeight.Bold,
                    color = FiPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isIndonesian) {
                            "Masukkan kata sandi (minimal 4 karakter) untuk mengenkripsi semua chat dan kontak lokal Anda."
                        } else {
                            "Enter a passphrase (minimum 4 characters) to encrypt all your local chats and contacts."
                        },
                        color = FiSecondaryText,
                        fontSize = 13.sp
                    )
                    androidx.compose.material3.OutlinedTextField(
                        value = passphraseInput,
                        onValueChange = { passphraseInput = it },
                        singleLine = true,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        label = {
                            Text(if (isIndonesian) "Kata Sandi Cadangan" else "Backup Passphrase")
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                androidx.compose.material3.Button(
                    enabled = passphraseInput.length >= 4,
                    onClick = {
                        pendingBackupPassphrase = passphraseInput
                        showExportBackupDialog = false
                        val dateTag = java.text.SimpleDateFormat("yyyyMMdd_HHmm", java.util.Locale.US)
                            .format(java.util.Date())
                        exportBackupLauncher.launch("fichat_backup_$dateTag.fcbak")
                    }
                ) {
                    Text(if (isIndonesian) "Simpan File" else "Save File")
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showExportBackupDialog = false }) {
                    Text(strings.cancel, color = FiPrimary)
                }
            },
            containerColor = FiSurface
        )
    }

    if (showRestoreBackupDialog) {
        var passphraseInput by remember { mutableStateOf("") }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = {
                if (!isProcessingBackup) {
                    showRestoreBackupDialog = false
                    pendingRestoreUri = null
                }
            },
            title = {
                Text(
                    text = if (isIndonesian) "Pulihkan Cadangan Terenkripsi" else "Restore Encrypted Backup",
                    fontWeight = FontWeight.Bold,
                    color = FiPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isIndonesian) {
                            "Masukkan kata sandi file cadangan untuk memulihkan riwayat chat dan kontak Anda."
                        } else {
                            "Enter the backup passphrase to decrypt and restore your chats and contacts."
                        },
                        color = FiSecondaryText,
                        fontSize = 13.sp
                    )
                    androidx.compose.material3.OutlinedTextField(
                        value = passphraseInput,
                        onValueChange = { passphraseInput = it },
                        singleLine = true,
                        enabled = !isProcessingBackup,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        label = {
                            Text(if (isIndonesian) "Kata Sandi Cadangan" else "Backup Passphrase")
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                androidx.compose.material3.Button(
                    enabled = passphraseInput.length >= 4 && !isProcessingBackup,
                    onClick = {
                        val targetUri = pendingRestoreUri ?: return@Button
                        val pwd = passphraseInput
                        isProcessingBackup = true
                        coroutineScope.launch {
                            val restored = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                try {
                                    val encoded = context.contentResolver.openInputStream(targetUri)
                                        ?.bufferedReader(Charsets.UTF_8)
                                        ?.use { it.readText() }
                                        ?.trim()
                                        ?: return@withContext false
                                    if (encoded.isBlank()) return@withContext false
                                    backupManager.restoreEncryptedBackup(encoded, pwd)
                                } catch (_: Exception) {
                                    false
                                }
                            }
                            isProcessingBackup = false
                            showRestoreBackupDialog = false
                            pendingRestoreUri = null
                            val msg = if (restored) {
                                if (isIndonesian) "Cadangan berhasil dipulihkan" else "Backup restored successfully"
                            } else {
                                if (isIndonesian) "Gagal memulihkan: kata sandi salah atau file rusak" else "Restore failed: wrong passphrase or invalid file"
                            }
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        }
                    }
                ) {
                    Text(if (isIndonesian) "Pulihkan" else "Restore")
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(
                    enabled = !isProcessingBackup,
                    onClick = {
                        showRestoreBackupDialog = false
                        pendingRestoreUri = null
                    }
                ) {
                    Text(strings.cancel, color = FiPrimary)
                }
            },
            containerColor = FiSurface
        )
    }
}

@Composable
private fun IosSectionTitle(
    title: String,
    color: Color = FiSecondaryText
) {
    Text(
        text = title,
        style = FiTypography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = color,
        fontSize = 11.sp,
        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
    )
}

@Composable
private fun ProfileSectionCard(
    cornerRadius: androidx.compose.ui.unit.Dp = 18.dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cornerRadius),
        color = FiSurface,
        border = BorderStroke(0.6.dp, FiBorder.copy(alpha = 0.65f)),
        shadowElevation = 0.dp,
        content = content
    )
}

@Composable
private fun ProfileSwitchItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color = FiPrimary,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    isLocked: Boolean = false,
    onRowClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onRowClick != null) Modifier.clickable { onRowClick() }
                else Modifier.clickable { onCheckedChange(!checked) }
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier.size(26.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    style = FiTypography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.5.sp,
                    color = FiPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isLocked) {
                    com.visentastudio.fichat.ui.subscription.PremiumLockBadge(
                        label = "PRO",
                        compact = true
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = IosSystemBlue
            )
        )
    }
}

@Composable
private fun IosProfileMenuItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    value: String,
    onClick: () -> Unit,
    titleColor: Color = FiPrimary,
    valueColor: Color = FiSecondaryText,
    iconTint: Color = FiPrimary,
    isLocked: Boolean = false,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier.size(26.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = FiTypography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = titleColor,
                    fontSize = 14.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = value,
                    style = FiTypography.bodySmall,
                    color = valueColor,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isLocked) {
                com.visentastudio.fichat.ui.subscription.PremiumLockBadge(
                    label = "PRO",
                    compact = true
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = FiSecondaryText.copy(alpha = 0.5f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun IosSelectionDialog(
    title: String,
    options: List<Pair<String, String>>,
    selectedOption: String,
    onDismissRequest: () -> Unit,
    onSelect: (String) -> Unit
) {
    Dialog(onDismissRequest = onDismissRequest) {
        SpringDialogContainer {
            Surface(
                modifier = Modifier
                    .width(300.dp)
                    .shadow(24.dp, RoundedCornerShape(20.dp))
                    .clip(RoundedCornerShape(20.dp))
                    .border(0.5.dp, FiBorder, RoundedCornerShape(20.dp)),
                color = FiSurface
            ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = title,
                    style = FiTypography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = FiPrimary,
                    fontSize = 17.sp
                )
                Spacer(modifier = Modifier.height(12.dp))

                options.forEach { (key, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(key) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedOption == key,
                            onClick = { onSelect(key) },
                            colors = RadioButtonDefaults.colors(selectedColor = IosSystemBlue)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = label,
                            style = FiTypography.bodyMedium,
                            fontSize = 13.sp,
                            color = FiPrimary
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun IosSingleInputDialog(
    initialValue: String,
    onDismissRequest: () -> Unit,
    onSave: (String) -> Unit,
    title: String = "Auto-Responder",
    placeholder: String = "Message for sender..."
) {
    val strings = LocalAppStrings.current
    var textValue by remember { mutableStateOf(initialValue) }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        SpringDialogContainer {
            Surface(
                modifier = Modifier
                    .widthIn(min = 280.dp, max = 320.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(0.5.dp, FiBorder, RoundedCornerShape(14.dp)),
                color = FiSurface
            ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = title,
                    style = FiTypography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = FiPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = strings.leaveEmptyToDisable,
                    style = FiTypography.bodySmall,
                    color = FiSecondaryText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = textValue,
                    onValueChange = { textValue = it },
                    placeholder = { Text(placeholder) },
                    singleLine = false,
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = IosSystemBlue,
                        unfocusedBorderColor = FiBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = FiBorder, thickness = 0.5.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onDismissRequest() }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(strings.cancel, color = IosSystemBlue, fontWeight = FontWeight.Normal)
                    }
                    Box(
                        modifier = Modifier
                            .width(0.5.dp)
                            .fillMaxHeight()
                            .background(FiBorder)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSave(textValue.trim()) }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(strings.save, color = IosSystemBlue, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun IosEditProfileDialog(
    currentName: String,
    currentUsername: String,
    currentPhotoUrl: String?,
    hasCustomPhoto: Boolean,
    fallbackPhotoUrl: String?,
    uid: String,
    isIndonesian: Boolean,
    onDismissRequest: () -> Unit,
    onSave: (String, String, String?) -> Unit
) {
    val strings = LocalAppStrings.current
    val maxNameLength = 25
    val maxUsernameLength = 15
    val context = LocalContext.current

    var editName by remember { mutableStateOf(currentName.take(maxNameLength)) }
    var editUsername by remember { mutableStateOf(currentUsername.removePrefix("@").take(maxUsernameLength)) }
    var previewPhotoUrl by remember { mutableStateOf(currentPhotoUrl) }
    // null = unchanged, "" = reset custom photo, non-blank = newly chosen data URI
    var pendingPhotoChange by remember { mutableStateOf<String?>(null) }

    val avatarPickerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val encoded = com.visentastudio.fichat.ui.tools.ImageUtils.uriToAvatarDataUri(context, uri)
            if (encoded != null) {
                previewPhotoUrl = encoded
                pendingPhotoChange = encoded
            } else {
                val failMsg = if (isIndonesian) "Gagal memproses foto profil" else "Failed to process profile photo"
                Toast.makeText(context, failMsg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val isNameValid = editName.trim().length in 2..maxNameLength
    val isUsernameValid = editUsername.trim().length in 3..maxUsernameLength
    val isValid = isNameValid && isUsernameValid

    Dialog(onDismissRequest = onDismissRequest) {
        SpringDialogContainer {
            Surface(
                modifier = Modifier
                    .width(310.dp)
                    .shadow(24.dp, RoundedCornerShape(20.dp))
                    .clip(RoundedCornerShape(20.dp))
                    .border(0.5.dp, FiBorder, RoundedCornerShape(20.dp)),
                color = FiSurface
            ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = strings.editProfile,
                        style = FiTypography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = FiPrimary,
                        fontSize = 17.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // Custom Profile Photo Picker (Zero-permission Android Photo Picker)
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clickable {
                                avatarPickerLauncher.launch(
                                    androidx.activity.result.PickVisualMediaRequest(
                                        androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly
                                    )
                                )
                            }
                            .testTag("edit_profile_pick_photo_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        UserAvatar(
                            name = editName.ifBlank { currentName },
                            avatarUrl = previewPhotoUrl,
                            identifier = uid,
                            modifier = Modifier.size(72.dp),
                            fontSize = 28.sp
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(IosSystemBlue)
                                .border(2.dp, FiSurface, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = if (isIndonesian) "Ganti Foto" else "Change Photo",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isIndonesian) "Ganti Foto" else "Change Photo",
                            color = IosSystemBlue,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    avatarPickerLauncher.launch(
                                        androidx.activity.result.PickVisualMediaRequest(
                                            androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly
                                        )
                                    )
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("edit_profile_change_photo_text")
                        )
                        if (hasCustomPhoto || (!pendingPhotoChange.isNullOrBlank())) {
                            Text(
                                text = if (isIndonesian) "Hapus Foto" else "Reset Photo",
                                color = IosSystemRed,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable {
                                        previewPhotoUrl = fallbackPhotoUrl
                                        pendingPhotoChange = ""
                                    }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                    .testTag("edit_profile_reset_photo_text")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable {
                            val displayUid = com.visentastudio.fichat.domain.model.formatDisplayUid(uid)
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                            val clip = android.content.ClipData.newPlainText("UID", displayUid)
                            clipboard?.setPrimaryClip(clip)
                            Toast.makeText(context, "${strings.copied}: $displayUid", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Text(
                            text = "UID: ${com.visentastudio.fichat.domain.model.formatDisplayUid(uid)} (${strings.permanentUid})",
                            style = FiTypography.bodySmall,
                            color = FiSecondaryText,
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = strings.copyText,
                            tint = IosSystemBlue,
                            modifier = Modifier.size(11.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Column(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = editName,
                            onValueChange = { input ->
                                if (input.length <= maxNameLength) editName = input
                            },
                            label = { Text(strings.displayNameLabel) },
                            singleLine = true,
                            isError = !isNameValid && editName.isNotBlank(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = IosSystemBlue,
                                unfocusedBorderColor = FiBorder,
                                errorBorderColor = IosSystemRed
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Column(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = editUsername,
                            onValueChange = { input ->
                                val clean = input.removePrefix("@")
                                    .filter { c -> c.isLetterOrDigit() || c == '_' }
                                    .lowercase()
                                if (clean.length <= maxUsernameLength) editUsername = clean
                            },
                            label = { Text(strings.usernameHandleLabel) },
                            prefix = { Text("@") },
                            singleLine = true,
                            isError = !isUsernameValid && editUsername.isNotBlank(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = IosSystemBlue,
                                unfocusedBorderColor = FiBorder,
                                errorBorderColor = IosSystemRed
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                HorizontalDivider(color = FiBorder, thickness = 0.5.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onDismissRequest() }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = strings.cancel, color = IosSystemBlue, fontWeight = FontWeight.Normal)
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(enabled = isValid) {
                                if (isValid) onSave(editName.trim(), editUsername.trim(), pendingPhotoChange)
                            }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.save,
                            color = if (isValid) IosSystemBlue else FiSecondaryText,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun IosResetConfirmationDialog(
    onDismissRequest: () -> Unit,
    onConfirmReset: () -> Unit
) {
    val strings = LocalAppStrings.current
    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            modifier = Modifier
                .width(300.dp)
                .shadow(24.dp, RoundedCornerShape(20.dp))
                .clip(RoundedCornerShape(20.dp))
                .border(0.5.dp, FiBorder, RoundedCornerShape(20.dp)),
            color = FiSurface
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = strings.clearLocalData,
                        style = FiTypography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = FiPrimary,
                        fontSize = 17.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = strings.clearLocalDataDesc,
                        style = FiTypography.bodySmall,
                        color = FiSecondaryText,
                        textAlign = TextAlign.Center,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }

                HorizontalDivider(color = FiBorder, thickness = 0.5.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onDismissRequest() }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = strings.cancel, color = IosSystemBlue, fontWeight = FontWeight.Normal)
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onConfirmReset() }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = strings.deleteDataAction, color = IosSystemRed, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}


@Composable
private fun PanicWipeDialog(
    onDismissRequest: () -> Unit,
    onConfirmWipe: () -> Unit
) {
    val strings = LocalAppStrings.current
    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            modifier = Modifier
                .width(310.dp)
                .shadow(24.dp, RoundedCornerShape(20.dp))
                .clip(RoundedCornerShape(20.dp))
                .border(0.5.dp, FiBorder, RoundedCornerShape(20.dp)),
            color = FiSurface
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = strings.panicWipeTitle,
                        tint = IosSystemRed,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = strings.panicWipeTitle,
                        style = FiTypography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = IosSystemRed,
                        fontSize = 18.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = strings.panicWipeDesc,
                        style = FiTypography.bodySmall,
                        color = FiPrimary,
                        textAlign = TextAlign.Center,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }

                HorizontalDivider(color = FiBorder, thickness = 0.5.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onDismissRequest() }
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = strings.cancel, color = IosSystemBlue, fontWeight = FontWeight.Normal, fontSize = 16.sp)
                    }

                    // Vertical Divider
                    Box(modifier = Modifier.width(0.5.dp).fillMaxHeight().background(FiBorder))

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onConfirmWipe() }
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = strings.wipeAllDataAction, color = IosSystemRed, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun IosPrivacyPolicyDialog(
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .shadow(24.dp, RoundedCornerShape(20.dp))
                .clip(RoundedCornerShape(20.dp))
                .border(0.5.dp, FiBorder, RoundedCornerShape(20.dp)),
            color = FiSurface
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.Start
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = com.visentastudio.fichat.ui.localization.LocalExtraUiStrings.current.privacyPolicyTitle,
                        style = FiTypography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = FiPrimary,
                        fontSize = 18.sp
                    )
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = LocalAppStrings.current.close,
                        tint = FiSecondaryText,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(22.dp)
                            .clickable { onDismissRequest() }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = FiBorder, thickness = 0.5.dp)
                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    modifier = Modifier
                        .height(340.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text("Last Updated: May 2024", fontSize = 11.sp, color = FiSecondaryText, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))

                    Text("1. Zero Personal Data Collection", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = FiPrimary)
                    Text(
                        "FiChat is built on Circle Mesh Technology. We do not track, collect, store, or sell your personal data, phone number, email address, contacts, or real identity. Your communication belongs solely to you.",
                        fontSize = 12.sp, color = FiSecondaryText, lineHeight = 16.sp
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("2. End-to-End Encryption (E2EE)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = FiPrimary)
                    Text(
                        "All direct private messages are encrypted locally on your device using Curve25519 and AES-256 GCM algorithms before transmission over BLE Mesh. Intermediate relay nodes pass encrypted ciphertexts and cannot read message contents.",
                        fontSize = 12.sp, color = FiSecondaryText, lineHeight = 16.sp
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("3. Off-Grid Local Storage", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = FiPrimary)
                    Text(
                        "All chat history, user profiles, and cryptographic keypairs reside strictly in your phone's encrypted local database. You can purge local data anytime using the 'Clear All Message History' or 'Panic Wipe' features.",
                        fontSize = 12.sp, color = FiSecondaryText, lineHeight = 16.sp
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("4. Location & Sensor Processing", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = FiPrimary)
                    Text(
                        "GPS location, altimeter, and compass data are processed on-device for off-grid maps and SOS Emergency Beacon broadcasts. Location sharing is disabled by default and fully controlled by your privacy settings.",
                        fontSize = 12.sp, color = FiSecondaryText, lineHeight = 16.sp
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("5. Optional Cloud Integration", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = FiPrimary)
                    Text(
                        "Optional public cloud channels utilize Firebase Anonymous Authentication without requesting or storing any personal credentials.",
                        fontSize = 12.sp, color = FiSecondaryText, lineHeight = 16.sp
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(IosSystemBlue)
                        .clickable { 
                            openWebUrl(context, "https://circlemesh.site/fichatprivacy")
                            onDismissRequest() 
                        }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(com.visentastudio.fichat.ui.localization.LocalExtraUiStrings.current.openOnlinePolicy, color = FiButtonContent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
private fun IosTermsOfServiceDialog(
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .shadow(24.dp, RoundedCornerShape(20.dp))
                .clip(RoundedCornerShape(20.dp))
                .border(0.5.dp, FiBorder, RoundedCornerShape(20.dp)),
            color = FiSurface
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.Start
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = com.visentastudio.fichat.ui.localization.LocalExtraUiStrings.current.termsOfServiceTitle,
                        style = FiTypography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = FiPrimary,
                        fontSize = 18.sp
                    )
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = LocalAppStrings.current.close,
                        tint = FiSecondaryText,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(22.dp)
                            .clickable { onDismissRequest() }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = FiBorder, thickness = 0.5.dp)
                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    modifier = Modifier
                        .height(340.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text("Effective Date: May 2024", fontSize = 11.sp, color = FiSecondaryText, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))

                    Text("1. Acceptance of Terms", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = FiPrimary)
                    Text(
                        "By downloading, installing, or using FiChat powered by Circle Mesh Technology, you accept and agree to be bound by these Terms of Service.",
                        fontSize = 12.sp, color = FiSecondaryText, lineHeight = 16.sp
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("2. Emergency SOS Beacon Disclaimer", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = FiPrimary)
                    Text(
                        "FiChat's SOS Emergency Beacon, Morse Strobe, and Mountain Siren are designed to assist peer-to-peer field communication. They do NOT replace official Search and Rescue (SAR) or 911/emergency services where available. Users should always carry official safety equipment.",
                        fontSize = 12.sp, color = FiSecondaryText, lineHeight = 16.sp
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("3. Acceptable Use Policy", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = FiPrimary)
                    Text(
                        "You agree not to use FiChat to transmit illegal content, execute malicious network flooding, or attempt to compromise local Mesh network nodes.",
                        fontSize = 12.sp, color = FiSecondaryText, lineHeight = 16.sp
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("4. Intellectual Property", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = FiPrimary)
                    Text(
                        "FiChat and Circle Mesh Technology algorithms, protocols, software design, and trademarks belong exclusively to Visenta Studio.",
                        fontSize = 12.sp, color = FiSecondaryText, lineHeight = 16.sp
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("5. Limitation of Liability", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = FiPrimary)
                    Text(
                        "FiChat is provided 'as is' without warranties of any kind. Visenta Studio shall not be liable for signal interference, off-grid coverage limits, or hardware limitations during field operations.",
                        fontSize = 12.sp, color = FiSecondaryText, lineHeight = 16.sp
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(IosSystemBlue)
                        .clickable { 
                            openWebUrl(context, "https://circlemesh.site/fichatterms")
                            onDismissRequest() 
                        }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(com.visentastudio.fichat.ui.localization.LocalExtraUiStrings.current.openOnlineTerms, color = FiButtonContent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
    }
}

private fun openWebUrl(
    context: Context,
    url: String,
    errorMessage: String = com.visentastudio.fichat.ui.localization.commonUiStringsFor(com.visentastudio.fichat.ui.localization.LanguageManager.SYSTEM_CODE).browserOpenError
) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, errorMessage, Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun IosUserGuideDialog(
    onDismissRequest: () -> Unit
) {
    val helpStrings = com.visentastudio.fichat.ui.localization.LocalHelpContentStrings.current
    val categories = helpStrings.guideCategories
    var selectedCategoryIndex by remember { mutableIntStateOf(0) }
    val safeIndex = selectedCategoryIndex.coerceIn(0, (categories.size - 1).coerceAtLeast(0))

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismissRequest,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(FiBackground)
                .statusBarsPadding()
                .navigationBarsPadding(),
            color = FiBackground
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = null,
                            tint = IosSystemBlue,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = helpStrings.guideDialogTitle,
                            style = FiTypography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = FiPrimary
                        )
                    }

                    IconButton(
                        onClick = onDismissRequest
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(FiSurfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = helpStrings.closeLabel,
                                tint = FiPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Horizontal Category Chips
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    itemsIndexed(categories) { index, cat ->
                        val isSelected = safeIndex == index
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isSelected) IosSystemBlue else FiSurface)
                                .border(0.5.dp, if (isSelected) IosSystemBlue else FiBorder, RoundedCornerShape(16.dp))
                                .clickable { selectedCategoryIndex = index }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = cat.label,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else FiPrimary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Scrollable Content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    categories.getOrNull(safeIndex)?.articles?.forEach { article ->
                        GuideCard(
                            title = article.title,
                            content = article.content
                        )
                    }
                    Spacer(modifier = Modifier.height(30.dp))
                }
            }
        }
    }
}

@Composable
private fun GuideCard(
    title: String,
    content: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp)),
        color = FiSurface
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = title,
                style = FiTypography.titleMedium,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = FiPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = content,
                style = FiTypography.bodySmall,
                color = FiSecondaryText,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
        }
    }
}

@Composable
private fun IosFaqDialog(
    onDismissRequest: () -> Unit
) {
    val helpStrings = com.visentastudio.fichat.ui.localization.LocalHelpContentStrings.current
    val faqs = helpStrings.faqs
    var expandedIndex by remember { mutableIntStateOf(0) }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismissRequest,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(FiBackground)
                .statusBarsPadding()
                .navigationBarsPadding(),
            color = FiBackground
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.HelpOutline,
                            contentDescription = null,
                            tint = IosSystemBlue,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = helpStrings.faqDialogTitle,
                            style = FiTypography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = FiPrimary
                        )
                    }

                    IconButton(onClick = onDismissRequest) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(FiSurfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = helpStrings.closeLabel,
                                tint = FiPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    faqs.forEachIndexed { index, entry ->
                        val isExpanded = expandedIndex == index
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(1.dp, RoundedCornerShape(16.dp))
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { expandedIndex = if (isExpanded) -1 else index },
                            color = FiSurface
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = entry.question,
                                        style = FiTypography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = FiPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = null,
                                        tint = FiSecondaryText,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                androidx.compose.animation.AnimatedVisibility(visible = isExpanded) {
                                    Column {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = entry.answer,
                                            style = FiTypography.bodySmall,
                                            color = FiSecondaryText,
                                            fontSize = 13.sp,
                                            lineHeight = 19.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(30.dp))
                }
            }
        }
    }
}

@Composable
private fun IosReportBugDialog(
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val commonStrings = com.visentastudio.fichat.ui.localization.LocalCommonUiStrings.current
    val extraStrings = com.visentastudio.fichat.ui.localization.LocalExtraUiStrings.current
    var selectedCategory by remember { mutableStateOf("Bluetooth Mesh") }
    var bugDescription by remember { mutableStateOf("") }

    val categories = listOf("Bluetooth Mesh", "Walkie-Talkie Audio", "Maps & GPS", "Chat & Media", "Other")

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .shadow(20.dp, RoundedCornerShape(20.dp))
                .clip(RoundedCornerShape(20.dp))
                .border(0.5.dp, FiBorder, RoundedCornerShape(20.dp)),
            color = FiSurface
        ) {
            Column(
                modifier = Modifier.padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.BugReport,
                            contentDescription = null,
                            tint = IosSystemBlue,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = extraStrings.reportBugTitle,
                            style = FiTypography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = FiPrimary,
                            fontSize = 17.sp
                        )
                    }

                    IconButton(
                        onClick = onDismissRequest
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = LocalAppStrings.current.close,
                            tint = FiSecondaryText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = extraStrings.issueCategoryLabel,
                    style = FiTypography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = FiSecondaryText,
                    fontSize = 11.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categories) { cat ->
                        val isSelected = selectedCategory == cat
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) IosSystemBlue else FiSurfaceVariant)
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = cat,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else FiPrimary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = extraStrings.bugDescLabel,
                    style = FiTypography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = FiSecondaryText,
                    fontSize = 11.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = bugDescription,
                    onValueChange = { bugDescription = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp),
                    placeholder = {
                        Text(extraStrings.bugDescPlaceholder, fontSize = 12.sp, color = FiSecondaryText)
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = IosSystemBlue,
                        unfocusedBorderColor = FiBorder
                    ),
                    maxLines = 4
                )

                Spacer(modifier = Modifier.height(16.dp))

                androidx.compose.material3.Button(
                    onClick = {
                        val bodyText = """
                            FiChat Version: v${com.visentastudio.fichat.BuildConfig.VERSION_NAME} (Build ${com.visentastudio.fichat.BuildConfig.VERSION_CODE})
                            Device: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}
                            Android Version: ${android.os.Build.VERSION.RELEASE} (SDK ${android.os.Build.VERSION.SDK_INT})
                            Category: $selectedCategory
                            
                            Issue Description:
                            ${bugDescription.ifBlank { "No detailed description provided." }}
                        """.trimIndent()

                        try {
                            val intent = Intent(Intent.ACTION_SENDTO).apply {
                                data = Uri.parse("mailto:visentastudio@gmail.com")
                                putExtra(Intent.EXTRA_SUBJECT, "FiChat v${com.visentastudio.fichat.BuildConfig.VERSION_NAME} Bug Report: $selectedCategory")
                                putExtra(Intent.EXTRA_TEXT, bodyText)
                            }
                            context.startActivity(intent)
                            onDismissRequest()
                        } catch (_: Exception) {
                            Toast.makeText(context, commonStrings.noEmailClient, Toast.LENGTH_SHORT).show()
                            openWebUrl(context, "https://circlemesh.site/contact", commonStrings.browserOpenError)
                            onDismissRequest()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = FiButtonContainer,
                        contentColor = FiButtonContent
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.BugReport,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = extraStrings.sendReportEmail,
                        style = FiTypography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                androidx.compose.material3.TextButton(
                    onClick = {
                        openWebUrl(context, "https://circlemesh.site/contact")
                        onDismissRequest()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = extraStrings.openOnlineSupport,
                        style = FiTypography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = IosSystemBlue,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

