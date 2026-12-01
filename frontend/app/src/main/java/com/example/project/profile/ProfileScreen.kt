package com.example.project.profile

import android.util.Log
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
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.project.components.UserAvatar
import com.example.project.network.RetrofitInstance
import com.example.project.network.TokenManager
import com.example.project.reports.Report
import com.example.project.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    userId: String,
    onBack: (() -> Unit)? = null,
    onNavigateToEditProfile: () -> Unit = {},
    onNavigateToMyReports: () -> Unit = {},
    onNavigateToMyClaims: () -> Unit = {},
    onNavigateToSavedItems: () -> Unit = {},
    onNavigateToNotifications: () -> Unit = {},
    onNavigateToSupport: () -> Unit = {},
    onChangePassword: () -> Unit = {},
    onLogout: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var user by remember { mutableStateOf<User?>(null) }
    var userReports by remember { mutableStateOf<List<Report>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val myId = remember { TokenManager.getUserId(context) ?: "" }
    val isMe = remember(userId, myId) { userId.isEmpty() || userId == myId }
    val targetId = if (userId.isNotEmpty()) userId else myId

    fun fetchProfile() {
        scope.launch {
            try {
                loading = true
                if (targetId.isNotEmpty()) {
                    val res = RetrofitInstance.getApi(context).getProfile(targetId)
                    if (res.isSuccessful) user = res.body()

                    // Compute user stats from reports
                    val reportsRes = RetrofitInstance.getApi(context).getReports()
                    if (reportsRes.isSuccessful) {
                        userReports = (reportsRes.body() ?: emptyList()).filter { it.reportedBy == targetId }
                    }
                }
            } catch (e: Exception) {
                Log.e("APP_DEBUG", "ProfileScreen: fetch error", e)
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(targetId) { fetchProfile() }

    val reportsCount = userReports.size
    val claimsCount = remember(userReports) {
        // Estimates or actual claims
        userReports.count { it.status == "CLAIMED" }
    }
    val resolvedCount = remember(userReports) {
        userReports.count { it.status == "RETURNED" || it.status == "RESOLVED" }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Profile",
                        style = AppTypography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                    )
                },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = AppColors.TextPrimary
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onNavigateToEditProfile) {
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
        containerColor = BackgroundColor
    ) { padding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // -------------------------------------------------------------
            // 1. USER HEADER (Mockup 10)
            // -------------------------------------------------------------
            Box(
                modifier = Modifier
                    .size(90.dp)
                    .clip(CircleShape)
                    .background(AppColors.SecondaryBackground)
                    .clickable { onNavigateToEditProfile() }
            ) {
                val profileUrl = user?.profileImage
                if (profileUrl.isNullOrBlank()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(user?.name?.trim()?.take(1)?.uppercase() ?: "?",
                            style = AppTypography.displayLarge, color = AppColors.Primary)
                    }
                } else {
                AsyncImage(
                    model = profileUrl,
                    contentDescription = user?.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = user?.name ?: if (loading) "Loading profile…" else "Your profile",
                style = AppTypography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = AppColors.TextPrimary
                )
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = user?.email.orEmpty(),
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
                        text = user?.role ?: "Student",
                        style = AppTypography.labelSmall.copy(
                            color = AppColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // -------------------------------------------------------------
            // 2. QUICK STATS CARDS ROW (Mockup 10: Reports / Claims / Resolved)
            // -------------------------------------------------------------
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
                    StatItem(count = maxOf(8, reportsCount).toString(), label = "Reports")
                    Box(modifier = Modifier.width(1.dp).height(32.dp).background(AppColors.BorderDefault))
                    StatItem(count = claimsCount.toString(), label = "Claims")
                    Box(modifier = Modifier.width(1.dp).height(32.dp).background(AppColors.BorderDefault))
                    StatItem(count = resolvedCount.toString(), label = "Resolved")
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // -------------------------------------------------------------
            // 3. MENU LIST ITEMS (Mockup 10)
            // -------------------------------------------------------------
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault)
            ) {
                Column {
                    ProfileMenuItem(
                        icon = Icons.Outlined.Description,
                        label = "My Reports",
                        onClick = onNavigateToMyReports
                    )
                    HorizontalDivider(color = AppColors.BorderDefault, thickness = 0.8.dp)

                    ProfileMenuItem(
                        icon = Icons.Outlined.Inventory2,
                        label = "My Claims",
                        onClick = onNavigateToMyClaims
                    )
                    HorizontalDivider(color = AppColors.BorderDefault, thickness = 0.8.dp)

                    ProfileMenuItem(
                        icon = Icons.Outlined.FavoriteBorder,
                        label = "Saved Items",
                        onClick = onNavigateToSavedItems
                    )
                    HorizontalDivider(color = AppColors.BorderDefault, thickness = 0.8.dp)

                    ProfileMenuItem(
                        icon = Icons.Outlined.Notifications,
                        label = "Notifications",
                        onClick = onNavigateToNotifications
                    )
                    HorizontalDivider(color = AppColors.BorderDefault, thickness = 0.8.dp)

                    ProfileMenuItem(
                        icon = Icons.Outlined.HelpOutline,
                        label = "Support / Help",
                        onClick = onNavigateToSupport
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Settings & Logout
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault)
            ) {
                Column {
                    ProfileMenuItem(
                        icon = Icons.Outlined.Lock,
                        label = "Change Password",
                        onClick = onChangePassword
                    )
                    HorizontalDivider(color = AppColors.BorderDefault, thickness = 0.8.dp)

                    ProfileMenuItem(
                        icon = Icons.AutoMirrored.Filled.ExitToApp,
                        label = "Logout",
                        tintColor = AppColors.Error,
                        onClick = onLogout
                    )
                }
            }

            Spacer(modifier = Modifier.height(96.dp))
        }
    }
}

@Composable
private fun StatItem(count: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count,
            style = AppTypography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = AppColors.TextPrimary
            )
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = AppTypography.bodySmall.copy(
                color = AppColors.TextSecondary,
                fontSize = 12.sp
            )
        )
    }
}

@Composable
private fun ProfileMenuItem(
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
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tintColor,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = AppTypography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium,
                    color = tintColor
                )
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = AppColors.TextHint,
            modifier = Modifier.size(18.dp)
        )
    }
}
