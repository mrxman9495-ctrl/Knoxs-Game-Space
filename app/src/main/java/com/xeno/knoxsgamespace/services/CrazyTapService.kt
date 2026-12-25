package com.xeno.knoxsgamespace.services

import android.app.Notification
import android.app.Service
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.xeno.knoxsgamespace.core.Constants

class CrazyTapService : Service() {

    companion object {
        @Volatile var isRunning: Boolean = false
            private set
    }

    private val handler = Handler(Looper.getMainLooper())
    @Volatile private var running = false
    private var remaining = 0
    private var accessibilityWaits = 0
    private var tapX = 0
    private var tapY = 0
    private var intervalMs = 100L

    private val runnable = object : Runnable {
        override fun run() {
            if (!running) return
            val accessibility = MacroAccessibilityService.instance
            if (accessibility == null) {
                accessibilityWaits++
                if (accessibilityWaits <= 20) handler.postDelayed(this, 500L)
                else stopSelf()
                return
            }

            accessibilityWaits = 0
            if (!accessibility.dispatchTap(tapX, tapY, 30L)) {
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
        isRunning = true
        startForeground(Constants.NOTIF_ID_TAP, buildNotification())
        val prefs = getSharedPreferences(Constants.PREFS, MODE_PRIVATE)
        tapX = prefs.getInt("tap_x", 500).coerceAtLeast(0)
        tapY = prefs.getInt("tap_y", 500).coerceAtLeast(0)
        intervalMs = prefs.getLong("tap_interval", 100L).coerceIn(50L, 60_000L)
        remaining = prefs.getInt("tap_count", 0).coerceAtLeast(0)
        running = true
        handler.post(runnable)
    }

    private fun buildNotification(): Notification =
        NotificationCompat.Builder(this, Constants.CHANNEL_ID)
            .setContentTitle("KNOX'S GAME SPACE")
            .setContentText("Crazy Tap running")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setOngoing(true)
            .build()

    override fun onDestroy() {
        running = false
        isRunning = false
        handler.removeCallbacks(runnable)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
