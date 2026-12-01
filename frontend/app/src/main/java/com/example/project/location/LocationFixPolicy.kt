package com.example.project.location

/** Cached coordinates must not masquerade as a current position. */
internal fun isUsableLocationFix(latitude: Double, longitude: Double, ageMillis: Long): Boolean =
    latitude.isFinite() && longitude.isFinite() && latitude in -90.0..90.0 &&
        longitude in -180.0..180.0 && ageMillis in 0..120_000L
