package com.visentastudio.fichat.ui.tools

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

data class CheckInState(
    val targetEpochMs: Long = 0L,
    val intervalMinutes: Int = 60,
    val autoSos: Boolean = true
)

data class PackingItem(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val checked: Boolean = false
)

data class HikeLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val trailName: String,
    val distanceKm: Double,
    val maxElevationM: Int,
    val durationHours: Double,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class HikePlanResult(
    val ascentMinutes: Int,
    val roundTripMinutes: Int,
    val waterLiters: Double,
    val turnaroundHour: Int,
    val turnaroundMinute: Int,
    val exceedsSunset: Boolean
)

fun calculateHikePlan(
    distanceKm: Double,
    elevationGainM: Int,
    startHour: Int,
    sunsetHour: Int = 18,
    hotWeather: Boolean = false
): HikePlanResult {
    // Naismith's Rule: 5 km/h flat + 1 hour per 600 m ascent
    val safeDist = distanceKm.coerceAtLeast(0.1)
    val safeElev = elevationGainM.coerceAtLeast(0)
    val ascentHours = (safeDist / 4.5) + (safeElev / 600.0)
    val descentHours = (safeDist / 5.5) + (safeElev / 1800.0)
    val ascentMin = (ascentHours * 60.0).roundToInt().coerceAtLeast(10)
    val totalMin = ((ascentHours + descentHours) * 60.0).roundToInt().coerceAtLeast(20)

    val waterPerHour = if (hotWeather) 0.65 else 0.45
    val water = ((ascentHours + descentHours) * waterPerHour).coerceAtLeast(0.5)

    // Latest safe turnaround = sunset minus descent time (plus 30 min buffer)
    val descentMin = (descentHours * 60.0).roundToInt() + 30
    val sunsetTotalMin = (sunsetHour.coerceIn(12, 22)) * 60
    val turnTotalMin = (sunsetTotalMin - descentMin).coerceAtLeast(0)
    val startTotalMin = (startHour.coerceIn(0, 23)) * 60
    val exceeds = (startTotalMin + ascentMin) > turnTotalMin

    return HikePlanResult(
        ascentMinutes = ascentMin,
        roundTripMinutes = totalMin,
        waterLiters = water,
        turnaroundHour = turnTotalMin / 60,
        turnaroundMinute = turnTotalMin % 60,
        exceedsSunset = exceeds
    )
}

class HikingDataStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    init {
        ensureCheckInInitialized(prefs)
    }

    val checkInStateFlow: StateFlow<CheckInState> = _checkInStateFlow.asStateFlow()

    fun loadPackingItems(defaultLabels: List<String>): List<PackingItem> {
        val raw = prefs.getString(KEY_PACKING, null)
        if (raw.isNullOrBlank()) {
            return defaultLabels.map { PackingItem(label = it, checked = false) }
        }
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val label = obj.optString("label")
                    if (label.isNotBlank()) {
                        add(
                            PackingItem(
                                id = obj.optString("id", UUID.randomUUID().toString()),
                                label = label,
                                checked = obj.optBoolean("checked", false)
                            )
                        )
                    }
                }
            }
        }.getOrElse {
            defaultLabels.map { PackingItem(label = it, checked = false) }
        }
    }

    fun savePackingItems(items: List<PackingItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("label", item.label)
                    put("checked", item.checked)
                }
            )
        }
        prefs.edit().putString(KEY_PACKING, arr.toString()).apply()
    }

    fun loadHikeLogs(): List<HikeLogEntry> {
        val raw = prefs.getString(KEY_HIKE_LOGS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        HikeLogEntry(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            trailName = obj.optString("trail", ""),
                            distanceKm = obj.optDouble("dist", 0.0),
                            maxElevationM = obj.optInt("elev", 0),
                            durationHours = obj.optDouble("dur", 0.0),
                            notes = obj.optString("notes", ""),
                            createdAt = obj.optLong("ts", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveHikeLogs(entries: List<HikeLogEntry>) {
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("trail", e.trailName)
                    put("dist", e.distanceKm)
                    put("elev", e.maxElevationM)
                    put("dur", e.durationHours)
                    put("notes", e.notes)
                    put("ts", e.createdAt)
                }
            )
        }
        prefs.edit().putString(KEY_HIKE_LOGS, arr.toString()).apply()
    }

    fun loadCheckInTargetEpochMs(): Long = prefs.getLong(KEY_CHECKIN_TARGET, 0L)
    fun loadCheckInIntervalMinutes(): Int = prefs.getInt(KEY_CHECKIN_INTERVAL, 60)
    fun loadCheckInAutoSos(): Boolean = prefs.getBoolean(KEY_CHECKIN_AUTO_SOS, true)
    fun getLastFiredCheckInTarget(): Long = prefs.getLong(KEY_CHECKIN_LAST_FIRED, 0L)

    fun markCheckInFired(targetEpochMs: Long) {
        prefs.edit().putLong(KEY_CHECKIN_LAST_FIRED, targetEpochMs).apply()
    }

    fun saveCheckInState(targetEpochMs: Long, intervalMinutes: Int, autoSos: Boolean) {
        prefs.edit()
            .putLong(KEY_CHECKIN_TARGET, targetEpochMs)
            .putInt(KEY_CHECKIN_INTERVAL, intervalMinutes)
            .putBoolean(KEY_CHECKIN_AUTO_SOS, autoSos)
            .apply()
        _checkInStateFlow.value = CheckInState(targetEpochMs, intervalMinutes, autoSos)
        com.visentastudio.fichat.data.worker.BackgroundSafetyScheduler.syncCheckInWork(appContext, targetEpochMs)
    }

    fun clearAll() {
        prefs.edit().clear().apply()
        _checkInStateFlow.value = CheckInState()
        com.visentastudio.fichat.data.worker.BackgroundSafetyScheduler.cancelCheckInWork(appContext)
    }

    private companion object {
        const val PREFS_NAME = "fichat_hiking_tools"
        const val KEY_PACKING = "packing_items_json"
        const val KEY_HIKE_LOGS = "hike_logs_json"
        const val KEY_CHECKIN_TARGET = "checkin_target_ms"
        const val KEY_CHECKIN_INTERVAL = "checkin_interval_min"
        const val KEY_CHECKIN_AUTO_SOS = "checkin_auto_sos"
        const val KEY_CHECKIN_LAST_FIRED = "checkin_last_fired_ms"

        @Volatile
        private var checkInInitialized = false
        private val _checkInStateFlow = MutableStateFlow(CheckInState())

        private fun ensureCheckInInitialized(prefs: android.content.SharedPreferences) {
            if (checkInInitialized) return
            synchronized(this) {
                if (checkInInitialized) return
                _checkInStateFlow.value = CheckInState(
                    targetEpochMs = prefs.getLong(KEY_CHECKIN_TARGET, 0L),
                    intervalMinutes = prefs.getInt(KEY_CHECKIN_INTERVAL, 60),
                    autoSos = prefs.getBoolean(KEY_CHECKIN_AUTO_SOS, true)
                )
                checkInInitialized = true
            }
        }
    }
}

/**
 * Generates a penetrating ~3 kHz sine-wave emergency whistle on a background thread.
 * Supports Continuous and SOS (... --- ...) acoustic pulsing.
 */
class EmergencyWhistlePlayer {
    @Volatile
    private var isPlaying = false
    private var worker: Thread? = null

    fun start(sosPattern: Boolean, frequencyHz: Double = 3000.0) {
        stop()
        isPlaying = true
        worker = Thread {
            val sampleRate = 44100
            val unitSamples = (sampleRate * 0.08).toInt()
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(unitSamples * 2)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: run {
                isPlaying = false
                return@Thread
            }

            fun makeTone(durationMs: Int): ShortArray {
                val n = (sampleRate * durationMs) / 1000
                val out = ShortArray(n)
                val omega = 2.0 * PI * frequencyHz / sampleRate
                for (i in 0 until n) {
                    val env = when {
                        i < 80 -> i / 80.0
                        i > n - 80 -> (n - i) / 80.0
                        else -> 1.0
                    }
                    out[i] = (sin(i * omega) * env * Short.MAX_VALUE * 0.92).toInt().toShort()
                }
                return out
            }

            fun makeSilence(durationMs: Int): ShortArray =
                ShortArray((sampleRate * durationMs) / 1000)

            val dot = makeTone(160)
            val dash = makeTone(460)
            val gap = makeSilence(160)
            val wordGap = makeSilence(640)
            val continuous = makeTone(250)

            runCatching {
                track.play()
                while (isPlaying) {
                    if (sosPattern) {
                        val seq = listOf(dot, gap, dot, gap, dot, gap, dash, gap, dash, gap, dash, gap, dot, gap, dot, gap, dot, wordGap)
                        for (chunk in seq) {
                            if (!isPlaying) break
                            track.write(chunk, 0, chunk.size)
                        }
                    } else {
                        track.write(continuous, 0, continuous.size)
                    }
                }
            }
            runCatching {
                track.stop()
                track.release()
            }
        }.also { it.start() }
    }

    fun stop() {
        isPlaying = false
        worker?.interrupt()
        worker = null
    }
}
