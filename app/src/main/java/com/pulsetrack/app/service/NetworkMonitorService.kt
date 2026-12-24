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
import com.pulsetrack.app.data.preferences.SpeedUnitMode
import com.pulsetrack.app.data.preferences.TopBarIconStyle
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
import kotlin.math.roundToInt

class NetworkMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var collectorJob: Job? = null
    private var summaryJob: Job? = null
    private var latestDataSummary: DataUsageSummary? = null

    private val topLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private val bottomLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val app = applicationContext as PulseTrackApp
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> {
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
        val app = applicationContext as PulseTrackApp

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
                if (interactive && app.preferences.liveNotificationEnabled.value) {
                    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    nm.notify(NOTIFICATION_ID, buildNotification(speed, latestDataSummary))
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_SYNC_OVERLAY) {
            val app = applicationContext as PulseTrackApp
            val notification = buildNotification(app.networkMonitorEngine.liveSpeed.value, latestDataSummary)
            promoteForeground(notification)
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(NOTIFICATION_ID, notification)
        }
        return START_STICKY
    }

    override fun onDestroy() {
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
            CHANNEL_STICKY_TOP,
            "Top Bar Speed (Sticky)",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Shows live speed in top status bar and keeps details pinned in notification panel"
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
            enableLights(false)
        }

        val normalTopChannel = NotificationChannel(
            CHANNEL_NORMAL_TOP,
            "Top Bar Speed",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Shows live speed in top status bar without sticky notification lock"
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
            enableLights(false)
        }

        val widgetBgChannel = NotificationChannel(
            CHANNEL_WIDGET_BG,
            "Widget Background Sync",
            NotificationManager.IMPORTANCE_MIN
        ).apply {
            description = "Minimal background channel when only home screen widgets are active"
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
            enableLights(false)
        }

        manager.createNotificationChannel(stickyChannel)
        manager.createNotificationChannel(normalTopChannel)
        manager.createNotificationChannel(widgetBgChannel)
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
        val topEnabled = app.preferences.liveNotificationEnabled.value

        if (!topEnabled) {
            return NotificationCompat.Builder(this, CHANNEL_WIDGET_BG)
                .setSmallIcon(R.drawable.ic_stat_pulse)
                .setContentTitle("PulseTrack")
                .setContentText("Home screen widgets active")
                .setOngoing(false)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setShowWhen(false)
                .setPriority(NotificationCompat.PRIORITY_MIN)
                .setContentIntent(openApp)
                .build()
        }

        val isSticky = app.preferences.stickyNotification.value
        val unitMode = app.preferences.speedUnitMode.value
        val iconStyle = app.preferences.topBarIconStyle.value
        val sizeSp = app.preferences.topBarTextSizeSp.value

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

        val channelId = if (isSticky) CHANNEL_STICKY_TOP else CHANNEL_NORMAL_TOP
        val statusBitmap = createSpeedStatusBitmap(
            downloadBps = speed.downloadBytesPerSec,
            uploadBps = speed.uploadBytesPerSec,
            style = iconStyle,
            unitMode = unitMode,
            textSizeSp = sizeSp
        )

        return NotificationCompat.Builder(this, channelId)
            .setSmallIcon(IconCompat.createWithBitmap(statusBitmap))
            .setContentTitle(title)
            .setContentText(contentText)
            .setOngoing(isSticky)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openApp)
            .build()
    }

    private fun createSpeedStatusBitmap(
        downloadBps: Long,
        uploadBps: Long,
        style: TopBarIconStyle,
        unitMode: SpeedUnitMode,
        textSizeSp: Int
    ): Bitmap {
        val scale = (textSizeSp / 10f).coerceIn(0.8f, 1.25f)
        val bitmap = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        if (style == TopBarIconStyle.BOTH_STACKED) {
            val dlLabel = "↓${compactToken(downloadBps, unitMode)}"
            val ulLabel = "↑${compactToken(uploadBps, unitMode)}"
            topLinePaint.textSize = (if (dlLabel.length >= 5) 26f else 31f) * scale
            bottomLinePaint.textSize = (if (ulLabel.length >= 5) 26f else 31f) * scale
            canvas.drawText(dlLabel, 48f, 40f, topLinePaint)
            canvas.drawText(ulLabel, 48f, 82f, bottomLinePaint)
            return bitmap
        }

        val targetBps = when (style) {
            TopBarIconStyle.TOTAL_SPEED -> (downloadBps + uploadBps).coerceAtLeast(0L)
            TopBarIconStyle.DOWNLOAD_ONLY -> downloadBps.coerceAtLeast(0L)
            TopBarIconStyle.BOTH_STACKED -> 0L
        }
        val (valueStr, unitStr) = splitValueAndUnit(targetBps, unitMode)
        topLinePaint.textSize = (if (valueStr.length >= 4) 36f else 44f) * scale
        bottomLinePaint.textSize = 24f * scale
        canvas.drawText(valueStr, 48f, 48f, topLinePaint)
        canvas.drawText(unitStr, 48f, 82f, bottomLinePaint)
        return bitmap
    }

    private fun compactToken(bytesPerSec: Long, unitMode: SpeedUnitMode): String {
        val safe = bytesPerSec.coerceAtLeast(0L)
        return when (unitMode) {
            SpeedUnitMode.KBPS_MBPS, SpeedUnitMode.MBPS_ONLY -> {
                val bits = safe * 8.0
                if (unitMode == SpeedUnitMode.MBPS_ONLY || bits >= 1_000_000.0) {
                    val mbps = bits / 1_000_000.0
                    if (mbps >= 10) "${mbps.roundToInt()}M" else String.format(Locale.US, "%.1fM", mbps)
                } else {
                    "${(bits / 1000.0).roundToInt()}K"
                }
            }
            SpeedUnitMode.KB_ONLY -> "${(safe / 1024.0).roundToInt()}K"
            SpeedUnitMode.MB_ONLY -> {
                val mb = safe / (1024.0 * 1024.0)
                if (mb >= 10) "${mb.roundToInt()}M" else String.format(Locale.US, "%.1fM", mb)
            }
            SpeedUnitMode.KB_MB, SpeedUnitMode.ALL_BYTES -> {
                if (safe >= 1024L * 1024L) {
                    val mb = safe / (1024.0 * 1024.0)
                    if (mb >= 10) "${mb.roundToInt()}M" else String.format(Locale.US, "%.1fM", mb)
                } else if (unitMode == SpeedUnitMode.ALL_BYTES && safe < 1024L) {
                    "${safe}B"
                } else {
                    "${(safe / 1024.0).roundToInt()}K"
                }
            }
        }
    }

    private fun splitValueAndUnit(bytesPerSec: Long, unitMode: SpeedUnitMode): Pair<String, String> {
        val formatted = Formatters.formatSpeed(bytesPerSec, unitMode)
        val parts = formatted.split(' ')
        return if (parts.size >= 2) parts[0] to parts[1] else formatted to ""
    }

    companion object {
        const val ACTION_SYNC_OVERLAY = "com.pulsetrack.app.ACTION_SYNC_OVERLAY"
        private const val CHANNEL_STICKY_TOP = "pulsetrack_top_sticky_v4"
        private const val CHANNEL_NORMAL_TOP = "pulsetrack_top_normal_v4"
        private const val CHANNEL_WIDGET_BG = "pulsetrack_widget_bg_v4"
        private const val NOTIFICATION_ID = 4102
    }
}
