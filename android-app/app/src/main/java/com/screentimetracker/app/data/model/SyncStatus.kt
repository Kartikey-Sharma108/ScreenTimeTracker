package com.screentimetracker.app.data.model

data class SyncStatus(
    val lastSuccessAtMs: Long = 0L,
    val lastAttemptAtMs: Long = 0L,
    val lastError: String? = null
)
