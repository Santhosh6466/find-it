package com.example.project.reports

val reportCategories = listOf(
    "Backpacks & Bags", "Electronics & Gadgets", "ID Cards & Wallets",
    "Keys & Keychains", "Bottles & Containers", "Clothing & Wearables",
    "Books & Stationery", "Other Items"
)

internal fun filterPublicReports(
    reports: List<Report>, type: String, category: String?, query: String
): List<Report> {
    val search = query.trim()
    return reports.filter { report ->
        val status = report.status ?: "OPEN"
        val visible = status.equals("OPEN", true) || status.equals("UNDER_REVIEW", true)
        val matchesType = type == "All" || report.type?.name.equals(type, true)
        val matchesCategory = category == null || report.category.equals(category, true)
        val matchesSearch = search.isEmpty() || listOf(
            report.title, report.description, report.category, report.location?.address
        ).any { it?.contains(search, ignoreCase = true) == true }
        visible && matchesType && matchesCategory && matchesSearch
    }
}
