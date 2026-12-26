package com.visentastudio.fichat.ui.maps

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import com.visentastudio.fichat.ui.components.AnimatedStatusText
import com.visentastudio.fichat.ui.components.bounceClick
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.ShareLocation
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.visentastudio.fichat.R
import com.visentastudio.fichat.domain.model.MeshDevice
import com.visentastudio.fichat.domain.model.MeshMessage
import com.visentastudio.fichat.domain.model.MessageType
import com.visentastudio.fichat.ui.components.MeshStatusDot
import com.visentastudio.fichat.ui.localization.LocalAppStrings
import com.visentastudio.fichat.ui.localization.LocalMapExtraStrings
import com.visentastudio.fichat.ui.theme.FiBackground
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiTypography
import com.visentastudio.fichat.ui.theme.IosSystemBlue
import com.visentastudio.fichat.ui.theme.IosSystemRed
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import org.osmdroid.views.overlay.Polyline
import java.util.Locale

private val DEFAULT_CENTER = GeoPoint(-6.2088, 106.8456)
private const val ACTIVE_CUTOFF_MS = 30 * 60 * 1000L
private const val SOS_CUTOFF_MS = 6 * 60 * 60 * 1000L
private const val MIN_TRACK_STEP_METERS = 5.0

private fun extractCoords(msg: MeshMessage): Pair<Double, Double>? {
    var lat = msg.latitude
    var lon = msg.longitude
    if (lat == null || lon == null) {
        val parts = msg.content.split("|")
        lat = parts.find { it.startsWith("LAT:") }?.removePrefix("LAT:")?.toDoubleOrNull()
        lon = parts.find { it.startsWith("LON:") }?.removePrefix("LON:")?.toDoubleOrNull()
    }
    return if (lat != null && lon != null && lat != 0.0 && lon != 0.0) lat to lon else null
}

private fun extractBattery(msg: MeshMessage): String? =
    msg.content.split("|").find { it.startsWith("BATTERY:") }?.removePrefix("BATTERY:")

private fun getBatteryPercent(context: Context): Int? = runCatching {
    val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
    bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).takeIf { it in 0..100 }
}.getOrNull()

@Composable
fun MapsScreen(
    viewModel: MapsViewModel,
    onNavigateToPrivateChat: (String, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
    onNavbarVisibilityChange: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val ms = LocalMapExtraStrings.current

    val connectedDevices by viewModel.connectedDevices.collectAsState()
    val localMessages by viewModel.localMessages.collectAsState()
    val cloudUsers by viewModel.cloudUsers.collectAsState()
    val cloudMessages by viewModel.cloudMessages.collectAsState()
    val meshStatus by viewModel.meshStatus.collectAsState()
    val userLocation by viewModel.userLocation.collectAsState()
    val showOnMapEnabled by viewModel.showOnMapEnabled.collectAsState()
    val currentUserId by viewModel.currentUserId.collectAsState()
    val currentAuthUid by viewModel.currentAuthUid.collectAsState()

    val offlineStore = remember(context) { MapOfflineStore(context) }
    val proStore = remember(context) { com.visentastudio.fichat.data.pro.ProFeaturesStore(context) }
    val gpxRoutes by proStore.gpxRoutesFlow.collectAsState()
    val pendingFocusPoint by viewModel.pendingFocusPoint.collectAsState()
    var waypoints by remember { mutableStateOf(offlineStore.loadWaypoints()) }
    var trackPoints by remember { mutableStateOf(offlineStore.loadTrackPoints()) }
    var isRecordingTrack by remember { mutableStateOf(offlineStore.loadIsRecordingTrack()) }

    var activeFilter by remember { mutableStateOf(MapFilterLayer.ALL) }
    var tileStyle by remember { mutableStateOf(MapTileStyle.STANDARD) }
    var selectedItem by remember { mutableStateOf<SelectedMapItem?>(null) }
    var pendingWaypointCoord by remember { mutableStateOf<GeoPoint?>(null) }
    var showWaypointsList by remember { mutableStateOf(false) }
    var showOfflineCacheDialog by remember { mutableStateOf(false) }
    var showSosConfirmDialog by remember { mutableStateOf(false) }
    var hasCenteredInitially by remember { mutableStateOf(false) }
    var mapViewRef by remember { mutableStateOf<MapView?>(null) }
    var isBottomToolsExpanded by remember { mutableStateOf(false) }
    var isCleanView by remember { mutableStateOf(false) }

    LaunchedEffect(isCleanView) {
        onNavbarVisibilityChange(!isCleanView)
    }
    DisposableEffect(Unit) {
        onDispose { onNavbarVisibilityChange(true) }
    }

    LaunchedEffect(pendingFocusPoint, mapViewRef) {
        val target = pendingFocusPoint ?: return@LaunchedEffect
        val mv = mapViewRef ?: return@LaunchedEffect
        hasCenteredInitially = true
        activeFilter = MapFilterLayer.ALL
        mv.controller.animateTo(target, 16.5, 900L)
        viewModel.consumePendingFocusPoint()
    }

    val activeCenter = userLocation ?: DEFAULT_CENTER

    val allActiveDevices = remember(connectedDevices, cloudUsers, cloudMessages, currentUserId, currentAuthUid) {
        val myIds = buildSet {
            val local = currentUserId.trim()
            val auth = currentAuthUid.orEmpty().trim()
            if (local.isNotBlank()) {
                add(local)
                val shortLocal = com.visentastudio.fichat.domain.model.formatDisplayUid(local)
                if (shortLocal != "FC-00000000") add(shortLocal)
            }
            if (auth.isNotBlank()) {
                add(auth)
                val shortAuth = com.visentastudio.fichat.domain.model.formatDisplayUid(auth)
                if (shortAuth != "FC-00000000") add(shortAuth)
            }
        }
        fun isSelf(id: String): Boolean {
            val clean = id.trim()
            if (clean.isBlank() || myIds.isEmpty()) return false
            if (clean in myIds) return true
            val shortClean = com.visentastudio.fichat.domain.model.formatDisplayUid(clean)
            return shortClean != "FC-00000000" && shortClean in myIds
        }

        val map = LinkedHashMap<String, MeshDevice>()
        val now = System.currentTimeMillis()
        connectedDevices.forEach { dev ->
            if (dev.isConnected && dev.id.isNotBlank() && !isSelf(dev.id)) {
                map[dev.id.trim()] = dev
            }
        }
        cloudUsers.forEach { user ->
            if ((now - user.lastSeen) <= ACTIVE_CUTOFF_MS && user.id.isNotBlank() && !isSelf(user.id)) {
                val key = user.id.trim()
                val existing = map[key]
                map[key] = if (existing == null) user else existing.copy(
                    isCloud = true,
                    isLocationHidden = user.isLocationHidden,
                    latitude = if (user.isLocationHidden) null else (user.latitude ?: existing.latitude),
                    longitude = if (user.isLocationHidden) null else (user.longitude ?: existing.longitude),
                    photoUrl = user.photoUrl?.takeIf { it.isNotBlank() } ?: existing.photoUrl
                )
            }
        }
        cloudMessages.forEach { msg ->
            val senderId = msg.senderId.trim()
            if ((now - msg.timestamp) <= ACTIVE_CUTOFF_MS && senderId.isNotBlank() && !isSelf(senderId)) {
                val coords = extractCoords(msg)
                val existing = map[senderId]
                if (existing == null) {
                    map[senderId] = MeshDevice(
                        id = senderId,
                        name = msg.senderName,
                        rssi = -50,
                        distanceKm = 0.0,
                        latitude = coords?.first,
                        longitude = coords?.second,
                        isConnected = true,
                        lastSeen = msg.timestamp,
                        isMesh = false,
                        isCloud = true,
                        photoUrl = msg.senderPhotoUrl
                    )
                } else if (coords != null && !existing.isLocationHidden) {
                    map[senderId] = existing.copy(
                        latitude = coords.first,
                        longitude = coords.second,
                        isCloud = true,
                        photoUrl = msg.senderPhotoUrl?.takeIf { it.isNotBlank() } ?: existing.photoUrl
                    )
                }
            }
        }
        map.values.toList()
    }

    val sosPins = remember(localMessages, cloudMessages) {
        val now = System.currentTimeMillis()
        val bySender = LinkedHashMap<String, SosPin>()
        (localMessages.map { it to false } + cloudMessages.map { it to true })
            .sortedByDescending { it.first.timestamp }
            .forEach { (msg, isCloud) ->
                val isSos = msg.type == MessageType.SOS_BEACON || msg.isCriticalSos
                if (isSos && (now - msg.timestamp) <= SOS_CUTOFF_MS) {
                    val coords = extractCoords(msg) ?: return@forEach
                    val key = msg.senderId.ifBlank { msg.id }
                    if (key !in bySender) {
                        bySender[key] = SosPin(
                            id = msg.id,
                            senderId = msg.senderId,
                            senderName = msg.senderName,
                            latitude = coords.first,
                            longitude = coords.second,
                            timestamp = msg.timestamp,
                            batteryPercent = extractBattery(msg),
                            isCloud = isCloud
                        )
                    }
                }
            }
        bySender.values.toList()
    }

    val trackDistanceKm = remember(trackPoints) { computeTrackDistanceKm(trackPoints) }

    // Append breadcrumb track points when recording is active
    LaunchedEffect(userLocation, isRecordingTrack) {
        val loc = userLocation ?: return@LaunchedEffect
        if (!hasCenteredInitially) {
            mapViewRef?.controller?.animateTo(loc)
            hasCenteredInitially = true
        }
        if (isRecordingTrack) {
            val last = trackPoints.lastOrNull()
            val shouldAppend = last == null ||
                GeoPoint(last.latitude, last.longitude).distanceToAsDouble(loc) >= MIN_TRACK_STEP_METERS
            if (shouldAppend) {
                val updated = (trackPoints + TrackPoint(loc.latitude, loc.longitude, System.currentTimeMillis()))
                    .takeLast(1500)
                trackPoints = updated
                offlineStore.saveTrackPoints(updated)
            }
        }
    }

    val cacheDir = remember(context) { java.io.File(context.cacheDir, "osmdroid/tiles").apply { mkdirs() } }
    remember(context) {
        Configuration.getInstance().apply {
            userAgentValue = context.packageName
            osmdroidBasePath = java.io.File(context.cacheDir, "osmdroid")
            osmdroidTileCache = cacheDir
        }
        true
    }

    DisposableEffect(context) {
        val fusedClient = LocationServices.getFusedLocationProviderClient(context)
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        var callback: LocationCallback? = null
        if (fine || coarse) {
            try {
                fusedClient.lastLocation.addOnSuccessListener { loc ->
                    if (loc != null) viewModel.updateUserLocation(loc.latitude, loc.longitude)
                }
                val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000L)
                    .setMinUpdateIntervalMillis(3000L)
                    .build()
                callback = object : LocationCallback() {
                    override fun onLocationResult(result: LocationResult) {
                        val last = result.lastLocation ?: return
                        viewModel.updateUserLocation(last.latitude, last.longitude)
                    }
                }
                fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
            } catch (e: SecurityException) {
                Log.e("MapsScreen", "SecurityException getting location updates", e)
            } catch (e: Exception) {
                Log.e("MapsScreen", "Error getting location", e)
            }
        }
        onDispose {
            callback?.let { runCatching { fusedClient.removeLocationUpdates(it) } }
        }
    }

    val filteredDevices = remember(allActiveDevices, activeFilter) {
        when (activeFilter) {
            MapFilterLayer.ALL -> allActiveDevices
            MapFilterLayer.MESH -> allActiveDevices.filter { it.isMesh }
            MapFilterLayer.CLOUD -> allActiveDevices.filter { it.isCloud }
            MapFilterLayer.SOS, MapFilterLayer.WAYPOINT -> emptyList()
        }
    }
    val showSosMarkers = activeFilter == MapFilterLayer.ALL || activeFilter == MapFilterLayer.SOS
    val showWaypointMarkers = activeFilter == MapFilterLayer.ALL || activeFilter == MapFilterLayer.WAYPOINT

    Box(modifier = modifier.fillMaxSize().background(FiBackground)) {
        AndroidView(
            factory = { ctx ->
                MapView(ctx).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    setBuiltInZoomControls(false)
                    isVerticalMapRepetitionEnabled = false
                    setScrollableAreaLimitLatitude(85.0, -85.0, 0)
                    minZoomLevel = 4.0
                    maxZoomLevel = 20.0
                    val density = ctx.resources.displayMetrics.density
                    setMapCenterOffset(0, ((80f - 100f) / 2f * density).toInt())
                    controller.setZoom(16.0)
                    controller.setCenter(activeCenter)
                    mapViewRef = this
                }
            },
            update = { mapView ->
                mapViewRef = mapView
                val desiredSource = when (tileStyle) {
                    MapTileStyle.STANDARD -> TileSourceFactory.MAPNIK
                    MapTileStyle.TOPO -> TileSourceFactory.OpenTopo
                }
                if (mapView.tileProvider.tileSource.name() != desiredSource.name()) {
                    mapView.setTileSource(desiredSource)
                }

                mapView.overlays.clear()
                val center = userLocation ?: DEFAULT_CENTER

                // Tap empty map to collapse drawer or toggle Clean View; long-press to drop an offline waypoint pin
                mapView.overlays.add(
                    MapEventsOverlay(
                        object : MapEventsReceiver {
                            override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                                if (isBottomToolsExpanded) {
                                    isBottomToolsExpanded = false
                                } else {
                                    isCleanView = !isCleanView
                                }
                                return true
                            }
                            override fun longPressHelper(p: GeoPoint?): Boolean {
                                if (p != null) {
                                    pendingWaypointCoord = p
                                    return true
                                }
                                return false
                            }
                        }
                    )
                )

                // Radar waves around user position (respects privacy toggle)
                if (showOnMapEnabled) {
                    mapView.overlays.add(
                        Polygon(mapView).apply {
                            points = Polygon.pointsAsCircle(center, 110.0)
                            fillPaint.color = android.graphics.Color.argb(22, 0, 122, 255)
                            outlinePaint.color = android.graphics.Color.argb(55, 0, 122, 255)
                            outlinePaint.strokeWidth = 2f
                        }
                    )
                    mapView.overlays.add(
                        Polygon(mapView).apply {
                            points = Polygon.pointsAsCircle(center, 50.0)
                            fillPaint.color = android.graphics.Color.argb(36, 0, 122, 255)
                            outlinePaint.color = android.graphics.Color.argb(75, 0, 122, 255)
                            outlinePaint.strokeWidth = 2f
                        }
                    )
                }

                // Breadcrumb track polyline
                if (trackPoints.size >= 2) {
                    val trackLine = Polyline(mapView).apply {
                        setPoints(trackPoints.map { GeoPoint(it.latitude, it.longitude) })
                        outlinePaint.color = android.graphics.Color.rgb(249, 115, 22)
                        outlinePaint.strokeWidth = 7f
                    }
                    mapView.overlays.add(trackLine)
                }

                // Saved & imported GPX routes from Tools -> GPX Route Manager
                if (gpxRoutes.isNotEmpty() && (activeFilter == MapFilterLayer.ALL || activeFilter == MapFilterLayer.WAYPOINT)) {
                    val routeColors = listOf(
                        android.graphics.Color.rgb(13, 148, 136),  // Teal
                        android.graphics.Color.rgb(124, 58, 237),  // Violet
                        android.graphics.Color.rgb(37, 99, 235),   // Cobalt
                        android.graphics.Color.rgb(219, 39, 119)   // Rose
                    )
                    gpxRoutes.forEachIndexed { idx, route ->
                        val validGeoPoints = route.points
                            .filter { (lat, lon) -> lat != 0.0 || lon != 0.0 }
                            .map { (lat, lon) -> GeoPoint(lat, lon) }
                        if (validGeoPoints.isEmpty()) return@forEachIndexed
                        val routeColor = routeColors[idx % routeColors.size]
                        if (validGeoPoints.size >= 2) {
                            val gpxLine = Polyline(mapView).apply {
                                setPoints(validGeoPoints)
                                outlinePaint.color = routeColor
                                outlinePaint.strokeWidth = 8f
                            }
                            mapView.overlays.add(gpxLine)
                        }
                        val startPt = validGeoPoints.first()
                        val startMarker = Marker(mapView).apply {
                            position = startPt
                            icon = createCustomMapMarkerBitmap(
                                context = context,
                                name = route.name,
                                distanceText = "GPX • ${validGeoPoints.size} pts",
                                primaryColor = routeColor,
                                badgeGlyph = "G"
                            )
                            setAnchor(0.12f, 0.5f)
                            infoWindow = null
                            setOnMarkerClickListener { _, _ ->
                                if (validGeoPoints.size >= 2) {
                                    runCatching {
                                        mapView.zoomToBoundingBox(BoundingBox.fromGeoPoints(validGeoPoints), true, 120)
                                    }.onFailure {
                                        mapView.controller.animateTo(startPt)
                                    }
                                } else {
                                    mapView.controller.animateTo(startPt, 16.0, 600L)
                                }
                                true
                            }
                        }
                        mapView.overlays.add(startMarker)
                    }
                }

                // Current user marker (respects privacy toggle)
                if (showOnMapEnabled) {
                    val userMarker = Marker(mapView).apply {
                        position = center
                        icon = createCustomMapMarkerBitmap(
                            context = context,
                            name = ms.youLabel,
                            distanceText = "0 m",
                            primaryColor = deviceMarkerColors[0]
                        )
                        setAnchor(0.12f, 0.5f)
                        infoWindow = null
                    }
                    mapView.overlays.add(userMarker)
                }

                // Active Mesh / Cloud node markers
                filteredDevices.forEach { device ->
                    val lat = device.latitude
                    val lon = device.longitude
                    if (lat != null && lon != null && lat != 0.0 && lon != 0.0) {
                        val pt = GeoPoint(lat, lon)
                        val bearing = center.bearingTo(pt)
                        val distKm = if (device.distanceKm > 0) device.distanceKm else center.distanceToAsDouble(pt) / 1000.0
                        val modeLabel = when {
                            device.isCloud && device.isMesh -> ms.modeDual
                            device.isCloud -> ms.modeCloud
                            else -> ms.modeMesh
                        }
                        val distStr = "${formatDistanceText(distKm)} • ${getCardinalDirection(bearing, ms)} ($modeLabel)"
                        val marker = Marker(mapView).apply {
                            position = pt
                            icon = createCustomMapMarkerBitmap(
                                context = context,
                                name = device.name,
                                distanceText = distStr,
                                primaryColor = getDeviceMarkerColor(device.id)
                            )
                            setAnchor(0.12f, 0.5f)
                            infoWindow = null
                            setOnMarkerClickListener { _, _ ->
                                selectedItem = SelectedMapItem.UserNode(device)
                                true
                            }
                        }
                        mapView.overlays.add(marker)
                    }
                }

                // Offline Waypoint pins
                if (showWaypointMarkers) {
                    waypoints.forEach { wp ->
                        val pt = GeoPoint(wp.latitude, wp.longitude)
                        val distKm = center.distanceToAsDouble(pt) / 1000.0
                        val sub = "${waypointCategoryLabel(wp.category, ms)} • ${formatDistanceText(distKm)}"
                        val marker = Marker(mapView).apply {
                            position = pt
                            icon = createCustomMapMarkerBitmap(
                                context = context,
                                name = wp.name,
                                distanceText = sub,
                                primaryColor = waypointCategoryColor(wp.category),
                                badgeGlyph = waypointCategoryGlyph(wp.category)
                            )
                            setAnchor(0.12f, 0.5f)
                            infoWindow = null
                            setOnMarkerClickListener { _, _ ->
                                selectedItem = SelectedMapItem.Waypoint(wp)
                                true
                            }
                        }
                        mapView.overlays.add(marker)
                    }
                }

                // Red SOS emergency rings & pins
                if (showSosMarkers) {
                    sosPins.forEach { sos ->
                        val pt = GeoPoint(sos.latitude, sos.longitude)
                        mapView.overlays.add(
                            Polygon(mapView).apply {
                                points = Polygon.pointsAsCircle(pt, 90.0)
                                fillPaint.color = android.graphics.Color.argb(38, 220, 38, 38)
                                outlinePaint.color = android.graphics.Color.argb(140, 220, 38, 38)
                                outlinePaint.strokeWidth = 3f
                            }
                        )
                        val distKm = center.distanceToAsDouble(pt) / 1000.0
                        val sub = "${formatDistanceText(distKm)} • ${getCardinalDirection(center.bearingTo(pt), ms)}"
                        val marker = Marker(mapView).apply {
                            position = pt
                            icon = createSosMarkerBitmap(context, sos.senderName, sub)
                            setAnchor(0.5f, 0.5f)
                            infoWindow = null
                            setOnMarkerClickListener { _, _ ->
                                selectedItem = SelectedMapItem.Sos(sos)
                                true
                            }
                        }
                        mapView.overlays.add(marker)
                    }
                }

                mapView.invalidate()
            },
            modifier = Modifier.fillMaxSize()
        )

        // Minimal Restore Button when in Full-Screen Clean View
        AnimatedVisibility(
            visible = isCleanView,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(140)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 12.dp, end = 14.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = FiSurface.copy(alpha = 0.86f),
                border = BorderStroke(0.6.dp, FiBorder.copy(alpha = 0.75f)),
                modifier = Modifier.shadow(6.dp, CircleShape)
            ) {
                IconButton(
                    onClick = {
                        com.visentastudio.fichat.ui.tools.HapticFeedbackHelper.performTick(context)
                        isCleanView = false
                    },
                    modifier = Modifier.testTag("map_exit_clean_view")
                ) {
                    Icon(
                        imageVector = Icons.Default.FullscreenExit,
                        contentDescription = strings.mapTitle,
                        tint = FiPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Slim Translucent Top Bar (Status Pill + Style & Privacy Controls + Filter Chips)
        AnimatedVisibility(
            visible = !isCleanView,
            enter = fadeIn(tween(200)) + slideInVertically(initialOffsetY = { -it / 2 }),
            exit = fadeOut(tween(160)) + slideOutVertically(targetOffsetY = { -it / 2 }),
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Unified Translucent Live Status Pill (eliminates duplicate status cards)
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = FiSurface.copy(alpha = 0.88f),
                        border = BorderStroke(0.6.dp, FiBorder.copy(alpha = 0.75f)),
                        modifier = Modifier
                            .weight(1f)
                            .shadow(6.dp, RoundedCornerShape(24.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MeshStatusDot(status = meshStatus, size = 8.dp)
                            val baseSummary = if (allActiveDevices.isNotEmpty()) {
                                "${allActiveDevices.size} ${strings.mapActiveUsers}"
                            } else {
                                strings.mapSearchingDevices
                            }
                            val statusParts = buildList {
                                add(baseSummary)
                                if (tileStyle == MapTileStyle.TOPO) add(ms.styleTopo)
                                if (waypoints.isNotEmpty()) add(ms.summaryWaypointsCount(waypoints.size))
                            }
                            AnimatedStatusText(
                                text = statusParts.joinToString(" • "),
                                color = FiPrimary,
                                fontSize = 12.5.sp,
                                modifier = Modifier.weight(1f)
                            )
                            if (sosPins.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = IosSystemRed.copy(alpha = 0.14f),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { activeFilter = MapFilterLayer.SOS }
                                ) {
                                    Text(
                                        text = ms.summarySosCount(sosPins.size),
                                        color = IosSystemRed,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Tile Style Toggle (Standard / Topo)
                    Surface(
                        shape = CircleShape,
                        color = if (tileStyle == MapTileStyle.TOPO) IosSystemBlue else FiSurface.copy(alpha = 0.88f),
                        border = BorderStroke(
                            width = 0.6.dp,
                            color = if (tileStyle == MapTileStyle.TOPO) IosSystemBlue else FiBorder.copy(alpha = 0.75f)
                        ),
                        modifier = Modifier.shadow(6.dp, CircleShape)
                    ) {
                        IconButton(
                            onClick = {
                                com.visentastudio.fichat.ui.tools.HapticFeedbackHelper.performTick(context)
                                tileStyle = if (tileStyle == MapTileStyle.STANDARD) MapTileStyle.TOPO else MapTileStyle.STANDARD
                            },
                            modifier = Modifier.testTag("map_toggle_style")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Layers,
                                contentDescription = ms.toggleTileStyleDesc,
                                tint = if (tileStyle == MapTileStyle.TOPO) Color.White else FiPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Privacy Toggle (Visible / Hidden on Map)
                    Surface(
                        shape = CircleShape,
                        color = FiSurface.copy(alpha = 0.88f),
                        border = BorderStroke(0.6.dp, FiBorder.copy(alpha = 0.75f)),
                        modifier = Modifier.shadow(6.dp, CircleShape)
                    ) {
                        IconButton(
                            onClick = {
                                com.visentastudio.fichat.ui.tools.HapticFeedbackHelper.performTick(context)
                                val next = !showOnMapEnabled
                                viewModel.setShowOnMapEnabled(next)
                                Toast.makeText(
                                    context,
                                    if (next) ms.privacyVisibleToast else ms.privacyHiddenToast,
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            modifier = Modifier.testTag("map_privacy_toggle")
                        ) {
                            Icon(
                                imageVector = if (showOnMapEnabled) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = ms.privacyToggleDesc,
                                tint = if (showOnMapEnabled) FiPrimary else FiSecondaryText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Compact Horizontally Scrollable Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MapLayerPill(ms.filterAll, activeFilter == MapFilterLayer.ALL, tag = "map_filter_all") {
                        activeFilter = MapFilterLayer.ALL
                    }
                    MapLayerPill(ms.filterMesh, activeFilter == MapFilterLayer.MESH, tag = "map_filter_mesh") {
                        activeFilter = MapFilterLayer.MESH
                    }
                    MapLayerPill(ms.filterCloud, activeFilter == MapFilterLayer.CLOUD, tag = "map_filter_cloud") {
                        activeFilter = MapFilterLayer.CLOUD
                    }
                    MapLayerPill(
                        label = if (sosPins.isNotEmpty()) "${ms.filterSos} (${sosPins.size})" else ms.filterSos,
                        selected = activeFilter == MapFilterLayer.SOS,
                        accent = IosSystemRed,
                        tag = "map_filter_sos"
                    ) {
                        activeFilter = MapFilterLayer.SOS
                    }
                    MapLayerPill(
                        label = if (waypoints.isNotEmpty()) "${ms.filterWaypoint} (${waypoints.size})" else ms.filterWaypoint,
                        selected = activeFilter == MapFilterLayer.WAYPOINT,
                        tag = "map_filter_waypoint"
                    ) {
                        activeFilter = MapFilterLayer.WAYPOINT
                    }
                }
            }
        }

        // Bottom Controls + Collapsible Floating Quick Dock (auto-rides together without overlap)
        AnimatedVisibility(
            visible = !isCleanView,
            enter = fadeIn(tween(200)) + slideInVertically(initialOffsetY = { it / 2 }),
            exit = fadeOut(tween(160)) + slideOutVertically(targetOffsetY = { it / 2 }),
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 14.dp, end = 14.dp, bottom = 78.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Compact Right-Side Essential Map Controls (Fit All, Add Pin, Recenter)
                Column(
                    modifier = Modifier.align(Alignment.End),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = FiSurface.copy(alpha = 0.88f),
                        border = BorderStroke(0.6.dp, FiBorder.copy(alpha = 0.75f)),
                        modifier = Modifier.shadow(8.dp, RoundedCornerShape(22.dp))
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(
                                onClick = {
                                    com.visentastudio.fichat.ui.tools.HapticFeedbackHelper.performTick(context)
                                    val pts = buildList {
                                        if (showOnMapEnabled) {
                                            userLocation?.let { add(it) }
                                        }
                                        allActiveDevices.forEach {
                                            if (it.latitude != null && it.longitude != null && it.latitude != 0.0 && it.longitude != 0.0) {
                                                add(GeoPoint(it.latitude, it.longitude))
                                            }
                                        }
                                        waypoints.forEach { add(GeoPoint(it.latitude, it.longitude)) }
                                        sosPins.forEach { add(GeoPoint(it.latitude, it.longitude)) }
                                        gpxRoutes.forEach { route ->
                                            route.points.forEach { (lat, lon) ->
                                                if (lat != 0.0 || lon != 0.0) add(GeoPoint(lat, lon))
                                            }
                                        }
                                    }
                                    if (pts.isNotEmpty() && mapViewRef != null) {
                                        runCatching {
                                            mapViewRef?.zoomToBoundingBox(BoundingBox.fromGeoPoints(pts), true, 120)
                                        }.onFailure {
                                            userLocation?.let { mapViewRef?.controller?.animateTo(it) }
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("map_fit_all")
                            ) {
                                Icon(
                                    Icons.Default.CropFree,
                                    contentDescription = strings.fitAllDevices,
                                    tint = FiPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            HorizontalDivider(color = FiBorder.copy(alpha = 0.65f), thickness = 0.5.dp, modifier = Modifier.width(28.dp))
                            IconButton(
                                onClick = {
                                    com.visentastudio.fichat.ui.tools.HapticFeedbackHelper.performTick(context)
                                    pendingWaypointCoord = mapViewRef?.mapCenter?.let { GeoPoint(it.latitude, it.longitude) } ?: activeCenter
                                },
                                modifier = Modifier.testTag("map_add_pin_button")
                            ) {
                                Icon(
                                    Icons.Default.AddLocationAlt,
                                    contentDescription = ms.addWaypointTitle,
                                    tint = IosSystemBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    FloatingActionButton(
                        onClick = {
                            com.visentastudio.fichat.ui.tools.HapticFeedbackHelper.performClick(context)
                            viewModel.refreshDevices()
                            userLocation?.let { mapViewRef?.controller?.animateTo(it) }
                            try {
                                val fused = LocationServices.getFusedLocationProviderClient(context)
                                val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                                val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                                if (fine || coarse) {
                                    fused.lastLocation.addOnSuccessListener { loc ->
                                        if (loc != null) {
                                            val gp = GeoPoint(loc.latitude, loc.longitude)
                                            viewModel.updateUserLocation(loc.latitude, loc.longitude)
                                            mapViewRef?.controller?.animateTo(gp)
                                        }
                                    }
                                }
                            } catch (e: Exception) {
                                Log.e("MapsScreen", "Error refreshing location", e)
                            }
                        },
                        containerColor = FiSurface.copy(alpha = 0.92f),
                        contentColor = FiPrimary,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(48.dp)
                            .shadow(8.dp, CircleShape)
                            .border(0.6.dp, FiBorder.copy(alpha = 0.75f), CircleShape)
                            .testTag("map_recenter_fab")
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.locate),
                            contentDescription = strings.myLocation,
                            tint = FiPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Slim Collapsible Bottom Translucent Quick Dock (1 row by default, expands on demand)
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = FiSurface.copy(alpha = 0.90f),
                    border = BorderStroke(0.6.dp, FiBorder.copy(alpha = 0.75f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(10.dp, RoundedCornerShape(22.dp))
                        .animateContentSize(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        // Compact Primary Row: Track Toggle + Live Distance + Quick SOS + Expand Drawer
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isRecordingTrack) IosSystemRed.copy(alpha = 0.14f) else Color(0xFFEA580C).copy(alpha = 0.12f),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .bounceClick(scaleDown = 0.95f, enableHaptics = true) {
                                        val next = !isRecordingTrack
                                        isRecordingTrack = next
                                        offlineStore.saveIsRecordingTrack(next)
                                    }
                                    .testTag("map_track_toggle")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isRecordingTrack) Icons.Default.Stop else Icons.Default.FiberManualRecord,
                                        contentDescription = if (isRecordingTrack) ms.trackStop else ms.trackRecord,
                                        tint = if (isRecordingTrack) IosSystemRed else Color(0xFFEA580C),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (isRecordingTrack) ms.trackStop else ms.trackRecord,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isRecordingTrack) IosSystemRed else Color(0xFFEA580C),
                                        maxLines = 1
                                    )
                                }
                            }

                            if (isRecordingTrack || trackPoints.isNotEmpty()) {
                                Text(
                                    text = "${String.format(Locale.US, "%.2f", trackDistanceKm)} km",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isRecordingTrack) Color(0xFFEA580C) else FiSecondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }

                            // 1-Tap Safety SOS Shortcut
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = IosSystemRed.copy(alpha = 0.12f),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .bounceClick(scaleDown = 0.94f, enableHaptics = true) {
                                        if (userLocation != null) {
                                            showSosConfirmDialog = true
                                        } else {
                                            Toast.makeText(context, ms.locationUnavailableToast, Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    .testTag("map_action_sos")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = ms.actionSos,
                                        tint = IosSystemRed,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = ms.actionSos,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = IosSystemRed,
                                        maxLines = 1
                                    )
                                }
                            }

                            // Expand / Collapse Extra Map Actions
                            IconButton(
                                onClick = {
                                    com.visentastudio.fichat.ui.tools.HapticFeedbackHelper.performTick(context)
                                    isBottomToolsExpanded = !isBottomToolsExpanded
                                },
                                modifier = Modifier.testTag("map_toggle_bottom_tools")
                            ) {
                                Icon(
                                    imageVector = if (isBottomToolsExpanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                                    contentDescription = ms.actionWaypoints,
                                    tint = FiPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        // Expandable Map Tools Drawer (Share Location, Offline Map, Waypoints, GPX Export/Clear)
                        AnimatedVisibility(
                            visible = isBottomToolsExpanded,
                            enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                            exit = shrinkVertically(tween(160)) + fadeOut(tween(140))
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                HorizontalDivider(
                                    color = FiBorder.copy(alpha = 0.65f),
                                    thickness = 0.5.dp,
                                    modifier = Modifier.padding(vertical = 6.dp)
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    MapQuickAction(
                                        icon = Icons.Default.ShareLocation,
                                        label = ms.actionShareLocation,
                                        tint = IosSystemBlue,
                                        tag = "map_action_share_loc",
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        if (userLocation != null) {
                                            viewModel.shareCurrentLocation()
                                            Toast.makeText(context, ms.locationSharedToast, Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(context, ms.locationUnavailableToast, Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    MapQuickAction(
                                        icon = Icons.Default.Download,
                                        label = ms.actionOfflineMap,
                                        tint = FiPrimary,
                                        tag = "map_action_offline_cache",
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        showOfflineCacheDialog = true
                                    }
                                    MapQuickAction(
                                        icon = Icons.Default.Place,
                                        label = if (waypoints.isNotEmpty()) "${ms.actionWaypoints} (${waypoints.size})" else ms.actionWaypoints,
                                        tint = Color(0xFF10B981),
                                        tag = "map_action_waypoints",
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        showWaypointsList = true
                                    }
                                }

                                if (trackPoints.isNotEmpty()) {
                                    HorizontalDivider(
                                        color = FiBorder.copy(alpha = 0.5f),
                                        thickness = 0.5.dp,
                                        modifier = Modifier.padding(vertical = 6.dp)
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = ms.trackPointsAndDist(
                                                trackPoints.size,
                                                String.format(Locale.US, "%.2f", trackDistanceKm)
                                            ),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = FiSecondaryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (trackPoints.size >= 2) {
                                                IconButton(
                                                    onClick = {
                                                        val stamp = java.text.SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(java.util.Date())
                                                        val gpxRoute = com.visentastudio.fichat.data.pro.SavedGpxRoute(
                                                            name = "Track $stamp",
                                                            pointCount = trackPoints.size,
                                                            points = trackPoints.map { it.latitude to it.longitude }
                                                        )
                                                        val existing = proStore.loadGpxRoutes()
                                                        proStore.saveGpxRoutes(listOf(gpxRoute) + existing)
                                                        Toast.makeText(
                                                            context,
                                                            "GPX saved (${trackPoints.size} pts)",
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                        com.visentastudio.fichat.data.pro.ProFeaturesStore.shareGpxFile(
                                                            context = context,
                                                            routeName = gpxRoute.name,
                                                            xmlContent = com.visentastudio.fichat.data.pro.ProFeaturesStore.buildGpxXml(gpxRoute)
                                                        )
                                                    },
                                                    modifier = Modifier.testTag("map_track_export_gpx")
                                                ) {
                                                    Icon(Icons.Rounded.Route, contentDescription = "Save & Export GPX", tint = IosSystemBlue, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                            IconButton(
                                                onClick = {
                                                    trackPoints = emptyList()
                                                    offlineStore.saveTrackPoints(emptyList())
                                                    Toast.makeText(context, ms.trackClearedToast, Toast.LENGTH_SHORT).show()
                                                },
                                                modifier = Modifier.testTag("map_track_clear")
                                            ) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = ms.trackClear, tint = FiSecondaryText, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialogs & Detail Sheets
    selectedItem?.let { item ->
        SelectedMapItemDialog(
            item = item,
            userCenter = activeCenter,
            onDismiss = { selectedItem = null },
            onPrivateChat = onNavigateToPrivateChat,
            onDeleteWaypoint = { wpId ->
                val updated = waypoints.filterNot { it.id == wpId }
                waypoints = updated
                offlineStore.saveWaypoints(updated)
                Toast.makeText(context, ms.waypointDeletedToast, Toast.LENGTH_SHORT).show()
            }
        )
    }

    pendingWaypointCoord?.let { coord ->
        AddWaypointDialog(
            coordinate = coord,
            onDismiss = { pendingWaypointCoord = null },
            onSave = { name, note, category ->
                val newWp = MapWaypoint(
                    name = name,
                    note = note,
                    latitude = coord.latitude,
                    longitude = coord.longitude,
                    category = category
                )
                val updated = waypoints + newWp
                waypoints = updated
                offlineStore.saveWaypoints(updated)
                pendingWaypointCoord = null
                Toast.makeText(context, ms.waypointSavedToast, Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showWaypointsList) {
        WaypointsListDialog(
            waypoints = waypoints,
            userCenter = activeCenter,
            onDismiss = { showWaypointsList = false },
            onFocusWaypoint = { wp ->
                mapViewRef?.controller?.animateTo(GeoPoint(wp.latitude, wp.longitude))
                mapViewRef?.controller?.setZoom(17.0)
                selectedItem = SelectedMapItem.Waypoint(wp)
            },
            onDeleteWaypoint = { wpId ->
                val updated = waypoints.filterNot { it.id == wpId }
                waypoints = updated
                offlineStore.saveWaypoints(updated)
                Toast.makeText(context, ms.waypointDeletedToast, Toast.LENGTH_SHORT).show()
            },
            onAddNewAtCenter = {
                pendingWaypointCoord = mapViewRef?.mapCenter?.let { GeoPoint(it.latitude, it.longitude) } ?: activeCenter
            }
        )
    }

    if (showOfflineCacheDialog) {
        val cacheCenter = mapViewRef?.mapCenter?.let { GeoPoint(it.latitude, it.longitude) } ?: activeCenter
        OfflineCacheDialog(
            mapView = mapViewRef,
            center = cacheCenter,
            onDismiss = { showOfflineCacheDialog = false }
        )
    }

    if (showSosConfirmDialog) {
        SosConfirmDialog(
            onDismiss = { showSosConfirmDialog = false },
            onConfirmSend = {
                showSosConfirmDialog = false
                val loc = userLocation
                if (loc != null) {
                    viewModel.sendSosBeacon(loc.latitude, loc.longitude, getBatteryPercent(context))
                    Toast.makeText(context, ms.sosSentToast, Toast.LENGTH_LONG).show()
                }
            }
        )
    }
}

@Composable
private fun MapLayerPill(
    label: String,
    selected: Boolean,
    accent: Color = IosSystemBlue,
    tag: String,
    onClick: () -> Unit
) {
    val pillBg by animateColorAsState(
        targetValue = if (selected) accent else FiSurface.copy(alpha = 0.88f),
        animationSpec = tween(180),
        label = "mapLayerPillBg"
    )
    val pillBorder by animateColorAsState(
        targetValue = if (selected) accent else FiBorder.copy(alpha = 0.75f),
        animationSpec = tween(180),
        label = "mapLayerPillBorder"
    )
    val pillText by animateColorAsState(
        targetValue = if (selected) Color.White else FiPrimary,
        animationSpec = tween(180),
        label = "mapLayerPillText"
    )
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = pillBg,
        border = BorderStroke(0.6.dp, pillBorder),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .shadow(4.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .bounceClick(scaleDown = 0.94f, enableHaptics = true, showRipple = true) { onClick() }
            .testTag(tag)
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = pillText,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun MapQuickAction(
    icon: ImageVector,
    label: String,
    tint: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .bounceClick(scaleDown = 0.94f, enableHaptics = true, showRipple = true) { onClick() }
            .padding(vertical = 6.dp, horizontal = 2.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = FiPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
