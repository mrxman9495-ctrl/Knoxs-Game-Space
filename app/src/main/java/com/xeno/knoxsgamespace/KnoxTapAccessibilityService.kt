package com.xeno.knoxsgamespace

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent

class KnoxTapAccessibilityService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private var running = false
    private val prefs by lazy { getSharedPreferences("knox_tools", MODE_PRIVATE) }
    private val tapLoop = object : Runnable {
        override fun run() {
            if (!prefs.getBoolean("tap_enabled", false)) { running = false; return }
            val x = prefs.getInt("tap_x", 540).toFloat()
            val y = prefs.getInt("tap_y", 1200).toFloat()
            val interval = prefs.getInt("tap_interval", 500).coerceAtLeast(100).toLong()
            val path = Path().apply { moveTo(x, y) }
            val stroke = GestureDescription.StrokeDescription(path, 0, 55)
            val gesture = GestureDescription.Builder().addStroke(stroke).build()
            dispatchGesture(gesture, null, null)
            handler.postDelayed(this, interval)
        }
    }

    override fun onServiceConnected() { super.onServiceConnected(); syncState() }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) { syncState() }
    override fun onInterrupt() { stopLoop() }
    override fun onDestroy() { stopLoop(); super.onDestroy() }

    private fun syncState() {
        val enabled = prefs.getBoolean("tap_enabled", false) || prefs.getBoolean("macro_enabled", false)
        if (enabled && !running) { running = true; handler.post(tapLoop) }
        else if (!enabled && running) stopLoop()
    }
    private fun stopLoop() { running = false; handler.removeCallbacks(tapLoop) }
}