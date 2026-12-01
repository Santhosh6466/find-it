package com.example.project.admin

data class AdminClaim(
    val id: String,
    val reportId: String,
    val userId: String,
    val proofText: String,
    val proofImages: List<String>,
    val status: String,
)
