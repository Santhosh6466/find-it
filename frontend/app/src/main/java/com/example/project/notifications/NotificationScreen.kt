package com.example.project.notifications

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.project.components.EmptyState
import com.example.project.network.RetrofitInstance
import com.example.project.network.TokenManager
import com.example.project.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationScreen(
    onBack: () -> Unit,
    onReportClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var notifications by remember { mutableStateOf<List<Notification>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val myId = remember { TokenManager.getUserId(context) ?: "" }

    fun fetchNotifications() {
        scope.launch {
            try {
                loading = true
                val response = RetrofitInstance.getApi(context).getNotifications(myId)
                if (response.isSuccessful) {
                    notifications = response.body() ?: emptyList()
                    if (notifications.any { !it.isRead }) {
                        RetrofitInstance.getApi(context).markNotificationsAsRead(myId)
                    }
                }
            } catch (e: Exception) {
                Log.e("APP_DEBUG", "Notification Fetch Error", e)
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(Unit) { fetchNotifications() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Notifications",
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
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (loading && notifications.isEmpty()) {
                Box(Modifier.fillMaxSize(), Alignment.Center) {
                    CircularProgressIndicator(color = AppColors.Primary, strokeWidth = 2.dp)
                }
            } else if (notifications.isEmpty()) {
                EmptyState(
                    icon = Icons.Outlined.NotificationsNone,
                    title = "No notifications yet",
                    description = "Updates on your lost reports and claims will be shown here."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(notifications) { notif ->
                        val msg = notif.message ?: "New campus update"
                        val isClaim = msg.contains("claim", ignoreCase = true)
                        val isApproved = msg.contains("approved", ignoreCase = true)
                        val isHandover = msg.contains("return", ignoreCase = true) || msg.contains("handover", ignoreCase = true)

                        val icon: ImageVector = when {
                            isApproved -> Icons.Outlined.CheckCircle
                            isClaim -> Icons.Outlined.Assignment
                            isHandover -> Icons.Outlined.Handshake
                            else -> Icons.Outlined.Notifications
                        }

                        val iconTint = when {
                            isApproved -> AppColors.Success
                            isClaim -> AppColors.TextPrimary
                            else -> AppColors.TextSecondary
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    notif.relatedReportId?.let { onReportClick(it) }
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = if (!notif.isRead) AppColors.SecondaryBackground else Color.White,
                            border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = iconTint,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = msg,
                                        style = AppTypography.bodyMedium.copy(
                                            fontWeight = if (!notif.isRead) FontWeight.SemiBold else FontWeight.Normal,
                                            color = AppColors.TextPrimary,
                                            lineHeight = 20.sp
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = notif.createdAt ?: "Recently",
                                        style = AppTypography.labelSmall.copy(
                                            color = AppColors.TextHint,
                                            fontSize = 11.sp
                                        )
                                    )
                                }

                                if (!notif.isRead) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(AppColors.Primary, CircleShape)
                                            .align(Alignment.CenterVertically)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
