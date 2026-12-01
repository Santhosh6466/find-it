package com.example.project.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.project.model.UserProfileUiModel
import com.example.project.ui.theme.AppColors
import com.example.project.ui.theme.AppTypography

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    user: UserProfileUiModel,
    onEditProfile: () -> Unit,
    onNotificationSettings: () -> Unit,
    onPrivacySettings: () -> Unit,
    onHelp: () -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit,
    onChangePhoto: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Profile", style = AppTypography.headlineMedium.copy(fontWeight = FontWeight.Bold)) },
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
                    IconButton(onClick = onEditProfile) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Settings",
                            tint = AppColors.TextPrimary
                        )
                    }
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Avatar (Mockup 10)
            Box(
                modifier = Modifier
                    .size(90.dp)
                    .clip(CircleShape)
                    .background(AppColors.SecondaryBackground)
                    .clickable { onChangePhoto() }
            ) {
                if (!user.profileImageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = user.profileImageUrl,
                        contentDescription = user.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(Modifier.fillMaxSize(), Alignment.Center) {
                        Text(
                            text = user.initial,
                            style = AppTypography.displayLarge.copy(color = AppColors.TextPrimary, fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = user.name,
                style = AppTypography.titleLarge.copy(fontWeight = FontWeight.Bold, color = AppColors.TextPrimary)
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = user.email,
                style = AppTypography.bodySmall.copy(color = AppColors.TextSecondary)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Student Badge (Mockup 10)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AppColors.SecondaryBackground,
                border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.School,
                        contentDescription = null,
                        tint = AppColors.TextPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Student",
                        style = AppTypography.labelSmall.copy(color = AppColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Stats row (Mockup 10: Reports / Claims / Resolved)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = user.totalReports.toString(), style = AppTypography.titleLarge.copy(fontWeight = FontWeight.Bold))
                        Text(text = "Reports", style = AppTypography.bodySmall.copy(color = AppColors.TextSecondary, fontSize = 12.sp))
                    }
                    Box(modifier = Modifier.width(1.dp).height(32.dp).background(AppColors.BorderDefault))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = user.pendingCount.toString(), style = AppTypography.titleLarge.copy(fontWeight = FontWeight.Bold))
                        Text(text = "Claims", style = AppTypography.bodySmall.copy(color = AppColors.TextSecondary, fontSize = 12.sp))
                    }
                    Box(modifier = Modifier.width(1.dp).height(32.dp).background(AppColors.BorderDefault))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = user.returnedCount.toString(), style = AppTypography.titleLarge.copy(fontWeight = FontWeight.Bold))
                        Text(text = "Resolved", style = AppTypography.bodySmall.copy(color = AppColors.TextSecondary, fontSize = 12.sp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Menu Items (Mockup 10)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault)
            ) {
                Column {
                    ProfileMenuRow(Icons.Outlined.Description, "My Reports", onClick = onEditProfile)
                    HorizontalDivider(color = AppColors.BorderDefault, thickness = 0.8.dp)
                    ProfileMenuRow(Icons.Outlined.Inventory2, "My Claims", onClick = onEditProfile)
                    HorizontalDivider(color = AppColors.BorderDefault, thickness = 0.8.dp)
                    ProfileMenuRow(Icons.Outlined.FavoriteBorder, "Saved Items", onClick = onEditProfile)
                    HorizontalDivider(color = AppColors.BorderDefault, thickness = 0.8.dp)
                    ProfileMenuRow(Icons.Outlined.Notifications, "Notifications", onClick = onNotificationSettings)
                    HorizontalDivider(color = AppColors.BorderDefault, thickness = 0.8.dp)
                    ProfileMenuRow(Icons.AutoMirrored.Outlined.HelpOutline, "Support / Help", onClick = onHelp)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault)
            ) {
                Column {
                    ProfileMenuRow(Icons.Outlined.Lock, "Change Password", onClick = onPrivacySettings)
                    HorizontalDivider(color = AppColors.BorderDefault, thickness = 0.8.dp)
                    ProfileMenuRow(Icons.AutoMirrored.Filled.ExitToApp, "Logout", tintColor = AppColors.Error, onClick = onSignOut)
                }
            }

            Spacer(modifier = Modifier.height(36.dp))
        }
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    label: String,
    tintColor: Color = AppColors.TextPrimary,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tintColor, modifier = Modifier.size(20.dp))
            Text(text = label, style = AppTypography.bodyMedium.copy(fontWeight = FontWeight.Medium, color = tintColor))
        }
        Icon(imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = AppColors.TextHint, modifier = Modifier.size(18.dp))
    }
}

@Preview
@Composable
fun ProfileScreenPreview() {
    ProfileScreen(
        user = UserProfileUiModel("Santhosh M.", "S", "santhosh@lpu.in", "+91 98765 43210", "Block 34", true, null, 8, 3, 4),
        onEditProfile = {},
        onNotificationSettings = {},
        onPrivacySettings = {},
        onHelp = {},
        onSignOut = {},
        onBack = {},
        onChangePhoto = {}
    )
}
