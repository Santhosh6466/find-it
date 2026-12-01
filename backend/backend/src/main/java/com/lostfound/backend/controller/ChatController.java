package com.lostfound.backend.controller;

import com.lostfound.backend.dto.*;
import com.lostfound.backend.model.Message;
import com.lostfound.backend.service.ChatService;
import com.lostfound.backend.utils.AuthUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;
    private final AuthUtil authUtil;

    // =========================================================================
    // REST API - DIRECT USER-TO-USER CONVERSATIONS
    // =========================================================================

    /**
     * Create or retrieve conversation linked to a specific report.
     */
    @PostMapping("/conversations")
    public ResponseEntity<ConversationResponse> createOrGetConversation(
            @RequestBody CreateConversationRequest request
    ) {
        log.info("Creating or retrieving conversation for reportId: {}", request.getReportId());
        return ResponseEntity.ok(chatService.createOrGetConversation(request.getReportId()));
    }

    /**
     * Get all active direct conversations for the authenticated user.
     */
    @GetMapping("/conversations")
    public ResponseEntity<List<ConversationResponse>> getUserConversations() {
        return ResponseEntity.ok(chatService.getUserConversations());
    }

    /**
     * Get conversation summary by ID.
     */
    @GetMapping("/conversations/{conversationId}")
    public ResponseEntity<ConversationResponse> getConversationById(
            @PathVariable String conversationId
    ) {
        return ResponseEntity.ok(chatService.getConversationById(conversationId));
    }

    /**
     * Get message history for a conversation.
     */
    @GetMapping("/conversations/{conversationId}/messages")
    public ResponseEntity<List<ChatMessageDto>> getConversationMessages(
            @PathVariable String conversationId
    ) {
        return ResponseEntity.ok(chatService.getConversationMessages(conversationId));
    }

    /**
     * Send a message via REST (fallback or alternative to WebSocket).
     */
    @PostMapping("/conversations/{conversationId}/messages")
    public ResponseEntity<ChatMessageDto> sendMessageRest(
            @PathVariable String conversationId,
            @RequestBody SendChatMessagePayload payload
    ) {
        String currentUserId = authUtil.getCurrentUser().getId();
        return ResponseEntity.ok(chatService.sendMessage(conversationId, payload.getMessage(), currentUserId));
    }

    /**
     * Mark all messages in a conversation as read.
     */
    @PutMapping("/conversations/{conversationId}/read")
    public ResponseEntity<Map<String, String>> markAsRead(
            @PathVariable String conversationId
    ) {
        String currentUserId = authUtil.getCurrentUser().getId();
        chatService.markConversationAsRead(conversationId, currentUserId);
        return ResponseEntity.ok(Map.of("status", "success", "conversationId", conversationId));
    }

    // =========================================================================
    // STOMP WEBSOCKET MESSAGE HANDLERS (/app/chat.*)
    // =========================================================================

    /**
     * Real-time STOMP message sending. Destination: /app/chat.send
     * Authenticated sender principal is validated against conversation participants.
     */
    @MessageMapping("/chat.send")
    public void handleStompSendMessage(
            @Payload SendChatMessagePayload payload,
            Principal principal
    ) {
        if (principal == null) {
            log.warn("STOMP /chat.send rejected: unauthenticated session");
            return;
        }
        String authenticatedUserId = principal.getName();
        log.info("STOMP /chat.send received from userId={}", authenticatedUserId);
        chatService.sendMessage(payload.getConversationId(), payload.getMessage(), authenticatedUserId);
    }

    /**
     * Real-time STOMP typing indicator. Destination: /app/chat.typing
     */
    @MessageMapping("/chat.typing")
    public void handleStompTyping(
            @Payload TypingIndicatorPayload payload,
            Principal principal
    ) {
        if (principal == null) return;
        chatService.handleTypingIndicator(payload, principal.getName());
    }

    /**
     * Real-time STOMP read receipt. Destination: /app/chat.read
     */
    @MessageMapping("/chat.read")
    public void handleStompReadReceipt(
            @Payload ReadReceiptPayload payload,
            Principal principal
    ) {
        if (principal == null) return;
        chatService.markConversationAsRead(payload.getConversationId(), principal.getName());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleIllegalArgument(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> handleIllegalState(IllegalStateException ex) {
        return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    public ResponseEntity<Map<String, String>> handleAccessDenied(org.springframework.security.access.AccessDeniedException ex) {
        return ResponseEntity.status(org.springframework.http.HttpStatus.FORBIDDEN).body(Map.of("error", ex.getMessage()));
    }

    // =========================================================================
    // LEGACY REST APIS (BACKWARD COMPATIBILITY)
    // =========================================================================

    @PostMapping("/send")
    public ResponseEntity<Message> sendMessageLegacy(@RequestBody SendMessageRequest request) {
        return ResponseEntity.ok(chatService.sendMessage(request));
    }

    @GetMapping
    public ResponseEntity<List<Message>> getConversationLegacy(
            @RequestParam String senderId,
            @RequestParam String receiverId
    ) {
        return ResponseEntity.ok(chatService.getConversation(senderId, receiverId));
    }
}
