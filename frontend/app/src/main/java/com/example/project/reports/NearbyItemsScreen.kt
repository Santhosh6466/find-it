package com.example.project.reports

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.project.components.EmptyState
import com.example.project.components.FilterChipRow
import com.example.project.components.StatusBadge
import com.example.project.components.map.FindItOsmMapView
import com.example.project.components.map.MapLocationPickerSheet
import com.example.project.location.LocationHelper
import com.example.project.network.RetrofitInstance
import com.example.project.ui.theme.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.HttpException

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NearbyItemsScreen(
    onBack: () -> Unit,
    onReportClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Never substitute a campus coordinate for a real GPS fix.
    var userLat by remember { mutableStateOf<Double?>(null) }
    var userLng by remember { mutableStateOf<Double?>(null) }
    var userLocationAddress by remember { mutableStateOf("Detecting your location...") }
    var isLocating by remember { mutableStateOf(false) }
    var manualLocation by remember { mutableStateOf(false) }
    var locationPermissionGranted by remember { mutableStateOf(LocationHelper.hasLocationPermission(context)) }
    var locationRevision by remember { mutableIntStateOf(0) }
    var locationMessage by remember { mutableStateOf<String?>(null) }

    // Nearby search state
    var selectedRadiusKm by remember { mutableStateOf(5.0) }
    var selectedType by remember { mutableStateOf("All") } // "All", "Lost", "Found"
    var nearbyReports by remember { mutableStateOf<List<NearbyReportResponse>>(emptyList()) }
    var selectedReport by remember { mutableStateOf<NearbyReportResponse?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var showMapPicker by remember { mutableStateOf(false) }
    var refreshVersion by remember { mutableIntStateOf(0) }

    val radiusOptions = listOf(1.0, 2.0, 3.0, 4.0, 5.0, 10.0)
    val typeFilters = listOf("All", "Lost", "Found")

    // A single effect cancels obsolete searches when location or filters change.
    LaunchedEffect(userLat, userLng, selectedRadiusKm, selectedType, refreshVersion) {
        val lat = userLat ?: return@LaunchedEffect
        val lng = userLng ?: return@LaunchedEffect
        try {
            isLoading = true
            errorMessage = null
            nearbyReports = emptyList()
            selectedReport = null
            val apiType = when (selectedType.uppercase()) {
                "LOST" -> "LOST"
                "FOUND" -> "FOUND"
                else -> null // ALL
            }

            loadNearbyReportPages(fetchPage = { page, size ->
                val response = RetrofitInstance.getApi(context).getNearbyReports(
                    latitude = lat,
                    longitude = lng,
                    radiusKm = selectedRadiusKm,
                    type = apiType,
                    page = page,
                    size = size
                )
                if (!response.isSuccessful) {
                    throw HttpException(response)
                }
                response.body().orEmpty()
            }, onReports = { nearbyReports = it })
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            errorMessage = "Failed to load nearby items (${e.code()})"
        } catch (e: Exception) {
            errorMessage = "Network error: ${e.localizedMessage ?: "Unable to connect"}"
        } finally {
            isLoading = false
        }
    }

    // Function to acquire user's current GPS location
    fun refreshLocation() {
        manualLocation = false
        locationPermissionGranted = LocationHelper.hasLocationPermission(context)
        isLocating = true
        locationRevision++
    }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, locationPermissionGranted, manualLocation, locationRevision) {
        var stopUpdates: (() -> Unit)? = null
        fun startUpdates() {
            stopUpdates?.invoke()
            stopUpdates = null
            locationPermissionGranted = LocationHelper.hasLocationPermission(context)
            if (manualLocation) return
            isLocating = true
            stopUpdates = LocationHelper.observeLocation(context, onLocation = { location ->
                userLat = location.latitude
                userLng = location.longitude
                isLocating = false
                locationMessage = null
            }, onError = { message ->
                isLocating = false
                locationMessage = message
            })
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> startUpdates()
                Lifecycle.Event.ON_PAUSE -> { stopUpdates?.invoke(); stopUpdates = null }
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) startUpdates()
        onDispose { lifecycle.removeObserver(observer); stopUpdates?.invoke() }
    }

    LaunchedEffect(userLat, userLng, manualLocation) {
        val lat = userLat ?: return@LaunchedEffect
        val lng = userLng ?: return@LaunchedEffect
        if (!manualLocation) {
            userLocationAddress = "Live location · " + LocationHelper.reverseGeocode(context, lat, lng)
        }
    }

    // Permission launcher
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            refreshLocation()
        } else {
            locationPermissionGranted = false
            isLocating = false
            locationMessage = "Allow location access or choose a search location on the map."
            userLocationAddress = "Location permission needed"
        }
    }

    // Initial load: check permission and obtain location
    LaunchedEffect(Unit) {
        if (LocationHelper.hasLocationPermission(context)) {
            refreshLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Trigger refresh when radius or filter changes
    fun onRadiusSelected(newRadius: Double) {
        selectedRadiusKm = newRadius
        selectedReport = null
    }

    fun onTypeSelected(newType: String) {
        selectedType = newType
        selectedReport = null
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Nearby Items",
                            style = AppTypography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.NearMe,
                                contentDescription = null,
                                tint = AppColors.TextSecondary,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = userLocationAddress,
                                style = AppTypography.bodySmall.copy(
                                    color = AppColors.TextSecondary,
                                    fontSize = 11.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 240.dp)
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = AppColors.TextPrimary
                        )
                    }
                },
                actions = {
                    // Manual Location / GPS refresh button
                    IconButton(onClick = { showMapPicker = true }) {
                        Icon(
                            imageVector = Icons.Outlined.EditLocationAlt,
                            contentDescription = "Change Location",
                            tint = AppColors.TextPrimary
                        )
                    }
                    IconButton(onClick = {
                        if (LocationHelper.hasLocationPermission(context)) refreshLocation()
                        else locationPermissionLauncher.launch(arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                    }) {
                        if (isLocating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = AppColors.Primary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.MyLocation,
                                contentDescription = "Refresh GPS",
                                tint = AppColors.TextPrimary
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = BackgroundColor
    ) { padding ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // -------------------------------------------------------------
            // 1. INTERACTIVE MAP SECTION
            // -------------------------------------------------------------
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    if (userLat != null && userLng != null) FindItOsmMapView(
                        userLatitude = userLat,
                        userLongitude = userLng,
                        reports = nearbyReports,
                        selectedReport = selectedReport,
                        followUserLocation = true,
                        locationLabel = if (manualLocation) "Search location" else "Your location",
                        onMarkerClick = { report ->
                            selectedReport = report
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                    )
                    else Surface(modifier = Modifier.fillMaxWidth().height(280.dp), shape = RoundedCornerShape(16.dp)) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            if (isLocating) CircularProgressIndicator()
                            Text(locationMessage ?: "Waiting for your current location…", modifier = Modifier.padding(12.dp))
                            TextButton(onClick = { showMapPicker = true }) { Text("Choose on map") }
                        }
                    }

                    // Top Banner if GPS permission not granted
                    if (!LocationHelper.hasLocationPermission(context)) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(8.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFFEF3C7),
                            border = BorderStroke(1.dp, Color(0xFFFDE68A))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOff,
                                    contentDescription = null,
                                    tint = Color(0xFFD97706),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Tap to enable GPS for precise nearby items",
                                    style = AppTypography.labelSmall.copy(color = Color(0xFF92400E)),
                                    modifier = Modifier.clickable {
                                        locationPermissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (locationMessage != null && userLat != null) {
                item { Text(locationMessage!!, modifier = Modifier.padding(horizontal = 16.dp), color = AppColors.Error) }
            }

            // -------------------------------------------------------------
            // 2. SELECTED MARKER PREVIEW CARD (When Marker is tapped)
            // -------------------------------------------------------------
            if (selectedReport != null) {
                item {
                    val report = selectedReport!!
                    val isLost = report.type == ReportType.LOST
                    val statusText = if (isLost) "LOST" else "FOUND"
                    val statusBg = if (isLost) AppColors.ErrorBg else AppColors.SuccessBg
                    val statusColor = if (isLost) AppColors.Error else AppColors.Success
                    val distStr = if (report.distanceKm != null) "${report.distanceKm} km away" else ""
                    val img = report.imageUrls?.firstOrNull()

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clickable { report.id?.let { onReportClick(it) } },
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.5.dp, if (isLost) AppColors.Error else AppColors.Success),
                        shadowElevation = 4.dp
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = statusBg
                                    ) {
                                        Text(
                                            text = statusText,
                                            style = AppTypography.labelSmall.copy(
                                                color = statusColor,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp
                                            ),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    if (distStr.isNotEmpty()) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "• $distStr",
                                            style = AppTypography.labelSmall.copy(
                                                color = AppColors.TextSecondary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = { selectedReport = null },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Dismiss",
                                        tint = AppColors.TextHint,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(AppColors.SecondaryBackground),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!img.isNullOrBlank()) {
                                        AsyncImage(
                                            model = img,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Outlined.Inventory2,
                                            contentDescription = null,
                                            tint = AppColors.TextHint,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = report.title ?: "Reported Item",
                                        style = AppTypography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = report.location?.address ?: "Campus Area",
                                        style = AppTypography.bodySmall.copy(color = AppColors.TextSecondary),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Button(
                                    onClick = { report.id?.let { onReportClick(it) } },
                                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                                    shape = RoundedCornerShape(20.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text("View Details", style = AppTypography.labelSmall.copy(color = Color.White))
                                }
                            }
                        }
                    }
                }
            }

            // -------------------------------------------------------------
            // 3. RADIUS SELECTOR (1 km, 2 km, 3 km, 4 km, 5 km, 10 km)
            // -------------------------------------------------------------
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Text(
                        text = "Search Radius",
                        style = AppTypography.labelMedium.copy(
                            color = AppColors.TextSecondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(radiusOptions) { radius ->
                            val isSelected = Math.abs(selectedRadiusKm - radius) < 0.001
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (isSelected) AppColors.Primary else AppColors.SecondaryBackground,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) AppColors.Primary else AppColors.BorderDefault
                                ),
                                modifier = Modifier.clickable { onRadiusSelected(radius) }
                            ) {
                                Text(
                                    text = "${radius.toInt()} km",
                                    style = AppTypography.labelMedium.copy(
                                        color = if (isSelected) Color.White else AppColors.TextPrimary,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // -------------------------------------------------------------
            // 4. TYPE FILTER (All, Lost, Found)
            // -------------------------------------------------------------
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    FilterChipRow(
                        chips = typeFilters,
                        selected = selectedType,
                        onSelect = { onTypeSelected(it) }
                    )
                }
            }

            // -------------------------------------------------------------
            // 5. LIST HEADER & COUNT
            // -------------------------------------------------------------
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (userLat == null) "Waiting for location" else "${nearbyReports.size} items within ${selectedRadiusKm.toInt()} km",
                        style = AppTypography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = AppColors.TextPrimary
                        )
                    )
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = AppColors.Primary,
                            strokeWidth = 2.dp
                        )
                    }
                }
            }

            // Error banner if any
            if (errorMessage != null) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = AppColors.ErrorBg,
                        border = BorderStroke(1.dp, Color(0xFFFECACA))
                    ) {
                        Column {
                            Text(
                                text = errorMessage!!,
                                color = AppColors.Error,
                                style = AppTypography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                            TextButton(onClick = { refreshVersion++ }) { Text("Retry") }
                        }
                    }
                }
            }

            // -------------------------------------------------------------
            // 6. NEARBY ITEMS LIST (Sorted by distance)
            // -------------------------------------------------------------
            if (userLat == null || userLng == null) {
                item { Text("Nearby items will appear once a location is available.", modifier = Modifier.padding(16.dp)) }
            } else if (!isLoading && errorMessage == null && nearbyReports.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Outlined.LocationOff,
                        title = "No Items in this Area",
                        description = "No lost or found reports within ${selectedRadiusKm.toInt()} km. Try expanding the radius or changing filter.",
                        actionLabel = if (selectedRadiusKm < 10.0) "Expand to 10 km" else null,
                        onAction = { onRadiusSelected(10.0) }
                    )
                }
            } else {
                items(nearbyReports) { report ->
                    val id = report.id ?: ""
                    val title = report.title ?: "Reported Item"
                    val isLost = report.type == ReportType.LOST
                    val statusText = if (isLost) "Lost" else "Found"
                    val statusColor = if (isLost) AppColors.Error else AppColors.Success
                    val distText = if (report.distanceKm != null) "${report.distanceKm} km" else "nearby"
                    val campusAddress = report.location?.address?.ifBlank { "Campus" } ?: "Campus"
                    val reportDate = report.reportDate ?: report.reportedAt ?: ""
                    val img = report.imageUrls?.firstOrNull()

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clickable { if (id.isNotEmpty()) onReportClick(id) },
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, AppColors.BorderDefault)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Thumbnail
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(AppColors.SecondaryBackground),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!img.isNullOrBlank()) {
                                    AsyncImage(
                                        model = img,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Inventory2,
                                        contentDescription = null,
                                        tint = AppColors.TextHint,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    style = AppTypography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = statusText,
                                        style = AppTypography.bodySmall.copy(
                                            color = statusColor,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    )
                                    Text(
                                        text = " • $distText",
                                        style = AppTypography.bodySmall.copy(
                                            color = AppColors.TextPrimary,
                                            fontWeight = FontWeight.Medium
                                        )
                                    )
                                    if (reportDate.isNotBlank()) {
                                        Text(
                                            text = " • $reportDate",
                                            style = AppTypography.bodySmall.copy(color = AppColors.TextSecondary),
                                            maxLines = 1
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.LocationOn,
                                        contentDescription = null,
                                        tint = AppColors.TextHint,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = campusAddress,
                                        style = AppTypography.bodySmall.copy(
                                            color = AppColors.TextSecondary,
                                            fontSize = 11.sp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Details",
                                tint = AppColors.TextHint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Modal Sheet for choosing a manual center location on map
    if (showMapPicker) {
        MapLocationPickerSheet(
            initialLatitude = userLat,
            initialLongitude = userLng,
            onConfirmLocation = { lat, lng, addr ->
                manualLocation = true
                locationMessage = null
                isLocating = false
                userLat = lat
                userLng = lng
                userLocationAddress = "Search location · $addr"
                showMapPicker = false
                refreshVersion++
                Toast.makeText(context, "Search location updated", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showMapPicker = false }
        )
    }
}
