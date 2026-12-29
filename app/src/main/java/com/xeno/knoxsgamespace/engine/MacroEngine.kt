package com.xeno.knoxsgamespace.engine

import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Handler
import com.xeno.knoxsgamespace.core.Constants
import com.xeno.knoxsgamespace.data.MacroEvent
import com.xeno.knoxsgamespace.data.MacroProfile
import com.xeno.knoxsgamespace.services.MacroAccessibilityService
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Sequential macro playback through the user-enabled Accessibility service.
 * A cancelled or rejected gesture stops playback instead of silently advancing.
 */
class MacroEngine(
    private val service: MacroAccessibilityService,
    private val handler: Handler
) {
    private var stopped = true
    private var generation = 0
    private var currentProfile: MacroProfile? = null
    private var currentIndex = 0
    private var iteration = 0
    private var onDone: (() -> Unit)? = null

    fun play(profile: MacroProfile, onComplete: () -> Unit) {
        if (!stopped || profile.events.isEmpty()) {
            onComplete()
            return
        }
        stopped = false
        generation++
        currentProfile = profile
        currentIndex = 0
        iteration = 1
        onDone = onComplete
        playNext(generation)
    }

    private fun playNext(token: Int) {
        if (stopped || token != generation) return
        val profile = currentProfile ?: return finish(token)

        if (currentIndex >= profile.events.size) {
            val maxRepeats = profile.repeatCount.coerceIn(1, Constants.MAX_REPEAT_COUNT)
            if (profile.loop || iteration < maxRepeats) {
                iteration++
                currentIndex = 0
            } else {
                finish(token)
                return
            }
        }

        val event = profile.events[currentIndex]
        dispatch(event, token) { success ->
            if (stopped || token != generation) return@dispatch
            if (!success) {
                finish(token)
                return@dispatch
            }
            currentIndex++
            val delay = event.delayAfterMs.coerceIn(0L, 60_000L)
            handler.postDelayed({ playNext(token) }, delay)
        }
    }

    private fun dispatch(event: MacroEvent, token: Int, result: (Boolean) -> Unit) {
        if (stopped || token != generation) return

        val path = Path()
        val duration = when (event.type.uppercase()) {
            "SWIPE" -> {
                path.moveTo(event.x1.toFloat(), event.y1.toFloat())
                path.lineTo(event.x2.toFloat(), event.y2.toFloat())
                event.durationMs.coerceIn(20L, 60_000L)
            }
            "HOLD" -> {
                path.moveTo(event.x1.toFloat(), event.y1.toFloat())
                event.durationMs.coerceIn(20L, 1500L)
            }
            else -> {
                path.moveTo(event.x1.toFloat(), event.y1.toFloat())
                event.durationMs.coerceIn(20L, 1500L)
            }
        }

        val gesture = try {
            GestureDescription.Builder()
                .addStroke(GestureDescription.StrokeDescription(path, 0L, duration))
                .build()
        } catch (_: Exception) {
            result(false)
            return
        }

        val completed = AtomicBoolean(false)
        fun finishGesture(success: Boolean) {
            if (completed.compareAndSet(false, true) && !stopped && token == generation) {
                result(success)
            }
        }

        try {
            val accepted = service.dispatchGesture(
                gesture,
                object : android.accessibilityservice.AccessibilityService.GestureResultCallback() {
                    override fun onCompleted(gestureDescription: GestureDescription?) {
                        finishGesture(true)
                    }

                    override fun onCancelled(gestureDescription: GestureDescription?) {
                        finishGesture(false)
                    }
                },
                handler
            )
            if (!accepted) finishGesture(false)
        } catch (_: Exception) {
            finishGesture(false)
        }
    }

    fun stop() {
        if (stopped && onDone == null) return
        generation++
        stopped = true
        handler.removeCallbacksAndMessages(null)
        finish(generation)
    }

    private fun finish(token: Int) {
        if (token != generation && !stopped) return
        stopped = true
        currentProfile = null
        currentIndex = 0
        iteration = 0
        val callback = onDone
        onDone = null
        callback?.invoke()
    }
}
