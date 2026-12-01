package com.example.project.reports

/** Fetch every page so the list and map contain all results within the radius. */
internal suspend fun loadNearbyReportPages(
    fetchPage: suspend (page: Int, size: Int) -> List<NearbyReportResponse>,
    onReports: (List<NearbyReportResponse>) -> Unit
) {
    val pageSize = 100
    val results = mutableListOf<NearbyReportResponse>()
    var page = 0
    do {
        val batch = fetchPage(page, pageSize)
        results.addAll(batch)
        onReports(results.distinctBy { it.id }.sortedBy { it.distanceKm ?: Double.MAX_VALUE })
        page++
    } while (batch.size == pageSize)
}
