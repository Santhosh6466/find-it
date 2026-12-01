package com.example.project.profile

import com.google.gson.annotations.SerializedName

data class User(
    val id: String?,
    @SerializedName("fullName")
    val name: String?,
    val email: String?,
    val phone: String?,
    val location: String?,
    val profileImage: String?,
    val role: String?, // USER, ADMIN
)

data class UpdateProfileRequest(
    val name: String,
    val phone: String,
    val location: String,
    val profileImage: String?
)
