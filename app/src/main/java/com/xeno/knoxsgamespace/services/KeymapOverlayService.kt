package com.xeno.knoxsgamespace.services

import android.app.Notification
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.xeno.knoxsgamespace.core.Constants
import com.xeno.knoxsgamespace.data.KeymapButton
import com.xeno.knoxsgamespace.data.KeymapProfile
import com.xeno.knoxsgamespace.data.KeymapSerializer

/**
 * Renders the active keymap profile as floating buttons.
 *
 * Button actions are delivered through MacroAccessibilityService, which must
 * be enabled by the user. Android does not let an ordinary overlay service
 * inject input into another app directly.
 *
 * Coordinates in KeymapButton are screen pixels. The button size is dp.
 * "tap", "hold" and "repeat" are supported. "hardware" remains a reserved
 * target and is not injected by this service.
 */
class KeymapOverlayService : Service() {

    private lateinit var wm: WindowManager
    private val addedViews = mutableListOf<View>()
    private val handler = Handler(Looper.getMainLooper())
    private var destroyed = false

    override fun onCreate() {
        super.onCreate()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
            !Settings.canDrawOverlays(this)
        ) {
            stopSelf()
            return
        }

        try {
            startForeground(Constants.NOTIF_ID_KEYMAP, buildNotification())
            wm = getSystemService(WINDOW_SERVICE) as WindowManager
            renderActiveProfile()
        } catch (_: Exception) {
            stopSelf()
        }
    }

    private fun renderActiveProfile() {
        val prefs = getSharedPreferences(Constants.PREFS, MODE_PRIVATE)
        val raw = prefs.getString(Constants.KEY_KEYMAP_PROFILES, "") ?: ""
        val profiles = KeymapSerializer.deserialize(raw)
        val activeName = prefs.getString(Constants.KEY_ACTIVE_PROFILE, "") ?: ""
        val active = profiles.firstOrNull { it.name == activeName }
            ?: profiles.firstOrNull()

        if (active == null || active.buttons.isEmpty()) {
            stopSelf()
            return
        }

        active.buttons.forEach { button ->
            addButton(button)
        }

        if (addedViews.isEmpty()) stopSelf()
    }

    private fun addButton(button: KeymapButton) {
        val size = dp(button.size.coerceIn(36, 160))
        val view = TextView(this).apply {
            text = button.label.ifBlank { "A" }
            textSize = 15f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(4), dp(4), dp(4))
            setBackgroundColor(0xDD173A2B.toInt())
            contentDescription = "Keymap button ${button.label}"
        }

        val params = WindowManager.LayoutParams(
            size,
            size,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = button.x.coerceAtLeast(0)
            y = button.y.coerceAtLeast(0)
        }

        var downAt = 0L
        var repeatRunnable: Runnable? = null

        view.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downAt = System.currentTimeMillis()
                    if (button.target == "tap" && button.type == "repeat") {
                        val task = object : Runnable {
                            override fun run() {
                                if (destroyed) return
                                dispatch(button, 40L)
                                handler.postDelayed(this, button.repeatMs.coerceAtLeast(10L))
                            }
                        }
                        repeatRunnable = task
                        handler.post(task)
                    }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    repeatRunnable?.let(handler::removeCallbacks)
                    repeatRunnable = null

                    if (button.target == "tap") {
                        when (button.type) {
                            "hold" -> {
                                val held = (System.currentTimeMillis() - downAt)
                                    .coerceIn(100L, 2000L)
                                dispatch(button, held)
                            }
                            "repeat" -> Unit // Repeating taps stop on release.
                            else -> dispatch(button, 40L)
                        }
                    }
                    true
                }

                MotionEvent.ACTION_CANCEL -> {
                    repeatRunnable?.let(handler::removeCallbacks)
                    repeatRunnable = null
                    true
                }

                else -> true
            }
        }

        try {
            wm.addView(view, params)
            addedViews.add(view)
        } catch (_: Exception) {
            // Keep rendering the remaining buttons if one overlay cannot be added.
        }
    }

    private fun dispatch(button: KeymapButton, durationMs: Long) {
        if (button.target != "tap") return
        try {
            MacroAccessibilityService.instance?.dispatchTap(
                button.x,
                button.y,
                durationMs.coerceIn(40L, 2000L)
            )
        } catch (_: Exception) {
            // Accessibility may be disabled or may disconnect while the overlay is active.
        }
    }

    private fun buildNotification(): Notification =
        NotificationCompat.Builder(this, Constants.CHANNEL_ID)
            .setContentTitle("KNOX'S GAME SPACE")
            .setContentText("Keymap overlay active")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setOngoing(true)
            .build()

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt().coerceAtLeast(1)

    override fun onDestroy() {
        destroyed = true
        handler.removeCallbacksAndMessages(null)
        addedViews.forEach { overlay ->
            try {
                if (::wm.isInitialized) wm.removeView(overlay)
            } catch (_: Exception) {
                // View may already have been detached by the system.
            }
        }
        addedViews.clear()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
