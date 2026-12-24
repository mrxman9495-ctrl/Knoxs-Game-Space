package com.xeno.knoxsgamespace

import android.app.Activity
import android.app.ActivityManager
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class DeviceMonitorActivity : Activity() {
    private val bg = Color.rgb(7, 11, 8)
    private val neon = Color.rgb(182, 255, 0)
    private val muted = Color.rgb(151, 166, 151)
    private lateinit var values: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(20), dp(18), dp(20))
            setBackgroundColor(bg)
        }
        root.addView(TextView(this).apply {
            text = "KNOX DEVICE MONITOR"
            textSize = 20f
            setTextColor(neon)
            setTypeface(null, android.graphics.Typeface.BOLD)
        })
        root.addView(TextView(this).apply {
            text = "Live Android device readings • refresh manually"
            textSize = 12f
            setTextColor(muted)
        })
        values = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(18), 0, dp(18))
        }
        val scroll = ScrollView(this)
        scroll.addView(values)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(action("REFRESH READINGS") { refreshReadings() })
        root.addView(action("ANDROID BATTERY SETTINGS") {
            startActivity(Intent(android.provider.Settings.ACTION_BATTERY_SAVER_SETTINGS))
        })
        setContentView(root)
        refreshReadings()
    }

    private fun refreshReadings() {
        values.removeAllViews()
        val battery = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val percent = if (level >= 0 && scale > 0) (level * 100 / scale).toString() + "%" else "Unavailable"
        val tempTenths = battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
        val batteryTemp = if (tempTenths >= 0) String.format("%.1f °C", tempTenths / 10f) else "Unavailable"
        val status = when (battery?.getIntExtra(BatteryManager.EXTRA_STATUS, -1)) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
            BatteryManager.BATTERY_STATUS_FULL -> "Full"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not charging"
            else -> "Unknown"
        }
        val power = getSystemService(POWER_SERVICE) as PowerManager
        val thermal = if (Build.VERSION.SDK_INT >= 29) {
            when (power.currentThermalStatus) {
                PowerManager.THERMAL_STATUS_NONE -> "Normal"
                PowerManager.THERMAL_STATUS_LIGHT -> "Light"
                PowerManager.THERMAL_STATUS_MODERATE -> "Moderate"
                PowerManager.THERMAL_STATUS_SEVERE -> "Severe"
                PowerManager.THERMAL_STATUS_CRITICAL -> "Critical"
                PowerManager.THERMAL_STATUS_EMERGENCY -> "Emergency"
                PowerManager.THERMAL_STATUS_SHUTDOWN -> "Shutdown"
                else -> "Unknown"
            }
        } else "Not supported by this Android version"
        val memoryInfo = ActivityManager.MemoryInfo()
        (getSystemService(ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(memoryInfo)
        val availableRam = String.format("%.2f GB", memoryInfo.availMem / (1024.0 * 1024.0 * 1024.0))
        val totalRam = String.format("%.2f GB", memoryInfo.totalMem / (1024.0 * 1024.0 * 1024.0))

        addValue("BATTERY LEVEL", percent)
        addValue("BATTERY TEMPERATURE", batteryTemp)
        addValue("CHARGING STATE", status)
        addValue("ANDROID THERMAL STATUS", thermal)
        addValue("AVAILABLE RAM", availableRam)
        addValue("TOTAL DEVICE RAM", totalRam)
        addValue("FPS / GPU", "Not exposed reliably to ordinary apps on all devices")
        addValue("NOTE", "Battery temperature is not CPU/GPU temperature. Android thermal status is a system-wide severity level.")
    }

    private fun addValue(name: String, value: String) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.rgb(17, 25, 18))
                cornerRadius = dp(12).toFloat()
                setStroke(dp(1), Color.rgb(39, 58, 35))
            }
        }
        card.addView(TextView(this).apply {
            text = name
            textSize = 10f
            setTextColor(neon)
        })
        card.addView(TextView(this).apply {
            text = value
            textSize = 17f
            setTextColor(Color.WHITE)
        })
        values.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(9) })
    }

    private fun action(title: String, run: () -> Unit) = TextView(this).apply {
        text = title
        gravity = Gravity.CENTER
        textSize = 12f
        setTextColor(bg)
        setTypeface(null, android.graphics.Typeface.BOLD)
        setPadding(dp(12), dp(14), dp(12), dp(14))
        background = android.graphics.drawable.GradientDrawable().apply {
            setColor(neon)
            cornerRadius = dp(12).toFloat()
        }
        setOnClickListener { run() }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
