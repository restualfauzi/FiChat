package com.visentastudio.fichat.data.model

enum class FiChatTab(val label: String) {
    MESH("Mesh"),
    RADAR("Radar"),
    COMPASS("Compass"),
    SOS("SOS")
}

enum class TransportType(val badge: String) {
    BLE("BLE"),
    WIFI_DIRECT("Wi-Fi P2P")
}

enum class MessageStatus {
    SENDING,
    RELAYED,
    DELIVERED
}

data class MeshChannel(
    val id: String,
    val name: String,
    val topic: String,
    val activeNodes: Int
)

data class MeshPeer(
    val id: String,
    val callsign: String,
    val peerHash: String,
    val rssiDbm: Int,
    val hops: Int,
    val angleDeg: Float,
    val distanceMeters: Int,
    val transport: TransportType,
    val isRelay: Boolean,
    val isBridgeOnline: Boolean = false,
    val latOffset: Float,
    val lonOffset: Float,
    val lastSeenLabel: String
)

data class MeshMessage(
    val id: String,
    val channelId: String,
    val directPeerId: String? = null,
    val senderName: String,
    val senderInitial: String,
    val content: String,
    val timestamp: String,
    val hops: Int = 0,
    val isMine: Boolean = false,
    val isEncrypted: Boolean = true,
    val isSos: Boolean = false,
    val isVoiceNote: Boolean = false,
    val voiceDurationSec: Int = 0,
    val selfDestructSec: Int? = null,
    val status: MessageStatus = MessageStatus.DELIVERED
)

data class FileTransferItem(
    val id: String,
    val fileName: String,
    val peerName: String,
    val sizeLabel: String,
    val progress: Float,
    val completed: Boolean
)

data class UserProfile(
    val callsign: String,
    val peerId: String,
    val keyFingerprint: String,
    val bleRelayEnabled: Boolean = true,
    val wifiDirectEnabled: Boolean = true,
    val globalBridgeEnabled: Boolean = false,
    val biometricLockEnabled: Boolean = false,
    val defaultSelfDestructSec: Int? = null,
    val amoledDarkMode: Boolean = false,
    val offlineMapCached: Boolean = true
)
