package com.example.project.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.project.components.*
import com.example.project.model.*
import com.example.project.ui.theme.AppColors
import com.example.project.ui.theme.AppTypography

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClaimRequestScreen(
    report: ReportUiModel,
    uiState: ClaimFormUiState,
    onDescriptionChange: (String) -> Unit,
    onSecretChange: (String) -> Unit,
    onPickProofImage: () -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit
) {
    val scrollState = rememberScrollState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Claim Verification", style = AppTypography.headlineMedium) },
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
        containerColor = Color.White
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Target item summary card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = AppColors.SecondaryBackground,
                border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White)
                    ) {
                        if (report.imageUrl != null) {
                            AsyncImage(
                                model = report.imageUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Outlined.Inventory2, null, modifier = Modifier.fillMaxSize().padding(12.dp), tint = AppColors.TextHint)
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(report.title, style = AppTypography.titleSmall)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("${report.category} • ${report.location}", style = AppTypography.bodySmall.copy(color = AppColors.TextSecondary))
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Notice
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = AppColors.SecondaryBackground,
                border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.Shield, null, tint = AppColors.TextPrimary, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Describe distinguishing features or submit proof to verify legitimate ownership.",
                        style = AppTypography.bodySmall.copy(color = AppColors.TextSecondary, lineHeight = 18.sp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            AppTextField(
                value = uiState.proofDescription,
                onValueChange = onDescriptionChange,
                label = "Ownership Proof & Description *",
                placeholder = "Describe marks, receipts, purchase dates, contents, or distinctive details...",
                minLines = 4,
                maxLines = 6,
                isError = uiState.descriptionError != null,
                errorMessage = uiState.descriptionError
            )

            Spacer(modifier = Modifier.height(16.dp))

            AppTextField(
                value = uiState.secretIdentifier,
                onValueChange = onSecretChange,
                label = "Secret Identifier (Optional)",
                placeholder = "e.g. Serial number, student ID inside, wallpaper"
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text("Proof Photo (Optional)", style = AppTypography.labelMedium)
            Spacer(modifier = Modifier.height(8.dp))

            ImageUploadZone(
                imageUrl = uiState.proofImageUrl,
                isUploading = uiState.isUploading,
                onPickImage = onPickProofImage,
                label = "Attach proof photo",
                subLabel = "Purchase invoice, photo with item, or ID"
            )

            Spacer(modifier = Modifier.height(32.dp))

            AppButton(
                text = "Submit Claim Request",
                isLoading = uiState.isLoading,
                onClick = onSubmit
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Preview
@Composable
fun ClaimRequestScreenPreview() {
    ClaimRequestScreen(
        report = ReportUiModel("1", "Black Backpack", "Bags", "CSE Block", "Today", ReportTypeUi.LOST, ReportStatusUi.OPEN, null, "Santhosh", "S", "Sample"),
        uiState = ClaimFormUiState(),
        onDescriptionChange = {},
        onSecretChange = {},
        onPickProofImage = {},
        onSubmit = {},
        onBack = {}
    )
}
