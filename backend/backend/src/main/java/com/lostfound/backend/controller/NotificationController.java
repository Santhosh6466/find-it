package com.lostfound.backend.controller;

import com.lostfound.backend.model.Notification;
import com.lostfound.backend.service.NotificationService;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor

public class NotificationController {

    private final NotificationService
            notificationService;

    @GetMapping("/{userId}")
    public List<Notification> getNotifications(
            @PathVariable String userId
    ) {

        return notificationService
                .getUserNotifications(userId);
    }

    @PutMapping("/{id}/read")
    public Notification markAsRead(
            @PathVariable String id
    ) {

        return notificationService.markAsRead(id);
    }
}