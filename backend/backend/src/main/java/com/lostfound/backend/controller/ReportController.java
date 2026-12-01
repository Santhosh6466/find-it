package com.lostfound.backend.controller;

import com.lostfound.backend.dto.CreateReportRequest;
import com.lostfound.backend.dto.NearbyReportResponse;
import com.lostfound.backend.model.Report;
import com.lostfound.backend.model.enums.ReportType;
import com.lostfound.backend.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @PostMapping
    public ResponseEntity<Report> createReport(
            @RequestBody CreateReportRequest request
    ) {
        return ResponseEntity.ok(reportService.createReport(request));
    }

    @GetMapping("/nearby")
    public ResponseEntity<List<NearbyReportResponse>> getNearbyReports(
            @RequestParam Double latitude,
            @RequestParam Double longitude,
            @RequestParam(required = false, defaultValue = "5.0") Double radiusKm,
            @RequestParam(required = false) String type,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "50") int size
    ) {
        List<NearbyReportResponse> nearbyReports = reportService.findNearbyReports(
                latitude, longitude, radiusKm, type, page, size
        );
        return ResponseEntity.ok(nearbyReports);
    }

    @GetMapping
    public List<Report> getAllReports(
            @RequestParam(required = false)
            ReportType type
    ) {
        if (type != null) {
            return reportService.getReportsByType(type);
        }
        return reportService.getAllReports();
    }

    @GetMapping("/{id}")
    public Report getReportById(
            @PathVariable String id
    ) {
        return reportService.getReportById(id);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleIllegalArgumentException(IllegalArgumentException ex) {
        Map<String, String> error = new HashMap<>();
        error.put("error", ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }
}
