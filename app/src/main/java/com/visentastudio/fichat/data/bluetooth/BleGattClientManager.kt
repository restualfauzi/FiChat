package com.visentastudio.fichat.data.bluetooth

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothStatusCodes
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.visentastudio.fichat.domain.model.MeshTransferProgress
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean

object MeshBinaryProtocol {
    const val MAGIC: Byte = 0xF1.toByte()
    const val TYPE_DATA_FRAG: Byte = 0x01
    const val TYPE_NACK: Byte = 0x02
    const val DATA_HEADER_SIZE = 10 // magic(1) + type(1) + transferId(4) + seq(2) + total(2)
    const val NACK_HEADER_SIZE = 8  // magic(1) + type(1) + transferId(4) + count(2)

    fun encodeDataFragment(transferId: Int, seq: Int, total: Int, chunk: ByteArray): ByteArray {
        val buf = ByteBuffer.allocate(DATA_HEADER_SIZE + chunk.size)
        buf.put(MAGIC)
        buf.put(TYPE_DATA_FRAG)
        buf.putInt(transferId)
        buf.putShort(seq.toShort())
        buf.putShort(total.toShort())
        buf.put(chunk)
        return buf.array()
    }

    data class DecodedFragment(
        val transferId: Int,
        val seq: Int,
        val total: Int,
        val chunk: ByteArray
    )

    fun decodeDataFragment(bytes: ByteArray): DecodedFragment? {
        if (bytes.size <= DATA_HEADER_SIZE || bytes[0] != MAGIC || bytes[1] != TYPE_DATA_FRAG) return null
        val buf = ByteBuffer.wrap(bytes)
        buf.position(2)
        val transferId = buf.int
        val seq = buf.short.toInt() and 0xFFFF
        val total = buf.short.toInt() and 0xFFFF
        if (total <= 0 || seq >= total) return null
        val chunk = ByteArray(bytes.size - DATA_HEADER_SIZE)
        buf.get(chunk)
        return DecodedFragment(transferId, seq, total, chunk)
    }

    fun encodeNack(transferId: Int, missingSeqs: List<Int>): ByteArray {
        val limited = missingSeqs.take(20)
        val buf = ByteBuffer.allocate(NACK_HEADER_SIZE + limited.size * 2)
        buf.put(MAGIC)
        buf.put(TYPE_NACK)
        buf.putInt(transferId)
        buf.putShort(limited.size.toShort())
        limited.forEach { buf.putShort(it.toShort()) }
        return buf.array()
    }

    fun decodeNack(bytes: ByteArray): Pair<Int, List<Int>>? {
        if (bytes.size < NACK_HEADER_SIZE || bytes[0] != MAGIC || bytes[1] != TYPE_NACK) return null
        val buf = ByteBuffer.wrap(bytes)
        buf.position(2)
        val transferId = buf.int
        val count = buf.short.toInt() and 0xFFFF
        if (bytes.size < NACK_HEADER_SIZE + count * 2) return null
        val missing = ArrayList<Int>(count)
        for (i in 0 until count) {
            missing.add(buf.short.toInt() and 0xFFFF)
        }
        return transferId to missing
    }
}

class BleGattClientManager(private val context: Context) {

    private data class QueuedPacket(
        val payload: ByteArray,
        val enqueuedAt: Long = System.currentTimeMillis()
    )

    private data class OutgoingTransfer(
        val transferId: Int,
        val total: Int,
        val fragments: Array<ByteArray>,
        val createdAt: Long = System.currentTimeMillis()
    )

    private data class WriteJob(
        val packet: ByteArray,
        val transferId: Int = 0,
        val seq: Int = 0,
        val total: Int = 1
    )

    private val random = SecureRandom()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val connectedGatts = ConcurrentHashMap<String, BluetoothGatt>()
    private val readyAddresses = ConcurrentHashMap.newKeySet<String>()
    private val mtuByAddress = ConcurrentHashMap<String, Int>()
    private val writeQueues = ConcurrentHashMap<String, ConcurrentLinkedQueue<WriteJob>>()
    private val writingInFlight = ConcurrentHashMap<String, AtomicBoolean>()
    private val writeTimeouts = ConcurrentHashMap<String, Runnable>()
    private val highPriorityAddresses = ConcurrentHashMap.newKeySet<String>()
    private val recentPendingPackets = ConcurrentLinkedQueue<QueuedPacket>()
    private val sentTransfersCache = ConcurrentHashMap<Int, OutgoingTransfer>()

    private val _transferProgress = MutableStateFlow<MeshTransferProgress?>(null)
    val transferProgress: StateFlow<MeshTransferProgress?> = _transferProgress.asStateFlow()

    companion object {
        private const val TAG = "BleGattClientManager"
        private const val DEFAULT_MTU = 23
        private const val REQUESTED_MTU = 512
        private const val WRITE_TIMEOUT_MS = 320L
        private const val PENDING_PACKET_TTL_MS = 12_000L
        private const val MAX_PENDING_PACKETS = 12
        private const val SENT_CACHE_TTL_MS = 30_000L
        private const val MAX_SENT_CACHE = 16
    }

    fun connectToDevice(device: BluetoothDevice) {
        val address = device.address ?: return
        if (connectedGatts.containsKey(address)) return

        try {
            val callback = object : BluetoothGattCallback() {
                override fun onConnectionStateChange(gatt: BluetoothGatt?, status: Int, newState: Int) {
                    if (newState == BluetoothProfile.STATE_CONNECTED && gatt != null) {
                        Log.i(TAG, "GATT Client connected to $address")
                        requestHighSpeedPhy(gatt)
                        try {
                            gatt.discoverServices()
                        } catch (e: SecurityException) {
                            Log.e(TAG, "SecurityException discovering services", e)
                        }
                    } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                        Log.i(TAG, "GATT Client disconnected from $address")
                        cleanupAddress(address, gatt)
                    }
                }

                override fun onServicesDiscovered(gatt: BluetoothGatt?, status: Int) {
                    if (status == BluetoothGatt.GATT_SUCCESS && gatt != null) {
                        Log.i(TAG, "GATT Services discovered on $address")
                        val service = gatt.getService(BleGattServerManager.FICHAT_SERVICE_UUID)
                        val characteristic = service?.getCharacteristic(BleGattServerManager.FICHAT_CHARACTERISTIC_UUID)
                        if (characteristic != null) {
                            readyAddresses.add(address)
                            requestHighSpeedPhy(gatt)
                            try {
                                val mtuRequested = gatt.requestMtu(REQUESTED_MTU)
                                if (!mtuRequested) {
                                    flushPendingPacketsTo(address, gatt)
                                } else {
                                    mainHandler.postDelayed({
                                        if (readyAddresses.contains(address)) {
                                            flushPendingPacketsTo(address, gatt)
                                        }
                                    }, 700L)
                                }
                            } catch (_: SecurityException) {
                                flushPendingPacketsTo(address, gatt)
                            }
                        }
                    }
                }

                override fun onMtuChanged(gatt: BluetoothGatt?, mtu: Int, status: Int) {
                    if (status == BluetoothGatt.GATT_SUCCESS && gatt != null) {
                        mtuByAddress[address] = mtu.coerceAtLeast(DEFAULT_MTU)
                        Log.i(TAG, "MTU changed to $mtu for $address")
                    }
                    if (gatt != null && readyAddresses.contains(address)) {
                        requestHighSpeedPhy(gatt)
                        flushPendingPacketsTo(address, gatt)
                    }
                }

                override fun onCharacteristicWrite(
                    gatt: BluetoothGatt?,
                    characteristic: BluetoothGattCharacteristic?,
                    status: Int
                ) {
                    if (status != BluetoothGatt.GATT_SUCCESS) {
                        Log.w(TAG, "GATT write failed (status=$status) to $address")
                    }
                    finishCurrentWriteAndPump(address)
                }
            }

            val gatt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                device.connectGatt(context, false, callback, BluetoothDevice.TRANSPORT_LE)
            } else {
                device.connectGatt(context, false, callback)
            }
            if (gatt != null) {
                connectedGatts[address] = gatt
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException connecting GATT client", e)
        } catch (e: Exception) {
            Log.e(TAG, "Error connecting GATT client", e)
        }
    }

    private fun requestHighSpeedPhy(gatt: BluetoothGatt) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                gatt.setPreferredPhy(
                    BluetoothDevice.PHY_LE_2M_MASK,
                    BluetoothDevice.PHY_LE_2M_MASK,
                    BluetoothDevice.PHY_OPTION_NO_PREFERRED
                )
            } catch (_: SecurityException) {
            } catch (_: Throwable) {}
        }
    }

    private fun setHighPriority(address: String, gatt: BluetoothGatt, enable: Boolean) {
        try {
            if (enable && highPriorityAddresses.add(address)) {
                gatt.requestConnectionPriority(BluetoothGatt.CONNECTION_PRIORITY_HIGH)
            } else if (!enable && highPriorityAddresses.remove(address)) {
                gatt.requestConnectionPriority(BluetoothGatt.CONNECTION_PRIORITY_BALANCED)
            }
        } catch (_: SecurityException) {
        } catch (_: Throwable) {}
    }

    fun broadcastPacket(payload: ByteArray) {
        if (payload.isEmpty()) return

        pruneExpiredPendingPackets()
        pruneSentTransfersCache()

        var sentToAny = false
        connectedGatts.forEach { (address, gatt) ->
            if (readyAddresses.contains(address)) {
                enqueuePacketForAddress(address, gatt, payload)
                sentToAny = true
            }
        }

        if (!sentToAny || connectedGatts.size > readyAddresses.size) {
            recentPendingPackets.offer(QueuedPacket(payload))
            while (recentPendingPackets.size > MAX_PENDING_PACKETS) {
                recentPendingPackets.poll()
            }
        }
    }

    fun sendControlPacket(controlPacket: ByteArray) {
        if (controlPacket.isEmpty()) return
        connectedGatts.forEach { (address, gatt) ->
            if (readyAddresses.contains(address)) {
                val queue = writeQueues.getOrPut(address) { ConcurrentLinkedQueue() }
                queue.offer(WriteJob(controlPacket))
                pumpQueue(address, gatt)
            }
        }
    }

    /**
     * Retransmits only the specific fragments requested by a receiver's binary NACK packet.
     */
    fun handleNack(transferId: Int, missingSeqs: List<Int>) {
        val transfer = sentTransfersCache[transferId] ?: return
        val targets = missingSeqs.filter { it in 0 until transfer.total }
        if (targets.isEmpty()) return

        Log.d(TAG, "Retransmitting ${targets.size}/${transfer.total} missing fragments for transfer=$transferId")
        connectedGatts.forEach { (address, gatt) ->
            if (readyAddresses.contains(address)) {
                setHighPriority(address, gatt, true)
                val queue = writeQueues.getOrPut(address) { ConcurrentLinkedQueue() }
                targets.forEach { seq ->
                    queue.offer(WriteJob(transfer.fragments[seq], transferId, seq, transfer.total))
                }
                pumpQueue(address, gatt)
            }
        }
    }

    private fun pruneExpiredPendingPackets() {
        val cutoff = System.currentTimeMillis() - PENDING_PACKET_TTL_MS
        while (true) {
            val head = recentPendingPackets.peek() ?: break
            if (head.enqueuedAt < cutoff) {
                recentPendingPackets.poll()
            } else {
                break
            }
        }
    }

    private fun pruneSentTransfersCache() {
        val cutoff = System.currentTimeMillis() - SENT_CACHE_TTL_MS
        sentTransfersCache.entries.removeIf { it.value.createdAt < cutoff }
        if (sentTransfersCache.size > MAX_SENT_CACHE) {
            val oldest = sentTransfersCache.entries.minByOrNull { it.value.createdAt }?.key
            if (oldest != null) sentTransfersCache.remove(oldest)
        }
    }

    private fun flushPendingPacketsTo(address: String, gatt: BluetoothGatt) {
        pruneExpiredPendingPackets()
        if (recentPendingPackets.isEmpty()) return
        recentPendingPackets.forEach { packet ->
            enqueuePacketForAddress(address, gatt, packet.payload)
        }
    }

    private fun enqueuePacketForAddress(address: String, gatt: BluetoothGatt, payload: ByteArray) {
        val mtu = mtuByAddress[address] ?: DEFAULT_MTU
        val maxAttPayload = (mtu - 3).coerceAtLeast(20)
        val queue = writeQueues.getOrPut(address) { ConcurrentLinkedQueue() }

        if (payload.size <= maxAttPayload) {
            queue.offer(WriteJob(payload))
        } else {
            // Raw binary framing: only 10 bytes header overhead, 0% Base64 expansion!
            val rawChunkSize = (maxAttPayload - MeshBinaryProtocol.DATA_HEADER_SIZE).coerceAtLeast(10)
            val transferId = random.nextInt()
            val totalChunks = (payload.size + rawChunkSize - 1) / rawChunkSize
            val fragmentArray = Array(totalChunks) { ByteArray(0) }

            setHighPriority(address, gatt, true)

            for (i in 0 until totalChunks) {
                val start = i * rawChunkSize
                val end = minOf(start + rawChunkSize, payload.size)
                val chunkBytes = payload.copyOfRange(start, end)
                val fragPacket = MeshBinaryProtocol.encodeDataFragment(transferId, i, totalChunks, chunkBytes)
                fragmentArray[i] = fragPacket
                queue.offer(WriteJob(fragPacket, transferId, i, totalChunks))
            }

            sentTransfersCache[transferId] = OutgoingTransfer(
                transferId = transferId,
                total = totalChunks,
                fragments = fragmentArray
            )
            _transferProgress.value = MeshTransferProgress(
                progress = 0.02f,
                transport = "BLE 2M",
                isSending = true
            )
        }

        pumpQueue(address, gatt)
    }

    private fun pumpQueue(address: String, gatt: BluetoothGatt) {
        val inFlight = writingInFlight.getOrPut(address) { AtomicBoolean(false) }
        if (!inFlight.compareAndSet(false, true)) return

        val queue = writeQueues[address]
        val nextJob = queue?.poll()
        if (nextJob == null) {
            inFlight.set(false)
            setHighPriority(address, gatt, false)
            if (writeQueues.values.all { it.isEmpty() }) {
                _transferProgress.value = null
            }
            return
        }

        val service = gatt.getService(BleGattServerManager.FICHAT_SERVICE_UUID)
        val characteristic = service?.getCharacteristic(BleGattServerManager.FICHAT_CHARACTERISTIC_UUID)
        if (characteristic == null) {
            queue.clear()
            inFlight.set(false)
            setHighPriority(address, gatt, false)
            _transferProgress.value = null
            return
        }

        if (nextJob.total > 1) {
            _transferProgress.value = MeshTransferProgress(
                progress = ((nextJob.seq + 1).toFloat() / nextJob.total.toFloat()).coerceIn(0f, 1f),
                transport = "BLE 2M",
                isSending = true
            )
        }

        val writeType = if (
            (characteristic.properties and BluetoothGattCharacteristic.PROPERTY_WRITE) != 0
        ) {
            BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
        } else {
            BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
        }

        val started = writeSingleGattPacket(gatt, characteristic, nextJob.packet, writeType)
        if (!started) {
            Log.w(TAG, "GATT writeCharacteristic did not start for $address (size=${nextJob.packet.size})")
            mainHandler.postDelayed({ finishCurrentWriteAndPump(address) }, 60L)
            return
        }

        val timeoutRunnable = Runnable { finishCurrentWriteAndPump(address) }
        writeTimeouts[address]?.let { mainHandler.removeCallbacks(it) }
        writeTimeouts[address] = timeoutRunnable
        mainHandler.postDelayed(timeoutRunnable, WRITE_TIMEOUT_MS)
    }

    private fun finishCurrentWriteAndPump(address: String) {
        writeTimeouts.remove(address)?.let { mainHandler.removeCallbacks(it) }
        writingInFlight[address]?.set(false)
        val gatt = connectedGatts[address] ?: return
        if (readyAddresses.contains(address)) {
            mainHandler.post { pumpQueue(address, gatt) }
        }
    }

    private fun writeSingleGattPacket(
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
        payload: ByteArray,
        writeType: Int
    ): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                gatt.writeCharacteristic(characteristic, payload, writeType) == BluetoothStatusCodes.SUCCESS
            } else {
                @Suppress("DEPRECATION")
                characteristic.value = payload
                @Suppress("DEPRECATION")
                characteristic.writeType = writeType
                @Suppress("DEPRECATION")
                gatt.writeCharacteristic(characteristic)
            }
        } catch (_: SecurityException) {
            false
        } catch (e: Exception) {
            Log.e(TAG, "Error writing single GATT packet", e)
            false
        }
    }

    private fun cleanupAddress(address: String, gatt: BluetoothGatt?) {
        writeTimeouts.remove(address)?.let { mainHandler.removeCallbacks(it) }
        readyAddresses.remove(address)
        mtuByAddress.remove(address)
        writeQueues.remove(address)
        writingInFlight.remove(address)
        highPriorityAddresses.remove(address)
        connectedGatts.remove(address)
        if (writeQueues.values.all { it.isEmpty() }) {
            _transferProgress.value = null
        }
        try {
            gatt?.close()
        } catch (_: Exception) {}
    }

    fun disconnectAll() {
        writeTimeouts.values.forEach { mainHandler.removeCallbacks(it) }
        writeTimeouts.clear()
        connectedGatts.forEach { (_, gatt) ->
            try {
                gatt.disconnect()
                gatt.close()
            } catch (_: SecurityException) {
            } catch (_: Exception) {}
        }
        connectedGatts.clear()
        readyAddresses.clear()
        mtuByAddress.clear()
        writeQueues.clear()
        writingInFlight.clear()
        highPriorityAddresses.clear()
        recentPendingPackets.clear()
        sentTransfersCache.clear()
        _transferProgress.value = null
    }
}
