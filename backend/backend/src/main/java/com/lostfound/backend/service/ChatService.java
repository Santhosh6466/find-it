package com.lostfound.backend.service;

import com.lostfound.backend.dto.*;
import com.lostfound.backend.model.*;
import com.lostfound.backend.model.enums.ClaimStatus;
import com.lostfound.backend.repository.*;
import com.lostfound.backend.utils.AuthUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatService {

    private final AuthUtil authUtil;
    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final ReportRepository reportRepository;
    private final UserRepository userRepository;
    private final ClaimRepository claimRepository;
    private final NotificationService notificationService;
    private final SimpMessagingTemplate messagingTemplate;

    /**
     * Create or retrieve an existing direct conversation for a specific report between two users.
     */
    public ConversationResponse createOrGetConversation(String reportId) {
        User currentUser = authUtil.getCurrentUser();
        String currentUserId = currentUser.getId();

        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new IllegalArgumentException("Report not found with id: " + reportId));

        String reportOwnerId = report.getReportedBy();
        if (reportOwnerId == null) {
            throw new IllegalStateException("Report does not have a valid reporter");
        }

        if (reportOwnerId.equals(currentUserId)) {
            throw new IllegalArgumentException("You cannot start a conversation with yourself on your own report.");
        }

        // Look for existing conversation between these two users on this report
        Optional<Conversation> existing = conversationRepository.findByReportIdAndParticipants(
                reportId, currentUserId, reportOwnerId
        );

        Conversation conversation;
        if (existing.isPresent()) {
            conversation = existing.get();
        } else {
            String thumbnail = (report.getImageUrls() != null && !report.getImageUrls().isEmpty())
                    ? report.getImageUrls().get(0)
                    : null;

            conversation = Conversation.builder()
                    .reportId(reportId)
                    .reportTitle(report.getTitle())
                    .reportType(report.getType() != null ? report.getType().name() : "LOST")
                    .reportImageUrl(thumbnail)
                    .participantOneId(reportOwnerId)
                    .participantTwoId(currentUserId)
                    .participantIds(List.of(reportOwnerId, currentUserId))
                    .createdAt(new Date())
                    .updatedAt(new Date())
                    .build();

            conversation = conversationRepository.save(conversation);

            // Notify the report owner that someone contacted them
            notificationService.createNotification(
                    reportOwnerId,
                    "New Inquiry",
                    currentUser.getFullName() + " started a chat regarding your report: " + report.getTitle(),
                    currentUserId,
                    reportId
            );
        }

        return mapToConversationResponse(conversation, currentUserId);
    }

    /**
     * List all direct conversations for the currently authenticated user.
     */
    public List<ConversationResponse> getUserConversations() {
        User currentUser = authUtil.getCurrentUser();
        String currentUserId = currentUser.getId();

        List<Conversation> conversations = conversationRepository
                .findByParticipantIdsContainingOrderByLastMessageAtDesc(currentUserId);

        // Fallback to createdAt if lastMessageAt is null
        if (conversations.isEmpty()) {
            conversations = conversationRepository
                    .findByParticipantIdsContainingOrderByCreatedAtDesc(currentUserId);
        }

        return conversations.stream()
                .map(conv -> mapToConversationResponse(conv, currentUserId))
                .collect(Collectors.toList());
    }

    /**
     * Retrieve conversation details by ID for an authorized participant.
     */
    public ConversationResponse getConversationById(String conversationId) {
        User currentUser = authUtil.getCurrentUser();
        String currentUserId = currentUser.getId();

        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new IllegalArgumentException("Conversation not found"));

        validateParticipant(conversation, currentUserId);
        return mapToConversationResponse(conversation, currentUserId);
    }

    /**
     * Retrieve all messages in a conversation. Only authorized participants can access.
     */
    public List<ChatMessageDto> getConversationMessages(String conversationId) {
        User currentUser = authUtil.getCurrentUser();
        String currentUserId = currentUser.getId();

        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new IllegalArgumentException("Conversation not found"));

        validateParticipant(conversation, currentUserId);

        List<Message> messages = messageRepository.findByConversationIdOrderByCreatedAtAsc(conversationId);

        Map<String, String> userNames = new HashMap<>();

        return messages.stream().map(msg -> {
            String senderName = userNames.computeIfAbsent(msg.getSenderId(), id ->
                    userRepository.findById(id).map(User::getFullName).orElse("User")
            );
            return ChatMessageDto.builder()
                    .id(msg.getId())
                    .conversationId(msg.getConversationId())
                    .senderId(msg.getSenderId())
                    .senderName(senderName)
                    .receiverId(msg.getReceiverId())
                    .message(msg.getMessage())
                    .isRead(msg.isRead())
                    .createdAt(msg.getCreatedAt())
                    .build();
        }).collect(Collectors.toList());
    }

    /**
     * Send a message within a conversation.
     * Persists in MongoDB first, updates conversation metadata, and then dispatches via STOMP / WebSocket.
     */
    public ChatMessageDto sendMessage(String conversationId, String content, String authenticatedUserId) {
        if (content == null || content.trim().isEmpty()) {
            throw new IllegalArgumentException("Message content cannot be blank");
        }

        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new IllegalArgumentException("Conversation not found"));

        validateParticipant(conversation, authenticatedUserId);

        // Identify recipient
        String receiverId = conversation.getParticipantOneId().equals(authenticatedUserId)
                ? conversation.getParticipantTwoId()
                : conversation.getParticipantOneId();

        User sender = userRepository.findById(authenticatedUserId)
                .orElseThrow(() -> new IllegalArgumentException("Sender not found"));

        // 1. Persist message in MongoDB
        Message message = Message.builder()
                .conversationId(conversationId)
                .senderId(authenticatedUserId)
                .receiverId(receiverId)
                .reportId(conversation.getReportId())
                .message(content.trim())
                .isRead(false)
                .createdAt(new Date())
                .build();

        message = messageRepository.save(message);

        // 2. Update conversation metadata
        conversation.setLastMessage(content.trim());
        conversation.setLastMessageAt(message.getCreatedAt());
        conversation.setLastSenderId(authenticatedUserId);
        conversation.setUpdatedAt(new Date());

        if (receiverId.equals(conversation.getParticipantOneId())) {
            conversation.setUnreadCountParticipantOne(conversation.getUnreadCountParticipantOne() + 1);
        } else {
            conversation.setUnreadCountParticipantTwo(conversation.getUnreadCountParticipantTwo() + 1);
        }
        conversationRepository.save(conversation);

        // 3. Prepare DTO
        ChatMessageDto dto = ChatMessageDto.builder()
                .id(message.getId())
                .conversationId(conversationId)
                .senderId(authenticatedUserId)
                .senderName(sender.getFullName())
                .receiverId(receiverId)
                .message(message.getMessage())
                .isRead(false)
                .createdAt(message.getCreatedAt())
                .build();

        // 4. Real-time STOMP delivery to recipient's private destination
        try {
            messagingTemplate.convertAndSendToUser(receiverId, "/queue/messages", dto);
            // Also notify sender for real-time multi-device sync
            messagingTemplate.convertAndSendToUser(authenticatedUserId, "/queue/messages", dto);
        } catch (Exception e) {
            log.error("Failed to broadcast WebSocket message: {}", e.getMessage());
        }

        // 5. In-app notification
        notificationService.createNotification(
                receiverId,
                "New Message from " + sender.getFullName(),
                content.length() > 60 ? content.substring(0, 57) + "..." : content,
                authenticatedUserId,
                conversation.getReportId()
        );

        return dto;
    }

    /**
     * Mark all messages in a conversation sent to current user as read.
     */
    public void markConversationAsRead(String conversationId, String authenticatedUserId) {
        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new IllegalArgumentException("Conversation not found"));

        validateParticipant(conversation, authenticatedUserId);

        List<Message> unreadMessages = messageRepository
                .findByConversationIdAndReceiverIdAndIsReadFalse(conversationId, authenticatedUserId);

        if (!unreadMessages.isEmpty()) {
            for (Message msg : unreadMessages) {
                msg.setRead(true);
            }
            messageRepository.saveAll(unreadMessages);
        }

        if (authenticatedUserId.equals(conversation.getParticipantOneId())) {
            conversation.setUnreadCountParticipantOne(0);
        } else {
            conversation.setUnreadCountParticipantTwo(0);
        }
        conversationRepository.save(conversation);

        // Notify the other participant that messages were read
        String otherParticipantId = authenticatedUserId.equals(conversation.getParticipantOneId())
                ? conversation.getParticipantTwoId()
                : conversation.getParticipantOneId();

        try {
            ReadReceiptPayload payload = ReadReceiptPayload.builder()
                    .conversationId(conversationId)
                    .readByUserId(authenticatedUserId)
                    .readAt(new Date())
                    .build();
            messagingTemplate.convertAndSendToUser(otherParticipantId, "/queue/read-receipts", payload);
        } catch (Exception e) {
            log.warn("Failed to send read receipt: {}", e.getMessage());
        }
    }

    /**
     * Relay transient typing indicators to the other conversation participant.
     */
    public void handleTypingIndicator(TypingIndicatorPayload payload, String authenticatedUserId) {
        if (payload == null || payload.getConversationId() == null) return;

        Conversation conversation = conversationRepository.findById(payload.getConversationId()).orElse(null);
        if (conversation == null) return;

        if (!conversation.getParticipantIds().contains(authenticatedUserId)) return;

        String otherParticipantId = authenticatedUserId.equals(conversation.getParticipantOneId())
                ? conversation.getParticipantTwoId()
                : conversation.getParticipantOneId();

        User user = userRepository.findById(authenticatedUserId).orElse(null);

        TypingIndicatorPayload broadcastPayload = TypingIndicatorPayload.builder()
                .conversationId(payload.getConversationId())
                .isTyping(payload.isTyping())
                .senderId(authenticatedUserId)
                .senderName(user != null ? user.getFullName() : "Someone")
                .build();

        try {
            messagingTemplate.convertAndSendToUser(otherParticipantId, "/queue/typing", broadcastPayload);
        } catch (Exception e) {
            log.warn("Failed to broadcast typing indicator: {}", e.getMessage());
        }
    }

    private void validateParticipant(Conversation conversation, String userId) {
        if (!conversation.getParticipantIds().contains(userId)) {
            throw new AccessDeniedException("You are not an authorized participant in this conversation.");
        }
    }

    private ConversationResponse mapToConversationResponse(Conversation conv, String currentUserId) {
        String otherUserId = currentUserId.equals(conv.getParticipantOneId())
                ? conv.getParticipantTwoId()
                : conv.getParticipantOneId();

        User otherUser = userRepository.findById(otherUserId).orElse(null);
        String otherName = (otherUser != null) ? otherUser.getFullName() : "Campus User";
        String otherAvatar = (otherUser != null) ? otherUser.getProfileImage() : null;
        String otherRole = (otherUser != null) ? otherUser.getRole() : "Student";

        int unreadCount = currentUserId.equals(conv.getParticipantOneId())
                ? conv.getUnreadCountParticipantOne()
                : conv.getUnreadCountParticipantTwo();

        // Check active claim status if linked
        String activeClaimId = conv.getActiveClaimId();
        String activeClaimStatus = null;
        if (activeClaimId != null) {
            Optional<Claim> cl = claimRepository.findById(activeClaimId);
            if (cl.isPresent()) {
                activeClaimStatus = cl.get().getStatus().name();
            }
        } else {
            // Check if there is an active claim on this report between these users
            Optional<Claim> activeClaim = claimRepository.findByConversationId(conv.getId());
            if (activeClaim.isPresent()) {
                activeClaimId = activeClaim.get().getId();
                activeClaimStatus = activeClaim.get().getStatus().name();
            }
        }

        return ConversationResponse.builder()
                .id(conv.getId())
                .reportId(conv.getReportId())
                .reportTitle(conv.getReportTitle())
                .reportType(conv.getReportType())
                .reportImageUrl(conv.getReportImageUrl())
                .otherParticipantId(otherUserId)
                .otherParticipantName(otherName)
                .otherParticipantAvatar(otherAvatar)
                .otherParticipantRole(otherRole)
                .lastMessage(conv.getLastMessage())
                .lastMessageAt(conv.getLastMessageAt() != null ? conv.getLastMessageAt() : conv.getCreatedAt())
                .unreadCount(unreadCount)
                .activeClaimId(activeClaimId)
                .activeClaimStatus(activeClaimStatus)
                .build();
    }

    // =========================================================================
    // LEGACY REST API BACKWARD COMPATIBILITY
    // =========================================================================

    public Message sendMessage(SendMessageRequest request) {
        User currentUser = authUtil.getCurrentUser();
        String senderId = currentUser.getId();

        // Find or create conversation for legacy requests
        String reportId = request.getReportId();
        String receiverId = request.getReceiverId();

        Conversation conversation = null;
        if (reportId != null) {
            conversation = conversationRepository.findByReportIdAndParticipants(reportId, senderId, receiverId)
                    .orElse(null);
        }

        if (conversation == null) {
            Report report = (reportId != null) ? reportRepository.findById(reportId).orElse(null) : null;
            String repTitle = (report != null) ? report.getTitle() : "Report";
            String repType = (report != null && report.getType() != null) ? report.getType().name() : "LOST";
            String thumb = (report != null && report.getImageUrls() != null && !report.getImageUrls().isEmpty())
                    ? report.getImageUrls().get(0) : null;

            conversation = Conversation.builder()
                    .reportId(reportId)
                    .reportTitle(repTitle)
                    .reportType(repType)
                    .reportImageUrl(thumb)
                    .participantOneId(senderId)
                    .participantTwoId(receiverId)
                    .participantIds(List.of(senderId, receiverId))
                    .createdAt(new Date())
                    .updatedAt(new Date())
                    .build();
            conversation = conversationRepository.save(conversation);
        }

        ChatMessageDto dto = sendMessage(conversation.getId(), request.getMessage(), senderId);

        return Message.builder()
                .id(dto.getId())
                .conversationId(dto.getConversationId())
                .senderId(dto.getSenderId())
                .receiverId(dto.getReceiverId())
                .reportId(reportId)
                .message(dto.getMessage())
                .createdAt(dto.getCreatedAt())
                .build();
    }

    public List<Message> getConversation(String senderId, String receiverId) {
        String currentUserId = authUtil.getCurrentUser().getId();
        if (!currentUserId.equals(senderId) && !currentUserId.equals(receiverId)) {
            throw new AccessDeniedException("You can only read conversations you participate in.");
        }
        List<Message> sent = messageRepository.findBySenderIdAndReceiverId(senderId, receiverId);
        List<Message> received = messageRepository.findByReceiverIdAndSenderId(senderId, receiverId);
        List<Message> all = new ArrayList<>();
        all.addAll(sent);
        all.addAll(received);
        all.sort(Comparator.comparing(Message::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder())));
        return all;
    }
}
