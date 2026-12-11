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

    private val numberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textSize = 30f
    }

    private val unitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textSize = 18f
    }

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
        val initialNotification = buildNotification(LiveNetworkSpeed(), null)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                initialNotification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, initialNotification)
        }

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
                    nm.notify(NOTIFICATION_ID, buildNotification(speed, latestDataSummary))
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
            "Live Network Speed Bar",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Shows live upload/download speed in the status bar and notification shade"
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(
        speed: LiveNetworkSpeed,
        summary: DataUsageSummary?
    ): Notification {
        val openApp = PendingIntent.getActivity(
            this,
            301,
            Intent(this, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_START_DESTINATION, MainActivity.ROUTE_NETWORK_DATA)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val app = applicationContext as PulseTrackApp
        val networkUsedBytes = summary?.connectedNetworkTotalBytes
            ?: app.preferences.getNetworkTotal(speed.networkKey)?.totalBytes
            ?: app.networkMonitorEngine.connectedSessionBytes.value

        val title = if (speed.isConnected) {
            "↓ ${Formatters.formatSpeed(speed.downloadBytesPerSec)}   •   ↑ ${Formatters.formatSpeed(speed.uploadBytesPerSec)}"
        } else {
            "PulseTrack • Offline"
        }

        val contentText = if (speed.isConnected) {
            "${speed.networkName} • Used: ${Formatters.formatBytes(networkUsedBytes)}"
        } else {
            "Waiting for Wi-Fi or Mobile Data"
        }

        val totalSpeed = (speed.downloadBytesPerSec + speed.uploadBytesPerSec).coerceAtLeast(0L)
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(contentText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openApp)

        if (app.preferences.liveNotificationEnabled.value) {
            builder.setSmallIcon(IconCompat.createWithBitmap(createSpeedStatusBitmap(totalSpeed)))
        } else {
            builder.setSmallIcon(com.pulsetrack.app.R.drawable.ic_stat_pulse)
        }

        return builder.build()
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

        val bitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        numberPaint.textSize = if (valueStr.length >= 4) 25f else 31f
        canvas.drawText(valueStr, 32f, 34f, numberPaint)
        canvas.drawText(unitStr, 32f, 56f, unitPaint)
        return bitmap
    }

    companion object {
        private const val CHANNEL_ID = "pulsetrack_live_speed_bar"
        private const val NOTIFICATION_ID = 4102
    }
}
