package com.visentastudio.fichat.data.update

import android.content.Context
import android.content.IntentSender
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed class PlayUpdateState {
    data object Idle : PlayUpdateState()
    data object Checking : PlayUpdateState()
    data class UpdateAvailable(
        val availableVersionCode: Int,
        val isImmediateRecommended: Boolean,
        val appUpdateInfo: AppUpdateInfo
    ) : PlayUpdateState()
    data class Downloading(val progressPercent: Int) : PlayUpdateState()
    data object Downloaded : PlayUpdateState()
    data object UpToDate : PlayUpdateState()
    data object Unavailable : PlayUpdateState()
}

class PlayInAppUpdateManager(context: Context) {

    private val appContext = context.applicationContext
    private val appUpdateManager: AppUpdateManager? = try {
        AppUpdateManagerFactory.create(appContext)
    } catch (e: Exception) {
        Log.w(TAG, "AppUpdateManager unavailable: ${e.message}")
        null
    }

    private val _state = MutableStateFlow<PlayUpdateState>(PlayUpdateState.Idle)
    val state: StateFlow<PlayUpdateState> = _state.asStateFlow()

    private val _dismissedInSession = MutableStateFlow(false)
    val dismissedInSession: StateFlow<Boolean> = _dismissedInSession.asStateFlow()

    private var hasCompletedInitialCheck = false
    private var isListenerRegistered = false

    private val installStateListener = InstallStateUpdatedListener { installState ->
        when (installState.installStatus()) {
            InstallStatus.DOWNLOADING -> {
                val downloaded = installState.bytesDownloaded()
                val total = installState.totalBytesToDownload()
                val pct = if (total > 0L) ((downloaded * 100L) / total).toInt().coerceIn(0, 100) else 0
                _state.value = PlayUpdateState.Downloading(pct)
            }
            InstallStatus.DOWNLOADED -> {
                _dismissedInSession.value = false
                _state.value = PlayUpdateState.Downloaded
            }
            InstallStatus.INSTALLED -> {
                _state.value = PlayUpdateState.Idle
            }
            InstallStatus.FAILED,
            InstallStatus.CANCELED -> {
                Log.w(TAG, "Play in-app update ended with status=${installState.installStatus()}, error=${installState.installErrorCode()}")
                _state.value = PlayUpdateState.Idle
            }
            else -> Unit
        }
    }

    private fun registerListenerIfNeeded() {
        val manager = appUpdateManager ?: return
        if (!isListenerRegistered) {
            try {
                manager.registerListener(installStateListener)
                isListenerRegistered = true
            } catch (e: Exception) {
                Log.w(TAG, "Failed to register InstallStateUpdatedListener: ${e.message}")
            }
        }
    }

    fun checkForUpdate(
        isManual: Boolean = false,
        onManualResult: ((PlayUpdateState) -> Unit)? = null
    ) {
        val manager = appUpdateManager ?: run {
            if (isManual) {
                _state.value = PlayUpdateState.Unavailable
                onManualResult?.invoke(PlayUpdateState.Unavailable)
            }
            return
        }

        if (!hasInternetConnection()) {
            if (isManual) {
                _state.value = PlayUpdateState.Unavailable
                onManualResult?.invoke(PlayUpdateState.Unavailable)
            }
            return
        }

        if (!isManual && hasCompletedInitialCheck) {
            return
        }

        registerListenerIfNeeded()
        if (isManual) {
            _dismissedInSession.value = false
            _state.value = PlayUpdateState.Checking
        }

        try {
            manager.appUpdateInfo
                .addOnSuccessListener { info ->
                    hasCompletedInitialCheck = true
                    val nextState = resolveState(info)
                    _state.value = nextState
                    if (isManual) {
                        onManualResult?.invoke(nextState)
                    }
                }
                .addOnFailureListener { e ->
                    hasCompletedInitialCheck = true
                    // Expected when sideloaded, running on an emulator, or outside Play Store.
                    Log.d(TAG, "Play in-app update check unavailable: ${e.message}")
                    if (isManual) {
                        _state.value = PlayUpdateState.Unavailable
                        onManualResult?.invoke(PlayUpdateState.Unavailable)
                    } else if (_state.value is PlayUpdateState.Checking) {
                        _state.value = PlayUpdateState.Idle
                    }
                }
        } catch (e: Exception) {
            Log.w(TAG, "Error querying Play appUpdateInfo: ${e.message}")
            if (isManual) {
                _state.value = PlayUpdateState.Unavailable
                onManualResult?.invoke(PlayUpdateState.Unavailable)
            }
        }
    }

    fun resumeIfNeeded(launcher: ActivityResultLauncher<IntentSenderRequest>) {
        val manager = appUpdateManager ?: return
        if (!hasInternetConnection()) return
        registerListenerIfNeeded()

        try {
            manager.appUpdateInfo.addOnSuccessListener { info ->
                when {
                    info.installStatus() == InstallStatus.DOWNLOADED -> {
                        _dismissedInSession.value = false
                        _state.value = PlayUpdateState.Downloaded
                    }
                    info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS -> {
                        startUpdateFlow(
                            info = info,
                            launcher = launcher,
                            useImmediate = true
                        )
                    }
                }
            }.addOnFailureListener { e ->
                Log.d(TAG, "Resume update check skipped: ${e.message}")
            }
        } catch (e: Exception) {
            Log.w(TAG, "resumeIfNeeded failed: ${e.message}")
        }
    }

    fun startUpdate(
        launcher: ActivityResultLauncher<IntentSenderRequest>,
        preferImmediate: Boolean
    ): Boolean {
        val current = _state.value
        val info = (current as? PlayUpdateState.UpdateAvailable)?.appUpdateInfo ?: return false
        return startUpdateFlow(info, launcher, preferImmediate)
    }

    private fun startUpdateFlow(
        info: AppUpdateInfo,
        launcher: ActivityResultLauncher<IntentSenderRequest>,
        useImmediate: Boolean
    ): Boolean {
        val manager = appUpdateManager ?: return false
        val chosenType = when {
            useImmediate && info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) -> AppUpdateType.IMMEDIATE
            info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) -> AppUpdateType.FLEXIBLE
            info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) -> AppUpdateType.IMMEDIATE
            else -> return false
        }

        registerListenerIfNeeded()
        return try {
            val options = AppUpdateOptions.newBuilder(chosenType).build()
            manager.startUpdateFlowForResult(info, launcher, options)
        } catch (e: IntentSender.SendIntentException) {
            Log.w(TAG, "Failed to launch Play update IntentSender: ${e.message}")
            false
        } catch (e: Exception) {
            Log.w(TAG, "Failed to start Play update flow: ${e.message}")
            false
        }
    }

    fun completeFlexibleUpdate() {
        val manager = appUpdateManager ?: return
        try {
            manager.completeUpdate()
        } catch (e: Exception) {
            Log.w(TAG, "completeUpdate failed: ${e.message}")
        }
    }

    fun onUpdateFlowResult(resultCode: Int, wasImmediate: Boolean) {
        if (resultCode != android.app.Activity.RESULT_OK && !wasImmediate) {
            // User declined flexible update; hide banner for this session.
            _dismissedInSession.value = true
        }
    }

    fun dismissCurrentPrompt() {
        _dismissedInSession.value = true
    }

    fun release() {
        val manager = appUpdateManager ?: return
        if (isListenerRegistered) {
            try {
                manager.unregisterListener(installStateListener)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to unregister InstallStateUpdatedListener: ${e.message}")
            }
            isListenerRegistered = false
        }
    }

    private fun resolveState(info: AppUpdateInfo): PlayUpdateState {
        if (info.installStatus() == InstallStatus.DOWNLOADED) {
            return PlayUpdateState.Downloaded
        }
        val availability = info.updateAvailability()
        val isAvailable = availability == UpdateAvailability.UPDATE_AVAILABLE ||
            availability == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS
        if (!isAvailable) {
            return PlayUpdateState.UpToDate
        }

        val immediateAllowed = info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)
        val flexibleAllowed = info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)
        if (!immediateAllowed && !flexibleAllowed) {
            return PlayUpdateState.UpToDate
        }

        val stalenessDays = info.clientVersionStalenessDays() ?: 0
        val priority = info.updatePriority()
        val recommendImmediate = immediateAllowed && (
            !flexibleAllowed ||
                priority >= IMMEDIATE_PRIORITY_THRESHOLD ||
                stalenessDays >= IMMEDIATE_STALENESS_DAYS
            )

        return PlayUpdateState.UpdateAvailable(
            availableVersionCode = info.availableVersionCode(),
            isImmediateRecommended = recommendImmediate,
            appUpdateInfo = info
        )
    }

    private fun hasInternetConnection(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    companion object {
        private const val TAG = "PlayInAppUpdateManager"
        private const val IMMEDIATE_PRIORITY_THRESHOLD = 4
        private const val IMMEDIATE_STALENESS_DAYS = 7
    }
}
