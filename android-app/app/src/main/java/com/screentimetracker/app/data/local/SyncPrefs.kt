package com.screentimetracker.app.data.local

import android.content.Context
import com.screentimetracker.app.config.AppConfig
import com.screentimetracker.app.data.model.SyncStatus

class SyncPrefs(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        AppConfig.PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun getStatus(): SyncStatus {
        return SyncStatus(
            lastSuccessAtMs = prefs.getLong(KEY_LAST_SUCCESS_AT, 0L),
            lastAttemptAtMs = prefs.getLong(KEY_LAST_ATTEMPT_AT, 0L),
            lastError = prefs.getString(KEY_LAST_ERROR, null)
        )
    }

    fun recordSuccess(timestampMs: Long) {
        prefs.edit()
            .putLong(KEY_LAST_SUCCESS_AT, timestampMs)
            .putLong(KEY_LAST_ATTEMPT_AT, timestampMs)
            .remove(KEY_LAST_ERROR)
            .apply()
    }

    fun recordFailure(timestampMs: Long, errorMessage: String) {
        prefs.edit()
            .putLong(KEY_LAST_ATTEMPT_AT, timestampMs)
            .putString(KEY_LAST_ERROR, errorMessage)
            .apply()
    }

    private companion object {
        const val KEY_LAST_SUCCESS_AT = "last_success_at_ms"
        const val KEY_LAST_ATTEMPT_AT = "last_attempt_at_ms"
        const val KEY_LAST_ERROR = "last_error"
    }
}
