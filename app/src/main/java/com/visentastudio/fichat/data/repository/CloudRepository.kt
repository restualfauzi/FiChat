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
    private val REGISTERED_USERS_PATH = "registered_users"
    private val TYPING_PUBLIC_PATH = "typing/public"
    private val TYPING_PRIVATE_PATH = "typing/private"
    private val FRIEND_REQUESTS_PATH = "friend_requests"
    private val READ_RECEIPTS_PATH = "read_receipts"
    private val PUBLIC_READ_RECEIPTS_KEY = "public_group"
    private val lastSentPrivateRead = java.util.concurrent.ConcurrentHashMap<String, Long>()
    @Volatile private var lastSentPublicRead: Long = 0L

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
        val connectedRef = database.getReference(".info/connected")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(snapshot.getValue(Boolean::class.java) == true)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(false)
            }
        }
        connectedRef.addValueEventListener(listener)
        awaitClose { connectedRef.removeEventListener(listener) }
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
                isCloud = true,
                senderPhotoUrl = senderPhotoUrl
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
            runCatching { query.keepSynced(true) }
            val valueListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val messages = snapshot.children.mapNotNull { child ->
                        val msg = child.toMeshMessage()
                        if (msg != null && msg.recipientId.isNullOrBlank()) msg else null
                    }.sortedBy { it.timestamp }
                    if (lastErrorWasReadError) {
                        lastErrorWasReadError = false
                        _cloudError.value = null
                    }
                    trySend(messages)
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.w("CloudRepository", "RTDB public messages listener cancelled: ${error.message}")
                    lastErrorWasReadError = true
                    _cloudError.value = classifyDatabaseError(error.message)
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
            .limitToLast(200)

        var listener: ValueEventListener? = null

        fun detachListener() {
            listener?.let { query.removeEventListener(it) }
            listener = null
        }

        fun attachListener() {
            if (listener != null) return
            val valueListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (lastErrorWasReadError && _cloudError.value != null) {
                        lastErrorWasReadError = false
                        _cloudError.value = null
                    }
                    val messages = snapshot.children.mapNotNull { child ->
                        child.toMeshMessage()
                    }
                    trySend(messages)
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.w("CloudRepository", "RTDB private messages listener cancelled: ${error.message}")
                    lastErrorWasReadError = true
                    _cloudError.value = classifyDatabaseError(error.message)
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

    fun deleteCloudMessage(messageId: String, isPrivate: Boolean = false) {
        if (messageId.isBlank() || !isSignedIn) return
        if (isPrivate) {
            deletePrivateCloudMessage(messageId)
            return
        }
        database.getReference(MESSAGES_PATH).child(messageId).removeValue()
            .addOnSuccessListener {
                Log.d("CloudRepository", "Public cloud message deleted: $messageId")
            }
            .addOnFailureListener { e ->
                Log.w("CloudRepository", "Error deleting public cloud message", e)
                lastErrorWasReadError = false
                _cloudError.value = classifyDatabaseError(e.message)
            }
    }

    fun deletePrivateCloudMessage(messageId: String) {
        if (messageId.isBlank() || !isSignedIn) return
        database.getReference(PRIVATE_MESSAGES_PATH).child(messageId).removeValue()
            .addOnSuccessListener {
                Log.d("CloudRepository", "Private cloud message deleted: $messageId")
            }
            .addOnFailureListener { e ->
                Log.w("CloudRepository", "Error deleting private cloud message: $messageId", e)
                lastErrorWasReadError = false
                _cloudError.value = classifyDatabaseError(e.message)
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
        if (!isSignedIn) return
        database.getReference(MESSAGES_PATH).removeValue()
            .addOnSuccessListener {
                Log.d("CloudRepository", "All public cloud messages cleared in RTDB")
            }
            .addOnFailureListener { e ->
                Log.w("CloudRepository", "Error clearing public cloud messages in RTDB", e)
                lastErrorWasReadError = false
                _cloudError.value = classifyDatabaseError(e.message)
            }
    }

    fun updateUserPresence(
        userId: String,
        userName: String,
        photoUrl: String? = null,
        latitude: Double? = null,
        longitude: Double? = null,
        publicKey: String? = null,
        showOnMap: Boolean? = null
    ) {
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
        val username = com.visentastudio.fichat.domain.model.buildUserHandle(resolvedName, authUid)
        val directoryData = hashMapOf<String, Any>(
            "uid" to authUid,
            "userId" to authUid,
            "userName" to resolvedName,
            "username" to username,
            "shortUid" to shortUid,
            "lastActive" to System.currentTimeMillis()
        )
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

    fun setUserMapVisibility(
        showOnMap: Boolean,
        latitude: Double? = null,
        longitude: Double? = null
    ) {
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
        val userMap = mutableMapOf<String, MeshDevice>()
        val hiddenLocationUids = mutableSetOf<String>()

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
                        val photoUrl = child.child("photoUrl").getValue(String::class.java)?.takeIf { it.isNotBlank() }
                            ?: child.child("senderPhotoUrl").getValue(String::class.java)?.takeIf { it.isNotBlank() }
                        val showOnMap = child.child("showOnMap").getValue(Boolean::class.java) ?: true
                        val rawLat = child.child("latitude").getValue(Double::class.java)
                        val rawLon = child.child("longitude").getValue(Double::class.java)

                        if (uid.isNotBlank() && (currentTime - lastActive <= activeCutoff)) {
                            val existing = userMap[uid]
                            if (!showOnMap) {
                                hiddenLocationUids.add(uid)
                            } else {
                                hiddenLocationUids.remove(uid)
                            }
                            val resolvedLat = if (showOnMap && rawLat != null && rawLon != null && rawLat != 0.0 && rawLon != 0.0) rawLat else null
                            val resolvedLon = if (showOnMap && rawLat != null && rawLon != null && rawLat != 0.0 && rawLon != 0.0) rawLon else null

                            userMap[uid] = MeshDevice(
                                id = uid,
                                name = name,
                                rssi = -50,
                                distanceKm = 0.0,
                                latitude = resolvedLat,
                                longitude = resolvedLon,
                                isConnected = true,
                                lastSeen = lastActive,
                                isMesh = existing?.isMesh ?: false,
                                isCloud = true,
                                photoUrl = photoUrl?.takeIf { it.isNotBlank() } ?: existing?.photoUrl,
                                isLocationHidden = !showOnMap
                            )
                        } else if (uid.isNotBlank() && (currentTime - lastActive > activeCutoff)) {
                            hiddenLocationUids.remove(uid)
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
                        val photoUrl = child.child("senderPhotoUrl").getValue(String::class.java)?.takeIf { it.isNotBlank() }
                            ?: child.child("photoUrl").getValue(String::class.java)?.takeIf { it.isNotBlank() }
                        val content = child.child("content").getValue(String::class.java) ?: ""

                        val isHidden = senderId in hiddenLocationUids
                        var lat = if (isHidden) null else child.child("latitude").getValue(Double::class.java)
                        var lon = if (isHidden) null else child.child("longitude").getValue(Double::class.java)
                        if (!isHidden && (lat == null || lon == null)) {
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
                                    latitude = if (isHidden) null else lat,
                                    longitude = if (isHidden) null else lon,
                                    isConnected = true,
                                    lastSeen = ts,
                                    isMesh = false,
                                    isCloud = true,
                                    photoUrl = photoUrl,
                                    isLocationHidden = isHidden
                                )
                            } else {
                                val effectiveHidden = isHidden || existing.isLocationHidden
                                userMap[senderId] = existing.copy(
                                    isCloud = true,
                                    latitude = if (effectiveHidden) null else (lat ?: existing.latitude),
                                    longitude = if (effectiveHidden) null else (lon ?: existing.longitude),
                                    lastSeen = maxOf(existing.lastSeen, ts),
                                    photoUrl = photoUrl ?: existing.photoUrl,
                                    isLocationHidden = effectiveHidden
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
        val ref = database.getReference(TYPING_PUBLIC_PATH)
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
            listener?.let { ref.removeEventListener(it) }
            listener = null
            latestEntries = emptyList()
        }

        fun attach() {
            if (listener != null) return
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
            ref.addValueEventListener(valueListener)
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
        val rootRef = database.getReference(TYPING_PRIVATE_PATH)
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
            listener?.let { rootRef.removeEventListener(it) }
            listener = null
            latestByPartner = emptyMap()
        }

        fun attach(authUid: String) {
            if (listener != null) return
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
            rootRef.addValueEventListener(valueListener)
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
        val rootRef = database.getReference(READ_RECEIPTS_PATH)
        var listener: ValueEventListener? = null

        fun detach() {
            listener?.let { rootRef.removeEventListener(it) }
            listener = null
        }

        fun attach(myUid: String) {
            if (listener != null) return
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
            rootRef.addValueEventListener(valueListener)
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
        val ref = database.getReference(READ_RECEIPTS_PATH).child(PUBLIC_READ_RECEIPTS_KEY)
        var listener: ValueEventListener? = null

        fun detach() {
            listener?.let { ref.removeEventListener(it) }
            listener = null
        }

        fun attach(myUid: String) {
            if (listener != null) return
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
            ref.addValueEventListener(valueListener)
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

        val usersRef = database.getReference(USERS_PATH)
        val pubMsgRef = database.getReference(MESSAGES_PATH).limitToLast(100)
        val privMsgRef = database.getReference(PRIVATE_MESSAGES_PATH).limitToLast(100)

        var usersListener: ValueEventListener? = null
        var pubListener: ValueEventListener? = null
        var privListener: ValueEventListener? = null

        fun detach() {
            usersListener?.let { usersRef.removeEventListener(it) }
            pubListener?.let { pubMsgRef.removeEventListener(it) }
            privListener?.let { privMsgRef.removeEventListener(it) }
            usersListener = null
            pubListener = null
            privListener = null
        }

        fun attach() {
            if (usersListener != null) return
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
            usersRef.addValueEventListener(ul)
            pubMsgRef.addValueEventListener(ml)
            privMsgRef.addValueEventListener(pml)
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
        val usersMap = mutableMapOf<String, com.visentastudio.fichat.domain.model.RegisteredUser>()
        val onlineMap = mutableMapOf<String, Long>()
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

        fun recordUser(
            rawUid: String,
            rawName: String,
            rawUsername: String? = null,
            rawPhoto: String? = null,
            rawPublicKey: String? = null,
            timestamp: Long = 0L,
            markActive: Boolean = false
        ) {
            val myUid = auth.currentUser?.uid
            val uid = rawUid.trim()
            if (uid.isBlank() || uid == myUid) return
            if (markActive && timestamp > 0L) {
                val prev = onlineMap[uid] ?: 0L
                if (timestamp > prev) onlineMap[uid] = timestamp
            }

            val existing = usersMap[uid]
            val incomingName = rawName.trim()
            val resolvedName = when {
                existing == null -> incomingName.ifBlank { "FiChat User" }
                isBetterName(incomingName, existing.name) -> incomingName
                incomingName.isNotBlank() && timestamp >= existing.lastActive && incomingName.lowercase() !in genericNames -> incomingName
                else -> existing.name
            }
            val cleanHandle = rawUsername?.trim()?.takeIf { it.isNotBlank() }?.let {
                if (it.startsWith("@")) it else "@$it"
            } ?: existing?.username?.takeIf { it.isNotBlank() && !it.startsWith("@user_") }
                ?: com.visentastudio.fichat.domain.model.buildUserHandle(resolvedName, uid)
            val shortUid = com.visentastudio.fichat.domain.model.formatDisplayUid(uid)
            val photoUrl = rawPhoto?.trim()?.takeIf { it.isNotBlank() } ?: existing?.photoUrl
            val publicKey = rawPublicKey?.trim()?.takeIf { it.isNotBlank() } ?: existing?.publicKey
            val lastActive = maxOf(existing?.lastActive ?: 0L, timestamp)

            usersMap[uid] = com.visentastudio.fichat.domain.model.RegisteredUser(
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
            val onlineCutoff = System.currentTimeMillis() - (5 * 60 * 1000L)
            val enriched = usersMap.values.map { user ->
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

        val dirRef = database.getReference(REGISTERED_USERS_PATH)
        val activeRef = database.getReference(USERS_PATH)
        val pubRef = database.getReference(MESSAGES_PATH).limitToLast(150)
        val privRef = database.getReference(PRIVATE_MESSAGES_PATH).limitToLast(100)
        var frRef: com.google.firebase.database.DatabaseReference? = null

        var dirListener: ValueEventListener? = null
        var activeListener: ValueEventListener? = null
        var pubListener: ValueEventListener? = null
        var privListener: ValueEventListener? = null
        var frListener: ValueEventListener? = null

        fun detachAll() {
            dirListener?.let { dirRef.removeEventListener(it) }
            activeListener?.let { activeRef.removeEventListener(it) }
            pubListener?.let { pubRef.removeEventListener(it) }
            privListener?.let { privRef.removeEventListener(it) }
            frListener?.let { l -> frRef?.removeEventListener(l) }
            dirListener = null
            activeListener = null
            pubListener = null
            privListener = null
            frListener = null
            frRef = null
        }

        fun attachAll(myUid: String) {
            if (activeListener != null) return

            val dl = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    snapshot.children.forEach { child ->
                        val uid = child.child("uid").getValue(String::class.java)
                            ?: child.child("userId").getValue(String::class.java)
                            ?: child.key.orEmpty()
                        val name = child.child("userName").getValue(String::class.java)
                            ?: child.child("name").getValue(String::class.java).orEmpty()
                        val username = child.child("username").getValue(String::class.java)
                        val photo = child.child("photoUrl").getValue(String::class.java)
                        val pubKey = child.child("publicKey").getValue(String::class.java)
                        val ts = child.child("lastActive").getValue(Long::class.java) ?: 0L
                        recordUser(uid, name, username, photo, pubKey, ts, markActive = false)
                    }
                    emitDirectory()
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.d("CloudRepository", "registered_users listener cancelled: ${error.message}")
                }
            }

            val al = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    onlineMap.clear()
                    snapshot.children.forEach { child ->
                        val uid = child.child("userId").getValue(String::class.java)
                            ?: child.child("senderId").getValue(String::class.java)
                            ?: child.key.orEmpty()
                        val name = child.child("userName").getValue(String::class.java)
                            ?: child.child("senderName").getValue(String::class.java).orEmpty()
                        val photo = child.child("photoUrl").getValue(String::class.java)
                            ?: child.child("senderPhotoUrl").getValue(String::class.java)
                        val pubKey = child.child("publicKey").getValue(String::class.java)
                        val ts = child.child("lastActive").getValue(Long::class.java)
                            ?: child.child("timestamp").getValue(Long::class.java) ?: 0L
                        recordUser(uid, name, null, photo, pubKey, ts, markActive = true)
                    }
                    emitDirectory()
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.d("CloudRepository", "active_users directory listener cancelled: ${error.message}")
                }
            }

            val ml = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    snapshot.children.forEach { child ->
                        val uid = child.child("senderId").getValue(String::class.java).orEmpty()
                        val name = child.child("senderName").getValue(String::class.java).orEmpty()
                        val photo = child.child("senderPhotoUrl").getValue(String::class.java)
                            ?: child.child("photoUrl").getValue(String::class.java)
                        val ts = child.child("timestamp").getValue(Long::class.java) ?: 0L
                        recordUser(uid, name, null, photo, null, ts, markActive = false)
                    }
                    emitDirectory()
                }

                override fun onCancelled(error: DatabaseError) {}
            }

            val pml = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    snapshot.children.forEach { child ->
                        val sender = child.child("senderId").getValue(String::class.java).orEmpty()
                        val recipient = child.child("recipientId").getValue(String::class.java).orEmpty()
                        if (sender == myUid || recipient == myUid) {
                            val name = child.child("senderName").getValue(String::class.java).orEmpty()
                            val photo = child.child("senderPhotoUrl").getValue(String::class.java)
                                ?: child.child("photoUrl").getValue(String::class.java)
                            val ts = child.child("timestamp").getValue(Long::class.java) ?: 0L
                            if (sender != myUid) {
                                recordUser(sender, name, null, photo, null, ts, markActive = false)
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
                    snapshot.children.forEach { child ->
                        val uid = child.child("senderId").getValue(String::class.java) ?: child.key.orEmpty()
                        val name = child.child("senderName").getValue(String::class.java).orEmpty()
                        val photo = child.child("senderPhotoUrl").getValue(String::class.java)
                        val pubKey = child.child("senderPublicKey").getValue(String::class.java)
                        val ts = child.child("timestamp").getValue(Long::class.java) ?: 0L
                        recordUser(uid, name, null, photo, pubKey, ts, markActive = false)
                    }
                    emitDirectory()
                }

                override fun onCancelled(error: DatabaseError) {}
            }

            dirListener = dl
            activeListener = al
            pubListener = ml
            privListener = pml
            frListener = fl
            frRef = targetFrRef

            dirRef.addValueEventListener(dl)
            activeRef.addValueEventListener(al)
            pubRef.addValueEventListener(ml)
            privRef.addValueEventListener(pml)
            targetFrRef.addValueEventListener(fl)
        }

        val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val uid = firebaseAuth.currentUser?.uid
            if (uid != null) {
                attachAll(uid)
            } else {
                detachAll()
                usersMap.clear()
                onlineMap.clear()
                trySend(emptyList())
            }
        }
        auth.addAuthStateListener(authListener)

        awaitClose {
            auth.removeAuthStateListener(authListener)
            detachAll()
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

        // 1. Core user profile/presence nodes
        val removedActive = removeNode(database.getReference(USERS_PATH).child(cleanUid), required = true)
        val removedRegistered = removeNode(database.getReference(REGISTERED_USERS_PATH).child(cleanUid), required = true)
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
        readSnapshot(database.getReference(FRIEND_REQUESTS_PATH))?.children?.forEach { targetNode ->
            val targetKey = targetNode.key ?: return@forEach
            if (targetNode.hasChild(cleanUid)) {
                removeNode(database.getReference(FRIEND_REQUESTS_PATH).child(targetKey).child(cleanUid))
            }
        }

        // 4. Public cloud messages sent by this user
        val pubRef = database.getReference(MESSAGES_PATH)
        val pubSnapshot = readSnapshot(pubRef.orderByChild("senderId").equalTo(cleanUid))
            ?: readSnapshot(pubRef)
        pubSnapshot?.children?.forEach { child ->
            val key = child.key ?: return@forEach
            val sender = child.child("senderId").getValue(String::class.java) ?: ""
            if (sender == cleanUid) {
                removeNode(pubRef.child(key))
            }
        }

        // 5. Private cloud messages sent by or addressed to this user
        val privRef = database.getReference(PRIVATE_MESSAGES_PATH)
        val privKeysToDelete = mutableSetOf<String>()
        val bySender = readSnapshot(privRef.orderByChild("senderId").equalTo(cleanUid))
        val byRecipient = readSnapshot(privRef.orderByChild("recipientId").equalTo(cleanUid))
        if (bySender != null || byRecipient != null) {
            bySender?.children?.forEach { child -> child.key?.let { privKeysToDelete.add(it) } }
            byRecipient?.children?.forEach { child -> child.key?.let { privKeysToDelete.add(it) } }
        } else {
            readSnapshot(privRef)?.children?.forEach { child ->
                val sender = child.child("senderId").getValue(String::class.java) ?: ""
                val recipient = child.child("recipientId").getValue(String::class.java) ?: ""
                if (sender == cleanUid || recipient == cleanUid) {
                    child.key?.let { privKeysToDelete.add(it) }
                }
            }
        }
        privKeysToDelete.forEach { msgKey ->
            removeNode(privRef.child(msgKey))
        }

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