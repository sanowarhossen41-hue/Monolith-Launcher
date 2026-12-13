package com.monolith.launcher

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent

/**
 * Minimal AccessibilityService used to:
 * 1) Trigger GLOBAL_ACTION_LOCK_SCREEN on double-tap.
 * 2) Optionally provide a tiny top-right edge swipe handle over apps (no root)
 *    to pull down Monolith's Liquid Glass Control Center from anywhere.
 */
class ScreenLockService : AccessibilityService() {

    private var edgeHandleView: View? = null
    private var windowManager: WindowManager? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        windowManager = getSystemService(WINDOW_SERVICE) as? WindowManager
        if (edgeOverlayRequested) attachEdgeHandle()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally empty — never inspects screen content.
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        detachEdgeHandle()
        if (instance === this) instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        detachEdgeHandle()
        if (instance === this) instance = null
        super.onDestroy()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachEdgeHandle() {
        if (edgeHandleView != null || windowManager == null) return
        val density = resources.displayMetrics.density
        val widthPx = (20 * density).toInt().coerceAtLeast(24)
        val heightPx = (110 * density).toInt().coerceAtLeast(120)
        val topMarginPx = (48 * density).toInt()

        val handle = View(this).apply {
            var startY = 0f
            var triggered = false
            setOnTouchListener { _, ev ->
                when (ev.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        startY = ev.rawY
                        triggered = false
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        if (!triggered && ev.rawY - startY > 36 * density) {
                            triggered = true
                            val launch = Intent(this@ScreenLockService, MainActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                putExtra(EXTRA_OPEN_CONTROL_CENTER, true)
                            }
                            try {
                                startActivity(launch)
                            } catch (_: Throwable) {
                            }
                        }
                        true
                    }
                    else -> false
                }
            }
        }

        val params = WindowManager.LayoutParams(
            widthPx,
            heightPx,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            y = topMarginPx
        }

        try {
            windowManager?.addView(handle, params)
            edgeHandleView = handle
        } catch (_: Throwable) {
        }
    }

    private fun detachEdgeHandle() {
        val v = edgeHandleView ?: return
        edgeHandleView = null
        try {
            windowManager?.removeView(v)
        } catch (_: Throwable) {
        }
    }

    companion object {
        const val EXTRA_OPEN_CONTROL_CENTER = "open_control_center"

        @Volatile
        private var instance: ScreenLockService? = null

        @Volatile
        private var edgeOverlayRequested: Boolean = false

        fun isEnabled(): Boolean = instance != null

        fun setEdgeControlCenterEnabled(enabled: Boolean) {
            edgeOverlayRequested = enabled
            val svc = instance ?: return
            svc.mainExecutor.execute {
                if (enabled) svc.attachEdgeHandle() else svc.detachEdgeHandle()
            }
        }

        fun lockScreen(): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
            val service = instance ?: return false
            return try {
                service.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
            } catch (_: Throwable) {
                false
            }
        }

        fun takeScreenshot(): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
            val service = instance ?: return false
            return try {
                service.performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)
            } catch (_: Throwable) {
                false
            }
        }
    }
}
