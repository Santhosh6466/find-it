package com.example.project.claims

import com.google.gson.annotations.SerializedName

data class Claim(
    val id: String?,
    val reportId: String,
    @SerializedName("ownerId")
    val ownerId: String? = null,
    @SerializedName("founderId")
    val founderId: String? = null,
    @SerializedName("claimantId", alternate = ["userId"])
    val claimantId: String? = null,
    val conversationId: String? = null,
    val proofText: String? = null,
    val proofImages: List<String>? = null,
    val status: String?, // INITIATED, DISCUSSING, HANDOVER_PENDING, HANDED_OVER, CANCELLED
    val ownerConfirmed: Boolean = false,
    val finderConfirmed: Boolean = false,
    val createdAt: String? = null,
    val updatedAt: String? = null
)

data class CreateClaimRequest(
    val reportId: String,
    val proofText: String,
    val proofImages: List<String>
)

data class VerifyHandoverRequest(
    val code: String
)

data class HandoverStatusResponse(
    val claimId: String,
    val reportId: String,
    val conversationId: String? = null,
    val status: String,
    @SerializedName("isFinder", alternate = ["finder"])
    val isFinder: Boolean = false,
    @SerializedName("isOwner", alternate = ["owner"])
    val isOwner: Boolean = false,
    val handoverCode: String? = null,
    val codeExpiresAt: String? = null,
    val codeExpired: Boolean = false,
    val attemptsLeft: Int = 5,
    val ownerConfirmed: Boolean = false,
    val finderConfirmed: Boolean = false,
    val completed: Boolean = false
)
