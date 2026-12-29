package com.xeno.knoxsgamespace.ui

import android.app.Activity
import android.graphics.Color
import android.content.Intent
import android.widget.Toast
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
            Module("Game Mode","Per-game mode and quick toggles.","CORE"),
            Module("Performance Booster","Performance presets and supported system toggles.","PLANNED"),
            Module("Clear Memory","Memory overview and Android-safe cleanup guidance.","PLANNED"),
            Module("Process Info","Running app/process information where Android allows.","PLANNED")
        ),
        "MACRO & CONTROL" to listOf(
            Module("Macro Recorder / Editor","Save and edit user-authorized accessibility gestures.","PARTIAL"),
            Module("Key Mapping","On-screen key layout editor and supported input mapping.","PARTIAL"),
            Module("Virtual Mouse","Floating pointer controls where supported.","PLANNED"),
            Module("Joystick","Configurable on-screen joystick overlay.","PLANNED"),
            Module("Swipe / Scroll / Long Press","Gesture action editor and accessibility execution.","PLANNED"),
            Module("Free Look","Configurable gesture profile; compatibility varies.","PLANNED"),
            Module("Crazy Tap","User-controlled repeated tap tool, subject to Android/game rules.","PARTIAL")
        ),
        "DISPLAY & OVERLAY" to listOf(
            Module("Floating Gaming Panel","Quick-access floating controls.","PARTIAL"),
            Module("Virtual Crosshair","Visual overlay only; no game rendering modification.","PARTIAL"),
            Module("Screen Magnifier","Magnification and visual filter presets.","PLANNED"),
            Module("Screen Filters","Hawkeye, Light, Night, Pure, Reverse, Sharpen and Sketch.","PLANNED"),
            Module("Screen Management","Brightness, orientation and screen utilities.","PLANNED"),
            Module("Screen Off","User-triggered lock shortcut; device policy may be required.","PLANNED")
        ),
        "MONITOR & DEVICE" to listOf(
            Module("FPS Monitor","Frame-rate estimate only where measurable.","PARTIAL"),
            Module("Device Graph","CPU, memory, battery and thermal telemetry.","PARTIAL"),
            Module("Temperature Monitor","Android thermal sensor readings.","PLANNED"),
            Module("Touch Statistics","Touch statistics where legitimately accessible.","PLANNED"),
            Module("Ping Test","Network latency test.","PLANNED")
        ),
        "GAME PROFILES & SOUND" to listOf(
            Module("Free Fire Sensitivity","Saved per-game sensitivity profiles and notes.","PARTIAL"),
            Module("RC Adjustment","Profile-based calibration where supported.","PLANNED"),
            Module("Sound Effects / Equalizer","Android audio effects where supported.","PLANNED"),
            Module("Profile Backup / Import","Export and restore local profiles.","PLANNED")
        ),
        "QUICK UTILITIES" to listOf(
            Module("Do Not Disturb","Android DND after user approval.","PARTIAL"),
            Module("Stopwatch / Timer","Gaming timer and stopwatch.","PLANNED"),
            Module("Session Timer","Local play-session tracking.","PLANNED"),
            Module("Keep Screen On","Prevent display timeout during a session.","PLANNED")
        ),
        "ADVANCED ACCESS" to listOf(
            Module("Overlay Permission","Draw over other apps permission.","AVAILABLE"),
            Module("Accessibility Service","User-enabled gesture service.","AVAILABLE"),
            Module("Usage Access","User-authorized usage statistics.","AVAILABLE"),
            Module("Shizuku / ADB / Wireless Debugging","Optional user-started privileged bridge.","PLANNED"),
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
                Toast.makeText(this, "Use Tools → FPS / Device Monitor after granting Overlay.", Toast.LENGTH_LONG).show()
                return
            }
            "Free Fire Sensitivity" -> SensitivityActivity::class.java
            "Stopwatch / Timer", "Session Timer", "Keep Screen On", "Do Not Disturb", "Ping Test" -> QuickToolsActivity::class.java
            "Screen Filters", "Screen Magnifier" -> ScreenFilterActivity::class.java
            "Overlay Permission", "Accessibility Service", "Usage Access", "Shizuku / ADB / Wireless Debugging", "Root Access" -> PermissionsActivity::class.java
            else -> {
                Toast.makeText(this, "$name module is listed; its full engine is still being built.", Toast.LENGTH_LONG).show()
                return
            }
        }
        startActivity(Intent(this, target))
    }

    private fun dp(v:Int)= (v*resources.displayMetrics.density).toInt()
}