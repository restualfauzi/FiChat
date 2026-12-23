package com.visentastudio.fichat.domain.model

data class RegisteredUser(
    val uid: String,
    val name: String,
    val username: String,
    val shortUid: String,
    val photoUrl: String? = null,
    val publicKey: String? = null,
    val lastActive: Long = 0L,
    val isOnline: Boolean = false
)

fun buildUserHandle(name: String, uid: String): String {
    val normalized = name.trim()
        .lowercase()
        .replace(Regex("[^a-z0-9._\\s]"), "")
        .replace(Regex("\\s+"), "_")
        .trim('_')
    return if (normalized.isNotBlank() && normalized != "user" && normalized != "cloud_user" && normalized != "fichat_user") {
        "@$normalized"
    } else {
        val suffix = uid.trim().takeLast(4).lowercase().ifBlank { "node" }
        "@user_$suffix"
    }
}

fun filterAndRankRegisteredUsers(
    users: List<RegisteredUser>,
    rawQuery: String
): List<RegisteredUser> {
    val query = rawQuery.trim().lowercase()
    if (query.isEmpty()) {
        return users.sortedWith(
            compareByDescending<RegisteredUser> { it.isOnline }
                .thenByDescending { it.lastActive }
                .thenBy { it.name.lowercase() }
        )
    }

    val cleanQuery = query.removePrefix("@").removePrefix("#")
    if (cleanQuery.isEmpty()) return emptyList()

    return users.mapNotNull { user ->
        val nameLower = user.name.lowercase()
        val handleLower = user.username.lowercase().removePrefix("@")
        val uidLower = user.uid.lowercase()
        val shortUidLower = user.shortUid.lowercase()

        val score = when {
            uidLower == cleanQuery || shortUidLower == cleanQuery -> 100
            handleLower == cleanQuery || nameLower == cleanQuery -> 95
            nameLower.startsWith(cleanQuery) || handleLower.startsWith(cleanQuery) -> 80
            shortUidLower.startsWith(cleanQuery) || uidLower.startsWith(cleanQuery) -> 75
            nameLower.split(" ").any { it.startsWith(cleanQuery) } -> 70
            nameLower.contains(cleanQuery) || handleLower.contains(cleanQuery) -> 55
            shortUidLower.contains(cleanQuery) || uidLower.contains(cleanQuery) -> 45
            else -> 0
        }

        if (score > 0) user to score else null
    }.sortedWith(
        compareByDescending<Pair<RegisteredUser, Int>> { it.second }
            .thenByDescending { it.first.isOnline }
            .thenByDescending { it.first.lastActive }
            .thenBy { it.first.name.lowercase() }
    ).map { it.first }
}
