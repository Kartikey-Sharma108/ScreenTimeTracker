package com.screentimetracker.app.config

object AppConfig {
    /**
     * Set this to your laptop's local Wi-Fi IPv4 address (e.g., from `ipconfig` on Windows).
     * Keep port 5000 matching backend/.env.
     *
     * Tip: If testing on the Android Emulator instead of a physical phone,
     * use "http://10.0.2.2:5000".
     */
    const val BASE_URL = "http://192.168.0.214:5000"

    const val SYNC_ENDPOINT_PATH = "/api/usage/sync"
    const val TODAY_ENDPOINT_PATH = "/api/usage/today"
    const val HEALTH_ENDPOINT_PATH = "/api/health"

    const val SYNC_URL = "$BASE_URL$SYNC_ENDPOINT_PATH"

    const val PERIODIC_SYNC_INTERVAL_MINUTES = 15L
    const val PERIODIC_SYNC_WORK_NAME = "daily_usage_periodic_sync"

    const val NETWORK_TIMEOUT_SECONDS = 15L
    const val PREFS_NAME = "screentime_sync_prefs"
}
