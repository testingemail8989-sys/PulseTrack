package com.pulsetrack.app

import android.app.Application
import com.pulsetrack.app.data.engine.DataUsageEngine
import com.pulsetrack.app.data.engine.NetworkMonitorEngine
import com.pulsetrack.app.data.engine.UsageTimeEngine
import com.pulsetrack.app.data.preferences.AppPreferences
import com.pulsetrack.app.widget.WidgetScheduleManager

class PulseTrackApp : Application() {

    lateinit var preferences: AppPreferences
        private set
    lateinit var usageTimeEngine: UsageTimeEngine
        private set
    lateinit var networkMonitorEngine: NetworkMonitorEngine
        private set
    lateinit var dataUsageEngine: DataUsageEngine
        private set

    override fun onCreate() {
        super.onCreate()
        preferences = AppPreferences(this)
        usageTimeEngine = UsageTimeEngine(this)
        networkMonitorEngine = NetworkMonitorEngine(this, preferences)
        dataUsageEngine = DataUsageEngine(this, preferences, usageTimeEngine)

        WidgetScheduleManager.syncMonitoringState(this)
    }
}
