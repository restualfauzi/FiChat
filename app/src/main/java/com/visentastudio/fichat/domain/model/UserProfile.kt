package com.visentastudio.fichat.domain.model

import androidx.compose.runtime.Immutable
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

@Immutable
data class UserProfile(
    val id: String,
    val name: String,
    val username: String,
    val photoUrl: String? = null
) {
    val displayUid: String get() = formatDisplayUid(id)
}

private val uidCache = ConcurrentHashMap<String, String>()

fun formatDisplayUid(rawId: String): String {
    if (rawId.isBlank()) return "FC-00000000"
    if (rawId.startsWith("FC-") && rawId.length == 11) return rawId
    return uidCache.getOrPut(rawId) {
        val hashBytes = MessageDigest.getInstance("SHA-256").digest(rawId.toByteArray(Charsets.UTF_8))
        val hex = hashBytes.joinToString("") { "%02X".format(it) }
        "FC-${hex.take(8)}"
    }
}
