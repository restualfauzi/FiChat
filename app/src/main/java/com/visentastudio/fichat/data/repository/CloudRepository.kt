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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlin.coroutines.resume

enum class CloudErrorType {
    SIGN_IN_REQUIRED,
    PERMISSION_DENIED,
    NETWORK,
    UNKNOWN
}

data class CloudErrorState(
    val type: CloudErrorType,
    val detail: String? = null
)

class CloudRepository {
    private val database: FirebaseDatabase by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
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

    @Volatile
    private var isAuthInitialized: Boolean = false

    private val auth: FirebaseAuth by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        FirebaseAuth.getInstance().also { isAuthInitialized = true }
    }

    /**
     * Checks current sign-in state without forcing FirebaseAuth initialization if not yet created.
     */
    fun peekCurrentAuthPhotoUrl(): String? = if (isAuthInitialized) auth.currentUser?.photoUrl?.toString() else null

    /**
     * Pre-warms FirebaseAuth (and Realtime Database only when signed in) off the main thread.
     */
    fun warmUpIfSignedIn() {
        runCatching {
            if (auth.currentUser != null) {
                database.reference
            }
        }
    }

    private val MESSAGES_PATH = "public_messages"
    private val PRIVATE_MESSAGES_PATH = "private_messages"
    private val USERS_PATH = "active_users"
    private val REGISTERED_USERS_PATH = "registered_users"
    private val TYPING_PUBLIC_PATH = "typing/public"
    private val TYPING_PRIVATE_PATH = "typing/private"
    private val FRIEND_REQUESTS_PATH = "friend_requests"
    private val READ_RECEIPTS_PATH = "read_receipts"
    private val DELETED_USERS_PATH = "deleted_users"
    private val PUBLIC_READ_RECEIPTS_KEY = "public_group"
    private val lastSentPrivateRead = java.util.concurrent.ConcurrentHashMap<String, Long>()
    @Volatile private var lastSentPublicRead: Long = 0L
    @Volatile var isAccountDeletionInProgress: Boolean = false

    private val _cloudError = MutableStateFlow<CloudErrorState?>(null)
    val cloudError: StateFlow<CloudErrorState?> = _cloudError.asStateFlow()
    private var lastErrorWasReadError: Boolean = false

    val isSignedIn: Boolean
        get() = auth.currentUser != null

    val currentAuthUid: String?
        get() = auth.currentUser?.uid

    val currentAuthDisplayName: String?
        get() = auth.currentUser?.displayName

    val currentAuthPhotoUrl: String?
        get() = auth.currentUser?.photoUrl?.toString()

    fun clearCloudError() {
        lastErrorWasReadError = false
        _cloudError.value = null
    }

    fun refreshConnection() {
        runCatching { database.goOnline() }
    }

    fun isSignedInFlow(): Flow<Boolean> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser != null)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    fun currentAuthUidFlow(): Flow<String?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser?.uid)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    fun isConnectedFlow(): Flow<Boolean> = callbackFlow {
        var connectedRef: com.google.firebase.database.DatabaseReference? = null
        var listener: ValueEventListener? = null

        fun detachListener() {
            val r = connectedRef
            val l = listener
            if (r != null && l != null) {
                r.removeEventListener(l)
            }
            listener = null
            connectedRef = null
        }

        fun attachListener() {
            if (listener != null) return
            val ref = database.getReference(".info/connected")
            val valueListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    trySend(snapshot.getValue(Boolean::class.java) == true)
                }

                override fun onCancelled(error: DatabaseError) {
                    trySend(false)
                }
            }
            connectedRef = ref
            listener = valueListener
            ref.addValueEventListener(valueListener)
        }

        val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            if (firebaseAuth.currentUser != null) {
                attachListener()
            } else {
                detachListener()
                trySend(false)
            }
        }
        auth.addAuthStateListener(authListener)

        awaitClose {
            auth.removeAuthStateListener(authListener)
            detachListener()
        }
    }

    private fun classifyDatabaseError(message: String?): CloudErrorState {
        val lower = message.orEmpty().lowercase()
        return when {
            lower.contains("permission") || lower.contains("denied") ->
                CloudErrorState(CloudErrorType.PERMISSION_DENIED)
            lower.contains("network") || lower.contains("disconnect") || lower.contains("offline") ->
                CloudErrorState(CloudErrorType.NETWORK)
            !message.isNullOrBlank() ->
                CloudErrorState(CloudErrorType.UNKNOWN, message)
            else ->
                CloudErrorState(CloudErrorType.UNKNOWN)
        }
    }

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

            val senderPhotoUrl = child("senderPhotoUrl").getValue(String::class.java)?.takeIf { it.isNotBlank() }
                ?: child("photoUrl").getValue(String::class.java)?.takeIf { it.isNotBlank() }

            var latitude = child("latitude").getValue(Double::class.java)
            var longitude = child("longitude").getValue(Double::class.java)
            if ((latitude == null || longitude == null) && (type == MessageType.LOCATION || content.startsWith("LAT:"))) {
                val parts = content.split("|")
                val latStr = parts.find { it.startsWith("LAT:") }?.removePrefix("LAT:")
                val lonStr = parts.find { it.startsWith("LON:") }?.removePrefix("LON:")
                if (latStr != null && lonStr != null) {
                    latitude = latStr.toDoubleOrNull()
                    longitude = lonStr.toDoubleOrNull()
                }
            }

            val isSelfDestruct = child("isSelfDestruct").getValue(Boolean::class.java) ?: false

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
                latitude = latitude,
                longitude = longitude,
                isSelfDestruct = isSelfDestruct,
                isCloud = true,
                senderPhotoUrl = senderPhotoUrl
            )
        } catch (e: Exception) {
            Log.e("CloudRepository", "Error parsing message from DataSnapshot", e)
            null
        }
    }

    fun getCloudMessagesFlow(): Flow<List<MeshMessage>> = callbackFlow {
        var query: com.google.firebase.database.Query? = null
        var listener: ValueEventListener? = null

        fun detachListener() {
            val q = query
            val l = listener
            if (q != null && l != null) {
                q.removeEventListener(l)
            }
            listener = null
            query = null
        }

        fun attachListener() {
            if (listener != null) return
            val activeQuery = database.getReference(MESSAGES_PATH)
                .orderByChild("timestamp")
                .limitToLast(120)
            query = activeQuery
            runCatching { activeQuery.keepSynced(true) }
            val valueListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val allRaw = snapshot.children.mapNotNull { child ->
                        val msg = child.toMeshMessage()
                        if (msg != null && msg.recipientId.isNullOrBlank()) msg else null
                    }.sortedBy { it.timestamp }

                    val reactionsByTarget = mutableMapOf<String, MutableMap<String, String>>()
                    val chatMessages = mutableListOf<MeshMessage>()
                    allRaw.forEach { msg ->
                        if (msg.content.startsWith("REACTION:")) {
                            val payload = msg.content.removePrefix("REACTION:")
                            val sepIdx = payload.indexOf('|')
                            if (sepIdx > 0) {
                                val targetId = payload.substring(0, sepIdx).trim()
                                val emoji = payload.substring(sepIdx + 1).trim()
                                val reactorId = msg.senderId.trim()
                                if (targetId.isNotBlank() && reactorId.isNotBlank()) {
                                    val targetMap = reactionsByTarget.getOrPut(targetId) { mutableMapOf() }
                                    if (emoji.isBlank()) {
                                        targetMap.remove(reactorId)
                                    } else {
                                        targetMap[reactorId] = emoji
                                    }
                                }
                            }
                        } else {
                            chatMessages.add(msg)
                        }
                    }

                    val enrichedMessages = chatMessages.map { msg ->
                        val attached = reactionsByTarget[msg.id]
                        if (attached.isNullOrEmpty()) msg else msg.copy(reactions = attached.toMap())
                    }

                    if (lastErrorWasReadError) {
                        lastErrorWasReadError = false
                        _cloudError.value = null
                    }
                    trySend(enrichedMessages)
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.w("CloudRepository", "RTDB public messages listener cancelled: ${error.message}")
                    lastErrorWasReadError = true
                    _cloudError.value = classifyDatabaseError(error.message)
                }
            }
            listener = valueListener
            activeQuery.addValueEventListener(valueListener)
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
        var query: com.google.firebase.database.Query? = null
        var listener: ValueEventListener? = null

        fun detachListener() {
            val q = query
            val l = listener
            if (q != null && l != null) {
                q.removeEventListener(l)
            }
            listener = null
            query = null
        }

        fun attachListener() {
            if (listener != null) return
            val activeQuery = database.getReference(PRIVATE_MESSAGES_PATH)
                .orderByChild("timestamp")
                .limitToLast(250)
            query = activeQuery
            val valueListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (lastErrorWasReadError && _cloudError.value != null) {
                        lastErrorWasReadError = false
                        _cloudError.value = null
                    }
                    val messages = snapshot.children.mapNotNull { child ->
                        child.toMeshMessage()
                    }.sortedWith(
                        compareBy<MeshMessage> {
                            when {
                                it.content.startsWith("DELETE_MSG:") -> 2
                                it.content.startsWith("REACTION:") -> 1
                                else -> 0
                            }
                        }.thenBy { it.timestamp }
                    )
                    trySend(messages)
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.w("CloudRepository", "RTDB private messages listener cancelled: ${error.message}")
                    lastErrorWasReadError = true
                    _cloudError.value = classifyDatabaseError(error.message)
                }
            }
            listener = valueListener
            activeQuery.addValueEventListener(valueListener)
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

    fun sendCloudMessage(
        message: MeshMessage,
        onResult: (Result<Unit>) -> Unit = {}
    ) {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            _cloudError.value = CloudErrorState(CloudErrorType.SIGN_IN_REQUIRED)
            onResult(Result.failure(IllegalStateException("Google sign-in required")))
            return
        }

        val isPrivate = !message.recipientId.isNullOrBlank()
        val targetPath = if (isPrivate) PRIVATE_MESSAGES_PATH else MESSAGES_PATH
        val messageKey = message.id.ifBlank {
            database.getReference(targetPath).push().key ?: java.util.UUID.randomUUID().toString()
        }
        val ref = database.getReference(targetPath).child(messageKey)

        // Always use Firebase Auth UID as senderId so Firebase Realtime Database rules
        // (`newData.child('senderId').val() == auth.uid`) never reject and roll back writes.
        val resolvedSenderId = currentUser.uid
        val resolvedSenderName = message.senderName.ifBlank {
            currentUser.displayName?.takeIf { it.isNotBlank() } ?: "FiChat User"
        }
        val resolvedTimestamp = if (message.timestamp > 0L) message.timestamp else System.currentTimeMillis()

        val msgData = hashMapOf<String, Any>(
            "senderId" to resolvedSenderId,
            "senderName" to resolvedSenderName,
            "content" to message.content,
            "timestamp" to resolvedTimestamp,
            "type" to message.type.name
        )
        val resolvedSenderPhotoUrl = message.senderPhotoUrl?.takeIf { it.isNotBlank() }
            ?: currentUser.photoUrl?.toString()?.takeIf { it.isNotBlank() }
        if (!resolvedSenderPhotoUrl.isNullOrBlank()) {
            msgData["senderPhotoUrl"] = resolvedSenderPhotoUrl
            msgData["photoUrl"] = resolvedSenderPhotoUrl
        }
        if (!message.recipientId.isNullOrBlank()) {
            msgData["recipientId"] = message.recipientId
        }
        if (!message.replyToId.isNullOrBlank()) {
            msgData["replyToId"] = message.replyToId
        }
        if (!message.replyToSenderName.isNullOrBlank()) {
            msgData["replyToSenderName"] = message.replyToSenderName
        }
        if (!message.replyToContent.isNullOrBlank()) {
            msgData["replyToContent"] = message.replyToContent
        }
        if (message.latitude != null) {
            msgData["latitude"] = message.latitude
        }
        if (message.longitude != null) {
            msgData["longitude"] = message.longitude
        }
        if (message.isSelfDestruct) {
            msgData["isSelfDestruct"] = true
        }

        lastErrorWasReadError = false
        _cloudError.value = null
        ref.setValue(msgData)
            .addOnSuccessListener {
                Log.d("CloudRepository", "RTDB message sent successfully to $targetPath/$messageKey")
                onResult(Result.success(Unit))
            }
            .addOnFailureListener { e ->
                Log.w("CloudRepository", "Error sending RTDB message to $targetPath", e)
                lastErrorWasReadError = false
                _cloudError.value = classifyDatabaseError(e.message)
                onResult(Result.failure(e))
            }
    }

    /**
     * Sends or updates a lightweight emoji reaction control entry in RTDB using a deterministic key
     * per (targetMessageId, senderUid), so toggling or changing a reaction overwrites in-place
     * and stays fully compatible with strict senderId == auth.uid security rules.
     */
    fun sendCloudReaction(
        targetMessageId: String,
        emoji: String,
        recipientId: String? = null,
        senderName: String = "",
        onResult: (Result<Unit>) -> Unit = {}
    ) {
        val currentUser = auth.currentUser
        if (currentUser == null || targetMessageId.isBlank()) {
            onResult(Result.failure(IllegalStateException("Google sign-in required")))
            return
        }
        val isPrivate = !recipientId.isNullOrBlank()
        val targetPath = if (isPrivate) PRIVATE_MESSAGES_PATH else MESSAGES_PATH
        val safeTarget = targetMessageId.trim().replace(Regex("[.#$\\[\\]/]"), "_")
        val safeSender = currentUser.uid.replace(Regex("[.#$\\[\\]/]"), "_")
        val reactionKey = "react_${safeTarget}_${safeSender}"

        val resolvedSenderName = senderName.ifBlank {
            currentUser.displayName?.takeIf { it.isNotBlank() } ?: "FiChat User"
        }
        val payload = hashMapOf<String, Any>(
            "senderId" to currentUser.uid,
            "senderName" to resolvedSenderName,
            "content" to "REACTION:${targetMessageId.trim()}|${emoji.trim()}",
            "timestamp" to System.currentTimeMillis(),
            "type" to MessageType.SYSTEM.name
        )
        if (!recipientId.isNullOrBlank()) {
            payload["recipientId"] = recipientId.trim()
        }

        database.getReference(targetPath).child(reactionKey)
            .setValue(payload)
            .addOnSuccessListener {
                onResult(Result.success(Unit))
            }
            .addOnFailureListener { e ->
                Log.w("CloudRepository", "Error sending cloud reaction", e)
                onResult(Result.failure(e))
            }
    }

    fun deleteCloudMessage(messageId: String, isPrivate: Boolean = false) {
        val myUid = auth.currentUser?.uid
        if (messageId.isBlank() || myUid.isNullOrBlank()) return
        if (isPrivate) {
            deletePrivateCloudMessage(messageId)
            return
        }
        val ref = database.getReference(MESSAGES_PATH).child(messageId)
        ref.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists()) return
                val sender = snapshot.child("senderId").getValue(String::class.java)
                if (sender != myUid) return
                ref.removeValue()
                    .addOnSuccessListener {
                        Log.d("CloudRepository", "Public cloud message deleted: $messageId")
                    }
                    .addOnFailureListener { e ->
                        Log.w("CloudRepository", "Error deleting public cloud message", e)
                        lastErrorWasReadError = false
                        _cloudError.value = classifyDatabaseError(e.message)
                    }
            }

            override fun onCancelled(error: DatabaseError) {
                Log.w("CloudRepository", "Skipped public message delete check: ${error.message}")
            }
        })
    }

    fun deletePrivateCloudMessage(messageId: String) {
        val myUid = auth.currentUser?.uid
        if (messageId.isBlank() || myUid.isNullOrBlank()) return
        val ref = database.getReference(PRIVATE_MESSAGES_PATH).child(messageId)
        ref.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                // Skip non-existent nodes (e.g. offline BLE-only messages) so RTDB security rules
                // never reject a removeValue() on an empty path with PERMISSION_DENIED
                if (!snapshot.exists()) return
                val sender = snapshot.child("senderId").getValue(String::class.java)
                val recipient = snapshot.child("recipientId").getValue(String::class.java)
                if (sender != myUid && recipient != myUid) return
                ref.removeValue()
                    .addOnSuccessListener {
                        Log.d("CloudRepository", "Private cloud message deleted: $messageId")
                    }
                    .addOnFailureListener { e ->
                        Log.w("CloudRepository", "Error deleting private cloud message: $messageId", e)
                        lastErrorWasReadError = false
                        _cloudError.value = classifyDatabaseError(e.message)
                    }
            }

            override fun onCancelled(error: DatabaseError) {
                Log.w("CloudRepository", "Skipped private message delete check: ${error.message}")
            }
        })
    }

    /**
     * Broadcasts a lightweight DELETE_MSG control entry to the remote peer's private cloud feed
     * so "Delete for Everyone" immediately removes the message from the peer's local Room DB
     * even if they are far away (not on Bluetooth) or currently offline.
     */
    fun sendPrivateCloudDeleteCommand(
        targetMessageId: String,
        recipientId: String,
        senderName: String = ""
    ) {
        val currentUser = auth.currentUser ?: return
        val cleanTarget = targetMessageId.trim()
        val cleanRecipient = recipientId.trim()
        if (cleanTarget.isBlank() || cleanRecipient.isBlank()) return

        val safeTarget = cleanTarget.replace(Regex("[.#$\\[\\]/]"), "_")
        val safeSender = currentUser.uid.replace(Regex("[.#$\\[\\]/]"), "_")
        val deleteKey = "del_${safeTarget}_${safeSender}"
        val resolvedName = senderName.ifBlank {
            currentUser.displayName?.takeIf { it.isNotBlank() } ?: "FiChat User"
        }
        val payload = hashMapOf<String, Any>(
            "senderId" to currentUser.uid,
            "senderName" to resolvedName,
            "recipientId" to cleanRecipient,
            "content" to "DELETE_MSG:$cleanTarget",
            "timestamp" to System.currentTimeMillis(),
            "type" to MessageType.SYSTEM.name
        )
        database.getReference(PRIVATE_MESSAGES_PATH).child(deleteKey)
            .setValue(payload)
            .addOnFailureListener { e ->
                Log.w("CloudRepository", "Error sending private cloud delete command: ${e.message}")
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
                    ref.updateChildren(updates)
                        .addOnSuccessListener {
                            Log.d("CloudRepository", "Private cloud conversation deleted between $myId and $partnerId")
                        }
                        .addOnFailureListener { e ->
                            Log.w("CloudRepository", "Error updating private cloud conversation delete", e)
                            lastErrorWasReadError = false
                            _cloudError.value = classifyDatabaseError(e.message)
                        }
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Log.w("CloudRepository", "Error deleting private cloud conversation: ${error.message}")
                lastErrorWasReadError = false
                _cloudError.value = classifyDatabaseError(error.message)
            }
        })
    }

    fun clearAllCloudMessages() {
        val myUid = auth.currentUser?.uid ?: return
        val ref = database.getReference(MESSAGES_PATH)
        ref.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val updates = hashMapOf<String, Any?>()
                snapshot.children.forEach { child ->
                    val sender = child.child("senderId").getValue(String::class.java) ?: ""
                    if (sender == myUid) {
                        child.key?.let { updates[it] = null }
                    }
                }
                if (updates.isNotEmpty()) {
                    ref.updateChildren(updates)
                        .addOnSuccessListener {
                            Log.d("CloudRepository", "Cleared ${updates.size} own public cloud messages")
                        }
                        .addOnFailureListener { e ->
                            Log.w("CloudRepository", "Error clearing own public cloud messages", e)
                        }
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Log.w("CloudRepository", "Error reading public messages for clear: ${error.message}")
            }
        })
    }

    fun updateUserPresence(
        userId: String,
        userName: String,
        photoUrl: String? = null,
        latitude: Double? = null,
        longitude: Double? = null,
        publicKey: String? = null,
        showOnMap: Boolean? = null,
        username: String? = null
    ) {
        if (isAccountDeletionInProgress) return
        val authUid = auth.currentUser?.uid ?: return
        val resolvedName = userName.ifBlank { auth.currentUser?.displayName ?: "FiChat User" }
        val userRef = database.getReference(USERS_PATH).child(authUid)

        val userData = hashMapOf<String, Any?>(
            "userId" to authUid,
            "userName" to resolvedName,
            "lastActive" to System.currentTimeMillis()
        )
        val resolvedPhotoUrl = photoUrl?.takeIf { it.isNotBlank() }
            ?: auth.currentUser?.photoUrl?.toString()?.takeIf { it.isNotBlank() }
        if (!resolvedPhotoUrl.isNullOrBlank()) {
            userData["photoUrl"] = resolvedPhotoUrl
        }
        val resolvedPublicKey = publicKey?.takeIf { it.isNotBlank() }
            ?: runCatching {
                com.visentastudio.fichat.data.security.CryptoManager().getMyPublicKeyBase64()
            }.getOrNull()?.takeIf { it.isNotBlank() }
        if (!resolvedPublicKey.isNullOrBlank()) {
            userData["publicKey"] = resolvedPublicKey
        }
        when (showOnMap) {
            false -> {
                userData["showOnMap"] = false
                userData["latitude"] = null
                userData["longitude"] = null
            }
            true -> {
                userData["showOnMap"] = true
                if (latitude != null && longitude != null && latitude != 0.0 && longitude != 0.0) {
                    userData["latitude"] = latitude
                    userData["longitude"] = longitude
                }
            }
            null -> {
                if (latitude != null && longitude != null && latitude != 0.0 && longitude != 0.0) {
                    userData["latitude"] = latitude
                    userData["longitude"] = longitude
                }
            }
        }

        userRef.updateChildren(userData).addOnSuccessListener {
            Log.d("CloudRepository", "Presence updated in RTDB for $resolvedName")
        }
        // Low-bandwidth & low-battery optimization: Automatically removes user node from active_users when disconnected
        userRef.onDisconnect().removeValue()

        // Best-effort upsert into persistent registered_users directory so offline accounts remain searchable
        val shortUid = com.visentastudio.fichat.domain.model.formatDisplayUid(authUid)
        val directoryData = hashMapOf<String, Any?>(
            "uid" to authUid,
            "userId" to authUid,
            "userName" to resolvedName,
            "shortUid" to shortUid,
            "lastActive" to System.currentTimeMillis(),
            "deleted" to null,
            "deletedAt" to null
        )
        val cleanCustomHandle = username?.trim()?.takeIf { it.isNotBlank() }?.let {
            if (it.startsWith("@")) it else "@$it"
        }
        if (!cleanCustomHandle.isNullOrBlank()) {
            directoryData["username"] = cleanCustomHandle
        }
        if (!resolvedPhotoUrl.isNullOrBlank()) {
            directoryData["photoUrl"] = resolvedPhotoUrl
        }
        if (!resolvedPublicKey.isNullOrBlank()) {
            directoryData["publicKey"] = resolvedPublicKey
        }
        database.getReference(REGISTERED_USERS_PATH).child(authUid)
            .updateChildren(directoryData)
            .addOnFailureListener { e ->
                Log.d("CloudRepository", "Optional registered_users upsert skipped: ${e.message}")
            }
    }

    fun updateRegisteredUserProfile(
        name: String,
        username: String,
        photoUrl: String? = null
    ) {
        if (isAccountDeletionInProgress) return
        val authUid = auth.currentUser?.uid ?: return
        val cleanName = name.trim().ifBlank { return }
        val normalizedUsername = username.trim().let { raw ->
            if (raw.isBlank()) "" else if (raw.startsWith("@")) raw else "@$raw"
        }
        val shortUid = com.visentastudio.fichat.domain.model.formatDisplayUid(authUid)
        val now = System.currentTimeMillis()
        val directoryUpdates = hashMapOf<String, Any?>(
            "uid" to authUid,
            "userId" to authUid,
            "userName" to cleanName,
            "shortUid" to shortUid,
            "lastActive" to now,
            "deleted" to null,
            "deletedAt" to null
        )
        if (normalizedUsername.isNotBlank()) {
            directoryUpdates["username"] = normalizedUsername
        }
        if (!photoUrl.isNullOrBlank()) {
            directoryUpdates["photoUrl"] = photoUrl
        } else if (photoUrl == "") {
            directoryUpdates["photoUrl"] = currentAuthPhotoUrl
        }
        database.getReference(REGISTERED_USERS_PATH).child(authUid)
            .updateChildren(directoryUpdates)
            .addOnFailureListener { e ->
                Log.d("CloudRepository", "registered_users profile sync skipped: ${e.message}")
            }
        val activeUpdates = hashMapOf<String, Any?>(
            "userName" to cleanName,
            "lastActive" to now
        )
        if (!photoUrl.isNullOrBlank()) {
            activeUpdates["photoUrl"] = photoUrl
        } else if (photoUrl == "") {
            activeUpdates["photoUrl"] = currentAuthPhotoUrl
        }
        database.getReference(USERS_PATH).child(authUid)
            .updateChildren(activeUpdates)
            .addOnFailureListener { e ->
                Log.d("CloudRepository", "active_users profile sync skipped: ${e.message}")
            }
    }

    suspend fun isUsernameAvailable(
        username: String,
        excludeUserIds: Set<String> = emptySet()
    ): Boolean {
        val currentUser = auth.currentUser ?: return true
        val normalizedTarget = username.trim().removePrefix("@").lowercase()
        if (normalizedTarget.isBlank()) return false

        val selfIds = buildSet {
            add(currentUser.uid.trim())
            val authShort = com.visentastudio.fichat.domain.model.formatDisplayUid(currentUser.uid)
            if (authShort != "FC-00000000") add(authShort)
            excludeUserIds.forEach { raw ->
                val clean = raw.trim()
                if (clean.isNotBlank()) {
                    add(clean)
                    val s = com.visentastudio.fichat.domain.model.formatDisplayUid(clean)
                    if (s != "FC-00000000") add(s)
                }
            }
        }

        return kotlinx.coroutines.withTimeoutOrNull(4500L) {
            kotlinx.coroutines.suspendCancellableCoroutine { cont ->
                database.getReference(REGISTERED_USERS_PATH)
                    .addListenerForSingleValueEvent(object : ValueEventListener {
                        override fun onDataChange(snapshot: DataSnapshot) {
                            var taken = false
                            for (child in snapshot.children) {
                                val deletedFlag = child.child("deleted").getValue(Boolean::class.java) == true
                                if (deletedFlag) continue

                                val key = child.key.orEmpty().trim()
                                val uid = child.child("uid").getValue(String::class.java).orEmpty().trim()
                                val userId = child.child("userId").getValue(String::class.java).orEmpty().trim()
                                val shortUid = child.child("shortUid").getValue(String::class.java).orEmpty().trim()

                                val belongsToSelf = key in selfIds ||
                                    (uid.isNotBlank() && uid in selfIds) ||
                                    (userId.isNotBlank() && userId in selfIds) ||
                                    (shortUid.isNotBlank() && shortUid in selfIds)
                                if (belongsToSelf) continue

                                val existingHandle = child.child("username").getValue(String::class.java)
                                    .orEmpty()
                                    .trim()
                                    .removePrefix("@")
                                    .lowercase()
                                if (existingHandle.isNotBlank() && existingHandle == normalizedTarget) {
                                    taken = true
                                    break
                                }
                            }
                            if (cont.isActive) cont.resume(!taken)
                        }

                        override fun onCancelled(error: DatabaseError) {
                            Log.w("CloudRepository", "Username availability query cancelled: ${error.message}")
                            if (cont.isActive) cont.resume(true)
                        }
                    })
            }
        } ?: true
    }

    suspend fun measureCloudPingMs(targetUserId: String? = null): Long? {
        val currentUser = auth.currentUser ?: return null
        val ref = if (!targetUserId.isNullOrBlank()) {
            database.getReference(USERS_PATH).child(targetUserId.trim()).child("lastActive")
        } else {
            database.getReference(USERS_PATH).child(currentUser.uid).child("lastActive")
        }
        val startMs = android.os.SystemClock.elapsedRealtime()
        return kotlinx.coroutines.withTimeoutOrNull(3500L) {
            kotlinx.coroutines.suspendCancellableCoroutine { cont ->
                ref.addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        val rtt = (android.os.SystemClock.elapsedRealtime() - startMs).coerceAtLeast(1L)
                        if (cont.isActive) cont.resume(rtt)
                    }

                    override fun onCancelled(error: DatabaseError) {
                        if (cont.isActive) cont.resume(null)
                    }
                })
            }
        }
    }

    fun setUserMapVisibility(
        showOnMap: Boolean,
        latitude: Double? = null,
        longitude: Double? = null
    ) {
        if (isAccountDeletionInProgress) return
        val authUid = auth.currentUser?.uid ?: return
        val userRef = database.getReference(USERS_PATH).child(authUid)
        val updates = hashMapOf<String, Any?>(
            "showOnMap" to showOnMap,
            "lastActive" to System.currentTimeMillis()
        )
        if (!showOnMap) {
            updates["latitude"] = null
            updates["longitude"] = null
        } else if (latitude != null && longitude != null && latitude != 0.0 && longitude != 0.0) {
            updates["latitude"] = latitude
            updates["longitude"] = longitude
        }
        userRef.updateChildren(updates)
            .addOnFailureListener { e ->
                Log.w("CloudRepository", "Failed updating map visibility in RTDB: ${e.message}")
            }
    }

    fun getCloudUsersFlow(): Flow<List<MeshDevice>> = callbackFlow {
        val activeUsersMap = mutableMapOf<String, MeshDevice>()
        val msgUsersMap = mutableMapOf<String, MeshDevice>()
        val registeredLiveUids = mutableSetOf<String>()
        val hiddenLocationUids = mutableSetOf<String>()
        val deletedFromNode = mutableSetOf<String>()
        val deletedFromDir = mutableSetOf<String>()
        var dirLoaded = false

        fun emitUsers() {
            val allDeleted = deletedFromNode + deletedFromDir
            val merged = mutableMapOf<String, MeshDevice>()
            msgUsersMap.forEach { (uid, dev) ->
                val allowFromMsg = uid !in allDeleted &&
                    (!dirLoaded || registeredLiveUids.isEmpty() || uid in registeredLiveUids || uid in activeUsersMap)
                if (allowFromMsg) {
                    val isHidden = uid in hiddenLocationUids
                    merged[uid] = if (isHidden) {
                        dev.copy(latitude = null, longitude = null, isLocationHidden = true)
                    } else {
                        dev
                    }
                }
            }
            activeUsersMap.forEach { (uid, activeDev) ->
                if (uid !in allDeleted) {
                    val fromMsg = merged[uid]
                    val isHidden = activeDev.isLocationHidden || (uid in hiddenLocationUids)
                    merged[uid] = activeDev.copy(
                        latitude = if (isHidden) null else (activeDev.latitude ?: fromMsg?.latitude),
                        longitude = if (isHidden) null else (activeDev.longitude ?: fromMsg?.longitude),
                        photoUrl = activeDev.photoUrl?.takeIf { it.isNotBlank() } ?: fromMsg?.photoUrl,
                        lastSeen = maxOf(activeDev.lastSeen, fromMsg?.lastSeen ?: 0L),
                        isLocationHidden = isHidden
                    )
                }
            }
            trySend(merged.values.toList())
        }

        var usersRef: com.google.firebase.database.DatabaseReference? = null
        var msgRef: com.google.firebase.database.Query? = null
        var deletedRef: com.google.firebase.database.DatabaseReference? = null
        var dirRef: com.google.firebase.database.DatabaseReference? = null

        var usersListener: ValueEventListener? = null
        var msgListener: ValueEventListener? = null
        var deletedListener: ValueEventListener? = null
        var dirListener: ValueEventListener? = null

        fun detachListeners() {
            usersListener?.let { l -> usersRef?.removeEventListener(l) }
            msgListener?.let { l -> msgRef?.removeEventListener(l) }
            deletedListener?.let { l -> deletedRef?.removeEventListener(l) }
            dirListener?.let { l -> dirRef?.removeEventListener(l) }
            usersListener = null
            msgListener = null
            deletedListener = null
            dirListener = null
            usersRef = null
            msgRef = null
            deletedRef = null
            dirRef = null
        }

        fun attachListeners() {
            if (usersListener != null || msgListener != null) return

            val activeUsersRef = database.getReference(USERS_PATH)
            val activeMsgRef = database.getReference(MESSAGES_PATH).limitToLast(50)
            val activeDeletedRef = database.getReference(DELETED_USERS_PATH)
            val activeDirRef = database.getReference(REGISTERED_USERS_PATH)
            usersRef = activeUsersRef
            msgRef = activeMsgRef
            deletedRef = activeDeletedRef
            dirRef = activeDirRef

            val delListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    deletedFromNode.clear()
                    snapshot.children.forEach { child ->
                        child.key?.trim()?.takeIf { it.isNotBlank() }?.let { deletedFromNode.add(it) }
                    }
                    emitUsers()
                }

                override fun onCancelled(error: DatabaseError) {}
            }

            val regListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    dirLoaded = true
                    registeredLiveUids.clear()
                    deletedFromDir.clear()
                    snapshot.children.forEach { child ->
                        val uid = (child.child("uid").getValue(String::class.java)
                            ?: child.child("userId").getValue(String::class.java)
                            ?: child.key.orEmpty()).trim()
                        if (uid.isBlank()) return@forEach
                        val isDeleted = child.child("deleted").getValue(Boolean::class.java) == true
                        if (isDeleted) {
                            deletedFromDir.add(uid)
                        } else {
                            registeredLiveUids.add(uid)
                        }
                    }
                    emitUsers()
                }

                override fun onCancelled(error: DatabaseError) {}
            }

            val activeUsersListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val currentTime = System.currentTimeMillis()
                    val activeCutoff = 15 * 60 * 1000L // 15 minutes
                    activeUsersMap.clear()
                    hiddenLocationUids.clear()
                    snapshot.children.forEach { child ->
                        val uid = child.child("userId").getValue(String::class.java)
                            ?: child.child("senderId").getValue(String::class.java)
                            ?: child.key ?: ""
                        val name = child.child("userName").getValue(String::class.java)
                            ?: child.child("senderName").getValue(String::class.java) ?: "Cloud User"
                        val lastActive = child.child("lastActive").getValue(Long::class.java)
                            ?: child.child("timestamp").getValue(Long::class.java) ?: System.currentTimeMillis()
                        val photoUrl = child.child("photoUrl").getValue(String::class.java)?.takeIf { it.isNotBlank() }
                            ?: child.child("senderPhotoUrl").getValue(String::class.java)?.takeIf { it.isNotBlank() }
                        val showOnMap = child.child("showOnMap").getValue(Boolean::class.java) ?: true
                        val rawLat = child.child("latitude").getValue(Double::class.java)
                        val rawLon = child.child("longitude").getValue(Double::class.java)

                        if (uid.isNotBlank() && (currentTime - lastActive <= activeCutoff)) {
                            if (!showOnMap) {
                                hiddenLocationUids.add(uid)
                            }
                            val resolvedLat = if (showOnMap && rawLat != null && rawLon != null && rawLat != 0.0 && rawLon != 0.0) rawLat else null
                            val resolvedLon = if (showOnMap && rawLat != null && rawLon != null && rawLat != 0.0 && rawLon != 0.0) rawLon else null

                            activeUsersMap[uid] = MeshDevice(
                                id = uid,
                                name = name,
                                rssi = -50,
                                distanceKm = 0.0,
                                latitude = resolvedLat,
                                longitude = resolvedLon,
                                isConnected = true,
                                lastSeen = lastActive,
                                isMesh = false,
                                isCloud = true,
                                photoUrl = photoUrl,
                                isLocationHidden = !showOnMap
                            )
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
                    msgUsersMap.clear()
                    snapshot.children.forEach { child ->
                        val senderId = child.child("senderId").getValue(String::class.java) ?: ""
                        val senderName = child.child("senderName").getValue(String::class.java) ?: "Cloud User"
                        val ts = child.child("timestamp").getValue(Long::class.java) ?: System.currentTimeMillis()
                        val photoUrl = child.child("senderPhotoUrl").getValue(String::class.java)?.takeIf { it.isNotBlank() }
                            ?: child.child("photoUrl").getValue(String::class.java)?.takeIf { it.isNotBlank() }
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
                            val existing = msgUsersMap[senderId]
                            if (existing == null) {
                                msgUsersMap[senderId] = MeshDevice(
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
                                    photoUrl = photoUrl,
                                    isLocationHidden = false
                                )
                            } else {
                                msgUsersMap[senderId] = existing.copy(
                                    latitude = lat ?: existing.latitude,
                                    longitude = lon ?: existing.longitude,
                                    lastSeen = maxOf(existing.lastSeen, ts),
                                    photoUrl = photoUrl ?: existing.photoUrl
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

            deletedListener = delListener
            dirListener = regListener
            usersListener = activeUsersListener
            msgListener = messagesUsersListener
            activeDeletedRef.addValueEventListener(delListener)
            activeDirRef.addValueEventListener(regListener)
            activeUsersRef.addValueEventListener(activeUsersListener)
            activeMsgRef.addValueEventListener(messagesUsersListener)
        }

        val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            if (firebaseAuth.currentUser != null) {
                attachListeners()
            } else {
                detachListeners()
                activeUsersMap.clear()
                msgUsersMap.clear()
                registeredLiveUids.clear()
                hiddenLocationUids.clear()
                deletedFromNode.clear()
                deletedFromDir.clear()
                dirLoaded = false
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
        var versionRef: com.google.firebase.database.DatabaseReference? = null

        fun detachListener() {
            listener?.let { l -> versionRef?.removeEventListener(l) }
            listener = null
            versionRef = null
        }

        fun attachListener() {
            if (listener != null) return
            val activeVersionRef = database.getReference("app_config").child("version")
            versionRef = activeVersionRef
            val valueListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (snapshot.exists()) {
                        val latestCode = snapshot.child("latestVersionCode").getValue(Long::class.java)?.toInt()
                            ?: snapshot.child("latestVersionCode").getValue(String::class.java)?.toIntOrNull()
                            ?: currentVersionCode
                        val latestName = snapshot.child("latestVersionName").getValue(String::class.java) ?: com.visentastudio.fichat.BuildConfig.VERSION_NAME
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
            activeVersionRef.addValueEventListener(valueListener)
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
    private fun privateChatKey(uidA: String, uidB: String): String {
        val pair = listOf(uidA.trim(), uidB.trim()).sorted()
        return "${pair[0]}__${pair[1]}".replace(Regex("[.#$\\[\\]/]"), "_")
    }

    fun setPublicTyping(isTyping: Boolean, userName: String) {
        val authUid = auth.currentUser?.uid ?: return
        val safeUid = authUid.replace(Regex("[.#$\\[\\]/]"), "_")
        val ref = database.getReference(TYPING_PUBLIC_PATH).child(safeUid)
        if (!isTyping) {
            ref.removeValue()
            return
        }
        val payload = hashMapOf<String, Any>(
            "userName" to userName.ifBlank { auth.currentUser?.displayName ?: "FiChat User" },
            "timestamp" to System.currentTimeMillis()
        )
        ref.setValue(payload)
        ref.onDisconnect().removeValue()
    }

    fun observePublicTyping(): Flow<List<String>> = callbackFlow {
        var ref: com.google.firebase.database.DatabaseReference? = null
        val scope = this
        var listener: ValueEventListener? = null
        var expiryJob: kotlinx.coroutines.Job? = null
        var latestEntries: List<Pair<String, Long>> = emptyList()

        fun emitActive() {
            val now = System.currentTimeMillis()
            val active = latestEntries.filter { now - it.second <= 6_500L }
            trySend(active.map { it.first })
            expiryJob?.cancel()
            val nextExpiryMs = active.minOfOrNull { 6_600L - (now - it.second) }
            if (nextExpiryMs != null && nextExpiryMs > 0L) {
                expiryJob = scope.launch {
                    kotlinx.coroutines.delay(nextExpiryMs)
                    emitActive()
                }
            }
        }

        fun detach() {
            expiryJob?.cancel()
            expiryJob = null
            listener?.let { l -> ref?.removeEventListener(l) }
            listener = null
            ref = null
            latestEntries = emptyList()
        }

        fun attach() {
            if (listener != null) return
            val activeRef = database.getReference(TYPING_PUBLIC_PATH)
            ref = activeRef
            val valueListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val myUid = auth.currentUser?.uid
                    val safeMyUid = myUid?.replace(Regex("[.#$\\[\\]/]"), "_")
                    latestEntries = snapshot.children.mapNotNull { child ->
                        val uid = child.key ?: return@mapNotNull null
                        if (uid == myUid || uid == safeMyUid) return@mapNotNull null
                        val ts = child.child("timestamp").getValue(Long::class.java) ?: 0L
                        val name = child.child("userName").getValue(String::class.java)?.takeIf { it.isNotBlank() }
                            ?: return@mapNotNull null
                        name to ts
                    }
                    emitActive()
                }

                override fun onCancelled(error: DatabaseError) {
                    latestEntries = emptyList()
                    trySend(emptyList())
                }
            }
            listener = valueListener
            activeRef.addValueEventListener(valueListener)
        }

        val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            if (firebaseAuth.currentUser != null) attach() else {
                detach()
                trySend(emptyList())
            }
        }
        auth.addAuthStateListener(authListener)

        awaitClose {
            auth.removeAuthStateListener(authListener)
            detach()
        }
    }

    fun setPrivateTyping(partnerId: String, isTyping: Boolean, userName: String) {
        val authUid = auth.currentUser?.uid ?: return
        if (partnerId.isBlank()) return
        val key = privateChatKey(authUid, partnerId)
        val safeUid = authUid.replace(Regex("[.#$\\[\\]/]"), "_")
        val ref = database.getReference(TYPING_PRIVATE_PATH).child(key).child(safeUid)
        if (!isTyping) {
            ref.removeValue()
            return
        }
        val payload = hashMapOf<String, Any>(
            "userName" to userName.ifBlank { auth.currentUser?.displayName ?: "FiChat User" },
            "timestamp" to System.currentTimeMillis()
        )
        ref.setValue(payload)
        ref.onDisconnect().removeValue()
    }

    fun observePrivateTyping(partnerId: String): Flow<Boolean> = callbackFlow {
        if (partnerId.isBlank()) {
            trySend(false)
            awaitClose { }
            return@callbackFlow
        }
        val scope = this
        var ref: com.google.firebase.database.DatabaseReference? = null
        var listener: ValueEventListener? = null
        var expiryJob: kotlinx.coroutines.Job? = null
        var latestOtherTimestamps: List<Long> = emptyList()

        fun emitActive() {
            val now = System.currentTimeMillis()
            val active = latestOtherTimestamps.filter { now - it <= 6_500L }
            trySend(active.isNotEmpty())
            expiryJob?.cancel()
            val nextExpiryMs = active.minOfOrNull { 6_600L - (now - it) }
            if (nextExpiryMs != null && nextExpiryMs > 0L) {
                expiryJob = scope.launch {
                    kotlinx.coroutines.delay(nextExpiryMs)
                    emitActive()
                }
            }
        }

        fun detach() {
            expiryJob?.cancel()
            expiryJob = null
            listener?.let { l -> ref?.removeEventListener(l) }
            listener = null
            ref = null
            latestOtherTimestamps = emptyList()
        }

        fun attach(authUid: String) {
            detach()
            val key = privateChatKey(authUid, partnerId)
            val safeMyUid = authUid.replace(Regex("[.#$\\[\\]/]"), "_")
            val targetRef = database.getReference(TYPING_PRIVATE_PATH).child(key)
            val valueListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    latestOtherTimestamps = snapshot.children.mapNotNull { child ->
                        val uid = child.key ?: return@mapNotNull null
                        if (uid == authUid || uid == safeMyUid) return@mapNotNull null
                        child.child("timestamp").getValue(Long::class.java) ?: 0L
                    }
                    emitActive()
                }

                override fun onCancelled(error: DatabaseError) {
                    latestOtherTimestamps = emptyList()
                    trySend(false)
                }
            }
            ref = targetRef
            listener = valueListener
            targetRef.addValueEventListener(valueListener)
        }

        val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val uid = firebaseAuth.currentUser?.uid
            if (uid != null) attach(uid) else {
                detach()
                trySend(false)
            }
        }
        auth.addAuthStateListener(authListener)

        awaitClose {
            auth.removeAuthStateListener(authListener)
            detach()
        }
    }

    fun observeAllPrivateTyping(): Flow<Map<String, String>> = callbackFlow {
        var rootRef: com.google.firebase.database.DatabaseReference? = null
        val scope = this
        var listener: ValueEventListener? = null
        var expiryJob: kotlinx.coroutines.Job? = null
        var latestByPartner: Map<String, Pair<String, Long>> = emptyMap()

        fun emitActive() {
            val now = System.currentTimeMillis()
            val active = latestByPartner.filter { (_, pair) -> now - pair.second <= 6_500L }
            trySend(active.mapValues { it.value.first })
            expiryJob?.cancel()
            val nextExpiryMs = active.values.minOfOrNull { 6_600L - (now - it.second) }
            if (nextExpiryMs != null && nextExpiryMs > 0L) {
                expiryJob = scope.launch {
                    kotlinx.coroutines.delay(nextExpiryMs)
                    emitActive()
                }
            }
        }

        fun detach() {
            expiryJob?.cancel()
            expiryJob = null
            listener?.let { l -> rootRef?.removeEventListener(l) }
            listener = null
            rootRef = null
            latestByPartner = emptyMap()
        }

        fun attach(authUid: String) {
            if (listener != null) return
            val activeRootRef = database.getReference(TYPING_PRIVATE_PATH)
            rootRef = activeRootRef
            val safeMyUid = authUid.replace(Regex("[.#$\\[\\]/]"), "_")
            val valueListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val map = mutableMapOf<String, Pair<String, Long>>()
                    snapshot.children.forEach { roomSnap ->
                        val roomKey = roomSnap.key ?: return@forEach
                        if (!roomKey.contains("__")) return@forEach
                        val parts = roomKey.split("__")
                        if (parts.size != 2) return@forEach
                        val partnerSafeId = when {
                            parts[0] == safeMyUid -> parts[1]
                            parts[1] == safeMyUid -> parts[0]
                            else -> return@forEach
                        }
                        roomSnap.children.forEach { child ->
                            val uid = child.key ?: return@forEach
                            if (uid != authUid && uid != safeMyUid) {
                                val ts = child.child("timestamp").getValue(Long::class.java) ?: 0L
                                val name = child.child("userName").getValue(String::class.java)?.takeIf { it.isNotBlank() } ?: "User"
                                val prev = map[partnerSafeId]
                                if (prev == null || ts > prev.second) {
                                    map[partnerSafeId] = name to ts
                                }
                            }
                        }
                    }
                    latestByPartner = map
                    emitActive()
                }

                override fun onCancelled(error: DatabaseError) {
                    latestByPartner = emptyMap()
                    trySend(emptyMap())
                }
            }
            listener = valueListener
            activeRootRef.addValueEventListener(valueListener)
        }

        val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val uid = firebaseAuth.currentUser?.uid
            if (uid != null) attach(uid) else {
                detach()
                trySend(emptyMap())
            }
        }
        auth.addAuthStateListener(authListener)

        awaitClose {
            auth.removeAuthStateListener(authListener)
            detach()
        }
    }

    fun sendCloudFriendRequest(
        targetUserId: String,
        senderName: String,
        senderPhotoUrl: String? = null,
        senderPublicKey: String? = null
    ) {
        val myUid = auth.currentUser?.uid ?: return
        val safeTarget = targetUserId.trim().replace(Regex("[.#$\\[\\]/]"), "_")
        if (safeTarget.isBlank() || safeTarget == myUid) return

        val payload = hashMapOf<String, Any>(
            "senderId" to myUid,
            "senderName" to senderName.ifBlank { auth.currentUser?.displayName ?: "FiChat User" },
            "timestamp" to System.currentTimeMillis(),
            "status" to "pending"
        )
        val resolvedPhotoUrl = senderPhotoUrl?.takeIf { it.isNotBlank() }
            ?: auth.currentUser?.photoUrl?.toString()?.takeIf { it.isNotBlank() }
        if (!resolvedPhotoUrl.isNullOrBlank()) {
            payload["senderPhotoUrl"] = resolvedPhotoUrl
        }
        if (!senderPublicKey.isNullOrBlank()) {
            payload["senderPublicKey"] = senderPublicKey
        }
        database.getReference(FRIEND_REQUESTS_PATH)
            .child(safeTarget)
            .child(myUid)
            .setValue(payload)
            .addOnFailureListener { e ->
                Log.w("CloudRepository", "Error sending cloud friend request", e)
            }
    }

    fun respondCloudFriendRequest(
        senderUserId: String,
        accepted: Boolean,
        myName: String,
        myPhotoUrl: String? = null,
        myPublicKey: String? = null
    ) {
        val myUid = auth.currentUser?.uid ?: return
        val safeSender = senderUserId.trim().replace(Regex("[.#$\\[\\]/]"), "_")
        if (safeSender.isBlank()) return

        // Remove the incoming request node under myUid
        database.getReference(FRIEND_REQUESTS_PATH)
            .child(myUid)
            .child(safeSender)
            .removeValue()

        // Notify the sender if accepted or declined
        val payload = hashMapOf<String, Any>(
            "senderId" to myUid,
            "senderName" to myName.ifBlank { auth.currentUser?.displayName ?: "FiChat User" },
            "timestamp" to System.currentTimeMillis(),
            "status" to if (accepted) "accepted" else "declined"
        )
        val resolvedMyPhotoUrl = myPhotoUrl?.takeIf { it.isNotBlank() }
            ?: auth.currentUser?.photoUrl?.toString()?.takeIf { it.isNotBlank() }
        if (!resolvedMyPhotoUrl.isNullOrBlank()) {
            payload["senderPhotoUrl"] = resolvedMyPhotoUrl
        }
        if (accepted && !myPublicKey.isNullOrBlank()) {
            payload["senderPublicKey"] = myPublicKey
        }
        database.getReference(FRIEND_REQUESTS_PATH)
            .child(safeSender)
            .child(myUid)
            .setValue(payload)
            .addOnFailureListener { e ->
                Log.w("CloudRepository", "Error responding to cloud friend request", e)
            }
    }

    fun observeIncomingCloudFriendRequests(): Flow<List<CloudFriendRequest>> = callbackFlow {
        var ref: com.google.firebase.database.DatabaseReference? = null
        var listener: ValueEventListener? = null

        fun detach() {
            val r = ref
            val l = listener
            if (r != null && l != null) {
                r.removeEventListener(l)
            }
            listener = null
            ref = null
        }

        fun attach(uid: String) {
            detach()
            val targetRef = database.getReference(FRIEND_REQUESTS_PATH).child(uid)
            val valueListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val requests = snapshot.children.mapNotNull { child ->
                        val senderId = child.child("senderId").getValue(String::class.java) ?: child.key ?: return@mapNotNull null
                        val senderName = child.child("senderName").getValue(String::class.java) ?: "FiChat User"
                        val senderPhotoUrl = child.child("senderPhotoUrl").getValue(String::class.java)?.takeIf { it.isNotBlank() }
                            ?: child.child("photoUrl").getValue(String::class.java)?.takeIf { it.isNotBlank() }
                        val senderPublicKey = child.child("senderPublicKey").getValue(String::class.java)
                        val timestamp = child.child("timestamp").getValue(Long::class.java) ?: System.currentTimeMillis()
                        val status = child.child("status").getValue(String::class.java) ?: "pending"
                        CloudFriendRequest(
                            senderId = senderId,
                            senderName = senderName,
                            senderPhotoUrl = senderPhotoUrl,
                            senderPublicKey = senderPublicKey,
                            timestamp = timestamp,
                            status = status
                        )
                    }
                    trySend(requests)
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.w("CloudRepository", "Friend request listener cancelled: ${error.message}")
                    trySend(emptyList())
                }
            }
            ref = targetRef
            listener = valueListener
            targetRef.addValueEventListener(valueListener)
        }

        val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val uid = firebaseAuth.currentUser?.uid
            if (uid != null) attach(uid) else {
                detach()
                trySend(emptyList())
            }
        }
        auth.addAuthStateListener(authListener)

        awaitClose {
            auth.removeAuthStateListener(authListener)
            detach()
        }
    }
    fun markPrivateRead(partnerId: String, timestamp: Long = System.currentTimeMillis()) {
        val myUid = auth.currentUser?.uid ?: return
        if (partnerId.isBlank()) return
        val key = privateChatKey(myUid, partnerId)
        val safeMyUid = myUid.replace(Regex("[.#$\\[\\]/]"), "_")
        val resolvedTs = maxOf(timestamp, System.currentTimeMillis())
        val prevSent = lastSentPrivateRead[key] ?: 0L
        if (resolvedTs <= prevSent) return
        lastSentPrivateRead[key] = resolvedTs
        database.getReference(READ_RECEIPTS_PATH)
            .child(key)
            .child(safeMyUid)
            .setValue(resolvedTs)
            .addOnFailureListener { e ->
                Log.w("CloudRepository", "Error writing private read receipt: ${e.message}")
                if (lastSentPrivateRead[key] == resolvedTs) {
                    lastSentPrivateRead[key] = prevSent
                }
            }
    }

    fun observePrivateReadTimestamp(partnerId: String): Flow<Long> = callbackFlow {
        if (partnerId.isBlank()) {
            trySend(0L)
            awaitClose { }
            return@callbackFlow
        }

        var ref: com.google.firebase.database.DatabaseReference? = null
        var listener: ValueEventListener? = null

        fun detach() {
            listener?.let { l -> ref?.removeEventListener(l) }
            listener = null
            ref = null
        }

        fun attach(myUid: String) {
            detach()
            val key = privateChatKey(myUid, partnerId)
            val safeMyUid = myUid.replace(Regex("[.#$\\[\\]/]"), "_")
            val targetRef = database.getReference(READ_RECEIPTS_PATH).child(key)
            val valueListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    var maxOtherTs = 0L
                    snapshot.children.forEach { child ->
                        if (child.key != myUid && child.key != safeMyUid) {
                            val ts = child.getValue(Long::class.java) ?: 0L
                            if (ts > maxOtherTs) maxOtherTs = ts
                        }
                    }
                    trySend(maxOtherTs)
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.w("CloudRepository", "Private read receipt listener cancelled: ${error.message}")
                    trySend(0L)
                }
            }
            ref = targetRef
            listener = valueListener
            targetRef.addValueEventListener(valueListener)
        }

        val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val uid = firebaseAuth.currentUser?.uid
            if (uid != null) attach(uid) else {
                detach()
                trySend(0L)
            }
        }
        auth.addAuthStateListener(authListener)

        awaitClose {
            auth.removeAuthStateListener(authListener)
            detach()
        }
    }

    fun observeAllPrivateReadTimestamps(): Flow<Map<String, Long>> = callbackFlow {
        var rootRef: com.google.firebase.database.DatabaseReference? = null
        var listener: ValueEventListener? = null

        fun detach() {
            listener?.let { l -> rootRef?.removeEventListener(l) }
            listener = null
            rootRef = null
        }

        fun attach(myUid: String) {
            if (listener != null) return
            val activeRootRef = database.getReference(READ_RECEIPTS_PATH)
            rootRef = activeRootRef
            val safeMyUid = myUid.replace(Regex("[.#$\\[\\]/]"), "_")
            val valueListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val result = mutableMapOf<String, Long>()
                    snapshot.children.forEach { roomSnap ->
                        val roomKey = roomSnap.key ?: return@forEach
                        if (roomKey == PUBLIC_READ_RECEIPTS_KEY || !roomKey.contains("__")) return@forEach
                        val parts = roomKey.split("__")
                        if (parts.size != 2) return@forEach
                        val partnerSafeId = when {
                            parts[0] == safeMyUid -> parts[1]
                            parts[1] == safeMyUid -> parts[0]
                            else -> return@forEach
                        }
                        var partnerMaxTs = 0L
                        roomSnap.children.forEach { child ->
                            if (child.key != myUid && child.key != safeMyUid) {
                                val ts = child.getValue(Long::class.java) ?: 0L
                                if (ts > partnerMaxTs) partnerMaxTs = ts
                            }
                        }
                        if (partnerMaxTs > 0L) {
                            result[partnerSafeId] = partnerMaxTs
                        }
                    }
                    trySend(result)
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.w("CloudRepository", "All private read receipts listener cancelled: ${error.message}")
                    trySend(emptyMap())
                }
            }
            listener = valueListener
            activeRootRef.addValueEventListener(valueListener)
        }

        val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val uid = firebaseAuth.currentUser?.uid
            if (uid != null) attach(uid) else {
                detach()
                trySend(emptyMap())
            }
        }
        auth.addAuthStateListener(authListener)

        awaitClose {
            auth.removeAuthStateListener(authListener)
            detach()
        }
    }

    fun markPublicRead(timestamp: Long = System.currentTimeMillis()) {
        val myUid = auth.currentUser?.uid ?: return
        val safeMyUid = myUid.replace(Regex("[.#$\\[\\]/]"), "_")
        val resolvedTs = maxOf(timestamp, System.currentTimeMillis())
        val prevSent = lastSentPublicRead
        if (resolvedTs <= prevSent) return
        lastSentPublicRead = resolvedTs
        database.getReference(READ_RECEIPTS_PATH)
            .child(PUBLIC_READ_RECEIPTS_KEY)
            .child(safeMyUid)
            .setValue(resolvedTs)
            .addOnFailureListener { e ->
                Log.w("CloudRepository", "Error writing public read receipt: ${e.message}")
                if (lastSentPublicRead == resolvedTs) {
                    lastSentPublicRead = prevSent
                }
            }
    }

    fun observePublicReadTimestamps(): Flow<Map<String, Long>> = callbackFlow {
        var ref: com.google.firebase.database.DatabaseReference? = null
        var listener: ValueEventListener? = null

        fun detach() {
            listener?.let { l -> ref?.removeEventListener(l) }
            listener = null
            ref = null
        }

        fun attach(myUid: String) {
            if (listener != null) return
            val activeRef = database.getReference(READ_RECEIPTS_PATH).child(PUBLIC_READ_RECEIPTS_KEY)
            ref = activeRef
            val safeMyUid = myUid.replace(Regex("[.#$\\[\\]/]"), "_")
            val valueListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val map = mutableMapOf<String, Long>()
                    snapshot.children.forEach { child ->
                        val uid = child.key ?: return@forEach
                        if (uid != myUid && uid != safeMyUid) {
                            val ts = child.getValue(Long::class.java) ?: 0L
                            if (ts > 0L) map[uid] = ts
                        }
                    }
                    trySend(map)
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.w("CloudRepository", "Public read receipts listener cancelled: ${error.message}")
                    trySend(emptyMap())
                }
            }
            listener = valueListener
            activeRef.addValueEventListener(valueListener)
        }

        val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val uid = firebaseAuth.currentUser?.uid
            if (uid != null) attach(uid) else {
                detach()
                trySend(emptyMap())
            }
        }
        auth.addAuthStateListener(authListener)

        awaitClose {
            auth.removeAuthStateListener(authListener)
            detach()
        }
    }

    fun getCloudUserPhotosFlow(): Flow<Map<String, String>> = callbackFlow {
        val photosByKey = mutableMapOf<String, String>()
        val ignoredNames = setOf("user", "fichat user", "cloud user", "google user", "unknown")

        fun record(uid: String, name: String, rawPhoto: String?) {
            val cleanPhoto = rawPhoto?.trim()?.takeIf { it.isNotBlank() } ?: return
            val cleanUid = uid.trim()
            if (cleanUid.isNotBlank()) {
                photosByKey[cleanUid] = cleanPhoto
                val shortUid = com.visentastudio.fichat.domain.model.formatDisplayUid(cleanUid)
                if (shortUid.isNotBlank() && shortUid != "00000000") {
                    photosByKey[shortUid] = cleanPhoto
                }
            }
            val cleanName = name.trim().lowercase()
            if (cleanName.length >= 3 && cleanName !in ignoredNames && !cleanName.startsWith("user_") && !cleanName.startsWith("user ")) {
                photosByKey["name:$cleanName"] = cleanPhoto
            }
        }

        fun emitPhotos() {
            val me = auth.currentUser
            if (me != null) {
                record(me.uid, me.displayName.orEmpty(), me.photoUrl?.toString())
            }
            trySend(photosByKey.toMap())
        }

        var usersRef: com.google.firebase.database.DatabaseReference? = null
        var pubMsgRef: com.google.firebase.database.Query? = null
        var privMsgRef: com.google.firebase.database.Query? = null

        var usersListener: ValueEventListener? = null
        var pubListener: ValueEventListener? = null
        var privListener: ValueEventListener? = null

        fun detach() {
            usersListener?.let { l -> usersRef?.removeEventListener(l) }
            pubListener?.let { l -> pubMsgRef?.removeEventListener(l) }
            privListener?.let { l -> privMsgRef?.removeEventListener(l) }
            usersListener = null
            pubListener = null
            privListener = null
            usersRef = null
            pubMsgRef = null
            privMsgRef = null
        }

        fun attach() {
            if (usersListener != null) return
            val activeUsersRef = database.getReference(USERS_PATH)
            val activePubMsgRef = database.getReference(MESSAGES_PATH).limitToLast(100)
            val activePrivMsgRef = database.getReference(PRIVATE_MESSAGES_PATH).limitToLast(100)
            usersRef = activeUsersRef
            pubMsgRef = activePubMsgRef
            privMsgRef = activePrivMsgRef
            val ul = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    snapshot.children.forEach { child ->
                        val uid = child.child("userId").getValue(String::class.java)
                            ?: child.child("senderId").getValue(String::class.java)
                            ?: child.key.orEmpty()
                        val name = child.child("userName").getValue(String::class.java)
                            ?: child.child("senderName").getValue(String::class.java).orEmpty()
                        val photo = child.child("photoUrl").getValue(String::class.java)?.takeIf { it.isNotBlank() }
                            ?: child.child("senderPhotoUrl").getValue(String::class.java)?.takeIf { it.isNotBlank() }
                        record(uid, name, photo)
                    }
                    emitPhotos()
                }

                override fun onCancelled(error: DatabaseError) {}
            }
            val ml = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    snapshot.children.forEach { child ->
                        val uid = child.child("senderId").getValue(String::class.java).orEmpty()
                        val name = child.child("senderName").getValue(String::class.java).orEmpty()
                        val photo = child.child("senderPhotoUrl").getValue(String::class.java)?.takeIf { it.isNotBlank() }
                            ?: child.child("photoUrl").getValue(String::class.java)?.takeIf { it.isNotBlank() }
                        record(uid, name, photo)
                    }
                    emitPhotos()
                }

                override fun onCancelled(error: DatabaseError) {}
            }
            val pml = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    snapshot.children.forEach { child ->
                        val uid = child.child("senderId").getValue(String::class.java).orEmpty()
                        val name = child.child("senderName").getValue(String::class.java).orEmpty()
                        val photo = child.child("senderPhotoUrl").getValue(String::class.java)?.takeIf { it.isNotBlank() }
                            ?: child.child("photoUrl").getValue(String::class.java)?.takeIf { it.isNotBlank() }
                        record(uid, name, photo)
                    }
                    emitPhotos()
                }

                override fun onCancelled(error: DatabaseError) {}
            }
            usersListener = ul
            pubListener = ml
            privListener = pml
            activeUsersRef.addValueEventListener(ul)
            activePubMsgRef.addValueEventListener(ml)
            activePrivMsgRef.addValueEventListener(pml)
        }

        val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            if (firebaseAuth.currentUser != null) {
                attach()
            } else {
                detach()
                photosByKey.clear()
                trySend(emptyMap())
            }
        }
        auth.addAuthStateListener(authListener)

        awaitClose {
            auth.removeAuthStateListener(authListener)
            detach()
        }
    }

    /**
     * Streams all discoverable registered Google accounts from RTDB (combining persistent
     * registered_users directory, active_users, public/private messages, and friend requests)
     * so users can find and start private chats with accounts even when currently offline.
     */
    fun getRegisteredUsersFlow(): Flow<List<com.visentastudio.fichat.domain.model.RegisteredUser>> = callbackFlow {
        data class UserSourceEntry(
            val uid: String,
            val name: String,
            val username: String? = null,
            val photo: String? = null,
            val publicKey: String? = null,
            val timestamp: Long = 0L
        )

        val dirEntries = mutableMapOf<String, UserSourceEntry>()
        val activeEntries = mutableMapOf<String, UserSourceEntry>()
        val pubEntries = mutableMapOf<String, UserSourceEntry>()
        val privEntries = mutableMapOf<String, UserSourceEntry>()
        val frEntries = mutableMapOf<String, UserSourceEntry>()
        val onlineMap = mutableMapOf<String, Long>()
        val deletedFromNode = mutableSetOf<String>()
        val deletedFromDir = mutableSetOf<String>()
        var dirLoaded = false
        val genericNames = setOf("user", "fichat user", "cloud user", "google user", "unknown")

        fun isBetterName(candidate: String, existing: String): Boolean {
            val cClean = candidate.trim()
            if (cClean.isBlank()) return false
            val cLower = cClean.lowercase()
            val cGeneric = cLower in genericNames || cLower.startsWith("user_") || cLower.startsWith("user ")
            val eClean = existing.trim()
            if (eClean.isBlank()) return true
            val eLower = eClean.lowercase()
            val eGeneric = eLower in genericNames || eLower.startsWith("user_") || eLower.startsWith("user ")
            return eGeneric && !cGeneric
        }

        fun mergeInto(
            target: MutableMap<String, com.visentastudio.fichat.domain.model.RegisteredUser>,
            entry: UserSourceEntry,
            myUid: String?,
            allDeleted: Set<String>
        ) {
            val uid = entry.uid.trim()
            if (uid.isBlank() || uid == myUid || uid in allDeleted) return
            val existing = target[uid]
            val incomingName = entry.name.trim()
            val resolvedName = when {
                existing == null -> incomingName.ifBlank { "FiChat User" }
                isBetterName(incomingName, existing.name) -> incomingName
                incomingName.isNotBlank() && entry.timestamp >= existing.lastActive && incomingName.lowercase() !in genericNames -> incomingName
                else -> existing.name
            }
            val cleanHandle = entry.username?.trim()?.takeIf { it.isNotBlank() }?.let {
                if (it.startsWith("@")) it else "@$it"
            } ?: existing?.username?.takeIf { it.isNotBlank() && !it.startsWith("@user_") }
                ?: com.visentastudio.fichat.domain.model.buildUserHandle(resolvedName, uid)
            val shortUid = com.visentastudio.fichat.domain.model.formatDisplayUid(uid)
            val photoUrl = entry.photo?.trim()?.takeIf { it.isNotBlank() } ?: existing?.photoUrl
            val publicKey = entry.publicKey?.trim()?.takeIf { it.isNotBlank() } ?: existing?.publicKey
            val lastActive = maxOf(existing?.lastActive ?: 0L, entry.timestamp)

            target[uid] = com.visentastudio.fichat.domain.model.RegisteredUser(
                uid = uid,
                name = resolvedName,
                username = cleanHandle,
                shortUid = shortUid,
                photoUrl = photoUrl,
                publicKey = publicKey,
                lastActive = lastActive,
                isOnline = false
            )
        }

        fun emitDirectory() {
            val myUid = auth.currentUser?.uid
            val allDeleted = deletedFromNode + deletedFromDir
            val merged = mutableMapOf<String, com.visentastudio.fichat.domain.model.RegisteredUser>()
            val hasAuthoritativeDir = dirLoaded && (dirEntries.isNotEmpty() || deletedFromDir.isNotEmpty())
            if (!hasAuthoritativeDir) {
                pubEntries.values.forEach { mergeInto(merged, it, myUid, allDeleted) }
                privEntries.values.forEach { mergeInto(merged, it, myUid, allDeleted) }
                frEntries.values.forEach { mergeInto(merged, it, myUid, allDeleted) }
            }
            dirEntries.values.forEach { mergeInto(merged, it, myUid, allDeleted) }
            activeEntries.values.forEach { mergeInto(merged, it, myUid, allDeleted) }
            if (hasAuthoritativeDir) {
                // Only enrich existing live accounts from messages/requests; never resurrect deleted accounts
                pubEntries.values.forEach { if (it.uid in merged) mergeInto(merged, it, myUid, allDeleted) }
                privEntries.values.forEach { if (it.uid in merged) mergeInto(merged, it, myUid, allDeleted) }
                frEntries.values.forEach { if (it.uid in merged) mergeInto(merged, it, myUid, allDeleted) }
            }

            val onlineCutoff = System.currentTimeMillis() - (5 * 60 * 1000L)
            val enriched = merged.values.map { user ->
                val activeTs = onlineMap[user.uid] ?: 0L
                user.copy(
                    isOnline = activeTs >= onlineCutoff,
                    lastActive = maxOf(user.lastActive, activeTs)
                )
            }.sortedWith(
                compareByDescending<com.visentastudio.fichat.domain.model.RegisteredUser> { it.isOnline }
                    .thenByDescending { it.lastActive }
                    .thenBy { it.name.lowercase() }
            )
            trySend(enriched)
        }

        var dirRef: com.google.firebase.database.DatabaseReference? = null
        var activeRef: com.google.firebase.database.DatabaseReference? = null
        var pubRef: com.google.firebase.database.Query? = null
        var privRef: com.google.firebase.database.Query? = null
        var deletedRef: com.google.firebase.database.DatabaseReference? = null
        var frRef: com.google.firebase.database.DatabaseReference? = null

        var dirListener: ValueEventListener? = null
        var activeListener: ValueEventListener? = null
        var pubListener: ValueEventListener? = null
        var privListener: ValueEventListener? = null
        var frListener: ValueEventListener? = null
        var deletedListener: ValueEventListener? = null

        fun detachAll() {
            dirListener?.let { l -> dirRef?.removeEventListener(l) }
            activeListener?.let { l -> activeRef?.removeEventListener(l) }
            pubListener?.let { l -> pubRef?.removeEventListener(l) }
            privListener?.let { l -> privRef?.removeEventListener(l) }
            frListener?.let { l -> frRef?.removeEventListener(l) }
            deletedListener?.let { l -> deletedRef?.removeEventListener(l) }
            dirListener = null
            activeListener = null
            pubListener = null
            privListener = null
            frListener = null
            deletedListener = null
            dirRef = null
            activeRef = null
            pubRef = null
            privRef = null
            deletedRef = null
            frRef = null
        }

        fun attachAll(myUid: String) {
            if (activeListener != null) return
            val targetDirRef = database.getReference(REGISTERED_USERS_PATH)
            val targetActiveRef = database.getReference(USERS_PATH)
            val targetPubRef = database.getReference(MESSAGES_PATH).limitToLast(150)
            val targetPrivRef = database.getReference(PRIVATE_MESSAGES_PATH).limitToLast(100)
            val targetDeletedRef = database.getReference(DELETED_USERS_PATH)
            dirRef = targetDirRef
            activeRef = targetActiveRef
            pubRef = targetPubRef
            privRef = targetPrivRef
            deletedRef = targetDeletedRef

            val dell = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    deletedFromNode.clear()
                    snapshot.children.forEach { child ->
                        child.key?.trim()?.takeIf { it.isNotBlank() }?.let { deletedFromNode.add(it) }
                    }
                    emitDirectory()
                }

                override fun onCancelled(error: DatabaseError) {}
            }

            val dl = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    dirLoaded = true
                    dirEntries.clear()
                    deletedFromDir.clear()
                    snapshot.children.forEach { child ->
                        val uid = (child.child("uid").getValue(String::class.java)
                            ?: child.child("userId").getValue(String::class.java)
                            ?: child.key.orEmpty()).trim()
                        if (uid.isBlank()) return@forEach
                        if (child.child("deleted").getValue(Boolean::class.java) == true) {
                            deletedFromDir.add(uid)
                            return@forEach
                        }
                        val name = child.child("userName").getValue(String::class.java)
                            ?: child.child("name").getValue(String::class.java).orEmpty()
                        val username = child.child("username").getValue(String::class.java)
                        val photo = child.child("photoUrl").getValue(String::class.java)
                        val pubKey = child.child("publicKey").getValue(String::class.java)
                        val ts = child.child("lastActive").getValue(Long::class.java) ?: 0L
                        dirEntries[uid] = UserSourceEntry(uid, name, username, photo, pubKey, ts)
                    }
                    emitDirectory()
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.d("CloudRepository", "registered_users listener cancelled: ${error.message}")
                }
            }

            val al = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    activeEntries.clear()
                    onlineMap.clear()
                    snapshot.children.forEach { child ->
                        val uid = (child.child("userId").getValue(String::class.java)
                            ?: child.child("senderId").getValue(String::class.java)
                            ?: child.key.orEmpty()).trim()
                        if (uid.isBlank()) return@forEach
                        val name = child.child("userName").getValue(String::class.java)
                            ?: child.child("senderName").getValue(String::class.java).orEmpty()
                        val photo = child.child("photoUrl").getValue(String::class.java)
                            ?: child.child("senderPhotoUrl").getValue(String::class.java)
                        val pubKey = child.child("publicKey").getValue(String::class.java)
                        val ts = child.child("lastActive").getValue(Long::class.java)
                            ?: child.child("timestamp").getValue(Long::class.java) ?: 0L
                        if (ts > 0L) onlineMap[uid] = ts
                        activeEntries[uid] = UserSourceEntry(uid, name, null, photo, pubKey, ts)
                    }
                    emitDirectory()
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.d("CloudRepository", "active_users directory listener cancelled: ${error.message}")
                }
            }

            val ml = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    pubEntries.clear()
                    snapshot.children.forEach { child ->
                        val uid = child.child("senderId").getValue(String::class.java).orEmpty().trim()
                        if (uid.isBlank()) return@forEach
                        val name = child.child("senderName").getValue(String::class.java).orEmpty()
                        val photo = child.child("senderPhotoUrl").getValue(String::class.java)
                            ?: child.child("photoUrl").getValue(String::class.java)
                        val ts = child.child("timestamp").getValue(Long::class.java) ?: 0L
                        val prev = pubEntries[uid]
                        if (prev == null || ts >= prev.timestamp) {
                            pubEntries[uid] = UserSourceEntry(uid, name, null, photo ?: prev?.photo, null, maxOf(ts, prev?.timestamp ?: 0L))
                        }
                    }
                    emitDirectory()
                }

                override fun onCancelled(error: DatabaseError) {}
            }

            val pml = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    privEntries.clear()
                    snapshot.children.forEach { child ->
                        val sender = child.child("senderId").getValue(String::class.java).orEmpty().trim()
                        val recipient = child.child("recipientId").getValue(String::class.java).orEmpty().trim()
                        if ((sender == myUid || recipient == myUid) && sender.isNotBlank() && sender != myUid) {
                            val name = child.child("senderName").getValue(String::class.java).orEmpty()
                            val photo = child.child("senderPhotoUrl").getValue(String::class.java)
                                ?: child.child("photoUrl").getValue(String::class.java)
                            val ts = child.child("timestamp").getValue(Long::class.java) ?: 0L
                            val prev = privEntries[sender]
                            if (prev == null || ts >= prev.timestamp) {
                                privEntries[sender] = UserSourceEntry(sender, name, null, photo ?: prev?.photo, null, maxOf(ts, prev?.timestamp ?: 0L))
                            }
                        }
                    }
                    emitDirectory()
                }

                override fun onCancelled(error: DatabaseError) {}
            }

            val safeMyUid = myUid.replace(Regex("[.#$\\[\\]/]"), "_")
            val targetFrRef = database.getReference(FRIEND_REQUESTS_PATH).child(safeMyUid)
            val fl = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    frEntries.clear()
                    snapshot.children.forEach { child ->
                        val uid = (child.child("senderId").getValue(String::class.java) ?: child.key.orEmpty()).trim()
                        if (uid.isBlank()) return@forEach
                        val name = child.child("senderName").getValue(String::class.java).orEmpty()
                        val photo = child.child("senderPhotoUrl").getValue(String::class.java)
                        val pubKey = child.child("senderPublicKey").getValue(String::class.java)
                        val ts = child.child("timestamp").getValue(Long::class.java) ?: 0L
                        frEntries[uid] = UserSourceEntry(uid, name, null, photo, pubKey, ts)
                    }
                    emitDirectory()
                }

                override fun onCancelled(error: DatabaseError) {}
            }

            deletedListener = dell
            dirListener = dl
            activeListener = al
            pubListener = ml
            privListener = pml
            frListener = fl
            frRef = targetFrRef

            targetDeletedRef.addValueEventListener(dell)
            targetDirRef.addValueEventListener(dl)
            targetActiveRef.addValueEventListener(al)
            targetPubRef.addValueEventListener(ml)
            targetPrivRef.addValueEventListener(pml)
            targetFrRef.addValueEventListener(fl)
        }

        val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val uid = firebaseAuth.currentUser?.uid
            if (uid != null) {
                attachAll(uid)
            } else {
                detachAll()
                dirEntries.clear()
                activeEntries.clear()
                pubEntries.clear()
                privEntries.clear()
                frEntries.clear()
                onlineMap.clear()
                deletedFromNode.clear()
                deletedFromDir.clear()
                dirLoaded = false
                trySend(emptyList())
            }
        }
        auth.addAuthStateListener(authListener)

        awaitClose {
            auth.removeAuthStateListener(authListener)
            detachAll()
        }
    }

    /**
     * Streams live deleted-account tombstones and active/registered UIDs so clients can purge
     * permanently deleted accounts from their local Room Contact List in real time.
     */
    fun observeAccountDirectorySyncFlow(): Flow<AccountDirectorySyncState> = callbackFlow {
        val deletedFromNode = mutableSetOf<String>()
        val deletedFromDir = mutableSetOf<String>()
        val registeredLive = mutableSetOf<String>()
        val activeLive = mutableSetOf<String>()
        var dirLoaded = false
        var activeLoaded = false

        fun emitState() {
            val allDeleted = (deletedFromNode + deletedFromDir).toSet()
            val liveSet = ((registeredLive + activeLive) - allDeleted).toSet()
            trySend(
                AccountDirectorySyncState(
                    deletedUids = allDeleted,
                    activeOrRegisteredUids = liveSet,
                    isDirectoryAuthoritative = dirLoaded && activeLoaded && (registeredLive.isNotEmpty() || deletedFromDir.isNotEmpty())
                )
            )
        }

        var deletedRef: com.google.firebase.database.DatabaseReference? = null
        var dirRef: com.google.firebase.database.DatabaseReference? = null
        var activeRef: com.google.firebase.database.DatabaseReference? = null

        var deletedListener: ValueEventListener? = null
        var dirListener: ValueEventListener? = null
        var activeListener: ValueEventListener? = null

        fun detach() {
            deletedListener?.let { l -> deletedRef?.removeEventListener(l) }
            dirListener?.let { l -> dirRef?.removeEventListener(l) }
            activeListener?.let { l -> activeRef?.removeEventListener(l) }
            deletedListener = null
            dirListener = null
            activeListener = null
            deletedRef = null
            dirRef = null
            activeRef = null
        }

        fun attach() {
            if (dirListener != null) return
            val targetDeletedRef = database.getReference(DELETED_USERS_PATH)
            val targetDirRef = database.getReference(REGISTERED_USERS_PATH)
            val targetActiveRef = database.getReference(USERS_PATH)
            deletedRef = targetDeletedRef
            dirRef = targetDirRef
            activeRef = targetActiveRef

            val delL = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    deletedFromNode.clear()
                    snapshot.children.forEach { child ->
                        child.key?.trim()?.takeIf { it.isNotBlank() }?.let { deletedFromNode.add(it) }
                    }
                    emitState()
                }
                override fun onCancelled(error: DatabaseError) {}
            }

            val dirL = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    dirLoaded = true
                    registeredLive.clear()
                    deletedFromDir.clear()
                    snapshot.children.forEach { child ->
                        val uid = (child.child("uid").getValue(String::class.java)
                            ?: child.child("userId").getValue(String::class.java)
                            ?: child.key.orEmpty()).trim()
                        if (uid.isBlank()) return@forEach
                        if (child.child("deleted").getValue(Boolean::class.java) == true) {
                            deletedFromDir.add(uid)
                        } else {
                            registeredLive.add(uid)
                        }
                    }
                    emitState()
                }
                override fun onCancelled(error: DatabaseError) {}
            }

            val actL = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    activeLoaded = true
                    activeLive.clear()
                    snapshot.children.forEach { child ->
                        val uid = (child.child("userId").getValue(String::class.java)
                            ?: child.child("senderId").getValue(String::class.java)
                            ?: child.key.orEmpty()).trim()
                        if (uid.isNotBlank()) activeLive.add(uid)
                    }
                    emitState()
                }
                override fun onCancelled(error: DatabaseError) {}
            }

            deletedListener = delL
            dirListener = dirL
            activeListener = actL
            targetDeletedRef.addValueEventListener(delL)
            targetDirRef.addValueEventListener(dirL)
            targetActiveRef.addValueEventListener(actL)
        }

        val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            if (firebaseAuth.currentUser != null) {
                attach()
            } else {
                detach()
                deletedFromNode.clear()
                deletedFromDir.clear()
                registeredLive.clear()
                activeLive.clear()
                dirLoaded = false
                activeLoaded = false
            }
        }
        auth.addAuthStateListener(authListener)

        awaitClose {
            auth.removeAuthStateListener(authListener)
            detach()
        }
    }

    fun fetchUserPublicKey(targetUserId: String, onResult: (String?) -> Unit) {
        val safeUid = targetUserId.trim().replace(Regex("[.#$\\[\\]/]"), "_")
        if (!isSignedIn || safeUid.isBlank()) {
            onResult(null)
            return
        }
        database.getReference(USERS_PATH).child(safeUid).child("publicKey")
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val liveKey = snapshot.getValue(String::class.java)?.trim()?.takeIf { it.isNotBlank() }
                    if (liveKey != null) {
                        onResult(liveKey)
                        return
                    }
                    // Fallback to persistent registered_users directory (available even when peer is offline)
                    database.getReference(REGISTERED_USERS_PATH).child(safeUid).child("publicKey")
                        .addListenerForSingleValueEvent(object : ValueEventListener {
                            override fun onDataChange(dirSnap: DataSnapshot) {
                                onResult(dirSnap.getValue(String::class.java)?.trim()?.takeIf { it.isNotBlank() })
                            }

                            override fun onCancelled(error: DatabaseError) {
                                onResult(null)
                            }
                        })
                }

                override fun onCancelled(error: DatabaseError) {
                    database.getReference(REGISTERED_USERS_PATH).child(safeUid).child("publicKey")
                        .addListenerForSingleValueEvent(object : ValueEventListener {
                            override fun onDataChange(dirSnap: DataSnapshot) {
                                onResult(dirSnap.getValue(String::class.java)?.trim()?.takeIf { it.isNotBlank() })
                            }

                            override fun onCancelled(err: DatabaseError) {
                                onResult(null)
                            }
                        })
                }
            })
    }

    /**
     * Opportunistically prunes old public messages/media (> maxAgeDays or beyond maxPublicMessages)
     * and stale typing indicators / friend requests so Firebase RTDB stays lean.
     */
    fun cleanupOldCloudData(maxAgeDays: Int = 7, maxPublicMessages: Int = 100) {
        if (!isSignedIn) return
        val now = System.currentTimeMillis()
        val msgCutoff = now - (maxAgeDays * 24L * 60L * 60L * 1000L)
        val reqCutoff = now - (30L * 24L * 60L * 60L * 1000L)

        // 1. Prune expired public messages and enforce max count
        val publicRef = database.getReference(MESSAGES_PATH)
        publicRef.orderByChild("timestamp").addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val updates = hashMapOf<String, Any?>()
                val allChildren = snapshot.children.toList()
                val overflowCount = (allChildren.size - maxPublicMessages).coerceAtLeast(0)
                allChildren.forEachIndexed { index, child ->
                    val ts = child.child("timestamp").getValue(Long::class.java) ?: 0L
                    val isOwn = child.child("senderId").getValue(String::class.java) == auth.currentUser?.uid
                    if ((ts in 1L until msgCutoff || index < overflowCount) && isOwn) {
                        child.key?.let { updates[it] = null }
                    }
                }
                if (updates.isNotEmpty()) {
                    publicRef.updateChildren(updates)
                }
            }

            override fun onCancelled(error: DatabaseError) {}
        })

        // 2. Clean stale friend requests under my own inbox (> 30 days)
        val myUid = auth.currentUser?.uid ?: return
        val frRef = database.getReference(FRIEND_REQUESTS_PATH).child(myUid)
        frRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val updates = hashMapOf<String, Any?>()
                snapshot.children.forEach { child ->
                    val ts = child.child("timestamp").getValue(Long::class.java) ?: 0L
                    if (ts in 1L until reqCutoff) {
                        child.key?.let { updates[it] = null }
                    }
                }
                if (updates.isNotEmpty()) {
                    frRef.updateChildren(updates)
                }
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }

    /**
     * Deletes all Firebase Realtime Database records belonging to [uid] while the user is still
     * authenticated. Core profile nodes (`active_users/{uid}` and `registered_users/{uid}`) are
     * required to succeed; secondary/cross-user nodes are purged on a best-effort basis so strict
     * database rules on other users' keys never block account deletion.
     */
    suspend fun purgeUserCloudData(uid: String): CloudPurgeResult {
        val cleanUid = uid.trim()
        if (cleanUid.isBlank()) return CloudPurgeResult(success = true, deletedNodes = 0)
        isAccountDeletionInProgress = true
        val safeUid = cleanUid.replace(Regex("[.#$\\[\\]/]"), "_")
        var deletedCount = 0
        var coreFailedMessage: String? = null
        var isNetworkFailure = false

        suspend fun removeNode(
            ref: com.google.firebase.database.DatabaseReference,
            required: Boolean = false
        ): Boolean {
            val result = kotlinx.coroutines.withTimeoutOrNull(10_000L) {
                kotlinx.coroutines.suspendCancellableCoroutine<Result<Unit>> { cont ->
                    ref.removeValue()
                        .addOnSuccessListener {
                            if (cont.isActive) cont.resumeWith(Result.success(Result.success(Unit)))
                        }
                        .addOnFailureListener { e ->
                            if (cont.isActive) cont.resumeWith(Result.success(Result.failure(e)))
                        }
                }
            }
            if (result == null) {
                if (required) {
                    isNetworkFailure = true
                    coreFailedMessage = "Request timed out"
                }
                return false
            }
            return result.fold(
                onSuccess = {
                    deletedCount++
                    true
                },
                onFailure = { e ->
                    Log.w("CloudRepository", "Failed removing RTDB path ${ref.path}: ${e.message}")
                    if (required) {
                        val classified = classifyDatabaseError(e.message)
                        if (classified.type == CloudErrorType.NETWORK) isNetworkFailure = true
                        coreFailedMessage = e.message ?: "Failed to remove user cloud data"
                    }
                    false
                }
            )
        }

        suspend fun batchRemoveChildren(
            parentRef: com.google.firebase.database.DatabaseReference,
            keys: Collection<String>
        ) {
            if (keys.isEmpty()) return
            val updates = hashMapOf<String, Any?>()
            keys.forEach { updates[it] = null }
            val batchOk = kotlinx.coroutines.withTimeoutOrNull(10_000L) {
                kotlinx.coroutines.suspendCancellableCoroutine<Boolean> { cont ->
                    parentRef.updateChildren(updates)
                        .addOnSuccessListener {
                            if (cont.isActive) cont.resumeWith(Result.success(true))
                        }
                        .addOnFailureListener {
                            if (cont.isActive) cont.resumeWith(Result.success(false))
                        }
                }
            } == true
            if (batchOk) {
                deletedCount += keys.size
            } else {
                keys.forEach { key -> removeNode(parentRef.child(key)) }
            }
        }

        suspend fun readSnapshot(query: com.google.firebase.database.Query): DataSnapshot? {
            return kotlinx.coroutines.withTimeoutOrNull(10_000L) {
                kotlinx.coroutines.suspendCancellableCoroutine<DataSnapshot?> { cont ->
                    query.addListenerForSingleValueEvent(object : ValueEventListener {
                        override fun onDataChange(snapshot: DataSnapshot) {
                            if (cont.isActive) cont.resumeWith(Result.success(snapshot))
                        }

                        override fun onCancelled(error: DatabaseError) {
                            Log.w("CloudRepository", "Snapshot read cancelled for purge: ${error.message}")
                            if (cont.isActive) cont.resumeWith(Result.success(null))
                        }
                    })
                }
            }
        }

        // Cancel pending onDisconnect handlers so RTDB never restores or races with removal
        runCatching { database.getReference(USERS_PATH).child(cleanUid).onDisconnect().cancel() }

        // 0. Write deleted_users tombstone (best-effort) so all other clients immediately hide this UID
        kotlinx.coroutines.withTimeoutOrNull(5_000L) {
            kotlinx.coroutines.suspendCancellableCoroutine<Unit> { cont ->
                database.getReference(DELETED_USERS_PATH).child(safeUid)
                    .setValue(System.currentTimeMillis())
                    .addOnCompleteListener {
                        if (cont.isActive) cont.resumeWith(Result.success(Unit))
                    }
            }
        }

        // 1. Core user profile/presence nodes
        val removedActive = removeNode(database.getReference(USERS_PATH).child(cleanUid), required = true)
        if (safeUid != cleanUid) removeNode(database.getReference(USERS_PATH).child(safeUid))
        // Replace registered_users/{uid} with a zero-PII deleted tombstone so other devices immediately
        // purge this user from their local Contact List even if strict rules block top-level deleted_users
        val tombstoneReplaced = kotlinx.coroutines.withTimeoutOrNull(10_000L) {
            kotlinx.coroutines.suspendCancellableCoroutine<Boolean> { cont ->
                database.getReference(REGISTERED_USERS_PATH).child(cleanUid)
                    .setValue(mapOf("deleted" to true, "deletedAt" to System.currentTimeMillis()))
                    .addOnSuccessListener {
                        if (cont.isActive) cont.resumeWith(Result.success(true))
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resumeWith(Result.success(false))
                    }
            }
        } == true
        val removedRegistered = if (tombstoneReplaced) {
            deletedCount++
            true
        } else {
            removeNode(database.getReference(REGISTERED_USERS_PATH).child(cleanUid), required = true)
        }
        if (safeUid != cleanUid) removeNode(database.getReference(REGISTERED_USERS_PATH).child(safeUid))
        if (!removedActive && !removedRegistered && isNetworkFailure) {
            return CloudPurgeResult(
                success = false,
                deletedNodes = deletedCount,
                networkError = true,
                errorMessage = coreFailedMessage
            )
        }

        // 2. Typing indicators & public read receipt
        removeNode(database.getReference(TYPING_PUBLIC_PATH).child(safeUid))
        removeNode(database.getReference(READ_RECEIPTS_PATH).child(PUBLIC_READ_RECEIPTS_KEY).child(safeUid))

        // 3. Incoming friend requests node + best-effort cleanup of outgoing requests
        removeNode(database.getReference(FRIEND_REQUESTS_PATH).child(cleanUid))
        if (safeUid != cleanUid) removeNode(database.getReference(FRIEND_REQUESTS_PATH).child(safeUid))
        readSnapshot(database.getReference(FRIEND_REQUESTS_PATH))?.children?.forEach { targetNode ->
            val targetKey = targetNode.key ?: return@forEach
            if (targetNode.hasChild(cleanUid)) {
                removeNode(database.getReference(FRIEND_REQUESTS_PATH).child(targetKey).child(cleanUid))
            }
            if (safeUid != cleanUid && targetNode.hasChild(safeUid)) {
                removeNode(database.getReference(FRIEND_REQUESTS_PATH).child(targetKey).child(safeUid))
            }
        }

        // 4. Public cloud messages sent by this user (fast batch delete with fallback)
        val pubRef = database.getReference(MESSAGES_PATH)
        val pubKeysToDelete = mutableSetOf<String>()
        val pubSnapshot = readSnapshot(pubRef)
        pubSnapshot?.children?.forEach { child ->
            val key = child.key ?: return@forEach
            val sender = child.child("senderId").getValue(String::class.java) ?: ""
            if (sender == cleanUid || sender == safeUid) {
                pubKeysToDelete.add(key)
            }
        }
        batchRemoveChildren(pubRef, pubKeysToDelete)

        // 5. Private cloud messages sent by or addressed to this user (fast batch delete with fallback)
        val privRef = database.getReference(PRIVATE_MESSAGES_PATH)
        val privKeysToDelete = mutableSetOf<String>()
        readSnapshot(privRef)?.children?.forEach { child ->
            val sender = child.child("senderId").getValue(String::class.java) ?: ""
            val recipient = child.child("recipientId").getValue(String::class.java) ?: ""
            if (sender == cleanUid || sender == safeUid || recipient == cleanUid || recipient == safeUid) {
                child.key?.let { privKeysToDelete.add(it) }
            }
        }
        batchRemoveChildren(privRef, privKeysToDelete)

        // 6. Private typing indicators & read receipts involving this user
        readSnapshot(database.getReference(TYPING_PRIVATE_PATH))?.children?.forEach { roomNode ->
            val roomKey = roomNode.key ?: return@forEach
            if (roomNode.hasChild(safeUid)) {
                removeNode(database.getReference(TYPING_PRIVATE_PATH).child(roomKey).child(safeUid))
            }
        }
        readSnapshot(database.getReference(READ_RECEIPTS_PATH))?.children?.forEach { roomNode ->
            val roomKey = roomNode.key ?: return@forEach
            if (roomKey == PUBLIC_READ_RECEIPTS_KEY) return@forEach
            if (roomKey.split("_").contains(safeUid) || roomNode.hasChild(safeUid)) {
                removeNode(database.getReference(READ_RECEIPTS_PATH).child(roomKey).child(safeUid))
            }
        }

        // Reset in-memory trackers
        lastSentPrivateRead.clear()
        lastSentPublicRead = 0L
        clearCloudError()

        val coreOk = removedActive || removedRegistered
        return CloudPurgeResult(
            success = coreOk,
            deletedNodes = deletedCount,
            networkError = isNetworkFailure,
            errorMessage = if (coreOk) null else coreFailedMessage
        )
    }
}

data class AccountDirectorySyncState(
    val deletedUids: Set<String> = emptySet(),
    val activeOrRegisteredUids: Set<String> = emptySet(),
    val isDirectoryAuthoritative: Boolean = false
)

data class CloudPurgeResult(
    val success: Boolean,
    val deletedNodes: Int = 0,
    val networkError: Boolean = false,
    val errorMessage: String? = null
)

data class CloudFriendRequest(
    val senderId: String,
    val senderName: String,
    val senderPhotoUrl: String? = null,
    val senderPublicKey: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val status: String = "pending"
)

data class AppUpdateInfo(
    val latestVersionCode: Int,
    val latestVersionName: String,
    val updateUrl: String,
    val updateNotes: String,
    val isForceUpdate: Boolean = false
)