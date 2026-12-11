package com.pulsetrack.app.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.pulsetrack.app.PulseTrackApp
import com.pulsetrack.app.service.NetworkMonitorService
import java.util.concurrent.TimeUnit

object WidgetScheduleManager {

    private const val PERIODIC_WORK_NAME = "pulsetrack_screen_time_periodic"

    fun hasActiveScreenTimeWidgets(context: Context): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        return manager.getAppWidgetIds(ComponentName(context, ScreenTimeWidgetProvider::class.java)).isNotEmpty()
    }

    fun hasActiveNetworkWidgets(context: Context): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        val speedIds = manager.getAppWidgetIds(ComponentName(context, LiveSpeedWidgetProvider::class.java))
        val dataIds = manager.getAppWidgetIds(ComponentName(context, NetworkDataWidgetProvider::class.java))
        return speedIds.isNotEmpty() || dataIds.isNotEmpty()
    }

    fun enqueueScreenTimeRefreshNow(context: Context) {
        val request = OneTimeWorkRequestBuilder<ScreenTimeRefreshWorker>().build()
        WorkManager.getInstance(context).enqueue(request)
    }

    fun syncMonitoringState(context: Context) {
        val app = context.applicationContext as PulseTrackApp
        val wm = WorkManager.getInstance(context)

        if (hasActiveScreenTimeWidgets(context)) {
            val periodic = PeriodicWorkRequestBuilder<ScreenTimeRefreshWorker>(15, TimeUnit.MINUTES)
                .build()
            wm.enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                periodic
            )
        } else {
            wm.cancelUniqueWork(PERIODIC_WORK_NAME)
        }

        val needsLiveService = hasActiveNetworkWidgets(context) || app.preferences.liveNotificationEnabled.value
        val serviceIntent = Intent(context, NetworkMonitorService::class.java).apply {
            action = NetworkMonitorService.ACTION_SYNC_OVERLAY
        }
        if (needsLiveService) {
            runCatching {
                ContextCompat.startForegroundService(context, serviceIntent)
            }
        } else {
            context.stopService(Intent(context, NetworkMonitorService::class.java))
        }
    }
}
