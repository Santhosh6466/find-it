package com.example.project.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AssignmentReturn
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.project.components.AppButton
import com.example.project.components.AppOutlinedButton
import com.example.project.components.StatusBadge
import com.example.project.ui.theme.*

@Composable
fun AdminClaimCard(
    claim: AdminClaim,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onMarkReturned: () -> Unit,
    loading: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = AppColors.SecondaryBackground,
                        border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Fingerprint,
                                contentDescription = null,
                                tint = AppColors.TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Column {
                        Text(
                            text = "Claim Verification",
                            style = AppTypography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Report #${claim.reportId.takeLast(6).uppercase()}",
                            style = AppTypography.bodySmall.copy(color = AppColors.TextSecondary, fontSize = 12.sp)
                        )
                    }
                }

                StatusBadge(status = claim.status)
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Proof description
            Text(
                text = "Claimant's Proof Statement",
                style = AppTypography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.TextPrimary
                )
            )
            Spacer(modifier = Modifier.height(6.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = AppColors.SecondaryBackground,
                border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault)
            ) {
                Text(
                    text = claim.proofText,
                    style = AppTypography.bodyMedium.copy(color = AppColors.TextPrimary, lineHeight = 20.sp),
                    modifier = Modifier.padding(12.dp)
                )
            }

            // Proof images if present
            if (claim.proofImages.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Attached Evidence",
                    style = AppTypography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.TextPrimary
                    )
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    claim.proofImages.forEach { imgUrl ->
                        Box(
                            modifier = Modifier
                                .size(70.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, AppColors.BorderDefault, RoundedCornerShape(10.dp))
                        ) {
                            AsyncImage(
                                model = imgUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Action Buttons
            when (claim.status.uppercase()) {
                "PENDING" -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AppOutlinedButton(
                            text = "Reject",
                            onClick = onReject,
                            borderColor = AppColors.Error,
                            contentColor = AppColors.Error,
                            icon = Icons.Default.Block,
                            modifier = Modifier.weight(1f)
                        )
                        AppButton(
                            text = "Approve",
                            onClick = onApprove,
                            containerColor = AppColors.Primary,
                            icon = Icons.Default.CheckCircle,
                            isLoading = loading,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                "APPROVED" -> {
                    AppButton(
                        text = "Complete Handover",
                        onClick = onMarkReturned,
                        containerColor = AppColors.Success,
                        icon = Icons.AutoMirrored.Filled.AssignmentReturn,
                        isLoading = loading,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                else -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = AppColors.SecondaryBackground
                    ) {
                        Text(
                            text = "Case status: ${claim.status}",
                            style = AppTypography.bodySmall.copy(color = AppColors.TextSecondary),
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}
