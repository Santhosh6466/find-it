package com.lostfound.backend.config;

import com.lostfound.backend.model.Location;
import com.lostfound.backend.model.Report;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.GeoSpatialIndexType;
import org.springframework.data.mongodb.core.index.GeospatialIndex;
import org.springframework.data.mongodb.core.index.IndexInfo;
import org.springframework.data.mongodb.core.index.IndexOperations;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;

import java.util.List;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class MongoGeoIndexConfig implements ApplicationRunner {

    private final MongoTemplate mongoTemplate;

    @Override
    public void run(ApplicationArguments args) {
        ensureGeospatialIndex();
        backfillExistingReports();
    }

    /**
     * Safely ensures a 2dsphere index on location.geoPoint in the reports collection.
     */
    public void ensureGeospatialIndex() {
        try {
            IndexOperations indexOps = mongoTemplate.indexOps("reports");
            List<IndexInfo> existingIndexes = indexOps.getIndexInfo();
            boolean indexExists = existingIndexes.stream()
                    .anyMatch(info -> info.getIndexFields().stream()
                            .anyMatch(f -> "location.geoPoint".equals(f.getKey())));

            if (!indexExists) {
                log.info("Creating 2dsphere index on 'location.geoPoint' in 'reports' collection...");
                indexOps.ensureIndex(
                        new GeospatialIndex("location.geoPoint")
                                .typed(GeoSpatialIndexType.GEO_2DSPHERE)
                                .named("location_geoPoint_2dsphere")
                );
                log.info("2dsphere index created successfully on reports collection.");
            } else {
                log.info("2dsphere index on 'location.geoPoint' already exists.");
            }
        } catch (Exception e) {
            log.error("Failed to ensure 2dsphere index on reports collection: {}", e.getMessage(), e);
        }
    }

    /**
     * Backfill utility to populate GeoJSON Point for existing documents having latitude & longitude.
     */
    public int backfillExistingReports() {
        try {
            Query query = new Query(
                    Criteria.where("location.latitude").ne(null)
                            .and("location.longitude").ne(null)
                            .and("location.geoPoint").is(null)
            );

            List<Report> reportsToBackfill = mongoTemplate.find(query, Report.class, "reports");
            int backfilledCount = 0;

            for (Report report : reportsToBackfill) {
                Location loc = report.getLocation();
                if (loc != null && Location.isValidCoordinate(loc.getLatitude(), loc.getLongitude())) {
                    loc.syncGeoPoint();
                    mongoTemplate.save(report, "reports");
                    backfilledCount++;
                }
            }

            if (backfilledCount > 0) {
                log.info("Successfully backfilled {} reports with GeoJSON coordinates.", backfilledCount);
            }
            return backfilledCount;
        } catch (Exception e) {
            log.error("Failed to backfill GeoJSON coordinates: {}", e.getMessage(), e);
            return 0;
        }
    }
}

