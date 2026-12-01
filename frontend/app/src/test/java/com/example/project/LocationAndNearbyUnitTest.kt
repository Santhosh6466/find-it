package com.example.project

import com.example.project.reports.Location
import com.example.project.reports.NearbyReportResponse
import com.example.project.reports.ReportType
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.junit.Assert.*
import org.junit.Test

class LocationAndNearbyUnitTest {

    private val gson = Gson()

    @Test
    fun testNearbyReportResponseDeserialization() {
        val json = """
            [
              {
                "id": "rep001",
                "title": "Black Backpack",
                "description": "Found near CSE Block",
                "category": "Bags",
                "type": "LOST",
                "status": "OPEN",
                "imageUrls": ["https://example.com/bag.jpg"],
                "location": {
                  "address": "CSE Block",
                  "latitude": 31.25,
                  "longitude": 75.70
                },
                "distanceKm": 0.8,
                "reportedAt": "2026-11-06T10:30:00"
              }
            ]
        """.trimIndent()

        val listType = object : TypeToken<List<NearbyReportResponse>>() {}.type
        val reports: List<NearbyReportResponse> = gson.fromJson(json, listType)

        assertEquals(1, reports.size)
        val report = reports[0]
        assertEquals("rep001", report.id)
        assertEquals("Black Backpack", report.title)
        assertEquals(ReportType.LOST, report.type)
        assertEquals(0.8, report.distanceKm ?: 0.0, 0.001)
        assertEquals(31.25, report.location?.latitude ?: 0.0, 0.001)
        assertEquals(75.70, report.location?.longitude ?: 0.0, 0.001)
        assertEquals("CSE Block", report.location?.address)
    }

    @Test
    fun testNearbyItemsSortingByDistance() {
        val rep1 = NearbyReportResponse(
            id = "1",
            title = "Far Item",
            description = null,
            category = "Electronics",
            type = ReportType.LOST,
            status = "OPEN",
            imageUrls = null,
            location = Location("Gate 1", 31.26, 75.72),
            distanceKm = 2.4,
            reportedAt = null,
            reportDate = null,
            createdAt = null
        )
        val rep2 = NearbyReportResponse(
            id = "2",
            title = "Closest Item",
            description = null,
            category = "Keys",
            type = ReportType.FOUND,
            status = "OPEN",
            imageUrls = null,
            location = Location("Block 34", 31.251, 75.701),
            distanceKm = 0.3,
            reportedAt = null,
            reportDate = null,
            createdAt = null
        )
        val rep3 = NearbyReportResponse(
            id = "3",
            title = "Medium Distance Item",
            description = null,
            category = "Books",
            type = ReportType.LOST,
            status = "OPEN",
            imageUrls = null,
            location = Location("Library", 31.254, 75.705),
            distanceKm = 1.1,
            reportedAt = null,
            reportDate = null,
            createdAt = null
        )

        val unSorted = listOf(rep1, rep2, rep3)
        val sorted = unSorted.sortedBy { it.distanceKm ?: Double.MAX_VALUE }

        assertEquals("Closest Item", sorted[0].title)
        assertEquals("Medium Distance Item", sorted[1].title)
        assertEquals("Far Item", sorted[2].title)
    }

    @Test
    fun testFilterLostAndFound() {
        val list = listOf(
            NearbyReportResponse("1", "Bottle", null, "Misc", ReportType.LOST, "OPEN", null, null, 0.5, null, null, null),
            NearbyReportResponse("2", "Watch", null, "Electronics", ReportType.FOUND, "OPEN", null, null, 0.7, null, null, null),
            NearbyReportResponse("3", "Umbrella", null, "Misc", ReportType.LOST, "OPEN", null, null, 1.2, null, null, null)
        )

        val lostOnly = list.filter { it.type == ReportType.LOST }
        val foundOnly = list.filter { it.type == ReportType.FOUND }

        assertEquals(2, lostOnly.size)
        assertEquals(1, foundOnly.size)
        assertEquals("Watch", foundOnly[0].title)
    }

    @Test
    fun testSupportedRadiusValues() {
        val supportedRadii = listOf(1.0, 2.0, 3.0, 4.0, 5.0, 10.0)
        assertTrue(supportedRadii.contains(1.0))
        assertTrue(supportedRadii.contains(5.0))
        assertTrue(supportedRadii.contains(10.0))
        assertFalse(supportedRadii.contains(7.0))
        assertFalse(supportedRadii.contains(0.5))
    }

    @Test
    fun testReportWithoutCoordinatesHandledSafely() {
        val json = """
            {
              "id": "rep999",
              "title": "Item with no GPS",
              "type": "LOST",
              "location": {
                "address": "Boys Hostel 3"
              }
            }
        """.trimIndent()

        val report: NearbyReportResponse = gson.fromJson(json, NearbyReportResponse::class.java)
        assertEquals("rep999", report.id)
        assertNull(report.location?.latitude)
        assertNull(report.location?.longitude)
        assertEquals("Boys Hostel 3", report.location?.address)
    }
}

