package com.pulsetrack.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.pulsetrack.app.widget.WidgetRefresher
import com.pulsetrack.app.widget.WidgetScheduleManager

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            WidgetRefresher.refreshAll(context)
            WidgetScheduleManager.syncMonitoringState(context)
        }
    }
}
