package com.example.project.screens

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.project.components.*
import com.example.project.components.map.MapLocationPickerSheet
import com.example.project.location.LocationHelper
import com.example.project.model.CreateReportUiState
import com.example.project.model.ReportTypeUi
import com.example.project.model.reportCategories
import com.example.project.ui.theme.AppColors
import com.example.project.ui.theme.AppTypography
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateFoundReportScreen(
    uiState: CreateReportUiState,
    selectedCategory: String?,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onLocationChange: (String) -> Unit,
    onDateChange: (String) -> Unit,
    onCategorySelect: (String) -> Unit,
    onPickImage: () -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit
) {
    var secretIdentifier by remember { mutableStateOf("") }
    val scrollState = rememberScrollState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showMapPicker by remember { mutableStateOf(false) }
    var isDetectingLocation by remember { mutableStateOf(false) }

    fun fetchGps() {
        if (!LocationHelper.hasLocationPermission(context)) {
            Toast.makeText(context, "Location permission required", Toast.LENGTH_SHORT).show()
            return
        }
        if (!LocationHelper.isLocationEnabled(context)) {
            Toast.makeText(context, "GPS is off. Please enable GPS in settings.", Toast.LENGTH_SHORT).show()
            return
        }
        isDetectingLocation = true
        LocationHelper.getCurrentLocation(
            context = context,
            onSuccess = { lat, lng ->
                scope.launch {
                    val addr = LocationHelper.reverseGeocode(context, lat, lng)
                    onLocationChange(addr)
                    isDetectingLocation = false
                    Toast.makeText(context, "Location updated from GPS", Toast.LENGTH_SHORT).show()
                }
            },
            onError = { err ->
                isDetectingLocation = false
                Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
            }
        )
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchGps()
        } else {
            Toast.makeText(context, "Permission denied. You can select location on map.", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Report Found Item", style = AppTypography.headlineMedium) },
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
                    TypeChip(type = ReportTypeUi.FOUND, modifier = Modifier.padding(end = 16.dp))
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = Color.White
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            ImageUploadZone(
                imageUrl = uiState.imageUrl,
                isUploading = uiState.isUploading,
                onPickImage = onPickImage,
                label = "Upload item photo",
                subLabel = "Helps owner recognize their item"
            )

            Spacer(modifier = Modifier.height(18.dp))

            AppTextField(
                value = uiState.title,
                onValueChange = onTitleChange,
                label = "Item Title *",
                placeholder = "e.g. Blue Dell Laptop Charger",
                isError = uiState.titleError != null,
                errorMessage = uiState.titleError
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Location Action Row: Choose on Map & Current GPS
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { showMapPicker = true },
                    modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary)
                ) {
                    Icon(imageVector = Icons.Filled.Map, contentDescription = "Map Logo", tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Choose on Map", style = AppTypography.labelMedium.copy(color = Color.White, fontWeight = FontWeight.Bold))
                }

                OutlinedButton(
                    onClick = {
                        if (LocationHelper.hasLocationPermission(context)) {
                            fetchGps()
                        } else {
                            permLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    },
                    modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = AppColors.SecondaryBackground),
                    border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault),
                    enabled = !isDetectingLocation
                ) {
                    Icon(imageVector = Icons.Default.MyLocation, contentDescription = null, tint = AppColors.Primary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isDetectingLocation) "Detecting..." else "Current GPS", style = AppTypography.labelMedium.copy(color = AppColors.TextPrimary))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Location TextField with embedded Map Logo button
            AppTextField(
                value = uiState.location,
                onValueChange = onLocationChange,
                label = "Found Location *",
                placeholder = "Tap map logo to select or type location...",
                isError = uiState.locationError != null,
                errorMessage = uiState.locationError,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Place,
                        contentDescription = "Pin",
                        tint = AppColors.Primary,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    Surface(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .clickable { showMapPicker = true },
                        shape = RoundedCornerShape(16.dp),
                        color = AppColors.Primary
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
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

            Spacer(modifier = Modifier.height(14.dp))

            AppTextField(
                value = uiState.description,
                onValueChange = onDescriptionChange,
                label = "Public Description *",
                placeholder = "General description visible to all students...",
                minLines = 3,
                maxLines = 4,
                isError = uiState.descriptionError != null,
                errorMessage = uiState.descriptionError
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Private Verification Detail
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = AppColors.SecondaryBackground,
                border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Secret Identifier (for owner verification)",
                        style = AppTypography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Keep this hidden from public view to verify claimants.",
                        style = AppTypography.bodySmall.copy(color = AppColors.TextSecondary)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    AppTextField(
                        value = secretIdentifier,
                        onValueChange = { secretIdentifier = it },
                        label = "",
                        placeholder = "e.g. Keyring brand, initials scratched on back"
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text("Category *", style = AppTypography.labelMedium)
            Spacer(modifier = Modifier.height(8.dp))
            CategoryGrid(
                categories = reportCategories,
                selected = selectedCategory,
                onSelect = onCategorySelect
            )

            Spacer(modifier = Modifier.height(28.dp))

            AppButton(
                text = "Submit Found Report",
                isLoading = uiState.isLoading,
                onClick = onSubmit
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showMapPicker) {
        MapLocationPickerSheet(
            initialLatitude = 31.2500,
            initialLongitude = 75.7000,
            onConfirmLocation = { _, _, addr ->
                onLocationChange(addr)
                showMapPicker = false
                Toast.makeText(context, "Location updated from map", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showMapPicker = false }
        )
    }
}

@Preview
@Composable
fun CreateFoundReportScreenPreview() {
    CreateFoundReportScreen(
        uiState = CreateReportUiState(),
        selectedCategory = "Electronics",
        onTitleChange = {},
        onDescriptionChange = {},
        onLocationChange = {},
        onDateChange = {},
        onCategorySelect = {},
        onPickImage = {},
        onSubmit = {},
        onBack = {}
    )
}
