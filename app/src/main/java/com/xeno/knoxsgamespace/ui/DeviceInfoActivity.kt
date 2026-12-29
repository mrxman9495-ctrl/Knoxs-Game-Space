package com.xeno.knoxsgamespace.ui

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.xeno.knoxsgamespace.engine.DeviceMonitor
import com.xeno.knoxsgamespace.core.PermissionManager
import java.util.ArrayDeque
import java.util.Locale

class DeviceInfoActivity:Activity(){
    private lateinit var output:TextView
    private lateinit var graph:TelemetryGraph
    private val monitor by lazy{DeviceMonitor(this)}
    private val handler=Handler(Looper.getMainLooper())
    private val ticker=object:Runnable{override fun run(){refresh();handler.postDelayed(this,1500)}}
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        val root=LinearLayout(this).apply{orientation=1;setPadding(dp(16),dp(20),dp(16),dp(20));setBackgroundColor(0xFF080C10.toInt())}
        setContentView(android.widget.ScrollView(this).apply{addView(root)})
        root.addView(TextView(this).apply{text="DEVICE / PROCESS INFORMATION";textSize=21f;setTextColor(0xFF50FF96.toInt())})
        root.addView(TextView(this).apply{text="Android limits third-party process control. Clear Memory only requests garbage collection for KNOX itself. CPU/GPU temperature may not be exposed.";setTextColor(-1);setPadding(0,dp(8),0,dp(12))})
        output=TextView(this).apply{textSize=14f;setTextColor(-1)};root.addView(output)
        graph=TelemetryGraph();root.addView(TextView(this).apply{text="LIVE DEVICE GRAPH (CPU / RAM %)";setTextColor(0xFF50FF96.toInt());setPadding(0,dp(12),0,dp(6))})
        root.addView(graph,LinearLayout.LayoutParams(-1,dp(180)))
        root.addView(Button(this).apply{text="Refresh Metrics";setOnClickListener{refresh()}})
        root.addView(Button(this).apply {
            text = if (getSharedPreferences("knox_prefs", MODE_PRIVATE).getBoolean("fps_root_enabled", false))
                "Disable Root SurfaceFlinger FPS" else "Enable Root SurfaceFlinger FPS (optional)"
            setOnClickListener {
                val prefs = getSharedPreferences("knox_prefs", MODE_PRIVATE)
                if (prefs.getBoolean("fps_root_enabled", false)) {
                    prefs.edit().putBoolean("fps_root_enabled", false).apply()
                    text = "Enable Root SurfaceFlinger FPS (optional)"
                    android.widget.Toast.makeText(this@DeviceInfoActivity, "Root FPS sampling disabled", android.widget.Toast.LENGTH_SHORT).show()
                } else {
                    text = "Waiting for root approval..."
                    PermissionManager(this@DeviceInfoActivity).requestRoot { granted ->
                        runOnUiThread {
                            if (isFinishing) return@runOnUiThread
                            prefs.edit().putBoolean("fps_root_enabled", granted).apply()
                            text = if (granted) "Disable Root SurfaceFlinger FPS" else "Enable Root SurfaceFlinger FPS (optional)"
                            android.widget.Toast.makeText(
                                this@DeviceInfoActivity,
                                if (granted) "Root approved. Monitor can sample SurfaceFlinger display cadence." else "Root was not granted",
                                android.widget.Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
            }
        })
        root.addView(Button(this).apply{text="Clear KNOX App Memory";setOnClickListener{System.gc();refresh()}})
        root.addView(Button(this).apply{text="Open Android App Storage Settings";setOnClickListener{startActivity(android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:$packageName")))}})
        root.addView(Button(this).apply{text="Close";setOnClickListener{finish()}})
        refresh();handler.postDelayed(ticker,1500)
    }
    private fun refresh(){
        val s=monitor.snapshot();val am=getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi=ActivityManager.MemoryInfo();am.getMemoryInfo(mi)
        val thermal=when(monitor.thermalStatus()){0->"None";1->"Light";2->"Moderate";3->"Severe";4->"Critical";5->"Emergency";6->"Shutdown";else->"Unavailable"}
        val processes=try{am.runningAppProcesses.orEmpty().take(12).joinToString("\n"){"${it.processName} (importance ${it.importance})"}}catch(_:Exception){"Restricted by Android"}
        val ramPercent=if(s.ramTotalMb>0)((s.ramUsedMb*100)/s.ramTotalMb).toInt() else -1
        graph.addSample(s.cpuUsagePercent,ramPercent)
        output.text="""
            Device: ${s.model}
            OS: ${s.androidVersion}
            CPU usage: ${if(s.cpuUsagePercent>=0)"${s.cpuUsagePercent}%" else "Sampling / unavailable"}
            RAM used: ${s.ramUsedMb} / ${s.ramTotalMb} MB
            System available RAM: ${mi.availMem/(1024*1024)} MB
            Storage free: ${s.storageFreeMb} / ${s.storageTotalMb} MB
            Battery: ${s.batteryPercent}%
            Battery temperature: ${if(s.batteryTempC>=0)String.format(Locale.getDefault(),"%.1f°C",s.batteryTempC) else "Unavailable"}
            Thermal status: $thermal
            Root SurfaceFlinger sampling: ${if(getSharedPreferences("knox_prefs", MODE_PRIVATE).getBoolean("fps_root_enabled", false)) "Enabled (display cadence, not per-game FPS)" else "Disabled"}

            Visible process list (Android-limited):
            $processes
        """.trimIndent()
    }
    override fun onDestroy(){handler.removeCallbacksAndMessages(null);super.onDestroy()}
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()

    private inner class TelemetryGraph:View(this@DeviceInfoActivity){
        private val cpu=ArrayDeque<Int>();private val ram=ArrayDeque<Int>()
        private val paint=Paint(Paint.ANTI_ALIAS_FLAG)
        fun addSample(c:Int,r:Int){cpu.addLast(c.coerceIn(0,100));ram.addLast(r.coerceIn(0,100));while(cpu.size>60)cpu.removeFirst();while(ram.size>60)ram.removeFirst();invalidate()}
        override fun onDraw(canvas:Canvas){
            super.onDraw(canvas);canvas.drawColor(0xFF111A20.toInt())
            paint.color=0xFF33434B.toInt();paint.strokeWidth=1f
            for(i in 1..4){val y=height*i/5f;canvas.drawLine(0f,y,width.toFloat(),y,paint)}
            drawSeries(canvas,cpu.toList(),0xFF50FF96.toInt())
            drawSeries(canvas,ram.toList(),0xFF57B7FF.toInt())
            paint.color=Color.WHITE;paint.textSize=dp(11).toFloat();canvas.drawText("CPU",dp(8).toFloat(),dp(16).toFloat(),paint);canvas.drawText("RAM",dp(48).toFloat(),dp(16).toFloat(),paint)
        }
        private fun drawSeries(canvas:Canvas,values:List<Int>,color:Int){
            if(values.size<2)return;paint.color=color;paint.strokeWidth=dp(2).toFloat();paint.style=Paint.Style.STROKE
            val path=android.graphics.Path()
            values.forEachIndexed{i,v->val x=i.toFloat()/(values.size-1)*width;val y=height-(v/100f*height);if(i==0)path.moveTo(x,y)else path.lineTo(x,y)}
            canvas.drawPath(path,paint);paint.style=Paint.Style.FILL
        }
    }
}