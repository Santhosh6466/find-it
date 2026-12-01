package com.example.project.reports

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.project.claims.Claim
import com.example.project.components.EmptyState
import com.example.project.components.FilterChipRow
import com.example.project.components.FindItItemRow
import com.example.project.network.RetrofitInstance
import com.example.project.network.TokenManager
import com.example.project.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    onBack: () -> Unit,
    onReportClick: (String) -> Unit,
    onChatClick: ((String) -> Unit)? = null,
    initialTab: String = "My Reports",
    modifier: Modifier = Modifier
) {
    var reports by remember { mutableStateOf<List<Report>>(emptyList()) }
    var claims by remember { mutableStateOf<List<Claim>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf(initialTab) } // "My Reports", "My Claims", "Resolved"

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val myId = remember { TokenManager.getUserId(context) ?: "" }

    fun fetchData() {
        scope.launch {
            try {
                loading = true
                val api = RetrofitInstance.getApi(context)
                val repRes = api.getReports()
                if (repRes.isSuccessful) {
                    reports = repRes.body() ?: emptyList()
                }

                val claimRes = api.getUserClaims()
                if (claimRes.isSuccessful) {
                    claims = claimRes.body() ?: emptyList()
                }
            } catch (e: Exception) {
                Log.e("HISTORY_SCREEN", "Data fetch error", e)
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(Unit) { fetchData() }

    val tabs = listOf("My Reports", "My Claims", "Resolved")

    val displayedReports = remember(reports, selectedTab, myId) {
        when (selectedTab) {
            "My Reports" -> reports.filter { it.reportedBy == myId }
            "Resolved" -> reports.filter {
                val s = it.status?.uppercase() ?: ""
                (s == "RETURNED" || s == "RESOLVED") && (it.reportedBy == myId || it.claimedBy == myId)
            }
            else -> emptyList()
        }
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = AppColors.TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Activity & Claims",
                        style = AppTypography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                FilterChipRow(
                    chips = tabs,
                    selected = selectedTab,
                    onSelect = { selectedTab = it }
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
            if (loading && reports.isEmpty() && claims.isEmpty()) {
                Box(Modifier.fillMaxSize(), Alignment.Center) {
                    CircularProgressIndicator(color = AppColors.Primary, strokeWidth = 2.dp)
                }
            } else if (selectedTab == "My Claims") {
                // Display Peer Claims list
                if (claims.isEmpty()) {
                    EmptyState(
                        icon = Icons.Outlined.History,
                        title = "No active claims",
                        description = "When you contact a finder or owner regarding an item, your recovery progress appears here."
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(claims, key = { it.id ?: it.reportId }) { claim ->
                            val matchedReport = reports.find { it.id == claim.reportId }
                            val itemTitle = matchedReport?.title ?: "Item #${claim.reportId.take(8)}"
                            val img = matchedReport?.imageUrls?.firstOrNull()

                            val displayStatus = when (claim.status?.uppercase()) {
                                "INITIATED" -> "Discussion Started"
                                "DISCUSSING" -> "Ownership Verification"
                                "HANDOVER_PENDING" -> "Handover Pending"
                                "HANDED_OVER" -> "Successfully Returned"
                                "CANCELLED" -> "Cancelled"
                                "APPROVED" -> "Handover Pending"
                                "REJECTED" -> "Cancelled"
                                else -> claim.status ?: "In Progress"
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White,
                                border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (!claim.conversationId.isNullOrBlank() && onChatClick != null) {
                                            onChatClick(claim.conversationId)
                                        } else {
                                            onReportClick(claim.reportId)
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = itemTitle,
                                            style = AppTypography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Status: $displayStatus",
                                            style = AppTypography.bodySmall.copy(
                                                color = if (claim.status == "HANDED_OVER") AppColors.Success else AppColors.Primary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        )
                                        Text(
                                            text = "Created ${claim.createdAt?.take(10) ?: "recently"}",
                                            style = AppTypography.labelSmall.copy(color = AppColors.TextHint)
                                        )
                                    }

                                    if (!claim.conversationId.isNullOrBlank() && onChatClick != null) {
                                        IconButton(
                                            onClick = { onChatClick(claim.conversationId) },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.ChatBubbleOutline,
                                                contentDescription = "Chat",
                                                tint = AppColors.Primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (displayedReports.isEmpty()) {
                EmptyState(
                    icon = Icons.Outlined.History,
                    title = "No $selectedTab yet",
                    description = "Items you report or resolve will be organized here."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(displayedReports) { report ->
                        val id = report.id ?: ""
                        val title = report.title ?: "Untitled Item"
                        val status = report.status ?: "OPEN"
                        val location = report.location?.address ?: "Main Campus"
                        val timeAgo = report.reportDate ?: "Recently"
                        val img = report.imageUrls?.firstOrNull()

                        FindItItemRow(
                            title = title,
                            status = status,
                            location = location,
                            timeAgo = timeAgo,
                            imageUrl = img,
                            onClick = { if (id.isNotEmpty()) onReportClick(id) }
                        )
                    }
                }
            }
        }
    }
}
