package com.example.project

import com.example.project.network.normalizeServerUrl
import com.example.project.network.resolveServerUrl
import org.junit.Assert.*
import org.junit.Test

class ServerAddressTest {
    private val current = "http://172.21.228.6:8080/"

    @Test fun migratesOldBuildDefault() {
        assertEquals("http://172.21.228.174:8080/", resolveServerUrl("http://172.21.228.6:8080/", null, "http://172.21.228.174:8080/", false))
        assertEquals(current, resolveServerUrl("http://10.242.51.137:8080/", null, current, false))
        assertEquals(current, resolveServerUrl("http://192.168.1.2:8080/", "http://192.168.1.2:8080/", current, false))
    }

    @Test fun preservesExplicitCustomAddresses() {
        val custom = "http://192.168.1.61:8080/"
        assertEquals(custom, resolveServerUrl(custom, null, current, true))
        assertEquals(custom, resolveServerUrl(custom, null, current, false))
        val legacy = "http://10.242.51.137:8080/"
        assertEquals(legacy, resolveServerUrl(legacy, null, current, true))
    }

    @Test fun normalizesHostPortAndPaths() {
        assertEquals(current, normalizeServerUrl(" 172.21.228.6:8080 "))
        assertEquals("https://example.com/api/", normalizeServerUrl("https://example.com/api"))
    }

    @Test fun rejectsInvalidInputs() {
        listOf("", "   ", "http://", "ftp://example.com", "http://host:99999", "http://user:pass@host", "http://host/?x=1").forEach {
            assertThrows(IllegalArgumentException::class.java) { normalizeServerUrl(it) }
        }
    }

    @Test fun fallsBackFromBrokenSavedSettings() {
        assertEquals(current, resolveServerUrl("bad address with spaces", null, current, true))
        assertEquals(current, resolveServerUrl(null, null, current, false))
    }
}
