package com.screentimetracker.app

import android.app.Application
import com.screentimetracker.app.data.tracking.UsagePermissionHelper
import com.screentimetracker.app.sync.SyncScheduler

class ScreenTimeApp : Application() {
    override fun onCreate() {
        super.onCreate()
        if (UsagePermissionHelper.hasUsageAccess(this)) {
            SyncScheduler.ensurePeriodicSync(this)
        }
    }
}
