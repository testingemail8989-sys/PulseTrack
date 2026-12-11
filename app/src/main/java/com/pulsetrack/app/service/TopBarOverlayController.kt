package com.pulsetrack.app.service

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.pulsetrack.app.data.model.LiveNetworkSpeed
import com.pulsetrack.app.data.preferences.AppPreferences
import com.pulsetrack.app.data.preferences.SpeedUnitMode
import com.pulsetrack.app.data.preferences.TopBarAlignment
import com.pulsetrack.app.util.Formatters
import com.pulsetrack.app.util.PermissionHelper

class TopBarOverlayController(
    private val context: Context,
    private val preferences: AppPreferences
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var containerView: LinearLayout? = null
    private var downloadView: TextView? = null
    private var spacerView: View? = null
    private var uploadView: TextView? = null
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

            val justAttached = containerView == null
            ensureAttached()
            if (justAttached) {
                applyStyleAndPosition()
            }

            val unitMode = preferences.speedUnitMode.value
            if (speed.isConnected) {
                downloadView?.text = "↓ ${Formatters.formatSpeed(speed.downloadBytesPerSec, unitMode)}"
                uploadView?.text = "↑ ${Formatters.formatSpeed(speed.uploadBytesPerSec, unitMode)}"
            } else {
                downloadView?.text = "↓ --"
                uploadView?.text = "↑ --"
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
            // Re-attach so gravity/insets changes always apply cleanly at top edge on all OEMs
            hideInternal()
            val justAttached = containerView == null
            ensureAttached()
            if (justAttached) {
                applyStyleAndPosition()
            }
            updateSpeed(lastSpeed)
        }
    }

    fun hide() {
        mainHandler.post { hideInternal() }
    }

    private fun buildLayoutParams(): WindowManager.LayoutParams {
        val density = context.resources.displayMetrics.density
        val alignment = preferences.topBarAlignment.value
        val xPx = (preferences.topBarXOffsetDp.value * density).toInt()
        val yPx = (preferences.topBarYOffsetDp.value * density).toInt()

        @Suppress("DEPRECATION")
        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = when (alignment) {
                TopBarAlignment.LEFT -> Gravity.TOP or Gravity.START
                TopBarAlignment.CENTER -> Gravity.TOP or Gravity.CENTER_HORIZONTAL
                TopBarAlignment.RIGHT -> Gravity.TOP or Gravity.END
            }
            x = if (alignment == TopBarAlignment.CENTER) xPx else xPx.coerceAtLeast(0)
            y = yPx
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                fitInsetsTypes = 0
                fitInsetsSides = 0
            }
        }
    }

    private fun ensureAttached() {
        if (containerView != null) return

        val dl = createSpeedTextView()
        val gap = View(context)
        val ul = createSpeedTextView()

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(dl)
            addView(gap)
            addView(ul)
        }

        val params = buildLayoutParams()

        runCatching {
            windowManager.addView(root, params)
            containerView = root
            downloadView = dl
            spacerView = gap
            uploadView = ul
            layoutParams = params
        }
    }

    private fun createSpeedTextView(): TextView {
        return TextView(context).apply {
            setSingleLine(true)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            fontFeatureSettings = "tnum"
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
        }
    }

    private fun applyStyleAndPosition() {
        val root = containerView ?: return
        val dl = downloadView ?: return
        val gap = spacerView ?: return
        val ul = uploadView ?: return
        val params = layoutParams ?: return
        val density = context.resources.displayMetrics.density

        val alignment = preferences.topBarAlignment.value
        val xPx = (preferences.topBarXOffsetDp.value * density).toInt()
        val yPx = (preferences.topBarYOffsetDp.value * density).toInt()

        params.gravity = when (alignment) {
            TopBarAlignment.LEFT -> Gravity.TOP or Gravity.START
            TopBarAlignment.CENTER -> Gravity.TOP or Gravity.CENTER_HORIZONTAL
            TopBarAlignment.RIGHT -> Gravity.TOP or Gravity.END
        }
        params.x = if (alignment == TopBarAlignment.CENTER) xPx else xPx.coerceAtLeast(0)
        params.y = yPx

        val textSp = preferences.topBarTextSizeSp.value.toFloat()
        dl.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp)
        ul.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp)

        val usePillBg = preferences.topBarPillBg.value
        val padH = if (usePillBg) (6 * density).toInt() else (2 * density).toInt()
        val padV = if (usePillBg) (2 * density).toInt() else 0

        val fixedWidthPx = if (preferences.topBarFixedWidth.value) {
            val sample = when (preferences.speedUnitMode.value) {
                SpeedUnitMode.KBPS_MBPS, SpeedUnitMode.MBPS_ONLY -> "↓ 999.9 Mbps"
                else -> "↓ 999.9 KB/s"
            }
            dl.paint.measureText(sample).toInt() + padH * 2
        } else {
            LinearLayout.LayoutParams.WRAP_CONTENT
        }

        val dlLp = (dl.layoutParams as? LinearLayout.LayoutParams)
            ?: LinearLayout.LayoutParams(fixedWidthPx, LinearLayout.LayoutParams.WRAP_CONTENT)
        dlLp.width = fixedWidthPx
        dl.layoutParams = dlLp

        val ulLp = (ul.layoutParams as? LinearLayout.LayoutParams)
            ?: LinearLayout.LayoutParams(fixedWidthPx, LinearLayout.LayoutParams.WRAP_CONTENT)
        ulLp.width = fixedWidthPx
        ul.layoutParams = ulLp

        val gapPx = (preferences.topBarCameraGapDp.value * density).toInt()
        val gapLp = (gap.layoutParams as? LinearLayout.LayoutParams)
            ?: LinearLayout.LayoutParams(gapPx, 1)
        gapLp.width = gapPx
        gap.layoutParams = gapLp

        listOf(dl, ul).forEach { tv ->
            tv.setPadding(padH, padV, padH, padV)
            if (usePillBg) {
                tv.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT)
                tv.background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 10f * density
                    setColor(0xCC18202C.toInt())
                }
            } else {
                tv.background = null
                tv.setShadowLayer(3f, 0f, 1f, 0xCC000000.toInt())
            }
        }

        runCatching { windowManager.updateViewLayout(root, params) }
    }

    private fun hideInternal() {
        val view = containerView ?: return
        runCatching { windowManager.removeViewImmediate(view) }
        containerView = null
        downloadView = null
        spacerView = null
        uploadView = null
        layoutParams = null
    }
}
