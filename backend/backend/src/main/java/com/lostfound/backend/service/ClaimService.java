package com.lostfound.backend.service;

import com.lostfound.backend.dto.*;
import com.lostfound.backend.model.*;
import com.lostfound.backend.model.enums.ClaimStatus;
import com.lostfound.backend.model.enums.ReportStatus;
import com.lostfound.backend.model.enums.ReportType;
import com.lostfound.backend.repository.*;
import com.lostfound.backend.utils.AuthUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class ClaimService {

    private final AuthUtil authUtil;
    private final ClaimRepository claimRepository;
    private final ReportRepository reportRepository;
    private final ConversationRepository conversationRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final SimpMessagingTemplate messagingTemplate;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int MAX_HANDOVER_ATTEMPTS = 5;
    private static final long CODE_EXPIRATION_MS = 30 * 60 * 1000L; // 30 minutes

    /**
     * Helper to compute SHA-256 hash for secure storage of verification code.
     */
    private static String hashVerificationCode(String code) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(code.trim().getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            throw new RuntimeException("Error hashing verification code", e);
        }
    }

    /**
     * Determine whether the given user is the Finder (possesses the item) or Owner.
     * For LOST report: reporter is Owner, other person is Finder.
     * For FOUND report: reporter is Finder, other person is Owner.
     */
    private boolean isUserFinder(Report report, String userId) {
        if (report.getType() == ReportType.LOST) {
            return !userId.equals(report.getReportedBy());
        } else {
            return userId.equals(report.getReportedBy());
        }
    }

    /**
     * Initiate or retrieve a peer-to-peer claim linked to a report and conversation.
     */
    public Claim initiatePeerClaim(String reportId, String conversationId) {
        User currentUser = authUtil.getCurrentUser();
        String currentUserId = currentUser.getId();

        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new IllegalArgumentException("Report not found"));

        if (report.getReportedBy().equals(currentUserId)) {
            throw new IllegalArgumentException("Cannot create a claim on your own report");
        }

        if (report.getStatus() == ReportStatus.RETURNED) {
            throw new IllegalStateException("This item has already been successfully returned");
        }

        // Check if an active claim already exists on this report
        Optional<Claim> activeClaimOpt = claimRepository.findFirstByReportIdAndStatusInOrderByCreatedAtDesc(
                reportId,
                List.of(ClaimStatus.INITIATED, ClaimStatus.DISCUSSING, ClaimStatus.HANDOVER_PENDING, ClaimStatus.PENDING, ClaimStatus.APPROVED)
        );

        if (activeClaimOpt.isPresent()) {
            Claim activeClaim = activeClaimOpt.get();
            // If already claimed by another user
            if (!activeClaim.getClaimantId().equals(currentUserId) && !activeClaim.getOwnerId().equals(currentUserId)) {
                throw new IllegalStateException("This report currently has an active recovery in progress with another student");
            }
            if (conversationId != null && activeClaim.getConversationId() == null) {
                activeClaim.setConversationId(conversationId);
                return claimRepository.save(activeClaim);
            }
            return activeClaim;
        }

        // Create new peer claim in DISCUSSING status
        String ownerId = (report.getType() == ReportType.LOST) ? report.getReportedBy() : currentUserId;
        String finderId = (report.getType() == ReportType.LOST) ? currentUserId : report.getReportedBy();

        Claim claim = Claim.builder()
                .reportId(reportId)
                .ownerId(ownerId)
                .founderId(finderId)
                .claimantId(currentUserId)
                .conversationId(conversationId)
                .status(ClaimStatus.DISCUSSING)
                .ownerConfirmed(false)
                .finderConfirmed(false)
                .createdAt(new Date())
                .updatedAt(new Date())
                .build();

        final Claim savedClaim = claimRepository.save(claim);

        // Update conversation with active claim link
        if (conversationId != null) {
            conversationRepository.findById(conversationId).ifPresent(conv -> {
                conv.setActiveClaimId(savedClaim.getId());
                conversationRepository.save(conv);
            });
        }

        return savedClaim;
    }

    /**
     * Get Handover Status for a claim. Only participants can view.
     * The raw 6-digit code is shown ONLY to the Finder who possesses the item!
     */
    public HandoverStatusResponse getHandoverStatus(String claimId) {
        User currentUser = authUtil.getCurrentUser();
        String currentUserId = currentUser.getId();

        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new IllegalArgumentException("Claim not found"));

        validateClaimParticipant(claim, currentUserId);

        Report report = reportRepository.findById(claim.getReportId())
                .orElseThrow(() -> new IllegalArgumentException("Report not found"));

        boolean isFinder = isUserFinder(report, currentUserId);
        boolean isOwner = !isFinder;

        boolean codeExpired = claim.getHandoverCodeExpiresAt() != null &&
                new Date().after(claim.getHandoverCodeExpiresAt());

        int attemptsLeft = Math.max(0, MAX_HANDOVER_ATTEMPTS - claim.getHandoverAttempts());
        boolean completed = (claim.getStatus() == ClaimStatus.HANDED_OVER);

        return HandoverStatusResponse.builder()
                .claimId(claim.getId())
                .reportId(claim.getReportId())
                .conversationId(claim.getConversationId())
                .status(claim.getStatus().name())
                .isFinder(isFinder)
                .isOwner(isOwner)
                .handoverCode(null) // Never expose hash or raw code in general status
                .codeExpiresAt(claim.getHandoverCodeExpiresAt())
                .codeExpired(codeExpired)
                .attemptsLeft(attemptsLeft)
                .ownerConfirmed(claim.isOwnerConfirmed())
                .finderConfirmed(claim.isFinderConfirmed())
                .completed(completed)
                .build();
    }

    /**
     * Step 1: Initiate Handover Verification.
     * Generates a 6-digit code, hashes it with SHA-256, sets 30-min expiration, and returns code to the Finder.
     */
    public HandoverStatusResponse initiateHandover(String claimId) {
        User currentUser = authUtil.getCurrentUser();
        String currentUserId = currentUser.getId();

        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new IllegalArgumentException("Claim not found"));

        validateClaimParticipant(claim, currentUserId);

        Report report = reportRepository.findById(claim.getReportId())
                .orElseThrow(() -> new IllegalArgumentException("Report not found"));

        if (report.getStatus() == ReportStatus.RETURNED || claim.getStatus() == ClaimStatus.HANDED_OVER) {
            throw new IllegalStateException("Item is already handed over and returned");
        }

        if (!isUserFinder(report, currentUserId)) {
            throw new IllegalArgumentException("Only the finder can generate the handover code.");
        }
        if (claim.getStatus() == ClaimStatus.CANCELLED || claim.getStatus() == ClaimStatus.REJECTED
                || claim.getStatus() == ClaimStatus.DISPUTED) {
            throw new IllegalStateException("This claim is no longer active.");
        }

        // Generate cryptographically secure random 6-digit verification code
        int randomCodeInt = 100000 + SECURE_RANDOM.nextInt(900000);
        String rawCode = String.valueOf(randomCodeInt);

        // Store only the hash
        String codeHash = hashVerificationCode(rawCode);
        Date expiresAt = new Date(System.currentTimeMillis() + CODE_EXPIRATION_MS);

        claim.setHandoverCodeHash(codeHash);
        claim.setHandoverCodeExpiresAt(expiresAt);
        claim.setHandoverAttempts(0);
        claim.setOwnerConfirmed(false);
        claim.setFinderConfirmed(false);
        claim.setStatus(ClaimStatus.HANDOVER_PENDING);
        claim.setUpdatedAt(new Date());

        claim = claimRepository.save(claim);

        // Update report to CLAIMED
        if (report.getStatus() != ReportStatus.CLAIMED) {
            report.setStatus(ReportStatus.CLAIMED);
            reportRepository.save(report);
        }

        boolean isFinder = isUserFinder(report, currentUserId);
        boolean isOwner = !isFinder;

        String otherParticipantId = currentUserId.equals(claim.getOwnerId()) ? claim.getFounderId() : claim.getOwnerId();

        // Notify both users
        notificationService.createNotification(
                otherParticipantId,
                "Handover Arranged",
                currentUser.getFullName() + " initiated handover for: " + report.getTitle() + ". Meet in person to exchange code.",
                currentUserId,
                report.getId()
        );

        // Broadcast status update via WebSocket
        broadcastHandoverUpdate(claim, "HANDOVER_INITIATED");

        // The raw code is visible ONLY to the Finder who possesses the item!
        String codeForResponse = isFinder ? rawCode : null;

        return HandoverStatusResponse.builder()
                .claimId(claim.getId())
                .reportId(claim.getReportId())
                .conversationId(claim.getConversationId())
                .status(claim.getStatus().name())
                .isFinder(isFinder)
                .isOwner(isOwner)
                .handoverCode(codeForResponse)
                .codeExpiresAt(expiresAt)
                .codeExpired(false)
                .attemptsLeft(MAX_HANDOVER_ATTEMPTS)
                .ownerConfirmed(false)
                .finderConfirmed(false)
                .completed(false)
                .build();
    }

    /**
     * Step 2: The Owner enters the verification code received physically from the Finder.
     */
    public HandoverStatusResponse verifyHandoverCode(String claimId, String inputCode) {
        User currentUser = authUtil.getCurrentUser();
        String currentUserId = currentUser.getId();

        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new IllegalArgumentException("Claim not found"));

        validateClaimParticipant(claim, currentUserId);

        Report report = reportRepository.findById(claim.getReportId())
                .orElseThrow(() -> new IllegalArgumentException("Report not found"));

        boolean isFinder = isUserFinder(report, currentUserId);
        if (isFinder) {
            throw new IllegalArgumentException("Only the item owner enters the verification code to confirm handover.");
        }

        if (claim.getStatus() != ClaimStatus.HANDOVER_PENDING) {
            throw new IllegalStateException("Handover is not currently pending verification.");
        }

        if (claim.getHandoverCodeExpiresAt() == null || new Date().after(claim.getHandoverCodeExpiresAt())) {
            throw new IllegalStateException("The handover verification code has expired. Please have the finder initiate a new code.");
        }

        if (claim.getHandoverAttempts() >= MAX_HANDOVER_ATTEMPTS) {
            throw new IllegalStateException("Maximum verification attempts exceeded. Please initiate a new handover code.");
        }

        if (inputCode == null || inputCode.trim().length() < 6) {
            throw new IllegalArgumentException("Please provide a valid 6-digit code.");
        }

        String inputHash = hashVerificationCode(inputCode.trim());

        // Constant-time hash verification
        boolean matches = MessageDigest.isEqual(
                claim.getHandoverCodeHash().getBytes(StandardCharsets.UTF_8),
                inputHash.getBytes(StandardCharsets.UTF_8)
        );

        if (!matches) {
            claim.setHandoverAttempts(claim.getHandoverAttempts() + 1);
            claimRepository.save(claim);
            int left = Math.max(0, MAX_HANDOVER_ATTEMPTS - claim.getHandoverAttempts());
            throw new IllegalArgumentException("Incorrect verification code. Attempts remaining: " + left);
        }

        // Code is valid! Mark owner confirmed
        claim.setOwnerConfirmed(true);
        claim.setHandoverAttempts(0);
        claim.setUpdatedAt(new Date());

        // Check if Finder has also confirmed
        if (claim.isFinderConfirmed()) {
            finalizeHandover(claim, report);
        } else {
            claimRepository.save(claim);
            // Notify Finder that code was successfully entered by Owner
            notificationService.createNotification(
                    claim.getFounderId(),
                    "Code Verified",
                    "Owner successfully entered the handover code! Please confirm physical handover to complete.",
                    currentUserId,
                    report.getId()
            );
        }

        broadcastHandoverUpdate(claim, "CODE_VERIFIED");

        return getHandoverStatus(claimId);
    }

    /**
     * Step 3: Independent Confirmation of physical handover by either participant.
     * Report becomes RETURNED ONLY when BOTH participants have confirmed!
     */
    public HandoverStatusResponse confirmPhysicalHandover(String claimId) {
        User currentUser = authUtil.getCurrentUser();
        String currentUserId = currentUser.getId();

        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new IllegalArgumentException("Claim not found"));

        validateClaimParticipant(claim, currentUserId);

        if (claim.getStatus() != ClaimStatus.HANDOVER_PENDING) {
            throw new IllegalStateException("Handover must be pending before confirming physical exchange.");
        }

        Report report = reportRepository.findById(claim.getReportId())
                .orElseThrow(() -> new IllegalArgumentException("Report not found"));

        boolean isFinder = isUserFinder(report, currentUserId);

        if (isFinder) {
            claim.setFinderConfirmed(true);
        } else {
            // Owner can confirm directly or after entering code
            claim.setOwnerConfirmed(true);
        }
        claim.setUpdatedAt(new Date());

        if (claim.isOwnerConfirmed() && claim.isFinderConfirmed()) {
            finalizeHandover(claim, report);
        } else {
            claimRepository.save(claim);
            String otherParticipantId = currentUserId.equals(claim.getOwnerId()) ? claim.getFounderId() : claim.getOwnerId();
            notificationService.createNotification(
                    otherParticipantId,
                    "Handover Awaiting Your Confirmation",
                    currentUser.getFullName() + " confirmed item handover. Please confirm to complete return.",
                    currentUserId,
                    report.getId()
            );
        }

        broadcastHandoverUpdate(claim, "HANDOVER_CONFIRMED");

        return getHandoverStatus(claimId);
    }

    /**
     * Cancel an active claim or handover. Restores report to OPEN.
     */
    public HandoverStatusResponse cancelHandover(String claimId) {
        User currentUser = authUtil.getCurrentUser();
        String currentUserId = currentUser.getId();

        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new IllegalArgumentException("Claim not found"));

        validateClaimParticipant(claim, currentUserId);

        Report report = reportRepository.findById(claim.getReportId())
                .orElseThrow(() -> new IllegalArgumentException("Report not found"));

        if (claim.getStatus() == ClaimStatus.HANDED_OVER) {
            throw new IllegalStateException("Cannot cancel an already completed handover");
        }

        claim.setStatus(ClaimStatus.CANCELLED);
        claim.setHandoverCodeHash(null);
        claim.setHandoverCodeExpiresAt(null);
        claim.setUpdatedAt(new Date());
        claimRepository.save(claim);

        report.setStatus(ReportStatus.OPEN);
        reportRepository.save(report);

        String otherParticipantId = currentUserId.equals(claim.getOwnerId()) ? claim.getFounderId() : claim.getOwnerId();
        notificationService.createNotification(
                otherParticipantId,
                "Handover Cancelled",
                currentUser.getFullName() + " cancelled the handover process.",
                currentUserId,
                report.getId()
        );

        broadcastHandoverUpdate(claim, "HANDOVER_CANCELLED");

        return getHandoverStatus(claimId);
    }

    private void finalizeHandover(Claim claim, Report report) {
        claim.setStatus(ClaimStatus.HANDED_OVER);
        claim.setHandoverCodeHash(null); // Purge code hash upon completion
        claim.setHandoverCodeExpiresAt(null);
        claim.setUpdatedAt(new Date());
        claimRepository.save(claim);

        report.setStatus(ReportStatus.RETURNED);
        reportRepository.save(report);

        // Notify both parties of successful resolution
        notificationService.createNotification(
                claim.getOwnerId(),
                "Item Successfully Returned!",
                "Handover confirmed! Your item has been marked as RETURNED. Thank you for using Find-It!",
                claim.getFounderId(),
                report.getId()
        );

        notificationService.createNotification(
                claim.getFounderId(),
                "Item Handover Completed!",
                "Handover confirmed! Great job returning the item to its owner.",
                claim.getOwnerId(),
                report.getId()
        );

        log.info("Handover successfully completed for reportId={} claimId={}", report.getId(), claim.getId());
    }

    private void broadcastHandoverUpdate(Claim claim, String eventType) {
        try {
            Map<String, Object> event = Map.of(
                    "type", eventType,
                    "claimId", claim.getId(),
                    "reportId", claim.getReportId(),
                    "status", claim.getStatus().name(),
                    "ownerConfirmed", claim.isOwnerConfirmed(),
                    "finderConfirmed", claim.isFinderConfirmed()
            );
            messagingTemplate.convertAndSendToUser(claim.getOwnerId(), "/queue/handover", event);
            messagingTemplate.convertAndSendToUser(claim.getFounderId(), "/queue/handover", event);
        } catch (Exception e) {
            log.warn("Failed to broadcast handover update: {}", e.getMessage());
        }
    }

    private void validateClaimParticipant(Claim claim, String userId) {
        if (!userId.equals(claim.getOwnerId()) && !userId.equals(claim.getFounderId())) {
            throw new AccessDeniedException("You are not an authorized participant in this claim.");
        }
    }

    // =========================================================================
    // LEGACY REST API BACKWARD COMPATIBILITY
    // =========================================================================

    public Claim createClaim(CreateClaimRequest request) {
        Report report = reportRepository.findById(request.getReportId())
                .orElseThrow(() -> new RuntimeException("Report not found"));

        String currentUserId = authUtil.getCurrentUser().getId();

        if (report.getReportedBy().equals(currentUserId)) {
            throw new RuntimeException("Cannot claim your own report");
        }

        if (report.getStatus() == ReportStatus.RETURNED) {
            throw new RuntimeException("Report already returned");
        }

        String secretCode = UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        Claim claim = Claim.builder()
                .reportId(request.getReportId())
                .ownerId(currentUserId)
                .founderId(report.getReportedBy())
                .claimantId(currentUserId)
                .proofText(request.getProofText())
                .proofImages(request.getProofImages())
                .secretCode(secretCode)
                .status(ClaimStatus.INITIATED)
                .createdAt(new Date())
                .updatedAt(new Date())
                .build();

        report.setStatus(ReportStatus.CLAIMED);
        reportRepository.save(report);

        return claimRepository.save(claim);
    }

    public List<Claim> getClaimsByReport(String reportId) {
        String currentUserId = authUtil.getCurrentUser().getId();
        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new IllegalArgumentException("Report not found"));
        List<Claim> claims = claimRepository.findByReportId(reportId);
        if (currentUserId.equals(report.getReportedBy())) return claims;
        return claims.stream().filter(claim -> currentUserId.equals(claim.getOwnerId())
                || currentUserId.equals(claim.getFounderId())).toList();
    }

    public List<Claim> getUserClaims() {
        String currentUserId = authUtil.getCurrentUser().getId();
        return claimRepository.findByOwnerIdOrFounderIdOrderByCreatedAtDesc(currentUserId, currentUserId);
    }

    @Deprecated
    public Claim approveClaim(String claimId) {
        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new RuntimeException("Claim not found"));
        claim.setStatus(ClaimStatus.APPROVED);
        return claimRepository.save(claim);
    }

    @Deprecated
    public Claim rejectClaim(String claimId) {
        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new RuntimeException("Claim not found"));
        claim.setStatus(ClaimStatus.REJECTED);
        Report report = reportRepository.findById(claim.getReportId())
                .orElseThrow(() -> new RuntimeException("Report not found"));
        report.setStatus(ReportStatus.OPEN);
        reportRepository.save(report);
        return claimRepository.save(claim);
    }

    public Claim handoverClaim(String claimId) {
        // Legacy clients must use the same participant checks and two-party confirmation.
        confirmPhysicalHandover(claimId);
        return claimRepository.findById(claimId)
                .orElseThrow(() -> new IllegalArgumentException("Claim not found"));
    }
}
