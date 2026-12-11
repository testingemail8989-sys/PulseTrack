package com.pulsetrack.app.data.engine

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.SystemClock
import android.telephony.TelephonyManager
import com.pulsetrack.app.data.model.ActiveNetworkType
import com.pulsetrack.app.data.model.LiveNetworkSpeed
import com.pulsetrack.app.data.preferences.AppPreferences
import com.pulsetrack.app.util.PermissionHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class NetworkMonitorEngine(
    private val context: Context,
    private val preferences: AppPreferences
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val _liveSpeed = MutableStateFlow(LiveNetworkSpeed())
    val liveSpeed: StateFlow<LiveNetworkSpeed> = _liveSpeed.asStateFlow()

    private val _connectedSessionBytes = MutableStateFlow(0L)
    val connectedSessionBytes: StateFlow<Long> = _connectedSessionBytes.asStateFlow()

    private var tickerJob: Job? = null
    private var callbackRegistered = false
    private var activeNetworkKey: String = "none"

    private var lastRxBytes: Long = TrafficStats.UNSUPPORTED.toLong()
    private var lastTxBytes: Long = TrafficStats.UNSUPPORTED.toLong()
    private var lastElapsedMs: Long = 0L

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            refreshNetworkMetadata()
        }

        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
            refreshNetworkMetadata(caps)
        }

        override fun onLost(network: Network) {
            refreshNetworkMetadata()
        }
    }

    fun startMonitoring() {
        if (!callbackRegistered) {
            runCatching {
                connectivityManager.registerDefaultNetworkCallback(networkCallback)
                callbackRegistered = true
            }
        }
        refreshNetworkMetadata()
        if (tickerJob?.isActive == true) return

        lastRxBytes = safeTotalRx()
        lastTxBytes = safeTotalTx()
        lastElapsedMs = SystemClock.elapsedRealtime()

        tickerJob = scope.launch {
            while (isActive) {
                delay(1_000L)
                sampleOnce()
            }
        }
    }

    fun stopMonitoring() {
        tickerJob?.cancel()
        tickerJob = null
    }

    fun release() {
        stopMonitoring()
        if (callbackRegistered) {
            runCatching { connectivityManager.unregisterNetworkCallback(networkCallback) }
            callbackRegistered = false
        }
    }

    fun refreshNetworkMetadata(knownCaps: NetworkCapabilities? = null) {
        val activeNetwork = connectivityManager.activeNetwork
        val caps = knownCaps ?: activeNetwork?.let { connectivityManager.getNetworkCapabilities(it) }

        val info = resolveNetworkIdentity(caps)
        if (info.key != activeNetworkKey) {
            activeNetworkKey = info.key
            _connectedSessionBytes.value = 0L
        }

        val current = _liveSpeed.value
        _liveSpeed.value = current.copy(
            networkType = info.type,
            networkName = info.displayName,
            networkKey = info.key,
            isConnected = info.type != ActiveNetworkType.NONE,
            linkSpeedMbps = info.linkSpeedMbps
        )
    }

    private fun sampleOnce() {
        val nowElapsed = SystemClock.elapsedRealtime()
        val nowRx = safeTotalRx()
        val nowTx = safeTotalTx()

        val dtMs = (nowElapsed - lastElapsedMs).coerceAtLeast(1L)
        val rxDelta = if (lastRxBytes >= 0L && nowRx >= lastRxBytes) nowRx - lastRxBytes else 0L
        val txDelta = if (lastTxBytes >= 0L && nowTx >= lastTxBytes) nowTx - lastTxBytes else 0L

        lastRxBytes = nowRx
        lastTxBytes = nowTx
        lastElapsedMs = nowElapsed

        val dlPerSec = (rxDelta * 1000L) / dtMs
        val ulPerSec = (txDelta * 1000L) / dtMs

        val currentInfo = resolveNetworkIdentity(
            connectivityManager.activeNetwork?.let { connectivityManager.getNetworkCapabilities(it) }
        )

        if (currentInfo.key != activeNetworkKey) {
            activeNetworkKey = currentInfo.key
            _connectedSessionBytes.value = 0L
        }

        if (currentInfo.type != ActiveNetworkType.NONE && (rxDelta > 0L || txDelta > 0L)) {
            _connectedSessionBytes.value += (rxDelta + txDelta)
            preferences.recordNetworkTraffic(
                networkKey = currentInfo.key,
                displayName = currentInfo.displayName,
                networkType = currentInfo.type,
                rxDelta = rxDelta,
                txDelta = txDelta
            )
        }

        _liveSpeed.value = LiveNetworkSpeed(
            downloadBytesPerSec = if (currentInfo.type == ActiveNetworkType.NONE) 0L else dlPerSec,
            uploadBytesPerSec = if (currentInfo.type == ActiveNetworkType.NONE) 0L else ulPerSec,
            networkType = currentInfo.type,
            networkName = currentInfo.displayName,
            networkKey = currentInfo.key,
            isConnected = currentInfo.type != ActiveNetworkType.NONE,
            linkSpeedMbps = currentInfo.linkSpeedMbps,
            sampledAtMs = System.currentTimeMillis()
        )
    }

    private data class NetworkIdentity(
        val type: ActiveNetworkType,
        val displayName: String,
        val key: String,
        val linkSpeedMbps: Int?
    )

    private fun resolveNetworkIdentity(caps: NetworkCapabilities?): NetworkIdentity {
        if (caps == null || !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
            return NetworkIdentity(ActiveNetworkType.NONE, "Offline", "none", null)
        }

        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> {
                val wifiInfo = extractWifiInfo(caps)
                val rawSsid = wifiInfo?.ssid
                    ?.removePrefix("\"")
                    ?.removeSuffix("\"")
                    ?.takeIf { it.isNotBlank() && it != "<unknown ssid>" }
                val displayName = rawSsid ?: if (PermissionHelper.hasWifiNamePermission(context)) {
                    "Wi-Fi Network"
                } else {
                    "Wi-Fi (Connected)"
                }
                val key = if (rawSsid != null) "wifi:$rawSsid" else "wifi:default"
                val speed = wifiInfo?.linkSpeed?.takeIf { it > 0 }
                NetworkIdentity(ActiveNetworkType.WIFI, displayName, key, speed)
            }

            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> {
                val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
                val carrier = tm?.networkOperatorName?.takeIf { it.isNotBlank() } ?: "Mobile Data"
                val key = "mobile:${carrier.lowercase()}"
                NetworkIdentity(ActiveNetworkType.MOBILE, carrier, key, null)
            }

            else -> {
                NetworkIdentity(ActiveNetworkType.WIFI, "Connected Network", "other:default", null)
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun extractWifiInfo(caps: NetworkCapabilities): WifiInfo? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val transport = caps.transportInfo as? WifiInfo
            if (transport != null) return transport
        }
        val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        return runCatching { wm?.connectionInfo }.getOrNull()
    }

    private fun safeTotalRx(): Long {
        val v = TrafficStats.getTotalRxBytes()
        return if (v == TrafficStats.UNSUPPORTED.toLong()) 0L else v
    }

    private fun safeTotalTx(): Long {
        val v = TrafficStats.getTotalTxBytes()
        return if (v == TrafficStats.UNSUPPORTED.toLong()) 0L else v
    }
}
