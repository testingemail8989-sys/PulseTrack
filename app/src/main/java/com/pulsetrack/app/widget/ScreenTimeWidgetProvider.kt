package com.pulsetrack.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent

class ScreenTimeWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        WidgetRefresher.refreshScreenTimeWidgets(context)
        WidgetScheduleManager.enqueueScreenTimeRefreshNow(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            WidgetScheduleManager.enqueueScreenTimeRefreshNow(context)
        }
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetScheduleManager.syncMonitoringState(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        WidgetScheduleManager.syncMonitoringState(context)
    }

    companion object {
        const val ACTION_REFRESH = "com.pulsetrack.app.ACTION_REFRESH_SCREEN_TIME"
    }
}
