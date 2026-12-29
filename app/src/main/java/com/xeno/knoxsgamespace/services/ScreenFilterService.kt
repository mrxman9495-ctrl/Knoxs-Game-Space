package com.xeno.knoxsgamespace.services

import android.app.Notification
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.xeno.knoxsgamespace.core.Constants

/** A user-selected translucent screen tint. It does not read or alter game pixels. */
class ScreenFilterService : Service() {
    private var overlay: View? = null
    private var wm: WindowManager? = null

    override fun onCreate() {
        super.onCreate()
        startForeground(Constants.NOTIF_ID_PANEL + 8, notification())
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        val prefs = getSharedPreferences(Constants.PREFS, MODE_PRIVATE)
        val mode = prefs.getString("screen_filter_mode", "pure") ?: "pure"
        val tint = when (mode) {
            "hawkeye" -> 0x3320D8FF
            "light" -> 0x22FFE2B5
            "night" -> 0x44FF9B36
            "reverse" -> 0x332C1C8A
            "sharpen" -> 0x22333333
            "sketch" -> 0x44777777
            else -> 0x1100FF88
        }.toInt()
        val view = View(this).apply {
            setBackgroundColor(tint)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
        val params = WindowManager.LayoutParams(-1, -1, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.START }
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        try {
            wm?.addView(view, params)
            overlay = view
        } catch (_: Exception) { stopSelf() }
    }

    private fun notification(): Notification =
        NotificationCompat.Builder(this, Constants.CHANNEL_ID)
            .setContentTitle("KNOX'S GAME SPACE")
            .setContentText("Screen tint filter active")
            .setSmallIcon(android.R.drawable.ic_menu_gallery)
            .setOngoing(true).build()

    override fun onDestroy() {
        overlay?.let { try { wm?.removeView(it) } catch (_: Exception) { } }
        overlay = null
        super.onDestroy()
    }
    override fun onBind(intent: Intent?): IBinder? = null
}