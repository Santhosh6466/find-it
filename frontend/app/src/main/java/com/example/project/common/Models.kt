package com.example.project.common

import com.example.project.reports.Location
import com.google.gson.annotations.SerializedName

// Consolidating shared models to prevent redeclaration errors

data class UserProfile(
    val id: String,
    val fullName: String,
    val email: String,
    val phone: String,
    val location: String,
    val profileImage: String?
)

data class Notification(
    val id: String,
    val title: String,
    val message: String,
    val timestamp: String,
    val read: Boolean
)
