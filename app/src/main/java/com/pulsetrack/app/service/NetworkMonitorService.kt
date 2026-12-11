package com.pulsetrack.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.pulsetrack.app.MainActivity
import com.pulsetrack.app.PulseTrackApp
import com.pulsetrack.app.R
import com.pulsetrack.app.data.model.DataUsageSummary
import com.pulsetrack.app.data.model.LiveNetworkSpeed
import com.pulsetrack.app.util.Formatters
import com.pulsetrack.app.widget.WidgetRefresher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class NetworkMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var collectorJob: Job? = null
    private var summaryJob: Job? = null
    private var latestDataSummary: DataUsageSummary? = null

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val app = applicationContext as PulseTrackApp
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    // Pause 1-second speed polling while screen is off for battery efficiency
                    app.networkMonitorEngine.stopMonitoring()
                }
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                    app.networkMonitorEngine.startMonitoring()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification(LiveNetworkSpeed()))

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        registerReceiver(screenReceiver, filter)

        val app = applicationContext as PulseTrackApp
        val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
        if (powerManager?.isInteractive != false) {
            app.networkMonitorEngine.startMonitoring()
        }

        summaryJob = serviceScope.launch {
            while (isActive) {
                val speed = app.networkMonitorEngine.liveSpeed.value
                latestDataSummary = app.dataUsageEngine.loadSummary(
                    connectedNetworkName = speed.networkName,
                    connectedNetworkKey = speed.networkKey,
                    connectedNetworkType = speed.networkType,
                    connectedSessionBytes = app.networkMonitorEngine.connectedSessionBytes.value
                )
                delay(15_000L)
            }
        }

        collectorJob = serviceScope.launch {
            app.networkMonitorEngine.liveSpeed.collect { speed ->
                WidgetRefresher.refreshNetworkWidgets(
                    context = applicationContext,
                    liveSpeed = speed,
                    dataSummary = latestDataSummary
                )
                if (app.preferences.liveNotificationEnabled.value) {
                    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    nm.notify(NOTIFICATION_ID, buildNotification(speed))
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(screenReceiver) }
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Live Network Speed & Widgets",
            NotificationManager.IMPORTANCE_MIN
        ).apply {
            description = "Keeps real-time speed and connected network widgets updated while screen is on"
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(speed: LiveNetworkSpeed): Notification {
        val openApp = PendingIntent.getActivity(
            this,
            301,
            Intent(this, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_START_DESTINATION, MainActivity.ROUTE_NETWORK_DATA)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val contentText = if (speed.isConnected) {
            "↓ ${Formatters.formatSpeed(speed.downloadBytesPerSec)}  •  ↑ ${Formatters.formatSpeed(speed.uploadBytesPerSec)}"
        } else {
            "Waiting for active network connection"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_pulse)
            .setContentTitle("PulseTrack • ${speed.networkName}")
            .setContentText(contentText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setContentIntent(openApp)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "pulsetrack_live_network"
        private const val NOTIFICATION_ID = 4102
    }
}
