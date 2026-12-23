package com.visentastudio.fichat.data.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RewardedAdState(
    val isInitialized: Boolean = false,
    val isLoading: Boolean = false,
    val isReady: Boolean = false,
    val isShowing: Boolean = false
)

/**
 * Manages strictly opt-in Google AdMob Rewarded Ads for unlocking a temporary
 * 24-hour FiChat Pro Pass. Never triggers interstitials/pop-ups or blocks offline/SOS tools.
 */
class FiChatRewardedAdManager(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var rewardedAd: RewardedAd? = null

    @Volatile
    private var isInitializing = false

    private val _state = MutableStateFlow(RewardedAdState())
    val state: StateFlow<RewardedAdState> = _state.asStateFlow()

    private fun hasInternetConnection(): Boolean {
        return runCatching {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }

    fun initializeAndPreload() {
        if (!hasInternetConnection()) return
        if (_state.value.isInitialized) {
            preloadAd()
            return
        }
        if (isInitializing) return
        isInitializing = true
        scope.launch {
            runCatching {
                MobileAds.initialize(appContext) {
                    isInitializing = false
                    _state.update { it.copy(isInitialized = true) }
                    scope.launch(Dispatchers.Main) {
                        preloadAd()
                    }
                }
            }.onFailure { e ->
                isInitializing = false
                Log.w(TAG, "MobileAds initialize failed: ${e.message}")
            }
        }
    }

    fun preloadAd() {
        if (!_state.value.isInitialized) {
            initializeAndPreload()
            return
        }
        if (!hasInternetConnection()) return
        if (rewardedAd != null || _state.value.isLoading || _state.value.isShowing) return
        _state.update { it.copy(isLoading = true) }

        runCatching {
            val request = AdRequest.Builder().build()
            RewardedAd.load(
                appContext,
                REWARDED_AD_UNIT_ID,
                request,
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        rewardedAd = ad
                        _state.update { it.copy(isLoading = false, isReady = true) }
                        Log.d(TAG, "Rewarded ad loaded successfully")
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        rewardedAd = null
                        _state.update { it.copy(isLoading = false, isReady = false) }
                        Log.w(TAG, "Rewarded ad failed to load: ${loadAdError.message}")
                    }
                }
            )
        }.onFailure { e ->
            rewardedAd = null
            _state.update { it.copy(isLoading = false, isReady = false) }
            Log.w(TAG, "Rewarded ad load error: ${e.message}")
        }
    }

    fun showRewardedAd(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onUnavailable: () -> Unit,
        onFailedToShow: (String?) -> Unit
    ) {
        val ad = rewardedAd
        if (ad == null) {
            preloadAd()
            onUnavailable()
            return
        }

        var earnedReward = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                rewardedAd = null
                _state.update { it.copy(isReady = false, isShowing = true) }
            }

            override fun onAdDismissedFullScreenContent() {
                _state.update { it.copy(isShowing = false) }
                if (earnedReward) {
                    onRewardEarned()
                }
                preloadAd()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                rewardedAd = null
                _state.update { it.copy(isReady = false, isShowing = false) }
                onFailedToShow(adError.message)
                preloadAd()
            }
        }

        runCatching {
            ad.show(activity) { _ ->
                earnedReward = true
            }
        }.onFailure { e ->
            rewardedAd = null
            _state.update { it.copy(isReady = false, isShowing = false) }
            onFailedToShow(e.localizedMessage)
            preloadAd()
        }
    }

    companion object {
        private const val TAG = "FiChatRewardedAd"
        const val REWARDED_AD_UNIT_ID = "ca-app-pub-2314567164260959/6364922626"
        const val PRO_PASS_DURATION_MS = 2L * 60L * 60L * 1000L // 2 hours
        const val MAX_DAILY_REWARDS = 2
    }
}
