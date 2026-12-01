package com.example.project.chat

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.project.claims.HandoverStatusResponse
import com.example.project.claims.VerifyHandoverRequest
import com.example.project.components.UserAvatar
import com.example.project.network.*
import com.example.project.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IndividualChatScreen(
    chatId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val stompClient = remember { StompChatClient.getInstance(context) }
    val currentUserId = remember { TokenManager.getUserId(context) ?: "" }

    var conversation by remember { mutableStateOf<ConversationResponse?>(null) }
    var messages by remember { mutableStateOf<List<ChatMessageDto>>(emptyList()) }
    var messageText by remember { mutableStateOf("") }
    var otherIsTyping by remember { mutableStateOf(false) }
    var showHandoverDialog by remember { mutableStateOf(false) }
    var handoverStatus by remember { mutableStateOf<HandoverStatusResponse?>(null) }
    var handoverCodeInput by remember { mutableStateOf("") }
    var handoverLoading by remember { mutableStateOf(false) }

    val connectionState by stompClient.connectionState.collectAsState()

    // Load conversation metadata and message history
    fun loadChat() {
        scope.launch {
            try {
                val api = RetrofitInstance.getApi(context)
                val convRes = api.getConversationById(chatId)
                if (convRes.isSuccessful) {
                    conversation = convRes.body()
                    // Check active claim status
                    convRes.body()?.activeClaimId?.let { claimId ->
                        val hoRes = api.getHandoverStatus(claimId)
                        if (hoRes.isSuccessful) {
                            handoverStatus = hoRes.body()
                        }
                    }
                }

                val msgRes = api.getConversationMessages(chatId)
                if (msgRes.isSuccessful) {
                    messages = msgRes.body() ?: emptyList()
                }

                // Mark messages as read
                api.markConversationAsRead(chatId)
                stompClient.sendReadReceipt(chatId)
            } catch (e: Exception) {
                Log.e("INDIVIDUAL_CHAT", "Error loading chat", e)
            }
        }
    }

    LaunchedEffect(chatId) {
        stompClient.connect()
        loadChat()
    }

    // Auto-scroll to bottom when new messages arrive
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    // Listen to real-time incoming messages via STOMP
    LaunchedEffect(chatId) {
        stompClient.incomingMessages.collectLatest { incoming ->
            if (incoming.conversationId == chatId) {
                // Deduplicate by message ID
                if (messages.none { it.id == incoming.id }) {
                    messages = messages + incoming
                    // Mark as read immediately since user is on this screen
                    RetrofitInstance.getApi(context).markConversationAsRead(chatId)
                    stompClient.sendReadReceipt(chatId)
                }
            }
        }
    }

    // Listen to real-time typing indicators
    LaunchedEffect(chatId) {
        stompClient.typingEvents.collectLatest { event ->
            if (event.conversationId == chatId && event.senderId != currentUserId) {
                otherIsTyping = event.isTyping
                if (event.isTyping) {
                    delay(3000)
                    otherIsTyping = false
                }
            }
        }
    }

    // Listen to real-time handover updates
    LaunchedEffect(chatId) {
        stompClient.handoverUpdates.collectLatest {
            conversation?.activeClaimId?.let { claimId ->
                val hoRes = RetrofitInstance.getApi(context).getHandoverStatus(claimId)
                if (hoRes.isSuccessful) {
                    val updated = hoRes.body()
                    handoverStatus = updated?.copy(
                        handoverCode = handoverStatus?.takeIf {
                            it.claimId == updated.claimId && it.codeExpiresAt == updated.codeExpiresAt
                        }?.handoverCode
                    )
                }
            }
        }
    }

    // Send message handler (STOMP first, REST fallback)
    fun sendMessage() {
        val text = messageText.trim()
        if (text.isBlank()) return

        messageText = ""
        stompClient.sendTyping(chatId, false)

        val sentViaWs = stompClient.sendChatMessage(chatId, text)
        if (!sentViaWs) {
            // REST Fallback
            scope.launch {
                try {
                    val res = RetrofitInstance.getApi(context).sendMessageRest(chatId, SendChatMessagePayload(chatId, text))
                    if (res.isSuccessful && res.body() != null) {
                        val newMsg = res.body()!!
                        if (messages.none { it.id == newMsg.id }) {
                            messages = messages + newMsg
                        }
                    }
                } catch (e: Exception) {
                    Log.e("INDIVIDUAL_CHAT", "REST send failed", e)
                    Toast.makeText(context, "Failed to send message", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // Handover API helpers
    fun initiateHandover() {
        val claimId = conversation?.activeClaimId ?: return
        scope.launch {
            try {
                handoverLoading = true
                val res = RetrofitInstance.getApi(context).initiateHandover(claimId)
                if (res.isSuccessful) {
                    handoverStatus = res.body()
                    Toast.makeText(context, "Handover initiated! 6-digit code generated.", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Error initiating handover", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, e.message, Toast.LENGTH_SHORT).show()
            } finally {
                handoverLoading = false
            }
        }
    }

    fun verifyCode() {
        val claimId = conversation?.activeClaimId ?: return
        if (handoverCodeInput.length != 6) {
            Toast.makeText(context, "Please enter full 6-digit code", Toast.LENGTH_SHORT).show()
            return
        }
        scope.launch {
            try {
                handoverLoading = true
                val res = RetrofitInstance.getApi(context).verifyHandoverCode(claimId, VerifyHandoverRequest(handoverCodeInput))
                if (res.isSuccessful) {
                    handoverStatus = res.body()
                    Toast.makeText(context, "Code verified successfully!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Invalid verification code", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, e.message, Toast.LENGTH_SHORT).show()
            } finally {
                handoverLoading = false
            }
        }
    }

    fun confirmHandover() {
        val claimId = conversation?.activeClaimId ?: return
        scope.launch {
            try {
                handoverLoading = true
                val res = RetrofitInstance.getApi(context).confirmHandover(claimId)
                if (res.isSuccessful) {
                    handoverStatus = res.body()
                    if (handoverStatus?.completed == true) {
                        Toast.makeText(context, "Item successfully returned! Great job!", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(context, "Confirmed! Waiting for other student to confirm.", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(context, e.message, Toast.LENGTH_SHORT).show()
            } finally {
                handoverLoading = false
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        UserAvatar(
                            initial = conversation?.otherParticipantName ?: "User",
                            imageUrl = conversation?.otherParticipantAvatar,
                            size = 38.dp
                        )
                        Column {
                            Text(
                                text = conversation?.otherParticipantName ?: "User",
                                style = AppTypography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(
                                            when (connectionState) {
                                                StompConnectionState.CONNECTED -> AppColors.Success
                                                StompConnectionState.CONNECTING -> AppColors.Warning
                                                else -> AppColors.TextHint
                                            },
                                            CircleShape
                                        )
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (otherIsTyping) "typing..."
                                    else if (connectionState == StompConnectionState.CONNECTED) "Active now"
                                    else "Offline",
                                    style = AppTypography.labelSmall.copy(
                                        color = if (otherIsTyping) AppColors.Primary else AppColors.TextSecondary,
                                        fontSize = 11.sp
                                    )
                                )
                            }
                        }
                    }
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
                actions = {
                    IconButton(onClick = { showHandoverDialog = true }) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = "Handover",
                            tint = if (handoverStatus?.completed == true) AppColors.Success else AppColors.Primary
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
        ) {
            // 1. Related Item Preview Bar
            conversation?.let { conv ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color.White,
                    border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (!conv.reportImageUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = conv.reportImageUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                            }
                            Column {
                                Text(
                                    text = conv.reportTitle ?: "Item Discussion",
                                    style = AppTypography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Status: ${handoverStatus?.status ?: conv.activeClaimStatus ?: "DISCUSSING"}",
                                    style = AppTypography.labelSmall.copy(
                                        color = if (handoverStatus?.completed == true) AppColors.Success else AppColors.Primary,
                                        fontSize = 11.sp
                                    )
                                )
                            }
                        }

                        Button(
                            onClick = { showHandoverDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (handoverStatus?.completed == true) AppColors.Success else AppColors.Primary
                            ),
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text(
                                text = if (handoverStatus?.completed == true) "Returned" else "Handover",
                                style = AppTypography.labelSmall.copy(fontWeight = FontWeight.Bold, color = Color.White)
                            )
                        }
                    }
                }
            }

            // 2. Messages List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    val isOutgoing = msg.senderId == currentUserId
                    MessageBubble(message = msg, isOutgoing = isOutgoing)
                }

                if (otherIsTyping) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Text(
                                text = "${conversation?.otherParticipantName ?: "User"} is typing...",
                                style = AppTypography.labelSmall.copy(color = AppColors.TextSecondary),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // 3. Message Input Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.White,
                border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextField(
                        value = messageText,
                        onValueChange = {
                            messageText = it
                            stompClient.sendTyping(chatId, it.isNotBlank())
                        },
                        placeholder = {
                            Text(
                                text = "Verify details privately...",
                                style = AppTypography.bodyMedium.copy(color = AppColors.TextHint)
                            )
                        },
                        modifier = Modifier.weight(1f),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        maxLines = 4
                    )

                    IconButton(
                        onClick = { sendMessage() },
                        enabled = messageText.isNotBlank(),
                        modifier = Modifier
                            .size(42.dp)
                            .background(
                                if (messageText.isNotBlank()) AppColors.Primary else Color(0xFFF0F0F0),
                                CircleShape
                            )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send",
                            tint = if (messageText.isNotBlank()) Color.White else AppColors.TextHint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }

    // =========================================================================
    // SECURE HANDOVER VERIFICATION DIALOG
    // =========================================================================
    if (showHandoverDialog) {
        val ho = handoverStatus
        AlertDialog(
            onDismissRequest = { showHandoverDialog = false },
            title = {
                Text(
                    text = "Peer-to-Peer Handover",
                    style = AppTypography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (ho?.completed == true) {
                        // Success state
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(AppColors.Success.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = AppColors.Success,
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Handover Completed!",
                                    style = AppTypography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = AppColors.Success
                                )
                                Text(
                                    text = "Both parties confirmed physical handover. Item marked as RETURNED.",
                                    style = AppTypography.bodySmall,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else if (ho?.status == "HANDOVER_PENDING") {
                        if (ho.isFinder) {
                            // Finder displays code
                            Text(
                                text = "Show this 6-digit code to the owner during your in-person meeting:",
                                style = AppTypography.bodySmall.copy(color = AppColors.TextSecondary)
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = AppColors.SecondaryBackground,
                                border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = ho.handoverCode ?: "------",
                                    style = AppTypography.headlineLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 6.sp,
                                        textAlign = TextAlign.Center
                                    ),
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                            if ((ho.handoverCode == null || ho.codeExpired) && !ho.ownerConfirmed) {
                                TextButton(onClick = { initiateHandover() }, enabled = !handoverLoading) {
                                    Text("Generate a new code")
                                }
                            }
                            Text(
                                text = "Once the owner enters this code, confirm the exchange below.",
                                style = AppTypography.bodySmall.copy(color = AppColors.TextHint, fontSize = 11.sp)
                            )
                        } else {
                            // Owner enters code
                            Text(
                                text = "Meet the finder in person and enter the 6-digit code shown on their screen:",
                                style = AppTypography.bodySmall.copy(color = AppColors.TextSecondary)
                            )
                            OutlinedTextField(
                                value = handoverCodeInput,
                                onValueChange = { if (it.length <= 6) handoverCodeInput = it },
                                placeholder = { Text("Enter 6-digit code") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            Button(
                                onClick = { verifyCode() },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                                enabled = !handoverLoading && handoverCodeInput.length == 6
                            ) {
                                Text("Verify Handover Code")
                            }
                        }

                        // Mutual Confirm Button
                        Button(
                            onClick = { confirmHandover() },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AppColors.Success),
                            enabled = !handoverLoading
                        ) {
                            Icon(imageVector = Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Confirm Physical Exchange")
                        }
                    } else if (ho?.isFinder == true) {
                        // Initiating handover
                        Text(
                            text = "Ready to exchange this item in person? Initiate the handover to generate a secure one-time verification code.",
                            style = AppTypography.bodyMedium.copy(color = AppColors.TextSecondary)
                        )
                        Button(
                            onClick = { initiateHandover() },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                            enabled = !handoverLoading
                        ) {
                            Text("Generate Handover Code")
                        }
                    } else {
                        Text("Ask the finder to generate a handover code when you meet to exchange the item.")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHandoverDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
fun MessageBubble(
    message: ChatMessageDto,
    isOutgoing: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isOutgoing) Arrangement.End else Arrangement.Start
    ) {
        Column(
            horizontalAlignment = if (isOutgoing) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(
                    topStart = 16.dp,
                    topEnd = 16.dp,
                    bottomStart = if (isOutgoing) 16.dp else 4.dp,
                    bottomEnd = if (isOutgoing) 4.dp else 16.dp
                ),
                color = if (isOutgoing) Color(0xFF171717) else Color.White,
                border = if (isOutgoing) null else androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault),
                shadowElevation = 0.5.dp
            ) {
                Text(
                    text = message.message,
                    style = AppTypography.bodyMedium.copy(
                        color = if (isOutgoing) Color.White else Color(0xFF171717)
                    ),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = message.createdAt?.take(16)?.replace("T", " ") ?: "",
                    style = AppTypography.labelSmall.copy(color = AppColors.TextHint, fontSize = 10.sp)
                )
                if (isOutgoing) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = if (message.isRead) Icons.Outlined.DoneAll else Icons.Outlined.Check,
                        contentDescription = null,
                        tint = if (message.isRead) AppColors.Primary else AppColors.TextHint,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}
