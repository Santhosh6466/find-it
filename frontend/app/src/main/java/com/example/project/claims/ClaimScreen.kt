package com.example.project.claims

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
import com.example.project.network.CloudinaryUploader
import com.example.project.network.RetrofitInstance
import com.example.project.ui.theme.*
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClaimScreen(
    reportId: String,
    onBack: () -> Unit,
    onSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    var proofText by remember { mutableStateOf("") }
    var secretMark by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }
    var loading by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    fun getTempUri(): Uri {
        val tempFile = File(context.cacheDir, "claim_camera_tmp_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tempFile)
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) selectedImageUri = uri
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempCameraUri != null) {
            selectedImageUri = tempCameraUri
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
                        text = "Claim Verification",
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
            // Notice Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = AppColors.SecondaryBackground,
                border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Security,
                        contentDescription = null,
                        tint = AppColors.TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "To prevent false claims, provide specific details or evidence that proves you are the genuine owner of this item.",
                        style = AppTypography.bodySmall.copy(
                            color = AppColors.TextSecondary,
                            lineHeight = 18.sp
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Proof Description
            AppTextField(
                value = proofText,
                onValueChange = { proofText = it },
                label = "Ownership Proof & Description *",
                placeholder = "Describe marks, receipts, purchase dates, contents, or distinctive details...",
                minLines = 4,
                maxLines = 6
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Secret Identifier / Verification Detail
            AppTextField(
                value = secretMark,
                onValueChange = { secretMark = it },
                label = "Unique Identification (Optional)",
                placeholder = "e.g. Serial number, student ID inside, passcode wallpaper"
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Proof Photo Upload
            Text(
                text = "Attach Proof Photo (Receipt / Photo with item)",
                style = AppTypography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.TextPrimary
                )
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (selectedImageUri != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, AppColors.BorderDefault, RoundedCornerShape(14.dp))
                ) {
                    AsyncImage(
                        model = selectedImageUri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .size(32.dp)
                            .clickable { selectedImageUri = null },
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.7f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Remove",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Camera card
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(100.dp)
                            .clickable {
                                val uri = getTempUri()
                                tempCameraUri = uri
                                permissionLauncher.launch(android.Manifest.permission.CAMERA)
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = AppColors.InputBackground,
                        border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoCamera,
                                contentDescription = null,
                                tint = AppColors.TextPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Take Photo",
                                style = AppTypography.labelMedium.copy(fontWeight = FontWeight.Medium)
                            )
                        }
                    }

                    // Gallery card
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(100.dp)
                            .clickable { galleryLauncher.launch("image/*") },
                        shape = RoundedCornerShape(12.dp),
                        color = AppColors.InputBackground,
                        border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoLibrary,
                                contentDescription = null,
                                tint = AppColors.TextPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Choose Gallery",
                                style = AppTypography.labelMedium.copy(fontWeight = FontWeight.Medium)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Submit Button
            AppButton(
                text = "Submit Claim Request",
                isLoading = loading,
                onClick = {
                    if (proofText.isBlank()) {
                        Toast.makeText(context, "Please describe your proof of ownership", Toast.LENGTH_SHORT).show()
                        return@AppButton
                    }
                    scope.launch {
                        try {
                            loading = true
                            var proofUrl = "https://images.unsplash.com/photo-1544816155-12df9643f363?auto=format&fit=crop&w=600&q=80"
                            if (selectedImageUri != null) {
                                val uploaded = CloudinaryUploader.uploadImage(context, selectedImageUri!!)
                                if (uploaded != null) proofUrl = uploaded
                            }
                            val fullProof = if (secretMark.isNotBlank()) {
                                "$proofText\n[Verification Detail]: $secretMark"
                            } else {
                                proofText
                            }
                            val req = CreateClaimRequest(
                                reportId = reportId,
                                proofText = fullProof,
                                proofImages = listOf(proofUrl)
                            )
                            val res = RetrofitInstance.getApi(context).createClaim(req)
                            if (res.isSuccessful) {
                                Toast.makeText(context, "Claim Submitted for Review!", Toast.LENGTH_LONG).show()
                                onSuccess()
                            } else {
                                Toast.makeText(context, "Submission failed: ${res.code()}", Toast.LENGTH_SHORT).show()
                            }
                        } catch (e: Exception) {
                            Log.e("APP_DEBUG", "CreateClaim failed", e)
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
}
