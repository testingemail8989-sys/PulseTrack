package com.pulsetrack.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.pulsetrack.app.MainActivity
import com.pulsetrack.app.PulseTrackApp
import com.pulsetrack.app.R
import com.pulsetrack.app.data.model.ActiveNetworkType
import com.pulsetrack.app.data.model.DataUsageSummary
import com.pulsetrack.app.data.model.LiveNetworkSpeed
import com.pulsetrack.app.ui.theme.paletteFor
import com.pulsetrack.app.util.Formatters

object WidgetRefresher {

    const val ACTION_TOGGLE_TOP_BAR = "com.pulsetrack.app.ACTION_TOGGLE_TOP_BAR"

    fun refreshAll(context: Context) {
        refreshScreenTimeWidgets(context)
        refreshNetworkWidgets(context)
    }

    fun handleTopBarToggleFromWidget(context: Context) {
        val app = context.applicationContext as PulseTrackApp
        val nextState = !app.preferences.liveNotificationEnabled.value
        app.preferences.setLiveNotificationEnabled(nextState)
        WidgetScheduleManager.syncMonitoringState(context)
        refreshNetworkWidgets(context)
    }

    fun refreshScreenTimeWidgets(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, ScreenTimeWidgetProvider::class.java))
        if (ids.isEmpty()) return

        val app = context.applicationContext as PulseTrackApp
        val palette = paletteFor(app.preferences.getThemeModeSync())
        val (total, idle, apps) = app.preferences.getWidgetScreenTimeSnapshot()
        val compactApps = apps.replace("\n", " • ")

        val openIntent = PendingIntent.getActivity(
            context,
            101,
            Intent(context, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_START_DESTINATION, MainActivity.ROUTE_SCREEN_TIME)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val refreshIntent = PendingIntent.getBroadcast(
            context,
            102,
            Intent(context, ScreenTimeWidgetProvider::class.java).apply {
                action = ScreenTimeWidgetProvider.ACTION_REFRESH
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        for (id in ids) {
            val views = RemoteViews(context.packageName, R.layout.widget_screen_time).apply {
                setInt(R.id.widget_bg_image, "setColorFilter", palette.widgetBgHex)
                setInt(R.id.bg_st_refresh, "setColorFilter", palette.widgetCardHex)

                setTextColor(R.id.tv_st_title, palette.widgetAccentHex)
                setTextColor(R.id.tv_st_total, palette.widgetTextHex)
                setTextColor(R.id.tv_st_idle, palette.widgetSubtextHex)
                setTextColor(R.id.tv_st_apps, palette.widgetSubtextHex)
                setTextColor(R.id.tv_st_refresh, palette.widgetAccentHex)

                setTextViewText(R.id.tv_st_total, total)
                setTextViewText(R.id.tv_st_idle, idle)
                setTextViewText(R.id.tv_st_apps, compactApps)

                // Separate click regions: content opens app, refresh button only refreshes
                setOnClickPendingIntent(R.id.widget_st_content, openIntent)
                setOnClickPendingIntent(R.id.btn_st_refresh, refreshIntent)
            }
            manager.updateAppWidget(id, views)
        }
    }

    fun refreshNetworkWidgets(
        context: Context,
        liveSpeed: LiveNetworkSpeed? = null,
        dataSummary: DataUsageSummary? = null
    ) {
        val app = context.applicationContext as PulseTrackApp
        val speed = liveSpeed ?: app.networkMonitorEngine.liveSpeed.value
        val palette = paletteFor(app.preferences.getThemeModeSync())
        val useBits = app.preferences.useBitsPerSec.value
        val topBarOn = app.preferences.liveNotificationEnabled.value

        val historyItem = app.preferences.getNetworkTotal(speed.networkKey)
        val connectedTotalBytes = dataSummary?.connectedNetworkTotalBytes
            ?: historyItem?.totalBytes
            ?: app.networkMonitorEngine.connectedSessionBytes.value
        val connectedRxBytes = dataSummary?.connectedNetworkRxBytes ?: historyItem?.rxBytes ?: 0L
        val connectedTxBytes = dataSummary?.connectedNetworkTxBytes ?: historyItem?.txBytes ?: 0L

        val openNetworkIntent = PendingIntent.getActivity(
            context,
            201,
            Intent(context, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_START_DESTINATION, MainActivity.ROUTE_NETWORK_DATA)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val topBarLabel = if (topBarOn) "Top: ON" else "Top: OFF"
        val topBarBgColor = if (topBarOn) palette.widgetSecondAccentHex else palette.widgetCardHex
        val topBarTextColor = if (topBarOn) palette.widgetBgHex else palette.widgetTextHex

        val manager = AppWidgetManager.getInstance(context)

        // Update Widget 2: Live Speed & Network
        val speedIds = manager.getAppWidgetIds(ComponentName(context, LiveSpeedWidgetProvider::class.java))
        if (speedIds.isNotEmpty()) {
            val refreshSpeedIntent = PendingIntent.getBroadcast(
                context,
                202,
                Intent(context, LiveSpeedWidgetProvider::class.java).apply {
                    action = LiveSpeedWidgetProvider.ACTION_REFRESH
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val toggleTopBarIntent = PendingIntent.getBroadcast(
                context,
                204,
                Intent(context, LiveSpeedWidgetProvider::class.java).apply {
                    action = ACTION_TOGGLE_TOP_BAR
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val networkLabel = if (speed.networkType == ActiveNetworkType.NONE) {
                "Offline"
            } else {
                "${speed.networkType.label} • ${speed.networkName}"
            }

            for (id in speedIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_live_speed).apply {
                    setInt(R.id.widget_speed_bg, "setColorFilter", palette.widgetBgHex)
                    setInt(R.id.bg_speed_refresh, "setColorFilter", palette.widgetCardHex)
                    setInt(R.id.bg_speed_topbar, "setColorFilter", topBarBgColor)

                    setTextColor(R.id.tv_speed_network, palette.widgetSecondAccentHex)
                    setTextColor(R.id.tv_dl_speed, palette.widgetTextHex)
                    setTextColor(R.id.tv_ul_speed, palette.widgetAccentHex)
                    setTextColor(R.id.tv_speed_network_used, palette.widgetSubtextHex)
                    setTextColor(R.id.tv_speed_refresh, palette.widgetSecondAccentHex)
                    setTextColor(R.id.tv_speed_topbar, topBarTextColor)

                    setTextViewText(R.id.tv_speed_network, networkLabel)
                    setTextViewText(R.id.tv_dl_speed, "↓ ${Formatters.formatSpeed(speed.downloadBytesPerSec, useBits)}")
                    setTextViewText(R.id.tv_ul_speed, "↑ ${Formatters.formatSpeed(speed.uploadBytesPerSec, useBits)}")
                    setTextViewText(
                        R.id.tv_speed_network_used,
                        if (speed.isConnected) {
                            "Used (${speed.networkName}): ${Formatters.formatBytes(connectedTotalBytes)}"
                        } else {
                            "No active connection"
                        }
                    )
                    setTextViewText(R.id.tv_speed_topbar, topBarLabel)

                    // Separate click regions
                    setOnClickPendingIntent(R.id.widget_speed_content, openNetworkIntent)
                    setOnClickPendingIntent(R.id.btn_speed_topbar, toggleTopBarIntent)
                    setOnClickPendingIntent(R.id.btn_speed_refresh, refreshSpeedIntent)
                }
                manager.updateAppWidget(id, views)
            }
        }

        // Update Widget 3: Connected Network Data Summary
        val dataIds = manager.getAppWidgetIds(ComponentName(context, NetworkDataWidgetProvider::class.java))
        if (dataIds.isNotEmpty()) {
            val refreshDataIntent = PendingIntent.getBroadcast(
                context,
                203,
                Intent(context, NetworkDataWidgetProvider::class.java).apply {
                    action = NetworkDataWidgetProvider.ACTION_REFRESH
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val toggleTopBarIntent = PendingIntent.getBroadcast(
                context,
                205,
                Intent(context, NetworkDataWidgetProvider::class.java).apply {
                    action = ACTION_TOGGLE_TOP_BAR
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val todayBreakdown = if (dataSummary != null && dataSummary.hasUsagePermission) {
                "↓ ${Formatters.formatBytes(connectedRxBytes)}  •  ↑ ${Formatters.formatBytes(connectedTxBytes)}\n" +
                    "Today: Wi-Fi ${Formatters.formatBytes(dataSummary.todayWifiTotalBytes)} | Mob ${Formatters.formatBytes(dataSummary.todayMobileTotalBytes)}"
            } else {
                "↓ ${Formatters.formatBytes(connectedRxBytes)}  •  ↑ ${Formatters.formatBytes(connectedTxBytes)}\n" +
                    "Session: ${Formatters.formatBytes(app.networkMonitorEngine.connectedSessionBytes.value)}"
            }

            for (id in dataIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_network_data).apply {
                    setInt(R.id.widget_data_bg, "setColorFilter", palette.widgetBgHex)
                    setInt(R.id.bg_data_refresh, "setColorFilter", palette.widgetCardHex)
                    setInt(R.id.bg_data_topbar, "setColorFilter", topBarBgColor)

                    setTextColor(R.id.tv_data_network_name, palette.widgetSecondAccentHex)
                    setTextColor(R.id.tv_data_total, palette.widgetTextHex)
                    setTextColor(R.id.tv_data_breakdown, palette.widgetSubtextHex)
                    setTextColor(R.id.tv_data_refresh, palette.widgetAccentHex)
                    setTextColor(R.id.tv_data_topbar, topBarTextColor)

                    setTextViewText(R.id.tv_data_network_name, "${speed.networkName}  •  ")
                    setTextViewText(R.id.tv_data_total, Formatters.formatBytes(connectedTotalBytes))
                    setTextViewText(R.id.tv_data_breakdown, todayBreakdown)
                    setTextViewText(R.id.tv_data_topbar, topBarLabel)

                    // Separate click regions
                    setOnClickPendingIntent(R.id.widget_data_content, openNetworkIntent)
                    setOnClickPendingIntent(R.id.btn_data_topbar, toggleTopBarIntent)
                    setOnClickPendingIntent(R.id.btn_data_refresh, refreshDataIntent)
                }
                manager.updateAppWidget(id, views)
            }
        }
    }
}
