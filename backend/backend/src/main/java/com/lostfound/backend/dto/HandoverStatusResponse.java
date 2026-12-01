package com.lostfound.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class HandoverStatusResponse {
    private String claimId;
    private String reportId;
    private String conversationId;
    private String status;

    @JsonProperty("isFinder")
    private boolean isFinder;

    @JsonProperty("isOwner")
    private boolean isOwner;

    // The raw 6-digit handover code is provided ONLY to the Finder who possesses the item!
    // For the Owner, this field will be null so they must get it from the Finder in person.
    private String handoverCode;

    private Date codeExpiresAt;
    private boolean codeExpired;
    private int attemptsLeft;

    private boolean ownerConfirmed;
    private boolean finderConfirmed;

    private boolean completed;
}
