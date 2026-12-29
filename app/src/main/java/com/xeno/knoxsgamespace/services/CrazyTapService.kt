package com.xeno.knoxsgamespace.services

import android.app.Notification
import android.app.Service
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.xeno.knoxsgamespace.core.Constants

/**
 * Crazy Tap — automatic tapping at a fixed screen coordinate.
 *
 * TRUTH: Tapping another app requires the AccessibilityService
 * (dispatchGesture). A normal service cannot inject raw MotionEvents.
 * This service drives MacroAccessibilityService through its active instance
 * and a repeating main-thread Handler.
 *
 * Reads tap target, interval, and count from SharedPreferences.
 */
class CrazyTapService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    @Volatile private var running = false
    private var remaining = 0 // 0 = infinite

    private var tapX = 0
    private var tapY = 0
    private var intervalMs = 100L

    private val runnable = object : Runnable {
        override fun run() {
            if (!running) return

            val accessibility = MacroAccessibilityService.instance
            if (accessibility == null) {
                // Accessibility service is not enabled or connected.
                stopSelf()
                return
            }

            val accepted = try {
                accessibility.dispatchTap(tapX, tapY, 40L)
            } catch (_: Exception) {
                false
            }
            if (!accepted) {
                // Do not consume a finite tap count when Android rejects the gesture.
                stopSelf()
                return
            }

            if (remaining > 0) {
                remaining--
                if (remaining == 0) {
                    stopSelf()
                    return
                }
            }

            if (running) handler.postDelayed(this, intervalMs)
        }
    }

    override fun onCreate() {
        super.onCreate()
        startForeground(Constants.NOTIF_ID_TAP, buildNotification())

        val prefs = getSharedPreferences(Constants.PREFS, MODE_PRIVATE)
        val metrics = resources.displayMetrics
        tapX = prefs.getInt("tap_x", 500).coerceIn(0, (metrics.widthPixels - 1).coerceAtLeast(0))
        tapY = prefs.getInt("tap_y", 500).coerceIn(0, (metrics.heightPixels - 1).coerceAtLeast(0))
        intervalMs = prefs.getLong("tap_interval", 100L).coerceIn(20L, 60_000L)
        remaining = prefs.getInt("tap_count", 0).coerceAtLeast(0)

        if (MacroAccessibilityService.instance == null) {
            stopSelf()
            return
        }
        running = true
        handler.post(runnable)
    }

    private fun buildNotification(): Notification {
        return NotificationCompat.Builder(this, Constants.CHANNEL_ID)
            .setContentTitle("KNOX'S GAME SPACE")
            .setContentText("Crazy Tap running")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        running = false
        handler.removeCallbacks(runnable)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
