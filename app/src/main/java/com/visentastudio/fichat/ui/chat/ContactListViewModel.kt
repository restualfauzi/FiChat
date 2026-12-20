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
    private val repository: MeshRepository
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
