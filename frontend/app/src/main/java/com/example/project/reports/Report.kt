package com.example.project.reports

import com.google.gson.annotations.SerializedName

enum class ReportType { LOST, FOUND }

data class Location(
    val address: String? = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
)

data class Report(
    val id: String?,
    @SerializedName("reportedBy")
    val reportedBy: String?,
    @SerializedName("claimedBy")
    val claimedBy: String?,
    val title: String?,
    val description: String?,
    val privateDescription: String?,
    val category: String?,
    val type: ReportType?,
    val imageUrls: List<String>?,
    val reportDate: String?,
    val location: Location?,
    val hideContact: Boolean?,
    val status: String? = "OPEN" // OPEN, CLAIMED, RETURNED, FAKE
)

data class NearbyReportResponse(
    val id: String?,
    val title: String?,
    val description: String?,
    val category: String?,
    val type: ReportType?,
    val status: String?,
    val imageUrls: List<String>?,
    val location: Location?,
    val distanceKm: Double?,
    val reportedAt: String?,
    val reportDate: String?,
    val createdAt: String?
)

data class CreateReportRequest(
    val title: String,
    val description: String,
    val privateDescription: String?,
    val category: String,
    val type: ReportType,
    val imageUrls: List<String>,
    val reportDate: String,
    val location: Location,
    val hideContact: Boolean
)
