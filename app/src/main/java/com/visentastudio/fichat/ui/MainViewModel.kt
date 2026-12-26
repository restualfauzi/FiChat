package com.visentastudio.fichat.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.visentastudio.fichat.domain.model.MeshMessage
import com.visentastudio.fichat.domain.model.MessageType
import com.visentastudio.fichat.domain.repository.MeshRepository
import com.visentastudio.fichat.ui.chat.ChatViewModel
import com.visentastudio.fichat.ui.maps.MapsViewModel
import com.visentastudio.fichat.ui.profile.ProfileViewModel
import com.visentastudio.fichat.ui.tools.ToolsViewModel
import com.visentastudio.fichat.ui.chat.ContactListViewModel
import com.visentastudio.fichat.ui.community.CommunityViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: MeshRepository,
    private val cloudRepository: com.visentastudio.fichat.data.repository.CloudRepository
) : ViewModel() {

    private val _cloudStartupReady = MutableStateFlow(false)

    val appUpdateInfo: StateFlow<com.visentastudio.fichat.data.repository.AppUpdateInfo?> =
        _cloudStartupReady
            .flatMapLatest { ready ->
                if (ready) {
                    cloudRepository.checkAppUpdateFlow(currentVersionCode = 20)
                } else {
                    flowOf(null)
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _dismissedSosIds = MutableStateFlow<Set<String>>(emptySet())

    init {
        viewModelScope.launch(Dispatchers.IO) {
            _cloudStartupReady.first { it }
            cloudRepository.warmUpIfSignedIn()
            repository.userProfileFlow.collect { user ->
                if (user.id.isNotBlank()) {
                    cloudRepository.updateUserPresence(user.id, user.name, user.photoUrl)
                }
            }
        }
    }

    /**
     * Enables non-essential Firebase cloud services (presence sync & RTDB update checks)
     * after the splash screen and first main frame have rendered.
     */
    fun enableDeferredCloudServices() {
        if (!_cloudStartupReady.value) {
            _cloudStartupReady.value = true
        }
    }

    val activeSosMessage: StateFlow<MeshMessage?> = repository.messagesFlow
        .combine(_dismissedSosIds) { messages, dismissed ->
            val fifteenMinsAgo = System.currentTimeMillis() - 15 * 60 * 1000
            messages.filter { 
                it.type == MessageType.SOS_BEACON && 
                it.timestamp > fifteenMinsAgo &&
                !dismissed.contains(it.id) 
            }.maxByOrNull { it.timestamp }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val isOnboardingCompleted: StateFlow<Boolean> = repository.isOnboardingCompletedFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val isCoachMarksCompleted: StateFlow<Boolean> = repository.isCoachMarksCompletedFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    fun completeCoachMarks() {
        viewModelScope.launch {
            repository.setCoachMarksCompleted(true)
        }
    }

    fun restartCoachMarks() {
        viewModelScope.launch {
            repository.setCoachMarksCompleted(false)
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            repository.setOnboardingCompleted(true)
            repository.startMeshService()
        }
    }

    fun startMeshService() {
        repository.startMeshService()
    }

    fun dismissSos(messageId: String) {
        _dismissedSosIds.value = _dismissedSosIds.value + messageId
    }
}

class ViewModelFactory(
    private val repository: MeshRepository,
    private val cloudRepository: com.visentastudio.fichat.data.repository.CloudRepository,
    private val voiceNoteManager: com.visentastudio.fichat.data.media.VoiceNoteManager,
    private val voiceNotePlayer: com.visentastudio.fichat.data.media.VoiceNotePlayer,
    private val emergencyBeaconManager: com.visentastudio.fichat.data.hardware.EmergencyBeaconManager? = null,
    private val loraHardwareManager: com.visentastudio.fichat.data.hardware.LoraHardwareManager? = null,
    private val bleIntercomManager: com.visentastudio.fichat.data.media.BleIntercomManager? = null
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(MainViewModel::class.java) -> MainViewModel(repository, cloudRepository) as T
            modelClass.isAssignableFrom(ChatViewModel::class.java) -> ChatViewModel(repository, cloudRepository, voiceNoteManager, voiceNotePlayer) as T
            modelClass.isAssignableFrom(MapsViewModel::class.java) -> MapsViewModel(repository, cloudRepository) as T
            modelClass.isAssignableFrom(ProfileViewModel::class.java) -> ProfileViewModel(repository) as T
            modelClass.isAssignableFrom(ToolsViewModel::class.java) -> ToolsViewModel(repository, emergencyBeaconManager, loraHardwareManager, bleIntercomManager) as T
            modelClass.isAssignableFrom(ContactListViewModel::class.java) -> ContactListViewModel(repository, cloudRepository) as T
            modelClass.isAssignableFrom(CommunityViewModel::class.java) -> CommunityViewModel(repository, cloudRepository) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
