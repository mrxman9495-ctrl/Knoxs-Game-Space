package com.xeno.knoxsgamespace

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.*
import android.text.InputType

class MainActivity : Activity() {
    private val bg = Color.rgb(7, 11, 8)
    private val panel = Color.rgb(17, 25, 18)
    private val neon = Color.rgb(182, 255, 0)
    private val muted = Color.rgb(151, 166, 151)
    private val prefs by lazy { getSharedPreferences("knox_tools", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        render()
    }

    private fun render() {
        val root = android.widget.LinearLayout(this).apply { orientation = android.widget.LinearLayout.VERTICAL; setBackgroundColor(bg) }
        val scroll = ScrollView(this)
        val page = android.widget.LinearLayout(this).apply { orientation = android.widget.LinearLayout.VERTICAL; setPadding(dp(18), dp(20), dp(18), dp(28)) }
        scroll.addView(page)
        root.addView(scroll, android.widget.LinearLayout.LayoutParams(-1, 0, 1f))

        val brand = row()
        brand.addView(label("K", 27f, bg, true).apply { gravity = Gravity.CENTER; background = shape(neon); }, android.widget.LinearLayout.LayoutParams(dp(48), dp(48)))
        val names = android.widget.LinearLayout(this).apply { orientation = android.widget.LinearLayout.VERTICAL; setPadding(dp(12), 0, 0, 0) }
        names.addView(label("KNOX'S GAME SPACE", 18f, Color.WHITE, true))
        names.addView(label("XENO TECHNOLOGY  •  FREE GAMING TOOLS", 10f, neon, true))
        brand.addView(names)
        page.addView(brand)

        val hero = card()
        hero.addView(label("GAME MODE", 11f, neon, true))
        hero.addView(label("Your arena. Your rules.", 24f, Color.WHITE, true))
        hero.addView(label("No ads • No VIP • No subscription", 13f, muted, false))
        val games = row()
        games.addView(button("FREE FIRE", neon) { launchGame("com.dts.freefireth") }, android.widget.LinearLayout.LayoutParams(0, dp(46), 1f))
        games.addView(space(8))
        games.addView(button("FF MAX", Color.WHITE) { launchGame("com.dts.freefiremax") }, android.widget.LinearLayout.LayoutParams(0, dp(46), 1f))
        hero.addView(games)
        page.addView(hero, bottom(14))

        page.addView(section("CRAZY TAP"))
        val tap = card()
        val x = edit("X coordinate", prefs.getInt("tap_x", 540).toString())
        val y = edit("Y coordinate", prefs.getInt("tap_y", 1200).toString())
        val interval = edit("Interval (ms, min 100)", prefs.getInt("tap_interval", 500).toString())
        tap.addView(x); tap.addView(y); tap.addView(interval)
        tap.addView(button("SAVE TAP SETTINGS", neon) {
            val xx=x.text.toString().toIntOrNull(); val yy=y.text.toString().toIntOrNull(); val it=interval.text.toString().toIntOrNull()
            if (xx == null || yy == null || it == null || it < 100) toast("Enter valid X/Y and interval (100ms+)")
            else { prefs.edit().putInt("tap_x",xx).putInt("tap_y",yy).putInt("tap_interval",it).apply(); toast("Tap settings saved") }
        }, fullHeight(44))
        tap.addView(button("OPEN ACCESSIBILITY SETTINGS", Color.WHITE) { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }, fullHeight(44))
        tap.addView(button("START CRAZY TAP", neon) { prefs.edit().putBoolean("tap_enabled",true).apply(); toast("Enable KNOX Tap Service in Accessibility settings") }, fullHeight(44))
        tap.addView(button("STOP CRAZY TAP", Color.rgb(255,90,90)) { prefs.edit().putBoolean("tap_enabled",false).apply(); toast("Crazy Tap stopped") }, fullHeight(44))
        tap.addView(label("Requires the user to enable KNOX Tap Service. Use only where permitted by the game.", 10f, muted, false))
        page.addView(tap, bottom(14))

        page.addView(section("MACRO PLAYBACK"))
        val macro = card()
        val points = EditText(this).apply {
            hint = "X,Y;X,Y;X,Y (up to 30 points)"
            setText(prefs.getString("macro_points", "540,1200;600,900;400,1000"))
            setTextColor(Color.WHITE); setHintTextColor(muted); textSize=13f
            inputType=InputType.TYPE_CLASS_TEXT
            setPadding(dp(10),dp(8),dp(10),dp(8))
            background=shape(Color.rgb(10,16,11))
            layoutParams=android.widget.LinearLayout.LayoutParams(-1,dp(90)).apply { bottomMargin=dp(8) }
        }
        macro.addView(points)
        macro.addView(label("Macro playback taps saved screen coordinates in order, then repeats. This is playback—not automatic recording. Accessibility permission required.",10f,muted,false))
        macro.addView(button("SAVE MACRO POINTS", neon) {
            val entries=points.text.toString().split(";")
            val valid=entries.size in 1..30 && entries.all { item ->
                val pair=item.trim().split(",")
                pair.size==2 && pair[0].trim().toFloatOrNull()?.let { it>=0 }==true && pair[1].trim().toFloatOrNull()?.let { it>=0 }==true
            }
            if (!valid) toast("Use X,Y;X,Y format with 1–30 points")
            else { prefs.edit().putString("macro_points",points.text.toString()).putInt("macro_index",0).apply(); toast("Macro points saved") }
        },fullHeight(44))
        macro.addView(button("START MACRO PLAYBACK", neon) {
            if (!Settings.canDrawOverlays(this)) toast("Macro uses Accessibility; enable KNOX Tap Service below")
            prefs.edit().putBoolean("tap_enabled",false).putBoolean("macro_enabled",true).putInt("macro_index",0).apply()
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            toast("Enable KNOX Tap Service, then return")
        },fullHeight(44))
        macro.addView(button("STOP MACRO / CRAZY TAP", Color.rgb(255,90,90)) {
            prefs.edit().putBoolean("macro_enabled",false).putBoolean("tap_enabled",false).apply()
            toast("Automation stopped")
        },fullHeight(44))
        page.addView(macro,bottom(14))

        page.addView(section("OVERLAY TOOLS"))
        val overlay = card()
        overlay.addView(button("ENABLE CROSSHAIR", neon) { overlayAction("crosshair") }, fullHeight(46))
        overlay.addView(button("OPEN FLOATING GAME PANEL", Color.WHITE) { overlayAction("panel") }, fullHeight(46))
        overlay.addView(button("ANDROID SCREEN MAGNIFIER SETTINGS", Color.WHITE) {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            toast("Open Visibility enhancements / Magnification in Android settings")
        }, fullHeight(46))
        overlay.addView(button("CLOSE ALL OVERLAYS", Color.rgb(255,90,90)) { stopService(Intent(this, OverlayService::class.java)); toast("Overlays closed") }, fullHeight(46))
        overlay.addView(label("Overlay permission is required. Some games may block overlays.", 10f, muted, false))
        page.addView(overlay, bottom(14))

        page.addView(section("SENSITIVITY PROFILES"))
        val profile = card()
        val profileName = edit("Profile name", prefs.getString("profile_name","Free Fire") ?: "Free Fire")
        val general = edit("General", prefs.getInt("sens_general",90).toString())
        val redDot = edit("Red Dot", prefs.getInt("sens_red",85).toString())
        val scope2 = edit("2x Scope", prefs.getInt("sens_2x",80).toString())
        val scope4 = edit("4x Scope", prefs.getInt("sens_4x",75).toString())
        profile.addView(profileName); profile.addView(general); profile.addView(redDot); profile.addView(scope2); profile.addView(scope4)
        profile.addView(button("SAVE PROFILE", neon) {
            val vals=listOf(general,redDot,scope2,scope4).map { it.text.toString().toIntOrNull() }
            if (vals.any { it == null || it !in 0..200 }) toast("Sensitivity values must be 0–200")
            else { prefs.edit().putString("profile_name",profileName.text.toString()).putInt("sens_general",vals[0]!!).putInt("sens_red",vals[1]!!).putInt("sens_2x",vals[2]!!).putInt("sens_4x",vals[3]!!).apply(); toast("Profile saved on this phone") }
        }, fullHeight(44))
        page.addView(profile, bottom(14))

        page.addView(section("HARDWARE KEY MAPPING"))
        val keymap = card()
        val keyX = edit("Mapped tap X", prefs.getInt("keymap_x", 540).toString())
        val keyY = edit("Mapped tap Y", prefs.getInt("keymap_y", 1200).toString())
        keymap.addView(label("Volume Up triggers a tap at the saved coordinates while this option is enabled. This intercepts Volume Up, so disable it to restore normal volume control.", 10f, muted, false))
        keymap.addView(keyX); keymap.addView(keyY)
        keymap.addView(button("SAVE KEY MAPPING", neon) {
            val xx = keyX.text.toString().toIntOrNull()
            val yy = keyY.text.toString().toIntOrNull()
            if (xx == null || yy == null || xx < 0 || yy < 0) toast("Enter valid screen coordinates")
            else {
                prefs.edit().putInt("keymap_x", xx).putInt("keymap_y", yy).apply()
                toast("Volume Up mapping saved")
            }
        }, fullHeight(44))
        keymap.addView(button(if (prefs.getBoolean("keymap_enabled", false)) "DISABLE VOLUME UP MAPPING" else "ENABLE VOLUME UP MAPPING", Color.WHITE) {
            val enabled = !prefs.getBoolean("keymap_enabled", false)
            prefs.edit().putBoolean("keymap_enabled", enabled).apply()
            toast(if (enabled) "Mapping enabled. Enable KNOX Tap Service." else "Mapping disabled")
            render()
        }, fullHeight(44))
        page.addView(keymap, bottom(14))

        page.addView(section("LIVE DEVICE MONITOR"))
        val monitor = card()
        monitor.addView(label("Battery temperature, Android thermal state and available RAM.", 11f, muted, false))
        monitor.addView(button("OPEN DEVICE MONITOR", neon) {
            startActivity(Intent(this, DeviceMonitorActivity::class.java))
        }, fullHeight(44))
        page.addView(monitor, bottom(14))

        page.addView(section("DEVICE & GAME SETTINGS"))
        val settings = card()
        settings.addView(setting("Battery optimization", "Open Android battery settings") { openSettings(Settings.ACTION_BATTERY_SAVER_SETTINGS) })
        settings.addView(setting("Display", "Brightness and refresh options") { openSettings(Settings.ACTION_DISPLAY_SETTINGS) })
        settings.addView(setting("Do Not Disturb", "Reduce interruptions") { openSettings(Settings.ACTION_ZEN_MODE_SETTINGS) })
        page.addView(settings)
        page.addView(label("Build 1.1 • Independent free implementation. Macro recording, key mapping and live FPS need separate device-level validation.", 10f, muted, false).apply { gravity=Gravity.CENTER; setPadding(0,dp(16),0,0) })
        setContentView(root)
    }

    private fun overlayAction(mode: String) {
        if (!Settings.canDrawOverlays(this)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            toast("Allow display over other apps, then tap the tool again")
            return
        }
        startService(Intent(this, OverlayService::class.java).putExtra("mode", mode))
    }
    private fun launchGame(pkg:String) { val i=packageManager.getLaunchIntentForPackage(pkg); if(i!=null) startActivity(i) else toast("Game not installed") }
    private fun openSettings(action:String) { try { startActivity(Intent(action)) } catch (_:Exception) { startActivity(Intent(Settings.ACTION_SETTINGS)) } }
    private fun row()=android.widget.LinearLayout(this).apply { orientation=android.widget.LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL }
    private fun card()=android.widget.LinearLayout(this).apply { orientation=android.widget.LinearLayout.VERTICAL; setPadding(dp(14),dp(14),dp(14),dp(14)); background=shape(panel) }
    private fun shape(color:Int)=android.graphics.drawable.GradientDrawable().apply { setColor(color); cornerRadius=dp(16).toFloat(); setStroke(dp(1),Color.rgb(39,58,35)) }
    private fun label(t:String,s:Float,c:Int,b:Boolean)=TextView(this).apply { text=t;textSize=s;setTextColor(c);if(b)setTypeface(null,Typeface.BOLD);setPadding(0,dp(4),0,dp(4)) }
    private fun section(t:String)=label(t,12f,neon,true).apply { setPadding(dp(2),dp(5),0,dp(8)) }
    private fun edit(hintText:String,value:String):EditText=EditText(this).apply { hint=hintText;setText(value);setTextColor(Color.WHITE);setHintTextColor(muted);textSize=14f;inputType=InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_SIGNED; if(hintText=="Profile name")inputType=InputType.TYPE_CLASS_TEXT; setPadding(dp(10),0,dp(10),0); background=shape(Color.rgb(10,16,11)); layoutParams=android.widget.LinearLayout.LayoutParams(-1,dp(46)).apply { bottomMargin=dp(7) } }
    private fun button(t:String,c:Int,action:()->Unit)=TextView(this).apply { text=t;gravity=Gravity.CENTER;textSize=12f;setTypeface(null,Typeface.BOLD);setTextColor(if(c==neon) bg else neon);background=shape(c);setOnClickListener{action()} }
    private fun setting(t:String,sub:String,action:()->Unit):android.view.View { val r=row();val box=android.widget.LinearLayout(this).apply{orientation=android.widget.LinearLayout.VERTICAL};box.addView(label(t,14f,Color.WHITE,true));box.addView(label(sub,10f,muted,false));r.addView(box,android.widget.LinearLayout.LayoutParams(0,-2,1f));r.addView(label("OPEN",11f,neon,true).apply{setOnClickListener{action()}});return r }
    private fun space(w:Int)=android.view.View(this).apply{layoutParams=android.widget.LinearLayout.LayoutParams(w,1)}
    private fun bottom(v:Int)=android.widget.LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(v)}
    private fun fullHeight(h:Int)=android.widget.LinearLayout.LayoutParams(-1,dp(h)).apply{bottomMargin=dp(7)}
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
    private fun toast(s:String)=Toast.makeText(this,s,Toast.LENGTH_SHORT).show()
}
