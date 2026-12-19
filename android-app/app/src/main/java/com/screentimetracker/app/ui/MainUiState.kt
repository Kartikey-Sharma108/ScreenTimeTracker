package com.screentimetracker.app.ui

import com.screentimetracker.app.data.model.AppUsageEntry
import com.screentimetracker.app.data.model.SyncStatus
import java.time.LocalDate

data class MainUiState(
    val hasUsageAccess: Boolean = false,
    val date: String = LocalDate.now().toString(),
    val totalScreenTimeSec: Long = 0L,
    val apps: List<AppUsageEntry> = emptyList(),
    val isLoading: Boolean = false,
    val isSyncing: Boolean = false,
    val syncStatus: SyncStatus = SyncStatus(),
    val loadError: String? = null
)
