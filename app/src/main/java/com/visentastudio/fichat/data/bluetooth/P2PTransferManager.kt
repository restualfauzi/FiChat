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
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

class P2PTransferManager(private val context: Context) {

    companion object {
        private const val SERVICE_ID = "com.visentastudio.fichat.p2p"
        private const val TAG = "P2PTransferManager"
    }

    private val connectionsClient = Nearby.getConnectionsClient(context)
    private var activeEndpointId: String? = null

    private val _receivedFiles = MutableSharedFlow<Pair<String, Uri>>()
    val receivedFiles: SharedFlow<Pair<String, Uri>> = _receivedFiles.asSharedFlow()

    private val payloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            if (payload.type == Payload.Type.FILE) {
                val fileUri = payload.asFile()?.asUri()
                if (fileUri != null) {
                    Log.i(TAG, "File received from $endpointId: $fileUri")
                    _receivedFiles.tryEmit(Pair(endpointId, fileUri))
                }
            } else if (payload.type == Payload.Type.BYTES) {
                Log.i(TAG, "Bytes payload received from $endpointId")
            }
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {
            if (update.status == PayloadTransferUpdate.Status.SUCCESS) {
                Log.i(TAG, "Transfer success to/from $endpointId")
            }
        }
    }

    private val connectionLifecycleCallback = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, connectionInfo: ConnectionInfo) {
            // Automatically accept connection for background P2P mesh transfer
            connectionsClient.acceptConnection(endpointId, payloadCallback)
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            if (result.status.isSuccess) {
                Log.i(TAG, "Connected to $endpointId")
                activeEndpointId = endpointId
            } else {
                Log.w(TAG, "Connection failed to $endpointId")
            }
        }

        override fun onDisconnected(endpointId: String) {
            Log.i(TAG, "Disconnected from $endpointId")
            if (activeEndpointId == endpointId) {
                activeEndpointId = null
            }
        }
    }

    fun startAdvertising(localUserName: String) {
        val options = AdvertisingOptions.Builder().setStrategy(Strategy.P2P_CLUSTER).build()
        connectionsClient.startAdvertising(
            localUserName,
            SERVICE_ID,
            connectionLifecycleCallback,
            options
        )
    }

    fun startDiscovery() {
        val options = DiscoveryOptions.Builder().setStrategy(Strategy.P2P_CLUSTER).build()
        connectionsClient.startDiscovery(
            SERVICE_ID,
            object : EndpointDiscoveryCallback() {
                override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
                    connectionsClient.requestConnection(
                        info.endpointName,
                        endpointId,
                        connectionLifecycleCallback
                    )
                }

                override fun onEndpointLost(endpointId: String) {}
            },
            options
        )
    }

    fun sendFile(fileUri: Uri): Boolean {
        val endpoint = activeEndpointId ?: return false
        return try {
            val payload = Payload.fromFile(context.contentResolver.openFileDescriptor(fileUri, "r")!!)
            connectionsClient.sendPayload(endpoint, payload)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error sending file via P2P", e)
            false
        }
    }

    fun stopAll() {
        connectionsClient.stopAdvertising()
        connectionsClient.stopDiscovery()
        connectionsClient.stopAllEndpoints()
    }
}
