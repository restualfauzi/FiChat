package com.visentastudio.fichat.ui.activities

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.visentastudio.fichat.ui.localization.LanguageManager
import com.visentastudio.fichat.ui.localization.LocalAppStrings
import com.visentastudio.fichat.ui.localization.appStringsFor
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.visentastudio.fichat.data.bluetooth.BluetoothMeshManager
import com.visentastudio.fichat.data.local.database.FiChatDatabase
import com.visentastudio.fichat.data.local.preference.UserPreferencesRepository
import com.visentastudio.fichat.data.repository.MeshRepositoryImpl
import com.visentastudio.fichat.ui.MainScreen
import com.visentastudio.fichat.ui.MainViewModel
import com.visentastudio.fichat.ui.ViewModelFactory
import com.visentastudio.fichat.ui.chat.ChatViewModel
import com.visentastudio.fichat.ui.chat.ContactListViewModel
import com.visentastudio.fichat.ui.community.CommunityViewModel
import com.visentastudio.fichat.ui.maps.MapsViewModel
import com.visentastudio.fichat.ui.navigation.Screen
import com.visentastudio.fichat.ui.onboarding.OnboardingScreen
import com.visentastudio.fichat.ui.profile.ProfileViewModel
import com.visentastudio.fichat.ui.splash.SplashScreen
import com.visentastudio.fichat.ui.theme.FiBackground
import com.visentastudio.fichat.ui.theme.FiChatTheme
import com.visentastudio.fichat.ui.tools.ToolsViewModel
import android.widget.Toast
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.auth.api.signin.GoogleSignInStatusCodes
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider

import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen

class MainActivity : FragmentActivity() {

    private var onPermissionsResultCallback: (() -> Unit)? = null
    private var playInAppUpdateManager: com.visentastudio.fichat.data.update.PlayInAppUpdateManager? = null
    private var lastUpdateWasImmediate: Boolean = false

    private val inAppUpdateLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        playInAppUpdateManager?.onUpdateFlowResult(result.resultCode, lastUpdateWasImmediate)
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        onPermissionsResultCallback?.invoke()
        onPermissionsResultCallback = null
    }

    private val googleSignInLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(ApiException::class.java)
            val idToken = account?.idToken
            if (idToken != null) {
                val credential = GoogleAuthProvider.getCredential(idToken, null)
                FirebaseAuth.getInstance().signInWithCredential(credential)
                    .addOnSuccessListener { authResult ->
                        val user = authResult.user
                        val name = user?.displayName ?: account.displayName ?: "Google User"
                        val photo = user?.photoUrl?.toString() ?: account.photoUrl?.toString()
                        val uiStrings = com.visentastudio.fichat.ui.localization.commonUiStringsFor(currentLanguageCode)
                        Toast.makeText(this, uiStrings.signedInAs(name), Toast.LENGTH_SHORT).show()
                        lifecycleScope.launch {
                            UserPreferencesRepository(applicationContext).saveUserProfile(
                                name = name,
                                username = "@${name.replace(" ", "").lowercase()}",
                                photoUrl = photo
                            )
                            _mainViewModel?.completeOnboarding()
                        }
                    }
                    .addOnFailureListener { e ->
                        val uiStrings = com.visentastudio.fichat.ui.localization.commonUiStringsFor(currentLanguageCode)
                        Toast.makeText(this, uiStrings.authFailed(e.message.orEmpty()), Toast.LENGTH_SHORT).show()
                    }
            }
        } catch (e: ApiException) {
            if (e.statusCode != GoogleSignInStatusCodes.SIGN_IN_CANCELLED) {
                val uiStrings = com.visentastudio.fichat.ui.localization.commonUiStringsFor(currentLanguageCode)
                Toast.makeText(this, uiStrings.googleSignInFailed(e.message.orEmpty()), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private var pendingReauthCallback: ((Boolean, String?) -> Unit)? = null
    private var _cloudRepository: com.visentastudio.fichat.data.repository.CloudRepository? = null

    private val googleReauthLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val callback = pendingReauthCallback
        pendingReauthCallback = null
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(ApiException::class.java)
            val idToken = account?.idToken
            val currentUser = FirebaseAuth.getInstance().currentUser
            if (idToken != null && currentUser != null) {
                val credential = GoogleAuthProvider.getCredential(idToken, null)
                currentUser.reauthenticate(credential)
                    .addOnSuccessListener {
                        callback?.invoke(true, null)
                    }
                    .addOnFailureListener { e ->
                        _cloudRepository?.isAccountDeletionInProgress = false
                        callback?.invoke(false, e.localizedMessage)
                    }
            } else {
                _cloudRepository?.isAccountDeletionInProgress = false
                callback?.invoke(false, null)
            }
        } catch (e: ApiException) {
            _cloudRepository?.isAccountDeletionInProgress = false
            val msg = if (e.statusCode == GoogleSignInStatusCodes.SIGN_IN_CANCELLED) null else e.localizedMessage
            callback?.invoke(false, msg)
        }
    }

    private fun launchGoogleSignIn() {
        _cloudRepository?.isAccountDeletionInProgress = false
        val webClientId = getString(com.visentastudio.fichat.R.string.default_web_client_id)
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(webClientId)
            .requestEmail()
            .build()
        val client = GoogleSignIn.getClient(this, gso)
        googleSignInLauncher.launch(client.signInIntent)
    }

    private fun launchGoogleReauthForDelete(onResult: (Boolean, String?) -> Unit) {
        pendingReauthCallback = onResult
        val webClientId = getString(com.visentastudio.fichat.R.string.default_web_client_id)
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(webClientId)
            .requestEmail()
            .build()
        val client = GoogleSignIn.getClient(this, gso)
        client.signOut().addOnCompleteListener {
            googleReauthLauncher.launch(client.signInIntent)
        }
    }

    private fun signOutGoogleClient() {
        runCatching {
            val webClientId = getString(com.visentastudio.fichat.R.string.default_web_client_id)
            val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(webClientId)
                .requestEmail()
                .build()
            GoogleSignIn.getClient(this, gso).signOut()
        }
    }

    private var _mainViewModel: MainViewModel? = null
    private var _isUnlockedState: androidx.compose.runtime.MutableState<Boolean>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = androidx.activity.SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)

        com.visentastudio.fichat.data.security.CryptoManager.init(applicationContext)
        val db = FiChatDatabase.getInstance(applicationContext)
        val userPreferences = UserPreferencesRepository(applicationContext)
        val bluetoothMeshManager = BluetoothMeshManager.getInstance(applicationContext)
        val cloudRepository = com.visentastudio.fichat.data.repository.CloudRepository()
        _cloudRepository = cloudRepository
        val loraHardwareManager = com.visentastudio.fichat.data.hardware.LoraHardwareManager(applicationContext)
        val repository = MeshRepositoryImpl(applicationContext, db, userPreferences, bluetoothMeshManager, cloudRepository, loraHardwareManager)
        
        val voiceNoteManager = com.visentastudio.fichat.data.media.VoiceNoteManager(applicationContext)
        val voiceNotePlayer = com.visentastudio.fichat.data.media.VoiceNotePlayer(applicationContext)
        val emergencyBeaconManager = com.visentastudio.fichat.data.hardware.EmergencyBeaconManager(applicationContext)
        val bleIntercomManager = com.visentastudio.fichat.data.media.BleIntercomManager(applicationContext)

        val factory = ViewModelFactory(repository, cloudRepository, voiceNoteManager, voiceNotePlayer, emergencyBeaconManager, loraHardwareManager, bleIntercomManager)

        val mainViewModel: MainViewModel by viewModels { factory }
        _mainViewModel = mainViewModel
        val chatViewModel: ChatViewModel by viewModels { factory }
        val mapsViewModel: MapsViewModel by viewModels { factory }
        val profileViewModel: ProfileViewModel by viewModels { factory }
        val toolsViewModel: ToolsViewModel by viewModels { factory }
        val contactListViewModel: ContactListViewModel by viewModels { factory }
        val communityViewModel: CommunityViewModel by viewModels { factory }

        setContent {
            val darkModePref by profileViewModel.darkModePref.collectAsState()
            val appLanguage by profileViewModel.appLanguage.collectAsState()
            currentLanguageCode = appLanguage
            val appStrings = remember(appLanguage) { appStringsFor(appLanguage) }
            val commonUiStrings = remember(appLanguage) { com.visentastudio.fichat.ui.localization.commonUiStringsFor(appLanguage) }
            val socialStrings = remember(appLanguage) { com.visentastudio.fichat.ui.localization.socialStringsFor(appLanguage) }
            val socialExtraStrings = remember(appLanguage) { com.visentastudio.fichat.ui.localization.socialExtraStringsFor(appLanguage) }
            val helpContentStrings = remember(appLanguage) { com.visentastudio.fichat.ui.localization.helpContentStringsFor(appLanguage) }
            val toolsStrings = remember(appLanguage) { com.visentastudio.fichat.ui.localization.toolsStringsFor(appLanguage) }
            val e2eeStrings = remember(appLanguage) { com.visentastudio.fichat.ui.localization.e2eeStringsFor(appLanguage) }
            val mapExtraStrings = remember(appLanguage) { com.visentastudio.fichat.ui.localization.mapExtraStringsFor(appLanguage) }
            val hikingStrings = remember(appLanguage) { com.visentastudio.fichat.ui.localization.hikingStringsFor(appLanguage) }
            val chatsTabLabels = remember(appLanguage) { com.visentastudio.fichat.ui.localization.chatsTabLabelsFor(appLanguage) }
            val locationBubbleStrings = remember(appLanguage) { com.visentastudio.fichat.ui.localization.locationBubbleStringsFor(appLanguage) }
            val proFeaturesStrings = remember(appLanguage) { com.visentastudio.fichat.ui.localization.proFeaturesStringsFor(appLanguage) }
            val extraUiStrings = remember(appLanguage) { com.visentastudio.fichat.ui.localization.extraUiStringsFor(appLanguage) }
            val layoutDirection = if (LanguageManager.isRtl(appLanguage)) {
                LayoutDirection.Rtl
            } else {
                LayoutDirection.Ltr
            }

            val isDarkTheme = when (darkModePref) {
                "DARK", "AMOLED", "TACTICAL_OLIVE", "SLATE_NIGHT" -> true
                "SYSTEM" -> androidx.compose.foundation.isSystemInDarkTheme()
                else -> false
            }

            androidx.compose.runtime.DisposableEffect(isDarkTheme) {
                val barStyle = if (isDarkTheme) {
                    androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    androidx.activity.SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
                androidx.core.view.ViewCompat.requestApplyInsets(window.decorView)
                onDispose {}
            }

            val isAppLockEnabled by profileViewModel.isAppLockEnabled.collectAsState()
            val isUnlocked = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
            _isUnlockedState = isUnlocked

            // Trigger Biometric Auth on app startup or return from background if enabled
            androidx.compose.runtime.LaunchedEffect(isAppLockEnabled, isUnlocked.value) {
                if (isAppLockEnabled && !isUnlocked.value) {
                    if (com.visentastudio.fichat.data.security.BiometricHelper.isBiometricAvailable(this@MainActivity)) {
                        com.visentastudio.fichat.data.security.BiometricHelper.promptBiometricAuth(
                            activity = this@MainActivity,
                            onSuccess = { isUnlocked.value = true },
                            onFailed = { finish() } // Close app if failed
                        )
                    } else {
                        // Fallback if no biometric available on device
                        isUnlocked.value = true
                    }
                } else if (!isAppLockEnabled) {
                    isUnlocked.value = true
                }
            }

            val isOnboardingCompleted by mainViewModel.isOnboardingCompleted.collectAsState()

            if (isUnlocked.value) {
                CompositionLocalProvider(
                    LocalAppStrings provides appStrings,
                    com.visentastudio.fichat.ui.localization.LocalCommonUiStrings provides commonUiStrings,
                    com.visentastudio.fichat.ui.localization.LocalSocialStrings provides socialStrings,
                    com.visentastudio.fichat.ui.localization.LocalSocialExtraStrings provides socialExtraStrings,
                    com.visentastudio.fichat.ui.localization.LocalHelpContentStrings provides helpContentStrings,
                    com.visentastudio.fichat.ui.localization.LocalToolsStrings provides toolsStrings,
                    com.visentastudio.fichat.ui.localization.LocalE2eeStrings provides e2eeStrings,
                    com.visentastudio.fichat.ui.localization.LocalMapExtraStrings provides mapExtraStrings,
                    com.visentastudio.fichat.ui.localization.LocalHikingStrings provides hikingStrings,
                    com.visentastudio.fichat.ui.localization.LocalChatsTabLabels provides chatsTabLabels,
                    com.visentastudio.fichat.ui.localization.LocalLocationBubbleStrings provides locationBubbleStrings,
                    com.visentastudio.fichat.ui.localization.LocalProFeaturesStrings provides proFeaturesStrings,
                    com.visentastudio.fichat.ui.localization.LocalExtraUiStrings provides extraUiStrings,
                    LocalLayoutDirection provides layoutDirection
                ) {
                FiChatTheme(darkTheme = isDarkTheme, themeVariant = darkModePref) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = FiBackground
                ) {
                    val navController = rememberNavController()

                    NavHost(
                        navController = navController,
                        startDestination = Screen.Splash.route
                    ) {
                        composable(Screen.Splash.route) {
                            SplashScreen(
                                onNavigateNext = {
                                    val targetRoute = if (isOnboardingCompleted) Screen.Main.route else Screen.Onboarding.route
                                    navController.navigate(targetRoute) {
                                        popUpTo(Screen.Splash.route) { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable(Screen.Onboarding.route) {
                            OnboardingScreen(
                                selectedLanguageCode = appLanguage,
                                onSelectLanguage = { code ->
                                    profileViewModel.updateAppLanguage(code)
                                    LanguageManager.applyLocale(code)
                                },
                                onRequestPermissions = { onComplete ->
                                    requestRequiredPermissions {
                                        onComplete()
                                    }
                                },
                                onOpenSettings = {
                                    openAppSettings()
                                },
                                onGoogleSignIn = {
                                    launchGoogleSignIn()
                                },
                                onFinishOnboarding = {
                                    mainViewModel.completeOnboarding()
                                    navController.navigate(Screen.Main.route) {
                                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable(Screen.Main.route) {
                            val activeUpdateManager = remember {
                                playInAppUpdateManager
                                    ?: com.visentastudio.fichat.data.update.PlayInAppUpdateManager(applicationContext)
                                        .also { playInAppUpdateManager = it }
                            }
                            MainScreen(
                                mainViewModel = mainViewModel,
                                chatViewModel = chatViewModel,
                                mapsViewModel = mapsViewModel,
                                toolsViewModel = toolsViewModel,
                                profileViewModel = profileViewModel,
                                contactListViewModel = contactListViewModel,
                                communityViewModel = communityViewModel,
                                repository = repository,
                                cloudRepository = cloudRepository,
                                onGoogleSignIn = { launchGoogleSignIn() },
                                onReauthenticateForDelete = { onResult -> launchGoogleReauthForDelete(onResult) },
                                onGoogleSignOutCleanup = { signOutGoogleClient() },
                                playInAppUpdateManager = activeUpdateManager,
                                onStartPlayUpdate = { preferImmediate ->
                                    lastUpdateWasImmediate = preferImmediate
                                    val launched = activeUpdateManager.startUpdate(
                                        launcher = inAppUpdateLauncher,
                                        preferImmediate = preferImmediate
                                    )
                                    if (!launched) {
                                        val strings = com.visentastudio.fichat.ui.localization.inAppUpdateStringsFor(currentLanguageCode)
                                        Toast.makeText(this@MainActivity, strings.unavailableToast, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onCheckPlayUpdate = {
                                    val strings = com.visentastudio.fichat.ui.localization.inAppUpdateStringsFor(currentLanguageCode)
                                    Toast.makeText(this@MainActivity, strings.checkingToast, Toast.LENGTH_SHORT).show()
                                    activeUpdateManager.checkForUpdate(
                                        isManual = true,
                                        onManualResult = { resultState ->
                                            when (resultState) {
                                                is com.visentastudio.fichat.data.update.PlayUpdateState.UpToDate -> {
                                                    Toast.makeText(this@MainActivity, strings.upToDateToast, Toast.LENGTH_SHORT).show()
                                                }
                                                is com.visentastudio.fichat.data.update.PlayUpdateState.Unavailable -> {
                                                    Toast.makeText(this@MainActivity, strings.unavailableToast, Toast.LENGTH_LONG).show()
                                                }
                                                else -> Unit
                                            }
                                        }
                                    )
                                }
                            )
                        }
                    }
                }
            }
            }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Start MeshService only after the Activity is actively resumed so cold-start
        // work cannot trip Android's 5-second startForeground() deadline.
        window.decorView.post {
            androidx.core.view.ViewCompat.requestApplyInsets(window.decorView)
            if (lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) {
                com.visentastudio.fichat.service.MeshService.startService(applicationContext)
                _mainViewModel?.startMeshService()
            }
        }
        playInAppUpdateManager?.resumeIfNeeded(inAppUpdateLauncher)
    }

    override fun onStop() {
        super.onStop()
        _isUnlockedState?.value = false
    }

    override fun onDestroy() {
        playInAppUpdateManager?.release()
        super.onDestroy()
    }

    fun requestRequiredPermissions(onResult: (() -> Unit)? = null) {
        onPermissionsResultCallback = {
            _mainViewModel?.startMeshService()
            onResult?.invoke()
        }
        val permissions = mutableListOf<String>()

        // Bluetooth Permissions (Android 12+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
                permissions.add(Manifest.permission.BLUETOOTH_SCAN)
            }
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                permissions.add(Manifest.permission.BLUETOOTH_CONNECT)
            }
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_ADVERTISE) != PackageManager.PERMISSION_GRANTED) {
                permissions.add(Manifest.permission.BLUETOOTH_ADVERTISE)
            }
        }

        // Location Permissions (required for BLE Scanning & Map Indexing)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            permissions.add(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            permissions.add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }

        // Record Audio Permission (required for Voice Notes)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            permissions.add(Manifest.permission.RECORD_AUDIO)
        }

        // Android 13+ Nearby WiFi & Notifications
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.NEARBY_WIFI_DEVICES) != PackageManager.PERMISSION_GRANTED) {
                permissions.add(Manifest.permission.NEARBY_WIFI_DEVICES)
            }
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permissions.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        if (permissions.isNotEmpty()) {
            permissionLauncher.launch(permissions.toTypedArray())
        } else {
            onResult?.invoke()
            onPermissionsResultCallback = null
        }
    }

    fun openAppSettings() {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
            }
            startActivity(intent)
        } catch (_: Exception) {}
    }

    companion object {
        @Volatile
        var currentLanguageCode: String = LanguageManager.SYSTEM_CODE
    }
}
