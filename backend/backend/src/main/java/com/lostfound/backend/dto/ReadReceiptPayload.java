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
public class ReadReceiptPayload {
    private String conversationId;
    private String readByUserId;
    private Date readAt;
}

