package com.pulsetrack.app.widget

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.pulsetrack.app.PulseTrackApp
import com.pulsetrack.app.util.Formatters

class ScreenTimeRefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as PulseTrackApp
        val summary = app.usageTimeEngine.loadDailySummary(
            dayOffset = 0,
            excludeLaunchers = app.preferences.excludeLaunchers.value,
            minIdleMinutes = app.preferences.idleMinMinutes.value
        )

        if (summary.hasUsagePermission) {
            val topAppsText = summary.apps.take(3).joinToString("\n") {
                "${it.appName}: ${Formatters.formatDurationCompact(it.totalDurationMs)}"
            }.ifBlank { "No app usage recorded yet" }

            val idleText = summary.longestIdleBlock?.let {
                "Idle ${Formatters.formatDurationCompact(it.durationMs)} (${Formatters.formatTimeRange(it.startMs, it.endMs)})"
            } ?: "Idle ${Formatters.formatDurationCompact(summary.totalIdleMs)}"

            app.preferences.saveWidgetScreenTimeSnapshot(
                totalText = Formatters.formatDuration(summary.totalScreenTimeMs),
                idleText = idleText,
                topAppsSummary = topAppsText
            )
        }

        WidgetRefresher.refreshScreenTimeWidgets(applicationContext)
        return Result.success()
    }
}
