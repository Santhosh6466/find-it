package com.example.project.auth

data class ChangePasswordRequest(
    val userId: String,
    val oldPassword: String,
    val newPassword: String
)
