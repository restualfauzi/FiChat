package com.visentastudio.fichat.data.security

import android.content.Context
import android.util.Base64
import com.visentastudio.fichat.data.local.database.FiChatDatabase
import com.visentastudio.fichat.data.local.entity.ContactEntity
import com.visentastudio.fichat.data.local.entity.MessageEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

class BackupManager(private val context: Context) {

    companion object {
        private const val PBKDF2_ITERATIONS = 10000
        private const val KEY_LENGTH = 256
        private const val SALT_LENGTH = 16
        private const val IV_LENGTH = 12
        private const val TAG_LENGTH = 128
        private const val CIPHER_ALGO = "AES/GCM/NoPadding"
    }

    private fun deriveKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val keyBytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(keyBytes, "AES")
    }

    suspend fun createEncryptedBackup(passphrase: String): String = withContext(Dispatchers.IO) {
        val db = FiChatDatabase.getInstance(context)
        val contacts = db.contactDao().getAllContactsList()
        val messages = db.messageDao().getAllMessagesList()

        val jsonRoot = JSONObject().apply {
            put("version", 1)
            put("timestamp", System.currentTimeMillis())

            val contactsArray = JSONArray()
            contacts.forEach { c ->
                contactsArray.put(JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("username", c.username)
                    put("lastSeen", c.lastSeenTimestamp)
                    put("publicKey", c.publicKey ?: "")
                    put("isBlocked", c.isBlocked)
                    put("photoUrl", c.photoUrl ?: "")
                })
            }
            put("contacts", contactsArray)

            val messagesArray = JSONArray()
            messages.forEach { m ->
                messagesArray.put(JSONObject().apply {
                    put("id", m.id)
                    put("senderId", m.senderId)
                    put("senderName", m.senderName)
                    put("content", m.content)
                    put("timestamp", m.timestamp)
                    put("messageType", m.messageType)
                    put("recipientId", m.recipientId ?: "")
                    put("isSelfDestruct", m.isSelfDestruct)
                    put("isCloud", m.isCloud)
                    put("isCriticalSos", m.isCriticalSos)
                })
            }
            put("messages", messagesArray)
        }

        val plainTextBytes = jsonRoot.toString().toByteArray(Charsets.UTF_8)

        val salt = ByteArray(SALT_LENGTH).apply { SecureRandom().nextBytes(this) }
        val iv = ByteArray(IV_LENGTH).apply { SecureRandom().nextBytes(this) }

        val secretKey = deriveKey(passphrase, salt)
        val cipher = Cipher.getInstance(CIPHER_ALGO)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(TAG_LENGTH, iv))

        val cipherText = cipher.doFinal(plainTextBytes)
        val combined = salt + iv + cipherText

        Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    suspend fun restoreEncryptedBackup(backupBase64: String, passphrase: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val combined = Base64.decode(backupBase64, Base64.NO_WRAP)
            if (combined.size < SALT_LENGTH + IV_LENGTH) return@withContext false

            val salt = combined.copyOfRange(0, SALT_LENGTH)
            val iv = combined.copyOfRange(SALT_LENGTH, SALT_LENGTH + IV_LENGTH)
            val cipherText = combined.copyOfRange(SALT_LENGTH + IV_LENGTH, combined.size)

            val secretKey = deriveKey(passphrase, salt)
            val cipher = Cipher.getInstance(CIPHER_ALGO)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(TAG_LENGTH, iv))

            val plainTextBytes = cipher.doFinal(cipherText)
            val jsonStr = String(plainTextBytes, Charsets.UTF_8)
            val jsonRoot = JSONObject(jsonStr)

            val version = jsonRoot.optInt("version", -1)
            if (version < 1) {
                android.util.Log.e("BackupManager", "Unsupported or invalid backup schema version: $version")
                return@withContext false
            }

            val db = FiChatDatabase.getInstance(context)

            val contactsArray = jsonRoot.optJSONArray("contacts")
            if (contactsArray != null) {
                for (i in 0 until contactsArray.length()) {
                    val obj = contactsArray.getJSONObject(i)
                    val contact = ContactEntity(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        username = obj.optString("username", ""),
                        lastSeenTimestamp = obj.optLong("lastSeen", System.currentTimeMillis()),
                        publicKey = obj.optString("publicKey").ifBlank { null },
                        isBlocked = obj.optBoolean("isBlocked", false),
                        photoUrl = obj.optString("photoUrl").ifBlank { null }
                    )
                    db.contactDao().insertOrUpdateContact(contact)
                }
            }

            val messagesArray = jsonRoot.optJSONArray("messages")
            if (messagesArray != null) {
                for (i in 0 until messagesArray.length()) {
                    val obj = messagesArray.getJSONObject(i)
                    val message = MessageEntity(
                        id = obj.getString("id"),
                        senderId = obj.getString("senderId"),
                        senderName = obj.optString("senderName", "User"),
                        content = obj.optString("content", ""),
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                        messageType = obj.optString("messageType", "TEXT"),
                        hopCount = 0,
                        ttl = 3,
                        recipientId = obj.optString("recipientId").ifBlank { null },
                        isSelfDestruct = obj.optBoolean("isSelfDestruct", false),
                        isCloud = obj.optBoolean("isCloud", false),
                        isCriticalSos = obj.optBoolean("isCriticalSos", false)
                    )
                    db.messageDao().insertMessage(message)
                }
            }

            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
