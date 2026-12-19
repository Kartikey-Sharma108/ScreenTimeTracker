package com.screentimetracker.app.data.tracking

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.screentimetracker.app.data.model.AppUsageEntry
import com.screentimetracker.app.data.model.DailyUsagePayload
import java.time.LocalDate
import java.time.ZoneId

class UsageTracker(private val context: Context) {
    private val usageStatsManager =
        context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
    private val packageManager = context.packageManager

    /**
     * Collects today's foreground usage (local midnight to now) for all launchable apps.
     * Uses UsageEvents to avoid UTC-bucketing drift from queryUsageStats(INTERVAL_DAILY),
     * merges overlapping activity intervals per package, removes 0-second apps, and sorts
     * by duration descending.
     */
    fun getTodayUsage(): DailyUsagePayload {
        val zoneId = ZoneId.systemDefault()
        val today = LocalDate.now(zoneId)
        val startOfDayMs = today.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val nowMs = System.currentTimeMillis()

        val launchableLabels = loadLaunchableAppLabels()
        val intervalsByPackage = collectForegroundIntervals(
            startMs = startOfDayMs,
            endMs = nowMs,
            allowedPackages = launchableLabels.keys
        )

        val entries = intervalsByPackage.mapNotNull { (packageName, intervals) ->
            val durationMs = calculateMergedDurationMs(intervals)
            val durationSec = durationMs / 1000L
            if (durationSec <= 0L) {
                null
            } else {
                AppUsageEntry(
                    packageName = packageName,
                    appName = launchableLabels[packageName] ?: resolveAppLabel(packageName),
                    durationSec = durationSec
                )
            }
        }.sortedWith(
            compareByDescending<AppUsageEntry> { it.durationSec }
                .thenBy { it.appName.lowercase() }
        )

        val totalScreenTimeSec = entries.sumOf { it.durationSec }

        return DailyUsagePayload(
            date = today.toString(),
            totalScreenTimeSec = totalScreenTimeSec,
            apps = entries
        )
    }

    private fun collectForegroundIntervals(
        startMs: Long,
        endMs: Long,
        allowedPackages: Set<String>
    ): Map<String, List<Pair<Long, Long>>> {
        val events = usageStatsManager.queryEvents(startMs, endMs)
        val event = UsageEvents.Event()

        val activeActivities = mutableMapOf<String, Pair<String, Long>>()
        val intervalsByPackage = mutableMapOf<String, MutableList<Pair<Long, Long>>>()

        fun closeAllActive(closeTimeMs: Long) {
            for ((_, pkgAndStart) in activeActivities) {
                val (pkg, sessionStart) = pkgAndStart
                if (closeTimeMs > sessionStart) {
                    intervalsByPackage
                        .getOrPut(pkg) { mutableListOf() }
                        .add(sessionStart to closeTimeMs)
                }
            }
            activeActivities.clear()
        }

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName ?: continue
            val ts = event.timeStamp.coerceIn(startMs, endMs)
            val eventType = event.eventType

            if (isScreenOffOrLockEvent(eventType)) {
                closeAllActive(ts)
                continue
            }

            if (pkg !in allowedPackages) {
                continue
            }

            val activityKey = "$pkg/${event.className.orEmpty()}"

            when {
                isForegroundEvent(eventType) -> {
                    activeActivities[activityKey] = pkg to ts
                }
                isBackgroundEvent(eventType) -> {
                    val started = activeActivities.remove(activityKey)
                    if (started != null && ts > started.second) {
                        intervalsByPackage
                            .getOrPut(pkg) { mutableListOf() }
                            .add(started.second to ts)
                    }
                }
            }
        }

        // Close any app still actively open right now.
        closeAllActive(endMs)

        return intervalsByPackage
    }

    private fun isForegroundEvent(eventType: Int): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            eventType == UsageEvents.Event.ACTIVITY_RESUMED
        } else {
            @Suppress("DEPRECATION")
            eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
        }
    }

    private fun isBackgroundEvent(eventType: Int): Boolean {
        val paused = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            eventType == UsageEvents.Event.ACTIVITY_PAUSED ||
                eventType == UsageEvents.Event.ACTIVITY_STOPPED
        } else {
            @Suppress("DEPRECATION")
            eventType == UsageEvents.Event.MOVE_TO_BACKGROUND
        }
        return paused
    }

    private fun isScreenOffOrLockEvent(eventType: Int): Boolean {
        if (eventType == UsageEvents.Event.SCREEN_NON_INTERACTIVE) return true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            eventType == UsageEvents.Event.KEYGUARD_SHOWN
        ) {
            return true
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            eventType == UsageEvents.Event.DEVICE_SHUTDOWN
        ) {
            return true
        }
        return false
    }

    private fun calculateMergedDurationMs(rawIntervals: List<Pair<Long, Long>>): Long {
        if (rawIntervals.isEmpty()) return 0L

        val sorted = rawIntervals.sortedBy { it.first }
        var totalMs = 0L
        var currentStart = sorted[0].first
        var currentEnd = sorted[0].second

        for (i in 1 until sorted.size) {
            val (nextStart, nextEnd) = sorted[i]
            if (nextStart <= currentEnd) {
                if (nextEnd > currentEnd) {
                    currentEnd = nextEnd
                }
            } else {
                totalMs += (currentEnd - currentStart)
                currentStart = nextStart
                currentEnd = nextEnd
            }
        }

        totalMs += (currentEnd - currentStart)
        return totalMs
    }

    private fun loadLaunchableAppLabels(): Map<String, String> {
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                launcherIntent,
                PackageManager.ResolveInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(launcherIntent, 0)
        }

        val labels = mutableMapOf<String, String>()
        for (info in resolveInfos) {
            val packageName = info.activityInfo?.packageName ?: continue
            if (labels.containsKey(packageName)) continue
            val label = resolveAppLabel(packageName, fallback = info.loadLabel(packageManager)?.toString())
            labels[packageName] = label
        }

        return labels
    }

    private fun resolveAppLabel(packageName: String, fallback: String? = null): String {
        return try {
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getApplicationInfo(
                    packageName,
                    PackageManager.ApplicationInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.getApplicationInfo(packageName, 0)
            }
            packageManager.getApplicationLabel(appInfo).toString().ifBlank {
                fallback?.takeIf { it.isNotBlank() } ?: packageName
            }
        } catch (_: PackageManager.NameNotFoundException) {
            fallback?.takeIf { it.isNotBlank() } ?: packageName
        }
    }
}
