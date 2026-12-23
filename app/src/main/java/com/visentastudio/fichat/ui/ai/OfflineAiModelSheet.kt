package com.visentastudio.fichat.ui.ai

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.visentastudio.fichat.R
import com.visentastudio.fichat.data.ai.ModelDownloadProgress
import com.visentastudio.fichat.data.ai.OfflineAiBackendChoice
import com.visentastudio.fichat.data.ai.OfflineAiBrandAssets
import com.visentastudio.fichat.data.ai.OfflineAiModel
import com.visentastudio.fichat.data.ai.OfflineAiModelCapability
import com.visentastudio.fichat.data.ai.OfflineAiModelStorage
import com.visentastudio.fichat.data.ai.OfflineAiModelTier
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiButtonContainer
import com.visentastudio.fichat.ui.theme.FiButtonContent
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiSurfaceVariant
import com.visentastudio.fichat.ui.theme.IosSystemRed

private const val FILTER_ALL = "__ALL__"
private const val FILTER_DOWNLOADED = "__DOWNLOADED__"
private const val FILTER_CAP_LIGHTWEIGHT = "__CAP_LIGHT__"
private const val FILTER_CAP_REASONING = "__CAP_REASON__"
private const val FILTER_CAP_CODING = "__CAP_CODE__"
const val FREE_OFFLINE_AI_MODEL_ID = "qwen3_0_6b"
const val FREE_MAX_OFFLINE_AI_SESSIONS = 3

@Composable
fun OfflineAiQuickStartCard(
    model: OfflineAiModel,
    uiState: OfflineAiUiState,
    strings: OfflineAiStrings,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeDownload = uiState.downloadProgress?.takeIf { it.modelId == model.id }
    val anyDownloadRunning = uiState.downloadProgress != null
    val hasPartial = (uiState.partialDownloadSizes[model.id] ?: 0L) > 0L

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .border(1.5.dp, FiPrimary.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
            .testTag("offline_ai_quick_start_card"),
        color = FiSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(FiSurfaceVariant)
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = strings.quickStartTitle,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = FiPrimary
                    )
                }
                Text(
                    text = "${model.sizeDisplay} • ${model.ramRequirement}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = FiSecondaryText
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OfflineAiModelIcon(
                    model = model,
                    containerSize = 50.dp,
                    iconSize = 32.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = model.name,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = FiPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = strings.modelCompactDesc,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = FiSecondaryText
                    )
                }
            }

            if (activeDownload != null) {
                DownloadProgressBlock(
                    modelId = model.id,
                    downloadProgress = activeDownload,
                    strings = strings,
                    onCancelDownload = onCancelDownload
                )
            } else {
                Button(
                    onClick = onDownload,
                    enabled = !anyDownloadRunning,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FiButtonContainer,
                        contentColor = FiButtonContent
                    ),
                    contentPadding = PaddingValues(vertical = 13.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("offline_ai_quick_start_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = strings.quickStartButton,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (hasPartial) "${strings.resume} (${model.sizeDisplay})" else "${strings.quickStartButton} (${model.sizeDisplay})",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun OfflineAiModelSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    strings: OfflineAiStrings,
    autoFocus: Boolean = false,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(autoFocus) {
        if (autoFocus) {
            focusRequester.requestFocus()
        }
    }

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .testTag("offline_ai_search_models"),
        placeholder = {
            Text(
                text = strings.searchModelsHint,
                fontSize = 13.5.sp,
                color = FiSecondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = strings.searchModelsAction,
                tint = FiSecondaryText,
                modifier = Modifier.size(20.dp)
            )
        },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.testTag("offline_ai_search_clear")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = strings.resetSearch,
                        tint = FiSecondaryText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        } else {
            null
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(
            onSearch = { keyboardController?.hide() }
        ),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = FiSurface,
            unfocusedContainerColor = FiSurface,
            focusedBorderColor = FiPrimary,
            unfocusedBorderColor = FiBorder,
            focusedTextColor = FiPrimary,
            unfocusedTextColor = FiPrimary
        )
    )
}

@Composable
fun OfflineAiModelManagerContent(
    uiState: OfflineAiUiState,
    strings: OfflineAiStrings,
    onDownloadModel: (OfflineAiModel) -> Unit,
    onCancelDownload: () -> Unit,
    onSelectModel: (OfflineAiModel) -> Unit,
    onDeleteModel: (OfflineAiModel) -> Unit,
    onSelectBackend: (OfflineAiBackendChoice) -> Unit,
    onRefreshCatalog: () -> Unit,
    excludeModelId: String? = null,
    externalSearchQuery: String? = null,
    onExternalSearchQueryChange: ((String) -> Unit)? = null,
    showInlineSearchBar: Boolean = true,
    autoFocusSearch: Boolean = false,
    isPremium: Boolean = false,
    onRequirePremium: (String?) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var pendingDeleteModel by remember { mutableStateOf<OfflineAiModel?>(null) }
    var internalSearchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(FILTER_ALL) }
    var showPerformanceSettings by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val deviceRamGb = remember(context) { OfflineAiModelStorage.totalDeviceRamGb(context) }
    val extras = offlineAiCatalogExtrasFor(com.visentastudio.fichat.ui.activities.MainActivity.currentLanguageCode)

    val searchQuery = externalSearchQuery ?: internalSearchQuery
    val updateSearchQuery: (String) -> Unit = { updated ->
        if (onExternalSearchQueryChange != null) {
            onExternalSearchQueryChange(updated)
        } else {
            internalSearchQuery = updated
        }
    }

    val isSearching = searchQuery.isNotBlank()

    // When the user actively searches, include every model (including quick-start model) so nothing is hidden
    val baseModels = remember(uiState.catalog, excludeModelId, isSearching) {
        if (excludeModelId == null || isSearching) uiState.catalog
        else uiState.catalog.filterNot { it.id == excludeModelId }
    }

    val availableFamilies = remember(uiState.catalog) {
        uiState.catalog.map { it.family }.distinct()
    }

    val filteredModels = remember(baseModels, uiState.downloadedModelIds, searchQuery, selectedFilter) {
        val query = searchQuery.trim().lowercase()
        val matched = baseModels.filter { model ->
            val caps = OfflineAiBrandAssets.inferCapabilities(model)
            val matchesFilter = when (selectedFilter) {
                FILTER_ALL -> true
                FILTER_DOWNLOADED -> uiState.downloadedModelIds.contains(model.id)
                FILTER_CAP_LIGHTWEIGHT -> caps.contains(OfflineAiModelCapability.LIGHTWEIGHT) || model.tier == OfflineAiModelTier.COMPACT
                FILTER_CAP_REASONING -> caps.contains(OfflineAiModelCapability.REASONING)
                FILTER_CAP_CODING -> caps.contains(OfflineAiModelCapability.CODING)
                else -> model.family.name == selectedFilter
            }
            val matchesQuery = query.isBlank() ||
                model.name.lowercase().contains(query) ||
                model.family.displayName.lowercase().contains(query) ||
                model.sizeDisplay.lowercase().contains(query) ||
                model.repoId.lowercase().contains(query)
            matchesFilter && matchesQuery
        }
        if (query.isBlank()) {
            matched
        } else {
            matched.sortedBy { model ->
                val lowerName = model.name.lowercase()
                when {
                    lowerName.startsWith(query) -> 0
                    lowerName.contains(query) -> 1
                    model.family.displayName.lowercase().contains(query) -> 2
                    else -> 3
                }
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Compact Summary + Refresh Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clip(RoundedCornerShape(10.dp))
                    .background(FiSurfaceVariant)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Storage,
                    contentDescription = strings.availableStorage,
                    tint = FiSecondaryText,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                val ramSuffix = if (deviceRamGb > 0) " • ${extras.deviceRamLabel(deviceRamGb)}" else ""
                val installedSuffix = if (uiState.downloadedModelIds.isNotEmpty()) {
                    " • ${uiState.downloadedModelIds.size} ${strings.downloadedCountLabel}"
                } else {
                    ""
                }
                Text(
                    text = "${strings.availableStorage}: ${OfflineAiModelStorage.formatBytes(uiState.availableStorageBytes)}$ramSuffix$installedSuffix",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = FiSecondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            OutlinedButton(
                onClick = onRefreshCatalog,
                enabled = !uiState.isRefreshingCatalog,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 11.dp, vertical = 8.dp),
                modifier = Modifier.testTag("offline_ai_refresh_catalog_button")
            ) {
                if (uiState.isRefreshingCatalog) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(13.dp),
                        strokeWidth = 2.dp,
                        color = FiPrimary
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = strings.refreshCatalog,
                        tint = FiPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (uiState.isRefreshingCatalog) strings.refreshingCatalog else strings.refreshCatalog,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = FiPrimary
                )
            }
        }

        // Optional Inline Search Bar (hidden when parent pins OfflineAiModelSearchBar above scroll)
        if (showInlineSearchBar) {
            OfflineAiModelSearchBar(
                query = searchQuery,
                onQueryChange = updateSearchQuery,
                strings = strings,
                autoFocus = autoFocusSearch
            )
        }

        // Family & Capability Filter Pills
        val filterChips = remember(availableFamilies, strings, extras, uiState.downloadedModelIds.size) {
            buildList {
                add(FILTER_ALL to strings.filterAll)
                if (uiState.downloadedModelIds.isNotEmpty()) {
                    add(FILTER_DOWNLOADED to "${strings.filterDownloaded} (${uiState.downloadedModelIds.size})")
                }
                add(FILTER_CAP_LIGHTWEIGHT to extras.filterLightweight)
                add(FILTER_CAP_REASONING to extras.filterReasoning)
                add(FILTER_CAP_CODING to extras.filterCoding)
                availableFamilies.forEach { family ->
                    add(family.name to family.displayName)
                }
            }
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filterChips, key = { it.first }) { (key, label) ->
                val isSelected = selectedFilter == key
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) FiButtonContainer else FiSurface)
                        .border(
                            width = 1.dp,
                            color = if (isSelected) FiButtonContainer else FiBorder,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { selectedFilter = key }
                        .padding(horizontal = 13.dp, vertical = 9.dp)
                        .testTag("offline_ai_filter_$key"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) FiButtonContent else FiPrimary
                    )
                }
            }
        }

        // Result count bar when actively searching or filtering
        if (isSearching || selectedFilter != FILTER_ALL) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.searchResultsCount(filteredModels.size, uiState.catalog.size),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = FiSecondaryText,
                    modifier = Modifier.testTag("offline_ai_search_result_count")
                )
                if (isSearching || selectedFilter != FILTER_ALL) {
                    TextButton(
                        onClick = {
                            updateSearchQuery("")
                            selectedFilter = FILTER_ALL
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("offline_ai_reset_search")
                    ) {
                        Text(
                            text = strings.resetSearch,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = FiPrimary
                        )
                    }
                }
            }
        }

        // Model List
        if (filteredModels.isEmpty()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, FiBorder, RoundedCornerShape(16.dp)),
                color = FiSurface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = strings.noModelsFound,
                        tint = FiSecondaryText,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = strings.noModelsFound,
                        fontSize = 13.sp,
                        color = FiSecondaryText
                    )
                    if (isSearching || selectedFilter != FILTER_ALL) {
                        OutlinedButton(
                            onClick = {
                                updateSearchQuery("")
                                selectedFilter = FILTER_ALL
                            },
                            shape = RoundedCornerShape(11.dp),
                            modifier = Modifier.testTag("offline_ai_empty_reset_search")
                        ) {
                            Text(
                                text = strings.resetSearch,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = FiPrimary
                            )
                        }
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                filteredModels.forEach { model ->
                    val isDownloaded = uiState.downloadedModelIds.contains(model.id)
                    val isActive = uiState.activeModel?.id == model.id && uiState.isModelReady
                    val isLoadingThis = uiState.activeModel?.id == model.id && uiState.isModelLoading
                    val activeDownload = uiState.downloadProgress?.takeIf { it.modelId == model.id }
                    val anyDownloadRunning = uiState.downloadProgress != null
                    val partialBytes = uiState.partialDownloadSizes[model.id] ?: 0L
                    val isLocked = !isPremium && model.id != FREE_OFFLINE_AI_MODEL_ID

                    OfflineAiModelCard(
                        model = model,
                        strings = strings,
                        extras = extras,
                        deviceRamGb = deviceRamGb,
                        isDownloaded = isDownloaded,
                        isActive = isActive,
                        isLoading = isLoadingThis,
                        isLocked = isLocked,
                        downloadProgress = activeDownload,
                        disableDownload = anyDownloadRunning && activeDownload == null,
                        hasPartial = !isDownloaded && partialBytes > 0L,
                        onDownload = {
                            if (isLocked) onRequirePremium(null) else onDownloadModel(model)
                        },
                        onCancelDownload = onCancelDownload,
                        onSelect = {
                            if (isLocked) onRequirePremium(null) else onSelectModel(model)
                        },
                        onRequestDelete = { pendingDeleteModel = model }
                    )
                }
            }
        }

        // Collapsible Performance Settings (GPU / CPU) — keeps default view clean for everyday users
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, FiBorder, RoundedCornerShape(16.dp)),
            color = FiSurface
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (isPremium) {
                                showPerformanceSettings = !showPerformanceSettings
                            } else {
                                onRequirePremium(null)
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 13.dp)
                        .testTag("offline_ai_performance_toggle"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Memory,
                            contentDescription = strings.performanceTitle,
                            tint = FiPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = strings.performanceTitle,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = FiPrimary
                            )
                            Text(
                                text = if (uiState.preferredBackend == OfflineAiBackendChoice.GPU) {
                                    strings.backendGpu
                                } else {
                                    strings.backendCpu
                                },
                                fontSize = 11.sp,
                                color = FiSecondaryText
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (!isPremium) {
                            com.visentastudio.fichat.ui.subscription.PremiumLockBadge(
                                label = "PRO",
                                compact = true
                            )
                        }
                        Icon(
                            imageVector = if (showPerformanceSettings && isPremium) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = strings.performanceTitle,
                            tint = FiSecondaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                AnimatedVisibility(visible = showPerformanceSettings && isPremium) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = strings.performanceHint,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = FiSecondaryText
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(FiSurfaceVariant)
                                .padding(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(
                                OfflineAiBackendChoice.GPU to strings.backendGpu,
                                OfflineAiBackendChoice.CPU to strings.backendCpu
                            ).forEach { (choice, label) ->
                                val selected = uiState.preferredBackend == choice
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) FiSurface else Color.Transparent)
                                        .clickable { onSelectBackend(choice) }
                                        .padding(vertical = 10.dp)
                                        .testTag("offline_ai_backend_${choice.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) FiPrimary else FiSecondaryText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Text(
            text = strings.sourceNote,
            fontSize = 11.sp,
            color = FiSecondaryText,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
        )
    }

    pendingDeleteModel?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteModel = null },
            containerColor = FiSurface,
            title = {
                Text(
                    text = "${strings.deleteModelTitle} (${target.name})",
                    fontWeight = FontWeight.Bold,
                    color = FiPrimary
                )
            },
            text = {
                Text(
                    text = strings.deleteModelConfirm,
                    color = FiSecondaryText,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteModel(target)
                        pendingDeleteModel = null
                    }
                ) {
                    Text(strings.delete, color = IosSystemRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteModel = null }) {
                    Text(strings.cancel, color = FiSecondaryText)
                }
            }
        )
    }
}

@Composable
private fun OfflineAiModelCard(
    model: OfflineAiModel,
    strings: OfflineAiStrings,
    extras: OfflineAiCatalogExtrasStrings,
    deviceRamGb: Int,
    isDownloaded: Boolean,
    isActive: Boolean,
    isLoading: Boolean,
    isLocked: Boolean,
    downloadProgress: ModelDownloadProgress?,
    disableDownload: Boolean,
    hasPartial: Boolean,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onSelect: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val tierLabel = when (model.tier) {
        OfflineAiModelTier.COMPACT -> strings.tierCompact
        OfflineAiModelTier.BALANCED -> strings.tierBalanced
        OfflineAiModelTier.PRO -> strings.tierPro
    }
    val description = when (model.id) {
        "smollm2_360m" -> extras.descSmolLm
        "deepseek_r1_1_5b" -> extras.descDeepSeek
        "qwen25_coder_1_5b" -> extras.descCoder
        "qwen3_1_7b" -> extras.descQwen3Medium
        else -> when {
            model.isCurated && model.tier == OfflineAiModelTier.COMPACT -> strings.modelCompactDesc
            model.isCurated && model.tier == OfflineAiModelTier.BALANCED -> strings.modelBalancedDesc
            model.isCurated && model.tier == OfflineAiModelTier.PRO -> strings.modelProDesc
            else -> strings.modelCommunityDesc
        }
    }
    val capabilities = remember(model) { OfflineAiBrandAssets.inferCapabilities(model) }
    val ramCompatible = deviceRamGb <= 0 || deviceRamGb >= model.minRamGb

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .border(
                width = if (isActive) 1.5.dp else 1.dp,
                color = if (isActive) FiPrimary else FiBorder,
                shape = RoundedCornerShape(18.dp)
            )
            .testTag("offline_ai_model_card_${model.id}"),
        color = FiSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OfflineAiModelIcon(
                    model = model,
                    containerSize = 46.dp,
                    iconSize = 28.dp
                )

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = model.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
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
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = description,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = FiSecondaryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isDownloaded || hasPartial) {
                    IconButton(
                        onClick = onRequestDelete,
                        modifier = Modifier.testTag("offline_ai_delete_${model.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = strings.delete,
                            tint = FiSecondaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Clean metadata + primary action row
            if (downloadProgress != null) {
                DownloadProgressBlock(
                    modelId = model.id,
                    downloadProgress = downloadProgress,
                    strings = strings,
                    onCancelDownload = onCancelDownload
                )
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (deviceRamGb > 0) {
                        item(key = "ram_badge") {
                            val isDarkBadge = MaterialTheme.colorScheme.background.luminance() < 0.5f
                            SpecChip(
                                text = if (ramCompatible) extras.ramFits else extras.ramHeavy(model.minRamGb),
                                containerColor = if (ramCompatible) Color(0xFF10B981).copy(alpha = 0.16f) else Color(0xFFF59E0B).copy(alpha = 0.18f),
                                contentColor = when {
                                    ramCompatible && isDarkBadge -> Color(0xFF34D399)
                                    ramCompatible -> Color(0xFF047857)
                                    isDarkBadge -> Color(0xFFFBBF24)
                                    else -> Color(0xFFB45309)
                                }
                            )
                        }
                    }
                    items(capabilities.take(3), key = { it.name }) { cap ->
                        val capLabel = when (cap) {
                            OfflineAiModelCapability.FAST -> extras.tagFast
                            OfflineAiModelCapability.LIGHTWEIGHT -> extras.tagLightweight
                            OfflineAiModelCapability.MULTILINGUAL -> extras.tagMultilingual
                            OfflineAiModelCapability.REASONING -> extras.tagReasoning
                            OfflineAiModelCapability.CODING -> extras.tagCoding
                            OfflineAiModelCapability.FLAGSHIP -> extras.tagFlagship
                        }
                        SpecChip(text = capLabel)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SpecChip(text = model.sizeDisplay)
                        SpecChip(text = tierLabel)
                    }

                    when {
                        isLoading -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = FiPrimary
                                )
                                Text(
                                    text = strings.loadingModel,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = FiPrimary
                                )
                            }
                        }

                        isActive -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(FiSurfaceVariant)
                                    .border(1.dp, FiBorder, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 11.dp, vertical = 7.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = strings.active,
                                    tint = FiPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = strings.active,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = FiPrimary
                                )
                            }
                        }

                        isLocked -> {
                            OutlinedButton(
                                onClick = onDownload,
                                shape = RoundedCornerShape(11.dp),
                                contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("offline_ai_locked_${model.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Pro",
                                    tint = FiPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Pro",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = FiPrimary
                                )
                            }
                        }

                        isDownloaded -> {
                            Button(
                                onClick = onSelect,
                                shape = RoundedCornerShape(11.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = FiButtonContainer,
                                    contentColor = FiButtonContent
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("offline_ai_use_${model.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = strings.useModel,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.useModel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        else -> {
                            Button(
                                onClick = onDownload,
                                enabled = !disableDownload,
                                shape = RoundedCornerShape(11.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = FiButtonContainer,
                                    contentColor = FiButtonContent
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("offline_ai_download_${model.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = strings.download,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (hasPartial) strings.resume else strings.download,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadProgressBlock(
    modelId: String,
    downloadProgress: ModelDownloadProgress,
    strings: OfflineAiStrings,
    onCancelDownload: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LinearProgressIndicator(
            progress = { downloadProgress.progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = FiPrimary,
            trackColor = FiSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val speedLabel = if (downloadProgress.speedBytesPerSec > 0L) {
                " • ${OfflineAiModelStorage.formatBytes(downloadProgress.speedBytesPerSec)}/s"
            } else {
                ""
            }
            Text(
                text = "${(downloadProgress.progress * 100).toInt()}% • " +
                    "${OfflineAiModelStorage.formatBytes(downloadProgress.bytesDownloaded)} / " +
                    "${OfflineAiModelStorage.formatBytes(downloadProgress.totalBytes)}$speedLabel",
                fontSize = 11.sp,
                color = FiSecondaryText,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(
                onClick = onCancelDownload,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.testTag("offline_ai_cancel_download_$modelId")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = strings.cancel,
                    tint = FiPrimary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(strings.cancel, fontSize = 12.sp, color = FiPrimary)
            }
        }
    }
}

@Composable
fun OfflineAiBrandIcon(
    contentDescription: String,
    modifier: Modifier = Modifier,
    inverted: Boolean = false
) {
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val useWhiteArtwork = if (inverted) !isDarkTheme else isDarkTheme
    val resId = if (useWhiteArtwork) {
        R.drawable.ic_fichat_assistance_offline_dark
    } else {
        R.drawable.ic_fichat_assistance_offline_light
    }
    Image(
        painter = painterResource(id = resId),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = modifier
    )
}

@Composable
fun OfflineAiModelIcon(
    model: OfflineAiModel,
    containerSize: Dp = 44.dp,
    iconSize: Dp = 28.dp,
    showContainer: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val iconUrl = if (isDark) model.iconUrlDark else model.iconUrlLight
    val fallbackPainter = painterResource(id = model.fallbackIconRes)

    val imageRequest = remember(context, iconUrl) {
        ImageRequest.Builder(context)
            .data(iconUrl)
            .diskCachePolicy(CachePolicy.ENABLED)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .crossfade(true)
            .build()
    }

    if (showContainer) {
        Box(
            modifier = modifier.size(containerSize),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = imageRequest,
                contentDescription = model.name,
                placeholder = fallbackPainter,
                error = fallbackPainter,
                fallback = fallbackPainter,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(iconSize)
            )
        }
    } else {
        AsyncImage(
            model = imageRequest,
            contentDescription = model.name,
            placeholder = fallbackPainter,
            error = fallbackPainter,
            fallback = fallbackPainter,
            contentScale = ContentScale.Fit,
            modifier = modifier.size(iconSize)
        )
    }
}

@Composable
private fun SpecChip(
    text: String,
    containerColor: Color = FiSurfaceVariant,
    contentColor: Color = FiSecondaryText
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(containerColor)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = contentColor,
            maxLines = 1
        )
    }
}
