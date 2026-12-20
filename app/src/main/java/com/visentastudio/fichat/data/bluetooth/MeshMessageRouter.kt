package com.visentastudio.fichat.data.bluetooth

import com.visentastudio.fichat.domain.model.MeshMessage
import java.util.Collections

class MeshMessageRouter {

    private val seenMessageIds = Collections.synchronizedSet(LinkedHashSet<String>())
    private val maxCacheSize = 1000

    fun processIncomingMessage(
        message: MeshMessage,
        myDeviceId: String,
        onLocalDelivery: (MeshMessage) -> Unit,
        onForwardMessage: (MeshMessage) -> Unit
    ) {
        if (message.id.isBlank()) return

        synchronized(seenMessageIds) {
            if (seenMessageIds.contains(message.id)) {
                return
            }
            if (seenMessageIds.size >= maxCacheSize) {
                val iterator = seenMessageIds.iterator()
                if (iterator.hasNext()) {
                    iterator.next()
                    iterator.remove()
                }
            }
            seenMessageIds.add(message.id)
        }

        // Deliver locally
        // If it's a private message, check if we are the recipient
        // We will pass this responsibility to onLocalDelivery or handle it upstream.
        // Actually, if it's a private message and we are NOT the recipient, 
        // we should still forward it (Store & Forward) but not deliver to our local UI database.
        // For now, let's deliver it and let the Repository decide whether to save it to DB.
        onLocalDelivery(message)

        // Forwarding check (High-Priority SOS Flooding)
        val isSos = message.isCriticalSos || message.type == com.visentastudio.fichat.domain.model.MessageType.SOS_BEACON
        val shouldForward = if (isSos) message.ttl > 0 else message.ttl > 1

        if (shouldForward) {
            // Append our device ID to the route trace to track hops
            val newRouteTrace = message.routeTrace.toMutableList()
            if (!newRouteTrace.contains(myDeviceId)) {
                newRouteTrace.add(myDeviceId)
            }
            
            val newTtl = if (isSos && message.ttl <= 1) 3 else message.ttl - 1
            val forwardedMessage = message.copy(
                ttl = newTtl,
                hopCount = message.hopCount + 1,
                routeTrace = newRouteTrace
            )
            onForwardMessage(forwardedMessage)
        }
    }

    fun markMessageAsSeen(messageId: String) {
        synchronized(seenMessageIds) {
            seenMessageIds.add(messageId)
        }
    }

    fun isMessageSeen(messageId: String): Boolean {
        return synchronized(seenMessageIds) {
            seenMessageIds.contains(messageId)
        }
    }
}
