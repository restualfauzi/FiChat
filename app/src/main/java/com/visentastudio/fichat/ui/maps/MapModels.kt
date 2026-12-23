package com.visentastudio.fichat.ui.maps

import android.content.Context
import com.visentastudio.fichat.domain.model.MeshDevice
import org.json.JSONArray
import org.json.JSONObject
import org.osmdroid.util.GeoPoint
import java.util.UUID

enum class WaypointCategory(val key: String) {
    CAMP("camp"),
    WATER("water"),
    MEETING("meeting"),
    POST("post"),
    DANGER("danger");

    companion object {
        fun fromKey(key: String?): WaypointCategory {
            return entries.firstOrNull { it.key == key } ?: MEETING
        }
    }
}

data class MapWaypoint(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val note: String = "",
    val latitude: Double,
    val longitude: Double,
    val category: WaypointCategory = WaypointCategory.MEETING,
    val createdAt: Long = System.currentTimeMillis()
)

data class TrackPoint(
    val latitude: Double,
    val longitude: Double,
    val timestamp: Long = System.currentTimeMillis()
)

data class SosPin(
    val id: String,
    val senderId: String,
    val senderName: String,
    val latitude: Double,
    val longitude: Double,
    val timestamp: Long,
    val batteryPercent: String? = null,
    val isCloud: Boolean = false
)

enum class MapFilterLayer {
    ALL,
    MESH,
    CLOUD,
    SOS,
    WAYPOINT
}

enum class MapTileStyle {
    STANDARD,
    TOPO
}

sealed interface SelectedMapItem {
    data class UserNode(val device: MeshDevice) : SelectedMapItem
    data class Waypoint(val waypoint: MapWaypoint) : SelectedMapItem
    data class Sos(val sos: SosPin) : SelectedMapItem
}

fun computeTrackDistanceKm(points: List<TrackPoint>): Double {
    if (points.size < 2) return 0.0
    var totalMeters = 0.0
    for (i in 1 until points.size) {
        val prev = GeoPoint(points[i - 1].latitude, points[i - 1].longitude)
        val curr = GeoPoint(points[i].latitude, points[i].longitude)
        totalMeters += prev.distanceToAsDouble(curr)
    }
    return totalMeters / 1000.0
}

class MapOfflineStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadWaypoints(): List<MapWaypoint> {
        val raw = prefs.getString(KEY_WAYPOINTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        MapWaypoint(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            name = obj.optString("name", ""),
                            note = obj.optString("note", ""),
                            latitude = obj.optDouble("lat", 0.0),
                            longitude = obj.optDouble("lon", 0.0),
                            category = WaypointCategory.fromKey(obj.optString("cat")),
                            createdAt = obj.optLong("ts", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveWaypoints(waypoints: List<MapWaypoint>) {
        val arr = JSONArray()
        waypoints.forEach { wp ->
            arr.put(
                JSONObject().apply {
                    put("id", wp.id)
                    put("name", wp.name)
                    put("note", wp.note)
                    put("lat", wp.latitude)
                    put("lon", wp.longitude)
                    put("cat", wp.category.key)
                    put("ts", wp.createdAt)
                }
            )
        }
        prefs.edit().putString(KEY_WAYPOINTS, arr.toString()).apply()
    }

    fun loadTrackPoints(): List<TrackPoint> {
        val raw = prefs.getString(KEY_TRACK_POINTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        TrackPoint(
                            latitude = obj.optDouble("lat", 0.0),
                            longitude = obj.optDouble("lon", 0.0),
                            timestamp = obj.optLong("ts", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveTrackPoints(points: List<TrackPoint>) {
        // Cap track history at 1,500 points to keep storage lightweight
        val trimmed = if (points.size > MAX_TRACK_POINTS) points.takeLast(MAX_TRACK_POINTS) else points
        val arr = JSONArray()
        trimmed.forEach { pt ->
            arr.put(
                JSONObject().apply {
                    put("lat", pt.latitude)
                    put("lon", pt.longitude)
                    put("ts", pt.timestamp)
                }
            )
        }
        prefs.edit().putString(KEY_TRACK_POINTS, arr.toString()).apply()
    }

    fun loadIsRecordingTrack(): Boolean = prefs.getBoolean(KEY_RECORDING_TRACK, false)

    fun saveIsRecordingTrack(recording: Boolean) {
        prefs.edit().putBoolean(KEY_RECORDING_TRACK, recording).apply()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val PREFS_NAME = "fichat_map_offline"
        const val KEY_WAYPOINTS = "waypoints_json"
        const val KEY_TRACK_POINTS = "track_points_json"
        const val KEY_RECORDING_TRACK = "recording_track"
        const val MAX_TRACK_POINTS = 1500
    }
}
