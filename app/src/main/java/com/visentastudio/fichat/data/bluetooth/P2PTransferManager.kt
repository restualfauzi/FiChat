package com.visentastudio.fichat.data.bluetooth

import android.content.Context
import android.net.Uri
import android.util.Log
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.AdvertisingOptions
import com.google.android.gms.nearby.connection.ConnectionInfo
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionResolution
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo
import com.google.android.gms.nearby.connection.DiscoveryOptions
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback
import com.google.android.gms.nearby.connection.Payload
import com.google.android.gms.nearby.connection.PayloadCallback
import com.google.android.gms.nearby.connection.PayloadTransferUpdate
import com.google.android.gms.nearby.connection.Strategy
import com.visentastudio.fichat.domain.model.MeshTransferProgress
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

/**
 * High-speed offline peer-to-peer transport using Google Nearby Connections
 * (automatically upgrades BLE discovery to Wi-Fi Direct / LAN for MB/s transfers).
 */
class P2PTransferManager(private val context: Context) {

    companion object {
        private const val SERVICE_ID = "com.visentastudio.fichat.p2p"
        private const val TAG = "P2PTransferManager"
    }

    private val connectionsClient by lazy { Nearby.getConnectionsClient(context) }
    private val connectedEndpoints = ConcurrentHashMap<String, String>()
    private val activePayloadDirections = ConcurrentHashMap<Long, Boolean>() // payloadId -> isSending
    private var localEndpointName: String = "FiChat"
    @Volatile private var isStarted: Boolean = false

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _receivedFiles = MutableSharedFlow<Pair<String, Uri>>(extraBufferCapacity = 16)
    val receivedFiles: SharedFlow<Pair<String, Uri>> = _receivedFiles.asSharedFlow()

    private val _receivedBytes = MutableSharedFlow<ByteArray>(extraBufferCapacity = 32)
    val receivedBytes: SharedFlow<ByteArray> = _receivedBytes.asSharedFlow()

    private val _transferProgress = MutableStateFlow<MeshTransferProgress?>(null)
    val transferProgress: StateFlow<MeshTransferProgress?> = _transferProgress.asStateFlow()

    private val payloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            when (payload.type) {
                Payload.Type.FILE -> {
                    val fileUri = payload.asFile()?.asUri()
                    if (fileUri != null) {
                        Log.i(TAG, "File received from $endpointId: $fileUri")
                        _receivedFiles.tryEmit(Pair(endpointId, fileUri))
                    }
                }
                Payload.Type.BYTES -> {
                    val bytes = payload.asBytes()
                    if (bytes != null && bytes.isNotEmpty()) {
                        Log.d(TAG, "Nearby bytes received (${bytes.size} B) from $endpointId")
                        _receivedBytes.tryEmit(bytes)
                    }
                }
                else -> {}
            }
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {
            val isSending = activePayloadDirections[update.payloadId] ?: false
            when (update.status) {
                PayloadTransferUpdate.Status.IN_PROGRESS -> {
                    if (update.totalBytes > 0L) {
                        val fraction = (update.bytesTransferred.toFloat() / update.totalBytes.toFloat()).coerceIn(0f, 1f)
                        _transferProgress.value = MeshTransferProgress(
                            progress = fraction,
                            transport = "Wi-Fi P2P",
                            isSending = isSending
                        )
                    }
                }
                PayloadTransferUpdate.Status.SUCCESS,
                PayloadTransferUpdate.Status.FAILURE,
                PayloadTransferUpdate.Status.CANCELED -> {
                    activePayloadDirections.remove(update.payloadId)
                    if (activePayloadDirections.isEmpty()) {
                        _transferProgress.value = null
                    }
                }
            }
        }
    }

    private val connectionLifecycleCallback = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, connectionInfo: ConnectionInfo) {
            try {
                connectionsClient.acceptConnection(endpointId, payloadCallback)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to accept Nearby connection from $endpointId", e)
            }
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            if (result.status.isSuccess) {
                Log.i(TAG, "Connected to Nearby endpoint $endpointId")
                connectedEndpoints[endpointId] = endpointId
                _isConnected.value = connectedEndpoints.isNotEmpty()
            } else {
                Log.w(TAG, "Nearby connection failed to $endpointId: ${result.status.statusCode}")
            }
        }

        override fun onDisconnected(endpointId: String) {
            Log.i(TAG, "Disconnected from Nearby endpoint $endpointId")
            connectedEndpoints.remove(endpointId)
            _isConnected.value = connectedEndpoints.isNotEmpty()
        }
    }

    fun start(localUserName: String) {
        localEndpointName = localUserName.ifBlank { "FiChat" }
        if (isStarted) return
        isStarted = true
        startAdvertising(localEndpointName)
        startDiscovery()
    }

    fun startAdvertising(localUserName: String) {
        localEndpointName = localUserName.ifBlank { "FiChat" }
        try {
            val options = AdvertisingOptions.Builder().setStrategy(Strategy.P2P_CLUSTER).build()
            connectionsClient.startAdvertising(
                localEndpointName,
                SERVICE_ID,
                connectionLifecycleCallback,
                options
            ).addOnFailureListener { e ->
                Log.w(TAG, "Nearby advertising unavailable: ${e.message}")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error starting Nearby advertising", e)
        }
    }

    fun startDiscovery() {
        try {
            val options = DiscoveryOptions.Builder().setStrategy(Strategy.P2P_CLUSTER).build()
            connectionsClient.startDiscovery(
                SERVICE_ID,
                object : EndpointDiscoveryCallback() {
                    override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
                        if (connectedEndpoints.containsKey(endpointId)) return
                        try {
                            connectionsClient.requestConnection(
                                localEndpointName,
                                endpointId,
                                connectionLifecycleCallback
                            ).addOnFailureListener { e ->
                                Log.d(TAG, "Nearby requestConnection skipped for $endpointId: ${e.message}")
                            }
                        } catch (e: Exception) {
                            Log.d(TAG, "Nearby requestConnection error for $endpointId", e)
                        }
                    }

                    override fun onEndpointLost(endpointId: String) {}
                },
                options
            ).addOnFailureListener { e ->
                Log.w(TAG, "Nearby discovery unavailable: ${e.message}")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error starting Nearby discovery", e)
        }
    }

    fun sendBytes(bytes: ByteArray): Boolean {
        val targets = connectedEndpoints.keys.toList()
        if (targets.isEmpty() || bytes.isEmpty()) return false
        return try {
            val payload = Payload.fromBytes(bytes)
            activePayloadDirections[payload.id] = true
            if (bytes.size > 1024) {
                _transferProgress.value = MeshTransferProgress(
                    progress = 0.05f,
                    transport = "Wi-Fi P2P",
                    isSending = true
                )
            }
            connectionsClient.sendPayload(targets, payload)
                .addOnFailureListener { e ->
                    Log.w(TAG, "Nearby sendBytes failed: ${e.message}")
                    activePayloadDirections.remove(payload.id)
                    if (activePayloadDirections.isEmpty()) _transferProgress.value = null
                }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error sending bytes via Nearby P2P", e)
            false
        }
    }

    fun sendFile(fileUri: Uri): Boolean {
        val targets = connectedEndpoints.keys.toList()
        if (targets.isEmpty()) return false
        return try {
            val pfd = context.contentResolver.openFileDescriptor(fileUri, "r") ?: return false
            val payload = Payload.fromFile(pfd)
            activePayloadDirections[payload.id] = true
            _transferProgress.value = MeshTransferProgress(
                progress = 0.05f,
                transport = "Wi-Fi P2P",
                isSending = true
            )
            connectionsClient.sendPayload(targets, payload)
                .addOnFailureListener {
                    activePayloadDirections.remove(payload.id)
                    if (activePayloadDirections.isEmpty()) _transferProgress.value = null
                }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error sending file via P2P", e)
            false
        }
    }

    fun stopAll() {
        isStarted = false
        try {
            connectionsClient.stopAdvertising()
            connectionsClient.stopDiscovery()
            connectionsClient.stopAllEndpoints()
        } catch (e: Exception) {
            Log.d(TAG, "Error stopping Nearby Connections", e)
        }
        connectedEndpoints.clear()
        activePayloadDirections.clear()
        _isConnected.value = false
        _transferProgress.value = null
    }
}
