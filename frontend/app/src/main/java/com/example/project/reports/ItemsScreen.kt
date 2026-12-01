package com.example.project.reports

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import com.example.project.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemsScreen(
    onReportClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var reports by remember { mutableStateOf<List<Report>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var selectedFilter by remember { mutableStateOf("All") } // "All", "Lost", "Found"
    var searchQuery by remember { mutableStateOf("") }
    var showFilterSheet by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var favorites by remember { mutableStateOf(setOf<String>()) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    fun fetchReports() {
        scope.launch {
            try {
                loading = true
                val res = RetrofitInstance.getApi(context).getReports()
                if (res.isSuccessful) {
                    reports = res.body() ?: emptyList()
                }
            } catch (e: Exception) {
                Log.e("APP_DEBUG", "ItemsScreen: fetch error", e)
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(Unit) { fetchReports() }

    val filterChips = listOf("All", "Lost", "Found")

    val filteredList = remember(reports, selectedFilter, searchQuery, selectedCategory) {
        filterPublicReports(reports, selectedFilter, selectedCategory, searchQuery)
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BackgroundColor)
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Items",
                        style = AppTypography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = AppColors.TextPrimary
                        )
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = {
                            showSearchBar = !showSearchBar
                            if (!showSearchBar) searchQuery = ""
                        }) {
                            Icon(
                                imageVector = if (showSearchBar) Icons.Default.Close else Icons.Outlined.Search,
                                contentDescription = "Search",
                                tint = AppColors.TextPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        IconButton(onClick = { showFilterSheet = true }) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = "Filter",
                                tint = AppColors.TextPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                if (showSearchBar) {
                    Spacer(modifier = Modifier.height(10.dp))
                    FindItSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = "Search items by title, category, zone..."
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Filter chips: "All", "Lost", "Found"
                FilterChipRow(
                    chips = filterChips,
                    selected = selectedFilter,
                    onSelect = { selectedFilter = it }
                )
            }
        },
        containerColor = BackgroundColor
    ) { padding ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (loading && reports.isEmpty()) {
                Box(Modifier.fillMaxSize(), Alignment.Center) {
                    CircularProgressIndicator(color = AppColors.Primary, strokeWidth = 2.dp)
                }
            } else if (filteredList.isEmpty()) {
                EmptyState(
                    icon = Icons.Outlined.SearchOff,
                    title = "No items match your filter",
                    description = "Try resetting filters or search with another keyword.",
                    actionLabel = "Reset Filters",
                    onAction = {
                        selectedFilter = "All"
                        searchQuery = ""
                        selectedCategory = null
                    }
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredList, key = { it.id ?: it.hashCode().toString() }) { report ->
                        val id = report.id ?: ""
                        val title = report.title ?: "Untitled Item"
                        val status = report.type?.name ?: "LOST"
                        val location = report.location?.address ?: "Main Campus"
                        val timeAgo = report.reportDate ?: "Recently"
                        val img = report.imageUrls?.firstOrNull()
                        val isFav = favorites.contains(id)

                        FindItItemRow(
                            title = title,
                            status = status,
                            location = location,
                            timeAgo = timeAgo,
                            imageUrl = img,
                            isFavorite = isFav,
                            onFavoriteToggle = {
                                favorites = if (isFav) favorites - id else favorites + id
                            },
                            onClick = { if (id.isNotEmpty()) onReportClick(id) }
                        )
                    }
                }
            }
        }
    }

    // Filter Bottom Sheet
    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Filter & Sort",
                        style = AppTypography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Reset",
                        style = AppTypography.labelMedium.copy(
                            color = AppColors.TextSecondary,
                            fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier.clickable {
                            selectedCategory = null
                            selectedFilter = "All"
                        }
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))
                Text("Category", style = AppTypography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                Spacer(modifier = Modifier.height(10.dp))

                val categories = listOf("All") + (reportCategories + reports.mapNotNull { it.category }
                    .filter { it.isNotBlank() }).distinct()
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    categories.forEach { cat ->
                        val isSel = (cat == "All" && selectedCategory == null) || (cat == selectedCategory)
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (isSel) AppColors.Primary else AppColors.SecondaryBackground,
                            border = androidx.compose.foundation.BorderStroke(1.dp, if (isSel) AppColors.Primary else AppColors.BorderDefault),
                            modifier = Modifier.clickable {
                                selectedCategory = if (cat == "All") null else cat
                            }
                        ) {
                            Text(
                                text = cat,
                                style = AppTypography.labelMedium.copy(
                                    color = if (isSel) Color.White else AppColors.TextPrimary,
                                    fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))
                AppButton(
                    text = "Apply Filters",
                    onClick = { showFilterSheet = false }
                )
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

