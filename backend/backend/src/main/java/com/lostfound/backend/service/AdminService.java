package com.lostfound.backend.service;

import com.lostfound.backend.model.Claim;
import com.lostfound.backend.model.Report;
import com.lostfound.backend.model.enums.ClaimStatus;
import com.lostfound.backend.model.enums.ReportStatus;
import com.lostfound.backend.repository.ClaimRepository;
import com.lostfound.backend.repository.ReportRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor

public class AdminService {

    private final NotificationService
            notificationService;

    private final ClaimRepository
            claimRepository;

    private final ReportRepository
            reportRepository;

    public List<Claim> getPendingClaims() {

        return claimRepository.findAll()
                .stream()
                .filter(claim ->
                        claim.getStatus()
                                == ClaimStatus.PENDING)
                .toList();
    }

    public Claim approveClaim(String claimId) {

        Claim claim =
                claimRepository.findById(claimId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Claim not found"
                                ));

        claim.setStatus(
                ClaimStatus.APPROVED
        );

        Report report =
                reportRepository.findById(
                        claim.getReportId()
                ).orElseThrow(() ->
                        new RuntimeException(
                                "Report not found"
                        ));

        report.setStatus(
                ReportStatus.CLAIMED
        );

        reportRepository.save(report);

        // Notification for claimer
        notificationService.createNotification(

                claim.getOwnerId(),

                "Match Approved",

                "Your claim was approved",

                claim.getFounderId(),

                claim.getReportId()
        );

        // Notification for report uploader
        notificationService.createNotification(

                claim.getFounderId(),

                "Match Approved",

                "A user matched your report",

                claim.getOwnerId(),

                claim.getReportId()
        );

        return claimRepository.save(claim);
    }

    public Claim rejectClaim(String claimId) {

        Claim claim =
                claimRepository.findById(claimId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Claim not found"
                                ));

        claim.setStatus(
                ClaimStatus.REJECTED
        );

        Report report =
                reportRepository.findById(
                        claim.getReportId()
                ).orElseThrow(() ->
                        new RuntimeException(
                                "Report not found"
                        ));

        report.setStatus(
                ReportStatus.OPEN
        );

        reportRepository.save(report);

        // Notification for claimer
        notificationService.createNotification(

                claim.getOwnerId(),

                "Claim Rejected",

                "Your claim was rejected",

                claim.getFounderId(),

                claim.getReportId()
        );

        // Notification for report uploader
        notificationService.createNotification(

                claim.getFounderId(),

                "Claim Rejected",

                "Claim verification failed",

                claim.getOwnerId(),

                claim.getReportId()
        );

        return claimRepository.save(claim);
    }
}