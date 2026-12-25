package com.xeno.knoxsgamespace.services

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import com.xeno.knoxsgamespace.data.MacroProfile
import com.xeno.knoxsgamespace.engine.MacroEngine

/**
 * Routes touch gestures through Android's AccessibilityService API.
 * The user must explicitly enable this service in Android Settings.
 */
class MacroAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: MacroAccessibilityService? = null
            private set
    }

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var macroEngine: MacroEngine
    private var playing = false

    override fun onServiceConnected() {
        super.onServiceConnected()
        macroEngine = MacroEngine(this, handler)
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // No window content is inspected.
    }

    override fun onInterrupt() {
        stopMacro()
    }

    override fun onDestroy() {
        stopMacro()
        if (instance === this) instance = null
        super.onDestroy()
    }

    fun dispatchTap(x: Int, y: Int, durationMs: Long = 60L): Boolean {
        if (instance !== this || !::macroEngine.isInitialized) return false
        val metrics = resources.displayMetrics
        val safeX = x.coerceIn(0, (metrics.widthPixels - 1).coerceAtLeast(0))
        val safeY = y.coerceIn(0, (metrics.heightPixels - 1).coerceAtLeast(0))
        val path = Path().apply { moveTo(safeX.toFloat(), safeY.toFloat()) }
        return dispatch(path, durationMs.coerceIn(20L, 1500L))
    }

    fun dispatchSwipe(
        x1: Int, y1: Int, x2: Int, y2: Int, durationMs: Long = 200L
    ): Boolean {
        if (instance !== this || !::macroEngine.isInitialized) return false
        val metrics = resources.displayMetrics
        val maxX = (metrics.widthPixels - 1).coerceAtLeast(0)
        val maxY = (metrics.heightPixels - 1).coerceAtLeast(0)
        val path = Path().apply {
            moveTo(x1.coerceIn(0, maxX).toFloat(), y1.coerceIn(0, maxY).toFloat())
            lineTo(x2.coerceIn(0, maxX).toFloat(), y2.coerceIn(0, maxY).toFloat())
        }
        return dispatch(path, durationMs.coerceIn(20L, 60_000L))
    }

    private fun dispatch(path: Path, durationMs: Long): Boolean {
        if (instance !== this || !::macroEngine.isInitialized) return false
        return try {
            val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs)
            val gesture = GestureDescription.Builder().addStroke(stroke).build()
            dispatchGesture(gesture, null, handler)
        } catch (_: Exception) {
            false
        }
    }

    fun playMacro(profile: MacroProfile): Boolean {
        if (playing || !::macroEngine.isInitialized || profile.events.isEmpty()) return false
        playing = true
        macroEngine.play(profile) { playing = false }
        return true
    }

    fun stopMacro() {
        if (::macroEngine.isInitialized) macroEngine.stop()
        playing = false
    }
}
