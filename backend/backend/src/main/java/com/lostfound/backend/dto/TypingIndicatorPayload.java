package com.lostfound.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TypingIndicatorPayload {
    private String conversationId;
    private boolean isTyping;
    private String senderId;
    private String senderName;
}

