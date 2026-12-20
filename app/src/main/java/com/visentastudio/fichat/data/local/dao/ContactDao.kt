package com.visentastudio.fichat.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.visentastudio.fichat.data.local.entity.ContactEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ContactDao {
    @Query("SELECT * FROM contacts WHERE isBlocked = 0 AND isPendingRequest = 0 ORDER BY lastSeenTimestamp DESC")
    fun getAllContacts(): Flow<List<ContactEntity>>

    @Query("SELECT * FROM contacts WHERE isBlocked = 0 AND isPendingRequest = 1 AND isOutgoingRequest = 0 ORDER BY lastSeenTimestamp DESC")
    fun getPendingFriendRequests(): Flow<List<ContactEntity>>

    @Query("SELECT * FROM contacts WHERE isBlocked = 0 AND isPendingRequest = 1 AND isOutgoingRequest = 1 ORDER BY lastSeenTimestamp DESC")
    fun getPendingOutgoingRequests(): Flow<List<ContactEntity>>

    @Query("SELECT * FROM contacts WHERE isBlocked = 0 AND isPendingRequest = 1 AND isOutgoingRequest = 1")
    suspend fun getPendingOutgoingRequestsList(): List<ContactEntity>

    @Query("SELECT * FROM contacts WHERE isBlocked = 1 ORDER BY lastSeenTimestamp DESC")
    fun getBlockedContacts(): Flow<List<ContactEntity>>

    @Query("SELECT * FROM contacts WHERE id = :contactId LIMIT 1")
    suspend fun getContactById(contactId: String): ContactEntity?

    @Query("SELECT * FROM contacts")
    fun getAllContactEntitiesFlow(): Flow<List<ContactEntity>>

    @Query("SELECT * FROM contacts")
    suspend fun getAllContactsList(): List<ContactEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateContact(contact: ContactEntity)

    @Query("UPDATE contacts SET isPendingRequest = 0, isOutgoingRequest = 0 WHERE id = :contactId")
    suspend fun acceptPendingRequest(contactId: String)

    @Query("UPDATE contacts SET isBlocked = :blocked WHERE id = :contactId")
    suspend fun setContactBlockedStatus(contactId: String, blocked: Boolean)

    @Query("DELETE FROM contacts WHERE id = :contactId")
    suspend fun deleteContactById(contactId: String)

    @Query("DELETE FROM contacts")
    suspend fun deleteAllContacts()
}
