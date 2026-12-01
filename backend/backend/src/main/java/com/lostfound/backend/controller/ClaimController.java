package com.lostfound.backend.controller;

import com.lostfound.backend.dto.CreateClaimRequest;
import com.lostfound.backend.dto.HandoverStatusResponse;
import com.lostfound.backend.dto.VerifyHandoverRequest;
import com.lostfound.backend.model.Claim;
import com.lostfound.backend.service.ClaimService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/claims")
@RequiredArgsConstructor
public class ClaimController {

    private final ClaimService claimService;

    // =========================================================================
    // PEER-TO-PEER DIRECT HANDOVER LIFECYCLE
    // =========================================================================

    /**
     * Start peer-to-peer discussion/claim between lost owner and finder.
     */
    @PostMapping("/peer")
    public ResponseEntity<Claim> initiatePeerClaim(
            @RequestParam String reportId,
            @RequestParam(required = false) String conversationId
    ) {
        log.info("Initiating peer claim for reportId: {}, conversationId: {}", reportId, conversationId);
        return ResponseEntity.ok(claimService.initiatePeerClaim(reportId, conversationId));
    }

    /**
     * Get all claims for the current user (as owner or finder).
     */
    @GetMapping("/my")
    public ResponseEntity<List<Claim>> getUserClaims() {
        return ResponseEntity.ok(claimService.getUserClaims());
    }

    /**
     * Get handover verification status.
     */
    @GetMapping("/{id}/handover")
    public ResponseEntity<HandoverStatusResponse> getHandoverStatus(
            @PathVariable String id
    ) {
        return ResponseEntity.ok(claimService.getHandoverStatus(id));
    }

    /**
     * Step 1: Initiate handover and generate secure random one-time verification code.
     * Code is provided ONLY to the Finder who possesses the item.
     */
    @PostMapping("/{id}/handover/initiate")
    public ResponseEntity<HandoverStatusResponse> initiateHandover(
            @PathVariable String id
    ) {
        log.info("Initiating secure handover for claimId: {}", id);
        return ResponseEntity.ok(claimService.initiateHandover(id));
    }

    /**
     * Step 2: The Owner enters the verification code received physically from Finder.
     */
    @PostMapping("/{id}/handover/verify")
    public ResponseEntity<HandoverStatusResponse> verifyHandover(
            @PathVariable String id,
            @RequestBody VerifyHandoverRequest request
    ) {
        log.info("Verifying handover code for claimId: {}", id);
        return ResponseEntity.ok(claimService.verifyHandoverCode(id, request.getCode()));
    }

    /**
     * Step 3: Independent Confirmation of physical handover by either participant.
     */
    @PostMapping("/{id}/handover/confirm")
    public ResponseEntity<HandoverStatusResponse> confirmHandover(
            @PathVariable String id
    ) {
        log.info("Confirming physical handover for claimId: {}", id);
        return ResponseEntity.ok(claimService.confirmPhysicalHandover(id));
    }

    /**
     * Cancel an active claim or handover.
     */
    @PostMapping("/{id}/handover/cancel")
    public ResponseEntity<HandoverStatusResponse> cancelHandover(
            @PathVariable String id
    ) {
        log.info("Cancelling handover for claimId: {}", id);
        return ResponseEntity.ok(claimService.cancelHandover(id));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<java.util.Map<String, String>> handleIllegalArgument(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(java.util.Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<java.util.Map<String, String>> handleIllegalState(IllegalStateException ex) {
        return ResponseEntity.badRequest().body(java.util.Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    public ResponseEntity<java.util.Map<String, String>> handleAccessDenied(org.springframework.security.access.AccessDeniedException ex) {
        return ResponseEntity.status(org.springframework.http.HttpStatus.FORBIDDEN).body(java.util.Map.of("error", ex.getMessage()));
    }

    // =========================================================================
    // LEGACY REST API BACKWARD COMPATIBILITY
    // =========================================================================

    @PostMapping
    public ResponseEntity<Claim> createClaim(
            @RequestBody CreateClaimRequest request
    ) {
        return ResponseEntity.ok(claimService.createClaim(request));
    }

    @GetMapping("/report/{reportId}")
    public ResponseEntity<List<Claim>> getClaimsByReport(
            @PathVariable String reportId
    ) {
        return ResponseEntity.ok(claimService.getClaimsByReport(reportId));
    }

    @PutMapping("/{id}/handover")
    public ResponseEntity<Claim> handoverClaim(
            @PathVariable String id
    ) {
        return ResponseEntity.ok(claimService.handoverClaim(id));
    }
}
