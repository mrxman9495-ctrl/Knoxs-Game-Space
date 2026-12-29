package com.xeno.knoxsgamespace.services

import android.app.ActivityManager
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
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.xeno.knoxsgamespace.MainActivity
import com.xeno.knoxsgamespace.R
import com.xeno.knoxsgamespace.core.Constants

/**
 * User-controlled, draggable in-game quick panel.
 * All overlays require the Android "Display over other apps" permission.
 */
class FloatingPanelService : Service() {
    private lateinit var wm: WindowManager
    private var root: View? = null
    private var expanded = false
    private lateinit var params: WindowManager.LayoutParams

    override fun onCreate() {
        super.onCreate()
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
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 24; y = 200 }
        try { wm.addView(panelRoot, params) } catch (_: Exception) { stopSelf(); return }

        val bubble = panelRoot.findViewById<View>(R.id.bubble)
        val panel = panelRoot.findViewById<LinearLayout>(R.id.panelContainer)
        bubble.setOnClickListener {
            expanded = !expanded
            panel.visibility = if (expanded) View.VISIBLE else View.GONE
        }
        bubble.setOnTouchListener(object : View.OnTouchListener {
            private var initX = 0; private var initY = 0
            private var touchX = 0f; private var touchY = 0f; private var moved = false
            override fun onTouch(v: View, event: MotionEvent): Boolean {
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        initX = params.x; initY = params.y; touchX = event.rawX; touchY = event.rawY; moved = false; return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (event.rawX - touchX).toInt(); val dy = (event.rawY - touchY).toInt()
                        if (kotlin.math.abs(dx) > 8 || kotlin.math.abs(dy) > 8) moved = true
                        params.x = (initX + dx).coerceAtLeast(0); params.y = (initY + dy).coerceAtLeast(0)
                        try { wm.updateViewLayout(panelRoot, params) } catch (_: Exception) { stopSelf() }
                        return true
                    }
                    MotionEvent.ACTION_UP -> { if (!moved) v.performClick(); return true }
                    MotionEvent.ACTION_CANCEL -> return true
                }
                return true
            }
        })

        panelRoot.findViewById<ImageButton>(R.id.btnCrosshair).setOnClickListener { toggle(CrosshairService::class.java) }
        panelRoot.findViewById<ImageButton>(R.id.btnMonitor).setOnClickListener { toggle(MonitorService::class.java) }
        panelRoot.findViewById<ImageButton>(R.id.btnKeymap).setOnClickListener { toggle(KeymapOverlayService::class.java) }
        panelRoot.findViewById<ImageButton>(R.id.btnTap).setOnClickListener { toggle(CrazyTapService::class.java) }
        panelRoot.findViewById<ImageButton>(R.id.btnController).setOnClickListener { toggle(VirtualControllerService::class.java) }
        panelRoot.findViewById<ImageButton>(R.id.btnFilter).setOnClickListener { toggle(ScreenFilterService::class.java) }
        panelRoot.findViewById<ImageButton>(R.id.btnApp).setOnClickListener {
            try { startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)) }
            catch (_: Exception) { Toast.makeText(this, "Could not open KNOX home", Toast.LENGTH_SHORT).show() }
        }
        panelRoot.findViewById<ImageButton>(R.id.btnClose).setOnClickListener { stopSelf() }
        panelRoot.findViewById<ImageButton>(R.id.btnCollapse).setOnClickListener {
            expanded = false
            panel.visibility = View.GONE
        }
    }

    private fun toggle(serviceClass: Class<out Service>) {
        val intent = Intent(this, serviceClass)
        if (isServiceRunning(serviceClass)) {
            stopService(intent)
            return
        }
        try {
            ContextCompat.startForegroundService(this, intent)
        } catch (_: Exception) {
            Toast.makeText(this, "Permission or Android service restriction prevented start", Toast.LENGTH_LONG).show()
        }
    }

    @Suppress("DEPRECATION")
    private fun isServiceRunning(serviceClass: Class<out Service>): Boolean {
        return try {
            val manager = getSystemService(ACTIVITY_SERVICE) as ActivityManager
            manager.getRunningServices(Int.MAX_VALUE).any {
                it.service.className == serviceClass.name
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun openOverlayPermissionSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            catch (_: Exception) { }
        }
    }
    private fun buildNotification(): Notification =
        NotificationCompat.Builder(this, Constants.CHANNEL_ID)
            .setContentTitle("KNOX'S GAME SPACE")
            .setContentText("In-game floating control panel active")
            .setSmallIcon(android.R.drawable.ic_menu_compass).setOngoing(true).build()

    override fun onDestroy() {
        root?.let { try { if (::wm.isInitialized) wm.removeView(it) } catch (_: Exception) { } }
        root = null
        super.onDestroy()
    }
    override fun onBind(intent: Intent?): IBinder? = null
}