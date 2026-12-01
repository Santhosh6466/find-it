package com.example.project.reports

import android.Manifest
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.project.components.*
import com.example.project.components.map.FindItOsmMapView
import com.example.project.components.map.MapLocationPickerSheet
import com.example.project.location.LocationHelper
import com.example.project.network.CloudinaryUploader
import com.example.project.network.RetrofitInstance
import com.example.project.ui.theme.*
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateReportScreen(
    initialType: ReportType = ReportType.LOST,
    onBack: () -> Unit,
    onSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Backpacks & Bags") }
    var address by remember { mutableStateOf("") }
    var latitude by remember { mutableStateOf<Double?>(null) }
    var longitude by remember { mutableStateOf<Double?>(null) }
    var isDetectingLocation by remember { mutableStateOf(false) }
    var showMapPicker by remember { mutableStateOf(false) }

    var description by remember { mutableStateOf("") }
    var privateDetails by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(initialType) }
    var loading by remember { mutableStateOf(false) }

    var selectedImages by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }
    var showCategoryMenu by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val categories = reportCategories

    fun fetchCurrentGpsLocation() {
        if (!LocationHelper.hasLocationPermission(context)) {
            Toast.makeText(context, "Location permission required", Toast.LENGTH_SHORT).show()
            return
        }
        if (!LocationHelper.isLocationEnabled(context)) {
            Toast.makeText(context, "GPS is turned off. Please turn on Location in settings.", Toast.LENGTH_LONG).show()
            return
        }

        isDetectingLocation = true
        LocationHelper.getCurrentLocation(
            context = context,
            onSuccess = { lat, lng ->
                latitude = lat
                longitude = lng
                scope.launch {
                    val resolved = LocationHelper.reverseGeocode(context, lat, lng)
                    address = resolved
                    isDetectingLocation = false
                    Toast.makeText(context, "Location detected successfully!", Toast.LENGTH_SHORT).show()
                }
            },
            onError = { errMsg ->
                isDetectingLocation = false
                Toast.makeText(context, errMsg, Toast.LENGTH_SHORT).show()
            }
        )
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fineGranted || coarseGranted) {
            fetchCurrentGpsLocation()
        } else {
            Toast.makeText(context, "Location permission denied. You can select manually using 'Choose on Map'.", Toast.LENGTH_LONG).show()
        }
    }

    fun getTempUri(): Uri {
        val tempFile = File(context.cacheDir, "report_camera_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tempFile)
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            selectedImages = (selectedImages + uris).take(5)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempCameraUri != null) {
            selectedImages = (selectedImages + tempCameraUri!!).take(5)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            val uri = getTempUri()
            tempCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            Toast.makeText(context, "Camera permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Report Item",
                        style = AppTypography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                    )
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
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = BackgroundColor
    ) { padding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // -------------------------------------------------------------
            // 1. SEGMENTED TOGGLE (Lost Item vs Found Item)
            // -------------------------------------------------------------
            SegmentedToggle(
                leftLabel = "Lost Item",
                rightLabel = "Found Item",
                isLeftSelected = type == ReportType.LOST,
                onLeftSelect = { type = ReportType.LOST },
                onRightSelect = { type = ReportType.FOUND }
            )

            Spacer(modifier = Modifier.height(24.dp))

            // -------------------------------------------------------------
            // 2. ITEM DETAILS SECTION
            // -------------------------------------------------------------
            Text(
                text = "Item Details",
                style = AppTypography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = AppColors.TextPrimary
                )
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Title *
            AppTextField(
                value = title,
                onValueChange = { title = it },
                label = "Title *",
                placeholder = "e.g. Black Backpack"
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Category * (Dropdown)
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Category *",
                    style = AppTypography.labelMedium.copy(fontWeight = FontWeight.Medium),
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clickable { showCategoryMenu = true },
                        shape = RoundedCornerShape(12.dp),
                        color = AppColors.InputBackground,
                        border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = category,
                                style = AppTypography.bodyMedium.copy(color = AppColors.TextPrimary)
                            )
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = AppColors.TextSecondary
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showCategoryMenu,
                        onDismissRequest = { showCategoryMenu = false },
                        modifier = Modifier
                            .fillMaxWidth(0.9f)
                            .background(Color.White)
                    ) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat, style = AppTypography.bodyMedium) },
                                onClick = {
                                    category = cat
                                    showCategoryMenu = false
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // -------------------------------------------------------------
            // 3. LOCATION SECTION (GPS & Interactive Map Selection)
            // -------------------------------------------------------------
            Text(
                text = "Location *",
                style = AppTypography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = AppColors.TextPrimary
                )
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Pin the accurate campus location where the item was lost or found",
                style = AppTypography.bodySmall.copy(color = AppColors.TextSecondary)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Location Action Buttons: Choose on Map / Current GPS
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Choose on Map Button (Prominent with Map Logo)
                Button(
                    onClick = { showMapPicker = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Map,
                        contentDescription = "Map Logo",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Choose on Map",
                        style = AppTypography.labelMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                // Use Current Location Button
                OutlinedButton(
                    onClick = {
                        if (LocationHelper.hasLocationPermission(context)) {
                            fetchCurrentGpsLocation()
                        } else {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = AppColors.SecondaryBackground),
                    border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault),
                    enabled = !isDetectingLocation
                ) {
                    if (isDetectingLocation) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = AppColors.Primary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Detecting...", style = AppTypography.labelMedium)
                    } else {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = null,
                            tint = AppColors.Primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Current GPS",
                            style = AppTypography.labelMedium.copy(
                                color = AppColors.TextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Address Text Field with prominent embedded Map Logo button
            AppTextField(
                value = address,
                onValueChange = { address = it },
                label = "Selected Address / Landmark *",
                placeholder = "Tap map icon to select or type location...",
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Place,
                        contentDescription = "Location Pin",
                        tint = AppColors.Primary,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    Surface(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .clickable { showMapPicker = true },
                        shape = RoundedCornerShape(18.dp),
                        color = AppColors.Primary
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Map,
                                contentDescription = "Map Logo",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Map",
                                style = AppTypography.labelSmall.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            // If coordinates not selected yet, show an interactive "Select on Map" card
            if (latitude == null || longitude == null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showMapPicker = true },
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFF9FAFB),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE5E7EB))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = AppColors.Primary,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Map,
                                    contentDescription = "Map Logo",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Select Location on Map",
                                style = AppTypography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Tap here to drop a pin on campus map",
                                style = AppTypography.bodySmall.copy(color = AppColors.TextSecondary)
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = AppColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            } else {
                // Coordinates Badge & Change Location Action
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFFF3F4F6)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = AppColors.Success,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = String.format("GPS: %.4f, %.4f", latitude, longitude),
                                style = AppTypography.labelSmall.copy(color = AppColors.TextSecondary)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.clickable { showMapPicker = true },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Map,
                            contentDescription = "Map Logo",
                            tint = AppColors.Primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Change on Map",
                            style = AppTypography.labelMedium.copy(
                                color = AppColors.Primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Map Preview showing selected location
                val previewReport = remember(latitude, longitude, address) {
                    NearbyReportResponse(
                        id = "preview",
                        title = address.ifBlank { "Selected Location" },
                        description = null,
                        category = category,
                        type = type,
                        status = "OPEN",
                        imageUrls = null,
                        location = Location(address, latitude, longitude),
                        distanceKm = 0.0,
                        reportedAt = null,
                        reportDate = null,
                        createdAt = null
                    )
                }

                FindItOsmMapView(
                    userLatitude = latitude,
                    userLongitude = longitude,
                    reports = listOf(previewReport),
                    selectedReport = previewReport,
                    onMarkerClick = {},
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    initialZoom = 16.0
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Description * (Visible to everyone)
            AppTextField(
                value = description,
                onValueChange = { description = it },
                label = "Description *",
                placeholder = "Describe the item (visible to everyone)",
                minLines = 3,
                maxLines = 5
            )

            Spacer(modifier = Modifier.height(18.dp))

            // -------------------------------------------------------------
            // 4. PRIVATE DETAILS
            // -------------------------------------------------------------
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Private Details (for verification)",
                    style = AppTypography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.TextPrimary
                    )
                )
                IconButton(
                    onClick = { showInfoDialog = true },
                    modifier = Modifier.size(18.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "Info",
                        tint = AppColors.TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Hidden from public view. Only admins & legitimate claimants will verify this.",
                style = AppTypography.bodySmall.copy(
                    color = AppColors.TextHint,
                    fontSize = 12.sp
                )
            )
            Spacer(modifier = Modifier.height(6.dp))

            AppTextField(
                value = privateDetails,
                onValueChange = { privateDetails = it },
                label = "",
                placeholder = "e.g. serial number, wallpaper, secret mark",
                minLines = 2,
                maxLines = 3
            )

            Spacer(modifier = Modifier.height(20.dp))

            // -------------------------------------------------------------
            // 5. ADD PHOTOS (Up to 5)
            // -------------------------------------------------------------
            Text(
                text = "Add Photos (up to 5)",
                style = AppTypography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.TextPrimary
                )
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Camera Slot
                Surface(
                    modifier = Modifier
                        .size(68.dp)
                        .clickable { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    shape = RoundedCornerShape(12.dp),
                    color = AppColors.SecondaryBackground,
                    border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoCamera,
                            contentDescription = "Camera",
                            tint = AppColors.TextPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                // Image Previews
                selectedImages.forEachIndexed { index, uri ->
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, AppColors.BorderDefault, RoundedCornerShape(12.dp))
                    ) {
                        AsyncImage(
                            model = uri,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        // Delete cross
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(3.dp)
                                .size(18.dp)
                                .clickable {
                                    selectedImages = selectedImages.filterIndexed { i, _ -> i != index }
                                },
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.7f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Remove",
                                    tint = Color.White,
                                    modifier = Modifier.size(10.dp)
                                )
                            }
                        }
                    }
                }

                // Plus Add Slot
                if (selectedImages.size < 5) {
                    Surface(
                        modifier = Modifier
                            .size(68.dp)
                            .clickable { galleryLauncher.launch("image/*") },
                        shape = RoundedCornerShape(12.dp),
                        color = AppColors.SecondaryBackground,
                        border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Add",
                                tint = AppColors.TextSecondary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // -------------------------------------------------------------
            // 6. SUBMIT BUTTON
            // -------------------------------------------------------------
            AppButton(
                text = "Submit Report",
                isLoading = loading,
                onClick = {
                    if (title.isBlank() || description.isBlank() || address.isBlank()) {
                        Toast.makeText(context, "Please fill in title, location address and description", Toast.LENGTH_SHORT).show()
                        return@AppButton
                    }
                    scope.launch {
                        try {
                            loading = true
                            val imageUrls = mutableListOf<String>()
                            for (uri in selectedImages) {
                                val url = CloudinaryUploader.uploadImage(context, uri)
                                if (url != null) imageUrls.add(url)
                            }
                            if (imageUrls.isEmpty()) {
                                imageUrls.add(
                                    if (type == ReportType.LOST)
                                        "https://images.unsplash.com/photo-1553062407-98eeb64c6a62?auto=format&fit=crop&w=600&q=80"
                                    else
                                        "https://images.unsplash.com/photo-1544816155-12df9643f363?auto=format&fit=crop&w=600&q=80"
                                )
                            }
                            val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                            val req = CreateReportRequest(
                                title = title.trim(),
                                description = description.trim(),
                                privateDescription = privateDetails.trim().ifEmpty { null },
                                category = category,
                                type = type,
                                imageUrls = imageUrls,
                                reportDate = dateStr,
                                location = Location(
                                    address = address.trim(),
                                    latitude = latitude,
                                    longitude = longitude
                                ),
                                hideContact = false
                            )
                            val res = RetrofitInstance.getApi(context).createReport(req)
                            if (res.isSuccessful) {
                                Toast.makeText(context, "Report Submitted Successfully!", Toast.LENGTH_SHORT).show()
                                onSuccess()
                            } else {
                                Toast.makeText(context, "Submission failed: ${res.code()}", Toast.LENGTH_SHORT).show()
                            }
                        } catch (e: Exception) {
                            Log.e("APP_DEBUG", "CreateReport failed", e)
                            Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                        } finally {
                            loading = false
                        }
                    }
                }
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showMapPicker) {
        MapLocationPickerSheet(
            initialLatitude = latitude,
            initialLongitude = longitude,
            onConfirmLocation = { lat, lng, addr ->
                latitude = lat
                longitude = lng
                address = addr
                showMapPicker = false
                Toast.makeText(context, "Location updated from map!", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showMapPicker = false }
        )
    }

    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            title = {
                Text(
                    text = "Private Details",
                    style = AppTypography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(
                    text = "Private details are never shown publicly in the listing. When a student attempts to claim this item, they must verify specific private details (such as a serial number, brand tag, or secret mark) to prove legitimate ownership.",
                    style = AppTypography.bodyMedium.copy(color = AppColors.TextSecondary)
                )
            },
            confirmButton = {
                TextButton(onClick = { showInfoDialog = false }) {
                    Text("Understood", color = AppColors.Primary, fontWeight = FontWeight.Bold)
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(16.dp)
        )
    }
}
