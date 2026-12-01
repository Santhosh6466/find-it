package com.lostfound.backend.service;

import com.lostfound.backend.model.Notification;
import com.lostfound.backend.repository.NotificationRepository;
import com.lostfound.backend.utils.AuthUtil;
import org.springframework.security.access.AccessDeniedException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final AuthUtil authUtil;

    private void requireNotificationOwner(String userId) {
        if (!authUtil.getCurrentUser().getId().equals(userId)) {
            throw new AccessDeniedException("You can only access your own notifications.");
        }
    }

    public Notification createNotification(
            String userId,
            String title,
            String message,
            String relatedUserId,
            String relatedReportId
    ) {
        Notification notification = Notification.builder()
                .userId(userId)
                .title(title)
                .message(message)
                .relatedUserId(relatedUserId)
                .relatedReportId(relatedReportId)
                .isRead(false)
                .createdAt(new Date())
                .build();

        Notification saved = notificationRepository.save(notification);

        try {
            messagingTemplate.convertAndSendToUser(userId, "/queue/notifications", saved);
        } catch (Exception e) {
            log.warn("Failed to broadcast real-time notification to userId={}: {}", userId, e.getMessage());
        }

        return saved;
    }

    public List<Notification> getUserNotifications(String userId) {
        requireNotificationOwner(userId);
        return notificationRepository.findByUserId(userId);
    }

    public Notification markAsRead(String id) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Notification not found"));

        requireNotificationOwner(notification.getUserId());
        notification.setIsRead(true);
        return notificationRepository.save(notification);
    }
}
