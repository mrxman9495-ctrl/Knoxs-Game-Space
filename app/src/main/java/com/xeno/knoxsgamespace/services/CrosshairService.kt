package com.xeno.knoxsgamespace.services

import android.app.Notification
import android.app.Service
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.xeno.knoxsgamespace.core.Constants

/**
 * Floating virtual crosshair.
 * Uses TYPE_APPLICATION_OVERLAY; requires SYSTEM_ALERT_WINDOW.
 * Draws from a CrosshairProfile stored in prefs.
 */
class CrosshairService : Service() {

    private lateinit var wm: WindowManager
    private var crosshairView: View? = null

    override fun onCreate() {
        super.onCreate()
        startForeground(Constants.NOTIF_ID_CROSSHAIR, buildNotification())

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            openOverlayPermissionSettings()
            stopSelf()
            return
        }

        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val prefs = getSharedPreferences(Constants.PREFS, MODE_PRIVATE)
        val shape = prefs.getString("crosshair_shape", "cross") ?: "cross"
        val color = prefs.getInt("crosshair_color", 0xFFFF3B3B.toInt())
        val size = prefs.getInt("crosshair_size", 40).coerceIn(8, 300)
        val stroke = prefs.getInt("crosshair_stroke", 4).coerceIn(1, size)
        val alpha = prefs.getInt("crosshair_alpha", 220).coerceIn(0, 255)
        val centered = prefs.getBoolean("crosshair_centered", true)

        val view = CrosshairView(this, shape, color, stroke, alpha, size)
        crosshairView = view

        @Suppress("DEPRECATION")
        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            size * 2,
            size * 2,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            if (centered) {
                gravity = Gravity.CENTER
            } else {
                gravity = Gravity.TOP or Gravity.START
                x = prefs.getInt("crosshair_x", 100)
                y = prefs.getInt("crosshair_y", 100)
            }
        }

        try {
            wm.addView(view, params)
        } catch (_: SecurityException) {
            crosshairView = null
            stopSelf()
        } catch (_: WindowManager.BadTokenException) {
            crosshairView = null
            stopSelf()
        }
    }

    private fun openOverlayPermissionSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (_: Exception) {
                // User can grant the permission manually from system settings.
            }
        }
    }

    private fun buildNotification(): Notification {
        return NotificationCompat.Builder(this, Constants.CHANNEL_ID)
            .setContentTitle("KNOX'S GAME SPACE")
            .setContentText("Crosshair active")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        crosshairView?.let { view ->
            try {
                if (::wm.isInitialized) wm.removeView(view)
            } catch (_: Exception) {
                // The overlay may already have been detached.
            }
        }
        crosshairView = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

/**
 * Custom-drawn crosshair with selectable shape.
 */
class CrosshairView(
    ctx: android.content.Context,
    private val shape: String,
    private val color: Int,
    private val stroke: Int,
    alpha: Int,
    private val size: Int
) : View(ctx) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        this.alpha = alpha.coerceIn(0, 255)
        strokeWidth = stroke.coerceAtLeast(1).toFloat()
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val radius = size.coerceAtLeast(1) / 2f

        when (shape) {
            "circle" -> canvas.drawCircle(cx, cy, radius, paint)
            "dot" -> {
                val previousStyle = paint.style
                paint.style = Paint.Style.FILL
                canvas.drawCircle(cx, cy, (paint.strokeWidth / 2f).coerceAtLeast(1f), paint)
                paint.style = previousStyle
            }
            "t_shape" -> {
                canvas.drawLine(cx - radius, cy, cx + radius, cy, paint)
                canvas.drawLine(cx, cy, cx, cy + radius, paint)
            }
            else -> {
                canvas.drawLine(cx - radius, cy, cx + radius, cy, paint)
                canvas.drawLine(cx, cy - radius, cx, cy + radius, paint)
            }
        }
    }
}
