package com.lostfound.backend.service;

import com.lostfound.backend.dto.CreateReportRequest;
import com.lostfound.backend.dto.NearbyReportResponse;
import com.lostfound.backend.model.Location;
import com.lostfound.backend.model.Report;
import com.lostfound.backend.model.enums.ReportStatus;
import com.lostfound.backend.model.enums.ReportType;
import com.lostfound.backend.repository.ReportRepository;
import com.lostfound.backend.utils.AuthUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.GeoResult;
import org.springframework.data.geo.GeoResults;
import org.springframework.data.geo.Metrics;
import org.springframework.data.geo.Point;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.NearQuery;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReportService {

    private final AuthUtil authUtil;
    private final ReportRepository reportRepository;
    private final MongoTemplate mongoTemplate;

    private static final Set<Double> SUPPORTED_RADII = Set.of(1.0, 2.0, 3.0, 4.0, 5.0, 10.0);

    public Report createReport(CreateReportRequest request) {
        Location loc = request.getLocation();
        if (loc != null) {
            Double lat = loc.getLatitude();
            Double lng = loc.getLongitude();

            // Validate coordinates if any coordinate value is provided
            if (lat != null || lng != null) {
                if (lat == null || lng == null) {
                    throw new IllegalArgumentException("Both latitude and longitude must be provided when specifying coordinates.");
                }
                if (lat < -90.0 || lat > 90.0) {
                    throw new IllegalArgumentException("Invalid latitude: " + lat + ". Must be between -90.0 and 90.0.");
                }
                if (lng < -180.0 || lng > 180.0) {
                    throw new IllegalArgumentException("Invalid longitude: " + lng + ". Must be between -180.0 and 180.0.");
                }
                loc.syncGeoPoint();
            }
        }

        Report report = Report.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .privateDescription(request.getPrivateDescription())
                .category(request.getCategory())
                .type(request.getType())
                .status(ReportStatus.OPEN)
                .imageUrls(request.getImageUrls())
                .reportDate(request.getReportDate() != null ? request.getReportDate() : new Date())
                .location(loc)
                .hideContact(request.getHideContact())
                .reportedBy(authUtil.getCurrentUser().getId())
                .createdAt(new Date())
                .build();

        return reportRepository.save(report);
    }

    public List<NearbyReportResponse> findNearbyReports(
            Double latitude,
            Double longitude,
            Double radiusKm,
            String type,
            int page,
            int size
    ) {
        // 1. Validate latitude
        if (latitude == null || latitude < -90.0 || latitude > 90.0) {
            throw new IllegalArgumentException("Invalid latitude: " + latitude + ". Must be between -90.0 and 90.0.");
        }

        // 2. Validate longitude
        if (longitude == null || longitude < -180.0 || longitude > 180.0) {
            throw new IllegalArgumentException("Invalid longitude: " + longitude + ". Must be between -180.0 and 180.0.");
        }

        // 3. Validate radiusKm (default 5.0; supported values: 1, 2, 3, 4, 5, 10 km)
        double radius = (radiusKm == null) ? 5.0 : radiusKm;
        boolean isSupported = SUPPORTED_RADII.stream()
                .anyMatch(r -> Math.abs(r - radius) < 0.0001);
        if (!isSupported) {
            throw new IllegalArgumentException("Unsupported radius: " + radiusKm + " km. Supported values are: 1, 2, 3, 4, 5, 10 km.");
        }

        // 4. Validate and parse type (optional: LOST, FOUND, ALL)
        ReportType reportType = null;
        if (type != null && !type.trim().isEmpty() && !type.equalsIgnoreCase("ALL")) {
            try {
                reportType = ReportType.valueOf(type.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Unsupported report type: '" + type + "'. Supported values are: LOST, FOUND, ALL.");
            }
        }

        // 5. Build query criteria: exclude FAKE and RETURNED reports
        Criteria criteria = Criteria.where("status").nin(ReportStatus.FAKE, ReportStatus.RETURNED);
        if (reportType != null) {
            criteria.and("type").is(reportType);
        }

        // 6. Construct NearQuery
        // GeoJSON Point: (longitude, latitude)
        Point searchPoint = new Point(longitude, latitude);
        NearQuery nearQuery = NearQuery.near(searchPoint, Metrics.KILOMETERS)
                .maxDistance(new Distance(radius, Metrics.KILOMETERS))
                .spherical(true)
                .query(new Query(criteria));

        int pageSize = (size > 0 && size <= 100) ? size : 50;
        int pageNumber = Math.max(page, 0);
        nearQuery.skip((long) pageNumber * pageSize).limit(pageSize);

        // 7. Execute geospatial query
        GeoResults<Report> geoResults = mongoTemplate.geoNear(nearQuery, Report.class, "reports", Report.class);

        List<NearbyReportResponse> responses = new ArrayList<>();
        if (geoResults != null && geoResults.getContent() != null) {
            for (GeoResult<Report> result : geoResults.getContent()) {
                Report rep = result.getContent();
                double rawDistance = result.getDistance().getValue();
                double roundedDistance = Math.round(rawDistance * 100.0) / 100.0;

                Date reportedAt = (rep.getReportDate() != null) ? rep.getReportDate() : rep.getCreatedAt();

                NearbyReportResponse response = NearbyReportResponse.builder()
                        .id(rep.getId())
                        .title(rep.getTitle())
                        .description(rep.getDescription())
                        // Omit privateDescription for user privacy!
                        .category(rep.getCategory())
                        .type(rep.getType())
                        .status(rep.getStatus())
                        .imageUrls(rep.getImageUrls())
                        .location(rep.getLocation())
                        .distanceKm(roundedDistance)
                        .reportedAt(reportedAt)
                        .reportDate(rep.getReportDate())
                        .createdAt(rep.getCreatedAt())
                        .build();

                responses.add(response);
            }
        }

        return responses;
    }

    public List<Report> getAllReports() {
        String currentUserId = null;
        try {
            currentUserId = authUtil.getCurrentUser().getId();
        } catch (Exception ignored) {}

        List<Report> reports = reportRepository.findAll();
        for (Report r : reports) {
            if (currentUserId == null || !currentUserId.equals(r.getReportedBy())) {
                r.setPrivateDescription(null);
            }
        }
        return reports;
    }

    public List<Report> getReportsByType(ReportType type) {
        String currentUserId = null;
        try {
            currentUserId = authUtil.getCurrentUser().getId();
        } catch (Exception ignored) {}

        List<Report> reports = reportRepository.findByType(type);
        for (Report r : reports) {
            if (currentUserId == null || !currentUserId.equals(r.getReportedBy())) {
                r.setPrivateDescription(null);
            }
        }
        return reports;
    }

    public Report getReportById(String id) {
        Report report = reportRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Report not found"));

        String currentUserId = null;
        try {
            currentUserId = authUtil.getCurrentUser().getId();
        } catch (Exception ignored) {}

        if (currentUserId == null || !currentUserId.equals(report.getReportedBy())) {
            report.setPrivateDescription(null);
        }
        return report;
    }
}
