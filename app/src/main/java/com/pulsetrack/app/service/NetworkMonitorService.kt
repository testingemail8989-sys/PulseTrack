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
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.graphics.drawable.IconCompat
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
import java.util.Locale

class NetworkMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var collectorJob: Job? = null
    private var summaryJob: Job? = null
    private var latestDataSummary: DataUsageSummary? = null
    private var overlayController: TopBarOverlayController? = null

    private val numberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textSize = 44f
    }

    private val unitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textSize = 26f
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val app = applicationContext as PulseTrackApp
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    // Pause 1-second speed polling and overlay while screen is off for battery efficiency
                    app.networkMonitorEngine.stopMonitoring()
                    overlayController?.hide()
                }
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                    app.networkMonitorEngine.startMonitoring()
                    overlayController?.refreshLayout()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        val app = applicationContext as PulseTrackApp
        overlayController = TopBarOverlayController(this, app.preferences)

        createNotificationChannels()
        promoteForeground(buildNotification(LiveNetworkSpeed(), null))

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        registerReceiver(screenReceiver, filter)

        val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
        if (powerManager?.isInteractive != false) {
            app.networkMonitorEngine.startMonitoring()
            overlayController?.refreshLayout()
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

                val interactive = (getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isInteractive != false
                if (interactive) {
                    overlayController?.updateSpeed(speed)
                }

                // Only update notification panel every second if user enabled Sticky Speed Notification
                if (app.preferences.liveNotificationEnabled.value && app.preferences.stickyNotification.value) {
                    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    nm.notify(NOTIFICATION_ID, buildNotification(speed, latestDataSummary))
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_SYNC_OVERLAY) {
            overlayController?.refreshLayout()
            val app = applicationContext as PulseTrackApp
            val notification = buildNotification(app.networkMonitorEngine.liveSpeed.value, latestDataSummary)
            promoteForeground(notification)
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(NOTIFICATION_ID, notification)
        }
        return START_STICKY
    }

    override fun onDestroy() {
        overlayController?.hide()
        runCatching { unregisterReceiver(screenReceiver) }
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun promoteForeground(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createNotificationChannels() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val stickyChannel = NotificationChannel(
            CHANNEL_STICKY_LIVE,
            "Sticky Live Speed Notification",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Keeps live upload/download speed pinned in the notification shade"
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
            enableLights(false)
        }

        val quietChannel = NotificationChannel(
            CHANNEL_QUIET_MIN,
            "Background Speed Monitor",
            NotificationManager.IMPORTANCE_MIN
        ).apply {
            description = "Minimal background service channel when sticky speed notification is turned off"
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
            enableLights(false)
        }

        manager.createNotificationChannel(stickyChannel)
        manager.createNotificationChannel(quietChannel)
    }

    private fun buildNotification(
        speed: LiveNetworkSpeed,
        summary: DataUsageSummary?
    ): Notification {
        val openApp = PendingIntent.getActivity(
            this,
            301,
            Intent(this, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_START_DESTINATION, MainActivity.ROUTE_TOP_BAR_WIDGETS)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val app = applicationContext as PulseTrackApp
        val isSticky = app.preferences.stickyNotification.value && app.preferences.liveNotificationEnabled.value
        val unitMode = app.preferences.speedUnitMode.value

        if (!isSticky) {
            return NotificationCompat.Builder(this, CHANNEL_QUIET_MIN)
                .setSmallIcon(R.drawable.ic_stat_pulse)
                .setContentTitle("PulseTrack")
                .setContentText("Speed capsule & widget monitor active")
                .setOngoing(false)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setShowWhen(false)
                .setPriority(NotificationCompat.PRIORITY_MIN)
                .setContentIntent(openApp)
                .build()
        }

        val networkUsedBytes = summary?.connectedNetworkTotalBytes
            ?: app.preferences.getNetworkTotal(speed.networkKey)?.totalBytes
            ?: app.networkMonitorEngine.connectedSessionBytes.value

        val title = if (speed.isConnected) {
            "↓ ${Formatters.formatSpeed(speed.downloadBytesPerSec, unitMode)}   •   ↑ ${Formatters.formatSpeed(speed.uploadBytesPerSec, unitMode)}"
        } else {
            "PulseTrack • Offline"
        }

        val contentText = if (speed.isConnected) {
            "${speed.networkName} • Used: ${Formatters.formatBytes(networkUsedBytes)}"
        } else {
            "Waiting for Wi-Fi or Mobile Data"
        }

        val totalSpeed = (speed.downloadBytesPerSec + speed.uploadBytesPerSec).coerceAtLeast(0L)
        return NotificationCompat.Builder(this, CHANNEL_STICKY_LIVE)
            .setSmallIcon(IconCompat.createWithBitmap(createSpeedStatusBitmap(totalSpeed)))
            .setContentTitle(title)
            .setContentText(contentText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openApp)
            .build()
    }

    private fun createSpeedStatusBitmap(bytesPerSec: Long): Bitmap {
        val (valueStr, unitStr) = when {
            bytesPerSec < 1024L -> "$bytesPerSec" to "B/s"
            bytesPerSec < 1024L * 1024L -> {
                val kb = bytesPerSec / 1024.0
                val text = if (kb >= 100) "${kb.toInt()}" else String.format(Locale.US, "%.0f", kb)
                text to "KB/s"
            }
            bytesPerSec < 1024L * 1024L * 1024L -> {
                val mb = bytesPerSec / (1024.0 * 1024.0)
                val text = if (mb >= 10) String.format(Locale.US, "%.0f", mb) else String.format(Locale.US, "%.1f", mb)
                text to "MB/s"
            }
            else -> String.format(Locale.US, "%.1f", bytesPerSec / (1024.0 * 1024.0 * 1024.0)) to "GB/s"
        }

        val bitmap = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        numberPaint.textSize = if (valueStr.length >= 4) 38f else 46f
        canvas.drawText(valueStr, 48f, 50f, numberPaint)
        canvas.drawText(unitStr, 48f, 84f, unitPaint)
        return bitmap
    }

    companion object {
        const val ACTION_SYNC_OVERLAY = "com.pulsetrack.app.ACTION_SYNC_OVERLAY"
        private const val CHANNEL_STICKY_LIVE = "pulsetrack_sticky_speed_v3"
        private const val CHANNEL_QUIET_MIN = "pulsetrack_quiet_bg_v3"
        private const val NOTIFICATION_ID = 4102
    }
}
