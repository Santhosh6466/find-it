package com.lostfound.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lostfound.backend.config.MongoGeoIndexConfig;
import com.lostfound.backend.dto.CreateReportRequest;
import com.lostfound.backend.dto.NearbyReportResponse;
import com.lostfound.backend.model.Location;
import com.lostfound.backend.model.Report;
import com.lostfound.backend.model.User;
import com.lostfound.backend.model.enums.ReportStatus;
import com.lostfound.backend.model.enums.ReportType;
import com.lostfound.backend.repository.ReportRepository;
import com.lostfound.backend.repository.UserRepository;
import com.lostfound.backend.service.ReportService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Date;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ReportNearbyIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private ReportRepository reportRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ReportService reportService;

    @Autowired
    private MongoGeoIndexConfig mongoGeoIndexConfig;

    @Autowired
    private ObjectMapper objectMapper;

    private static final String TEST_USER_EMAIL = "testuser@example.com";
    private User testUser;

    @BeforeEach
    void setUp() {
        reportRepository.deleteAll();
        userRepository.deleteAll();

        testUser = User.builder()
                .fullName("Test User")
                .email(TEST_USER_EMAIL)
                .password("password123")
                .role("USER")
                .build();
        testUser = userRepository.save(testUser);

        mongoGeoIndexConfig.ensureGeospatialIndex();
    }

    @Test
    @DisplayName("1. Report creation with valid coordinates creates GeoJSON point")
    @WithMockUser(username = TEST_USER_EMAIL)
    void testCreateReportWithValidCoordinates() {
        CreateReportRequest request = new CreateReportRequest();
        request.setTitle("Blue Water Bottle");
        request.setDescription("Found near Block 34 cafeteria");
        request.setPrivateDescription("Milton brand, silver sticker at base");
        request.setCategory("Bottles & Containers");
        request.setType(ReportType.FOUND);
        request.setLocation(new Location("Block 34 Cafeteria", 31.253, 75.702));

        Report created = reportService.createReport(request);

        assertNotNull(created.getId());
        assertEquals("Blue Water Bottle", created.getTitle());
        assertNotNull(created.getLocation());
        assertEquals(31.253, created.getLocation().getLatitude());
        assertEquals(75.702, created.getLocation().getLongitude());
        assertNotNull(created.getLocation().getGeoPoint(), "GeoJSON Point must be generated");
        // Verify coordinates order: [longitude, latitude]
        assertEquals(75.702, created.getLocation().getGeoPoint().getX(), "X coordinate must be longitude");
        assertEquals(31.253, created.getLocation().getGeoPoint().getY(), "Y coordinate must be latitude");
    }

    @Test
    @DisplayName("2. Report creation with invalid latitude rejects request")
    @WithMockUser(username = TEST_USER_EMAIL)
    void testCreateReportWithInvalidLatitude() {
        CreateReportRequest request = new CreateReportRequest();
        request.setTitle("Invalid Lat Report");
        request.setDescription("Test");
        request.setCategory("Electronics");
        request.setType(ReportType.LOST);
        request.setLocation(new Location("Somewhere", 95.0, 75.70));

        assertThrows(IllegalArgumentException.class, () -> reportService.createReport(request));
    }

    @Test
    @DisplayName("3. Report creation with invalid longitude rejects request")
    @WithMockUser(username = TEST_USER_EMAIL)
    void testCreateReportWithInvalidLongitude() {
        CreateReportRequest request = new CreateReportRequest();
        request.setTitle("Invalid Lng Report");
        request.setDescription("Test");
        request.setCategory("Electronics");
        request.setType(ReportType.LOST);
        request.setLocation(new Location("Somewhere", 31.25, 185.0));

        assertThrows(IllegalArgumentException.class, () -> reportService.createReport(request));
    }

    @Test
    @DisplayName("4. Nearby search within 1 km returns closest items only")
    void testNearbySearchWithin1Km() throws Exception {
        // Base: 31.2500, 75.7000
        // Item A: ~0.4 km away (31.2530, 75.7020)
        Report itemA = Report.builder()
                .title("Keys at Block 34")
                .description("Silver keychain")
                .privateDescription("3 Godrej keys")
                .category("Keys")
                .type(ReportType.FOUND)
                .status(ReportStatus.OPEN)
                .location(new Location("Block 34", 31.2530, 75.7020))
                .createdAt(new Date())
                .build();
        reportRepository.save(itemA);

        // Item B: ~1.8 km away (31.2650, 75.7050)
        Report itemB = Report.builder()
                .title("Bag at Main Gate")
                .description("Black bag")
                .category("Bags")
                .type(ReportType.LOST)
                .status(ReportStatus.OPEN)
                .location(new Location("Main Gate", 31.2650, 75.7050))
                .createdAt(new Date())
                .build();
        reportRepository.save(itemB);

        mockMvc.perform(get("/reports/nearby")
                        .param("latitude", "31.2500")
                        .param("longitude", "75.7000")
                        .param("radiusKm", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title", is("Keys at Block 34")))
                .andExpect(jsonPath("$[0].distanceKm", lessThan(1.0)))
                .andExpect(jsonPath("$[0].privateDescription").doesNotExist());
    }

    @Test
    @DisplayName("5. Nearby search within 2 km includes both 1km and 2km items sorted by distance")
    void testNearbySearchWithin2Km() throws Exception {
        Report item1 = Report.builder()
                .title("Item at 0.5 km")
                .description("Near cafe")
                .category("Misc")
                .type(ReportType.LOST)
                .status(ReportStatus.OPEN)
                .location(new Location("Cafe", 31.2535, 75.7025))
                .createdAt(new Date())
                .build();
        Report item2 = Report.builder()
                .title("Item at 1.8 km")
                .description("Near sports stadium")
                .category("Misc")
                .type(ReportType.FOUND)
                .status(ReportStatus.OPEN)
                .location(new Location("Stadium", 31.2650, 75.7050))
                .createdAt(new Date())
                .build();
        reportRepository.saveAll(List.of(item2, item1));

        mockMvc.perform(get("/reports/nearby")
                        .param("latitude", "31.2500")
                        .param("longitude", "75.7000")
                        .param("radiusKm", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].title", is("Item at 0.5 km")))
                .andExpect(jsonPath("$[1].title", is("Item at 1.8 km")));
    }

    @Test
    @DisplayName("6. Nearby search within 5 km includes items up to 5 km")
    void testNearbySearchWithin5Km() throws Exception {
        Report itemNear = Report.builder()
                .title("Near item")
                .category("Misc")
                .type(ReportType.LOST)
                .status(ReportStatus.OPEN)
                .location(new Location("Hostel", 31.251, 75.701))
                .createdAt(new Date())
                .build();
        Report item4km = Report.builder()
                .title("Item at 4 km")
                .category("Misc")
                .type(ReportType.FOUND)
                .status(ReportStatus.OPEN)
                .location(new Location("Outer Market", 31.285, 75.715))
                .createdAt(new Date())
                .build();
        Report item8km = Report.builder()
                .title("Item at 8 km")
                .category("Misc")
                .type(ReportType.FOUND)
                .status(ReportStatus.OPEN)
                .location(new Location("Railway Station", 31.320, 75.720))
                .createdAt(new Date())
                .build();
        reportRepository.saveAll(List.of(itemNear, item4km, item8km));

        mockMvc.perform(get("/reports/nearby")
                        .param("latitude", "31.2500")
                        .param("longitude", "75.7000")
                        .param("radiusKm", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].title", is("Near item")))
                .andExpect(jsonPath("$[1].title", is("Item at 4 km")));
    }

    @Test
    @DisplayName("7. Nearby search within 10 km includes 8km item")
    void testNearbySearchWithin10Km() throws Exception {
        Report item8km = Report.builder()
                .title("Item at 8 km")
                .category("Misc")
                .type(ReportType.FOUND)
                .status(ReportStatus.OPEN)
                .location(new Location("Railway Station", 31.320, 75.720))
                .createdAt(new Date())
                .build();
        reportRepository.save(item8km);

        mockMvc.perform(get("/reports/nearby")
                        .param("latitude", "31.2500")
                        .param("longitude", "75.7000")
                        .param("radiusKm", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title", is("Item at 8 km")));
    }

    @Test
    @DisplayName("8. Filtering by LOST returns only lost items")
    void testFilterByLost() throws Exception {
        Report lostItem = Report.builder()
                .title("Lost Umbrella")
                .type(ReportType.LOST)
                .status(ReportStatus.OPEN)
                .location(new Location("Library", 31.251, 75.701))
                .createdAt(new Date())
                .build();
        Report foundItem = Report.builder()
                .title("Found Umbrella")
                .type(ReportType.FOUND)
                .status(ReportStatus.OPEN)
                .location(new Location("Library", 31.252, 75.702))
                .createdAt(new Date())
                .build();
        reportRepository.saveAll(List.of(lostItem, foundItem));

        mockMvc.perform(get("/reports/nearby")
                        .param("latitude", "31.2500")
                        .param("longitude", "75.7000")
                        .param("radiusKm", "5")
                        .param("type", "LOST"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title", is("Lost Umbrella")))
                .andExpect(jsonPath("$[0].type", is("LOST")));
    }

    @Test
    @DisplayName("9. Filtering by FOUND returns only found items")
    void testFilterByFound() throws Exception {
        Report lostItem = Report.builder()
                .title("Lost Umbrella")
                .type(ReportType.LOST)
                .status(ReportStatus.OPEN)
                .location(new Location("Library", 31.251, 75.701))
                .createdAt(new Date())
                .build();
        Report foundItem = Report.builder()
                .title("Found Umbrella")
                .type(ReportType.FOUND)
                .status(ReportStatus.OPEN)
                .location(new Location("Library", 31.252, 75.702))
                .createdAt(new Date())
                .build();
        reportRepository.saveAll(List.of(lostItem, foundItem));

        mockMvc.perform(get("/reports/nearby")
                        .param("latitude", "31.2500")
                        .param("longitude", "75.7000")
                        .param("radiusKm", "5")
                        .param("type", "FOUND"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title", is("Found Umbrella")))
                .andExpect(jsonPath("$[0].type", is("FOUND")));
    }

    @Test
    @DisplayName("10. No results when no items are within radius")
    void testNoResultsWithinRadius() throws Exception {
        Report farItem = Report.builder()
                .title("Distant Item")
                .type(ReportType.FOUND)
                .status(ReportStatus.OPEN)
                .location(new Location("Far away", 31.45, 75.85))
                .createdAt(new Date())
                .build();
        reportRepository.save(farItem);

        mockMvc.perform(get("/reports/nearby")
                        .param("latitude", "31.2500")
                        .param("longitude", "75.7000")
                        .param("radiusKm", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("11. Reports without coordinates are handled safely and excluded from nearby search")
    void testReportsWithoutCoordinatesHandledSafely() throws Exception {
        Report noCoords = Report.builder()
                .title("Item without GPS")
                .description("No coordinates attached")
                .type(ReportType.LOST)
                .status(ReportStatus.OPEN)
                .location(new Location("Somewhere in Delhi"))
                .createdAt(new Date())
                .build();
        reportRepository.save(noCoords);

        mockMvc.perform(get("/reports/nearby")
                        .param("latitude", "31.2500")
                        .param("longitude", "75.7000")
                        .param("radiusKm", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("12. Excludes FAKE and RETURNED reports from nearby results")
    void testExcludesInappropriateStatuses() throws Exception {
        Report openReport = Report.builder()
                .title("Active Lost Watch")
                .type(ReportType.LOST)
                .status(ReportStatus.OPEN)
                .location(new Location("Admin block", 31.251, 75.701))
                .createdAt(new Date())
                .build();
        Report fakeReport = Report.builder()
                .title("Fake Report Watch")
                .type(ReportType.LOST)
                .status(ReportStatus.FAKE)
                .location(new Location("Admin block", 31.251, 75.701))
                .createdAt(new Date())
                .build();
        Report returnedReport = Report.builder()
                .title("Returned Watch")
                .type(ReportType.LOST)
                .status(ReportStatus.RETURNED)
                .location(new Location("Admin block", 31.251, 75.701))
                .createdAt(new Date())
                .build();
        reportRepository.saveAll(List.of(openReport, fakeReport, returnedReport));

        mockMvc.perform(get("/reports/nearby")
                        .param("latitude", "31.2500")
                        .param("longitude", "75.7000")
                        .param("radiusKm", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title", is("Active Lost Watch")));
    }

    @Test
    @DisplayName("13. Rejects unsupported radius values with HTTP 400")
    void testRejectsUnsupportedRadius() throws Exception {
        mockMvc.perform(get("/reports/nearby")
                        .param("latitude", "31.2500")
                        .param("longitude", "75.7000")
                        .param("radiusKm", "7"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("Unsupported radius")));
    }

    @Test
    @DisplayName("14. Rejects invalid coordinates with HTTP 400")
    void testRejectsInvalidCoordinates() throws Exception {
        mockMvc.perform(get("/reports/nearby")
                        .param("latitude", "100.0")
                        .param("longitude", "75.7000")
                        .param("radiusKm", "5"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("Invalid latitude")));

        mockMvc.perform(get("/reports/nearby")
                        .param("latitude", "31.2500")
                        .param("longitude", "200.0")
                        .param("radiusKm", "5"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("Invalid longitude")));
    }

    @Test
    @DisplayName("15. Backfill utility migrates existing documents having lat/lng but null geoPoint")
    void testBackfillUtility() {
        Report legacy = Report.builder()
                .title("Legacy Report")
                .type(ReportType.LOST)
                .status(ReportStatus.OPEN)
                .location(Location.builder().address("Old Building").latitude(31.255).longitude(75.705).build())
                .createdAt(new Date())
                .build();
        // Save directly to MongoDB bypassing sync
        legacy = mongoTemplate.save(legacy, "reports");
        assertNull(legacy.getLocation().getGeoPoint());

        int count = mongoGeoIndexConfig.backfillExistingReports();
        assertTrue(count >= 1);

        Report refreshed = reportRepository.findById(legacy.getId()).orElseThrow();
        assertNotNull(refreshed.getLocation().getGeoPoint(), "GeoPoint must be backfilled");
        assertEquals(75.705, refreshed.getLocation().getGeoPoint().getX());
        assertEquals(31.255, refreshed.getLocation().getGeoPoint().getY());
    }

    @Test
    @DisplayName("16. Existing GET /reports and GET /reports/{id} APIs continue working")
    @WithMockUser(username = TEST_USER_EMAIL)
    void testExistingApisCompatibility() throws Exception {
        Report r = Report.builder()
                .title("Standard Report")
                .description("Standard description")
                .category("Electronics")
                .type(ReportType.LOST)
                .status(ReportStatus.OPEN)
                .location(new Location("Campus", 31.25, 75.70))
                .createdAt(new Date())
                .build();
        r = reportRepository.save(r);

        mockMvc.perform(get("/reports"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));

        mockMvc.perform(get("/reports/" + r.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title", is("Standard Report")));
    }
}
