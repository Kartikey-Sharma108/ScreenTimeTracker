package com.screentimetracker.app.data.model

data class AppUsageEntry(
    val packageName: String,
    val appName: String,
    val durationSec: Long
)
