package com.visentastudio.fichat.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.visentastudio.fichat.domain.model.UserProfile

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val name: String,
    val username: String
) {
    fun toDomain(): UserProfile {
        return UserProfile(
            id = id,
            name = name,
            username = username
        )
    }

    companion object {
        fun fromDomain(profile: UserProfile): UserEntity {
            return UserEntity(
                id = profile.id,
                name = profile.name,
                username = profile.username
            )
        }
    }
}
