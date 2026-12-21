package com.visentastudio.fichat.data.repository

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.visentastudio.fichat.domain.model.MeshDevice
import com.visentastudio.fichat.domain.model.MeshMessage
import com.visentastudio.fichat.domain.model.MessageType
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class CloudRepository {
    private val database: FirebaseDatabase by lazy {
        val url = "https://fichatproject-default-rtdb.asia-southeast1.firebasedatabase.app"
        val db = try {
            FirebaseDatabase.getInstance(url)
        } catch (_: Exception) {
            FirebaseDatabase.getInstance()
        }
        db.apply {
            runCatching {
                setPersistenceEnabled(true)
            }
        }
    }
    private val auth = FirebaseAuth.getInstance()

    private val MESSAGES_PATH = "public_messages"
    private val PRIVATE_MESSAGES_PATH = "private_messages"
    private val USERS_PATH = "active_users"

    private val isSignedIn: Boolean
        get() = auth.currentUser != null

    private fun DataSnapshot.toMeshMessage(): MeshMessage? {
        return try {
            val id = key ?: return null
            val senderId = child("senderId").getValue(String::class.java) ?: ""
            val senderName = child("senderName").getValue(String::class.java) ?: "User"
            val recipientId = child("recipientId").getValue(String::class.java)
            val content = child("content").getValue(String::class.java) ?: ""
            val timestamp = child("timestamp").getValue(Long::class.java) ?: 0L
            val typeName = child("type").getValue(String::class.java) ?: "TEXT"
            val type = try { MessageType.valueOf(typeName) } catch (_: Exception) { MessageType.TEXT }
            val replyToId = child("replyToId").getValue(String::class.java)
            val replyToSenderName = child("replyToSenderName").getValue(String::class.java)
            val replyToContent = child("replyToContent").getValue(String::class.java)

            MeshMessage(
                id = id,
                senderId = senderId,
                senderName = senderName,
                recipientId = recipientId,
                content = content,
                timestamp = timestamp,
                type = type,
                replyToId = replyToId,
                replyToSenderName = replyToSenderName,
                replyToContent = replyToContent,
                isCloud = true
            )
        } catch (e: Exception) {
            Log.e("CloudRepository", "Error parsing message from DataSnapshot", e)
            null
        }
    }

    fun getCloudMessagesFlow(): Flow<List<MeshMessage>> = callbackFlow {
        val query = database.getReference(MESSAGES_PATH)
            .orderByChild("timestamp")
            .limitToLast(50) // Low-bandwidth optimization: limit to last 50 messages

        var listener: ValueEventListener? = null

        fun detachListener() {
            listener?.let { query.removeEventListener(it) }
            listener = null
        }

        fun attachListener() {
            if (listener != null) return
            val valueListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val messages = snapshot.children.mapNotNull { child ->
                        val msg = child.toMeshMessage()
                        if (msg != null && msg.recipientId.isNullOrBlank()) msg else null
                    }
                    trySend(messages)
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.w("CloudRepository", "RTDB public messages listener cancelled: ${error.message}")
                }
            }
            listener = valueListener
            query.addValueEventListener(valueListener)
        }

        val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            if (firebaseAuth.currentUser != null) {
                attachListener()
            } else {
                detachListener()
                trySend(emptyList())
            }
        }

        auth.addAuthStateListener(authListener)

        awaitClose {
            auth.removeAuthStateListener(authListener)
            detachListener()
        }
    }

    fun getPrivateCloudMessagesFlow(): Flow<List<MeshMessage>> = callbackFlow {
        val query = database.getReference(PRIVATE_MESSAGES_PATH)
            .orderByChild("timestamp")
            .limitToLast(50) // Low-bandwidth optimization

        var listener: ValueEventListener? = null

        fun detachListener() {
            listener?.let { query.removeEventListener(it) }
            listener = null
        }

        fun attachListener() {
            if (listener != null) return
            val valueListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val messages = snapshot.children.mapNotNull { child ->
                        child.toMeshMessage()
                    }
                    trySend(messages)
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.w("CloudRepository", "RTDB private messages listener cancelled: ${error.message}")
                }
            }
            listener = valueListener
            query.addValueEventListener(valueListener)
        }

        val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            if (firebaseAuth.currentUser != null) {
                attachListener()
            } else {
                detachListener()
                trySend(emptyList())
            }
        }

        auth.addAuthStateListener(authListener)

        awaitClose {
            auth.removeAuthStateListener(authListener)
            detachListener()
        }
    }

    fun sendCloudMessage(message: MeshMessage) {
        if (!isSignedIn) return
        val targetPath = if (!message.recipientId.isNullOrBlank()) PRIVATE_MESSAGES_PATH else MESSAGES_PATH
        val ref = database.getReference(targetPath).child(message.id)

        val msgData = hashMapOf(
            "senderId" to message.senderId,
            "senderName" to message.senderName,
            "recipientId" to message.recipientId,
            "content" to message.content,
            "timestamp" to message.timestamp,
            "type" to message.type.name,
            "replyToId" to message.replyToId,
            "replyToSenderName" to message.replyToSenderName,
            "replyToContent" to message.replyToContent
        )

        ref.setValue(msgData)
            .addOnSuccessListener {
                Log.d("CloudRepository", "RTDB message sent successfully to $targetPath/${message.id}")
            }
            .addOnFailureListener { e ->
                Log.w("CloudRepository", "Error sending RTDB message to $targetPath", e)
            }
    }

    fun deleteCloudMessage(messageId: String) {
        if (messageId.isBlank() || !isSignedIn) return
        database.getReference(MESSAGES_PATH).child(messageId).removeValue()
            .addOnSuccessListener {
                Log.d("CloudRepository", "Public cloud message deleted: $messageId")
            }
            .addOnFailureListener { e ->
                Log.w("CloudRepository", "Error deleting public cloud message", e)
            }

        deletePrivateCloudMessage(messageId)
    }

    fun deletePrivateCloudMessage(messageId: String) {
        if (messageId.isBlank() || !isSignedIn) return
        database.getReference(PRIVATE_MESSAGES_PATH).child(messageId).removeValue()
            .addOnSuccessListener {
                Log.d("CloudRepository", "Private cloud message deleted: $messageId")
            }
            .addOnFailureListener { e ->
                Log.w("CloudRepository", "Error deleting private cloud message: $messageId", e)
            }
    }

    fun deletePrivateCloudConversation(myId: String, partnerId: String) {
        if (myId.isBlank() || partnerId.isBlank() || !isSignedIn) return
        val ref = database.getReference(PRIVATE_MESSAGES_PATH)
        ref.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val updates = hashMapOf<String, Any?>()
                snapshot.children.forEach { child ->
                    val sender = child.child("senderId").getValue(String::class.java) ?: ""
                    val recipient = child.child("recipientId").getValue(String::class.java) ?: ""
                    if ((sender == myId && recipient == partnerId) || (sender == partnerId && recipient == myId)) {
                        child.key?.let { updates[it] = null }
                    }
                }
                if (updates.isNotEmpty()) {
                    ref.updateChildren(updates).addOnSuccessListener {
                        Log.d("CloudRepository", "Private cloud conversation deleted between $myId and $partnerId")
                    }
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Log.w("CloudRepository", "Error deleting private cloud conversation: ${error.message}")
            }
        })
    }

    fun clearAllCloudMessages() {
        if (!isSignedIn) return
        database.getReference(MESSAGES_PATH).removeValue()
            .addOnSuccessListener {
                Log.d("CloudRepository", "All public cloud messages cleared in RTDB")
            }
            .addOnFailureListener { e ->
                Log.w("CloudRepository", "Error clearing public cloud messages in RTDB", e)
            }
    }

    fun updateUserPresence(userId: String, userName: String, photoUrl: String? = null, latitude: Double? = null, longitude: Double? = null) {
        if (userId.isBlank() || !isSignedIn) return
        val userRef = database.getReference(USERS_PATH).child(userId)

        val userData = hashMapOf<String, Any?>(
            "userId" to userId,
            "userName" to userName,
            "lastActive" to System.currentTimeMillis(),
            "photoUrl" to photoUrl
        )
        if (latitude != null && longitude != null && latitude != 0.0 && longitude != 0.0) {
            userData["latitude"] = latitude
            userData["longitude"] = longitude
        }

        userRef.updateChildren(userData).addOnSuccessListener {
            Log.d("CloudRepository", "Presence updated in RTDB for $userName")
        }
        // Low-bandwidth & low-battery optimization: Automatically removes user node from active_users when disconnected
        userRef.onDisconnect().removeValue()
    }

    fun getCloudUsersFlow(): Flow<List<MeshDevice>> = callbackFlow {
        val userMap = mutableMapOf<String, MeshDevice>()

        fun emitUsers() {
            trySend(userMap.values.toList())
        }

        val usersRef = database.getReference(USERS_PATH)
        val msgRef = database.getReference(MESSAGES_PATH).limitToLast(50)

        var usersListener: ValueEventListener? = null
        var msgListener: ValueEventListener? = null

        fun detachListeners() {
            usersListener?.let { usersRef.removeEventListener(it) }
            msgListener?.let { msgRef.removeEventListener(it) }
            usersListener = null
            msgListener = null
        }

        fun attachListeners() {
            if (usersListener != null || msgListener != null) return

            val activeUsersListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val currentTime = System.currentTimeMillis()
                    val activeCutoff = 15 * 60 * 1000L // 15 minutes
                    snapshot.children.forEach { child ->
                        val uid = child.child("userId").getValue(String::class.java)
                            ?: child.child("senderId").getValue(String::class.java)
                            ?: child.key ?: ""
                        val name = child.child("userName").getValue(String::class.java)
                            ?: child.child("senderName").getValue(String::class.java) ?: "Cloud User"
                        val lastActive = child.child("lastActive").getValue(Long::class.java)
                            ?: child.child("timestamp").getValue(Long::class.java) ?: System.currentTimeMillis()
                        val photoUrl = child.child("photoUrl").getValue(String::class.java)
                        val lat = child.child("latitude").getValue(Double::class.java)
                        val lon = child.child("longitude").getValue(Double::class.java)

                        if (uid.isNotBlank() && (currentTime - lastActive <= activeCutoff)) {
                            val existing = userMap[uid]
                            userMap[uid] = MeshDevice(
                                id = uid,
                                name = name,
                                rssi = -50,
                                distanceKm = 0.0,
                                latitude = lat ?: existing?.latitude,
                                longitude = lon ?: existing?.longitude,
                                isConnected = true,
                                lastSeen = lastActive,
                                isMesh = existing?.isMesh ?: false,
                                isCloud = true,
                                photoUrl = photoUrl
                            )
                        } else if (uid.isNotBlank() && (currentTime - lastActive > activeCutoff)) {
                            userMap.remove(uid)
                        }
                    }
                    emitUsers()
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.w("CloudRepository", "RTDB users listener cancelled: ${error.message}")
                }
            }

            val messagesUsersListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    snapshot.children.forEach { child ->
                        val senderId = child.child("senderId").getValue(String::class.java) ?: ""
                        val senderName = child.child("senderName").getValue(String::class.java) ?: "Cloud User"
                        val ts = child.child("timestamp").getValue(Long::class.java) ?: System.currentTimeMillis()
                        val photoUrl = child.child("photoUrl").getValue(String::class.java)
                        val content = child.child("content").getValue(String::class.java) ?: ""

                        var lat = child.child("latitude").getValue(Double::class.java)
                        var lon = child.child("longitude").getValue(Double::class.java)
                        if (lat == null || lon == null) {
                            val parts = content.split("|")
                            val latStr = parts.find { it.startsWith("LAT:") }?.removePrefix("LAT:")
                            val lonStr = parts.find { it.startsWith("LON:") }?.removePrefix("LON:")
                            if (latStr != null && lonStr != null) {
                                lat = latStr.toDoubleOrNull()
                                lon = lonStr.toDoubleOrNull()
                            }
                        }

                        if (senderId.isNotBlank()) {
                            val existing = userMap[senderId]
                            if (existing == null) {
                                userMap[senderId] = MeshDevice(
                                    id = senderId,
                                    name = senderName,
                                    rssi = -50,
                                    distanceKm = 0.0,
                                    latitude = lat,
                                    longitude = lon,
                                    isConnected = true,
                                    lastSeen = ts,
                                    isMesh = false,
                                    isCloud = true,
                                    photoUrl = photoUrl
                                )
                            } else {
                                userMap[senderId] = existing.copy(
                                    isCloud = true,
                                    latitude = lat ?: existing.latitude,
                                    longitude = lon ?: existing.longitude,
                                    lastSeen = maxOf(existing.lastSeen, ts)
                                )
                            }
                        }
                    }
                    emitUsers()
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.w("CloudRepository", "RTDB msg users listener cancelled: ${error.message}")
                }
            }

            usersListener = activeUsersListener
            msgListener = messagesUsersListener
            usersRef.addValueEventListener(activeUsersListener)
            msgRef.addValueEventListener(messagesUsersListener)
        }

        val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            if (firebaseAuth.currentUser != null) {
                attachListeners()
            } else {
                detachListeners()
                userMap.clear()
                emitUsers()
            }
        }

        auth.addAuthStateListener(authListener)

        awaitClose {
            auth.removeAuthStateListener(authListener)
            detachListeners()
        }
    }

    fun checkAppUpdateFlow(currentVersionCode: Int): Flow<AppUpdateInfo?> = callbackFlow {
        var listener: ValueEventListener? = null
        val versionRef = database.getReference("app_config").child("version")

        fun detachListener() {
            listener?.let { versionRef.removeEventListener(it) }
            listener = null
        }

        fun attachListener() {
            if (listener != null) return
            val valueListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (snapshot.exists()) {
                        val latestCode = snapshot.child("latestVersionCode").getValue(Long::class.java)?.toInt()
                            ?: snapshot.child("latestVersionCode").getValue(String::class.java)?.toIntOrNull()
                            ?: currentVersionCode
                        val latestName = snapshot.child("latestVersionName").getValue(String::class.java) ?: "1.4.3"
                        val updateUrl = snapshot.child("updateUrl").getValue(String::class.java)
                            ?: "https://play.google.com/store/apps/details?id=com.visentastudio.fichat"
                        val updateNotes = snapshot.child("updateNotes").getValue(String::class.java)
                            ?: "A new update for FiChat is available with performance improvements, bug fixes, and new features."
                        val isForce = snapshot.child("isForceUpdate").getValue(Boolean::class.java) ?: false

                        Log.d("CloudRepository", "Update Check: latestCode=$latestCode vs currentVersionCode=$currentVersionCode")

                        if (latestCode > currentVersionCode) {
                            trySend(
                                AppUpdateInfo(
                                    latestVersionCode = latestCode,
                                    latestVersionName = latestName,
                                    updateUrl = updateUrl,
                                    updateNotes = updateNotes,
                                    isForceUpdate = isForce
                                )
                            )
                        } else {
                            trySend(null)
                        }
                    } else {
                        Log.d("CloudRepository", "Update Check: Node app_config/version does not exist in RTDB")
                        trySend(null)
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.w("CloudRepository", "App update check cancelled: ${error.message}")
                    trySend(null)
                }
            }
            listener = valueListener
            versionRef.addValueEventListener(valueListener)
        }

        val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            if (firebaseAuth.currentUser != null) {
                attachListener()
            } else {
                detachListener()
                trySend(null)
            }
        }

        auth.addAuthStateListener(authListener)

        awaitClose {
            auth.removeAuthStateListener(authListener)
            detachListener()
        }
    }
}

data class AppUpdateInfo(
    val latestVersionCode: Int,
    val latestVersionName: String,
    val updateUrl: String,
    val updateNotes: String,
    val isForceUpdate: Boolean = false
)