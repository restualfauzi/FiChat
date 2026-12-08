package com.visentastudio.fichat.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.visentastudio.fichat.data.model.MeshPeer
import com.visentastudio.fichat.data.repository.FiChatState
import com.visentastudio.fichat.ui.components.CommandChip
import com.visentastudio.fichat.ui.components.FiChatIcons
import com.visentastudio.fichat.ui.components.MeshMessageCard
import com.visentastudio.fichat.ui.theme.MeshAmber
import com.visentastudio.fichat.ui.theme.MeshEmerald

@Composable
fun MeshChatScreen(state: FiChatState) {
    val activePrivatePeer = state.activePrivatePeerId?.let { id -> state.peers.find { it.id == id } }

    if (activePrivatePeer != null) {
        PrivateE2eeChatView(
            state = state,
            peer = activePrivatePeer,
            onBack = { state.activePrivatePeerId = null }
        )
        return
    }

    var draft by remember { mutableStateOf("") }
    var selfDestructOn by remember { mutableStateOf(false) }

    val channelMessages = state.messages.filter {
        it.channelId == state.activeChannelId && it.directPeerId == null
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            state.channels.forEach { ch ->
                val selected = ch.id == state.activeChannelId
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier.clickable { state.activeChannelId = ch.id }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = ch.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${ch.activeNodes}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f)
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(channelMessages, key = { it.id }) { msg ->
                MeshMessageCard(message = msg)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("/ping", "/hops", "/loc", "/clear").forEach { cmd ->
                CommandChip(label = cmd, onClick = { state.sendPublicMessage(cmd) })
            }
        }

        ChatComposerBar(
            draft = draft,
            onDraftChange = { draft = it },
            selfDestructOn = selfDestructOn,
            onToggleSelfDestruct = { selfDestructOn = !selfDestructOn },
            onSendVoice = { state.sendVoiceNote(state.activeChannelId, isPrivate = false) },
            onSendText = {
                state.sendPublicMessage(draft, if (selfDestructOn) 30 else null)
                draft = ""
            }
        )
    }
}

@Composable
private fun PrivateE2eeChatView(
    state: FiChatState,
    peer: MeshPeer,
    onBack: () -> Unit
) {
    var draft by remember { mutableStateOf("") }
    var selfDestructOn by remember { mutableStateOf(false) }

    val directMessages = state.messages.filter { it.directPeerId == peer.id }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back"
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = peer.callsign,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MeshEmerald,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "AES-256 E2EE • ${peer.hops} hop • ${peer.rssiDbm} dBm",
                            style = MaterialTheme.typography.labelMedium,
                            color = MeshEmerald
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(directMessages, key = { it.id }) { msg ->
                MeshMessageCard(message = msg)
            }
        }

        ChatComposerBar(
            draft = draft,
            onDraftChange = { draft = it },
            selfDestructOn = selfDestructOn,
            onToggleSelfDestruct = { selfDestructOn = !selfDestructOn },
            onSendVoice = { state.sendVoiceNote(peer.id, isPrivate = true) },
            onSendText = {
                state.sendPrivateMessage(peer.id, draft)
                draft = ""
            }
        )
    }
}

@Composable
private fun ChatComposerBar(
    draft: String,
    onDraftChange: (String) -> Unit,
    selfDestructOn: Boolean,
    onToggleSelfDestruct: () -> Unit,
    onSendVoice: () -> Unit,
    onSendText: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onToggleSelfDestruct) {
                Icon(
                    imageVector = FiChatIcons.Timer,
                    contentDescription = "Self-destruct",
                    tint = if (selfDestructOn) MeshAmber else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedTextField(
                value = draft,
                onValueChange = onDraftChange,
                placeholder = { Text("Kirim pesan mesh...") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
            )
            Spacer(Modifier.width(6.dp))
            if (draft.isBlank()) {
                FilledIconButton(
                    onClick = onSendVoice,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    Icon(FiChatIcons.Mic, contentDescription = "Record Voice Note")
                }
            } else {
                FilledIconButton(
                    onClick = onSendText,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send")
                }
            }
        }
    }
}
