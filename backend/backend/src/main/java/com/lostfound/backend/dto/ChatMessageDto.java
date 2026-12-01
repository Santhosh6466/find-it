package com.lostfound.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ChatMessageDto {
    private String id;
    private String conversationId;
    private String senderId;
    private String senderName;
    private String receiverId;
    private String message;
    private boolean isRead;
    private Date createdAt;
}

