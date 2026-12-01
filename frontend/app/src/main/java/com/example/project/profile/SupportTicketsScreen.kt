package com.example.project.profile

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.example.project.components.AppButton
import com.example.project.components.AppTextField
import com.example.project.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupportTicketsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Claim Verification Issue") }
    var loading by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scrollState = rememberScrollState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Support & Help",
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
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            // Help Desk Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = AppColors.SecondaryBackground,
                border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White,
                            border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.SupportAgent,
                                    contentDescription = null,
                                    tint = AppColors.TextPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "Campus Lost & Found Desk",
                                style = AppTypography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Admin Block, Counter 4 • Mon-Fri 9AM - 5PM",
                                style = AppTypography.bodySmall.copy(color = AppColors.TextSecondary, fontSize = 12.sp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Email: lostandfound@campus.edu\nHelpline: +91 (0) 1824 517000",
                        style = AppTypography.bodyMedium.copy(color = AppColors.TextPrimary, lineHeight = 20.sp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = "Open a Support Ticket",
                style = AppTypography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = AppColors.TextPrimary
                )
            )

            Spacer(modifier = Modifier.height(14.dp))

            AppTextField(
                value = subject,
                onValueChange = { subject = it },
                label = "Subject",
                placeholder = "e.g. Issue claiming item #A491"
            )

            Spacer(modifier = Modifier.height(14.dp))

            AppTextField(
                value = message,
                onValueChange = { message = it },
                label = "Message",
                placeholder = "Describe your issue or query in detail...",
                minLines = 4,
                maxLines = 6
            )

            Spacer(modifier = Modifier.height(28.dp))

            AppButton(
                text = "Submit Ticket",
                isLoading = loading,
                onClick = {
                    if (subject.isBlank() || message.isBlank()) {
                        Toast.makeText(context, "Please fill in both subject and message", Toast.LENGTH_SHORT).show()
                        return@AppButton
                    }
                    Toast.makeText(context, "Support ticket logged (#${System.currentTimeMillis().toString().takeLast(5)})", Toast.LENGTH_LONG).show()
                    onBack()
                }
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

