package com.example.project.components

import java.text.SimpleDateFormat
import java.util.Locale

internal fun formatReportDate(value: String): String = runCatching {
    val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(value.take(10))
    requireNotNull(date)
    SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(date)
}.getOrDefault(value)
