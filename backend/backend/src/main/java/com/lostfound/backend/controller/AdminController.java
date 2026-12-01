package com.lostfound.backend.controller;

import com.lostfound.backend.model.Claim;
import com.lostfound.backend.service.AdminService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Legacy Admin Claim Controller.
 * In Find-It V2 Peer-to-Peer mode, mandatory admin approval has been removed in favor
 * of direct user-to-user verification and mutual handover confirmation.
 */
@Slf4j
@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @Deprecated
    @GetMapping("/claims")
    public ResponseEntity<List<Claim>> getPendingClaims() {
        return ResponseEntity.ok(adminService.getPendingClaims());
    }

    @Deprecated
    @PutMapping("/claims/{id}/approve")
    public ResponseEntity<Claim> approveClaim(@PathVariable String id) {
        log.warn("Legacy admin approve called for claimId={}. P2P handovers do not require admin approval.", id);
        return ResponseEntity.ok(adminService.approveClaim(id));
    }

    @Deprecated
    @PutMapping("/claims/{id}/reject")
    public ResponseEntity<Claim> rejectClaim(@PathVariable String id) {
        log.warn("Legacy admin reject called for claimId={}.", id);
        return ResponseEntity.ok(adminService.rejectClaim(id));
    }
}
