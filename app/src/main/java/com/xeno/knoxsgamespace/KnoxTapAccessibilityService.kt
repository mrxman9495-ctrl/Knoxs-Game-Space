package com.xeno.knoxsgamespace

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

class KnoxTapAccessibilityService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private var running = false
    private val prefs by lazy { getSharedPreferences("knox_tools", MODE_PRIVATE) }
    private val tapLoop = object : Runnable {
        override fun run() {
            val tapEnabled = prefs.getBoolean("tap_enabled", false)
            val macroEnabled = prefs.getBoolean("macro_enabled", false)
            if (!tapEnabled && !macroEnabled) { running = false; return }
            val interval = prefs.getInt("tap_interval", 500).coerceAtLeast(100).toLong()
            val points = if (macroEnabled) {
                prefs.getString("macro_points", "540,1200;600,900;400,1000").orEmpty()
                    .split(";").mapNotNull { item ->
                        val pair = item.trim().split(",")
                        if (pair.size != 2) null else {
                            val px = pair[0].trim().toFloatOrNull()
                            val py = pair[1].trim().toFloatOrNull()
                            if (px == null || py == null || px < 0 || py < 0) null else px to py
                        }
                    }.take(30)
            } else listOf(prefs.getInt("tap_x", 540).toFloat() to prefs.getInt("tap_y", 1200).toFloat())
            if (points.isEmpty()) {
                prefs.edit().putBoolean("macro_enabled", false).apply()
                running = false
                return
            }
            val index = prefs.getInt("macro_index", 0) % points.size
            val point = points[index]
            prefs.edit().putInt("macro_index", (index + 1) % points.size).apply()
            val path = Path().apply { moveTo(point.first, point.second) }
            val stroke = GestureDescription.StrokeDescription(path, 0, 55)
            dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
            handler.postDelayed(this, interval)
        }
    }

    override fun onServiceConnected() { super.onServiceConnected(); syncState() }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) { syncState() }
    override fun onInterrupt() { stopLoop() }
    override fun onDestroy() { stopLoop(); super.onDestroy() }


    // Optional hardware-key mapping: Volume Up triggers one saved on-screen tap.
    // It is only active after the user explicitly enables it in the app.
    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (!prefs.getBoolean("keymap_enabled", false)) return super.onKeyEvent(event)
        val mappedKey = prefs.getInt("keymap_key", KeyEvent.KEYCODE_VOLUME_UP)
        if (event.keyCode != mappedKey) return super.onKeyEvent(event)
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            val x = prefs.getInt("keymap_x", 540).toFloat()
            val y = prefs.getInt("keymap_y", 1200).toFloat()
            val path = Path().apply { moveTo(x, y) }
            val stroke = GestureDescription.StrokeDescription(path, 0, 55)
            dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
        }
        return true
    }

    private fun syncState() {
        val enabled = prefs.getBoolean("tap_enabled", false) || prefs.getBoolean("macro_enabled", false)
        if (enabled && !running) { running = true; handler.post(tapLoop) }
        else if (!enabled && running) stopLoop()
    }
    private fun stopLoop() { running = false; handler.removeCallbacks(tapLoop) }
}
