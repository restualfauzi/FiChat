package com.visentastudio.fichat.data.repository

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.visentastudio.fichat.data.model.FiChatTab
import com.visentastudio.fichat.data.model.FileTransferItem
import com.visentastudio.fichat.data.model.MeshChannel
import com.visentastudio.fichat.data.model.MeshMessage
import com.visentastudio.fichat.data.model.MeshPeer
import com.visentastudio.fichat.data.model.MessageStatus
import com.visentastudio.fichat.data.model.TransportType
import com.visentastudio.fichat.data.model.UserProfile
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

class FiChatState {
    var onboarded by mutableStateOf(false)
    var selectedTab by mutableStateOf(FiChatTab.MESH)
    var activeChannelId by mutableStateOf("general")
    var activePrivatePeerId by mutableStateOf<String?>(null)
    var showProfileSheet by mutableStateOf(false)
    var showTransfersSheet by mutableStateOf(false)
    var isScanning by mutableStateOf(true)
    var sosActive by mutableStateOf(false)
    var sosBroadcastCount by mutableStateOf(0)
    var compassHeadingDeg by mutableStateOf(38f)

    var profile by mutableStateOf(
        UserProfile(
            callsign = "Ranger-01",
            peerId = generatePeerId(),
            keyFingerprint = generateFingerprint()
        )
    )

    val channels = mutableStateListOf(
        MeshChannel("general", "#general-mesh", "Open local BLE & Wi-Fi Direct mesh", 5),
        MeshChannel("trail", "#trail-ops", "Camp & hiking ridge coordination", 3),
        MeshChannel("emergency", "#sos-priority", "High-priority multi-hop alerts", 5)
    )

    val peers = mutableStateListOf(
        MeshPeer(
            id = "peer_arya",
            callsign = "Arya.Ridge",
            peerHash = "FC-91D4-8A2C",
            rssiDbm = -52,
            hops = 1,
            angleDeg = 35f,
            distanceMeters = 28,
            transport = TransportType.WIFI_DIRECT,
            isRelay = true,
            isBridgeOnline = false,
            latOffset = 0.28f,
            lonOffset = 0.22f,
            lastSeenLabel = "2s ago"
        ),
        MeshPeer(
            id = "peer_nina",
            callsign = "Nina.Basecamp",
            peerHash = "FC-4E81-3F90",
            rssiDbm = -64,
            hops = 1,
            angleDeg = 142f,
            distanceMeters = 64,
            transport = TransportType.BLE,
            isRelay = true,
            isBridgeOnline = true,
            latOffset = -0.32f,
            lonOffset = 0.36f,
            lastSeenLabel = "4s ago"
        ),
        MeshPeer(
            id = "peer_bima",
            callsign = "Bima.Scout",
            peerHash = "FC-2B77-C51E",
            rssiDbm = -76,
            hops = 2,
            angleDeg = 228f,
            distanceMeters = 145,
            transport = TransportType.BLE,
            isRelay = false,
            isBridgeOnline = false,
            latOffset = -0.45f,
            lonOffset = -0.38f,
            lastSeenLabel = "11s ago"
        ),
        MeshPeer(
            id = "peer_sari",
            callsign = "Sari.Medic",
            peerHash = "FC-88A0-D14F",
            rssiDbm = -81,
            hops = 2,
            angleDeg = 308f,
            distanceMeters = 210,
            transport = TransportType.BLE,
            isRelay = true,
            isBridgeOnline = false,
            latOffset = 0.42f,
            lonOffset = -0.44f,
            lastSeenLabel = "19s ago"
        )
    )

    val messages = mutableStateListOf(
        MeshMessage(
            id = "m1",
            channelId = "general",
            senderName = "Arya.Ridge",
            senderInitial = "A",
            content = "BLE mesh relay stable at Ridge Post 2. Zero cellular bars up here.",
            timestamp = "09:12",
            hops = 1,
            isMine = false
        ),
        MeshMessage(
            id = "m2",
            channelId = "general",
            senderName = "Nina.Basecamp",
            senderInitial = "N",
            content = "Copy that. Global Bridge uplink active from Basecamp if anyone needs cloud relay.",
            timestamp = "09:14",
            hops = 1,
            isMine = false
        ),
        MeshMessage(
            id = "m3",
            channelId = "general",
            senderName = "Bima.Scout",
            senderInitial = "B",
            content = "Reached waterfall marker. Packets hopping via Arya cleanly (2 hops).",
            timestamp = "09:16",
            hops = 2,
            isMine = false
        ),
        MeshMessage(
            id = "m4",
            channelId = "trail",
            senderName = "Sari.Medic",
            senderInitial = "S",
            content = "First-aid kit checked. Offline map tiles for North Valley cached.",
            timestamp = "09:08",
            hops = 2,
            isMine = false
        ),
        MeshMessage(
            id = "m5",
            channelId = "direct",
            directPeerId = "peer_arya",
            senderName = "Arya.Ridge",
            senderInitial = "A",
            content = "E2EE channel verified with AES-256 session key. Send your heading when ready.",
            timestamp = "09:15",
            hops = 1,
            isMine = false
        )
    )

    val transfers = mutableStateListOf(
        FileTransferItem(
            id = "t1",
            fileName = "north_ridge_tiles.mbtiles",
            peerName = "Nina.Basecamp",
            sizeLabel = "4.8 MB",
            progress = 1.0f,
            completed = true
        ),
        FileTransferItem(
            id = "t2",
            fileName = "camp_waypoints.gpx",
            peerName = "Arya.Ridge",
            sizeLabel = "142 KB",
            progress = 0.72f,
            completed = false
        )
    )

    fun completeOnboarding(callsignInput: String) {
        val trimmed = callsignInput.trim().ifEmpty { "Ranger-01" }
        profile = profile.copy(callsign = trimmed)
        onboarded = true
    }

    fun regenerateIdentity() {
        profile = profile.copy(
            peerId = generatePeerId(),
            keyFingerprint = generateFingerprint()
        )
    }

    fun sendPublicMessage(rawText: String, selfDestructSec: Int? = profile.defaultSelfDestructSec) {
        val text = rawText.trim()
        if (text.isEmpty()) return

        when {
            text.equals("/clear", ignoreCase = true) -> {
                messages.removeAll { it.channelId == activeChannelId && it.directPeerId == null }
                return
            }
            text.equals("/ping", ignoreCase = true) -> {
                addSystemNotice("Mesh ping broadcast: ${peers.size} nodes responded (avg 42ms, max 2 hops).")
                return
            }
            text.equals("/hops", ignoreCase = true) -> {
                val relays = peers.count { it.isRelay }
                addSystemNotice("Topology: $relays active relay nodes • Direct: ${peers.count { it.hops == 1 }} • Multi-hop: ${peers.count { it.hops > 1 }}")
                return
            }
            text.equals("/loc", ignoreCase = true) -> {
                sendPublicMessage("GPS Pin shared: -6.7421° S, 107.6190° E • Elev 1,420m • Heading ${compassHeadingDeg.toInt()}°", selfDestructSec)
                return
            }
        }

        val now = currentTimeLabel()
        messages.add(
            MeshMessage(
                id = "msg_${System.currentTimeMillis()}_${Random.nextInt(1000)}",
                channelId = activeChannelId,
                senderName = profile.callsign,
                senderInitial = profile.callsign.first().uppercase(),
                content = text,
                timestamp = now,
                hops = if (profile.bleRelayEnabled) 1 else 0,
                isMine = true,
                isEncrypted = true,
                selfDestructSec = selfDestructSec,
                status = MessageStatus.RELAYED
            )
        )
    }

    fun sendVoiceNote(channelOrPeerId: String, isPrivate: Boolean) {
        val duration = Random.nextInt(4, 14)
        messages.add(
            MeshMessage(
                id = "vn_${System.currentTimeMillis()}",
                channelId = if (isPrivate) "direct" else channelOrPeerId,
                directPeerId = if (isPrivate) channelOrPeerId else null,
                senderName = profile.callsign,
                senderInitial = profile.callsign.first().uppercase(),
                content = "Offline Voice Note (${duration}s • Opus 16kbps)",
                timestamp = currentTimeLabel(),
                hops = 1,
                isMine = true,
                isEncrypted = true,
                isVoiceNote = true,
                voiceDurationSec = duration,
                status = MessageStatus.DELIVERED
            )
        )
    }

    fun sendPrivateMessage(peerId: String, rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty()) return
        val peer = peers.find { it.id == peerId } ?: return
        messages.add(
            MeshMessage(
                id = "pm_${System.currentTimeMillis()}_${Random.nextInt(1000)}",
                channelId = "direct",
                directPeerId = peerId,
                senderName = profile.callsign,
                senderInitial = profile.callsign.first().uppercase(),
                content = text,
                timestamp = currentTimeLabel(),
                hops = peer.hops,
                isMine = true,
                isEncrypted = true,
                selfDestructSec = profile.defaultSelfDestructSec,
                status = MessageStatus.DELIVERED
            )
        )
    }

    fun triggerSos() {
        sosActive = true
        sosBroadcastCount += 1
        messages.add(
            MeshMessage(
                id = "sos_${System.currentTimeMillis()}",
                channelId = "emergency",
                senderName = profile.callsign,
                senderInitial = "!",
                content = "SOS PRIORITY BEACON #$sosBroadcastCount • Need assistance at -6.7421° S, 107.6190° E (Elev 1,420m). Relaying across all hops.",
                timestamp = currentTimeLabel(),
                hops = 3,
                isMine = true,
                isEncrypted = false,
                isSos = true,
                status = MessageStatus.RELAYED
            )
        )
    }

    fun cancelSos() {
        sosActive = false
    }

    fun discoverNearbyNode() {
        val suffix = Random.nextInt(10, 99)
        val newPeer = MeshPeer(
            id = "peer_$suffix",
            callsign = "Node.Trail$suffix",
            peerHash = generatePeerId(),
            rssiDbm = Random.nextInt(-84, -48),
            hops = Random.nextInt(1, 3),
            angleDeg = Random.nextInt(0, 360).toFloat(),
            distanceMeters = Random.nextInt(25, 240),
            transport = if (Random.nextBoolean()) TransportType.BLE else TransportType.WIFI_DIRECT,
            isRelay = Random.nextBoolean(),
            isBridgeOnline = false,
            latOffset = Random.nextFloat() * 0.8f - 0.4f,
            lonOffset = Random.nextFloat() * 0.8f - 0.4f,
            lastSeenLabel = "Just now"
        )
        peers.add(0, newPeer)
    }

    fun startQuickFileTransfer(peer: MeshPeer) {
        val fileIndex = transfers.size + 1
        transfers.add(
            0,
            FileTransferItem(
                id = "t_${System.currentTimeMillis()}",
                fileName = "mesh_snapshot_0$fileIndex.webp",
                peerName = peer.callsign,
                sizeLabel = "${Random.nextInt(90, 680)} KB",
                progress = 1.0f,
                completed = true
            )
        )
    }

    private fun addSystemNotice(text: String) {
        messages.add(
            MeshMessage(
                id = "sys_${System.currentTimeMillis()}",
                channelId = activeChannelId,
                senderName = "MeshRouter",
                senderInitial = "M",
                content = text,
                timestamp = currentTimeLabel(),
                hops = 0,
                isMine = false,
                isEncrypted = true
            )
        )
    }

    companion object {
        fun generatePeerId(): String {
            val hex = "0123456789ABCDEF"
            fun block() = (1..4).map { hex.random() }.joinToString("")
            return "FC-${block()}-${block()}"
        }

        fun generateFingerprint(): String {
            val hex = "0123456789abcdef"
            return (1..4).joinToString(":") { (1..4).map { hex.random() }.joinToString("") }
        }

        private fun currentTimeLabel(): String {
            return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        }
    }
}
