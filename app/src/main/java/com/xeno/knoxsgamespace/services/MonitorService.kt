package com.xeno.knoxsgamespace.services

import android.app.Notification
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.xeno.knoxsgamespace.R
import com.xeno.knoxsgamespace.core.Constants
import com.xeno.knoxsgamespace.engine.DeviceMonitor
import com.xeno.knoxsgamespace.engine.FpsReader
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Floating performance monitor.
 * Shows:
 *   - Estimated FPS (app frame cadence) — labelled "EST"
 *   - SurfaceFlinger frame cadence if root is available — labelled "SF"
 *   - CPU usage % (or "Unavailable")
 *   - RAM used/total
 *   - Battery % and temperature
 *
 * The monitor never invokes su automatically. The estimate is this process's
 * frame cadence, not game FPS; true game FPS is root-only and not queried here.
 */
class MonitorService : Service() {

    private lateinit var wm: WindowManager
    private var monitorView: View? = null
    private lateinit var tvFps: TextView
    private lateinit var tvCpu: TextView
    private lateinit var tvRam: TextView
    private lateinit var tvBattery: TextView
    private lateinit var tvTemp: TextView

    private val fpsReader = FpsReader()
    private lateinit var deviceMonitor: DeviceMonitor
    private val mainHandler = Handler(Looper.getMainLooper())
    private val worker: ExecutorService = Executors.newSingleThreadExecutor()
    @Volatile private var destroyed = false
    private var lastRootSampleAt = 0L
    private var lastRootFps = -1

    private val ticker = object : Runnable {
        override fun run() {
            if (destroyed) return
            worker.execute {
                val snapshot = deviceMonitor.snapshot()
                val estimatedFps = fpsReader.current()
                // Root sampling is opt-in and only runs after the user explicitly approved su.
                val rootSampling = getSharedPreferences(Constants.PREFS, MODE_PRIVATE)
                    .getBoolean("fps_root_enabled", false)
                if (rootSampling && SystemClock.elapsedRealtime() - lastRootSampleAt >= 2000L) {
                    lastRootSampleAt = SystemClock.elapsedRealtime()
                    lastRootFps = fpsReader.readSurfaceFlingerFps()
                }
                val surfaceFlingerFps = if (rootSampling) lastRootFps else -1
                mainHandler.post {
                    if (!destroyed && monitorView != null) {
                        render(snapshot, estimatedFps, surfaceFlingerFps)
                    }
                }
            }
            mainHandler.postDelayed(this, 1000)
        }
    }

    override fun onCreate() {
        super.onCreate()
        startForeground(Constants.NOTIF_ID_MONITOR, buildNotification())

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            openOverlayPermissionSettings()
            stopSelf()
            return
        }

        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        deviceMonitor = DeviceMonitor(this)
        fpsReader.start()

        val view = LayoutInflater.from(this).inflate(R.layout.overlay_monitor, null)
        monitorView = view
        tvFps = view.findViewById(R.id.tvFps)
        tvCpu = view.findViewById(R.id.tvCpu)
        tvRam = view.findViewById(R.id.tvRam)
        tvBattery = view.findViewById(R.id.tvBattery)
        tvTemp = view.findViewById(R.id.tvTemp)

        @Suppress("DEPRECATION")
        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 16
            y = 80
        }

        try {
            wm.addView(view, params)
            mainHandler.post(ticker)
        } catch (_: SecurityException) {
            monitorView = null
            fpsReader.stop()
            stopSelf()
        } catch (_: WindowManager.BadTokenException) {
            monitorView = null
            fpsReader.stop()
            stopSelf()
        }
    }

    private fun render(
        snapshot: DeviceMonitor.DeviceSnapshot,
        estimatedFps: Int,
        surfaceFlingerFps: Int
    ) {
        tvFps.text = if (surfaceFlingerFps >= 0) {
            "SF display: $surfaceFlingerFps  APP EST: $estimatedFps"
        } else {
            "APP FPS EST: $estimatedFps  SF display: Unavailable"
        }
        tvCpu.text = if (snapshot.cpuUsagePercent >= 0) {
            "CPU: ${snapshot.cpuUsagePercent}%"
        } else {
            "CPU: Unavailable"
        }
        tvRam.text = if (snapshot.ramTotalMb > 0 && snapshot.ramUsedMb >= 0) {
            "RAM: ${snapshot.ramUsedMb}/${snapshot.ramTotalMb} MB"
        } else {
            "RAM: Unavailable"
        }
        tvBattery.text = if (snapshot.batteryPercent >= 0) {
            "Battery: ${snapshot.batteryPercent}%"
        } else {
            "Battery: Unavailable"
        }
        tvTemp.text = if (snapshot.batteryTempC >= 0f) {
            "Battery Temp: ${String.format(Locale.getDefault(), "%.1f", snapshot.batteryTempC)}°C"
        } else {
            "Battery Temp: Unavailable"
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
            .setContentText("Performance monitor active")
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        destroyed = true
        mainHandler.removeCallbacksAndMessages(null)
        fpsReader.stop()
        worker.shutdownNow()
        monitorView?.let { view ->
            try {
                if (::wm.isInitialized) wm.removeView(view)
            } catch (_: Exception) {
                // Overlay may already have been detached.
            }
        }
        monitorView = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
