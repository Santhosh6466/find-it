package com.example.project.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.project.components.*
import com.example.project.model.*
import com.example.project.ui.theme.AppColors
import com.example.project.ui.theme.AppTypography

@Composable
fun AdminDashboardScreen(
    review: AdminReviewUiModel,
    adminNote: String,
    onAdminNoteChange: (String) -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onLoadNext: () -> Unit,
    isLoading: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // Monochrome top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppColors.Primary)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(AppColors.Success, CircleShape)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Moderation Desk",
                style = AppTypography.headlineMedium.copy(color = Color.White, fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.weight(1f))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White.copy(alpha = 0.15f)
            ) {
                Text(
                    text = "${review.pendingCount} pending",
                    color = Color.White,
                    style = AppTypography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Report details card
            AdminReviewPanel(
                label = "Reported Item",
                imageUrl = review.report.imageUrl,
                emoji = "📦",
                title = review.report.title,
                description = review.report.description,
                location = review.report.location,
                date = review.report.date,
                userName = review.report.uploaderName,
                userInitial = review.report.uploaderInitial,
                userRole = "Reporter"
            )

            // Claim proof details card
            AdminReviewPanel(
                label = "Claimant Proof Statement",
                imageUrl = review.claim.proofImageUrl,
                emoji = "🔍",
                title = "Verification Detail: ${review.claim.secretIdentifier}",
                description = review.claim.proofDescription,
                location = "Online Claim",
                date = "Pending",
                userName = review.claim.claimantName,
                userInitial = review.claim.claimantInitial,
                userRole = "Claimant"
            )

            AppTextField(
                value = adminNote,
                onValueChange = onAdminNoteChange,
                label = "Admin Review Notes",
                placeholder = "Add moderation notes or handover verification instructions...",
                minLines = 2
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppOutlinedButton(
                    text = "Reject",
                    onClick = onReject,
                    borderColor = AppColors.Error,
                    contentColor = AppColors.Error,
                    icon = Icons.Default.Close,
                    modifier = Modifier.weight(1f)
                )
                AppButton(
                    text = "Approve",
                    onClick = onApprove,
                    containerColor = AppColors.Primary,
                    icon = Icons.Default.Check,
                    isLoading = isLoading,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Preview
@Composable
fun AdminDashboardScreenPreview() {
    AdminDashboardScreen(
        review = AdminReviewUiModel(
            claimId = "1",
            report = ReportUiModel("1", "Black Backpack", "Bags", "CSE Block", "Today", ReportTypeUi.LOST, ReportStatusUi.OPEN, null, "Santhosh", "S", "Lost Wildcraft backpack"),
            claim = ClaimUiModel("1", null, "I lost this on Tuesday morning in Room 204", "Serial: WL-9941", "Aarav Sharma", "A", ClaimStatusUi.PENDING),
            pendingCount = 3
        ),
        adminNote = "",
        onAdminNoteChange = {},
        onApprove = {},
        onReject = {},
        onLoadNext = {},
        isLoading = false
    )
}
