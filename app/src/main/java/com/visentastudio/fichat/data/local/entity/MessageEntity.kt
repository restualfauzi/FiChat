package com.visentastudio.fichat.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.visentastudio.fichat.domain.model.MeshMessage
import com.visentastudio.fichat.domain.model.MessageType

@Entity(
    tableName = "messages",
    indices = [
        Index(value = ["senderId", "recipientId"]),
        Index(value = ["channelId", "timestamp"]),
        Index("timestamp")
    ]
)
data class MessageEntity(
    @PrimaryKey val id: String,
    val senderId: String,
    val senderName: String,
    val content: String,
    val timestamp: Long,
    val messageType: String,
    val hopCount: Int,
    val routeTraceJson: String? = null,
    val ttl: Int,
    val replyToId: String? = null,
    val replyToSenderName: String? = null,
    val replyToContent: String? = null,
    val recipientId: String? = null,
    val isSelfDestruct: Boolean = false,
    val seenTimestamp: Long? = null,
    val isCloud: Boolean = false,
    val senderPhotoUrl: String? = null,
    val reactionsJson: String? = null,
    val isCriticalSos: Boolean = false,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val attachmentPath: String? = null,
    val channelId: String = "#Umum"
) {
    fun toDomain(): MeshMessage {
        return MeshMessage(
            id = id,
            senderId = senderId,
            senderName = senderName,
            content = content,
            timestamp = timestamp,
            hopCount = hopCount,
            routeTrace = parseRouteTrace(routeTraceJson),
            ttl = ttl,
            type = try { MessageType.valueOf(messageType) } catch (_: Exception) { MessageType.TEXT },
            replyToId = replyToId,
            replyToSenderName = replyToSenderName,
            replyToContent = replyToContent,
            recipientId = recipientId,
            isSelfDestruct = isSelfDestruct,
            seenTimestamp = seenTimestamp,
            isCloud = isCloud,
            senderPhotoUrl = senderPhotoUrl,
            reactions = parseReactions(reactionsJson),
            isCriticalSos = isCriticalSos,
            latitude = latitude,
            longitude = longitude,
            attachmentPath = attachmentPath,
            channelId = channelId
        )
    }

    companion object {
        fun parseRouteTrace(raw: String?): List<String> {
            if (raw.isNullOrBlank()) return emptyList()
            return try {
                raw.split(",")
            } catch (_: Exception) {
                emptyList()
            }
        }

        fun serializeRouteTrace(list: List<String>): String? {
            if (list.isEmpty()) return null
            return list.joinToString(",")
        }

        fun parseReactions(raw: String?): Map<String, String> {
            if (raw.isNullOrBlank()) return emptyMap()
            return try {
                raw.split(";").mapNotNull { entry ->
                    val parts = entry.split("=")
                    if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                        parts[0] to parts[1]
                    } else null
                }.toMap()
            } catch (_: Exception) {
                emptyMap()
            }
        }

        fun serializeReactions(map: Map<String, String>): String? {
            if (map.isEmpty()) return null
            return map.entries.joinToString(";") { "${it.key}=${it.value}" }
        }

        fun fromDomain(message: MeshMessage): MessageEntity {
            return MessageEntity(
                id = message.id,
                senderId = message.senderId,
                senderName = message.senderName,
                content = message.content,
                timestamp = message.timestamp,
                messageType = message.type.name,
                hopCount = message.hopCount,
                routeTraceJson = serializeRouteTrace(message.routeTrace),
                ttl = message.ttl,
                replyToId = message.replyToId,
                replyToSenderName = message.replyToSenderName,
                replyToContent = message.replyToContent,
                recipientId = message.recipientId,
                isSelfDestruct = message.isSelfDestruct,
                seenTimestamp = message.seenTimestamp,
                isCloud = message.isCloud,
                senderPhotoUrl = message.senderPhotoUrl,
                reactionsJson = serializeReactions(message.reactions),
                isCriticalSos = message.isCriticalSos,
                latitude = message.latitude,
                longitude = message.longitude,
                attachmentPath = message.attachmentPath,
                channelId = message.channelId
            )
        }
    }
}
