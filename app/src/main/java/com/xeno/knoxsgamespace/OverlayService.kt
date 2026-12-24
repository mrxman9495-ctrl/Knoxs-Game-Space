package com.xeno.knoxsgamespace

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

class OverlayService : Service() {
    private var windowManager: WindowManager? = null
    private val views = mutableListOf<android.view.View>()
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this)) { stopSelf(); return START_NOT_STICKY }
        clearViews()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        when (intent?.getStringExtra("mode")) {
            "crosshair" -> showCrosshair()
            else -> showPanel()
        }
        return START_NOT_STICKY
    }

    private fun params(w:Int,h:Int,gravity:Int=Gravity.TOP or Gravity.START):WindowManager.LayoutParams {
        val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE
        return WindowManager.LayoutParams(w,h,type,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT).apply { this.gravity=gravity; x=80; y=220 }
    }
    private fun showCrosshair() {
        val cross = TextView(this).apply { text="＋"; textSize=42f; setTextColor(Color.GREEN); gravity=Gravity.CENTER; setShadowLayer(4f,0f,0f,Color.BLACK) }
        add(cross, params(90,90,Gravity.CENTER))
    }
    private fun showPanel() {
        val panel=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(12,10,12,10); background=GradientDrawable().apply{setColor(Color.argb(230,10,18,11));cornerRadius=22f;setStroke(2,Color.GREEN)} }
        val title=TextView(this).apply{text="KNOX • GAME PANEL";setTextColor(Color.GREEN);textSize=12f;setTypeface(null,Typeface.BOLD);gravity=Gravity.CENTER}
        panel.addView(title)
        val prefs=getSharedPreferences("knox_tools",MODE_PRIVATE)
        val startMacro=TextView(this).apply{text="START SAVED MACRO";setTextColor(Color.WHITE);textSize=12f;gravity=Gravity.CENTER;setPadding(8,12,8,12);setOnClickListener{
            prefs.edit().putBoolean("tap_enabled",false).putBoolean("macro_enabled",true).putInt("macro_index",0).apply()
        }}
        panel.addView(startMacro)
        val stop=TextView(this).apply{text="STOP ALL AUTOMATION";setTextColor(Color.WHITE);textSize=12f;gravity=Gravity.CENTER;setPadding(8,12,8,12);setOnClickListener{
            prefs.edit().putBoolean("tap_enabled",false).putBoolean("macro_enabled",false).apply()
        }}
        panel.addView(stop)
        val close=TextView(this).apply{text="CLOSE PANEL";setTextColor(Color.GREEN);textSize=12f;gravity=Gravity.CENTER;setPadding(8,8,8,8);setOnClickListener{stopSelf()}}
        panel.addView(close)
        add(panel,params(220,-2))
    }
    private fun add(view:android.view.View,p:WindowManager.LayoutParams){windowManager?.addView(view,p);views.add(view)}
    private fun clearViews(){views.forEach{try{windowManager?.removeView(it)}catch(_:Exception){}};views.clear()}
    override fun onDestroy(){clearViews();super.onDestroy()}
}