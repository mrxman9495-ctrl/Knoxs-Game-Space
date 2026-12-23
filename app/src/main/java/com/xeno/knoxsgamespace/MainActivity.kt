package com.xeno.knoxsgamespace

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivity : Activity() {
    private val bg = Color.rgb(7, 11, 8)
    private val panel = Color.rgb(17, 25, 18)
    private val neon = Color.rgb(182, 255, 0)
    private val muted = Color.rgb(151, 166, 151)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(bg) }
        val scroll = ScrollView(this)
        val page = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(22), dp(20), dp(28)) }
        scroll.addView(page)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val brand = row()
        val logo = TextView(this).apply {
            text = "K"; textSize = 28f; gravity = Gravity.CENTER; setTextColor(bg); setTypeface(null, Typeface.BOLD)
            background = android.graphics.drawable.GradientDrawable().apply { setColor(neon); shape = android.graphics.drawable.GradientDrawable.OVAL }
        }
        brand.addView(logo, LinearLayout.LayoutParams(dp(48), dp(48)))
        val names = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, 0, 0) }
        names.addView(label("KNOX'S GAME SPACE", 18f, Color.WHITE, true))
        names.addView(label("XENO TECHNOLOGY  •  GAMING CORE", 10f, neon, true))
        brand.addView(names, LinearLayout.LayoutParams(0, -2, 1f))
        page.addView(brand)

        val hero = card()
        hero.addView(label("GAME MODE", 11f, neon, true))
        hero.addView(label("Your arena. Your rules.", 25f, Color.WHITE, true).apply { setPadding(0, dp(8), 0, dp(4)) })
        hero.addView(label("A clean gaming toolbox — no ads, no VIP, no subscriptions.", 13f, muted, false))
        val gameRow = row()
        gameRow.addView(actionButton("FREE FIRE", neon) { launchGame("com.dts.freefireth") }, LinearLayout.LayoutParams(0, dp(48), 1f))
        gameRow.addView(space(10))
        gameRow.addView(actionButton("FF MAX", Color.WHITE) { launchGame("com.dts.freefiremax") }, LinearLayout.LayoutParams(0, dp(48), 1f))
        hero.addView(gameRow, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(16) })
        page.addView(hero, marginBottom(16))

        page.addView(section("QUICK OPTIMIZATION"))
        val quick = card()
        quick.addView(settingRow("Battery settings", "Open Android battery controls", "OPEN") { openSettings(Settings.ACTION_BATTERY_SAVER_SETTINGS) })
        quick.addView(separator())
        quick.addView(settingRow("Display settings", "Brightness and refresh options", "OPEN") { openSettings(Settings.ACTION_DISPLAY_SETTINGS) })
        quick.addView(separator())
        quick.addView(settingRow("Do Not Disturb", "Reduce interruptions while gaming", "OPEN") { openSettings(Settings.ACTION_ZEN_MODE_SETTINGS) })
        page.addView(quick, marginBottom(16))

        page.addView(section("GAME TOOLS"))
        val tools = card()
        tools.addView(toolRow("01", "Crazy Tap", "Accessibility-based tap assistant — setup required", "IN DEVELOPMENT"))
        tools.addView(separator())
        tools.addView(toolRow("02", "Macro Recorder", "Record and replay touch sequences", "IN DEVELOPMENT"))
        tools.addView(separator())
        tools.addView(toolRow("03", "Crosshair Overlay", "Custom on-screen reticle", "IN DEVELOPMENT"))
        tools.addView(separator())
        tools.addView(toolRow("04", "FPS & Temperature", "Device telemetry where Android permits", "IN DEVELOPMENT"))
        tools.addView(separator())
        tools.addView(toolRow("05", "Floating Game Panel", "Quick-access overlay controls", "IN DEVELOPMENT"))
        tools.addView(separator())
        tools.addView(toolRow("06", "Sensitivity Notes", "Save your own game sensitivity profiles", "AVAILABLE SOON"))
        page.addView(tools, marginBottom(16))

        val footer = label("BUILD 1.0.0  •  PRIVATE PROJECT\nSome advanced tools need Android permissions and device-specific testing.", 10f, muted, false)
        footer.gravity = Gravity.CENTER
        page.addView(footer)
        setContentView(root)
    }

    private fun launchGame(pkg: String) {
        val intent = packageManager.getLaunchIntentForPackage(pkg)
        if (intent != null) startActivity(intent) else Toast.makeText(this, "Game not found. Install it first.", Toast.LENGTH_SHORT).show()
    }

    private fun openSettings(action: String) {
        try { startActivity(Intent(action)) } catch (_: Exception) { startActivity(Intent(Settings.ACTION_SETTINGS)) }
    }

    private fun row() = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(16)); setBackground(
            android.graphics.drawable.GradientDrawable().apply { setColor(panel); cornerRadius = dp(18).toFloat(); setStroke(dp(1), Color.rgb(37, 55, 35)) }
        )
    }
    private fun label(text: String, size: Float, color: Int, bold: Boolean) = TextView(this).apply {
        this.text = text; textSize = size; setTextColor(color); if (bold) setTypeface(null, Typeface.BOLD)
    }
    private fun section(text: String) = label(text, 12f, neon, true).apply { setPadding(dp(2), dp(2), 0, dp(10)) }
    private fun separator() = View(this).apply { setBackgroundColor(Color.rgb(39, 51, 39)); layoutParams = LinearLayout.LayoutParams(-1, dp(1)).apply { topMargin = dp(10); bottomMargin = dp(10) } }
    private fun space(w: Int) = View(this).apply { layoutParams = LinearLayout.LayoutParams(w, 1) }
    private fun marginBottom(v: Int) = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(v) }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun actionButton(text: String, color: Int, action: () -> Unit) = TextView(this).apply {
        this.text = text; gravity = Gravity.CENTER; textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(if (color == neon) bg else neon)
        background = android.graphics.drawable.GradientDrawable().apply { setColor(color); cornerRadius = dp(12).toFloat() }
        setOnClickListener { action() }
    }

    private fun settingRow(title: String, subtitle: String, button: String, action: () -> Unit): View {
        val r = row(); val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        texts.addView(label(title, 15f, Color.WHITE, true)); texts.addView(label(subtitle, 11f, muted, false).apply { setPadding(0, dp(3), 0, 0) })
        r.addView(texts, LinearLayout.LayoutParams(0, -2, 1f))
        r.addView(label(button, 11f, neon, true).apply { setPadding(dp(10), dp(8), dp(10), dp(8)); setOnClickListener { action() } })
        return r
    }

    private fun toolRow(number: String, title: String, subtitle: String, status: String): View {
        val r = row(); val num = label(number, 12f, neon, true).apply { gravity = Gravity.CENTER; background = android.graphics.drawable.GradientDrawable().apply { setColor(Color.rgb(31, 47, 24)); cornerRadius = dp(9).toFloat() } }
        r.addView(num, LinearLayout.LayoutParams(dp(38), dp(38)))
        val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, 0, 0) }
        texts.addView(label(title, 14f, Color.WHITE, true)); texts.addView(label(subtitle, 10f, muted, false).apply { setPadding(0, dp(3), 0, 0) })
        r.addView(texts, LinearLayout.LayoutParams(0, -2, 1f))
        r.addView(label(status, 9f, neon, true))
        return r
    }
}
