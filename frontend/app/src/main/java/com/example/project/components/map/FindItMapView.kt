package com.example.project.components.map

import android.content.Context
import android.graphics.*
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import java.io.File
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.project.location.LocationHelper
import com.example.project.reports.NearbyReportResponse
import com.example.project.reports.ReportType
import com.example.project.ui.theme.AppColors
import com.example.project.ui.theme.AppTypography
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.tileprovider.tilesource.TileSourcePolicy
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

private const val OSM_VALID_USER_AGENT = "FindItCampusLostAndFoundApp/2.0.0 (contact: student-project@finditcampus.org)"

// Tile providers use separate cache namespaces.
val ESRI_WORLD_STREET_SOURCE = object : OnlineTileSourceBase(
    "ArcGIS_World_Street",
    0, 19, 256, "",
    arrayOf("https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/"),
    "Tiles © Esri",
    TileSourcePolicy(2, TileSourcePolicy.FLAG_NO_BULK)
) {
    override fun getTileURLString(pMapTileIndex: Long): String {
        val z = MapTileIndex.getZoom(pMapTileIndex)
        val y = MapTileIndex.getY(pMapTileIndex)
        val x = MapTileIndex.getX(pMapTileIndex)
        return "$baseUrl$z/$y/$x"
    }
}

// Keep a single style per source; mixing providers produces mismatched tiles.
val OSM_CLEAN_TILE_SOURCE = XYTileSource(
    "OpenStreetMapClean",
    0, 19, 256, ".png",
    arrayOf(
        "https://tile.openstreetmap.de/"
    ),
    "© OpenStreetMap contributors",
    TileSourcePolicy(
        2,
        TileSourcePolicy.FLAG_NO_BULK
    )
)

private var osmConfigured = false

@Synchronized
fun initOsmConfiguration(context: Context) {
    if (osmConfigured) return
    try {
        if (!TileSourceFactory.containsTileSource(ESRI_WORLD_STREET_SOURCE.name())) {
            TileSourceFactory.addTileSource(ESRI_WORLD_STREET_SOURCE)
        }
        if (!TileSourceFactory.containsTileSource(OSM_CLEAN_TILE_SOURCE.name())) {
            TileSourceFactory.addTileSource(OSM_CLEAN_TILE_SOURCE)
        }
        val config = Configuration.getInstance()
        val prefs = context.getSharedPreferences("osmdroid", Context.MODE_PRIVATE)
        config.load(context, prefs)
        config.userAgentValue = OSM_VALID_USER_AGENT

        val cleanCache = File(context.cacheDir, "findit_tiles_v1")
        if (!cleanCache.exists()) {
            cleanCache.mkdirs()
        }
        config.osmdroidBasePath = File(context.filesDir, "findit_map_base")
        config.osmdroidBasePath.mkdirs()
        config.osmdroidTileCache = cleanCache
        config.save(context, prefs)
        osmConfigured = true
    } catch (_: Exception) {
    }
}

@Composable
private fun MapLifecycle(mapView: MapView?) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(mapView, lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView?.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView?.onPause()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) mapView?.onResume()
        onDispose {
            lifecycle.removeObserver(observer)
            mapView?.onPause()
            mapView?.onDetach()
        }
    }
}

@Composable
fun FindItOsmMapView(
    userLatitude: Double?,
    userLongitude: Double?,
    reports: List<NearbyReportResponse>,
    selectedReport: NearbyReportResponse?,
    onMarkerClick: (NearbyReportResponse) -> Unit,
    modifier: Modifier = Modifier,
    initialZoom: Double = 14.5,
    followUserLocation: Boolean = false,
    locationLabel: String = "Your Location"
) {
    val context = LocalContext.current
    var mapViewInstance by remember { mutableStateOf<MapView?>(null) }
    var useOsmMirror by remember { mutableStateOf(false) }

    MapLifecycle(mapViewInstance)

    // Location arrives asynchronously. Fit all current results once it changes,
    // while preserving manual panning during unrelated recompositions.
    val points = buildList {
        if (userLatitude != null && userLongitude != null) add(GeoPoint(userLatitude, userLongitude))
        reports.forEach { report ->
            val lat = report.location?.latitude
            val lng = report.location?.longitude
            if (lat != null && lng != null) add(GeoPoint(lat, lng))
        }
    }
    LaunchedEffect(mapViewInstance, points, followUserLocation) {
        mapViewInstance?.let { map ->
            if (!followUserLocation && points.isNotEmpty()) map.post {
                map.zoomToBoundingBox(BoundingBox.fromGeoPoints(points), false,
                    (40 * context.resources.displayMetrics.density).toInt(), initialZoom, null)
            }
        }
    }

    LaunchedEffect(mapViewInstance, userLatitude, userLongitude, followUserLocation) {
        if (followUserLocation && userLatitude != null && userLongitude != null) {
            mapViewInstance?.let { map ->
                map.post { map.controller.animateTo(GeoPoint(userLatitude, userLongitude)) }
            }
        }
    }

    LaunchedEffect(Unit) {
        initOsmConfiguration(context)
    }

    LaunchedEffect(useOsmMirror) {
        mapViewInstance?.let { mv ->
            mv.setTileSource(if (useOsmMirror) OSM_CLEAN_TILE_SOURCE else ESRI_WORLD_STREET_SOURCE)
            mv.invalidate()
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, AppColors.BorderDefault, RoundedCornerShape(16.dp))
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                initOsmConfiguration(ctx)
                MapView(ctx).apply {
                    setTileSource(if (useOsmMirror) OSM_CLEAN_TILE_SOURCE else ESRI_WORLD_STREET_SOURCE)
                    setMultiTouchControls(true)
                    zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                    isTilesScaledToDpi = true
                    minZoomLevel = 4.0
                    maxZoomLevel = 19.0

                    // Default center: Punjab / Campus region if no user location
                    val defaultLat = userLatitude ?: 31.2500
                    val defaultLng = userLongitude ?: 75.7000
                    controller.setZoom(initialZoom)
                    controller.setCenter(GeoPoint(defaultLat, defaultLng))

                    mapViewInstance = this
                }
            },
            update = { mapView ->
                mapView.overlays.clear()

                // 1. User Location Marker
                if (userLatitude != null && userLongitude != null) {
                    val userPoint = GeoPoint(userLatitude, userLongitude)
                    val userMarker = Marker(mapView).apply {
                        position = userPoint
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        icon = createCircleMarker(context, Color(0xFF171717).toArgb(), Color.White.toArgb())
                        title = locationLabel
                    }
                    mapView.overlays.add(userMarker)
                }

                // 2. Nearby Report Markers
                reports.forEach { report ->
                    val lat = report.location?.latitude
                    val lng = report.location?.longitude
                    if (lat != null && lng != null) {
                        val isLost = report.type == ReportType.LOST
                        val marker = Marker(mapView).apply {
                            position = GeoPoint(lat, lng)
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                            val pinBg = if (report.id != null && report.id == selectedReport?.id) {
                                AppColors.Primary.toArgb()
                            } else if (isLost) 0xFFDC2626.toInt() else 0xFF059669.toInt()
                            icon = createPinMarker(context, isLost, pinBg)
                            title = report.title ?: "Report"
                            setOnMarkerClickListener { _, _ ->
                                onMarkerClick(report)
                                true
                            }
                        }
                        mapView.overlays.add(marker)
                    }
                }

                mapView.invalidate()
            }
        )

        Text(
            text = if (useOsmMirror) "© OpenStreetMap contributors" else "Tiles © Esri",
            style = AppTypography.labelSmall,
            modifier = Modifier.align(Alignment.BottomStart)
                .background(Color.White.copy(alpha = 0.9f)).padding(4.dp)
        )

        // Floating Map Controls (Top-Right / Bottom-Right)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Layer Switcher (Esri World Street <-> OSM Germany)
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 3.dp,
                border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault),
                modifier = Modifier
                    .size(42.dp)
                    .clickable { useOsmMirror = !useOsmMirror }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Layers,
                        contentDescription = "Switch Map Style",
                        tint = if (useOsmMirror) AppColors.Primary else AppColors.TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Recenter to Current Location Button
            if (userLatitude != null && userLongitude != null) {
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    shadowElevation = 3.dp,
                    border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault),
                    modifier = Modifier
                        .size(42.dp)
                        .clickable {
                            mapViewInstance?.controller?.animateTo(GeoPoint(userLatitude, userLongitude))
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = "Recenter",
                            tint = AppColors.TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Zoom In
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 3.dp,
                border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault),
                modifier = Modifier
                    .size(42.dp)
                    .clickable { mapViewInstance?.controller?.zoomIn() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Zoom In",
                        tint = AppColors.TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Zoom Out
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 3.dp,
                border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault),
                modifier = Modifier
                    .size(42.dp)
                    .clickable { mapViewInstance?.controller?.zoomOut() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = "Zoom Out",
                        tint = AppColors.TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

/**
 * Fullscreen / Dialog interactive map picker for selecting a location on map.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapLocationPickerSheet(
    initialLatitude: Double?,
    initialLongitude: Double?,
    onConfirmLocation: (latitude: Double, longitude: Double, address: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var centerLat by remember { mutableStateOf(initialLatitude ?: 31.2500) }
    var centerLng by remember { mutableStateOf(initialLongitude ?: 75.7000) }
    var resolvedAddress by remember { mutableStateOf("Resolving location...") }
    var isGeocoding by remember { mutableStateOf(false) }
    var mapViewInstance by remember { mutableStateOf<MapView?>(null) }
    var useOsmMirror by remember { mutableStateOf(false) }

    MapLifecycle(mapViewInstance)

    LaunchedEffect(centerLat, centerLng) {
        isGeocoding = true
        delay(400)
        resolvedAddress = LocationHelper.reverseGeocode(context, centerLat, centerLng)
        isGeocoding = false
    }

    LaunchedEffect(Unit) {
        initOsmConfiguration(context)
    }

    LaunchedEffect(useOsmMirror) {
        mapViewInstance?.let { mv ->
            mv.setTileSource(if (useOsmMirror) OSM_CLEAN_TILE_SOURCE else ESRI_WORLD_STREET_SOURCE)
            mv.invalidate()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Choose on Map",
                        style = AppTypography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Pan map to place center pin at item location",
                        style = AppTypography.bodySmall.copy(color = AppColors.TextSecondary)
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Outlined.Close, contentDescription = "Close")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Map with Crosshair Target Pin
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, AppColors.BorderDefault, RoundedCornerShape(16.dp))
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        initOsmConfiguration(ctx)
                        MapView(ctx).apply {
                            setTileSource(if (useOsmMirror) OSM_CLEAN_TILE_SOURCE else ESRI_WORLD_STREET_SOURCE)
                            setMultiTouchControls(true)
                            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                            isTilesScaledToDpi = true
                            minZoomLevel = 4.0
                            maxZoomLevel = 19.0

                            controller.setZoom(16.0)
                            controller.setCenter(GeoPoint(centerLat, centerLng))

                            addMapListener(object : org.osmdroid.events.MapListener {
                                override fun onScroll(event: org.osmdroid.events.ScrollEvent?): Boolean {
                                    val mapCenter = mapCenter
                                    centerLat = mapCenter.latitude
                                    centerLng = mapCenter.longitude
                                    return true
                                }

                                override fun onZoom(event: org.osmdroid.events.ZoomEvent?): Boolean {
                                    return true
                                }
                            })
                            mapViewInstance = this
                        }
                    }
                )

                // Fixed Center Pin
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(bottom = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF171717),
                        border = androidx.compose.foundation.BorderStroke(2.dp, Color.White),
                        shadowElevation = 6.dp,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    // Pin needle shadow
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                    )
                }

                // Floating Controls
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Layer Switcher
                    IconButton(
                        onClick = { useOsmMirror = !useOsmMirror },
                        modifier = Modifier
                            .size(42.dp)
                            .background(Color.White, CircleShape)
                            .border(1.dp, AppColors.BorderDefault, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Layers,
                            contentDescription = "Switch Map Style",
                            tint = if (useOsmMirror) AppColors.Primary else AppColors.TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // GPS Recenter Button
                    IconButton(
                        onClick = {
                            LocationHelper.getCurrentLocation(
                                context = context,
                                onSuccess = { lat, lng ->
                                    centerLat = lat
                                    centerLng = lng
                                    mapViewInstance?.controller?.animateTo(GeoPoint(lat, lng))
                                    scope.launch {
                                        isGeocoding = true
                                        resolvedAddress = LocationHelper.reverseGeocode(context, lat, lng)
                                        isGeocoding = false
                                    }
                                },
                                onError = {}
                            )
                        },
                        modifier = Modifier
                            .size(42.dp)
                            .background(Color.White, CircleShape)
                            .border(1.dp, AppColors.BorderDefault, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = "My Location",
                            tint = AppColors.TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Address Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = AppColors.SecondaryBackground,
                border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = null,
                        tint = AppColors.Primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isGeocoding) "Resolving address..." else resolvedAddress,
                            style = AppTypography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 2
                        )
                        Text(
                            text = String.format("Lat: %.5f, Lng: %.5f", centerLat, centerLng),
                            style = AppTypography.labelSmall.copy(color = AppColors.TextHint)
                        )
                    }
                    TextButton(
                        onClick = {
                            scope.launch {
                                isGeocoding = true
                                resolvedAddress = LocationHelper.reverseGeocode(context, centerLat, centerLng)
                                isGeocoding = false
                            }
                        }
                    ) {
                        Text("Refresh", style = AppTypography.labelMedium, color = AppColors.Primary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Confirm Location Button
            Button(
                onClick = {
                    scope.launch {
                        val lat = centerLat
                        val lng = centerLng
                        val address = LocationHelper.reverseGeocode(context, lat, lng)
                        onConfirmLocation(lat, lng, address)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Confirm Location",
                    style = AppTypography.labelLarge.copy(color = Color.White, fontWeight = FontWeight.Bold)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

// -------------------------------------------------------------
// MARKER DRAWABLE BUILDERS
// -------------------------------------------------------------

fun createCircleMarker(context: Context, fillColor: Int, strokeColor: Int): Drawable {
    val size = 48
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColor
        style = Paint.Style.FILL
    }
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = strokeColor
        style = Paint.Style.STROKE
        strokeWidth = 6f
    }
    val center = size / 2f
    canvas.drawCircle(center, center, center - 6f, paint)
    canvas.drawCircle(center, center, center - 6f, strokePaint)

    // Inner core
    val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = strokeColor
        style = Paint.Style.FILL
    }
    canvas.drawCircle(center, center, 6f, corePaint)

    return BitmapDrawable(context.resources, bitmap)
}

fun createPinMarker(context: Context, isLost: Boolean, colorInt: Int): Drawable {
    val width = 64
    val height = 80
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorInt
        style = Paint.Style.FILL
    }

    // Pin shape
    val headRadius = width / 2f - 4f
    val headCenter = PointF(width / 2f, headRadius + 4f)

    val path = Path().apply {
        addArc(
            RectF(
                headCenter.x - headRadius,
                headCenter.y - headRadius,
                headCenter.x + headRadius,
                headCenter.y + headRadius
            ),
            -180f,
            180f
        )
        lineTo(width / 2f, height - 2f)
        close()
    }
    canvas.drawPath(path, paint)

    // White border outline
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.White.toArgb()
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }
    canvas.drawPath(path, borderPaint)

    // Letter "L" or "F" in center
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.White.toArgb()
        textSize = 28f
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
    }
    val text = if (isLost) "L" else "F"
    val yPos = headCenter.y - (textPaint.descent() + textPaint.ascent()) / 2f
    canvas.drawText(text, headCenter.x, yPos, textPaint)

    return BitmapDrawable(context.resources, bitmap)
}

