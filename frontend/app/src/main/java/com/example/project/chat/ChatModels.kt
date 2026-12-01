package com.example.project.chat

import com.google.gson.annotations.SerializedName

data class ConversationResponse(
    val id: String,
    val reportId: String,
    val reportTitle: String? = null,
    val reportType: String? = null,
    val reportImageUrl: String? = null,
    val otherParticipantId: String,
    val otherParticipantName: String,
    val otherParticipantAvatar: String? = null,
    val otherParticipantRole: String? = null,
    val lastMessage: String? = null,
    val lastMessageAt: String? = null,
    val unreadCount: Int = 0,
    val activeClaimId: String? = null,
    val activeClaimStatus: String? = null
)

data class ChatMessageDto(
    val id: String,
    val conversationId: String,
    val senderId: String,
    val senderName: String? = null,
    val receiverId: String,
    val message: String,
    @SerializedName("isRead", alternate = ["read"])
    val isRead: Boolean = false,
    val createdAt: String? = null
)

data class CreateConversationRequest(
    val reportId: String
)

data class SendChatMessagePayload(
    val conversationId: String,
    val message: String
)

data class TypingIndicatorPayload(
    val conversationId: String,
    val isTyping: Boolean,
    val senderId: String? = null,
    val senderName: String? = null
)

data class ReadReceiptPayload(
    val conversationId: String,
    val readByUserId: String? = null,
    val readAt: String? = null
)

// Legacy adapter UI models preserved
data class ChatConversation(
    val id: String,
    val name: String,
    val lastMessage: String,
    val timestamp: String,
    val unreadCount: Int = 0,
    val avatarUrl: String? = null,
    val isOnline: Boolean = false,
    val role: String = "Student",
    val reportTitle: String? = null
)

data class ChatMessage(
    val id: String,
    val senderName: String,
    val text: String,
    val timestamp: String,
    val isOutgoing: Boolean,
    val isRead: Boolean = true
)
