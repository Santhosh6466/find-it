package com.example.project.reports

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.project.components.*
import com.example.project.network.RetrofitInstance
import com.example.project.network.TokenManager
import com.example.project.profile.User
import com.example.project.ui.theme.*
import kotlinx.coroutines.CancellationException

@Composable
fun HomeScreen(
    onLogout: () -> Unit,
    onReportClick: (String) -> Unit,
    onAdminClick: () -> Unit,
    onCreateLostClick: () -> Unit,
    onCreateFoundClick: () -> Unit,
    onSeeAllClick: () -> Unit,
    onNearbyMapClick: () -> Unit,
    onNotificationClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val myId = remember { TokenManager.getUserId(context).orEmpty() }
    val isAdmin = remember { TokenManager.getRole(context) == "ADMIN" }
    var currentUser by remember { mutableStateOf<User?>(null) }
    var reports by remember { mutableStateOf<List<Report>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf(false) }
    var unread by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var refresh by remember { mutableIntStateOf(0) }
    var selectedType by remember { mutableStateOf("All") }

    LaunchedEffect(refresh) {
        loading = true
        loadError = false
        val api = RetrofitInstance.getApi(context)
        try {
            val response = api.getReports()
            if (response.isSuccessful) reports = response.body().orEmpty()
            else if (response.code() == 401) onLogout()
            else loadError = true
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { loadError = true }
        finally { loading = false }
        try {
            if (myId.isNotEmpty()) {
                val profile = api.getProfile(myId)
                if (profile.isSuccessful) currentUser = profile.body()
                val notifications = api.getNotifications(myId)
                if (notifications.isSuccessful) unread = notifications.body().orEmpty().any { !it.isRead }
            }
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { /* Reports remain available if profile loading fails. */ }
    }
    val name = currentUser?.name?.trim()?.substringBefore(' ')?.takeIf { it.isNotEmpty() } ?: "there"
    val visible = remember(reports, query, selectedType) {
        filterPublicReports(reports, selectedType, null, query).sortedByDescending { it.reportDate.orEmpty() }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(AppColors.Background),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    FindItLogo(iconSize = 25.dp, textSize = 23.sp)
                    Spacer(Modifier.height(7.dp))
                    Text("Campus lost & found", style = AppTypography.bodySmall, color = AppColors.TextSecondary)
                }
                if (isAdmin) IconButton(onClick = onAdminClick) {
                    Icon(Icons.Outlined.AdminPanelSettings, "Admin dashboard", tint = AppColors.Secondary)
                }
                Surface(shape = CircleShape, color = Color.White, border = BorderStroke(1.dp, AppColors.BorderDefault)) {
                    IconButton(onClick = onNotificationClick) {
                        BadgedBox(badge = { if (unread) Badge(containerColor = AppColors.Error) }) {
                            Icon(Icons.Outlined.NotificationsNone, "Notifications", tint = AppColors.Secondary)
                        }
                    }
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth()) {
                Text("Hi, $name", style = AppTypography.headlineLarge, color = AppColors.TextPrimary)
                Spacer(Modifier.height(6.dp))
                Text("Find an item or report one you've found.", style = AppTypography.bodyMedium, color = AppColors.TextSecondary)
            }
        }
        item { FindItSearchBar(query, { query = it }, placeholder = "Search items, places, or categories") }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FindItActionCard("Lost an item", false, Icons.Outlined.Search, onCreateLostClick, Modifier.weight(1f))
                FindItActionCard("Found an item", false, Icons.Outlined.Inventory2, onCreateFoundClick, Modifier.weight(1f))
            }
        }
        item {
            Surface(onClick = onNearbyMapClick, shape = RoundedCornerShape(20.dp), color = AppColors.PrimaryUltra) {
                Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Surface(shape = RoundedCornerShape(14.dp), color = Color.White, modifier = Modifier.size(48.dp)) {
                        Box(contentAlignment = Alignment.Center) { Icon(Icons.Outlined.Explore, null, tint = AppColors.Primary) }
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Explore nearby", style = AppTypography.titleSmall, color = AppColors.Secondary)
                        Spacer(Modifier.height(3.dp))
                        Text("Find reports around your location", style = AppTypography.bodySmall, color = AppColors.TextSecondary)
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = AppColors.Primary, modifier = Modifier.size(20.dp))
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Latest reports", style = AppTypography.titleLarge, color = AppColors.TextPrimary)
                    Text("Lost and found items from your campus", style = AppTypography.bodySmall, color = AppColors.TextSecondary)
                }
                TextButton(onClick = onSeeAllClick) { Text("View all", style = AppTypography.labelMedium) }
            }
            Spacer(Modifier.height(14.dp))
            FilterChipRow(listOf("All", "Lost", "Found"), selectedType, { selectedType = it })
        }
        if (loading) item {
            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        }
        if (loadError) item {
            Surface(shape = RoundedCornerShape(20.dp), color = Color.White) {
                Column(Modifier.padding(20.dp)) {
                    Text("Reports couldn't load", style = AppTypography.titleSmall)
                    Text("Check your connection and try again.", style = AppTypography.bodySmall, color = AppColors.TextSecondary)
                    TextButton(onClick = { refresh++ }) { Text("Try again") }
                }
            }
        }
        if (!loading && !loadError && visible.isEmpty()) item {
            EmptyState(Icons.Outlined.SearchOff, "Nothing here yet", "Try another search, or be the first to share a report.",
                actionLabel = "Browse all items", onAction = onSeeAllClick)
        }
        items(visible.take(8)) { report ->
            FindItItemRow(
                title = report.title ?: "Reported item", status = report.type?.name ?: "LOST",
                location = report.location?.address ?: "Location not specified",
                timeAgo = report.reportDate ?: "Recently",
                imageUrl = report.imageUrls?.firstOrNull(),
                onClick = { report.id?.let(onReportClick) }
            )
        }
    }
}
