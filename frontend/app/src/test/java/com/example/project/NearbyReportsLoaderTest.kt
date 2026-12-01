package com.example.project

import com.example.project.reports.NearbyReportResponse
import com.example.project.reports.loadNearbyReportPages
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class NearbyReportsLoaderTest {
    private fun report(id: Int, distance: Double?) = NearbyReportResponse(
        id.toString(), "Item $id", null, null, null, null, null, null,
        distance, null, null, null
    )

    @Test
    fun loadsBeyondFirstPageAndSortsAllMarkersByDistance() = runBlocking {
        val pages = mutableListOf<Int>()
        var reports = emptyList<NearbyReportResponse>()
        loadNearbyReportPages(fetchPage = { page, size ->
            pages.add(page)
            assertEquals(100, size)
            when (page) {
                0 -> (1..100).map { report(it, it.toDouble()) }
                1 -> listOf(report(101, 0.1), report(102, null))
                else -> error("Requested a page after the final page")
            }
        }, onReports = { reports = it })
        assertEquals(listOf(0, 1), pages)
        assertEquals(102, reports.size)
        assertEquals("101", reports.first().id)
        assertEquals("102", reports.last().id)
    }

    @Test
    fun exactFullPageFetchesFinalEmptyPageWithoutDuplicateItems() = runBlocking {
        var reports = emptyList<NearbyReportResponse>()
        val pages = mutableListOf<Int>()
        loadNearbyReportPages(fetchPage = { page, _ ->
            pages.add(page)
            if (page == 0) List(100) { report(1, 0.2) } else emptyList()
        }, onReports = { reports = it })
        assertEquals(listOf(0, 1), pages)
        assertEquals(1, reports.size)
    }

    @Test
    fun cancellationDoesNotPublishObsoleteResults() = runBlocking {
        var published = false
        try {
            loadNearbyReportPages(fetchPage = { _, _ ->
                throw CancellationException("Search filters changed")
            }, onReports = { published = true })
            fail("Cancellation should propagate")
        } catch (_: CancellationException) {
            assertFalse(published)
        }
    }
}
