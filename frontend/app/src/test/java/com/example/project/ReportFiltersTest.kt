package com.example.project

import com.example.project.reports.*
import org.junit.Assert.*
import org.junit.Test

class ReportFiltersTest {
    private fun report(category: String, status: String = "OPEN", type: ReportType = ReportType.LOST) = Report(
        "1", "reporter", null, "Missing item", null, null, category, type, null,
        null, Location("Library"), false, status
    )

    @Test
    fun everyCreationCategoryCanBeFiltered() {
        reportCategories.forEach { category ->
            assertEquals(1, filterPublicReports(listOf(report(category)), "All", category, "").size)
        }
    }

    @Test
    fun categorySearchMatchesWithSurroundingSpaces() {
        val result = filterPublicReports(listOf(report("Electronics & Gadgets")), "All", null, " gadgets ")
        assertEquals(1, result.size)
    }

    @Test
    fun combinedFiltersExcludeReturnedItemsAndOtherTypes() {
        val reports = listOf(
            report("Keys & Keychains", type = ReportType.FOUND),
            report("Keys & Keychains", status = "RETURNED"),
            report("Keys & Keychains"),
            report("Books & Stationery")
        )
        assertEquals(1, filterPublicReports(reports, "Lost", "Keys & Keychains", "library").size)
    }
}
