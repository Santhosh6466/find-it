package com.example.project.notifications

data class Notification(
    val id: String?,
    val userId: String?,
    val relatedUserId: String?,
    val relatedReportId: String?,
    val message: String?,
    val createdAt: String?,
    val isRead: Boolean = false
)
