package com.screentimetracker.app.sync

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.screentimetracker.app.data.local.SyncPrefs
import com.screentimetracker.app.data.remote.UsageApiClient
import com.screentimetracker.app.data.tracking.UsagePermissionHelper
import com.screentimetracker.app.data.tracking.UsageTracker

class SyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    private val syncPrefs = SyncPrefs(appContext)
    private val usageTracker = UsageTracker(appContext)
    private val apiClient = UsageApiClient()

    override suspend fun doWork(): Result {
        if (!UsagePermissionHelper.hasUsageAccess(applicationContext)) {
            Log.w(TAG, "Skipping background sync: Usage Access permission not granted")
            return Result.success()
        }

        val payload = try {
            usageTracker.getTodayUsage()
        } catch (e: Exception) {
            val message = e.message ?: "Failed to read device usage stats"
            Log.e(TAG, message, e)
            syncPrefs.recordFailure(System.currentTimeMillis(), message)
            return Result.retry()
        }

        val result = apiClient.syncDailyUsage(payload)
        val nowMs = System.currentTimeMillis()

        return result.fold(
            onSuccess = {
                syncPrefs.recordSuccess(nowMs)
                Log.i(
                    TAG,
                    "Synced ${payload.apps.size} apps (${payload.totalScreenTimeSec}s) for ${payload.date}"
                )
                Result.success()
            },
            onFailure = { error ->
                val message = error.message ?: "Network error while syncing"
                syncPrefs.recordFailure(nowMs, message)
                Log.e(TAG, "Background sync failed: $message", error)
                Result.retry()
            }
        )
    }

    private companion object {
        const val TAG = "SyncWorker"
    }
}
