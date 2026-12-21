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

        // Start on a clean ChatGPT-style fresh thread while keeping all past threads in the sidebar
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

        // Automatically warm up the previously selected (or first downloaded) model off the main thread
        val lastModel = OfflineAiModelCatalog.findById(historyStore.getLastSelectedModelId(), initialCatalog)
            ?.takeIf { downloaded.contains(it.id) }
            ?: initialCatalog.firstOrNull { downloaded.contains(it.id) }

        if (lastModel != null) {
            loadModel(lastModel, preferredBackend)
        }

        // Silently sync additional public LiteRT-LM models from Hugging Face if online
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
                loadModel(model, _uiState.value.preferredBackend)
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

    fun loadModel(
        model: OfflineAiModel,
        backendChoice: OfflineAiBackendChoice = _uiState.value.preferredBackend,
        forceReload: Boolean = false
    ) {
        val file = OfflineAiModelStorage.modelFile(appContext, model)
        if (!OfflineAiModelStorage.isModelDownloaded(appContext, model)) {
            _uiState.update { it.copy(errorMessage = "${model.name} is not downloaded yet.") }
            return
        }

        engineScope.launch {
            engineMutex.withLock {
                val modelPath = file.absolutePath
                if (!forceReload && loadedModelPath == modelPath && _uiState.value.isModelReady) {
                    return@launch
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

                val requestedBackend = if (backendChoice == OfflineAiBackendChoice.GPU && model.supportsGpu) {
                    Backend.GPU()
                } else {
                    Backend.CPU()
                }

                var initializedEngine: Engine? = null
                var actualBackend = if (requestedBackend is Backend.GPU) {
                    OfflineAiBackendChoice.GPU
                } else {
                    OfflineAiBackendChoice.CPU
                }
                var fallbackNotice: String? = null

                try {
                    val config = EngineConfig(
                        modelPath = modelPath,
                        backend = requestedBackend,
                        cacheDir = appContext.cacheDir.path
                    )
                    val candidate = Engine(config)
                    candidate.initialize()
                    initializedEngine = candidate
                } catch (gpuOrPrimaryError: Exception) {
                    Log.w(TAG, "Primary backend ($actualBackend) init failed: ${gpuOrPrimaryError.message}")
                    if (actualBackend == OfflineAiBackendChoice.GPU) {
                        // Automatic fallback from GPU to CPU
                        try {
                            val cpuConfig = EngineConfig(
                                modelPath = modelPath,
                                backend = Backend.CPU(),
                                cacheDir = appContext.cacheDir.path
                            )
                            val cpuCandidate = Engine(cpuConfig)
                            cpuCandidate.initialize()
                            initializedEngine = cpuCandidate
                            actualBackend = OfflineAiBackendChoice.CPU
                            fallbackNotice = "GPU unavailable on this device — running on CPU"
                        } catch (cpuError: Exception) {
                            Log.e(TAG, "CPU fallback init failed", cpuError)
                            _uiState.update {
                                it.copy(
                                    isModelLoading = false,
                                    isModelReady = false,
                                    activeBackend = null,
                                    errorMessage = cpuError.message ?: "Failed to initialize ${model.name}"
                                )
                            }
                            return@launch
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isModelLoading = false,
                                isModelReady = false,
                                activeBackend = null,
                                errorMessage = gpuOrPrimaryError.message ?: "Failed to initialize ${model.name}"
                            )
                        }
                        return@launch
                    }
                }

                try {
                    val createdConversation = createFreshConversation(initializedEngine)
                    engine = initializedEngine
                    conversation = createdConversation
                    loadedModelPath = modelPath
                    historyStore.setLastSelectedModelId(model.id)

                    _uiState.update {
                        it.copy(
                            activeModel = model,
                            activeBackend = actualBackend,
                            isModelLoading = false,
                            isModelReady = true,
                            infoNotice = fallbackNotice,
                            errorMessage = null
                        )
                    }
                } catch (convError: Exception) {
                    Log.e(TAG, "Conversation creation failed", convError)
                    runCatching { initializedEngine.close() }
                    engine = null
                    conversation = null
                    loadedModelPath = null
                    _uiState.update {
                        it.copy(
                            isModelLoading = false,
                            isModelReady = false,
                            activeBackend = null,
                            errorMessage = convError.message ?: "Failed to open AI conversation"
                        )
                    }
                }
            }
        }
    }

    fun selectBackend(choice: OfflineAiBackendChoice) {
        historyStore.setPreferredBackend(choice)
        _uiState.update { it.copy(preferredBackend = choice) }
        val active = _uiState.value.activeModel
        if (active != null && OfflineAiModelStorage.isModelDownloaded(appContext, active)) {
            loadModel(active, choice, forceReload = true)
        }
    }

    fun sendMessage(rawText: String) {
        val text = rawText.trim()
        if (text.isBlank()) return

        val stateSnapshot = _uiState.value
        if (!stateSnapshot.isModelReady || stateSnapshot.isGenerating) return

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
            modelName = stateSnapshot.activeModel?.name,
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
            try {
                val activeConv = conversation ?: throw IllegalStateException("AI conversation is not ready")
                val replies = activeConv.sendMessageAsync(text)
                replies.collect { chunk ->
                    rawAccumulated += chunk.toString()
                    val cleaned = cleanModelOutput(rawAccumulated)
                    _uiState.update { current ->
                        current.copy(
                            messages = current.messages.map { msg ->
                                if (msg.id == assistantMsgId) {
                                    msg.copy(content = cleaned, isStreaming = true)
                                } else {
                                    msg
                                }
                            }
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error generating offline AI reply", e)
                val errText = e.message ?: "Generation interrupted"
                _uiState.update { current ->
                    val cleaned = cleanModelOutput(rawAccumulated)
                    current.copy(
                        errorMessage = if (cleaned.isBlank()) errText else null,
                        messages = if (cleaned.isBlank()) {
                            current.messages.filterNot { it.id == assistantMsgId }
                        } else {
                            current.messages.map { msg ->
                                if (msg.id == assistantMsgId) {
                                    msg.copy(content = cleaned, isStreaming = false)
                                } else {
                                    msg
                                }
                            }
                        }
                    )
                }
            } finally {
                val finalCleaned = cleanModelOutput(rawAccumulated)
                _uiState.update { current ->
                    val updatedList = current.messages.mapNotNull { msg ->
                        if (msg.id == assistantMsgId) {
                            if (finalCleaned.isBlank()) null else msg.copy(content = finalCleaned, isStreaming = false)
                        } else {
                            msg
                        }
                    }
                    current.copy(isGenerating = false, messages = updatedList)
                }
                persistActiveSession()
            }
        }
    }

    fun regenerateLastResponse() {
        val snapshot = _uiState.value
        if (!snapshot.isModelReady || snapshot.isGenerating) return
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
                    } catch (e: Exception) {
                        _uiState.update { it.copy(errorMessage = e.message) }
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
                    } catch (e: Exception) {
                        _uiState.update { it.copy(errorMessage = e.message) }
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
                if (historyStore.getLastSelectedModelId() == model.id) {
                    historyStore.setLastSelectedModelId(null)
                }
                refreshStorageState()
            }
        }
    }

    private fun createFreshConversation(initializedEngine: Engine): Conversation {
        return initializedEngine.createConversation(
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
    }

    private fun cleanModelOutput(raw: String): String {
        // Strip Qwen3 empty or completed <think>...</think> blocks cleanly while keeping visible answer text
        val withoutCompletedThink = raw.replace(Regex("<think>[\\s\\S]*?</think>\\s*"), "")
        return if (withoutCompletedThink.contains("<think>")) {
            val beforeThink = withoutCompletedThink.substringBefore("<think>").trim()
            beforeThink
        } else {
            withoutCompletedThink.trimStart()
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
        _uiState.update { it.copy(activeModel = null, activeBackend = null, isModelReady = false) }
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
