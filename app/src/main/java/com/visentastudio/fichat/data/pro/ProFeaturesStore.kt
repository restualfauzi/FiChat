package com.visentastudio.fichat.data.pro

import android.content.Context
import android.content.Intent
import android.util.Xml
import androidx.core.content.FileProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.StringReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class MedicalProfile(
    val bloodType: String = "",
    val allergies: String = "",
    val emergencyContact: String = "",
    val customSosMessage: String = "",
    val includeInSos: Boolean = true
) {
    fun toCompactSosTag(): String {
        val parts = mutableListOf<String>()
        if (bloodType.isNotBlank()) parts.add("BT:${bloodType.trim()}")
        if (allergies.isNotBlank()) parts.add("ALG:${allergies.trim()}")
        if (emergencyContact.isNotBlank()) parts.add("EC:${emergencyContact.trim()}")
        if (customSosMessage.isNotBlank()) parts.add("MSG:${customSosMessage.trim()}")
        return parts.joinToString("|")
    }
}

data class SavedGpxRoute(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val pointCount: Int,
    val points: List<Pair<Double, Double>> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
)

data class RepeaterConfig(
    val enabled: Boolean = false,
    val intervalMinutes: Int = 15,
    val message: String = ""
)

class ProFeaturesStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    init {
        ensureFlowsInitialized(prefs)
    }

    private val appContext = context.applicationContext

    val lockedChatIdsFlow: StateFlow<Set<String>> = _lockedChatIdsFlow.asStateFlow()
    val proBadgeVisibleFlow: StateFlow<Boolean> = _proBadgeVisibleFlow.asStateFlow()
    val repeaterConfigFlow: StateFlow<RepeaterConfig> = _repeaterConfigFlow.asStateFlow()
    val gpxRoutesFlow: StateFlow<List<SavedGpxRoute>> = _gpxRoutesFlow.asStateFlow()

    // Medical ID & Custom SOS
    fun loadMedicalProfile(): MedicalProfile = MedicalProfile(
        bloodType = prefs.getString(KEY_BLOOD_TYPE, "").orEmpty(),
        allergies = prefs.getString(KEY_ALLERGIES, "").orEmpty(),
        emergencyContact = prefs.getString(KEY_EMERGENCY_CONTACT, "").orEmpty(),
        customSosMessage = prefs.getString(KEY_CUSTOM_SOS_MSG, "").orEmpty(),
        includeInSos = prefs.getBoolean(KEY_INCLUDE_MED_SOS, true)
    )

    fun saveMedicalProfile(profile: MedicalProfile) {
        prefs.edit()
            .putString(KEY_BLOOD_TYPE, profile.bloodType.trim())
            .putString(KEY_ALLERGIES, profile.allergies.trim())
            .putString(KEY_EMERGENCY_CONTACT, profile.emergencyContact.trim())
            .putString(KEY_CUSTOM_SOS_MSG, profile.customSosMessage.trim())
            .putBoolean(KEY_INCLUDE_MED_SOS, profile.includeInSos)
            .apply()
    }

    // Mesh Repeater & Scheduled Broadcast
    fun loadRepeaterConfig(): RepeaterConfig = RepeaterConfig(
        enabled = prefs.getBoolean(KEY_REPEATER_ENABLED, false),
        intervalMinutes = prefs.getInt(KEY_REPEATER_INTERVAL, 15).coerceIn(5, 120),
        message = prefs.getString(KEY_REPEATER_MSG, "").orEmpty()
    )

    fun saveRepeaterConfig(config: RepeaterConfig) {
        val clean = config.copy(
            intervalMinutes = config.intervalMinutes.coerceIn(5, 120),
            message = config.message.trim()
        )
        prefs.edit()
            .putBoolean(KEY_REPEATER_ENABLED, clean.enabled)
            .putInt(KEY_REPEATER_INTERVAL, clean.intervalMinutes)
            .putString(KEY_REPEATER_MSG, clean.message)
            .apply()
        _repeaterConfigFlow.value = clean
        com.visentastudio.fichat.data.worker.BackgroundSafetyScheduler.syncRepeaterWork(appContext, clean)
    }

    fun getLastRepeaterSentMs(): Long = prefs.getLong(KEY_REPEATER_LAST_SENT, 0L)

    fun markRepeaterSent(timestampMs: Long = System.currentTimeMillis()) {
        prefs.edit().putLong(KEY_REPEATER_LAST_SENT, timestampMs).apply()
    }

    // Chat Vault (Locked Chats)
    fun loadLockedChatIds(): Set<String> =
        prefs.getStringSet(KEY_LOCKED_CHATS, emptySet())?.toSet() ?: emptySet()

    fun toggleLockedChat(partnerId: String): Set<String> {
        val next = loadLockedChatIds().toMutableSet()
        if (!next.add(partnerId)) next.remove(partnerId)
        prefs.edit().putStringSet(KEY_LOCKED_CHATS, next).apply()
        val immutable = next.toSet()
        _lockedChatIdsFlow.value = immutable
        return immutable
    }

    fun isChatLocked(partnerId: String): Boolean = partnerId in loadLockedChatIds()

    // PRO Badge visibility
    fun isProBadgeVisible(): Boolean = prefs.getBoolean(KEY_PRO_BADGE, true)
    fun setProBadgeVisible(visible: Boolean) {
        prefs.edit().putBoolean(KEY_PRO_BADGE, visible).apply()
        _proBadgeVisibleFlow.value = visible
    }

    // Multi-Route GPX storage
    fun loadGpxRoutes(): List<SavedGpxRoute> {
        val raw = prefs.getString(KEY_GPX_ROUTES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val ptsArr = obj.optJSONArray("pts")
                    val pts = buildList {
                        if (ptsArr != null) {
                            for (j in 0 until ptsArr.length()) {
                                val pair = ptsArr.optJSONArray(j) ?: continue
                                add(pair.optDouble(0) to pair.optDouble(1))
                            }
                        }
                    }
                    add(
                        SavedGpxRoute(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            name = obj.optString("name", "Route"),
                            pointCount = obj.optInt("count", pts.size),
                            points = pts,
                            createdAt = obj.optLong("ts", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveGpxRoutes(routes: List<SavedGpxRoute>) {
        val arr = JSONArray()
        routes.forEach { route ->
            val ptsArr = JSONArray()
            route.points.take(500).forEach { (lat, lon) ->
                ptsArr.put(JSONArray().apply { put(lat); put(lon) })
            }
            arr.put(
                JSONObject().apply {
                    put("id", route.id)
                    put("name", route.name)
                    put("count", route.pointCount)
                    put("pts", ptsArr)
                    put("ts", route.createdAt)
                }
            )
        }
        prefs.edit().putString(KEY_GPX_ROUTES, arr.toString()).apply()
        _gpxRoutesFlow.value = routes
    }

    fun clearAll() {
        prefs.edit().clear().apply()
        _lockedChatIdsFlow.value = emptySet()
        _proBadgeVisibleFlow.value = true
        _repeaterConfigFlow.value = RepeaterConfig()
        _gpxRoutesFlow.value = emptyList()
        com.visentastudio.fichat.data.worker.BackgroundSafetyScheduler.cancelRepeaterWork(appContext)
    }

    companion object {
        private const val PREFS_NAME = "fichat_pro_features"
        private const val KEY_BLOOD_TYPE = "med_blood_type"
        private const val KEY_ALLERGIES = "med_allergies"
        private const val KEY_EMERGENCY_CONTACT = "med_emergency_contact"
        private const val KEY_CUSTOM_SOS_MSG = "med_custom_sos_msg"
        private const val KEY_INCLUDE_MED_SOS = "med_include_in_sos"
        private const val KEY_REPEATER_ENABLED = "repeater_enabled"
        private const val KEY_REPEATER_INTERVAL = "repeater_interval_min"
        private const val KEY_REPEATER_MSG = "repeater_msg"
        private const val KEY_LOCKED_CHATS = "vault_locked_chat_ids"
        private const val KEY_PRO_BADGE = "show_pro_badge"
        private const val KEY_GPX_ROUTES = "saved_gpx_routes_json"
        private const val KEY_REPEATER_LAST_SENT = "repeater_last_sent_ms"

        @Volatile
        private var flowsInitialized = false
        private val _lockedChatIdsFlow = MutableStateFlow<Set<String>>(emptySet())
        private val _proBadgeVisibleFlow = MutableStateFlow(true)
        private val _repeaterConfigFlow = MutableStateFlow(RepeaterConfig())
        private val _gpxRoutesFlow = MutableStateFlow<List<SavedGpxRoute>>(emptyList())

        private fun parseStoredGpxRoutes(raw: String?): List<SavedGpxRoute> {
            if (raw.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val ptsArr = obj.optJSONArray("pts")
                        val pts = buildList {
                            if (ptsArr != null) {
                                for (j in 0 until ptsArr.length()) {
                                    val pair = ptsArr.optJSONArray(j) ?: continue
                                    add(pair.optDouble(0) to pair.optDouble(1))
                                }
                            }
                        }
                        add(
                            SavedGpxRoute(
                                id = obj.optString("id", UUID.randomUUID().toString()),
                                name = obj.optString("name", "Route"),
                                pointCount = obj.optInt("count", pts.size),
                                points = pts,
                                createdAt = obj.optLong("ts", System.currentTimeMillis())
                            )
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }

        private fun ensureFlowsInitialized(prefs: android.content.SharedPreferences) {
            if (flowsInitialized) return
            synchronized(this) {
                if (flowsInitialized) return
                _lockedChatIdsFlow.value = prefs.getStringSet(KEY_LOCKED_CHATS, emptySet())?.toSet() ?: emptySet()
                _proBadgeVisibleFlow.value = prefs.getBoolean(KEY_PRO_BADGE, true)
                _repeaterConfigFlow.value = RepeaterConfig(
                    enabled = prefs.getBoolean(KEY_REPEATER_ENABLED, false),
                    intervalMinutes = prefs.getInt(KEY_REPEATER_INTERVAL, 15).coerceIn(5, 120),
                    message = prefs.getString(KEY_REPEATER_MSG, "").orEmpty()
                )
                _gpxRoutesFlow.value = parseStoredGpxRoutes(prefs.getString(KEY_GPX_ROUTES, null))
                flowsInitialized = true
            }
        }

        fun buildGpxXml(route: SavedGpxRoute): String {
            val safeName = route.name
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
            val timestamp = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date(route.createdAt))
            val sb = StringBuilder()
            sb.append("""<?xml version="1.0" encoding="UTF-8"?>""").append('\n')
            sb.append("""<gpx version="1.1" creator="FiChat Pro" xmlns="http://www.topografix.com/GPX/1/1">""").append('\n')
            sb.append("  <metadata><name>$safeName</name><time>$timestamp</time></metadata>\n")
            sb.append("  <trk><name>$safeName</name><trkseg>\n")
            route.points.forEach { (lat, lon) ->
                sb.append("    <trkpt lat=\"$lat\" lon=\"$lon\" />\n")
            }
            sb.append("  </trkseg></trk>\n")
            sb.append("</gpx>\n")
            return sb.toString()
        }

        fun parseGpxXml(xmlContent: String, fallbackName: String = "Imported Route"): SavedGpxRoute? {
            return runCatching {
                val parser = Xml.newPullParser()
                parser.setInput(StringReader(xmlContent))
                var name = fallbackName
                val points = mutableListOf<Pair<Double, Double>>()
                var event = parser.eventType
                var insideName = false
                while (event != XmlPullParser.END_DOCUMENT) {
                    when (event) {
                        XmlPullParser.START_TAG -> {
                            when (parser.name) {
                                "name" -> insideName = true
                                "trkpt", "wpt", "rtept" -> {
                                    val lat = parser.getAttributeValue(null, "lat")?.toDoubleOrNull()
                                    val lon = parser.getAttributeValue(null, "lon")?.toDoubleOrNull()
                                    if (lat != null && lon != null) {
                                        points.add(lat to lon)
                                    }
                                }
                            }
                        }
                        XmlPullParser.TEXT -> {
                            if (insideName && parser.text.isNotBlank() && name == fallbackName) {
                                name = parser.text.trim()
                            }
                        }
                        XmlPullParser.END_TAG -> {
                            if (parser.name == "name") insideName = false
                        }
                    }
                    event = parser.next()
                }
                if (points.isEmpty()) null
                else SavedGpxRoute(name = name, pointCount = points.size, points = points.take(500))
            }.getOrNull()
        }

        fun sharePlainText(context: Context, title: String, content: String) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, content)
            }
            val chooser = Intent.createChooser(intent, title).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(chooser) }
        }

        fun shareGpxFile(context: Context, routeName: String, xmlContent: String) {
            val safeFileBase = routeName
                .trim()
                .replace(Regex("[^a-zA-Z0-9._-]+"), "_")
                .trim('_', '.')
                .ifBlank { "fichat_route" }
                .take(48)
            val fileName = if (safeFileBase.endsWith(".gpx", ignoreCase = true)) safeFileBase else "$safeFileBase.gpx"

            val shared = runCatching {
                val dir = File(context.cacheDir, "gpx").apply { mkdirs() }
                val gpxFile = File(dir, fileName)
                gpxFile.writeText(xmlContent, Charsets.UTF_8)
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    gpxFile
                )
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/gpx+xml"
                    putExtra(Intent.EXTRA_SUBJECT, fileName)
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(intent, fileName).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(chooser)
            }.isSuccess

            if (!shared) {
                sharePlainText(context, fileName, xmlContent)
            }
        }
    }
}
