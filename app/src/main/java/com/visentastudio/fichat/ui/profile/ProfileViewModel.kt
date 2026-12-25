package com.visentastudio.fichat.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.visentastudio.fichat.domain.model.MeshDevice
import com.visentastudio.fichat.domain.model.MeshStatus
import com.visentastudio.fichat.domain.model.UserProfile
import com.visentastudio.fichat.domain.repository.MeshRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val repository: MeshRepository,
) : ViewModel() {

    val userProfile: StateFlow<UserProfile> = repository.userProfileFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserProfile("", "User", "@user"),
    )

    private val _firebaseUser = kotlinx.coroutines.flow.MutableStateFlow<com.google.firebase.auth.FirebaseUser?>(com.google.firebase.auth.FirebaseAuth.getInstance().currentUser)
    val firebaseUser: StateFlow<com.google.firebase.auth.FirebaseUser?> = _firebaseUser.asStateFlow()

    init {
        com.google.firebase.auth.FirebaseAuth.getInstance().addAuthStateListener { auth ->
            _firebaseUser.value = auth.currentUser
        }
    }

    fun signOutAccount(onComplete: () -> Unit) {
        viewModelScope.launch {
            try {
                com.google.firebase.auth.FirebaseAuth.getInstance().signOut()
            } catch (_: Exception) {}
            repository.setOnboardingCompleted(false)
            onComplete()
        }
    }

    private val _isDeletingAccount = MutableStateFlow(false)
    val isDeletingAccount: StateFlow<Boolean> = _isDeletingAccount.asStateFlow()

    fun deleteAccount(onComplete: (com.visentastudio.fichat.domain.repository.DeleteAccountResult) -> Unit) {
        if (_isDeletingAccount.value) return
        viewModelScope.launch {
            _isDeletingAccount.value = true
            try {
                val result = repository.deleteAccountAndData()
                onComplete(result)
            } catch (e: Exception) {
                onComplete(com.visentastudio.fichat.domain.repository.DeleteAccountResult.Failed(e.localizedMessage))
            } finally {
                _isDeletingAccount.value = false
            }
        }
    }

    val meshStatus: StateFlow<MeshStatus> = repository.meshStatusState
    val connectedDevices: StateFlow<List<MeshDevice>> = repository.connectedDevicesState

    fun rescanMesh() {
        repository.startMeshService()
    }

    val isPowerSaverEnabled: StateFlow<Boolean> = repository.isPowerSaverEnabledFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false,
    )

    val isAppLockEnabled: StateFlow<Boolean> = repository.appLockEnabledFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false,
    )

    val darkModePref: StateFlow<String> = repository.darkModePrefFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "LIGHT",
    )

    val appLanguage: StateFlow<String> = repository.appLanguageFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "SYSTEM",
    )

    val notifPublicEnabled: StateFlow<Boolean> = repository.notifPublicEnabledFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true,
    )

    val notifPrivateEnabled: StateFlow<Boolean> = repository.notifPrivateEnabledFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true,
    )

    val notifSoundEnabled: StateFlow<Boolean> = repository.notifSoundEnabledFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true,
    )

    fun restartCoachMarks() {
        viewModelScope.launch {
            repository.setCoachMarksCompleted(false)
        }
    }

    // Outdoor & Mesh Settings States
    val meshTransmitPower: StateFlow<String> = repository.meshTransmitPowerFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "HIGH",
    )

    val meshBatteryMode: StateFlow<String> = repository.meshBatteryModeFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "BALANCED",
    )

    val autoResponderMessage: StateFlow<String?> = repository.autoResponderMessageFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null,
    )

    val autoGpsBroadcast: StateFlow<Boolean> = repository.autoGpsBroadcastFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true,
    )

    val showOnMapEnabled: StateFlow<Boolean> = repository.showOnMapEnabledFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true,
    )

    val gpsIntervalMinutes: StateFlow<Int> = repository.gpsIntervalMinutesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 5,
    )

    val messageExpirationDays: StateFlow<Int> = repository.messageExpirationDaysFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 7,
    )

    fun togglePowerSaver(enabled: Boolean) {
        viewModelScope.launch {
            repository.setPowerSaverEnabled(enabled)
        }
    }

    fun toggleAppLock(enabled: Boolean) {
        viewModelScope.launch { repository.setAppLockEnabled(enabled) }
    }

    fun updateDarkModePref(pref: String) {
        viewModelScope.launch { repository.setDarkModePref(pref) }
    }

    fun updateAppLanguage(languageCode: String) {
        viewModelScope.launch { repository.setAppLanguage(languageCode) }
    }

    fun toggleNotifPublic(enabled: Boolean) {
        viewModelScope.launch { repository.setNotifPublicEnabled(enabled) }
    }

    fun toggleNotifPrivate(enabled: Boolean) {
        viewModelScope.launch { repository.setNotifPrivateEnabled(enabled) }
    }

    fun toggleNotifSound(enabled: Boolean) {
        viewModelScope.launch { repository.setNotifSoundEnabled(enabled) }
    }

    fun updateMeshTransmitPower(power: String) {
        viewModelScope.launch { repository.setMeshTransmitPower(power) }
    }

    fun updateMeshBatteryMode(mode: String) {
        viewModelScope.launch { repository.setMeshBatteryMode(mode) }
    }

    fun updateAutoResponderMessage(message: String?) {
        viewModelScope.launch { repository.setAutoResponderMessage(message) }
    }

    fun toggleAutoGpsBroadcast(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoGpsBroadcast(enabled) }
    }

    fun toggleShowOnMap(enabled: Boolean) {
        viewModelScope.launch { repository.setShowOnMapEnabled(enabled) }
    }

    fun updateGpsInterval(minutes: Int) {
        viewModelScope.launch { repository.setGpsIntervalMinutes(minutes) }
    }

    fun updateMessageExpiration(days: Int) {
        viewModelScope.launch { repository.setMessageExpirationDays(days) }
    }


    fun updateProfileWithCheck(
        name: String,
        username: String,
        photoUrl: String? = null,
        onResult: (Boolean, String?) -> Unit
    ) {
        val cleanUsername = username.replace("@", "").trim()
        if (name.isBlank() || cleanUsername.isBlank()) {
            onResult(false, "Name and username cannot be empty.")
            return
        }
        if (cleanUsername.length < 3 || !cleanUsername.matches(Regex("^[a-zA-Z0-9._-]+$"))) {
            onResult(false, "Username must be at least 3 characters (letters, numbers, ., _, -).")
            return
        }

        viewModelScope.launch {
            val formattedUsername = "@$cleanUsername"
            val currentUsername = userProfile.value.username.trim().removePrefix("@")
            if (!cleanUsername.equals(currentUsername, ignoreCase = true)) {
                val isAvailable = repository.checkUsernameAvailable(formattedUsername)
                if (!isAvailable) {
                    onResult(false, "Username $formattedUsername is already taken.")
                    return@launch
                }
            }
            repository.updateUserProfile(name.trim(), formattedUsername, photoUrl = photoUrl)
            onResult(true, null)
        }
    }

    fun resetData() {
        viewModelScope.launch {
            repository.clearAllMessages()
        }
    }

    fun executePanicWipe() {
        viewModelScope.launch {
            repository.panicWipeData()
        }
    }
}
