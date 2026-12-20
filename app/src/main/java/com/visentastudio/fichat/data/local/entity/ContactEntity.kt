package com.visentastudio.fichat.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.visentastudio.fichat.domain.model.UserProfile

@Entity(tableName = "contacts")
data class ContactEntity(
    @PrimaryKey val id: String,
    val name: String,
    val username: String,
    val lastSeenTimestamp: Long = 0,
    val publicKey: String? = null, // For E2E Encryption
    val isBlocked: Boolean = false,
    val isPendingRequest: Boolean = false,
    val isOutgoingRequest: Boolean = false,
    val photoUrl: String? = null
) {
    fun toDomain(): UserProfile {
        return UserProfile(
            id = id,
            name = name,
            username = username,
            photoUrl = photoUrl
        )
    }

    companion object {
        fun fromDomain(profile: UserProfile, publicKey: String? = null, lastSeen: Long = System.currentTimeMillis(), isBlocked: Boolean = false): ContactEntity {
            return ContactEntity(
                id = profile.id,
                name = profile.name,
                username = profile.username,
                lastSeenTimestamp = lastSeen,
                publicKey = publicKey,
                isBlocked = isBlocked
            )
        }
    }
}
