package com.example.project.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.project.components.*
import com.example.project.model.*
import com.example.project.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    userName: String,
    userInitial: String,
    reports: List<ReportUiModel>,
    selectedFilter: String,
    onFilterSelect: (String) -> Unit,
    onReportClick: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onCreateLost: () -> Unit,
    onCreateFound: () -> Unit,
    onProfileClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onHistoryClick: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }

    val filteredReports = remember(reports, searchQuery, selectedFilter) {
        reports.filter { r ->
            val matchesFilter = when (selectedFilter.uppercase()) {
                "LOST" -> r.type == ReportTypeUi.LOST
                "FOUND" -> r.type == ReportTypeUi.FOUND
                else -> true
            }
            val matchesSearch = searchQuery.isBlank() ||
                    r.title.contains(searchQuery, ignoreCase = true) ||
                    r.category.contains(searchQuery, ignoreCase = true) ||
                    r.location.contains(searchQuery, ignoreCase = true)
            matchesFilter && matchesSearch
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundColor),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        // 1. TOP BAR (Mockup 3)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Hi, $userName 👋",
                        style = AppTypography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = AppColors.TextPrimary
                        )
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Let's keep our campus connected.",
                        style = AppTypography.bodySmall.copy(color = AppColors.TextSecondary, fontSize = 13.sp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onNotificationsClick) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = "Notifications",
                            tint = AppColors.TextPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    UserAvatar(
                        initial = userInitial,
                        size = 36.dp,
                        modifier = Modifier.clickable(onClick = onProfileClick)
                    )
                }
            }
        }

        // 2. SEARCH BAR (Mockup 3)
        item {
            Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                FindItSearchBar(
                    query = searchQuery,
                    onQueryChange = {
                        searchQuery = it
                        onSearchChange(it)
                    },
                    placeholder = "Search lost or found items"
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
        }

        // 3. ACTION CARDS (Mockup 3)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                FindItActionCard(
                    title = "Report\nLost Item",
                    isDark = true,
                    icon = Icons.Outlined.Search,
                    onClick = onCreateLost,
                    modifier = Modifier.weight(1f)
                )

                FindItActionCard(
                    title = "Report\nFound Item",
                    isDark = false,
                    icon = Icons.Outlined.Inventory2,
                    onClick = onCreateFound,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(26.dp))
        }

        // 4. RECENT ITEMS SECTION (Mockup 3)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Items",
                    style = AppTypography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.TextPrimary
                    )
                )
                Text(
                    text = "See All",
                    style = AppTypography.labelMedium.copy(
                        color = AppColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    ),
                    modifier = Modifier.clickable { onHistoryClick() }
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        // 5. HORIZONTAL SCROLL CARDS (Mockup 3)
        item {
            if (filteredReports.isEmpty()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                    color = AppColors.SecondaryBackground
                ) {
                    Text(
                        text = "No items found",
                        style = AppTypography.bodyMedium.copy(color = AppColors.TextSecondary),
                        modifier = Modifier.padding(20.dp)
                    )
                }
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredReports.take(10)) { report ->
                        FindItRecentCard(
                            title = report.title,
                            status = report.type.name,
                            timeAgo = report.date,
                            imageUrl = report.imageUrl,
                            onClick = { onReportClick(report.id) }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(28.dp))
        }

        // 6. FEED ITEMS (Mockup 4 style item rows)
        item {
            Text(
                text = "Campus Feed",
                style = AppTypography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.TextPrimary
                ),
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        items(filteredReports.take(6)) { report ->
            Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                FindItItemRow(
                    title = report.title,
                    status = report.type.name,
                    location = report.location,
                    timeAgo = report.date,
                    imageUrl = report.imageUrl,
                    onClick = { onReportClick(report.id) }
                )
            }
        }
    }
}
