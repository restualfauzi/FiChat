package com.visentastudio.fichat

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Warning
import com.visentastudio.fichat.ui.components.FiChatIcons
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.visentastudio.fichat.data.model.FiChatTab
import com.visentastudio.fichat.data.repository.FiChatState
import com.visentastudio.fichat.ui.components.FiChatTopBar
import com.visentastudio.fichat.ui.screens.CompassMapScreen
import com.visentastudio.fichat.ui.screens.MeshChatScreen
import com.visentastudio.fichat.ui.screens.OnboardingScreen
import com.visentastudio.fichat.ui.screens.ProfileSettingsOverlay
import com.visentastudio.fichat.ui.screens.RadarScreen
import com.visentastudio.fichat.ui.screens.SosScreen
import com.visentastudio.fichat.ui.screens.TransfersOverlay
import com.visentastudio.fichat.ui.theme.FiChatTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FiChatRoot()
        }
    }
}

@Composable
fun FiChatRoot() {
    val state = remember { FiChatState() }

    FiChatTheme(darkTheme = state.profile.amoledDarkMode) {
        if (!state.onboarded) {
            OnboardingScreen(state = state)
            return@FiChatTheme
        }

        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    Box(modifier = Modifier.statusBarsPadding()) {
                        FiChatTopBar(
                            title = "FiChat",
                            subtitle = "${state.profile.callsign} • ${state.profile.peerId}",
                            peerCount = state.peers.size,
                            sosActive = state.sosActive,
                            onOpenTransfers = { state.showTransfersSheet = true },
                            onOpenProfile = { state.showProfileSheet = true }
                        )
                    }
                },
                bottomBar = {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        FiChatTab.entries.forEach { tab ->
                            val icon = when (tab) {
                                FiChatTab.MESH -> FiChatIcons.ChatBubble
                                FiChatTab.RADAR -> FiChatIcons.Radar
                                FiChatTab.COMPASS -> FiChatIcons.Compass
                                FiChatTab.SOS -> Icons.Rounded.Warning
                            }
                            NavigationBarItem(
                                selected = state.selectedTab == tab,
                                onClick = { state.selectedTab = tab },
                                icon = { Icon(icon, contentDescription = tab.label) },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    Crossfade(targetState = state.selectedTab, label = "tab_fade") { tab ->
                        when (tab) {
                            FiChatTab.MESH -> MeshChatScreen(state = state)
                            FiChatTab.RADAR -> RadarScreen(state = state)
                            FiChatTab.COMPASS -> CompassMapScreen(state = state)
                            FiChatTab.SOS -> SosScreen(state = state)
                        }
                    }
                }
            }

            if (state.showProfileSheet) {
                Box(modifier = Modifier.statusBarsPadding()) {
                    ProfileSettingsOverlay(
                        state = state,
                        onClose = { state.showProfileSheet = false }
                    )
                }
            }

            if (state.showTransfersSheet) {
                Box(modifier = Modifier.statusBarsPadding()) {
                    TransfersOverlay(
                        state = state,
                        onClose = { state.showTransfersSheet = false }
                    )
                }
            }
        }
    }
}
