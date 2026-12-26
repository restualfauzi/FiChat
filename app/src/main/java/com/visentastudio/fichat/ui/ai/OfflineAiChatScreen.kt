@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class
)

package com.visentastudio.fichat.ui.ai

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeNestedScroll
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.visentastudio.fichat.data.ai.OfflineAiMessage
import com.visentastudio.fichat.data.ai.OfflineAiModel
import com.visentastudio.fichat.data.ai.OfflineAiModelCatalog
import com.visentastudio.fichat.data.ai.OfflineAiRole
import com.visentastudio.fichat.ui.components.ScrollReactiveHeaderDivider
import com.visentastudio.fichat.ui.components.bounceClick
import com.visentastudio.fichat.ui.theme.FiBackground
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiButtonContainer
import com.visentastudio.fichat.ui.theme.FiButtonContent
import com.visentastudio.fichat.ui.theme.FiMeshConnected
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiSurfaceVariant
import com.visentastudio.fichat.ui.theme.IosSystemRed
import kotlinx.coroutines.launch

@Composable
fun OfflineAiChatScreen(
    viewModel: OfflineAiViewModel,
    languageCode: String,
    onNavigateBack: () -> Unit,
    isPremium: Boolean = false,
    onRequirePremium: (String?) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = remember(languageCode) { offlineAiStringsFor(languageCode) }
    val subStrings = remember(languageCode) {
        com.visentastudio.fichat.ui.subscription.subscriptionStringsFor(languageCode)
    }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var inputText by remember { mutableStateOf("") }
    var showModelSheet by remember { mutableStateOf(false) }
    var autoFocusSheetSearch by remember { mutableStateOf(false) }
    var sheetSearchQuery by remember { mutableStateOf("") }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val listState = rememberLazyListState()
    val welcomeScrollState = rememberScrollState()

    val isAtBottom by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            if (total == 0) return@derivedStateOf true
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisible >= total - 1
        }
    }
    val isHeaderScrolled by remember(uiState.messages.isEmpty()) {
        derivedStateOf {
            if (uiState.messages.isEmpty()) {
                welcomeScrollState.value > 8
            } else {
                listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 8
            }
        }
    }

    BackHandler(enabled = drawerState.isOpen) {
        coroutineScope.launch { drawerState.close() }
    }

    LaunchedEffect(Unit) {
        viewModel.ensureModelLoaded()
    }

    LaunchedEffect(uiState.messages.size) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.lastIndex)
        }
    }

    // Smart auto-scroll: follow streaming output only when user is already at the bottom
    LaunchedEffect(uiState.messages.lastOrNull()?.content?.length) {
        if (uiState.isGenerating && uiState.messages.isNotEmpty() && isAtBottom) {
            listState.scrollToItem(uiState.messages.lastIndex)
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            OfflineAiHistoryDrawer(
                uiState = uiState,
                strings = strings,
                onCloseDrawer = { coroutineScope.launch { drawerState.close() } },
                onNewChat = { viewModel.startNewChat() },
                onSearchModels = {
                    viewModel.refreshStorageState()
                    autoFocusSheetSearch = true
                    showModelSheet = true
                },
                onSelectSession = { viewModel.selectSession(it) },
                onDeleteSession = { viewModel.deleteSession(it) },
                isPremium = isPremium,
                onRequirePremium = { customNotice ->
                    onRequirePremium(customNotice ?: subStrings.freeLimitHistoryNotice)
                }
            )
        }
    ) {
        Scaffold(
            modifier = modifier
                .fillMaxSize()
                .background(FiBackground)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            containerColor = FiBackground,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                ChatGptTopBar(
                    uiState = uiState,
                    strings = strings,
                    isScrolled = isHeaderScrolled,
                    onBack = onNavigateBack,
                    onOpenDrawer = { coroutineScope.launch { drawerState.open() } },
                    onOpenModels = {
                        viewModel.refreshStorageState()
                        autoFocusSheetSearch = false
                        showModelSheet = true
                    },
                    onNewChat = {
                        if (!isPremium && uiState.sessions.size >= FREE_MAX_OFFLINE_AI_SESSIONS && uiState.messages.isNotEmpty()) {
                            onRequirePremium(subStrings.freeLimitHistoryNotice)
                        } else {
                            viewModel.startNewChat()
                        }
                    }
                )
            },
            bottomBar = {
                ChatGptComposerBar(
                    inputText = inputText,
                    onInputChange = { inputText = it },
                    uiState = uiState,
                    strings = strings,
                    onOpenModels = {
                        viewModel.refreshStorageState()
                        autoFocusSheetSearch = true
                        showModelSheet = true
                    },
                    onSend = {
                        if (uiState.downloadedModelIds.isEmpty()) {
                            viewModel.refreshStorageState()
                            autoFocusSheetSearch = false
                            showModelSheet = true
                            return@ChatGptComposerBar
                        }
                        val toSend = inputText.trim()
                        if (toSend.isNotBlank()) {
                            inputText = ""
                            viewModel.sendMessage(toSend)
                        }
                    },
                    onStop = { viewModel.stopGenerating() }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)
                ) {
                    // Dismissible Notice / Error Banner
                    AnimatedVisibility(visible = uiState.errorMessage != null || uiState.infoNotice != null) {
                        val isError = uiState.errorMessage != null
                        val bannerText = uiState.errorMessage ?: uiState.infoNotice ?: ""
                        val textColor = if (isError) IosSystemRed else FiPrimary
                        val bgColor = if (isError) IosSystemRed.copy(alpha = 0.10f) else FiSurfaceVariant
                        val hasDownloadedModel = uiState.downloadedModelIds.isNotEmpty()
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = bgColor
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = bannerText,
                                    fontSize = 12.sp,
                                    color = textColor,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isError && hasDownloadedModel && !uiState.isModelLoading && !uiState.isGenerating) {
                                    androidx.compose.material3.TextButton(
                                        onClick = {
                                            if (!uiState.isModelReady) {
                                                viewModel.retryActiveModelOnCpu()
                                            } else if (uiState.messages.any { it.role == OfflineAiRole.USER }) {
                                                viewModel.regenerateLastResponse()
                                            } else {
                                                viewModel.retryActiveModelOnCpu()
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("offline_ai_error_retry_button")
                                    ) {
                                        Text(
                                            text = strings.retryAction,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = textColor
                                        )
                                    }
                                }
                                IconButton(onClick = { viewModel.clearBannerMessages() }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = strings.cancel,
                                        tint = textColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.messages.isEmpty()) {
                        ChatGptWelcomeCanvas(
                            uiState = uiState,
                            strings = strings,
                            scrollState = welcomeScrollState,
                            onPromptClick = { prompt -> viewModel.sendMessage(prompt) },
                            onDownloadQuickModel = { model -> viewModel.downloadModel(model) },
                            onCancelDownload = { viewModel.cancelDownload() },
                            onReloadModel = { viewModel.retryActiveModelOnCpu() },
                            onBrowseModels = {
                                viewModel.refreshStorageState()
                                autoFocusSheetSearch = true
                                showModelSheet = true
                            }
                        )
                    } else {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .imeNestedScroll(),
                                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 28.dp),
                                verticalArrangement = Arrangement.spacedBy(20.dp)
                            ) {
                                itemsIndexed(uiState.messages, key = { _, msg -> msg.id }) { index, msg ->
                                    val isLastAssistant = msg.role == OfflineAiRole.ASSISTANT && index == uiState.messages.lastIndex
                                    ChatGptMessageItem(
                                        message = msg,
                                        catalog = uiState.catalog,
                                        strings = strings,
                                        canRegenerate = isLastAssistant && !uiState.isGenerating && uiState.isModelReady,
                                        onCopy = { text ->
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            clipboard?.setPrimaryClip(ClipData.newPlainText(strings.title, text))
                                            Toast.makeText(context, strings.copied, Toast.LENGTH_SHORT).show()
                                        },
                                        onRegenerate = { viewModel.regenerateLastResponse() }
                                    )
                                }
                            }

                            // Floating Scroll-to-Bottom Button when user scrolls up
                            androidx.compose.animation.AnimatedVisibility(
                                visible = !isAtBottom,
                                enter = fadeIn() + scaleIn(initialScale = 0.85f),
                                exit = fadeOut() + scaleOut(targetScale = 0.85f),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 10.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        coroutineScope.launch {
                                            if (uiState.messages.isNotEmpty()) {
                                                listState.animateScrollToItem(uiState.messages.lastIndex)
                                            }
                                        }
                                    },
                                    modifier = Modifier.testTag("offline_ai_scroll_to_bottom_button")
                                ) {
                                    Surface(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .shadow(4.dp, CircleShape),
                                        shape = CircleShape,
                                        color = FiSurface,
                                        border = BorderStroke(0.75.dp, FiBorder.copy(alpha = 0.75f))
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.KeyboardArrowDown,
                                                contentDescription = "Scroll to latest message",
                                                tint = FiPrimary,
                                                modifier = Modifier.size(20.dp)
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

    if (showModelSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                showModelSheet = false
                autoFocusSheetSearch = false
            },
            sheetState = sheetState,
            containerColor = FiBackground
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = strings.modelsTitle,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = FiPrimary
                    )
                    OfflineAiModelSearchBar(
                        query = sheetSearchQuery,
                        onQueryChange = { sheetSearchQuery = it },
                        strings = strings,
                        autoFocus = autoFocusSheetSearch
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OfflineAiModelManagerContent(
                        uiState = uiState,
                        strings = strings,
                        onDownloadModel = { viewModel.downloadModel(it) },
                        onCancelDownload = { viewModel.cancelDownload() },
                        onSelectModel = {
                            viewModel.loadModel(it)
                            showModelSheet = false
                            autoFocusSheetSearch = false
                        },
                        onDeleteModel = { viewModel.deleteModel(it) },
                        onSelectBackend = { viewModel.selectBackend(it) },
                        onRefreshCatalog = { viewModel.refreshOnlineCatalog(userInitiated = true) },
                        externalSearchQuery = sheetSearchQuery,
                        onExternalSearchQueryChange = { sheetSearchQuery = it },
                        showInlineSearchBar = false,
                        isPremium = isPremium,
                        onRequirePremium = { notice ->
                            showModelSheet = false
                            autoFocusSheetSearch = false
                            onRequirePremium(notice)
                        }
                    )
                    Spacer(modifier = Modifier.height(22.dp))
                }
            }
        }
    }
}

@Composable
private fun ChatGptTopBar(
    uiState: OfflineAiUiState,
    strings: OfflineAiStrings,
    isScrolled: Boolean,
    onBack: () -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenModels: () -> Unit,
    onNewChat: () -> Unit
) {
    Surface(
        color = FiBackground,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("offline_ai_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = com.visentastudio.fichat.ui.localization.LocalAppStrings.current.back,
                        tint = FiPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                IconButton(
                    onClick = onOpenDrawer,
                    modifier = Modifier.testTag("offline_ai_drawer_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Menu,
                        contentDescription = strings.openMenu,
                        tint = FiPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                // Centered Hairline Model Switcher Pill with live status indicator
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(20.dp))
                            .background(FiSurface)
                            .border(0.65.dp, FiBorder.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                            .bounceClick(scaleDown = 0.96f, enableHaptics = true) { onOpenModels() }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                            .testTag("offline_ai_header_model_picker"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (uiState.isModelLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(12.dp),
                                strokeWidth = 1.6.dp,
                                color = FiPrimary
                            )
                        } else {
                            val statusColor = when {
                                uiState.isModelReady -> FiMeshConnected
                                uiState.downloadedModelIds.isNotEmpty() -> Color(0xFFFF9500)
                                else -> FiSecondaryText.copy(alpha = 0.6f)
                            }
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(statusColor)
                            )
                        }
                        if (uiState.activeModel != null) {
                            OfflineAiModelIcon(
                                model = uiState.activeModel,
                                containerSize = 17.dp,
                                iconSize = 16.dp,
                                showContainer = false
                            )
                        } else {
                            OfflineAiBrandIcon(
                                contentDescription = strings.title,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Text(
                            text = uiState.activeModel?.name ?: strings.title,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = FiPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 170.dp)
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = strings.manageModels,
                            tint = FiSecondaryText,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Top-right New Chat compose button
                IconButton(
                    onClick = onNewChat,
                    modifier = Modifier.testTag("offline_ai_new_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.EditNote,
                        contentDescription = strings.newChat,
                        tint = FiPrimary,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }
            ScrollReactiveHeaderDivider(
                isScrolled = isScrolled,
                borderColor = FiBorder
            )
        }
    }
}

@Composable
private fun ChatGptWelcomeCanvas(
    uiState: OfflineAiUiState,
    strings: OfflineAiStrings,
    scrollState: androidx.compose.foundation.ScrollState,
    onPromptClick: (String) -> Unit,
    onDownloadQuickModel: (OfflineAiModel) -> Unit,
    onCancelDownload: () -> Unit,
    onReloadModel: () -> Unit,
    onBrowseModels: () -> Unit
) {
    val promptIcons = listOf(
        Icons.Default.MedicalServices,
        Icons.Default.Translate,
        Icons.Default.Checklist,
        Icons.Default.BatteryChargingFull
    )
    val quickStartModel = remember(uiState.catalog) {
        uiState.catalog.firstOrNull { it.id == "qwen3_0_6b" } ?: uiState.catalog.firstOrNull()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (uiState.isModelLoading) {
            Box(
                modifier = Modifier.size(52.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(26.dp),
                    color = FiPrimary,
                    strokeWidth = 2.4.dp
                )
            }
        } else {
            OfflineAiBrandIcon(
                contentDescription = strings.title,
                modifier = Modifier.size(50.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = if (uiState.isModelLoading) strings.statusLoading else strings.readyTitle,
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold,
            color = FiPrimary,
            textAlign = TextAlign.Center,
            letterSpacing = (-0.4).sp
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = strings.readySubtitle,
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
            color = FiSecondaryText,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Compact Hairline Privacy & Active Model Pill
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = FiSurface,
            border = BorderStroke(0.6.dp, FiBorder.copy(alpha = 0.65f)),
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .bounceClick(scaleDown = 0.97f, enableHaptics = true) { onBrowseModels() }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = strings.badgeOffline,
                    tint = FiSecondaryText,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = if (uiState.activeModel != null) {
                        val backendTag = uiState.activeBackend?.name?.let { " • $it" } ?: ""
                        "${uiState.activeModel.name}$backendTag • ${strings.badgeOffline}"
                    } else {
                        strings.readyPrivacyNote
                    },
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = FiSecondaryText
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        if (uiState.downloadedModelIds.isEmpty() && quickStartModel != null) {
            // Seamless 1-tap offline model download inside the ChatGPT welcome screen
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OfflineAiQuickStartCard(
                    model = quickStartModel,
                    uiState = uiState,
                    strings = strings,
                    onDownload = { onDownloadQuickModel(quickStartModel) },
                    onCancelDownload = onCancelDownload
                )

                OutlinedButton(
                    onClick = onBrowseModels,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 12.dp, horizontal = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("offline_ai_browse_models_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = strings.browseAllModels,
                        tint = FiPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${strings.browseAllModels} (${uiState.catalog.size})",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = FiPrimary
                    )
                }
            }
        } else {
            if (!uiState.isModelReady && !uiState.isModelLoading) {
                OutlinedButton(
                    onClick = onReloadModel,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 11.dp, horizontal = 18.dp),
                    modifier = Modifier.testTag("offline_ai_reload_cpu_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = strings.reloadOnCpu,
                        tint = FiPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.reloadOnCpu,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = FiPrimary
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            // ChatGPT-style 2x2 Quick Suggestion Chips
            val rows = strings.quickPrompts.chunked(2)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rows.forEachIndexed { rowIndex, pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEachIndexed { colIndex, item ->
                            val flatIndex = rowIndex * 2 + colIndex
                            ChatGptSuggestionChip(
                                icon = promptIcons.getOrElse(flatIndex) { Icons.Default.Search },
                                item = item,
                                enabled = !uiState.isModelLoading && !uiState.isGenerating,
                                onClick = { onPromptClick(item.fullPrompt) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("offline_ai_prompt_$flatIndex")
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatGptSuggestionChip(
    icon: ImageVector,
    item: QuickPromptItem,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .then(
                if (enabled) Modifier.bounceClick(scaleDown = 0.97f, enableHaptics = true, showRipple = true, onClick = onClick)
                else Modifier
            ),
        shape = RoundedCornerShape(16.dp),
        color = FiSurface,
        border = BorderStroke(0.6.dp, FiBorder.copy(alpha = 0.65f)),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = item.category,
                    tint = if (enabled) FiPrimary else FiSecondaryText,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = item.category,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = FiSecondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = item.shortTitle,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 17.sp,
                color = if (enabled) FiPrimary else FiSecondaryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ChatGptMessageItem(
    message: OfflineAiMessage,
    catalog: List<OfflineAiModel>,
    strings: OfflineAiStrings,
    canRegenerate: Boolean,
    onCopy: (String) -> Unit,
    onRegenerate: () -> Unit
) {
    val isUser = message.role == OfflineAiRole.USER
    if (isUser) {
        // ChatGPT right-aligned clean rounded user pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Surface(
                modifier = Modifier.widthIn(max = 300.dp),
                shape = RoundedCornerShape(22.dp),
                color = FiSurfaceVariant
            ) {
                Text(
                    text = message.content,
                    color = FiPrimary,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp)
                )
            }
        }
    } else {
        // ChatGPT open editorial full-width assistant response
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val resolvedModel = remember(message.modelName, catalog) {
                    OfflineAiModelCatalog.findByName(message.modelName, catalog)
                }
                if (resolvedModel != null) {
                    OfflineAiModelIcon(
                        model = resolvedModel,
                        iconSize = 20.dp,
                        showContainer = false
                    )
                } else {
                    OfflineAiBrandIcon(
                        contentDescription = strings.title,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = message.modelName ?: strings.title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = FiPrimary
                )
            }

            if (message.content.isBlank() && message.isStreaming) {
                OfflineAiTypingBubble(
                    label = strings.thinking,
                    modifier = Modifier.padding(top = 2.dp)
                )
            } else if (message.isStreaming) {
                OfflineAiStreamingText(text = message.content)
            } else {
                OfflineAiMarkdownText(
                    text = message.content,
                    copyLabel = strings.copy,
                    onCopyCode = onCopy
                )
            }

            // ChatGPT subtle icon toolbar underneath finished answer
            if (!message.isStreaming && message.content.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = { onCopy(message.content) },
                        modifier = Modifier.testTag("offline_ai_copy_${message.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = strings.copy,
                            tint = FiSecondaryText,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    if (canRegenerate) {
                        IconButton(
                            onClick = onRegenerate,
                            modifier = Modifier.testTag("offline_ai_regenerate_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = strings.regenerate,
                                tint = FiSecondaryText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatGptComposerBar(
    inputText: String,
    onInputChange: (String) -> Unit,
    uiState: OfflineAiUiState,
    strings: OfflineAiStrings,
    onOpenModels: () -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit
) {
    val isImeVisible = WindowInsets.isImeVisible
    val showDisclaimer = uiState.messages.isEmpty() && !isImeVisible

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(FiBackground)
            .windowInsetsPadding(
                WindowInsets.navigationBars.union(WindowInsets.ime)
                    .only(WindowInsetsSides.Bottom)
            )
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            AnimatedVisibility(visible = uiState.isModelLoading) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(FiSurfaceVariant)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(13.dp),
                        strokeWidth = 2.dp,
                        color = FiPrimary
                    )
                    Text(
                        text = strings.preparingModelBanner,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = FiSecondaryText
                    )
                }
            }

            // Streamlined Hairline Floating Rounded Capsule Input Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = FiSurface,
                border = BorderStroke(0.75.dp, FiBorder.copy(alpha = 0.7f)),
                shadowElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    IconButton(
                        onClick = onOpenModels,
                        modifier = Modifier.testTag("offline_ai_models_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = strings.manageModels,
                            tint = FiSecondaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    val hasDownloaded = uiState.downloadedModelIds.isNotEmpty()
                    val placeholder = when {
                        uiState.isModelLoading -> strings.inputPlaceholderLoading
                        hasDownloaded -> strings.inputPlaceholderReady
                        else -> strings.inputPlaceholderDownload
                    }

                    TextField(
                        value = inputText,
                        onValueChange = onInputChange,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("offline_ai_input"),
                        placeholder = {
                            Text(
                                text = placeholder,
                                fontSize = 15.sp,
                                color = FiSecondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        enabled = hasDownloaded && !uiState.isModelLoading,
                        maxLines = 5,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent,
                            focusedTextColor = FiPrimary,
                            unfocusedTextColor = FiPrimary,
                            disabledTextColor = FiSecondaryText
                        )
                    )

                    if (uiState.isGenerating) {
                        IconButton(
                            onClick = onStop,
                            modifier = Modifier
                                .padding(bottom = 2.dp)
                                .testTag("offline_ai_stop_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(IosSystemRed),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Stop,
                                    contentDescription = strings.stop,
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    } else {
                        val canSend = hasDownloaded && !uiState.isModelLoading && inputText.isNotBlank()
                        IconButton(
                            onClick = onSend,
                            enabled = canSend || !hasDownloaded,
                            modifier = Modifier
                                .padding(bottom = 2.dp)
                                .testTag("offline_ai_send_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(if (canSend) FiButtonContainer else FiSurfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowUpward,
                                    contentDescription = strings.send,
                                    tint = if (canSend) FiButtonContent else FiSecondaryText,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = showDisclaimer) {
                Text(
                    text = strings.footerDisclaimer,
                    fontSize = 10.5.sp,
                    color = FiSecondaryText,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
        }
    }
}
