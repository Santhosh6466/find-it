package com.example.project.reports

import android.content.Intent
import android.util.Log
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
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
import com.example.project.components.*
import com.example.project.components.map.FindItOsmMapView
import com.example.project.network.RetrofitInstance
import com.example.project.network.TokenManager
import com.example.project.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportDetailsScreen(
    reportId: String,
    onBack: () -> Unit,
    onContactClick: ((String) -> Unit)? = null,
    onClaimClick: ((String) -> Unit)? = null,
    onNavigateToChats: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var report by remember { mutableStateOf<Report?>(null) }
    var loading by remember { mutableStateOf(false) }
    var isFavorite by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val myId = remember { TokenManager.getUserId(context) ?: "" }

    LaunchedEffect(reportId) {
        scope.launch {
            try {
                loading = true
                val response = RetrofitInstance.getApi(context).getReportById(reportId)
                if (response.isSuccessful) {
                    report = response.body()
                }
            } catch (e: Exception) {
                Log.e("APP_DEBUG", "ReportDetailsScreen: load error", e)
            } finally {
                loading = false
            }
        }
    }

    val r = report
    val isMine = remember(r, myId) { r != null && r.reportedBy == myId }

    fun shareItem() {
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(
                Intent.EXTRA_TEXT,
                "Check out this lost & found report on Find-It: ${r?.title} at ${r?.location?.address}"
            )
            type = "text/plain"
        }
        val shareIntent = Intent.createChooser(sendIntent, "Share Item")
        context.startActivity(shareIntent)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { },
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
                    IconButton(onClick = { shareItem() }) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "Share",
                            tint = AppColors.TextPrimary
                        )
                    }
                    IconButton(onClick = {}) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = "More",
                            tint = AppColors.TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        bottomBar = {
            if (r != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color.White,
                    border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        val status = r.status?.uppercase() ?: "OPEN"
                        if (status == "RETURNED" || status == "RESOLVED") {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(26.dp),
                                color = AppColors.SecondaryBackground
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "Item Handed Over & Resolved",
                                        style = AppTypography.labelLarge.copy(
                                            color = AppColors.TextSecondary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    )
                                }
                            }
                        } else if (isMine) {
                            AppButton(
                                text = "View Direct Inquiries / Chats",
                                icon = Icons.Outlined.ChatBubbleOutline,
                                onClick = {
                                    if (onNavigateToChats != null) onNavigateToChats()
                                    else onClaimClick?.invoke(reportId)
                                }
                            )
                        } else {
                            // "Contact Finder" (for FOUND report) / "Contact Owner" (for LOST report)
                            val contactLabel = if (r.type == ReportType.FOUND) "Contact Finder" else "Contact Owner"
                            AppButton(
                                text = contactLabel,
                                icon = Icons.AutoMirrored.Filled.Send,
                                onClick = {
                                    scope.launch {
                                        try {
                                            val res = RetrofitInstance.getApi(context).createOrGetConversation(
                                                com.example.project.chat.CreateConversationRequest(reportId)
                                            )
                                            if (res.isSuccessful && res.body() != null) {
                                                val conv = res.body()!!
                                                RetrofitInstance.getApi(context).initiatePeerClaim(reportId, conv.id)
                                                if (onContactClick != null) {
                                                    onContactClick(conv.id)
                                                } else {
                                                    onClaimClick?.invoke(reportId)
                                                }
                                            } else {
                                                val err = res.errorBody()?.string() ?: "Could not start chat"
                                                android.widget.Toast.makeText(context, err, android.widget.Toast.LENGTH_SHORT).show()
                                            }
                                        } catch (e: Exception) {
                                            android.widget.Toast.makeText(context, e.message ?: "Network error", android.widget.Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        },
        containerColor = BackgroundColor
    ) { padding ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (loading && r == null) {
                Box(Modifier.fillMaxSize(), Alignment.Center) {
                    CircularProgressIndicator(color = AppColors.Primary, strokeWidth = 2.dp)
                }
            } else if (r != null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    // -------------------------------------------------------------
                    // 1. HERO IMAGE WITH 1/4 PAGER INDICATOR (Mockup 5)
                    // -------------------------------------------------------------
                    val images = r.imageUrls ?: emptyList()
                    val heroImage = images.firstOrNull() ?: "https://images.unsplash.com/photo-1553062407-98eeb64c6a62?auto=format&fit=crop&w=600&q=80"

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                            .background(AppColors.SecondaryBackground)
                    ) {
                        AsyncImage(
                            model = heroImage,
                            contentDescription = r.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Pager pill indicator (e.g. 1/4)
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(16.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Black.copy(alpha = 0.6f)
                        ) {
                            Text(
                                text = "1/${maxOf(1, images.size)}",
                                color = Color.White,
                                style = AppTypography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // -------------------------------------------------------------
                    // 2. TITLE & FAVORITE (Mockup 5)
                    // -------------------------------------------------------------
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = r.title ?: "Untitled Item",
                                style = AppTypography.displayLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 24.sp
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { isFavorite = !isFavorite }) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = "Favorite",
                                    tint = if (isFavorite) AppColors.Error else AppColors.TextPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Status pill ("Lost" in soft red or "Found" in soft green)
                        val isLost = r.type == ReportType.LOST
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isLost) AppColors.ErrorBg else AppColors.SuccessBg
                        ) {
                            Text(
                                text = if (isLost) "Lost" else "Found",
                                style = AppTypography.labelMedium.copy(
                                    color = if (isLost) AppColors.Error else AppColors.Success,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Reported ${r.reportDate ?: "recently"}",
                            style = AppTypography.bodySmall.copy(color = AppColors.TextHint)
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        // Description
                        Text(
                            text = r.description ?: "No public description provided for this item.",
                            style = AppTypography.bodyLarge.copy(
                                color = AppColors.TextPrimary,
                                lineHeight = 24.sp
                            )
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        // -------------------------------------------------------------
                        // 3. LOCATION & DATE DETAILS CARDS (Mockup 5)
                        // -------------------------------------------------------------
                        // Location Row
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = AppColors.SecondaryBackground,
                            border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LocationOn,
                                    contentDescription = "Location",
                                    tint = AppColors.TextPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = r.location?.address ?: "Campus Grounds",
                                        style = AppTypography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    Text(
                                        text = if (r.location?.latitude != null && r.location?.longitude != null)
                                            String.format("GPS: %.4f, %.4f", r.location!!.latitude!!, r.location!!.longitude!!)
                                        else
                                            "Primary discovery / incident area",
                                        style = AppTypography.bodySmall.copy(color = AppColors.TextSecondary, fontSize = 12.sp)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = AppColors.TextHint,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Map preview if coordinates are available
                        if (r.location?.latitude != null && r.location?.longitude != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            val detailsMarker = remember(r) {
                                NearbyReportResponse(
                                    id = r.id,
                                    title = r.title,
                                    description = r.description,
                                    category = r.category,
                                    type = r.type,
                                    status = r.status,
                                    imageUrls = r.imageUrls,
                                    location = r.location,
                                    distanceKm = null,
                                    reportedAt = r.reportDate,
                                    reportDate = r.reportDate,
                                    createdAt = null
                                )
                            }
                            FindItOsmMapView(
                                userLatitude = r.location.latitude,
                                userLongitude = r.location.longitude,
                                reports = listOf(detailsMarker),
                                selectedReport = detailsMarker,
                                onMarkerClick = {},
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp),
                                initialZoom = 16.0
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Date Row
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = AppColors.SecondaryBackground,
                            border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarToday,
                                    contentDescription = "Date",
                                    tint = AppColors.TextPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "${if (isLost) "Lost" else "Found"} on ${r.reportDate ?: "Recent date"}",
                                        style = AppTypography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    Text(
                                        text = "Logged into campus lost & found system",
                                        style = AppTypography.bodySmall.copy(color = AppColors.TextSecondary, fontSize = 12.sp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Category Row
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = AppColors.SecondaryBackground,
                            border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Category,
                                    contentDescription = "Category",
                                    tint = AppColors.TextPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = r.category ?: "General Category",
                                        style = AppTypography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    Text(
                                        text = "Item classification",
                                        style = AppTypography.bodySmall.copy(color = AppColors.TextSecondary, fontSize = 12.sp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(32.dp))
                    }
                }
            }
        }
    }
}
