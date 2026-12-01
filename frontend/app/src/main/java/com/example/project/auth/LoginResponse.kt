package com.example.project.auth

data class LoginResponse(
    val token: String,
    val userId: String,
    val role: String,
)
