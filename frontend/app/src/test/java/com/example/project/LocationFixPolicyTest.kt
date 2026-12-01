package com.example.project

import com.example.project.location.isUsableLocationFix
import org.junit.Assert.*
import org.junit.Test

class LocationFixPolicyTest {
    @Test fun acceptsFreshCampusFix() {
        assertTrue(isUsableLocationFix(31.252824, 75.70414, 5_000L))
    }

    @Test fun rejectsOldAndFutureCachedLocations() {
        assertFalse(isUsableLocationFix(37.421998, -122.084, 3_600_000L))
        assertFalse(isUsableLocationFix(31.252824, 75.70414, -1L))
    }

    @Test fun rejectsInvalidCoordinates() {
        assertFalse(isUsableLocationFix(Double.NaN, 75.7, 0L))
        assertFalse(isUsableLocationFix(91.0, 75.7, 0L))
        assertFalse(isUsableLocationFix(31.25, Double.POSITIVE_INFINITY, 0L))
    }
}
