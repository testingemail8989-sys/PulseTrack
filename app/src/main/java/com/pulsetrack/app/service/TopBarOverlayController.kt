package com.pulsetrack.app.service

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView
import com.pulsetrack.app.data.model.LiveNetworkSpeed
import com.pulsetrack.app.data.preferences.AppPreferences
import com.pulsetrack.app.data.preferences.TopBarAlignment
import com.pulsetrack.app.util.Formatters
import com.pulsetrack.app.util.PermissionHelper

class TopBarOverlayController(
    private val context: Context,
    private val preferences: AppPreferences
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private var overlayView: TextView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var lastSpeed = LiveNetworkSpeed()

    fun updateSpeed(speed: LiveNetworkSpeed) {
        lastSpeed = speed
        mainHandler.post {
            val shouldShow = preferences.liveNotificationEnabled.value &&
                PermissionHelper.hasOverlayPermission(context)

            if (!shouldShow) {
                hideInternal()
                return@post
            }

            ensureAttached()
            applyStyleAndPosition()

            val useBits = preferences.useBitsPerSec.value
            val dl = Formatters.formatSpeed(speed.downloadBytesPerSec, useBits)
            val ul = Formatters.formatSpeed(speed.uploadBytesPerSec, useBits)
            overlayView?.text = if (speed.isConnected) {
                "↓ $dl  ↑ $ul"
            } else {
                "Offline"
            }
        }
    }

    fun refreshLayout() {
        mainHandler.post {
            val shouldShow = preferences.liveNotificationEnabled.value &&
                PermissionHelper.hasOverlayPermission(context)
            if (!shouldShow) {
                hideInternal()
                return@post
            }
            ensureAttached()
            applyStyleAndPosition()
            updateSpeed(lastSpeed)
        }
    }

    fun hide() {
        mainHandler.post { hideInternal() }
    }

    private fun ensureAttached() {
        if (overlayView != null) return

        val tv = TextView(context).apply {
            setSingleLine(true)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setTextColor(Color.WHITE)
        }

        @Suppress("DEPRECATION")
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )

        runCatching {
            windowManager.addView(tv, params)
            overlayView = tv
            layoutParams = params
        }
    }

    private fun applyStyleAndPosition() {
        val tv = overlayView ?: return
        val params = layoutParams ?: return
        val density = context.resources.displayMetrics.density

        val alignment = preferences.topBarAlignment.value
        val xPx = if (alignment == TopBarAlignment.CENTER) {
            0
        } else {
            (preferences.topBarXOffsetDp.value * density).toInt()
        }
        val yPx = (preferences.topBarYOffsetDp.value * density).toInt()

        params.gravity = when (alignment) {
            TopBarAlignment.LEFT -> Gravity.TOP or Gravity.START
            TopBarAlignment.CENTER -> Gravity.TOP or Gravity.CENTER_HORIZONTAL
            TopBarAlignment.RIGHT -> Gravity.TOP or Gravity.END
        }
        params.x = xPx
        params.y = yPx

        val textSp = preferences.topBarTextSizeSp.value.toFloat()
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp)

        if (preferences.topBarPillBg.value) {
            val padH = (6 * density).toInt()
            val padV = (2 * density).toInt()
            tv.setPadding(padH, padV, padH, padV)
            tv.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT)
            tv.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 10f * density
                setColor(0xCC18202C.toInt())
            }
        } else {
            tv.setPadding(0, 0, 0, 0)
            tv.background = null
            tv.setShadowLayer(3f, 0f, 1f, 0xCC000000.toInt())
        }

        runCatching { windowManager.updateViewLayout(tv, params) }
    }

    private fun hideInternal() {
        val view = overlayView ?: return
        runCatching { windowManager.removeViewImmediate(view) }
        overlayView = null
        layoutParams = null
    }
}
