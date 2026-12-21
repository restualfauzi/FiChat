package com.visentastudio.fichat.ui.maps

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.visentastudio.fichat.R
import com.visentastudio.fichat.ui.components.MeshStatusDot
import com.visentastudio.fichat.domain.model.MeshDevice
import com.visentastudio.fichat.ui.localization.LocalAppStrings
import com.visentastudio.fichat.ui.theme.FiBackground
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiTypography
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon

val deviceMarkerColors = listOf(
    android.graphics.Color.rgb(0, 122, 255),    // iOS Blue (You)
    android.graphics.Color.rgb(16, 185, 129),   // Vivid Green (Andi)
    android.graphics.Color.rgb(245, 158, 11),   // Amber / Yellow (Sari)
    android.graphics.Color.rgb(168, 85, 247),   // Purple (Budi)
    android.graphics.Color.rgb(236, 72, 153),   // Pink (Lina)
    android.graphics.Color.rgb(59, 130, 246),   // Sky Blue (Dika)
    android.graphics.Color.rgb(20, 184, 166),   // Teal
    android.graphics.Color.rgb(249, 115, 22)    // Orange
)

fun getDeviceMarkerColor(deviceId: String): Int {
    val index = (kotlin.math.abs(deviceId.hashCode()) % (deviceMarkerColors.size - 1)) + 1
    return deviceMarkerColors[index]
}

fun getCardinalDirection(bearingDeg: Double): String {
    val normalized = (bearingDeg % 360 + 360) % 360
    return when {
        normalized >= 337.5 || normalized < 22.5 -> "North 🧭"
        normalized >= 22.5 && normalized < 67.5 -> "Northeast 🧭"
        normalized >= 67.5 && normalized < 112.5 -> "East 🧭"
        normalized >= 112.5 && normalized < 157.5 -> "Southeast 🧭"
        normalized >= 157.5 && normalized < 202.5 -> "South 🧭"
        normalized >= 202.5 && normalized < 247.5 -> "Southwest 🧭"
        normalized >= 247.5 && normalized < 292.5 -> "West 🧭"
        else -> "Northwest 🧭"
    }
}

fun createCustomMapMarkerBitmap(
    context: Context,
    name: String,
    distanceText: String,
    primaryColor: Int
): BitmapDrawable {
    val density = context.resources.displayMetrics.density
    fun dpToPx(dp: Float) = dp * density

    val dotOuterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = primaryColor
        alpha = 60
        style = Paint.Style.FILL
    }
    val dotInnerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = primaryColor
        style = Paint.Style.FILL
    }
    val dotCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }

    val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
        setShadowLayer(dpToPx(3f), 0f, dpToPx(1.5f), android.graphics.Color.argb(45, 0, 0, 0))
    }
    val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(229, 229, 234)
        style = Paint.Style.STROKE
        strokeWidth = dpToPx(0.8f)
    }

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(28, 28, 30)
        textSize = dpToPx(12.5f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(110, 110, 115)
        textSize = dpToPx(10.5f)
        typeface = Typeface.DEFAULT
    }

    val nameWidth = titlePaint.measureText(name)
    val distWidth = subtitlePaint.measureText(distanceText)
    val maxTextWidth = maxOf(nameWidth, distWidth)

    val cardPaddingX = dpToPx(10f)
    val cardPaddingY = dpToPx(5f)
    val cardWidth = maxTextWidth + (cardPaddingX * 2)
    val cardHeight = dpToPx(34f)

    val dotRadiusOuter = dpToPx(12f)
    val dotRadiusInner = dpToPx(8f)
    val dotRadiusCore = dpToPx(3.5f)

    val paddingShadow = dpToPx(6f)
    val totalWidth = (dotRadiusOuter * 2) + cardWidth + (paddingShadow * 2)
    val totalHeight = maxOf(dotRadiusOuter * 2, cardHeight) + (paddingShadow * 2)

    val bitmap = Bitmap.createBitmap(totalWidth.toInt(), totalHeight.toInt(), Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val dotCenterX = paddingShadow + dotRadiusOuter
    val dotCenterY = totalHeight / 2f

    // Draw White Card Label
    val cardLeft = dotCenterX + dpToPx(2f)
    val cardTop = dotCenterY - (cardHeight / 2f)
    val cardRight = cardLeft + cardWidth
    val cardBottom = cardTop + cardHeight
    val cardRect = RectF(cardLeft, cardTop, cardRight, cardBottom)
    val cornerRadius = dpToPx(11f)

    canvas.drawRoundRect(cardRect, cornerRadius, cornerRadius, cardBgPaint)
    canvas.drawRoundRect(cardRect, cornerRadius, cornerRadius, cardBorderPaint)

    // Draw Dot overlapping the left edge of the card
    canvas.drawCircle(dotCenterX, dotCenterY, dotRadiusOuter, dotOuterPaint)
    canvas.drawCircle(dotCenterX, dotCenterY, dotRadiusInner, dotInnerPaint)
    canvas.drawCircle(dotCenterX, dotCenterY, dotRadiusCore, dotCorePaint)

    // Draw Text inside Card
    val textX = cardLeft + cardPaddingX
    val nameY = cardTop + cardPaddingY + dpToPx(10f)
    val distY = nameY + dpToPx(12f)

    canvas.drawText(name, textX, nameY, titlePaint)
    canvas.drawText(distanceText, textX, distY, subtitlePaint)

    return BitmapDrawable(context.resources, bitmap)
}

@Composable
fun MapsScreen(
    viewModel: MapsViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val connectedDevices by viewModel.connectedDevices.collectAsState()
    val cloudUsers by viewModel.cloudUsers.collectAsState()
    val cloudMessages by viewModel.cloudMessages.collectAsState()
    val meshStatus by viewModel.meshStatus.collectAsState()
    val userLocation by viewModel.userLocation.collectAsState()
    val showOnMapEnabled by viewModel.showOnMapEnabled.collectAsState()

    val allActiveDevices = remember(connectedDevices, cloudUsers, cloudMessages) {
        val map = LinkedHashMap<String, MeshDevice>()
        val currentTime = System.currentTimeMillis()
        val activeThresholdMillis = 30 * 60 * 1000L // 30 minutes cutoff for active online users

        // 1. Mesh local connected devices
        connectedDevices.forEach { dev ->
            if (dev.isConnected && dev.id.isNotBlank()) {
                map[dev.id.trim()] = dev
            }
        }

        // 2. Cloud active users
        cloudUsers.forEach { user ->
            val isActiveRecently = (currentTime - user.lastSeen) <= activeThresholdMillis
            if (isActiveRecently && user.id.isNotBlank()) {
                val existing = map[user.id.trim()]
                if (existing == null) {
                    map[user.id.trim()] = user
                } else {
                    map[user.id.trim()] = existing.copy(
                        isCloud = true,
                        latitude = user.latitude ?: existing.latitude,
                        longitude = user.longitude ?: existing.longitude
                    )
                }
            }
        }

        // 3. Cloud location / SOS messages
        cloudMessages.forEach { msg ->
            val senderId = msg.senderId.trim()
            val isRecentMsg = (currentTime - msg.timestamp) <= activeThresholdMillis
            if (isRecentMsg && senderId.isNotBlank()) {
                var lat = msg.latitude
                var lon = msg.longitude
                if (lat == null || lon == null) {
                    val parts = msg.content.split("|")
                    val latStr = parts.find { it.startsWith("LAT:") }?.removePrefix("LAT:")
                    val lonStr = parts.find { it.startsWith("LON:") }?.removePrefix("LON:")
                    if (latStr != null && lonStr != null) {
                        lat = latStr.toDoubleOrNull()
                        lon = lonStr.toDoubleOrNull()
                    }
                }
                val existing = map[senderId]
                if (existing == null) {
                    map[senderId] = MeshDevice(
                        id = senderId,
                        name = msg.senderName,
                        rssi = -50,
                        distanceKm = 0.0,
                        latitude = lat,
                        longitude = lon,
                        isConnected = true,
                        lastSeen = msg.timestamp,
                        isMesh = false,
                        isCloud = true,
                        photoUrl = msg.senderPhotoUrl
                    )
                } else if (lat != null && lon != null) {
                    map[senderId] = existing.copy(latitude = lat, longitude = lon, isCloud = true)
                }
            }
        }

        map.values.toList()
    }

    var mapViewRef by remember { mutableStateOf<MapView?>(null) }

    val cacheDir = remember(context) { java.io.File(context.cacheDir, "osmdroid/tiles").apply { mkdirs() } }
    Configuration.getInstance().apply {
        userAgentValue = context.packageName
        osmdroidBasePath = java.io.File(context.cacheDir, "osmdroid")
        osmdroidTileCache = cacheDir
    }

    LaunchedEffect(Unit) {
        try {
            val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
            val fineGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            val coarseGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            if (fineGranted || coarseGranted) {
                fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                    if (loc != null) {
                        viewModel.updateUserLocation(loc.latitude, loc.longitude)
                    }
                }
                val locationRequest = com.google.android.gms.location.LocationRequest.Builder(
                    com.google.android.gms.location.Priority.PRIORITY_HIGH_ACCURACY,
                    5000L
                ).setMinUpdateIntervalMillis(3000L).build()

                val locationCallback = object : com.google.android.gms.location.LocationCallback() {
                    override fun onLocationResult(result: com.google.android.gms.location.LocationResult) {
                        val lastLoc = result.lastLocation ?: return
                        viewModel.updateUserLocation(lastLoc.latitude, lastLoc.longitude)
                    }
                }
                fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, android.os.Looper.getMainLooper())
            }
        } catch (e: SecurityException) {
            Log.e("MapsScreen", "SecurityException getting location updates", e)
        } catch (e: Exception) {
            Log.e("MapsScreen", "Error getting location", e)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(FiBackground)
    ) {
        // Map View
        AndroidView(
            factory = { ctx ->
                MapView(ctx).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    setBuiltInZoomControls(false)

                    // Top & Bottom Scroll & Zoom Bounds
                    isVerticalMapRepetitionEnabled = false
                    setScrollableAreaLimitLatitude(85.0, -85.0, 0)
                    minZoomLevel = 4.0
                    maxZoomLevel = 20.0

                    val density = ctx.resources.displayMetrics.density
                    val offsetY = ((80f - 100f) / 2f * density).toInt()
                    setMapCenterOffset(0, offsetY)

                    controller.setZoom(16.0)

                    val center = userLocation ?: GeoPoint(-6.2088, 106.8456)
                    controller.setCenter(center)

                    mapViewRef = this
                }
            },
            update = { mapView ->
                mapViewRef = mapView
                mapView.isVerticalMapRepetitionEnabled = false
                mapView.setScrollableAreaLimitLatitude(85.0, -85.0, 0)
                mapView.minZoomLevel = 4.0
                mapView.maxZoomLevel = 20.0

                mapView.overlays.clear()
                val center = userLocation ?: GeoPoint(-6.2088, 106.8456)
                if (userLocation != null) {
                    mapView.controller.setCenter(center)
                }

                // Add Radar Waves around User Location
                val radarOuter = Polygon(mapView).apply {
                    points = Polygon.pointsAsCircle(center, 110.0)
                    fillPaint.color = android.graphics.Color.argb(25, 0, 122, 255)
                    outlinePaint.color = android.graphics.Color.argb(60, 0, 122, 255)
                    outlinePaint.strokeWidth = 2f
                }
                val radarInner = Polygon(mapView).apply {
                    points = Polygon.pointsAsCircle(center, 50.0)
                    fillPaint.color = android.graphics.Color.argb(40, 0, 122, 255)
                    outlinePaint.color = android.graphics.Color.argb(80, 0, 122, 255)
                    outlinePaint.strokeWidth = 2f
                }
                mapView.overlays.add(radarOuter)
                mapView.overlays.add(radarInner)

                // Add User Location Marker ("You") ONLY if showOnMapEnabled is true
                if (showOnMapEnabled) {
                    val userIcon = createCustomMapMarkerBitmap(
                        context = context,
                        name = "You",
                        distanceText = "0 m",
                        primaryColor = deviceMarkerColors[0] // iOS Blue
                    )
                    val userMarker = Marker(mapView).apply {
                        position = center
                        icon = userIcon
                        setAnchor(0.12f, 0.5f)
                        infoWindow = null
                    }
                    mapView.overlays.add(userMarker)
                }

                // Add Connected Device Markers (Mesh & Cloud) with Unique Colors & Text Labels
                allActiveDevices.forEach { device ->
                    if (device.latitude != null && device.longitude != null && device.latitude != 0.0 && device.longitude != 0.0) {
                        val deviceGeoPoint = GeoPoint(device.latitude, device.longitude)
                        val color = getDeviceMarkerColor(device.id)
                        
                        val bearing = center.bearingTo(deviceGeoPoint)
                        val directionStr = getCardinalDirection(bearing)
                        
                        val calcDistKm = if (device.distanceKm > 0) device.distanceKm else (center.distanceToAsDouble(deviceGeoPoint) / 1000.0)
                        val rawDist = if (calcDistKm < 1.0) "${(calcDistKm * 1000).toInt()} m" else "${String.format(java.util.Locale.US, "%.1f", calcDistKm)} km"
                        val modeLabel = if (device.isCloud && device.isMesh) "Dual" else if (device.isCloud) "Cloud" else "Mesh"
                        val distStr = "$rawDist • $directionStr ($modeLabel)"

                        val deviceIcon = createCustomMapMarkerBitmap(
                            context = context,
                            name = device.name,
                            distanceText = distStr,
                            primaryColor = color
                        )
                        val marker = Marker(mapView).apply {
                            position = deviceGeoPoint
                            icon = deviceIcon
                            setAnchor(0.12f, 0.5f)
                            infoWindow = null
                        }
                        mapView.overlays.add(marker)
                    }
                }
                mapView.invalidate()
            },
            modifier = Modifier.fillMaxSize()
        )

        // Header Overlay (iOS Glass Floating Card)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .shadow(12.dp, RoundedCornerShape(20.dp))
                .clip(RoundedCornerShape(20.dp))
                .background(FiSurface.copy(alpha = 0.95f))
                .border(0.5.dp, FiBorder, RoundedCornerShape(20.dp))
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .align(Alignment.TopCenter)
        ) {
            val devicesWithLocationCount = remember(allActiveDevices) {
                allActiveDevices.count { it.latitude != null && it.longitude != null && it.latitude != 0.0 && it.longitude != 0.0 }
            }

            Text(
                text = strings.mapTitle,
                style = FiTypography.headlineMedium,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = FiPrimary
            )
            Text(
                text = if (allActiveDevices.isNotEmpty()) "${allActiveDevices.size} ${strings.mapActiveUsers}" else strings.mapSearchingDevices,
                style = FiTypography.bodySmall,
                color = FiSecondaryText,
                fontSize = 12.sp
            )
        }

        // Custom iOS Zoom Controls (+ and -) at Middle Right
        Surface(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp)
                .shadow(10.dp, RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp)),
            color = FiSurface.copy(alpha = 0.95f)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                IconButton(
                    onClick = { mapViewRef?.controller?.zoomIn() },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Zoom In (+)",
                        tint = FiPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                HorizontalDivider(color = FiBorder, thickness = 0.5.dp, modifier = Modifier.width(36.dp))

                IconButton(
                    onClick = { mapViewRef?.controller?.zoomOut() },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = "Zoom Out (-)",
                        tint = FiPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                HorizontalDivider(color = FiBorder, thickness = 0.5.dp, modifier = Modifier.width(36.dp))

                IconButton(
                    onClick = {
                        val points = allActiveDevices.mapNotNull {
                            if (it.latitude != null && it.longitude != null && it.latitude != 0.0 && it.longitude != 0.0) {
                                GeoPoint(it.latitude, it.longitude)
                            } else null
                        } + listOfNotNull(userLocation)

                        if (points.isNotEmpty() && mapViewRef != null) {
                            try {
                                val boundingBox = org.osmdroid.util.BoundingBox.fromGeoPoints(points)
                                mapViewRef?.zoomToBoundingBox(boundingBox, true, 120)
                            } catch (_: Exception) {
                                if (userLocation != null) {
                                    mapViewRef?.controller?.animateTo(userLocation)
                                }
                            }
                        }
                    },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CropFree,
                        contentDescription = strings.fitAllDevices,
                        tint = FiPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Location Recenter FAB (iOS Circular Glass FAB)
        FloatingActionButton(
            onClick = {
                viewModel.refreshDevices()
                try {
                    val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
                    val fineGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    val coarseGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    if (fineGranted || coarseGranted) {
                        fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                            if (loc != null) {
                                viewModel.updateUserLocation(loc.latitude, loc.longitude)
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.e("MapsScreen", "Error refreshing location", e)
                }
            },
            containerColor = FiSurface,
            contentColor = FiPrimary,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 96.dp, end = 16.dp)
                .size(48.dp)
                .shadow(8.dp, CircleShape)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.locate),
                contentDescription = strings.myLocation,
                tint = FiPrimary,
                modifier = Modifier.size(22.dp)
            )
        }

        // Bottom Floating Info Card (iOS Apple Maps style)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp)
                .shadow(12.dp, RoundedCornerShape(20.dp))
                .clip(RoundedCornerShape(20.dp))
                .background(FiSurface.copy(alpha = 0.95f))
                .border(0.5.dp, FiBorder, RoundedCornerShape(20.dp))
                .padding(16.dp)
                .align(Alignment.BottomCenter)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = strings.mapNearbyNetwork,
                        style = FiTypography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = FiPrimary,
                        fontSize = 15.sp
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MeshStatusDot(status = meshStatus, size = 8.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${connectedDevices.size} ${strings.mapActiveDevicesCount}",
                            style = FiTypography.bodySmall,
                            color = FiSecondaryText,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}
