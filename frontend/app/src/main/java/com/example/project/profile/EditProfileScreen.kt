package com.example.project.profile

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
import coil.compose.AsyncImage
import com.example.project.components.AppButton
import com.example.project.components.AppTextField
import com.example.project.network.CloudinaryUploader
import com.example.project.network.RetrofitInstance
import com.example.project.network.TokenManager
import com.example.project.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(
    onBack: () -> Unit,
    onSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val myId = remember { TokenManager.getUserId(context) ?: "" }

    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf<String?>(null) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var loading by remember { mutableStateOf(false) }
    var initialLoading by remember { mutableStateOf(true) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) selectedUri = uri
    }

    LaunchedEffect(Unit) {
        scope.launch {
            try {
                val res = RetrofitInstance.getApi(context).getProfile(myId)
                if (res.isSuccessful) {
                    val user = res.body()
                    name = user?.name ?: ""
                    phone = user?.phone ?: ""
                    location = user?.location ?: ""
                    imageUrl = user?.profileImage
                }
            } catch (e: Exception) {
                Log.e("APP_DEBUG", "EditProfile load error", e)
            } finally {
                initialLoading = false
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Edit Profile",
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
        if (initialLoading) {
            Box(Modifier.fillMaxSize(), Alignment.Center) {
                CircularProgressIndicator(color = AppColors.Primary, strokeWidth = 2.dp)
            }
        } else {
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Avatar with Camera Overlay
                Box(
                    modifier = Modifier.size(104.dp),
                    contentAlignment = Alignment.BottomEnd
                ) {
                    Surface(
                        shape = CircleShape,
                        color = AppColors.SecondaryBackground,
                        border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        val displayImg = selectedUri ?: imageUrl ?: "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=200&q=80"
                        AsyncImage(
                            model = displayImg,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                        )
                    }

                    // Edit camera circle button
                    Surface(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable { imagePicker.launch("image/*") },
                        color = AppColors.Primary
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoCamera,
                                contentDescription = "Change Picture",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                AppTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Full Name",
                    placeholder = "e.g. Santhosh M."
                )

                Spacer(modifier = Modifier.height(16.dp))

                AppTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = "Phone Number",
                    placeholder = "+91 98765 43210"
                )

                Spacer(modifier = Modifier.height(16.dp))

                AppTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = "Campus Department / Hostel",
                    placeholder = "e.g. Block 34, Room 204"
                )

                Spacer(modifier = Modifier.height(36.dp))

                AppButton(
                    text = "Save Changes",
                    isLoading = loading,
                    onClick = {
                        scope.launch {
                            try {
                                loading = true
                                var finalImg = imageUrl
                                if (selectedUri != null) {
                                    val uploaded = CloudinaryUploader.uploadImage(context, selectedUri!!)
                                    if (uploaded != null) finalImg = uploaded
                                }
                                val req = UpdateProfileRequest(
                                    name = name.trim(),
                                    phone = phone.trim(),
                                    location = location.trim(),
                                    profileImage = finalImg
                                )
                                val res = RetrofitInstance.getApi(context).updateProfile(myId, req)
                                if (res.isSuccessful) {
                                    Toast.makeText(context, "Profile Updated", Toast.LENGTH_SHORT).show()
                                    onSuccess()
                                } else {
                                    Toast.makeText(context, "Update failed: ${res.code()}", Toast.LENGTH_SHORT).show()
                                }
                            } catch (e: Exception) {
                                Log.e("APP_DEBUG", "EditProfile update error", e)
                                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                            } finally {
                                loading = false
                            }
                        }
                    }
                )
            }
        }
    }
}
