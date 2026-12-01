package com.lostfound.backend.model.enums;

public enum ClaimStatus {
    // Peer-to-Peer Lifecycle Statuses
    INITIATED,
    DISCUSSING,
    HANDOVER_PENDING,
    HANDED_OVER,
    CANCELLED,
    DISPUTED,

    // Legacy statuses preserved for historical database compatibility
    PENDING,
    APPROVED,
    REJECTED
}
