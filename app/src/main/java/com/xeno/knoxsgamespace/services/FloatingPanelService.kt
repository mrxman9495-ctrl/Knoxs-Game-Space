package com.xeno.knoxsgamespace.services

import android.app.Notification
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageButton
import android.widget.LinearLayout
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.xeno.knoxsgamespace.R
import com.xeno.knoxsgamespace.core.Constants

class FloatingPanelService : Service() {

    companion object {
        @Volatile
        var isRunning: Boolean = false
            private set
    }

    private lateinit var wm: WindowManager
    private var root: View? = null
    private var expanded = false
    private lateinit var params: WindowManager.LayoutParams

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        startForeground(Constants.NOTIF_ID_PANEL, buildNotification())

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            openOverlayPermissionSettings()
            stopSelf()
            return
        }

        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val panelRoot = LayoutInflater.from(this).inflate(R.layout.overlay_floating_panel, null)
        root = panelRoot

        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24
            y = 200
        }

        try {
            wm.addView(panelRoot, params)
        } catch (_: SecurityException) {
            stopSelf()
            return
        } catch (_: WindowManager.BadTokenException) {
            stopSelf()
            return
        }

        val bubble = panelRoot.findViewById<View>(R.id.bubble)
        val panel = panelRoot.findViewById<LinearLayout>(R.id.panelContainer)

        bubble.setOnClickListener {
            expanded = !expanded
            panel.visibility = if (expanded) View.VISIBLE else View.GONE
        }

        bubble.setOnTouchListener(object : View.OnTouchListener {
            private var initX = 0
            private var initY = 0
            private var touchX = 0f
            private var touchY = 0f
            private var moved = false

            override fun onTouch(v: View, event: MotionEvent): Boolean {
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        initX = params.x
                        initY = params.y
                        touchX = event.rawX
                        touchY = event.rawY
                        moved = false
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (event.rawX - touchX).toInt()
                        val dy = (event.rawY - touchY).toInt()
                        if (kotlin.math.abs(dx) > 8 || kotlin.math.abs(dy) > 8) moved = true
                        params.x = initX + dx
                        params.y = initY + dy
                        try {
                            wm.updateViewLayout(panelRoot, params)
                        } catch (_: Exception) {
                            stopSelf()
                        }
                        return true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (!moved) v.performClick()
                        return true
                    }
                    MotionEvent.ACTION_CANCEL -> return true
                }
                return true
            }
        })

        panelRoot.findViewById<ImageButton>(R.id.btnCrosshair).setOnClickListener {
            toggle(CrosshairService::class.java, CrosshairService.isRunning)
        }
        panelRoot.findViewById<ImageButton>(R.id.btnMonitor).setOnClickListener {
            toggle(MonitorService::class.java, MonitorService.isRunning)
        }
        panelRoot.findViewById<ImageButton>(R.id.btnKeymap).setOnClickListener {
            toggle(KeymapOverlayService::class.java, KeymapOverlayService.isRunning)
        }
        panelRoot.findViewById<ImageButton>(R.id.btnTap).setOnClickListener {
            toggle(CrazyTapService::class.java, CrazyTapService.isRunning)
        }
        panelRoot.findViewById<ImageButton>(R.id.btnClose).setOnClickListener {
            stopSelf()
        }
    }

    private fun openOverlayPermissionSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                startActivity(intent)
            } catch (_: Exception) {
                // The user can grant the permission manually in system settings.
            }
        }
    }

    private fun toggle(serviceClass: Class<out Service>, isActive: Boolean) {
        val intent = Intent(this, serviceClass)
        if (isActive) {
            stopService(intent)
        } else {
            try {
                ContextCompat.startForegroundService(this, intent)
            } catch (_: Exception) {
                // Android may reject a foreground-service start in restricted states.
            }
        }
    }

    private fun buildNotification(): Notification =
        NotificationCompat.Builder(this, Constants.CHANNEL_ID)
            .setContentTitle("KNOX'S GAME SPACE")
            .setContentText("Floating panel active")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setOngoing(true)
            .build()

    override fun onDestroy() {
        isRunning = false
        root?.let { view ->
            try {
                if (::wm.isInitialized) wm.removeView(view)
            } catch (_: Exception) {
                // View may already have been detached by the system.
            }
        }
        root = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
