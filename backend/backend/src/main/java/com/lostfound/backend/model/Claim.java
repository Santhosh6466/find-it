package com.lostfound.backend.model;

import com.lostfound.backend.model.enums.ClaimStatus;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Date;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Document(collection = "claims")
public class Claim {

    @Id
    private String id;

    @Indexed
    private String reportId;

    @Indexed
    private String ownerId;

    @Indexed
    private String founderId;

    @Indexed
    private String claimantId;

    @Indexed
    private String conversationId;

    private String proofText;

    private List<String> proofImages;

    // Legacy secret code (kept for backward compatibility)
    private String secretCode;

    // Secure Peer-to-Peer Handover Verification
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String handoverCodeHash;
    private Date handoverCodeExpiresAt;
    @Builder.Default
    private int handoverAttempts = 0;
    @Builder.Default
    private boolean ownerConfirmed = false;
    @Builder.Default
    private boolean finderConfirmed = false;

    private ClaimStatus status;

    private Date createdAt;
    private Date updatedAt;
}
