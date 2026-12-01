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
public class ConversationResponse {
    private String id;
    private String reportId;
    private String reportTitle;
    private String reportType;
    private String reportImageUrl;

    private String otherParticipantId;
    private String otherParticipantName;
    private String otherParticipantAvatar;
    private String otherParticipantRole;

    private String lastMessage;
    private Date lastMessageAt;
    private int unreadCount;

    private String activeClaimId;
    private String activeClaimStatus;
}

