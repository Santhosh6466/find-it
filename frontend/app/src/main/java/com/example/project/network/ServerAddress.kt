package com.example.project.network

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

internal fun normalizeServerUrl(input: String): String {
    val trimmed = input.trim()
    require(trimmed.isNotEmpty()) { "Enter a server address." }
    val candidate = if ("://" in trimmed) trimmed else "http://$trimmed"
    val url = candidate.toHttpUrlOrNull()
    require(url != null && url.username.isEmpty() && url.password.isEmpty()
        && url.query == null && url.fragment == null) {
        "Enter a valid HTTP or HTTPS server URL, for example 172.21.228.6:8080."
    }
    return url.toString().let { if (it.endsWith('/')) it else "$it/" }
}

internal fun resolveServerUrl(
    saved: String?, previousDefault: String?, currentDefault: String, isCustom: Boolean
): String {
    val stored = saved?.let { runCatching { normalizeServerUrl(it) }.getOrNull() }
    val legacyDefaults = setOf("http://10.242.51.137:8080/", "http://172.21.228.6:8080/")
    return if (stored == null || (!isCustom && (stored == previousDefault || stored in legacyDefaults))) {
        normalizeServerUrl(currentDefault)
    } else stored
}
