package com.screentimetracker.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.screentimetracker.app.data.local.SyncPrefs
import com.screentimetracker.app.data.remote.UsageApiClient
import com.screentimetracker.app.data.tracking.UsagePermissionHelper
import com.screentimetracker.app.data.tracking.UsageTracker
import com.screentimetracker.app.sync.SyncScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val usageTracker = UsageTracker(appContext)
    private val syncPrefs = SyncPrefs(appContext)
    private val apiClient = UsageApiClient()

    private val _uiState = MutableStateFlow(
        MainUiState(
            hasUsageAccess = UsagePermissionHelper.hasUsageAccess(appContext),
            syncStatus = syncPrefs.getStatus()
        )
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    fun onResume() {
        val granted = UsagePermissionHelper.hasUsageAccess(appContext)
        _uiState.update {
            it.copy(
                hasUsageAccess = granted,
                syncStatus = syncPrefs.getStatus()
            )
        }

        if (granted) {
            SyncScheduler.ensurePeriodicSync(appContext)
            loadTodayUsage()
        }
    }

    fun loadTodayUsage() {
        if (!UsagePermissionHelper.hasUsageAccess(appContext)) {
            _uiState.update { it.copy(hasUsageAccess = false) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, loadError = null) }
            val result = withContext(Dispatchers.IO) {
                runCatching { usageTracker.getTodayUsage() }
            }

            result.fold(
                onSuccess = { payload ->
                    _uiState.update {
                        it.copy(
                            date = payload.date,
                            totalScreenTimeSec = payload.totalScreenTimeSec,
                            apps = payload.apps,
                            isLoading = false,
                            loadError = null
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            loadError = error.message ?: "Could not load usage stats"
                        )
                    }
                }
            )
        }
    }

    fun syncNow() {
        if (_uiState.value.isSyncing) return
        if (!UsagePermissionHelper.hasUsageAccess(appContext)) {
            _uiState.update { it.copy(hasUsageAccess = false) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true, loadError = null) }

            val payloadResult = withContext(Dispatchers.IO) {
                runCatching { usageTracker.getTodayUsage() }
            }

            val payload = payloadResult.getOrElse { error ->
                val now = System.currentTimeMillis()
                val msg = error.message ?: "Failed to read usage stats"
                syncPrefs.recordFailure(now, msg)
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        syncStatus = syncPrefs.getStatus(),
                        loadError = msg
                    )
                }
                return@launch
            }

            _uiState.update {
                it.copy(
                    date = payload.date,
                    totalScreenTimeSec = payload.totalScreenTimeSec,
                    apps = payload.apps
                )
            }

            val syncResult = apiClient.syncDailyUsage(payload)
            val now = System.currentTimeMillis()

            syncResult.fold(
                onSuccess = {
                    syncPrefs.recordSuccess(now)
                    _uiState.update {
                        it.copy(
                            isSyncing = false,
                            syncStatus = syncPrefs.getStatus()
                        )
                    }
                },
                onFailure = { error ->
                    val message = error.message ?: "Sync failed"
                    syncPrefs.recordFailure(now, message)
                    _uiState.update {
                        it.copy(
                            isSyncing = false,
                            syncStatus = syncPrefs.getStatus()
                        )
                    }
                }
            )
        }
    }
}
