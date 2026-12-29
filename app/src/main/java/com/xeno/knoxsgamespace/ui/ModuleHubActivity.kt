package com.xeno.knoxsgamespace.ui

import android.app.Activity
import android.graphics.Color
import android.content.Intent
import android.widget.Toast
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.xeno.knoxsgamespace.core.PermissionManager
import com.xeno.knoxsgamespace.services.FloatingPanelService
import com.xeno.knoxsgamespace.services.MonitorService
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class ModuleHubActivity : Activity() {
    private data class Module(val name:String,val detail:String,val state:String)
    private val groups = linkedMapOf(
        "GAME LIBRARY & BOOST" to listOf(
            Module("Game Library","Installed games, search, favourites and launch profiles.","CORE"),
            Module("Game Mode","Per-game session presets for supported Android convenience settings.","AVAILABLE"),
            Module("Performance Booster","Per-game convenience presets only; CPU/GPU overclock is unavailable to ordinary apps.","PARTIAL"),
            Module("Clear Memory","Android-safe memory overview and app self-cleanup.","PARTIAL"),
            Module("Process Info","Visible process and device information where Android allows.","PARTIAL")
        ),
        "MACRO & CONTROL" to listOf(
            Module("Macro Recorder / Editor","Local touch-pad recorder plus manual gesture editor and Accessibility playback; cannot record game touches.","PARTIAL"),
            Module("Key Mapping","Multi-button coordinate layouts with tap, hold, repeat and draggable saved positions.","PARTIAL"),
            Module("Virtual Mouse","Draggable pointer and tap controls through user-enabled Accessibility.","AVAILABLE"),
            Module("Joystick","On-screen directional pointer pad and tap controls.","AVAILABLE"),
            Module("Swipe / Scroll / Long Press","Directional swipe, scroll and drag gesture controls.","PARTIAL"),
            Module("Free Look","User-triggered drag gesture; compatibility varies.","PARTIAL"),
            Module("Crazy Tap","User-controlled repeated tap tool, subject to Android/game rules.","PARTIAL")
        ),
        "DISPLAY & OVERLAY" to listOf(
            Module("Floating Gaming Panel","Quick-access floating controls.","PARTIAL"),
            Module("Virtual Crosshair","Visual overlay only; no game rendering modification.","PARTIAL"),
            Module("Screen Magnifier","Shortcut to Android built-in magnification settings.","PARTIAL"),
            Module("Screen Filters","Local previews plus user-enabled translucent tint overlay.","PARTIAL"),
            Module("Screen Management","In-app brightness and Android display settings.","PARTIAL"),
            Module("Screen Off","User-approved device-admin lock shortcut.","PARTIAL")
        ),
        "MONITOR & DEVICE" to listOf(
            Module("FPS Monitor","App frame estimate plus optional user-approved SurfaceFlinger display cadence; not per-game FPS.","PARTIAL"),
            Module("Device Graph","CPU, memory, battery and thermal telemetry.","PARTIAL"),
            Module("Temperature Monitor","Battery temperature and Android thermal status.","PARTIAL"),
            Module("Touch Statistics","Counts KNOX-issued gestures only; Android hides raw game touch data.","PARTIAL"),
            Module("Ping Test","HTTPS network latency test.","PARTIAL")
        ),
        "GAME PROFILES & SOUND" to listOf(
            Module("Free Fire Sensitivity","Saved per-game sensitivity profiles and notes.","PARTIAL"),
            Module("RC Adjustment","Save reference calibration offsets; no game recoil manipulation.","PARTIAL"),
            Module("Sound Effects / Equalizer","Open Android sound effects settings; cannot alter another app audio session.","PARTIAL"),
            Module("Profile Backup / Import","Export and restore local profiles from the Profiles tab.","AVAILABLE")
        ),
        "QUICK UTILITIES" to listOf(
            Module("Do Not Disturb","Android DND after user approval.","AVAILABLE"),
            Module("Stopwatch / Timer","Countdown and stopwatch utilities.","AVAILABLE"),
            Module("Session Timer","Local play-session tracking.","AVAILABLE"),
            Module("Keep Screen On","Prevent display timeout while KNOX is open.","AVAILABLE")
        ),
        "ADVANCED ACCESS" to listOf(
            Module("Overlay Permission","Draw over other apps permission.","AVAILABLE"),
            Module("Accessibility Service","User-enabled gesture service.","AVAILABLE"),
            Module("Usage Access","User-authorized usage statistics.","AVAILABLE"),
            Module("Shizuku / ADB / Wireless Debugging","Binder detection, explicit permission request and restricted read-only Android property query; no arbitrary shell execution.","PARTIAL"),
            Module("Root Access","Optional explicit superuser authorization.","AVAILABLE")
        )
    )
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        val root=LinearLayout(this).apply { orientation=1; setPadding(dp(16),dp(18),dp(16),dp(24)); setBackgroundColor(Color.rgb(8,12,16)) }
        setContentView(ScrollView(this).apply { addView(root) })
        root.addView(TextView(this).apply { text="KNOX'S GAME SPACE\nGG GAME SPACE MODULES"; setTextColor(Color.rgb(80,255,150)); textSize=21f })
        root.addView(TextView(this).apply { text="Catalogue status is shown honestly: PLANNED items are not implemented yet."; setTextColor(Color.LTGRAY); textSize=13f; setPadding(0,dp(8),0,dp(12)) })
        groups.forEach { (heading,items) ->
            root.addView(TextView(this).apply { text=heading; setTextColor(Color.rgb(80,255,150)); textSize=16f; setPadding(0,dp(14),0,dp(6)) })
            items.forEach { item ->
                val card=LinearLayout(this).apply { orientation=1; setPadding(dp(12),dp(10),dp(12),dp(10)); setBackgroundColor(Color.rgb(22,29,35)) }
                card.addView(TextView(this).apply { text="${item.name}  •  ${item.state}"; setTextColor(Color.WHITE); textSize=15f })
                card.addView(TextView(this).apply { text=item.detail; setTextColor(Color.LTGRAY); textSize=12f; setPadding(0,dp(4),0,0) })
                card.isClickable = true
                card.setOnClickListener { openModule(item.name) }
                root.addView(card,LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(7) })
            }
        }
        root.addView(Button(this).apply { text="CLOSE"; setOnClickListener { finish() } })
    }
    private fun openModule(name: String) {
        val target = when (name) {
            "Macro Recorder / Editor" -> MacroEditorActivity::class.java
            "Key Mapping" -> KeymapEditorActivity::class.java
            "Virtual Crosshair" -> CrosshairConfigActivity::class.java
            "Crazy Tap" -> TapConfigActivity::class.java
            "FPS Monitor", "Device Graph" -> {
                startOverlayService(MonitorService::class.java)
                return
            }
            "Floating Gaming Panel" -> {
                startOverlayService(FloatingPanelService::class.java)
                return
            }
            "Game Library" -> {
                Toast.makeText(this, "Open the Games tab in the main navigation to browse and launch installed games.", Toast.LENGTH_LONG).show()
                return
            }
            "Free Fire Sensitivity" -> SensitivityActivity::class.java
            "Profile Backup / Import" -> { Toast.makeText(this, "Open the Profiles tab to export or import backups.", Toast.LENGTH_LONG).show(); return }
            "Stopwatch / Timer", "Session Timer", "Keep Screen On", "Do Not Disturb", "Ping Test" -> QuickToolsActivity::class.java
            "Game Mode", "Performance Booster" -> GameModeActivity::class.java
            "Clear Memory", "Process Info", "Temperature Monitor" -> DeviceInfoActivity::class.java
            "Screen Filters" -> ScreenFilterActivity::class.java
            "Virtual Mouse", "Joystick", "Swipe / Scroll / Long Press", "Free Look", "Screen Magnifier", "Screen Management", "Screen Off", "Touch Statistics", "RC Adjustment", "Sound Effects / Equalizer" -> AdvancedToolsActivity::class.java
            "Overlay Permission", "Accessibility Service", "Usage Access", "Shizuku / ADB / Wireless Debugging", "Root Access" -> PermissionsActivity::class.java
            else -> {
                Toast.makeText(this, "$name module is listed; its full engine is still being built.", Toast.LENGTH_LONG).show()
                return
            }
        }
        startActivity(Intent(this, target))
    }

    private fun startOverlayService(serviceClass: Class<out android.app.Service>) {
        val permissions = PermissionManager(this)
        if (!permissions.hasOverlayPermission()) {
            permissions.openOverlaySettings()
            Toast.makeText(this, "Allow Display over other apps, then open this module again.", Toast.LENGTH_LONG).show()
            return
        }
        try {
            ContextCompat.startForegroundService(this, Intent(this, serviceClass))
            Toast.makeText(this, "Started ${serviceClass.simpleName.removeSuffix("Service")}", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(this, "Android blocked the service. Check permissions and notifications.", Toast.LENGTH_LONG).show()
        }
    }

    private fun dp(v:Int)= (v*resources.displayMetrics.density).toInt()
}