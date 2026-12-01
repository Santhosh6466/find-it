package com.example.project.chat

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.project.components.FindItSearchBar
import com.example.project.components.UserAvatar
import com.example.project.network.RetrofitInstance
import com.example.project.network.StompChatClient
import com.example.project.network.StompConnectionState
import com.example.project.ui.theme.*
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@Composable
fun ChatsScreen(
    onChatClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val stompClient = remember { StompChatClient.getInstance(context) }

    var searchQuery by remember { mutableStateOf("") }
    var conversations by remember { mutableStateOf<List<ConversationResponse>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }

    val connectionState by stompClient.connectionState.collectAsState()

    fun fetchConversations() {
        scope.launch {
            try {
                loading = true
                val response = RetrofitInstance.getApi(context).getUserConversations()
                if (response.isSuccessful) {
                    conversations = response.body() ?: emptyList()
                }
            } catch (e: Exception) {
                Log.e("CHATS_SCREEN", "Error loading conversations", e)
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        stompClient.connect()
        fetchConversations()
    }

    // Real-time update on incoming WebSocket message
    LaunchedEffect(Unit) {
        stompClient.incomingMessages.collectLatest { msg ->
            conversations = conversations.map { c ->
                if (c.id == msg.conversationId) {
                    c.copy(
                        lastMessage = msg.message,
                        lastMessageAt = msg.createdAt ?: "Just now",
                        unreadCount = c.unreadCount + 1
                    )
                } else c
            }
        }
    }

    val filteredChats = remember(conversations, searchQuery) {
        if (searchQuery.isBlank()) conversations
        else conversations.filter {
            it.otherParticipantName.contains(searchQuery, ignoreCase = true) ||
            (it.lastMessage ?: "").contains(searchQuery, ignoreCase = true) ||
            (it.reportTitle ?: "").contains(searchQuery, ignoreCase = true)
        }
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BackgroundColor)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Chats",
                        style = AppTypography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = AppColors.TextPrimary
                        )
                    )

                    // WebSocket Connection Badge
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = when (connectionState) {
                            StompConnectionState.CONNECTED -> AppColors.Success.copy(alpha = 0.12f)
                            StompConnectionState.CONNECTING -> AppColors.Warning.copy(alpha = 0.12f)
                            else -> AppColors.TextHint.copy(alpha = 0.12f)
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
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
                            Text(
                                text = when (connectionState) {
                                    StompConnectionState.CONNECTED -> "Live"
                                    StompConnectionState.CONNECTING -> "Connecting..."
                                    else -> "Offline"
                                },
                                style = AppTypography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = when (connectionState) {
                                        StompConnectionState.CONNECTED -> AppColors.Success
                                        StompConnectionState.CONNECTING -> AppColors.Warning
                                        else -> AppColors.TextSecondary
                                    }
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                FindItSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Search messages or items...",
                    onSearch = { fetchConversations() }
                )
            }
        },
        containerColor = BackgroundColor
    ) { padding ->
        if (loading && conversations.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = AppColors.Primary)
            }
        } else if (filteredChats.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = null,
                        tint = AppColors.TextHint,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (searchQuery.isBlank()) "No conversations yet" else "No matching chats",
                        style = AppTypography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = AppColors.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (searchQuery.isBlank())
                            "Open any lost or found report and tap 'Contact Finder' or 'Contact Owner' to chat directly."
                        else "Try a different search keyword.",
                        style = AppTypography.bodySmall,
                        color = AppColors.TextSecondary,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredChats, key = { it.id }) { chat ->
                    ConversationCard(chat = chat, onClick = { onChatClick(chat.id) })
                }
            }
        }
    }
}

@Composable
fun ConversationCard(
    chat: ConversationResponse,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BorderDefault),
        shadowElevation = 0.5.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                UserAvatar(
                    initial = chat.otherParticipantName,
                    imageUrl = chat.otherParticipantAvatar,
                    size = 48.dp
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = chat.otherParticipantName,
                        style = AppTypography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = AppColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = chat.lastMessageAt?.take(10) ?: "",
                        style = AppTypography.labelSmall.copy(color = AppColors.TextHint, fontSize = 11.sp)
                    )
                }

                if (!chat.reportTitle.isNullOrBlank()) {
                    Text(
                        text = "Item: ${chat.reportTitle}",
                        style = AppTypography.labelSmall.copy(
                            color = AppColors.Primary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = chat.lastMessage ?: "Tap to start conversation...",
                        style = AppTypography.bodySmall.copy(
                            color = if (chat.unreadCount > 0) AppColors.TextPrimary else AppColors.TextSecondary,
                            fontWeight = if (chat.unreadCount > 0) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (chat.unreadCount > 0) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .background(AppColors.Primary, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (chat.unreadCount > 9) "9+" else chat.unreadCount.toString(),
                                style = AppTypography.labelSmall.copy(
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
