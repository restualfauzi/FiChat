package com.visentastudio.fichat.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.visentastudio.fichat.data.local.entity.MessageEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageDao {
    @Query("SELECT * FROM (SELECT * FROM messages ORDER BY timestamp DESC LIMIT 300) ORDER BY timestamp ASC")
    fun getAllMessages(): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages ORDER BY timestamp ASC")
    suspend fun getAllMessagesList(): List<MessageEntity>

    @Query("""
        SELECT * FROM messages
        WHERE (
            (
                senderId = :myId
                OR (:myAltId != '' AND senderId = :myAltId)
                OR (:myPrefix != '' AND LENGTH(senderId) >= 8 AND SUBSTR(senderId, 1, 8) = :myPrefix)
                OR (:myCloudId != '' AND senderId = :myCloudId)
                OR (:myCloudAltId != '' AND senderId = :myCloudAltId)
                OR (:myCloudPrefix != '' AND LENGTH(senderId) >= 8 AND SUBSTR(senderId, 1, 8) = :myCloudPrefix)
            )
            AND (
                recipientId = :contactId
                OR (:contactAltId != '' AND recipientId = :contactAltId)
                OR (:contactPrefix != '' AND LENGTH(recipientId) >= 8 AND SUBSTR(recipientId, 1, 8) = :contactPrefix)
            )
        )
        OR (
            (
                senderId = :contactId
                OR (:contactAltId != '' AND senderId = :contactAltId)
                OR (:contactPrefix != '' AND LENGTH(senderId) >= 8 AND SUBSTR(senderId, 1, 8) = :contactPrefix)
            )
            AND (
                recipientId = :myId
                OR (:myAltId != '' AND recipientId = :myAltId)
                OR (:myPrefix != '' AND LENGTH(recipientId) >= 8 AND SUBSTR(recipientId, 1, 8) = :myPrefix)
                OR (:myCloudId != '' AND recipientId = :myCloudId)
                OR (:myCloudAltId != '' AND recipientId = :myCloudAltId)
                OR (:myCloudPrefix != '' AND LENGTH(recipientId) >= 8 AND SUBSTR(recipientId, 1, 8) = :myCloudPrefix)
            )
        )
        ORDER BY timestamp ASC
    """)
    fun getPrivateMessages(
        myId: String,
        contactId: String,
        myAltId: String = myId,
        contactAltId: String = contactId,
        myCloudId: String = "",
        myCloudAltId: String = "",
        myPrefix: String = "",
        contactPrefix: String = "",
        myCloudPrefix: String = ""
    ): Flow<List<MessageEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMessage(message: MessageEntity): Long

    @Query("SELECT EXISTS(SELECT 1 FROM messages WHERE id = :messageId)")
    suspend fun exists(messageId: String): Boolean

    @Query("SELECT MAX(timestamp) FROM messages")
    suspend fun getLatestTimestamp(): Long?

    @Query("SELECT * FROM messages WHERE id = :messageId LIMIT 1")
    suspend fun getMessageById(messageId: String): MessageEntity?

    @Query("UPDATE messages SET reactionsJson = :reactionsJson WHERE id = :messageId")
    suspend fun updateMessageReactions(messageId: String, reactionsJson: String?)

    @Query("UPDATE messages SET content = :content WHERE id = :messageId")
    suspend fun updateMessageContent(messageId: String, content: String)

    @Query("DELETE FROM messages WHERE id = :messageId")
    suspend fun deleteMessageById(messageId: String)

    @Transaction
    @Query("DELETE FROM messages WHERE messageType = 'SYSTEM' OR messageType = 'WALKIE_TALKIE' OR messageType = 'FRIEND_REQUEST' OR messageType = 'FRIEND_ACCEPT' OR messageType = 'ROUTING_PING' OR content LIKE 'PTT_FRAME:%' OR content LIKE 'DELETE_MSG:%' OR content LIKE 'REACTION%' OR content LIKE 'LOCATION_UPDATE:%' OR content LIKE '%|PK:%'")
    suspend fun purgeControlMessages()

    @Transaction
    @Query("DELETE FROM messages WHERE (senderId = :myId OR (:myAltId != '' AND senderId = :myAltId) OR (:myCloudId != '' AND senderId = :myCloudId) OR recipientId = :myId OR (:myAltId != '' AND recipientId = :myAltId) OR (:myCloudId != '' AND recipientId = :myCloudId)) AND (senderId = :contactId OR (:contactAltId != '' AND senderId = :contactAltId) OR recipientId = :contactId OR (:contactAltId != '' AND recipientId = :contactAltId))")
    suspend fun deletePrivateConversation(
        myId: String,
        contactId: String,
        myAltId: String = myId,
        contactAltId: String = contactId,
        myCloudId: String = ""
    )

    @Transaction
    @Query("DELETE FROM messages WHERE recipientId IS NULL OR recipientId = ''")
    suspend fun clearPublicMessages()

    @Transaction
    @Query("DELETE FROM messages")
    suspend fun deleteAllMessages()

    @Query("UPDATE messages SET seenTimestamp = :timestamp WHERE id = :messageId")
    suspend fun markMessageAsSeen(messageId: String, timestamp: Long)

    @Query("UPDATE messages SET seenTimestamp = :timestamp WHERE senderId = :partnerId AND seenTimestamp IS NULL")
    suspend fun markConversationAsSeen(partnerId: String, timestamp: Long)

    @Transaction
    @Query("DELETE FROM messages WHERE isSelfDestruct = 1 AND seenTimestamp IS NOT NULL AND :currentTime - seenTimestamp >= 10000")
    suspend fun deleteExpiredSelfDestructMessages(currentTime: Long)

    @Transaction
    @Query("DELETE FROM messages WHERE :currentTime - timestamp >= :maxAgeMillis")
    suspend fun deleteExpiredMessages(currentTime: Long, maxAgeMillis: Long)
}
