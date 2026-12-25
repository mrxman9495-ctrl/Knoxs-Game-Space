package com.xeno.knoxsgamespace.engine

import android.os.Handler
import com.xeno.knoxsgamespace.core.Constants
import com.xeno.knoxsgamespace.data.MacroProfile
import com.xeno.knoxsgamespace.services.MacroAccessibilityService

/**
 * Plays saved touch macros through Android AccessibilityService gestures.
 * This does not generate hardware key events or bypass game anti-cheat.
 */
class MacroEngine(
    private val accessibilityService: MacroAccessibilityService,
    private val handler: Handler
) {
    private var playing = false
    private var generation = 0
    private var onFinished: (() -> Unit)? = null
    private var eventIndex = 0
    private var completedLoops = 0
    private var profile: MacroProfile? = null

    fun play(profile: MacroProfile, onComplete: () -> Unit = {}) {
        if (playing || profile.events.isEmpty()) {
            onComplete()
            return
        }

        this.profile = profile
        this.onFinished = onComplete
        eventIndex = 0
        completedLoops = 0
        playing = true
        generation++
        scheduleNext(generation, 0L)
    }

    private fun scheduleNext(token: Int, delayMs: Long) {
        handler.postDelayed({
            if (!playing || token != generation) return@postDelayed
            val current = profile ?: return@postDelayed finish()
            if (eventIndex >= current.events.size) {
                completedLoops++
                val shouldRepeat = current.loop ||
                    completedLoops < current.repeatCount.coerceIn(1, Constants.MAX_REPEAT_COUNT)
                if (!shouldRepeat) return@postDelayed finish()
                eventIndex = 0
            }

            val event = current.events[eventIndex]
            val accepted = when (event.type.uppercase()) {
                "SWIPE" -> accessibilityService.dispatchSwipe(
                    event.x1, event.y1, event.x2, event.y2,
                    event.durationMs.coerceIn(20L, 60_000L)
                )
                "HOLD" -> accessibilityService.dispatchTap(
                    event.x1, event.y1, event.durationMs.coerceIn(20L, 1500L)
                )
                else -> accessibilityService.dispatchTap(
                    event.x1, event.y1, event.durationMs.coerceIn(20L, 1500L)
                )
            }

            eventIndex++
            // If Android rejects a gesture, continue the macro sequence;
            // the AccessibilityService reports acceptance asynchronously.
            scheduleNext(token, event.delayAfterMs.coerceIn(0L, 60_000L))
        }, delayMs.coerceIn(0L, 60_000L))
    }

    fun stop() {
        if (!playing) return
        generation++
        playing = false
        handler.removeCallbacksAndMessages(null)
        finish()
    }

    private fun finish() {
        if (!playing && onFinished == null) return
        playing = false
        profile = null
        eventIndex = 0
        completedLoops = 0
        val callback = onFinished
        onFinished = null
        callback?.invoke()
    }
}
