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
 * Plays TAP, HOLD and SWIPE macro events through AccessibilityService.
 * A cancelled or rejected gesture stops the macro instead of advancing.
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
    private var pendingNext: Runnable? = null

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
        dispatch(profile.events[currentIndex], token)
    }

    private fun dispatch(event: MacroEvent, token: Int) {
        if (stopped || token != generation) return

        val path = Path()
        val duration = when (event.type.uppercase()) {
            "SWIPE" -> {
                path.moveTo(event.x1.toFloat(), event.y1.toFloat())
                path.lineTo(event.x2.toFloat(), event.y2.toFloat())
                event.durationMs.coerceIn(20L, 60_000L)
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
            fail(token)
            return
        }

        val completed = AtomicBoolean(false)
        try {
            val accepted = service.dispatchGesture(
                gesture,
                object : android.accessibilityservice.AccessibilityService.GestureResultCallback() {
                    override fun onCompleted(gestureDescription: GestureDescription?) {
                        if (completed.compareAndSet(false, true)) advance(event, token)
                    }
                    override fun onCancelled(gestureDescription: GestureDescription?) {
                        if (completed.compareAndSet(false, true)) fail(token)
                    }
                },
                handler
            )
            if (!accepted && completed.compareAndSet(false, true)) fail(token)
        } catch (_: Exception) {
            if (completed.compareAndSet(false, true)) fail(token)
        }
    }

    private fun advance(event: MacroEvent, token: Int) {
        if (stopped || token != generation) return
        currentIndex++
        pendingNext?.let(handler::removeCallbacks)
        val task = Runnable {
            pendingNext = null
            playNext(token)
        }
        pendingNext = task
        handler.postDelayed(task, event.delayAfterMs.coerceIn(0L, 60_000L))
    }

    fun stop() {
        if (stopped && onDone == null) return
        generation++
        stopped = true
        pendingNext?.let(handler::removeCallbacks)
        pendingNext = null
        clearState()
    }

    private fun fail(token: Int) {
        if (token != generation || stopped) return
        generation++
        stopped = true
        pendingNext?.let(handler::removeCallbacks)
        pendingNext = null
        clearState()
    }

    private fun finish(token: Int) {
        if (token != generation || stopped) return
        stopped = true
        pendingNext?.let(handler::removeCallbacks)
        pendingNext = null
        clearState()
    }

    private fun clearState() {
        currentProfile = null
        currentIndex = 0
        iteration = 0
        val callback = onDone
        onDone = null
        callback?.invoke()
    }
}
