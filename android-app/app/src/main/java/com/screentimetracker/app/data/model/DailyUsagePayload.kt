package com.screentimetracker.app.data.model

import org.json.JSONArray
import org.json.JSONObject

data class DailyUsagePayload(
    val date: String,
    val totalScreenTimeSec: Long,
    val apps: List<AppUsageEntry>
) {
    fun toJsonString(): String {
        val appsArray = JSONArray()
        for (app in apps) {
            appsArray.put(
                JSONObject().apply {
                    put("packageName", app.packageName)
                    put("appName", app.appName)
                    put("durationSec", app.durationSec)
                }
            )
        }

        return JSONObject().apply {
            put("date", date)
            put("totalScreenTimeSec", totalScreenTimeSec)
            put("apps", appsArray)
        }.toString()
    }
}
