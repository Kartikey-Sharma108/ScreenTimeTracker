package com.screentimetracker.app.ui.util

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object TimeFormatter {
    private val timeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("hh:mm a", Locale.getDefault())

    /**
     * Formats seconds into "Xh Ym" (or "Ym" / "<1m" for compact row display).
     */
    fun formatDuration(totalSeconds: Long, alwaysShowHours: Boolean = false): String {
        val safeSeconds = totalSeconds.coerceAtLeast(0L)
        val hours = safeSeconds / 3600L
        val minutes = (safeSeconds % 3600L) / 60L

        return when {
            alwaysShowHours -> "${hours}h ${minutes}m"
            hours > 0L -> "${hours}h ${minutes}m"
            minutes > 0L -> "${minutes}m"
            safeSeconds > 0L -> "<1m"
            else -> "0m"
        }
    }

    fun formatSyncTime(timestampMs: Long): String {
        if (timestampMs <= 0L) return "Never"
        val zoned = Instant.ofEpochMilli(timestampMs).atZone(ZoneId.systemDefault())
        return zoned.format(timeFormatter)
    }
}
