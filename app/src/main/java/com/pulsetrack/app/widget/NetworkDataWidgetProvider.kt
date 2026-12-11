package com.pulsetrack.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent

class NetworkDataWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        WidgetRefresher.refreshNetworkWidgets(context)
        WidgetScheduleManager.syncMonitoringState(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            WidgetRefresher.refreshNetworkWidgets(context)
            WidgetScheduleManager.syncMonitoringState(context)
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
        const val ACTION_REFRESH = "com.pulsetrack.app.ACTION_REFRESH_DATA_USAGE"
    }
}
