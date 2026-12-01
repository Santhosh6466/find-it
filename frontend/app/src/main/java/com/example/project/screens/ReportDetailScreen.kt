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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.project.components.*
import com.example.project.model.*
import com.example.project.ui.theme.AppColors
import com.example.project.ui.theme.AppTypography

@Composable
fun ReportDetailScreen(
    report: ReportUiModel,
    verificationSteps: List<ProgressStepUi>,
    canClaim: Boolean,
    onBack: () -> Unit,
    onClaim: () -> Unit,
    onShare: () -> Unit
) {
    var isFavorite by remember { mutableStateOf(false) }

    Scaffold(
        bottomBar = {
            if (canClaim) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color.White,
                    border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault)
                ) {
                    Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                        AppButton(
                            text = "Claim This Item",
                            icon = Icons.AutoMirrored.Filled.Send,
                            onClick = onClaim
                        )
                    }
                }
            }
        },
        containerColor = Color.White
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            // 1. HERO IMAGE WITH 1/4 INDICATOR (Mockup 5)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .background(AppColors.SecondaryBackground)
            ) {
                if (report.imageUrl != null) {
                    AsyncImage(
                        model = report.imageUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(Modifier.fillMaxSize(), Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Inventory2,
                            contentDescription = null,
                            tint = AppColors.TextHint,
                            modifier = Modifier.size(56.dp)
                        )
                    }
                }

                // Top icons overlay
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier
                            .size(38.dp)
                            .clickable { onBack() },
                        shape = CircleShape,
                        color = Color.White
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = AppColors.TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(38.dp)
                            .clickable { onShare() },
                        shape = CircleShape,
                        color = Color.White
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = "Share",
                                tint = AppColors.TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // 1/4 badge
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Black.copy(alpha = 0.6f)
                ) {
                    Text(
                        text = "1/4",
                        color = Color.White,
                        style = AppTypography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // 2. CONTENT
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
                        text = report.title,
                        style = AppTypography.displayLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            color = AppColors.TextPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(onClick = { isFavorite = !isFavorite }) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = null,
                            tint = if (isFavorite) AppColors.Error else AppColors.TextPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                val isLost = report.type == ReportTypeUi.LOST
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
                    text = "Reported ${report.date}",
                    style = AppTypography.bodySmall.copy(color = AppColors.TextHint)
                )

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = report.description,
                    style = AppTypography.bodyLarge.copy(lineHeight = 24.sp)
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Location row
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
                            contentDescription = null,
                            tint = AppColors.TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(report.location, style = AppTypography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text("Discovery location", style = AppTypography.bodySmall.copy(color = AppColors.TextSecondary, fontSize = 12.sp))
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = AppColors.TextHint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Date row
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
                            contentDescription = null,
                            tint = AppColors.TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("${if (isLost) "Lost" else "Found"} on ${report.date}", style = AppTypography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text("Logged date", style = AppTypography.bodySmall.copy(color = AppColors.TextSecondary, fontSize = 12.sp))
                        }
                    }
                }

                if (verificationSteps.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(24.dp))
                    Text(
                        text = "Claim Status Tracker",
                        style = AppTypography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    VerificationProgressTracker(steps = verificationSteps)
                }

                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }
}

@Preview
@Composable
fun ReportDetailScreenPreview() {
    ReportDetailScreen(
        report = ReportUiModel("1", "Black Backpack", "Bags", "CSE Block, Main Campus", "3 hours ago", ReportTypeUi.LOST, ReportStatusUi.OPEN, null, "Santhosh", "S", "Lost my Wildcraft backpack"),
        verificationSteps = emptyList(),
        canClaim = true,
        onBack = {},
        onClaim = {},
        onShare = {}
    )
}
