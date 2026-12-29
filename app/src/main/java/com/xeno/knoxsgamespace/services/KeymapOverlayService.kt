package com.xeno.knoxsgamespace.services

import android.app.Notification
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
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
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.xeno.knoxsgamespace.core.Constants
import com.xeno.knoxsgamespace.data.KeymapButton
import com.xeno.knoxsgamespace.data.KeymapProfile
import com.xeno.knoxsgamespace.data.KeymapSerializer

/**
 * Draggable on-screen keymap controls.
 * Stored x/y are the intended gesture centre in physical display pixels.
 * Android Accessibility must be enabled to deliver gestures to the active app.
 */
class KeymapOverlayService : Service() {
    private lateinit var wm: WindowManager
    private val addedViews = mutableListOf<View>()
    private val handler = Handler(Looper.getMainLooper())
    private var destroyed = false
    private data class PendingTap(val x: Int, val y: Int, val durationMs: Long)
    private val activePresses = mutableMapOf<String, PendingTap>()
    private val completedPresses = mutableListOf<PendingTap>()

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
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
        val profiles = KeymapSerializer.deserialize(prefs.getString(Constants.KEY_KEYMAP_PROFILES, "").orEmpty())
        val activeName = prefs.getString(Constants.KEY_ACTIVE_PROFILE, "").orEmpty()
        val active = profiles.firstOrNull { it.name == activeName } ?: profiles.firstOrNull()
        if (active != null && active.name != activeName) {
            prefs.edit().putString(Constants.KEY_ACTIVE_PROFILE, active.name).apply()
        }
        if (active == null || active.buttons.isEmpty()) {
            Toast.makeText(this, "Create a keymap layout first", Toast.LENGTH_SHORT).show()
            stopSelf()
            return
        }
        if (MacroAccessibilityService.instance == null) {
            Toast.makeText(this, "Enable KNOX Accessibility before using keymap gestures", Toast.LENGTH_LONG).show()
        }
        active.buttons.forEach(::addButton)
        if (addedViews.isEmpty()) stopSelf()
    }

    private fun addButton(button: KeymapButton) {
        val sizeDp = button.size.coerceIn(36, 160)
        val sizePx = dp(sizeDp)
        val display = resources.displayMetrics
        var centerX = button.x.coerceIn((sizePx / 2).coerceAtMost(display.widthPixels / 2), (display.widthPixels - sizePx / 2).coerceAtLeast(0))
        var centerY = button.y.coerceIn((sizePx / 2).coerceAtMost(display.heightPixels / 2), (display.heightPixels - sizePx / 2).coerceAtLeast(0))
        val view = TextView(this).apply {
            text = button.label.ifBlank { "A" }
            textSize = 15f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(4), dp(4), dp(4))
            setBackgroundColor(0xDD173A2B.toInt())
            contentDescription = "Draggable keymap button ${button.label}"
        }
        val params = WindowManager.LayoutParams(
            sizePx, sizePx,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (centerX - sizePx / 2).coerceIn(0, (display.widthPixels - sizePx).coerceAtLeast(0))
            y = (centerY - sizePx / 2).coerceIn(0, (display.heightPixels - sizePx).coerceAtLeast(0))
        }

        centerX = params.x + sizePx / 2
        centerY = params.y + sizePx / 2

        var downAt = 0L
        var startRawX = 0f
        var startRawY = 0f
        var startWindowX = 0
        var startWindowY = 0
        var dragging = false
        var repeatFired = false
        var repeatRunnable: Runnable? = null

        fun stopRepeating() {
            repeatRunnable?.let(handler::removeCallbacks)
            repeatRunnable = null
        }

        view.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downAt = event.eventTime
                    startRawX = event.rawX
                    startRawY = event.rawY
                    startWindowX = params.x
                    startWindowY = params.y
                    dragging = false
                    repeatFired = false
                    if (button.target == "tap" && button.type != "repeat") {
                        synchronized(activePresses) {
                            activePresses[button.id] = PendingTap(centerX, centerY, 55L)
                        }
                    }
                    if (button.target == "tap" && button.type == "repeat") {
                        val task = object : Runnable {
                            override fun run() {
                                if (destroyed || dragging) return
                                val service = MacroAccessibilityService.instance
                                if (service?.dispatchTap(centerX, centerY, 40L) == true) repeatFired = true
                                handler.postDelayed(this, button.repeatMs.coerceIn(40L, 5000L))
                            }
                        }
                        repeatRunnable = task
                        handler.postDelayed(task, button.repeatMs.coerceIn(40L, 5000L))
                    }
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - startRawX).toInt()
                    val dy = (event.rawY - startRawY).toInt()
                    if (!dragging && (kotlin.math.abs(dx) > dp(8) || kotlin.math.abs(dy) > dp(8))) {
                        dragging = true
                        stopRepeating()
                    }
                    if (dragging) {
                        params.x = (startWindowX + dx).coerceIn(0, (display.widthPixels - sizePx).coerceAtLeast(0))
                        params.y = (startWindowY + dy).coerceIn(0, (display.heightPixels - sizePx).coerceAtLeast(0))
                        centerX = params.x + sizePx / 2
                        centerY = params.y + sizePx / 2
                        try { wm.updateViewLayout(view, params) } catch (_: Exception) { }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    stopRepeating()
                    if (dragging) {
                        persistPosition(button.id, centerX, centerY)
                        finishPress(button.id, null)
                    } else if (button.target == "tap") {
                        val duration = if (button.type == "hold")
                            (event.eventTime - downAt).coerceIn(100L, 2000L) else 55L
                        if (button.type == "repeat") {
                            if (!repeatFired) {
                                val accepted = MacroAccessibilityService.instance?.dispatchTap(centerX, centerY, duration) == true
                                if (!accepted) Toast.makeText(this, "Enable KNOX Accessibility to send gestures", Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            finishPress(button.id, PendingTap(centerX, centerY, duration))
                        }
                    }
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    stopRepeating()
                    finishPress(button.id, null)
                    true
                }
                else -> true
            }
        }

        try {
            wm.addView(view, params)
            addedViews.add(view)
        } catch (_: Exception) {
            // Continue rendering the other controls if one view cannot be attached.
        }
    }

    /**
     * Coalesces overlapping button presses into one multi-stroke Accessibility gesture.
     * This lets two or more keymap controls be pressed together instead of cancelling
     * the previous gesture with a second dispatchGesture() call.
     */
    private fun finishPress(buttonId: String, tap: PendingTap?) {
        val batch: List<PendingTap>
        synchronized(activePresses) {
            activePresses.remove(buttonId)
            if (tap != null) completedPresses.add(tap)
            if (activePresses.isNotEmpty()) return
            batch = completedPresses.toList()
            completedPresses.clear()
        }
        if (batch.isNotEmpty()) {
            val accepted = MacroAccessibilityService.instance?.dispatchSimultaneousTaps(
                batch.map { Triple(it.x, it.y, it.durationMs) }
            ) == true
            if (!accepted) Toast.makeText(this, "Enable KNOX Accessibility to send gestures", Toast.LENGTH_SHORT).show()
        }
    }

    private fun persistPosition(buttonId: String, x: Int, y: Int) {
        try {
            val prefs = getSharedPreferences(Constants.PREFS, MODE_PRIVATE)
            val raw = prefs.getString(Constants.KEY_KEYMAP_PROFILES, "").orEmpty()
            val activeName = prefs.getString(Constants.KEY_ACTIVE_PROFILE, "").orEmpty()
            val profiles = KeymapSerializer.deserialize(raw).map { profile ->
                if (profile.name != activeName) profile
                else profile.copy(buttons = profile.buttons.map { button ->
                    if (button.id == buttonId) button.copy(x = x, y = y) else button
                })
            }
            prefs.edit().putString(Constants.KEY_KEYMAP_PROFILES, KeymapSerializer.serialize(profiles)).apply()
        } catch (_: Exception) {
            Toast.makeText(this, "Could not save button position", Toast.LENGTH_SHORT).show()
        }
    }

    private fun buildNotification(): Notification =
        NotificationCompat.Builder(this, Constants.CHANNEL_ID)
            .setContentTitle("KNOX'S GAME SPACE")
            .setContentText("Draggable keymap overlay active")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setOngoing(true)
            .build()

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt().coerceAtLeast(1)

    override fun onDestroy() {
        destroyed = true
        handler.removeCallbacksAndMessages(null)
        addedViews.forEach { view ->
            try { if (::wm.isInitialized) wm.removeView(view) } catch (_: Exception) { }
        }
        addedViews.clear()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
