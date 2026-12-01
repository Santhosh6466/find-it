package com.example.project.reports

import android.util.Log
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.project.chat.ChatsScreen
import com.example.project.network.RetrofitInstance
import com.example.project.network.TokenManager
import com.example.project.profile.ProfileScreen
import com.example.project.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class MainTab {
    HOME, ITEMS, CHAT, PROFILE
}

@Composable
fun MainTabScreen(
    onCreateReportClick: () -> Unit,
    onCreateLostClick: () -> Unit = onCreateReportClick,
    onCreateFoundClick: () -> Unit = onCreateReportClick,
    onReportClick: (String) -> Unit,
    onChatClick: (String) -> Unit,
    onNearbyMapClick: () -> Unit,
    onNotificationClick: () -> Unit,
    onAdminClick: () -> Unit,
    onNavigateToEditProfile: () -> Unit,
    onNavigateToMyReports: () -> Unit,
    onNavigateToMyClaims: () -> Unit,
    onNavigateToSavedItems: () -> Unit,
    onNavigateToSupport: () -> Unit,
    onChangePassword: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(MainTab.HOME) }
    var hasUnreadNotifications by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val myId = remember { TokenManager.getUserId(context) ?: "" }

    fun checkNotifications() {
        scope.launch {
            try {
                if (myId.isNotEmpty()) {
                    val response = RetrofitInstance.getApi(context).getNotifications(myId)
                    if (response.isSuccessful) {
                        val notifs = response.body() ?: emptyList()
                        hasUnreadNotifications = notifs.any { !it.isRead }
                    }
                }
            } catch (e: Exception) {
                Log.e("APP_DEBUG", "Notification poll check error", e)
            }
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            checkNotifications()
            delay(30000)
        }
    }

    Scaffold(
        bottomBar = {
            // -------------------------------------------------------------
            // BOTTOM NAVIGATION BAR (Strictly matching Mockups 3, 4, 8)
            // 5 items: Home, Items, Central (+), Chat, Profile
            // -------------------------------------------------------------
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.White,
                border = BorderStroke(1.dp, AppColors.BorderDefault),
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .height(64.dp)
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 1. Home
                    BottomNavItem(
                        label = "Home",
                        selected = selectedTab == MainTab.HOME,
                        selectedIcon = Icons.Filled.Home,
                        unselectedIcon = Icons.Outlined.Home,
                        onClick = { selectedTab = MainTab.HOME },
                        modifier = Modifier.weight(1f)
                    )

                    // 2. Items
                    BottomNavItem(
                        label = "Items",
                        selected = selectedTab == MainTab.ITEMS,
                        selectedIcon = Icons.Filled.Dashboard,
                        unselectedIcon = Icons.Outlined.Dashboard,
                        onClick = { selectedTab = MainTab.ITEMS },
                        modifier = Modifier.weight(1f)
                    )

                    // 3. Central Report (+) Action
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            modifier = Modifier
                                .size(50.dp)
                                .clickable { onCreateReportClick() },
                            shape = RoundedCornerShape(16.dp),
                            color = AppColors.PrimaryLight
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Report Item",
                                    tint = AppColors.TextPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }

                    // 4. Chat
                    BottomNavItem(
                        label = "Chat",
                        selected = selectedTab == MainTab.CHAT,
                        selectedIcon = Icons.Filled.ChatBubble,
                        unselectedIcon = Icons.Outlined.ChatBubbleOutline,
                        onClick = { selectedTab = MainTab.CHAT },
                        modifier = Modifier.weight(1f)
                    )

                    // 5. Profile
                    BottomNavItem(
                        label = "Profile",
                        selected = selectedTab == MainTab.PROFILE,
                        selectedIcon = Icons.Filled.Person,
                        unselectedIcon = Icons.Outlined.Person,
                        onClick = { selectedTab = MainTab.PROFILE },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        containerColor = BackgroundColor
    ) { paddingValues ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Crossfade(targetState = selectedTab, label = "TabTransition") { tab ->
                when (tab) {
                    MainTab.HOME -> HomeScreen(
                        onLogout = onLogout,
                        onReportClick = onReportClick,
                        onAdminClick = onAdminClick,
                        onCreateLostClick = onCreateLostClick,
                        onCreateFoundClick = onCreateFoundClick,
                        onSeeAllClick = { selectedTab = MainTab.ITEMS },
                        onNearbyMapClick = onNearbyMapClick,
                        onNotificationClick = onNotificationClick
                    )
                    MainTab.ITEMS -> ItemsScreen(
                        onReportClick = onReportClick
                    )
                    MainTab.CHAT -> ChatsScreen(
                        onChatClick = onChatClick
                    )
                    MainTab.PROFILE -> ProfileScreen(
                        userId = myId,
                        onBack = null,
                        onNavigateToEditProfile = onNavigateToEditProfile,
                        onNavigateToMyReports = onNavigateToMyReports,
                        onNavigateToMyClaims = onNavigateToMyClaims,
                        onNavigateToSavedItems = onNavigateToSavedItems,
                        onNavigateToNotifications = onNotificationClick,
                        onNavigateToSupport = onNavigateToSupport,
                        onChangePassword = onChangePassword,
                        onLogout = onLogout
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    selected: Boolean,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val color = if (selected) AppColors.TextPrimary else AppColors.TextSecondary

    Column(
        modifier = modifier
            .fillMaxHeight()
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(Modifier.clip(RoundedCornerShape(12.dp))
            .background(if (selected) AppColors.PrimaryUltra else Color.Transparent)
            .padding(horizontal = 18.dp, vertical = 5.dp)) {
        Icon(
            imageVector = if (selected) selectedIcon else unselectedIcon,
            contentDescription = label,
            tint = color,
            modifier = Modifier.size(22.dp)
        )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = AppTypography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = color
            )
        )
    }
}
