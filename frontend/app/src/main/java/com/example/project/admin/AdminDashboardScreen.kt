package com.example.project.admin

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.project.claims.Claim
import com.example.project.components.AppButton
import com.example.project.components.EmptyState
import com.example.project.network.RetrofitInstance
import com.example.project.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var claims by remember { mutableStateOf<List<Claim>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var actionInProgressId by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    fun fetchQueue() {
        scope.launch {
            try {
                loading = true
                errorMessage = null
                val response = RetrofitInstance.getApi(context).getAdminClaims()
                if (response.isSuccessful) {
                    claims = response.body() ?: emptyList()
                } else {
                    errorMessage = if (response.code() == 403) "Admin Access Required" else "Error ${response.code()}"
                }
            } catch (e: Exception) {
                Log.e("APP_DEBUG", "Admin fetch error", e)
                errorMessage = e.message
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(Unit) { fetchQueue() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Moderation Desk",
                        style = AppTypography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                    )
                },
                actions = {
                    IconButton(onClick = { fetchQueue() }) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Refresh",
                            tint = AppColors.TextPrimary
                        )
                    }
                    IconButton(onClick = onLogout) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Logout",
                            tint = AppColors.Error
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = BackgroundColor
    ) { padding ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (loading && claims.isEmpty()) {
                Box(Modifier.fillMaxSize(), Alignment.Center) {
                    CircularProgressIndicator(color = AppColors.Primary, strokeWidth = 2.dp)
                }
            } else if (errorMessage != null) {
                EmptyState(
                    icon = Icons.Outlined.ErrorOutline,
                    title = "Unable to load claims",
                    description = errorMessage ?: "Unknown error",
                    actionLabel = "Retry",
                    onAction = { fetchQueue() }
                )
            } else if (claims.isEmpty()) {
                EmptyState(
                    icon = Icons.Outlined.CheckCircle,
                    title = "Moderation queue is clean",
                    description = "No pending claim reviews at the moment."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(claims) { claim ->
                        val claimId = claim.id ?: ""
                        val adminClaim = AdminClaim(
                            id = claimId,
                            reportId = claim.reportId,
                            userId = claim.claimantId ?: "Student",
                            proofText = claim.proofText ?: "No proof description provided.",
                            proofImages = claim.proofImages ?: emptyList(),
                            status = claim.status ?: "PENDING"
                        )

                        AdminClaimCard(
                            claim = adminClaim,
                            loading = actionInProgressId == claimId,
                            onApprove = {
                                scope.launch {
                                    actionInProgressId = claimId
                                    try {
                                        RetrofitInstance.getApi(context).approveClaim(claimId)
                                        fetchQueue()
                                    } finally {
                                        actionInProgressId = null
                                    }
                                }
                            },
                            onReject = {
                                scope.launch {
                                    actionInProgressId = claimId
                                    try {
                                        RetrofitInstance.getApi(context).rejectClaim(claimId)
                                        fetchQueue()
                                    } finally {
                                        actionInProgressId = null
                                    }
                                }
                            },
                            onMarkReturned = {
                                scope.launch {
                                    actionInProgressId = claimId
                                    try {
                                        RetrofitInstance.getApi(context).markAsReturned(claimId)
                                        fetchQueue()
                                    } finally {
                                        actionInProgressId = null
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
