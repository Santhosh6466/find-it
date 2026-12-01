package com.example.project.auth

data class VerifyOtpRequest(
    val email: String,
    val otp: String
)
