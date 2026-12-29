package com.xeno.knoxsgamespace.services

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import com.xeno.knoxsgamespace.data.MacroProfile
import com.xeno.knoxsgamespace.engine.MacroEngine
import com.xeno.knoxsgamespace.core.Constants

/**
 * User-enabled Android Accessibility bridge for explicit KNOX gestures.
 * It does not inspect game windows or capture raw touches from other apps.
 */
class MacroAccessibilityService : AccessibilityService() {
    companion object {
        @Volatile
        var instance: MacroAccessibilityService? = null
            private set
    }

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var macroEngine: MacroEngine
    @Volatile private var playing = false

    override fun onServiceConnected() {
        super.onServiceConnected()
        macroEngine = MacroEngine(this, handler)
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally do not inspect window content or game input.
    }

    override fun onInterrupt() = stopMacro()

    override fun onDestroy() {
        stopMacro()
        if (instance === this) instance = null
        super.onDestroy()
    }

    fun dispatchTap(x: Int, y: Int, durationMs: Long = 60L): Boolean {
        val path = Path().apply { moveTo(x.toFloat(), y.toFloat()) }
        return dispatch(path, durationMs.coerceIn(20L, 1500L))
    }

    fun dispatchSwipe(
        x1: Int, y1: Int, x2: Int, y2: Int, durationMs: Long = 200L
    ): Boolean {
        val path = Path().apply {
            moveTo(x1.toFloat(), y1.toFloat())
            lineTo(x2.toFloat(), y2.toFloat())
        }
        return dispatch(path, durationMs.coerceIn(20L, 60_000L))
    }

    /** Dispatch multiple touch points as one Android gesture (multi-touch). */
    fun dispatchSimultaneousTaps(points: List<Triple<Int, Int, Long>>): Boolean {
        if (instance !== this || !::macroEngine.isInitialized || points.isEmpty()) return false
        val builder = GestureDescription.Builder()
        points.take(10).forEach { (x, y, duration) ->
            val path = Path().apply { moveTo(x.toFloat(), y.toFloat()) }
            builder.addStroke(
                GestureDescription.StrokeDescription(path, 0L, duration.coerceIn(20L, 1500L))
            )
        }
        val accepted = try { dispatchGesture(builder.build(), null, handler) } catch (_: Exception) { false }
        if (accepted) {
            try {
                val prefs = getSharedPreferences(Constants.PREFS, MODE_PRIVATE)
                val count = points.take(10).size
                prefs.edit().putInt(
                    "knox_gesture_count",
                    (prefs.getInt("knox_gesture_count", 0) + count).coerceAtMost(Int.MAX_VALUE - 1)
                ).apply()
            } catch (_: Exception) { }
        }
        return accepted
    }

    private fun dispatch(path: Path, durationMs: Long): Boolean {
        if (instance !== this || !::macroEngine.isInitialized) return false
        val accepted = try {
            val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs)
            val gesture = GestureDescription.Builder().addStroke(stroke).build()
            dispatchGesture(gesture, null, handler)
        } catch (_: Exception) { false }

        // Count only gestures Android accepted for dispatch.
        if (accepted) {
            try {
                val prefs = getSharedPreferences(Constants.PREFS, MODE_PRIVATE)
                prefs.edit().putInt(
                    "knox_gesture_count",
                    (prefs.getInt("knox_gesture_count", 0) + 1).coerceAtMost(Int.MAX_VALUE - 1)
                ).apply()
            } catch (_: Exception) { }
        }
        return accepted
    }

    fun playMacro(profile: MacroProfile): Boolean {
        if (playing || instance !== this || !::macroEngine.isInitialized || profile.events.isEmpty()) return false
        playing = true
        macroEngine.play(profile) { playing = false }
        return true
    }

    fun stopMacro() {
        if (::macroEngine.isInitialized) macroEngine.stop()
        playing = false
    }
}
