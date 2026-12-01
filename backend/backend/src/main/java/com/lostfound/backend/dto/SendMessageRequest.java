package com.lostfound.backend.dto;

import lombok.Data;

@Data
public class SendMessageRequest {

    private String senderId;

    private String receiverId;

    private String reportId;

    private String message;
}