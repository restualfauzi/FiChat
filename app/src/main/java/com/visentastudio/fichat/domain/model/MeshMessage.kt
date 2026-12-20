package com.visentastudio.fichat.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class MeshMessage(
    val id: String,
    val senderId: String,
    val senderName: String,
    val content: String,
    val timestamp: Long,
    val type: MessageType = MessageType.TEXT,
    val hopCount: Int = 0,
    val routeTrace: List<String> = emptyList(), // Stores device IDs it passed through
    val ttl: Int = 3, // Time To Live (max hops)
    val replyToId: String? = null,
    val replyToSenderName: String? = null,
    val replyToContent: String? = null,
    val recipientId: String? = null, // For Private Messages
    val isSelfDestruct: Boolean = false,
    val seenTimestamp: Long? = null,
    val isCloud: Boolean = false,
    val senderPhotoUrl: String? = null,
    val reactions: Map<String, String> = emptyMap(),
    val isCriticalSos: Boolean = false,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val attachmentPath: String? = null, // URI or local path for Image/File
    val channelId: String = "#Umum"
)
