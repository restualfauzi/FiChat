package com.visentastudio.fichat.ui.ai

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.BackendType
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.Message
import com.google.ai.edge.litertlm.Modality
import com.google.ai.edge.litertlm.ModelInfo
import com.google.ai.edge.litertlm.SamplerConfig
import com.google.ai.edge.litertlm.ThinkingConfig
import com.visentastudio.fichat.data.ai.ModelDownloadProgress
import com.visentastudio.fichat.data.ai.OfflineAiBackendChoice
import com.visentastudio.fichat.data.ai.OfflineAiCatalogFetcher
import com.visentastudio.fichat.data.ai.OfflineAiChatSession
import com.visentastudio.fichat.data.ai.OfflineAiHistoryStore
import com.visentastudio.fichat.data.ai.OfflineAiMessage
import com.visentastudio.fichat.data.ai.OfflineAiModel
import com.visentastudio.fichat.data.ai.OfflineAiModelCatalog
import com.visentastudio.fichat.data.ai.OfflineAiModelDownloader
import com.visentastudio.fichat.data.ai.OfflineAiModelStorage
import com.visentastudio.fichat.data.ai.OfflineAiRole
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.util.UUID
import java.util.concurrent.Executors

data class OfflineAiUiState(
    val catalog: List<OfflineAiModel> = OfflineAiModelCatalog.curatedModels,
    val downloadedModelIds: Set<String> = emptySet(),
    val partialDownloadSizes: Map<String, Long> = emptyMap(),
    val activeModel: OfflineAiModel? = null,
    val preferredBackend: OfflineAiBackendChoice = OfflineAiBackendChoice.GPU,
    val activeBackend: OfflineAiBackendChoice? = null,
    val isRefreshingCatalog: Boolean = false,
    val isModelLoading: Boolean = false,
    val isModelReady: Boolean = false,
    val isGenerating: Boolean = false,
    val downloadProgress: ModelDownloadProgress? = null,
    val currentSessionId: String = UUID.randomUUID().toString(),
    val sessions: List<OfflineAiChatSession> = emptyList(),
    val messages: List<OfflineAiMessage> = emptyList(),
    val availableStorageBytes: Long = 0L,
    val errorMessage: String? = null,
    val infoNotice: String? = null
)

private data class ExecutionProfile(
    val backend: OfflineAiBackendChoice,
    val maxNumTokens: Int?,
    val cpuThreads: Int? = null,
    val useCacheDir: Boolean = true,
    val label: String
)

private data class ModelCapabilities(
    val maxContextTokens: Int = 2048,
    val isDynamicContext: Boolean = true,
    val supportsCpu: Boolean = true,
    val supportsGpu: Boolean = true,
    val supportsThinking: Boolean = false,
    val isReasoningModel: Boolean = false,
    val isQwen3: Boolean = false,
    val supportsSpeculativeDecoding: Boolean = false
)

class OfflineAiViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val downloader = OfflineAiModelDownloader(appContext)
    private val catalogFetcher = OfflineAiCatalogFetcher(appContext)
    private val historyStore = OfflineAiHistoryStore(appContext)

    // Single-thread executor & dedicated scope owning LiteRT-LM Engine & Conversation lifecycle
    private val engineExecutor = Executors.newSingleThreadExecutor()
    private val engineScope = CoroutineScope(SupervisorJob() + engineExecutor.asCoroutineDispatcher())
    private val engineMutex = Mutex()

    @Volatile
    private var engine: Engine? = null
    @Volatile
    private var conversation: Conversation? = null
    private var loadedModelPath: String? = null
    private var activeProfile: ExecutionProfile? = null
    private var activeCapabilities: ModelCapabilities = ModelCapabilities()
    private var activeGenerationJob: Job? = null
    private var downloadJob: Job? = null

    private val _uiState = MutableStateFlow(OfflineAiUiState())
    val uiState: StateFlow<OfflineAiUiState> = _uiState.asStateFlow()

    init {
        val initialCatalog = catalogFetcher.loadCachedAndCurated()
        val savedSessions = historyStore.loadSessions()
        val preferredBackend = historyStore.getPreferredBackend()
        val downloaded = OfflineAiModelStorage.downloadedModelIds(appContext, initialCatalog)
        val partials = initialCatalog.associate { it.id to OfflineAiModelStorage.partialBytes(appContext, it) }
        val storage = OfflineAiModelStorage.availableStorageBytes(appContext)

        _uiState.value = OfflineAiUiState(
            catalog = initialCatalog,
            downloadedModelIds = downloaded,
            partialDownloadSizes = partials,
            preferredBackend = preferredBackend,
            currentSessionId = UUID.randomUUID().toString(),
            sessions = savedSessions,
            messages = emptyList(),
            availableStorageBytes = storage
        )

        val lastModel = OfflineAiModelCatalog.findById(historyStore.getLastSelectedModelId(), initialCatalog)
            ?.takeIf { downloaded.contains(it.id) }
            ?: initialCatalog.firstOrNull { downloaded.contains(it.id) }

        if (lastModel != null) {
            _uiState.update { it.copy(activeModel = lastModel) }
        }

        refreshOnlineCatalog(userInitiated = false)
    }

    fun ensureModelLoaded() {
        refreshStorageState()
        val snapshot = _uiState.value
        if (snapshot.isModelReady || snapshot.isModelLoading || snapshot.isGenerating) return
        val targetModel = snapshot.activeModel
            ?.takeIf { snapshot.downloadedModelIds.contains(it.id) }
            ?: OfflineAiModelCatalog.findById(historyStore.getLastSelectedModelId(), snapshot.catalog)
                ?.takeIf { snapshot.downloadedModelIds.contains(it.id) }
            ?: snapshot.catalog.firstOrNull { snapshot.downloadedModelIds.contains(it.id) }
            ?: return
        loadModel(targetModel, snapshot.preferredBackend)
    }

    fun refreshOnlineCatalog(userInitiated: Boolean = true) {
        if (_uiState.value.isRefreshingCatalog) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingCatalog = true) }
            val result = catalogFetcher.fetchFromHuggingFace()
            result.onSuccess { mergedCatalog ->
                val downloaded = OfflineAiModelStorage.downloadedModelIds(appContext, mergedCatalog)
                val partials = mergedCatalog.associate { it.id to OfflineAiModelStorage.partialBytes(appContext, it) }
                val storage = OfflineAiModelStorage.availableStorageBytes(appContext)
                _uiState.update {
                    it.copy(
                        catalog = mergedCatalog,
                        downloadedModelIds = downloaded,
                        partialDownloadSizes = partials,
                        availableStorageBytes = storage,
                        isRefreshingCatalog = false
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isRefreshingCatalog = false,
                        errorMessage = if (userInitiated) err.message ?: "Unable to fetch online model catalog" else it.errorMessage
                    )
                }
            }
        }
    }

    fun refreshStorageState() {
        val currentCatalog = _uiState.value.catalog
        val downloaded = OfflineAiModelStorage.downloadedModelIds(appContext, currentCatalog)
        val partials = currentCatalog.associate { it.id to OfflineAiModelStorage.partialBytes(appContext, it) }
        val storage = OfflineAiModelStorage.availableStorageBytes(appContext)
        _uiState.update {
            it.copy(
                downloadedModelIds = downloaded,
                partialDownloadSizes = partials,
                availableStorageBytes = storage
            )
        }
    }

    fun clearBannerMessages() {
        _uiState.update { it.copy(errorMessage = null, infoNotice = null) }
    }

    fun downloadModel(model: OfflineAiModel) {
        if (_uiState.value.downloadProgress != null) return
        _uiState.update { it.copy(errorMessage = null, infoNotice = null) }

        downloadJob = viewModelScope.launch {
            val result = downloader.downloadModel(model) { progress ->
                _uiState.update { it.copy(downloadProgress = progress) }
            }
            _uiState.update { it.copy(downloadProgress = null) }
            refreshStorageState()

            result.onSuccess {
                historyStore.setLastSelectedModelId(model.id)
                loadModel(model, _uiState.value.preferredBackend, forceReload = true, clearCache = true)
            }.onFailure { err ->
                if (err !is CancellationException) {
                    _uiState.update {
                        it.copy(errorMessage = err.message ?: "Failed to download ${model.name}")
                    }
                }
            }
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
        _uiState.update { it.copy(downloadProgress = null) }
        refreshStorageState()
    }

    fun retryActiveModelOnCpu() {
        val snapshot = _uiState.value
        val targetModel = snapshot.activeModel
            ?: snapshot.catalog.firstOrNull { snapshot.downloadedModelIds.contains(it.id) }
            ?: return
        historyStore.setPreferredBackend(OfflineAiBackendChoice.CPU)
        _uiState.update { it.copy(preferredBackend = OfflineAiBackendChoice.CPU, errorMessage = null) }
        loadModel(targetModel, OfflineAiBackendChoice.CPU, forceReload = true, clearCache = true)
    }

    fun loadModel(
        model: OfflineAiModel,
        backendChoice: OfflineAiBackendChoice = _uiState.value.preferredBackend,
        forceReload: Boolean = false,
        clearCache: Boolean = false
    ) {
        if (!OfflineAiModelStorage.isModelDownloaded(appContext, model)) {
            _uiState.update { it.copy(errorMessage = "${model.name} is not downloaded yet.") }
            return
        }

        engineScope.launch {
            engineMutex.withLock {
                val file = OfflineAiModelStorage.modelFile(appContext, model)
                val caps = inspectModelCapabilities(file.absolutePath, model)
                val profiles = buildExecutionLadder(model, backendChoice, caps)
                loadWithProfilesLocked(
                    model = model,
                    profiles = profiles,
                    capabilities = caps,
                    forceReload = forceReload,
                    clearCache = clearCache
                )
            }
        }
    }

    private fun inspectModelCapabilities(modelPath: String, model: OfflineAiModel): ModelCapabilities {
        val idAndName = "${model.id} ${model.name} ${model.fileName}".lowercase()
        val isQwen3 = idAndName.contains("qwen3")
        val looksLikeReasoningModel = isQwen3 ||
            idAndName.contains("gemma4") ||
            idAndName.contains("gemma-4") ||
            idAndName.contains("deepseek-r1") ||
            idAndName.contains("r1")

        val file = File(modelPath)
        if (!file.exists() || !file.isFile) {
            return ModelCapabilities(
                supportsGpu = model.supportsGpu,
                isReasoningModel = looksLikeReasoningModel,
                isQwen3 = isQwen3
            )
        }
        return runCatching {
            ModelInfo.from(modelPath).use { info ->
                val rawMaxContext = runCatching { info.maxContextTokens() }.getOrDefault(2048)
                val maxContext = if (rawMaxContext > 0) rawMaxContext else 2048
                val isDynamic = runCatching { info.isDynamicContext() }.getOrDefault(true)
                val supportedTextBackends = runCatching { info.supportedBackends(Modality.TEXT) }
                    .getOrDefault(emptyList())
                val supportsCpu = supportedTextBackends.isEmpty() || supportedTextBackends.contains(BackendType.CPU)
                val supportsGpu = if (supportedTextBackends.isEmpty()) {
                    model.supportsGpu
                } else {
                    supportedTextBackends.contains(BackendType.GPU)
                }
                val llmInfo = info as? ModelInfo.Llm
                val nativeSupportsThinking = runCatching {
                    llmInfo?.supportsThinking() == true
                }.getOrDefault(false)
                val supportsSpeculative = runCatching {
                    llmInfo?.hasSpeculativeDecodingSupport() == true
                }.getOrDefault(false)

                ModelCapabilities(
                    maxContextTokens = maxContext,
                    isDynamicContext = isDynamic,
                    supportsCpu = supportsCpu,
                    supportsGpu = supportsGpu,
                    supportsThinking = nativeSupportsThinking,
                    isReasoningModel = nativeSupportsThinking || looksLikeReasoningModel,
                    isQwen3 = isQwen3,
                    supportsSpeculativeDecoding = supportsSpeculative
                )
            }
        }.getOrElse { err ->
            Log.w(TAG, "ModelInfo inspection failed for ${model.id}: ${err.message}")
            ModelCapabilities(
                maxContextTokens = 2048,
                isDynamicContext = true,
                supportsCpu = true,
                supportsGpu = model.supportsGpu,
                supportsThinking = false,
                isReasoningModel = looksLikeReasoningModel,
                isQwen3 = isQwen3,
                supportsSpeculativeDecoding = false
            )
        }
    }

    private fun buildExecutionLadder(
        model: OfflineAiModel,
        preferred: OfflineAiBackendChoice,
        caps: ModelCapabilities
    ): List<ExecutionProfile> {
        // 1024 tokens keeps KV-cache compact (2x less memory bandwidth & VRAM than 2048),
        // letting GPU succeed on more devices and speeding up both prefill & token decode.
        // For static-KV models (!isDynamicContext), pass null to match compiled tensor shapes.
        val fastTokens: Int? = if (caps.isDynamicContext) {
            minOf(1024, caps.maxContextTokens).coerceAtLeast(512)
        } else {
            null
        }
        val cpuPerfThreads = Runtime.getRuntime().availableProcessors().coerceIn(4, 4)

        val gpuProfiles = if (caps.supportsGpu && model.supportsGpu) {
            listOf(
                ExecutionProfile(
                    backend = OfflineAiBackendChoice.GPU,
                    maxNumTokens = fastTokens,
                    useCacheDir = true,
                    label = "GPU"
                ),
                ExecutionProfile(
                    backend = OfflineAiBackendChoice.GPU,
                    maxNumTokens = fastTokens,
                    useCacheDir = false,
                    label = "GPU (Hemat RAM)"
                )
            )
        } else {
            emptyList()
        }

        val cpuProfiles = if (caps.supportsCpu || gpuProfiles.isEmpty()) {
            listOf(
                ExecutionProfile(
                    backend = OfflineAiBackendChoice.CPU,
                    maxNumTokens = fastTokens,
                    cpuThreads = cpuPerfThreads,
                    useCacheDir = true,
                    label = "CPU"
                ),
                ExecutionProfile(
                    backend = OfflineAiBackendChoice.CPU,
                    maxNumTokens = fastTokens,
                    cpuThreads = 2,
                    useCacheDir = false,
                    label = "CPU (Hemat RAM)"
                )
            )
        } else {
            emptyList()
        }

        return if (preferred == OfflineAiBackendChoice.GPU && gpuProfiles.isNotEmpty()) {
            gpuProfiles + cpuProfiles
        } else {
            cpuProfiles + gpuProfiles
        }
    }

    private suspend fun loadWithProfilesLocked(
        model: OfflineAiModel,
        profiles: List<ExecutionProfile>,
        capabilities: ModelCapabilities,
        forceReload: Boolean,
        clearCache: Boolean,
        silentNotice: String? = null,
        waitForGenerationToFinish: Boolean = true
    ): Boolean {
        val file = OfflineAiModelStorage.modelFile(appContext, model)
        if (!file.exists() || !file.isFile || file.length() <= 0L) {
            _uiState.update {
                it.copy(
                    isModelLoading = false,
                    isModelReady = false,
                    errorMessage = "File model ${model.name} tidak ditemukan. Silakan unduh ulang."
                )
            }
            return false
        }

        val modelPath = file.absolutePath
        if (!forceReload && loadedModelPath == modelPath && _uiState.value.isModelReady && engine != null && conversation != null) {
            return true
        }

        releaseLocked(waitForGenerationToFinish = waitForGenerationToFinish)
        _uiState.update {
            it.copy(
                activeModel = model,
                isModelLoading = true,
                isModelReady = false,
                errorMessage = null,
                infoNotice = null
            )
        }

        if (clearCache) {
            cleanStaleSidecarCaches(file)
        }

        var lastError: Throwable? = null
        val requestedBackend = profiles.firstOrNull()?.backend

        for (profile in profiles) {
            val loaded = tryInitializeProfileLocked(
                model = model,
                modelPath = modelPath,
                profile = profile,
                capabilities = capabilities,
                clearCache = clearCache
            )
            if (loaded.isSuccess) {
                val notice = silentNotice ?: if (requestedBackend != null && profile.backend != requestedBackend) {
                    "Otomatis beralih ke mode ${profile.label} agar stabil di perangkat ini"
                } else {
                    null
                }
                if (requestedBackend != null && profile.backend != requestedBackend) {
                    historyStore.setPreferredBackend(profile.backend)
                }
                _uiState.update {
                    it.copy(
                        activeModel = model,
                        preferredBackend = if (requestedBackend != null && profile.backend != requestedBackend) {
                            profile.backend
                        } else {
                            it.preferredBackend
                        },
                        activeBackend = profile.backend,
                        isModelLoading = false,
                        isModelReady = true,
                        infoNotice = notice,
                        errorMessage = null
                    )
                }
                return true
            } else {
                lastError = loaded.exceptionOrNull()
            }
        }

        engine = null
        conversation = null
        loadedModelPath = null
        activeProfile = null
        _uiState.update {
            it.copy(
                activeModel = model,
                activeBackend = null,
                isModelLoading = false,
                isModelReady = false,
                errorMessage = formatFriendlyError(lastError, model.name)
            )
        }
        return false
    }

    private suspend fun tryInitializeProfileLocked(
        model: OfflineAiModel,
        modelPath: String,
        profile: ExecutionProfile,
        capabilities: ModelCapabilities,
        clearCache: Boolean
    ): Result<Unit> {
        var candidateEngine: Engine? = null
        return try {
            val cachePath = if (profile.useCacheDir) {
                val dir = modelCacheDir(model.id, profile.backend)
                if (clearCache) {
                    runCatching { dir.deleteRecursively() }
                }
                dir.mkdirs()
                dir.absolutePath
            } else {
                // In LiteRT-LM, ":nocache" explicitly disables cache (null defaults to the model directory!)
                ":nocache"
            }

            val litertBackend = if (profile.backend == OfflineAiBackendChoice.GPU) {
                Backend.GPU()
            } else if (profile.cpuThreads != null) {
                Backend.CPU(threadCount = profile.cpuThreads)
            } else {
                Backend.CPU()
            }

            val config = EngineConfig(
                modelPath = modelPath,
                backend = litertBackend,
                maxNumTokens = profile.maxNumTokens,
                cacheDir = cachePath
            )
            val created = Engine(config)
            created.initialize()
            candidateEngine = created

            val createdConversation = createFreshConversation(created, capabilities)
            engine = created
            conversation = createdConversation
            loadedModelPath = modelPath
            activeProfile = profile
            activeCapabilities = capabilities
            historyStore.setLastSelectedModelId(model.id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            runCatching { candidateEngine?.close() }
            throw e
        } catch (t: Throwable) {
            Log.w(
                TAG,
                "Init failed for ${model.id} with profile=${profile.label} (tokens=${profile.maxNumTokens}, cache=${profile.useCacheDir}): ${t.message}",
                t
            )
            runCatching { candidateEngine?.close() }
            System.gc()
            delay(120)
            Result.failure(t)
        }
    }

    private fun cleanStaleSidecarCaches(modelFile: File) {
        val parent = modelFile.parentFile ?: return
        val baseName = modelFile.name
        runCatching {
            parent.listFiles()?.forEach { candidate ->
                val name = candidate.name
                val isModelOrPart = name.endsWith(".litertlm", ignoreCase = true) || name.endsWith(".part", ignoreCase = true)
                if (!isModelOrPart && name.startsWith(baseName)) {
                    candidate.deleteRecursively()
                }
            }
        }
    }

    fun selectBackend(choice: OfflineAiBackendChoice) {
        historyStore.setPreferredBackend(choice)
        _uiState.update { it.copy(preferredBackend = choice) }
        val active = _uiState.value.activeModel
        if (active != null && OfflineAiModelStorage.isModelDownloaded(appContext, active)) {
            loadModel(active, choice, forceReload = true, clearCache = true)
        }
    }

    fun sendMessage(rawText: String) {
        val text = rawText.trim()
        if (text.isBlank()) return

        val stateSnapshot = _uiState.value
        if (stateSnapshot.isGenerating) return

        val candidateModel = stateSnapshot.activeModel
            ?: stateSnapshot.catalog.firstOrNull { stateSnapshot.downloadedModelIds.contains(it.id) }
        if (candidateModel == null) return

        val userMessage = OfflineAiMessage(
            id = UUID.randomUUID().toString(),
            role = OfflineAiRole.USER,
            content = text
        )
        val assistantMsgId = UUID.randomUUID().toString()
        val assistantPlaceholder = OfflineAiMessage(
            id = assistantMsgId,
            role = OfflineAiRole.ASSISTANT,
            content = "",
            modelName = candidateModel.name,
            isStreaming = true
        )

        _uiState.update {
            it.copy(
                isGenerating = true,
                errorMessage = null,
                messages = it.messages + userMessage + assistantPlaceholder
            )
        }

        activeGenerationJob = engineScope.launch {
            val rawBuffer = StringBuilder()
            val thoughtBuffer = StringBuilder()
            var finalError: Throwable? = null
            var wasCancelled = false

            try {
                val modelFile = OfflineAiModelStorage.modelFile(appContext, candidateModel)
                val caps = if (loadedModelPath == modelFile.absolutePath && engine != null) {
                    activeCapabilities
                } else {
                    inspectModelCapabilities(modelFile.absolutePath, candidateModel)
                }
                val fullLadder = buildExecutionLadder(candidateModel, _uiState.value.preferredBackend, caps)

                // Ensure engine & conversation are loaded before first attempt
                if (conversation == null || engine == null || !_uiState.value.isModelReady || loadedModelPath != modelFile.absolutePath) {
                    val loaded = engineMutex.withLock {
                        loadWithProfilesLocked(
                            model = candidateModel,
                            profiles = fullLadder,
                            capabilities = caps,
                            forceReload = true,
                            clearCache = false,
                            waitForGenerationToFinish = false
                        )
                    }
                    if (!loaded || conversation == null) {
                        finalError = IllegalStateException(
                            _uiState.value.errorMessage ?: "Model ${candidateModel.name} gagal dimuat."
                        )
                    }
                }

                if (finalError == null) {
                    // Track profiles we've already tried during this turn so if invoke() fails
                    // (e.g. "Failed to allocate tensors" / Status Code 13), we step cleanly down
                    // to lower maxNumTokens, :nocache, or alternate backend (GPU <-> CPU) and retry!
                    val triedProfiles = mutableSetOf<ExecutionProfile>()
                    activeProfile?.let { triedProfiles.add(it) }

                    var hasRetriedResetSameEngine = false
                    var switchedFallbackProfile: ExecutionProfile? = null

                    while (true) {
                        rawBuffer.setLength(0)
                        thoughtBuffer.setLength(0)
                        var lastPublishedVisible = ""
                        var lastUiPublishMs = 0L
                        try {
                            val activeConv = conversation
                                ?: throw IllegalStateException("Sesi AI belum siap")
                            // On Qwen3, appending /no_think guarantees instant direct replies even when
                            // the .litertlm bundle lacks native ThinkingConfig channel metadata.
                            val promptForModel = if (activeCapabilities.isQwen3 && !text.contains("/think") && !text.contains("/no_think")) {
                                "$text\n/no_think"
                            } else {
                                text
                            }
                            val replies = if (activeCapabilities.isReasoningModel) {
                                runCatching {
                                    activeConv.sendMessageAsync(promptForModel, NO_THINK_EXTRA_CONTEXT)
                                }.getOrElse {
                                    activeConv.sendMessageAsync(promptForModel)
                                }
                            } else {
                                activeConv.sendMessageAsync(promptForModel)
                            }
                            replies.collect { chunk ->
                                val chunkText = extractChunkText(chunk)
                                if (chunkText.isNotEmpty()) {
                                    rawBuffer.append(chunkText)
                                    val nowMs = System.currentTimeMillis()
                                    val shouldPublish = lastPublishedVisible.isEmpty() || (nowMs - lastUiPublishMs) >= STREAM_UI_THROTTLE_MS
                                    if (shouldPublish) {
                                        val visible = cleanModelOutput(rawBuffer.toString(), isFinal = false)
                                        if (visible != lastPublishedVisible) {
                                            lastPublishedVisible = visible
                                            lastUiPublishMs = nowMs
                                            _uiState.update { current ->
                                                current.copy(
                                                    messages = current.messages.map { msg ->
                                                        if (msg.id == assistantMsgId) {
                                                            msg.copy(content = visible, isStreaming = true)
                                                        } else {
                                                            msg
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    val channelText = extractChannelFallbackText(chunk)
                                    if (channelText.isNotEmpty()) {
                                        thoughtBuffer.append(channelText)
                                    }
                                }
                            }
                            finalError = null
                            break
                        } catch (e: CancellationException) {
                            wasCancelled = true
                            throw e
                        } catch (t: Throwable) {
                            Log.e(
                                TAG,
                                "Inference failed on profile=${activeProfile?.label} (tokens=${activeProfile?.maxNumTokens}): ${t.message}",
                                t
                            )
                            val partialVisible = cleanModelOutput(rawBuffer.toString(), isFinal = true)
                            if (partialVisible.isNotBlank()) {
                                finalError = null
                                break
                            }
                            finalError = t

                            val remainingProfiles = fullLadder.filterNot { it in triedProfiles }
                            val shouldFallbackProfile = remainingProfiles.isNotEmpty() &&
                                (isAllocationOrExecutorError(t) || activeProfile?.backend == OfflineAiBackendChoice.GPU)

                            if (shouldFallbackProfile) {
                                // Step to the next safer ExecutionProfile (lower maxNumTokens / :nocache / GPU<->CPU)
                                val nextProfile = remainingProfiles.first()
                                Log.w(
                                    TAG,
                                    "Executor/backend failure detected; switching to fallback profile ${nextProfile.label} (maxTokens=${nextProfile.maxNumTokens}, cache=${nextProfile.useCacheDir})"
                                )
                                val switched = engineMutex.withLock {
                                    loadWithProfilesLocked(
                                        model = candidateModel,
                                        profiles = remainingProfiles,
                                        capabilities = caps,
                                        forceReload = true,
                                        clearCache = true,
                                        silentNotice = "Menyesuaikan memori AI (${nextProfile.label})...",
                                        waitForGenerationToFinish = false
                                    )
                                }
                                val chosen = activeProfile
                                if (chosen != null) {
                                    val chosenIdx = remainingProfiles.indexOf(chosen)
                                    if (chosenIdx >= 0) {
                                        triedProfiles.addAll(remainingProfiles.take(chosenIdx + 1))
                                    } else {
                                        triedProfiles.add(chosen)
                                    }
                                    switchedFallbackProfile = chosen
                                } else {
                                    triedProfiles.addAll(remainingProfiles)
                                }
                                if (switched && conversation != null) {
                                    continue
                                } else {
                                    break
                                }
                            } else if (!hasRetriedResetSameEngine && engine != null) {
                                // One clean conversation reset retry (handles context-full or stale conversation state)
                                hasRetriedResetSameEngine = true
                                val recreated = engineMutex.withLock {
                                    val currentEngine = engine ?: return@withLock false
                                    runCatching { conversation?.close() }
                                    conversation = runCatching {
                                        createFreshConversation(currentEngine, activeCapabilities)
                                    }.getOrNull()
                                    conversation != null
                                }
                                if (recreated) {
                                    continue
                                } else {
                                    break
                                }
                            } else {
                                break
                            }
                        }
                    }

                    if (finalError == null && switchedFallbackProfile != null) {
                        val label = switchedFallbackProfile.label
                        _uiState.update {
                            it.copy(infoNotice = "Berjalan di mode $label agar stabil di perangkat ini")
                        }
                    }
                }
            } catch (e: CancellationException) {
                wasCancelled = true
                throw e
            } finally {
                activeGenerationJob = null
                val primaryCleaned = cleanModelOutput(rawBuffer.toString(), isFinal = true)
                val finalCleaned = if (primaryCleaned.isNotBlank()) {
                    primaryCleaned
                } else {
                    cleanModelOutput(thoughtBuffer.toString(), isFinal = true)
                }
                val resolvedError = when {
                    wasCancelled -> null
                    finalCleaned.isNotBlank() -> null
                    finalError != null -> formatFriendlyError(finalError, candidateModel.name)
                    else -> "Model tidak menghasilkan jawaban. Coba kirim ulang atau muat ulang mode CPU."
                }

                _uiState.update { current ->
                    val updatedList = current.messages.mapNotNull { msg ->
                        if (msg.id == assistantMsgId) {
                            if (finalCleaned.isBlank()) null else msg.copy(content = finalCleaned, isStreaming = false)
                        } else {
                            msg
                        }
                    }
                    current.copy(
                        isGenerating = false,
                        errorMessage = if (finalCleaned.isNotBlank() || wasCancelled) null else (resolvedError ?: current.errorMessage),
                        messages = updatedList
                    )
                }
                persistActiveSession()
            }
        }
    }

    private fun isAllocationOrExecutorError(error: Throwable): Boolean {
        val msg = error.message.orEmpty()
        return error is OutOfMemoryError ||
            msg.contains("allocate tensors", ignoreCase = true) ||
            msg.contains("Failed to invoke", ignoreCase = true) ||
            msg.contains("Status Code: 13", ignoreCase = true) ||
            msg.contains("Status Code:", ignoreCase = true) ||
            msg.contains("RESOURCE_EXHAUSTED", ignoreCase = true) ||
            msg.contains("INTERNAL", ignoreCase = true) ||
            msg.contains("FAILED_PRECONDITION", ignoreCase = true) ||
            msg.contains("INVALID_ARGUMENT", ignoreCase = true) ||
            msg.contains("OpenCL", ignoreCase = true) ||
            msg.contains("Vulkan", ignoreCase = true) ||
            msg.contains("delegate", ignoreCase = true) ||
            msg.contains("GPU", ignoreCase = true) ||
            msg.contains("compiled model", ignoreCase = true)
    }

    fun regenerateLastResponse() {
        val snapshot = _uiState.value
        if (snapshot.isGenerating) return
        val lastUserIndex = snapshot.messages.indexOfLast { it.role == OfflineAiRole.USER }
        if (lastUserIndex < 0) return
        val promptToRetry = snapshot.messages[lastUserIndex].content
        val trimmedHistory = snapshot.messages.take(lastUserIndex)
        _uiState.update { it.copy(messages = trimmedHistory, errorMessage = null) }
        sendMessage(promptToRetry)
    }

    fun stopGenerating() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { conversation?.cancelProcess() }
            activeGenerationJob?.cancel()
        }
    }

    fun startNewChat() {
        engineScope.launch {
            engineMutex.withLock {
                while (_uiState.value.isGenerating) {
                    runCatching { conversation?.cancelProcess() }
                    delay(100)
                }
                val currentEngine = engine
                if (currentEngine != null) {
                    runCatching { conversation?.close() }
                    conversation = null
                    try {
                        conversation = createFreshConversation(currentEngine, activeCapabilities)
                    } catch (e: Throwable) {
                        _uiState.update { it.copy(errorMessage = formatFriendlyError(e, it.activeModel?.name)) }
                    }
                }
                _uiState.update {
                    it.copy(
                        currentSessionId = UUID.randomUUID().toString(),
                        messages = emptyList(),
                        errorMessage = null
                    )
                }
            }
        }
    }

    fun selectSession(sessionId: String) {
        val target = _uiState.value.sessions.firstOrNull { it.id == sessionId } ?: return
        engineScope.launch {
            engineMutex.withLock {
                while (_uiState.value.isGenerating) {
                    runCatching { conversation?.cancelProcess() }
                    delay(100)
                }
                val currentEngine = engine
                if (currentEngine != null) {
                    runCatching { conversation?.close() }
                    conversation = null
                    try {
                        conversation = createFreshConversation(currentEngine, activeCapabilities)
                    } catch (e: Throwable) {
                        _uiState.update { it.copy(errorMessage = formatFriendlyError(e, it.activeModel?.name)) }
                    }
                }
                _uiState.update {
                    it.copy(
                        currentSessionId = target.id,
                        messages = target.messages,
                        errorMessage = null
                    )
                }
            }
        }
    }

    fun deleteSession(sessionId: String) {
        val isDeletingCurrent = _uiState.value.currentSessionId == sessionId
        _uiState.update { current ->
            val remaining = current.sessions.filterNot { it.id == sessionId }
            current.copy(
                sessions = remaining,
                currentSessionId = if (isDeletingCurrent) UUID.randomUUID().toString() else current.currentSessionId,
                messages = if (isDeletingCurrent) emptyList() else current.messages
            )
        }
        val toSave = _uiState.value.sessions
        viewModelScope.launch(Dispatchers.IO) {
            historyStore.saveSessions(toSave)
        }
        if (isDeletingCurrent) {
            engineScope.launch {
                engineMutex.withLock {
                    val currentEngine = engine ?: return@withLock
                    runCatching { conversation?.close() }
                    conversation = runCatching {
                        createFreshConversation(currentEngine, activeCapabilities)
                    }.getOrNull()
                }
            }
        }
    }

    private fun persistActiveSession() {
        val snapshot = _uiState.value
        val validMessages = snapshot.messages.filter { !it.isStreaming && it.content.isNotBlank() }
        if (validMessages.isEmpty()) return

        val updatedSession = OfflineAiChatSession(
            id = snapshot.currentSessionId,
            title = OfflineAiHistoryStore.buildSessionTitle(validMessages),
            messages = validMessages,
            updatedAt = System.currentTimeMillis(),
            modelName = snapshot.activeModel?.name
        )

        val updatedSessions = (listOf(updatedSession) + snapshot.sessions.filterNot { it.id == updatedSession.id })
            .sortedByDescending { it.updatedAt }

        _uiState.update { it.copy(sessions = updatedSessions) }
        viewModelScope.launch(Dispatchers.IO) {
            historyStore.saveSessions(updatedSessions)
        }
    }

    fun deleteModel(model: OfflineAiModel) {
        if (_uiState.value.downloadProgress?.modelId == model.id) {
            cancelDownload()
        }
        engineScope.launch {
            engineMutex.withLock {
                val isDeletingActive = _uiState.value.activeModel?.id == model.id
                if (isDeletingActive) {
                    releaseLocked()
                }
                OfflineAiModelStorage.deleteModel(appContext, model)
                runCatching { modelCacheDir(model.id, OfflineAiBackendChoice.GPU).deleteRecursively() }
                runCatching { modelCacheDir(model.id, OfflineAiBackendChoice.CPU).deleteRecursively() }
                if (historyStore.getLastSelectedModelId() == model.id) {
                    historyStore.setLastSelectedModelId(null)
                }
                refreshStorageState()
            }
        }
    }

    private fun createFreshConversation(
        initializedEngine: Engine,
        caps: ModelCapabilities
    ): Conversation {
        val systemPrompt = Contents.of(
            if (caps.isQwen3) {
                "Reply concisely and directly in the user's language. /no_think"
            } else {
                "Reply concisely and directly in the user's language."
            }
        )
        val fastSampler = SamplerConfig(
            topK = 20,
            topP = 0.85,
            temperature = 0.4
        )
        return try {
            initializedEngine.createConversation(
                ConversationConfig(
                    systemInstruction = systemPrompt,
                    samplerConfig = fastSampler,
                    extraContext = if (caps.isReasoningModel) NO_THINK_EXTRA_CONTEXT else emptyMap(),
                    prefillPrefaceOnInit = false,
                    maxOutputToken = MAX_OUTPUT_TOKENS,
                    thinkingConfig = if (caps.supportsThinking) ThinkingConfig(false, 0) else null,
                    enableSpeculativeDecoding = if (caps.supportsSpeculativeDecoding) true else null
                )
            )
        } catch (t: Throwable) {
            Log.w(TAG, "Full ConversationConfig rejected (${t.message}); retrying with basic ConversationConfig")
            try {
                initializedEngine.createConversation(
                    ConversationConfig(
                        systemInstruction = systemPrompt,
                        samplerConfig = fastSampler,
                        extraContext = if (caps.isReasoningModel) NO_THINK_EXTRA_CONTEXT else emptyMap(),
                        maxOutputToken = MAX_OUTPUT_TOKENS
                    )
                )
            } catch (t2: Throwable) {
                Log.w(TAG, "Basic ConversationConfig rejected (${t2.message}); retrying with default ConversationConfig")
                initializedEngine.createConversation(ConversationConfig())
            }
        }
    }

    private fun extractChunkText(chunk: Message?): String {
        if (chunk == null) return ""
        return chunk.toString()
    }

    private fun extractChannelFallbackText(chunk: Message?): String {
        if (chunk == null || chunk.channels.isEmpty()) return ""
        return chunk.channels.values.joinToString("")
    }

    private fun cleanModelOutput(raw: String, isFinal: Boolean): String {
        if (raw.isEmpty()) return ""
        val withoutCompletedThink = THINK_BLOCK_REGEX.replace(raw, "")
        val cleaned = if (withoutCompletedThink.contains("<think>")) {
            val beforeThink = withoutCompletedThink.substringBefore("<think>").trim()
            if (beforeThink.isNotEmpty() || !isFinal) {
                beforeThink
            } else {
                withoutCompletedThink.replace("<think>", "").replace("</think>", "").trim()
            }
        } else {
            withoutCompletedThink.trimStart()
        }

        if (isFinal && cleaned.isBlank() && raw.isNotBlank()) {
            return raw.replace("<think>", "").replace("</think>", "").trim()
        }
        return cleaned
    }

    private fun modelCacheDir(modelId: String, backend: OfflineAiBackendChoice): File {
        val safeId = SAFE_CACHE_ID_REGEX.replace(modelId, "_")
        return File(appContext.cacheDir, "litertlm_cache/${safeId}_${backend.name.lowercase()}")
    }

    private fun formatFriendlyError(error: Throwable?, modelName: String?): String {
        val rawMsg = error?.message?.trim().orEmpty()
        val label = modelName ?: "model AI"
        return when {
            rawMsg.contains("allocate tensors", ignoreCase = true) || rawMsg.contains("RESOURCE_EXHAUSTED", ignoreCase = true) ->
                "Memori perangkat tidak cukup untuk alokasi tensor $label (atau file model rusak). Tutup aplikasi lain, atau hapus & unduh ulang $label di menu Pilih Model."
            error is OutOfMemoryError || rawMsg.contains("out of memory", ignoreCase = true) || rawMsg.contains("oom", ignoreCase = true) ->
                "RAM tidak cukup untuk menjalankan $label. Tutup aplikasi lain atau pakai model Qwen3 0.6B."
            rawMsg.contains("OpenCL", ignoreCase = true) || rawMsg.contains("GPU", ignoreCase = true) ->
                "GPU tidak mendukung $label. Tap Coba Lagi untuk beralih ke mode CPU."
            rawMsg.contains("corrupt", ignoreCase = true) || rawMsg.contains("invalid", ignoreCase = true) || rawMsg.contains("flatbuffer", ignoreCase = true) || rawMsg.contains("zip", ignoreCase = true) ->
                "File $label rusak atau tidak lengkap. Hapus lalu unduh ulang di menu Pilih Model."
            rawMsg.isNotBlank() ->
                "Gagal memproses AI ($rawMsg)"
            else ->
                "Gagal menjalankan $label di perangkat ini. Tap Coba Lagi untuk memuat ulang di mode CPU."
        }
    }

    private suspend fun releaseLocked(waitForGenerationToFinish: Boolean = true) {
        _uiState.update { it.copy(isModelReady = false, isModelLoading = false) }
        if (waitForGenerationToFinish) {
            while (_uiState.value.isGenerating) {
                runCatching { conversation?.cancelProcess() }
                delay(100)
            }
        }
        runCatching { conversation?.close() }
        conversation = null
        runCatching { engine?.close() }
        engine = null
        loadedModelPath = null
        activeProfile = null
        _uiState.update { it.copy(activeBackend = null, isModelReady = false) }
    }

    override fun onCleared() {
        downloadJob?.cancel()
        engineScope.launch {
            engineMutex.withLock { releaseLocked() }
            engineExecutor.shutdown()
        }.invokeOnCompletion { engineScope.cancel() }
    }

    companion object {
        private const val TAG = "OfflineAiViewModel"
        private const val MAX_OUTPUT_TOKENS = 384
        private const val STREAM_UI_THROTTLE_MS = 50L
        private val NO_THINK_EXTRA_CONTEXT: Map<String, Any> = mapOf("enable_thinking" to false)
        private val THINK_BLOCK_REGEX = Regex("<think>[\\s\\S]*?</think>\\s*")
        private val SAFE_CACHE_ID_REGEX = Regex("[^a-zA-Z0-9._-]")
    }
}
