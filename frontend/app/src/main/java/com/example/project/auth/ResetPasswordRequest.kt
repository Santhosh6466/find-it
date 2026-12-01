package com.example.project.auth

data class ResetPasswordRequest(
    val email: String,
    val otp: String,
    val newPassword: String
)

