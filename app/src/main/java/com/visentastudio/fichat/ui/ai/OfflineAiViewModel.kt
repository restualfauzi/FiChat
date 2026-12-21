package com.visentastudio.fichat.ui.ai

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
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
    val preferredBackend: OfflineAiBackendChoice = OfflineAiBackendChoice.CPU,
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

class OfflineAiViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val downloader = OfflineAiModelDownloader(appContext)
    private val catalogFetcher = OfflineAiCatalogFetcher(appContext)
    private val historyStore = OfflineAiHistoryStore(appContext)

    // Single-thread executor & dedicated scope owning LiteRT-LM Engine & Conversation lifecycle
    private val engineExecutor = Executors.newSingleThreadExecutor()
    private val engineScope = CoroutineScope(SupervisorJob() + engineExecutor.asCoroutineDispatcher())
    private val engineMutex = Mutex()

    private var engine: Engine? = null
    private var conversation: Conversation? = null
    private var loadedModelPath: String? = null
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
            loadModel(lastModel, preferredBackend)
        }

        refreshOnlineCatalog(userInitiated = false)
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
                loadModel(model, _uiState.value.preferredBackend, forceReload = true)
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
                loadModelLocked(
                    model = model,
                    backendChoice = backendChoice,
                    forceReload = forceReload,
                    clearCache = clearCache
                )
            }
        }
    }

    private suspend fun loadModelLocked(
        model: OfflineAiModel,
        backendChoice: OfflineAiBackendChoice,
        forceReload: Boolean,
        clearCache: Boolean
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

        releaseLocked()
        _uiState.update {
            it.copy(
                activeModel = model,
                isModelLoading = true,
                isModelReady = false,
                errorMessage = null,
                infoNotice = null
            )
        }

        val tryGpuFirst = backendChoice == OfflineAiBackendChoice.GPU && model.supportsGpu
        val attemptOrder = if (tryGpuFirst) {
            listOf(OfflineAiBackendChoice.GPU, OfflineAiBackendChoice.CPU)
        } else {
            listOf(OfflineAiBackendChoice.CPU)
        }

        var lastError: Throwable? = null
        var fellBackFromGpu = false

        for (candidateBackend in attemptOrder) {
            val cacheDirFile = modelCacheDir(model.id, candidateBackend)
            if (clearCache) {
                runCatching { cacheDirFile.deleteRecursively() }
            }

            // Try with cacheDir first; if CPU fails on cached weights, retry once with cache wiped & disabled
            val cacheAttempts = if (candidateBackend == OfflineAiBackendChoice.CPU) {
                listOf(cacheDirFile.apply { mkdirs() }.absolutePath, null)
            } else {
                listOf(cacheDirFile.apply { mkdirs() }.absolutePath)
            }

            for ((attemptIdx, cachePath) in cacheAttempts.withIndex()) {
                var candidateEngine: Engine? = null
                try {
                    if (attemptIdx > 0) {
                        runCatching { cacheDirFile.deleteRecursively() }
                    }
                    val litertBackend = if (candidateBackend == OfflineAiBackendChoice.GPU) {
                        Backend.GPU()
                    } else {
                        Backend.CPU()
                    }
                    val config = EngineConfig(
                        modelPath = modelPath,
                        backend = litertBackend,
                        cacheDir = cachePath
                    )
                    val created = Engine(config)
                    created.initialize()
                    candidateEngine = created

                    val createdConversation = createFreshConversation(created)
                    engine = created
                    conversation = createdConversation
                    loadedModelPath = modelPath
                    historyStore.setLastSelectedModelId(model.id)

                    if (fellBackFromGpu) {
                        historyStore.setPreferredBackend(OfflineAiBackendChoice.CPU)
                    }

                    _uiState.update {
                        it.copy(
                            activeModel = model,
                            preferredBackend = if (fellBackFromGpu) OfflineAiBackendChoice.CPU else it.preferredBackend,
                            activeBackend = candidateBackend,
                            isModelLoading = false,
                            isModelReady = true,
                            infoNotice = if (fellBackFromGpu) {
                                "GPU tidak tersedia di perangkat ini — berjalan di mode CPU"
                            } else {
                                null
                            },
                            errorMessage = null
                        )
                    }
                    return true
                } catch (e: CancellationException) {
                    runCatching { candidateEngine?.close() }
                    throw e
                } catch (t: Throwable) {
                    Log.w(TAG, "Init failed for ${model.id} on $candidateBackend (cache=$cachePath): ${t.message}", t)
                    runCatching { candidateEngine?.close() }
                    lastError = t
                    if (candidateBackend == OfflineAiBackendChoice.GPU) {
                        fellBackFromGpu = true
                    }
                }
            }
        }

        engine = null
        conversation = null
        loadedModelPath = null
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

        engineScope.launch {
            var rawAccumulated = ""
            var finalError: Throwable? = null
            var wasCancelled = false

            try {
                // Ensure engine & conversation are loaded before sending
                if (conversation == null || engine == null || !_uiState.value.isModelReady) {
                    val loaded = loadModelLocked(
                        model = candidateModel,
                        backendChoice = _uiState.value.preferredBackend,
                        forceReload = true,
                        clearCache = false
                    )
                    if (!loaded || conversation == null) {
                        finalError = IllegalStateException(
                            _uiState.value.errorMessage ?: "Model ${candidateModel.name} gagal dimuat."
                        )
                    }
                }

                if (finalError == null) {
                    // Up to 2 automatic attempts:
                    // Attempt 0: active conversation on current backend
                    // Attempt 1 (if Attempt 0 threw before emitting visible text):
                    //   - If GPU failed -> fall back to CPU cleanly and retry
                    //   - If CPU failed -> reset conversation / reload engine cleanly and retry
                    for (attempt in 0..1) {
                        rawAccumulated = ""
                        try {
                            val activeConv = conversation
                                ?: throw IllegalStateException("Sesi AI belum siap")
                            val replies = activeConv.sendMessageAsync(text)
                            replies.collect { chunk ->
                                val chunkText = extractChunkText(chunk)
                                if (chunkText.isNotEmpty()) {
                                    rawAccumulated += chunkText
                                    val visible = cleanModelOutput(rawAccumulated, isFinal = false)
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
                            finalError = null
                            break
                        } catch (e: CancellationException) {
                            wasCancelled = true
                            throw e
                        } catch (t: Throwable) {
                            Log.e(TAG, "Inference attempt $attempt failed on ${_uiState.value.activeBackend}: ${t.message}", t)
                            val partialVisible = cleanModelOutput(rawAccumulated, isFinal = true)
                            if (partialVisible.isNotBlank()) {
                                // Partial reply already streamed — keep it instead of throwing an error
                                finalError = null
                                break
                            }
                            finalError = t

                            if (attempt == 0) {
                                val currentBackend = _uiState.value.activeBackend
                                if (currentBackend == OfflineAiBackendChoice.GPU) {
                                    Log.w(TAG, "GPU inference failed; falling back to CPU and retrying automatically")
                                    historyStore.setPreferredBackend(OfflineAiBackendChoice.CPU)
                                    val cpuOk = loadModelLocked(
                                        model = candidateModel,
                                        backendChoice = OfflineAiBackendChoice.CPU,
                                        forceReload = true,
                                        clearCache = true
                                    )
                                    if (cpuOk) {
                                        _uiState.update {
                                            it.copy(
                                                preferredBackend = OfflineAiBackendChoice.CPU,
                                                infoNotice = "GPU gagal memproses chat — otomatis beralih ke mode CPU"
                                            )
                                        }
                                        continue
                                    } else {
                                        break
                                    }
                                } else {
                                    // Reset poisoned conversation or reload CPU engine with fresh cache
                                    val recovered = recoverCpuConversationLocked(candidateModel)
                                    if (recovered) {
                                        continue
                                    } else {
                                        break
                                    }
                                }
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                wasCancelled = true
                throw e
            } finally {
                val finalCleaned = cleanModelOutput(rawAccumulated, isFinal = true)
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
                        errorMessage = resolvedError ?: current.errorMessage,
                        messages = updatedList
                    )
                }
                persistActiveSession()
            }
        }
    }

    private suspend fun recoverCpuConversationLocked(model: OfflineAiModel): Boolean {
        val currentEngine = engine
        if (currentEngine != null) {
            runCatching { conversation?.close() }
            conversation = null
            val fresh = runCatching { createFreshConversation(currentEngine) }.getOrNull()
            if (fresh != null) {
                conversation = fresh
                return true
            }
        }
        return loadModelLocked(
            model = model,
            backendChoice = OfflineAiBackendChoice.CPU,
            forceReload = true,
            clearCache = true
        )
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
        engineScope.launch {
            runCatching { conversation?.cancelProcess() }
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
                        conversation = createFreshConversation(currentEngine)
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
                        conversation = createFreshConversation(currentEngine)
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
                    conversation = runCatching { createFreshConversation(currentEngine) }.getOrNull()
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

    private fun createFreshConversation(initializedEngine: Engine): Conversation {
        return try {
            initializedEngine.createConversation(
                ConversationConfig(
                    systemInstruction = Contents.of(
                        "You are FiChat Assistance Offline, a concise, helpful on-device assistant running completely offline without internet. " +
                            "Always respond clearly in the same language the user writes in."
                    ),
                    samplerConfig = SamplerConfig(
                        topK = 40,
                        topP = 0.95,
                        temperature = 0.7
                    )
                )
            )
        } catch (t: Throwable) {
            Log.w(TAG, "Custom ConversationConfig rejected (${t.message}); retrying with default ConversationConfig")
            initializedEngine.createConversation(ConversationConfig())
        }
    }

    private fun extractChunkText(chunk: Any?): String {
        if (chunk == null) return ""
        val str = chunk.toString()
        if (str.isBlank() && str != " " && str != "\n") return str
        return str
    }

    private fun cleanModelOutput(raw: String, isFinal: Boolean): String {
        if (raw.isEmpty()) return ""
        // Strip completed Qwen3/DeepSeek <think>...</think> blocks
        val withoutCompletedThink = raw.replace(Regex("<think>[\\s\\S]*?</think>\\s*"), "")
        val cleaned = if (withoutCompletedThink.contains("<think>")) {
            val beforeThink = withoutCompletedThink.substringBefore("<think>").trim()
            if (beforeThink.isNotEmpty() || !isFinal) {
                beforeThink
            } else {
                // On completion, if the model spent the whole reply inside <think> without closing </think>,
                // display the stripped text so the answer never vanishes.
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
        val safeId = modelId.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return File(appContext.cacheDir, "litertlm_cache/${safeId}_${backend.name.lowercase()}")
    }

    private fun formatFriendlyError(error: Throwable?, modelName: String?): String {
        val rawMsg = error?.message?.trim().orEmpty()
        val label = modelName ?: "model AI"
        return when {
            error is OutOfMemoryError || rawMsg.contains("out of memory", ignoreCase = true) || rawMsg.contains("oom", ignoreCase = true) ->
                "RAM tidak cukup untuk menjalankan $label. Coba tutup aplikasi lain atau pakai model Qwen3 0.6B."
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

    private suspend fun releaseLocked() {
        _uiState.update { it.copy(isModelReady = false, isModelLoading = false) }
        while (_uiState.value.isGenerating) {
            runCatching { conversation?.cancelProcess() }
            delay(100)
        }
        runCatching { conversation?.close() }
        conversation = null
        runCatching { engine?.close() }
        engine = null
        loadedModelPath = null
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
    }
}
