package com.visentastudio.fichat.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.visentastudio.fichat.data.local.entity.ContactEntity
import com.visentastudio.fichat.domain.model.MeshDevice
import com.visentastudio.fichat.domain.model.UserProfile
import com.visentastudio.fichat.domain.repository.MeshRepository
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ContactListViewModel(
    private val repository: MeshRepository,
    private val cloudRepository: com.visentastudio.fichat.data.repository.CloudRepository? = null
) : ViewModel() {

    val contacts: StateFlow<List<ContactEntity>> = repository.contactsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val blockedContacts: StateFlow<List<ContactEntity>> = repository.blockedContactsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val currentUser: StateFlow<UserProfile> = repository.userProfileFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserProfile("", "User", "@user")
    )

    val connectedDevices: StateFlow<List<MeshDevice>> = repository.connectedDevicesState

    val cloudUsers: StateFlow<List<MeshDevice>> = (
        cloudRepository?.getCloudUsersFlow() ?: kotlinx.coroutines.flow.flowOf(emptyList())
    ).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val cloudPhotoUrls: StateFlow<Map<String, String>> = (
        cloudRepository?.getCloudUserPhotosFlow() ?: kotlinx.coroutines.flow.flowOf(emptyMap())
    ).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyMap()
    )

    val registeredUsers: StateFlow<List<com.visentastudio.fichat.domain.model.RegisteredUser>> = (
        cloudRepository?.getRegisteredUsersFlow() ?: kotlinx.coroutines.flow.flowOf(emptyList())
    ).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val isCloudSignedIn: StateFlow<Boolean> = (
        cloudRepository?.isSignedInFlow() ?: kotlinx.coroutines.flow.flowOf(false)
    ).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = cloudRepository?.isSignedIn ?: false
    )

    val cloudUserId: StateFlow<String?> = (
        cloudRepository?.currentAuthUidFlow() ?: kotlinx.coroutines.flow.flowOf(null)
    ).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = cloudRepository?.currentAuthUid
    )

    // Pending friend requests received from other users (isPendingRequest = true && isOutgoingRequest = false)
    val pendingFriendRequests: StateFlow<List<ContactEntity>> = repository.allRawContactsFlow
        .map { list -> list.filter { !it.isBlocked && it.isPendingRequest && !it.isOutgoingRequest } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Pending friend requests sent by this user (isPendingRequest = true && isOutgoingRequest = true)
    val pendingOutgoingRequests: StateFlow<List<ContactEntity>> = repository.allRawContactsFlow
        .map { list -> list.filter { !it.isBlocked && it.isPendingRequest && it.isOutgoingRequest } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun acceptFriendRequest(contactId: String) {
        viewModelScope.launch {
            repository.acceptFriendRequest(contactId)
        }
    }

    fun declineFriendRequest(contactId: String) {
        viewModelScope.launch {
            repository.declineFriendRequest(contactId)
        }
    }

    val myPublicKey: String? by lazy {
        try {
            com.visentastudio.fichat.data.security.CryptoManager().getMyPublicKeyBase64()
        } catch (_: Throwable) {
            null
        }
    }

    fun sendFriendRequestByUid(id: String, name: String, publicKey: String? = null) {
        if (id.isBlank() || name.isBlank()) return
        val cleanId = id.trim()
        val shortUid = com.visentastudio.fichat.domain.model.formatDisplayUid(cleanId)
        val photoMap = cloudPhotoUrls.value
        val resolvedPhoto = photoMap[cleanId]
            ?: (if (shortUid.isNotBlank() && shortUid != "00000000") photoMap[shortUid] else null)
            ?: photoMap["name:${name.trim().lowercase()}"]
        viewModelScope.launch {
            repository.sendFriendRequest(
                targetUserId = cleanId,
                targetUserName = name.trim(),
                targetPhotoUrl = resolvedPhoto,
                targetPublicKey = publicKey
            )
        }
    }

    fun addContactByUid(id: String, name: String, username: String) {
        if (id.isBlank() || name.isBlank()) return
        viewModelScope.launch {
            val contact = ContactEntity(
                id = id.trim(),
                name = name.trim(),
                username = if (username.startsWith("@")) username.trim() else "@${username.trim()}",
                lastSeenTimestamp = System.currentTimeMillis(),
                isPendingRequest = false,
                isOutgoingRequest = false
            )
            repository.saveContact(contact)
        }
    }

    fun ensureContactSaved(
        user: com.visentastudio.fichat.domain.model.RegisteredUser,
        onReady: (String, String) -> Unit
    ) {
        if (user.uid.isBlank()) return
        val resolvedName = user.name.ifBlank { "User ${user.shortUid}" }
        viewModelScope.launch {
            val existing = repository.getContact(user.uid)
            val updated = if (existing != null) {
                existing.copy(
                    name = if (existing.name.isBlank() || existing.name.startsWith("User ") || existing.name.startsWith("User_")) resolvedName else existing.name,
                    username = if (existing.username.isBlank()) user.username else existing.username,
                    photoUrl = existing.photoUrl?.takeIf { it.isNotBlank() } ?: user.photoUrl,
                    publicKey = existing.publicKey?.takeIf { it.isNotBlank() } ?: user.publicKey,
                    lastSeenTimestamp = maxOf(existing.lastSeenTimestamp, user.lastActive)
                )
            } else {
                ContactEntity(
                    id = user.uid,
                    name = resolvedName,
                    username = user.username,
                    lastSeenTimestamp = if (user.lastActive > 0L) user.lastActive else System.currentTimeMillis(),
                    isPendingRequest = false,
                    isOutgoingRequest = false,
                    photoUrl = user.photoUrl,
                    publicKey = user.publicKey
                )
            }
            if (existing?.isBlocked != true) {
                repository.saveContact(updated)
            }
            onReady(user.uid, updated.name)
        }
    }

    fun sendFriendRequestToUser(user: com.visentastudio.fichat.domain.model.RegisteredUser) {
        if (user.uid.isBlank()) return
        viewModelScope.launch {
            repository.sendFriendRequest(
                targetUserId = user.uid,
                targetUserName = user.name.ifBlank { "User ${user.shortUid}" },
                targetPhotoUrl = user.photoUrl,
                targetPublicKey = user.publicKey
            )
        }
    }

    fun deleteContact(contactId: String) {
        viewModelScope.launch {
            repository.deleteContact(contactId)
        }
    }

    fun blockContact(contactId: String) {
        viewModelScope.launch {
            repository.blockContact(contactId)
        }
    }

    fun unblockContact(contactId: String) {
        viewModelScope.launch {
            repository.unblockContact(contactId)
        }
    }
}
