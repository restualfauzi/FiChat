package com.visentastudio.fichat.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.visentastudio.fichat.ui.theme.FiBackground
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSurface
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.visentastudio.fichat.ui.chat.ChatScreen
import com.visentastudio.fichat.ui.chat.ChatViewModel
import com.visentastudio.fichat.ui.chat.ContactListScreen
import com.visentastudio.fichat.ui.chat.ContactListViewModel
import com.visentastudio.fichat.ui.chat.PrivateChatScreen
import com.visentastudio.fichat.ui.community.ActiveUsersScreen
import com.visentastudio.fichat.ui.community.CommunityViewModel
import com.visentastudio.fichat.ui.components.FiChatBottomNavigation
import com.visentastudio.fichat.ui.maps.MapsScreen
import com.visentastudio.fichat.ui.maps.MapsViewModel
import com.visentastudio.fichat.ui.navigation.BottomNavItem
import com.visentastudio.fichat.ui.navigation.Screen
import com.visentastudio.fichat.ui.profile.ProfileScreen
import com.visentastudio.fichat.ui.profile.ProfileViewModel
import com.visentastudio.fichat.ui.tools.ToolsScreen
import com.visentastudio.fichat.ui.tools.ToolsViewModel

@Composable
fun MainScreen(
    mainViewModel: MainViewModel,
    chatViewModel: ChatViewModel,
    mapsViewModel: MapsViewModel,
    toolsViewModel: ToolsViewModel,
    profileViewModel: ProfileViewModel,
    contactListViewModel: ContactListViewModel,
    communityViewModel: CommunityViewModel,
    repository: com.visentastudio.fichat.domain.repository.MeshRepository? = null,
    cloudRepository: com.visentastudio.fichat.data.repository.CloudRepository = remember { com.visentastudio.fichat.data.repository.CloudRepository() },
    onGoogleSignIn: () -> Unit = {},
    onReauthenticateForDelete: (((Boolean, String?) -> Unit) -> Unit)? = null,
    onGoogleSignOutCleanup: () -> Unit = {},
    playInAppUpdateManager: com.visentastudio.fichat.data.update.PlayInAppUpdateManager? = null,
    onStartPlayUpdate: (preferImmediate: Boolean) -> Unit = {},
    onCheckPlayUpdate: (() -> Unit)? = null
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: BottomNavItem.Chat.route

    val activeSosMessage by mainViewModel.activeSosMessage.collectAsState()
    val appUpdateInfo by mainViewModel.appUpdateInfo.collectAsState()
    val appLanguage by profileViewModel.appLanguage.collectAsState()
    val offlineAiViewModel: com.visentastudio.fichat.ui.ai.OfflineAiViewModel =
        androidx.lifecycle.viewmodel.compose.viewModel()
    val offlineAiUiState by offlineAiViewModel.uiState.collectAsState()
    var dismissUpdateDialog by remember { mutableStateOf(false) }
    val playUpdateStateFlow = remember(playInAppUpdateManager) { playInAppUpdateManager?.state }
    val playUpdateState = playUpdateStateFlow?.collectAsStateWithLifecycle()?.value
        ?: com.visentastudio.fichat.data.update.PlayUpdateState.Idle
    val playUpdateDismissedFlow = remember(playInAppUpdateManager) { playInAppUpdateManager?.dismissedInSession }
    val playUpdateDismissed = playUpdateDismissedFlow?.collectAsStateWithLifecycle()?.value ?: false
    val inAppUpdateStrings = remember(appLanguage) {
        com.visentastudio.fichat.ui.localization.inAppUpdateStringsFor(appLanguage)
    }

    androidx.compose.runtime.LaunchedEffect(mainViewModel) {
        kotlinx.coroutines.delay(500L)
        mainViewModel.enableDeferredCloudServices()
    }

    androidx.compose.runtime.LaunchedEffect(playInAppUpdateManager) {
        kotlinx.coroutines.delay(900L)
        playInAppUpdateManager?.checkForUpdate(isManual = false)
    }

    val appContext = LocalContext.current.applicationContext
    val billingManager = remember(appContext) {
        com.visentastudio.fichat.data.billing.FiChatBillingManager(
            context = appContext,
            preferencesRepository = com.visentastudio.fichat.data.local.preference.UserPreferencesRepository(appContext)
        )
    }
    DisposableEffect(billingManager) {
        onDispose { billingManager.release() }
    }
    val billingState by billingManager.uiState.collectAsStateWithLifecycle()
    val rewardedAdManager = remember(appContext) {
        com.visentastudio.fichat.data.ads.FiChatRewardedAdManager(appContext)
    }
    val rewardedAdState by rewardedAdManager.state.collectAsStateWithLifecycle()
    val rewardedStrings = remember(appLanguage) {
        com.visentastudio.fichat.ui.localization.rewardedAdStringsFor(appLanguage)
    }
    val subStrings = remember(appLanguage) {
        com.visentastudio.fichat.ui.subscription.subscriptionStringsFor(appLanguage)
    }
    var showPaywall by remember { mutableStateOf(false) }
    var paywallHighlightNotice by remember { mutableStateOf<String?>(null) }
    val openPaywall: (String?) -> Unit = { notice ->
        billingManager.clearStatusMessage()
        billingManager.connectAndSync()
        if (billingState.canWatchRewardedAd) {
            rewardedAdManager.initializeAndPreload()
        }
        paywallHighlightNotice = notice
        showPaywall = true
    }

    val proStore = remember(appContext) { com.visentastudio.fichat.data.pro.ProFeaturesStore(appContext) }
    val hikingStore = remember(appContext) { com.visentastudio.fichat.ui.tools.HikingDataStore(appContext) }
    val repeaterConfig by proStore.repeaterConfigFlow.collectAsStateWithLifecycle()
    val checkInState by hikingStore.checkInStateFlow.collectAsStateWithLifecycle()
    val isSirenActiveGlobal by toolsViewModel.isEmergencySirenActive.collectAsStateWithLifecycle()
    val proStringsGlobal = com.visentastudio.fichat.ui.localization.LocalProFeaturesStrings.current
    val hikingStringsGlobal = com.visentastudio.fichat.ui.localization.LocalHikingStrings.current
    var lastFiredCheckInTarget by remember { mutableStateOf(0L) }

    androidx.compose.runtime.LaunchedEffect(repeaterConfig, billingState.isPremium) {
        if (!billingState.isPremium || !repeaterConfig.enabled) {
            com.visentastudio.fichat.data.worker.BackgroundSafetyScheduler.cancelRepeaterWork(appContext)
            return@LaunchedEffect
        }
        com.visentastudio.fichat.data.worker.BackgroundSafetyScheduler.syncRepeaterWork(appContext, repeaterConfig)
        val intervalMs = repeaterConfig.intervalMinutes.coerceAtLeast(1) * 60_000L
        while (true) {
            val lastSent = proStore.getLastRepeaterSentMs()
            val elapsed = System.currentTimeMillis() - lastSent
            val waitMs = if (lastSent > 0L && elapsed < intervalMs) {
                (intervalMs - elapsed).coerceAtLeast(1000L)
            } else {
                intervalMs
            }
            kotlinx.coroutines.delay(waitMs)
            val now = System.currentTimeMillis()
            val refreshedLast = proStore.getLastRepeaterSentMs()
            if (refreshedLast == 0L || (now - refreshedLast) >= (intervalMs - 10_000L)) {
                proStore.markRepeaterSent(now)
                val msg = repeaterConfig.message.trim().ifBlank { proStringsGlobal.repDefaultMessage }
                toolsViewModel.broadcastOfflineDrop(
                    msg,
                    com.visentastudio.fichat.domain.model.MessageType.TEXT
                )
            }
        }
    }

    androidx.compose.runtime.LaunchedEffect(checkInState.targetEpochMs, checkInState.autoSos, billingState.isPremium) {
        val target = checkInState.targetEpochMs
        if (target <= 0L) {
            lastFiredCheckInTarget = 0L
            com.visentastudio.fichat.data.worker.BackgroundSafetyScheduler.cancelCheckInWork(appContext)
            return@LaunchedEffect
        }
        com.visentastudio.fichat.data.worker.BackgroundSafetyScheduler.syncCheckInWork(appContext, target)
        val waitMs = target - System.currentTimeMillis()
        if (waitMs > 0L) {
            kotlinx.coroutines.delay(waitMs)
        }
        if (lastFiredCheckInTarget != target && hikingStore.getLastFiredCheckInTarget() != target) {
            lastFiredCheckInTarget = target
            hikingStore.markCheckInFired(target)
            if (checkInState.autoSos) {
                val (lat, lon) = com.visentastudio.fichat.ui.tools.getBestLastKnownLocation(appContext)
                val batt = com.visentastudio.fichat.ui.tools.getBatteryLevel(appContext)
                val medTag = if (billingState.isPremium) {
                    proStore.loadMedicalProfile().takeIf { it.includeInSos }?.toCompactSosTag().orEmpty()
                } else ""
                toolsViewModel.broadcastSosBeacon(batt, lat, lon, true, medTag)
            }
            if (!isSirenActiveGlobal) {
                toolsViewModel.toggleEmergencySiren()
            }
            android.widget.Toast.makeText(
                appContext,
                hikingStringsGlobal.checkInAlertSentToast,
                android.widget.Toast.LENGTH_LONG
            ).show()
        }
    }

    val hasActivePlayUpdate = playUpdateState is com.visentastudio.fichat.data.update.PlayUpdateState.UpdateAvailable ||
        playUpdateState is com.visentastudio.fichat.data.update.PlayUpdateState.Downloading ||
        playUpdateState is com.visentastudio.fichat.data.update.PlayUpdateState.Downloaded

    if (appUpdateInfo != null && !dismissUpdateDialog && !hasActivePlayUpdate) {
        com.visentastudio.fichat.ui.components.IosAppUpdateDialog(
            updateInfo = appUpdateInfo!!,
            onDismissRequest = { dismissUpdateDialog = true }
        )
    }

    val showBottomBar = currentRoute in BottomNavItem.items.map { it.route }

    val pagerState = rememberPagerState(pageCount = { 5 })
    val coroutineScope = rememberCoroutineScope()

    val currentTabRoute = when (pagerState.currentPage) {
        0 -> BottomNavItem.Chat.route
        1 -> BottomNavItem.ActiveUsers.route
        2 -> BottomNavItem.Maps.route
        3 -> BottomNavItem.Tools.route
        4 -> BottomNavItem.Profile.route
        else -> BottomNavItem.Chat.route
    }

    val activeNavRoute = if (currentRoute in BottomNavItem.items.map { it.route }) currentTabRoute else currentRoute

    var isNavbarVisible by remember { mutableStateOf(true) }

    androidx.compose.runtime.LaunchedEffect(pagerState.currentPage, currentRoute) {
        isNavbarVisible = true
    }

    val offlineAiStrings = remember(appLanguage) {
        com.visentastudio.fichat.ui.ai.offlineAiStringsFor(appLanguage)
    }

    // Root container allows content to flow smoothly behind the translucent floating navbar
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FiBackground)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (showBottomBar) {
                        Modifier.windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                        )
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = BottomNavItem.Chat.route,
                    enterTransition = {
                        slideInHorizontally(
                            initialOffsetX = { it / 5 },
                            animationSpec = tween(260, easing = FastOutSlowInEasing)
                        ) + fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing))
                    },
                    exitTransition = {
                        scaleOut(
                            targetScale = 0.96f,
                            animationSpec = tween(240, easing = FastOutSlowInEasing)
                        ) + fadeOut(animationSpec = tween(200, easing = FastOutSlowInEasing))
                    },
                    popEnterTransition = {
                        scaleIn(
                            initialScale = 0.96f,
                            animationSpec = tween(240, easing = FastOutSlowInEasing)
                        ) + fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing))
                    },
                    popExitTransition = {
                        slideOutHorizontally(
                            targetOffsetX = { it / 4 },
                            animationSpec = tween(240, easing = FastOutSlowInEasing)
                        ) + fadeOut(animationSpec = tween(200, easing = FastOutSlowInEasing))
                    }
                ) {
                    composable(BottomNavItem.Chat.route) {
                        HorizontalPager(
                            state = pagerState,
                            key = { it },
                            modifier = Modifier.fillMaxSize()
                        ) { page ->
                            when (page) {
                                0 -> ChatScreen(
                                    viewModel = chatViewModel,
                                    onNavigateToContactList = {
                                        navController.navigate(Screen.ContactList.route)
                                    },
                                    onNavigateToPrivateChat = { contactId, contactName ->
                                        navController.navigate(Screen.PrivateChat.createRoute(contactId, contactName))
                                    },
                                    onOpenPublicChat = { isCloud ->
                                        navController.navigate(Screen.PublicChat.createRoute(isCloud)) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onNavigateToOfflineAi = {
                                        navController.navigate(Screen.OfflineAiChat.route)
                                    },
                                    offlineAiReady = offlineAiUiState.downloadedModelIds.isNotEmpty(),
                                    offlineAiLanguage = appLanguage,
                                    isPremium = billingState.isPremium,
                                    onRequirePremium = openPaywall,
                                    onGoogleSignIn = onGoogleSignIn,
                                    onNavbarVisibilityChange = { isNavbarVisible = it }
                                )
                                1 -> ActiveUsersScreen(
                                    viewModel = communityViewModel,
                                    onNavigateToPrivateChat = { contactId, contactName ->
                                        navController.navigate(Screen.PrivateChat.createRoute(contactId, contactName))
                                    },
                                    onNavbarVisibilityChange = { isNavbarVisible = it }
                                )
                                2 -> MapsScreen(
                                    viewModel = mapsViewModel,
                                    onNavigateToPrivateChat = { contactId, contactName ->
                                        navController.navigate(Screen.PrivateChat.createRoute(contactId, contactName))
                                    },
                                    onNavbarVisibilityChange = { isNavbarVisible = it }
                                )
                                3 -> ToolsScreen(
                                    viewModel = toolsViewModel,
                                    onNavigateToOfflineAi = {
                                        navController.navigate(Screen.OfflineAiChat.route)
                                    },
                                    offlineAiReady = offlineAiUiState.downloadedModelIds.isNotEmpty(),
                                    offlineAiLanguage = appLanguage,
                                    isPremium = billingState.isPremium,
                                    onRequirePremium = openPaywall,
                                    onNavbarVisibilityChange = { isNavbarVisible = it }
                                )
                                4 -> ProfileScreen(
                                    viewModel = profileViewModel,
                                    onGoogleSignIn = onGoogleSignIn,
                                    onReauthenticateForDelete = onReauthenticateForDelete,
                                    onGoogleSignOutCleanup = onGoogleSignOutCleanup,
                                    isPremium = billingState.isPremium,
                                    activePlanId = billingState.activePlanId,
                                    onOpenPaywall = openPaywall,
                                    onCheckForUpdate = onCheckPlayUpdate,
                                    onNavbarVisibilityChange = { isNavbarVisible = it }
                                )
                            }
                        }
                    }
                    composable(Screen.ContactList.route) {
                        ContactListScreen(
                            viewModel = contactListViewModel,
                            onNavigateBack = { navController.popBackStack() },
                            onNavigateToPrivateChat = { contactId, contactName ->
                                navController.navigate(Screen.PrivateChat.createRoute(contactId, contactName))
                            },
                            onGoogleSignIn = onGoogleSignIn
                        )
                    }
                    composable(Screen.OfflineAiChat.route) {
                        com.visentastudio.fichat.ui.ai.OfflineAiChatScreen(
                            viewModel = offlineAiViewModel,
                            languageCode = appLanguage,
                            onNavigateBack = { navController.popBackStack() },
                            isPremium = billingState.isPremium,
                            onRequirePremium = openPaywall
                        )
                    }
                    composable(Screen.PublicChat.route) { backStackEntry ->
                        val isCloud = backStackEntry.arguments?.getString("isCloud")?.toBooleanStrictOrNull() ?: false
                        com.visentastudio.fichat.ui.chat.PublicChatRoomScreen(
                            viewModel = chatViewModel,
                            isCloud = isCloud,
                            onNavigateBack = { navController.popBackStack() },
                            onNavigateToPrivateChat = { contactId, contactName ->
                                navController.navigate(Screen.PrivateChat.createRoute(contactId, contactName))
                            },
                            isPremium = billingState.isPremium,
                            onRequirePremium = openPaywall,
                            onGoogleSignIn = onGoogleSignIn,
                            languageCode = appLanguage
                        )
                    }
                composable(Screen.PrivateChat.route) { backStackEntry ->
                    val contactId = backStackEntry.arguments?.getString("contactId") ?: ""
                    val contactName = backStackEntry.arguments?.getString("contactName") ?: ""
                    val context = androidx.compose.ui.platform.LocalContext.current
                    val voiceNoteManager = remember { com.visentastudio.fichat.data.media.VoiceNoteManager(context.applicationContext) }
                    val voiceNotePlayer = remember { com.visentastudio.fichat.data.media.VoiceNotePlayer(context.applicationContext) }
                    val intercomManager = remember { com.visentastudio.fichat.data.media.BleIntercomManager(context.applicationContext) }
                    DisposableEffect(intercomManager) {
                        onDispose { intercomManager.release() }
                    }

                    val sharedRepository = remember(repository, context, cloudRepository) {
                        repository ?: com.visentastudio.fichat.data.repository.MeshRepositoryImpl(
                            context.applicationContext,
                            com.visentastudio.fichat.data.local.database.FiChatDatabase.getInstance(context),
                            com.visentastudio.fichat.data.local.preference.UserPreferencesRepository(context),
                            com.visentastudio.fichat.data.bluetooth.BluetoothMeshManager(context),
                            cloudRepository
                        )
                    }
                    val privateChatViewModel: com.visentastudio.fichat.ui.chat.PrivateChatViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                        factory = com.visentastudio.fichat.ui.chat.PrivateChatViewModelFactory(
                            repository = sharedRepository,
                            cloudRepository = cloudRepository,
                            contactId = contactId,
                            contactName = contactName,
                            voiceNoteManager = voiceNoteManager,
                            voiceNotePlayer = voiceNotePlayer,
                            intercomManager = intercomManager
                        )
                    )

                    PrivateChatScreen(
                        contactId = contactId,
                        contactName = contactName,
                        viewModel = privateChatViewModel,
                        onNavigateBack = { navController.popBackStack() },
                        isPremium = billingState.isPremium,
                        onRequirePremium = openPaywall,
                        languageCode = appLanguage
                    )
                }
            }
            }

            activeSosMessage?.let { sosMessage ->
                com.visentastudio.fichat.ui.components.SosEmergencyOverlay(
                    message = sosMessage,
                    onDismiss = { mainViewModel.dismissSos(sosMessage.id) },
                    onOpenMap = { lat, lon ->
                        mainViewModel.dismissSos(sosMessage.id)
                        mapsViewModel.focusOnCoordinate(lat, lon)
                        coroutineScope.launch {
                            pagerState.scrollToPage(2)
                        }
                        if (currentRoute != BottomNavItem.Chat.route) {
                            navController.popBackStack(BottomNavItem.Chat.route, false)
                        }
                    },
                    onOpenChat = { senderId, senderName ->
                        mainViewModel.dismissSos(sosMessage.id)
                        navController.navigate(Screen.PrivateChat.createRoute(senderId, senderName))
                    }
                )
            }

            val isCoachMarksCompleted by mainViewModel.isCoachMarksCompleted.collectAsState()
            if (!isCoachMarksCompleted) {
                com.visentastudio.fichat.ui.components.CoachMarksOverlay(
                    onComplete = {
                        mainViewModel.completeCoachMarks()
                    },
                    onTabSelected = { tabIndex ->
                        coroutineScope.launch {
                            pagerState.scrollToPage(tabIndex)
                        }
                        if (currentRoute != BottomNavItem.Chat.route) {
                            navController.popBackStack(BottomNavItem.Chat.route, false)
                        }
                    }
                )
            }
            if (showPaywall) {
                com.visentastudio.fichat.ui.subscription.FiChatPaywallDialog(
                    billingState = billingState,
                    languageCode = appLanguage,
                    highlightNotice = paywallHighlightNotice,
                    onDismiss = {
                        showPaywall = false
                        paywallHighlightNotice = null
                        billingManager.clearStatusMessage()
                    },
                    onSubscribe = { activity, plan ->
                        billingManager.launchSubscriptionFlow(
                            activity = activity,
                            plan = plan,
                            notConfiguredMessage = subStrings.playNotConfiguredError
                        )
                    },
                    onRestorePurchases = {
                        billingManager.restorePurchases(
                            restoredMessage = subStrings.restoreSuccess,
                            noActiveMessage = subStrings.restoreNoneFound
                        )
                    },
                    rewardedAdState = rewardedAdState,
                    onWatchRewardedAd = { activity ->
                        if (!billingState.canWatchRewardedAd) {
                            android.widget.Toast.makeText(
                                appContext,
                                rewardedStrings.dailyLimitToast,
                                android.widget.Toast.LENGTH_LONG
                            ).show()
                            return@FiChatPaywallDialog
                        }
                        rewardedAdManager.showRewardedAd(
                            activity = activity,
                            onRewardEarned = {
                                billingManager.grantRewardedProPass(
                                    com.visentastudio.fichat.data.ads.FiChatRewardedAdManager.PRO_PASS_DURATION_MS
                                )
                                android.widget.Toast.makeText(
                                    appContext,
                                    rewardedStrings.rewardEarnedToast,
                                    android.widget.Toast.LENGTH_LONG
                                ).show()
                                showPaywall = false
                            },
                            onUnavailable = {
                                android.widget.Toast.makeText(
                                    appContext,
                                    rewardedStrings.adUnavailableToast,
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            },
                            onFailedToShow = {
                                android.widget.Toast.makeText(
                                    appContext,
                                    rewardedStrings.adFailedToast,
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        )
                    }
                )
            }

            if (showBottomBar) {
                com.visentastudio.fichat.ui.components.PlayInAppUpdateBanner(
                    state = playUpdateState,
                    dismissed = playUpdateDismissed,
                    strings = inAppUpdateStrings,
                    onStartUpdate = onStartPlayUpdate,
                    onDismiss = { playInAppUpdateManager?.dismissCurrentPrompt() },
                    onCompleteUpdate = { playInAppUpdateManager?.completeFlexibleUpdate() },
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
        }

        // Subtle soft bottom scrim so scrolling content dissolves cleanly behind the floating liquid-glass navbar
        if (showBottomBar && currentTabRoute != BottomNavItem.Maps.route) {
            AnimatedVisibility(
                visible = isNavbarVisible,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(160)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .height(78.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    FiBackground.copy(alpha = 0.72f),
                                    FiBackground.copy(alpha = 0.94f)
                                )
                            )
                        )
                )
            }
        }

        // Translucent Floating Liquid-Glass Bottom Navigation Bar Overlay
        if (showBottomBar) {
            val pendingRequests by contactListViewModel.pendingFriendRequests.collectAsState()
            val allMsgs by chatViewModel.messages.collectAsState()
            val me by chatViewModel.userProfile.collectAsState()
            val myCloudUid by chatViewModel.cloudUserId.collectAsState()
            val unreadPrivateCount = remember(allMsgs, me.id, myCloudUid) {
                val myLocalId = me.id.trim()
                val myAuthId = myCloudUid.orEmpty().trim()
                val myLocalShort = if (myLocalId.isNotEmpty()) com.visentastudio.fichat.domain.model.formatDisplayUid(myLocalId).takeIf { it != "FC-00000000" }.orEmpty() else ""
                val myAuthShort = if (myAuthId.isNotEmpty()) com.visentastudio.fichat.domain.model.formatDisplayUid(myAuthId).takeIf { it != "FC-00000000" }.orEmpty() else ""
                val myLocalPrefix = if (myLocalId.length >= 8) myLocalId.take(8) else ""
                val myAuthPrefix = if (myAuthId.length >= 8) myAuthId.take(8) else ""
                fun isMe(id: String): Boolean {
                    val clean = id.trim()
                    if (clean.isEmpty()) return false
                    if (myLocalId.isNotEmpty() && clean == myLocalId) return true
                    if (myAuthId.isNotEmpty() && clean == myAuthId) return true
                    val shortId = com.visentastudio.fichat.domain.model.formatDisplayUid(clean)
                    if (shortId != "FC-00000000" && ((myLocalShort.isNotEmpty() && shortId == myLocalShort) || (myAuthShort.isNotEmpty() && shortId == myAuthShort))) return true
                    if (clean.length >= 8) {
                        val cleanPrefix = clean.take(8)
                        if (myLocalPrefix.isNotEmpty() && cleanPrefix == myLocalPrefix) return true
                        if (myAuthPrefix.isNotEmpty() && cleanPrefix == myAuthPrefix) return true
                    }
                    return false
                }
                allMsgs.count { msg ->
                    val recipient = msg.recipientId.orEmpty()
                    recipient.isNotBlank() &&
                        !isMe(msg.senderId) &&
                        isMe(recipient) &&
                        msg.seenTimestamp == null
                }
            }
            val resolvedUserPhotoUrl = remember(me.photoUrl) {
                me.photoUrl?.takeIf { it.isNotBlank() }
                    ?: runCatching { com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.photoUrl?.toString() }.getOrNull()?.takeIf { it.isNotBlank() }
            }
            FiChatBottomNavigation(
                currentRoute = activeNavRoute,
                chatBadgeCount = unreadPrivateCount,
                activeUsersBadgeCount = pendingRequests.size,
                userPhotoUrl = resolvedUserPhotoUrl,
                userName = me.name,
                pagePosition = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                    .coerceIn(0f, (BottomNavItem.items.size - 1).toFloat()),
                visible = isNavbarVisible,
                onItemSelected = { item ->
                    isNavbarVisible = true
                    val targetIndex = when (item.route) {
                        BottomNavItem.Chat.route -> 0
                        BottomNavItem.ActiveUsers.route -> 1
                        BottomNavItem.Maps.route -> 2
                        BottomNavItem.Tools.route -> 3
                        BottomNavItem.Profile.route -> 4
                        else -> 0
                    }
                    coroutineScope.launch {
                        val distance = kotlin.math.abs(targetIndex - pagerState.currentPage)
                        if (distance > 1) {
                            pagerState.scrollToPage(targetIndex)
                        } else if (distance == 1) {
                            pagerState.animateScrollToPage(
                                page = targetIndex,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                        }
                    }
                    if (currentRoute !in BottomNavItem.items.map { it.route }) {
                        navController.popBackStack(BottomNavItem.Chat.route, false)
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}
