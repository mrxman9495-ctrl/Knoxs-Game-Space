package com.xeno.knoxsgamespace.ui

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.net.Uri
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.xeno.knoxsgamespace.core.Constants
import com.xeno.knoxsgamespace.services.ScreenFilterService

/** Local preview plus an optional user-enabled translucent tint overlay. */
class ScreenFilterActivity : Activity() {
    private lateinit var sample: TextView
    private var selected="Pure"
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root=LinearLayout(this).apply{orientation=1;setPadding(dp(16),dp(20),dp(16),dp(20));setBackgroundColor(0xFF080C10.toInt())}
        setContentView(android.widget.ScrollView(this).apply{addView(root)})
        root.addView(TextView(this).apply{text="SCREEN FILTER PRESETS";textSize=22f;setTextColor(0xFF50FF96.toInt())})
        root.addView(TextView(this).apply{text="Preview works inside KNOX. Apply Tint Overlay adds a translucent color layer above other apps; it cannot sharpen, reverse or inspect game pixels.";setTextColor(-1);setPadding(0,dp(10),0,dp(14))})
        sample=TextView(this).apply{text="KNOX GAME SPACE\nPreview Area\n1234567890";textSize=24f;gravity=17;setTextColor(Color.WHITE);setBackgroundColor(Color.DKGRAY);setPadding(dp(20),dp(40),dp(20),dp(40))}
        root.addView(sample,LinearLayout.LayoutParams(-1,dp(180)))
        listOf("Hawkeye","Light","Night","Pure","Reverse","Sharpen","Sketch").forEach{preset->root.addView(Button(this).apply{text=preset;setOnClickListener{applyPreview(preset)}})}
        root.addView(Button(this).apply{text="Apply Tint Overlay";setOnClickListener{startTint()}})
        root.addView(Button(this).apply{text="Stop Tint Overlay";setOnClickListener{stopService(Intent(this@ScreenFilterActivity,ScreenFilterService::class.java));toast("Tint overlay stopped")}})
        root.addView(Button(this).apply{text="Close";setOnClickListener{finish()}})
        applyPreview(selected)
    }
    private fun applyPreview(name:String) {
        selected=name
        val(bg,fg)=when(name){
            "Night"->0xFF10182B.toInt() to 0xFF7FA8FF.toInt()
            "Light"->Color.WHITE to Color.BLACK
            "Pure"->Color.BLACK to Color.WHITE
            "Reverse"->Color.WHITE to 0xFF111111.toInt()
            "Sketch"->0xFFDDDDDD.toInt() to 0xFF333333.toInt()
            "Sharpen"->0xFF263238.toInt() to 0xFFFFE082.toInt()
            else->0xFF102B20.toInt() to 0xFF8CFFB5.toInt()
        }
        sample.setBackgroundColor(bg);sample.setTextColor(fg);sample.text="KNOX GAME SPACE\n$name PREVIEW\n1234567890"
    }
    private fun startTint(){
        if(Build.VERSION.SDK_INT>=23&&!Settings.canDrawOverlays(this)){startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:$packageName")));toast("Grant overlay permission, then tap Apply Tint Overlay again");return}
        val mode=selected.lowercase().replace(" ","")
        getSharedPreferences(Constants.PREFS,MODE_PRIVATE).edit().putString("screen_filter_mode",mode).apply()
        try{stopService(Intent(this,ScreenFilterService::class.java));val i=Intent(this,ScreenFilterService::class.java);if(Build.VERSION.SDK_INT>=26)startForegroundService(i) else startService(i);toast("$selected tint overlay started")}
        catch(e:Exception){toast("Could not start overlay: ${e.javaClass.simpleName}")}
    }
    private fun toast(s:String)=Toast.makeText(this,s,Toast.LENGTH_LONG).show()
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
}