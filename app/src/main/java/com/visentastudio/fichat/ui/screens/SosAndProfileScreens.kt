package com.visentastudio.fichat.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Warning
import com.visentastudio.fichat.ui.components.FiChatIcons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.visentastudio.fichat.data.repository.FiChatState
import com.visentastudio.fichat.ui.theme.MeshEmerald
import com.visentastudio.fichat.ui.theme.SosCrimson

@Composable
fun SosScreen(state: FiChatState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = if (state.sosActive) SosCrimson.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, if (state.sosActive) SosCrimson else MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = if (state.sosActive) "SOS BEACON ACTIVE" else "Emergency Multi-Hop SOS",
                    style = MaterialTheme.typography.titleLarge,
                    color = if (state.sosActive) SosCrimson else MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (state.sosActive) {
                        "Paket darurat #${state.sosBroadcastCount} sedang diteruskan ke ${state.peers.size} perangkat mesh terdekat dengan prioritas tertinggi."
                    } else {
                        "Menyiarkan koordinat GPS dan pesan darurat prioritas tinggi ke semua perangkat FiChat di sekitar melalui relay multi-hop."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(188.dp)
                    .clip(CircleShape)
                    .background(SosCrimson.copy(alpha = if (state.sosActive) 0.24f else 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Button(
                    onClick = {
                        if (state.sosActive) state.cancelSos() else state.triggerSos()
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SosCrimson,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.size(144.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = "SOS",
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (state.sosActive) "STOP SOS" else "KIRIM SOS",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "GPS: -6.7421° S, 107.6190° E • Elev 1,420m",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Global Bridge Relay",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Teruskan SOS ke cloud jika salah satu node memiliki internet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = state.profile.globalBridgeEnabled,
                    onCheckedChange = {
                        state.profile = state.profile.copy(globalBridgeEnabled = it)
                    }
                )
            }
        }
    }
}

@Composable
fun ProfileSettingsOverlay(
    state: FiChatState,
    onClose: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Identitas & Pengaturan",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = state.profile.callsign,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Peer ID: ${state.profile.peerId}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MeshEmerald
                        )
                        Text(
                            text = "Fingerprint: ${state.profile.keyFingerprint}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { state.regenerateIdentity() },
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Putar Kunci AES-256 & Peer ID")
                        }
                    }
                }
            }

            item {
                SettingToggleCard(
                    title = "Bluetooth LE Mesh Relay",
                    subtitle = "Teruskan paket terenkripsi untuk perangkat di luar jangkauan",
                    checked = state.profile.bleRelayEnabled,
                    onCheckedChange = { state.profile = state.profile.copy(bleRelayEnabled = it) }
                )
            }
            item {
                SettingToggleCard(
                    title = "Wi-Fi Direct High-Speed P2P",
                    subtitle = "Transfer berkas & pesan suara berkecepatan tinggi secara luring",
                    checked = state.profile.wifiDirectEnabled,
                    onCheckedChange = { state.profile = state.profile.copy(wifiDirectEnabled = it) }
                )
            }
            item {
                SettingToggleCard(
                    title = "Kunci Biometrik",
                    subtitle = "Proteksi akses pesan lokal dengan sidik jari / wajah",
                    checked = state.profile.biometricLockEnabled,
                    onCheckedChange = { state.profile = state.profile.copy(biometricLockEnabled = it) }
                )
            }
            item {
                SettingToggleCard(
                    title = "Tema Gelap AMOLED",
                    subtitle = "Hemat baterai untuk penggunaan luar ruangan & darurat",
                    checked = state.profile.amoledDarkMode,
                    onCheckedChange = { state.profile = state.profile.copy(amoledDarkMode = it) }
                )
            }
        }
    }
}

@Composable
private fun SettingToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(12.dp))
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
fun TransfersOverlay(
    state: FiChatState,
    onClose: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Transfer Berkas P2P",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }
            }

            items(state.transfers, key = { it.id }) { item ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (item.completed) Icons.Rounded.CheckCircle else FiChatIcons.FileDoc,
                                contentDescription = null,
                                tint = if (item.completed) MeshEmerald else MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.fileName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${item.peerName} • ${item.sizeLabel}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { item.progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    }
                }
            }
        }
    }
}
