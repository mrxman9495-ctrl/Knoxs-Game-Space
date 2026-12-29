package com.xeno.knoxsgamespace.ui

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.xeno.knoxsgamespace.engine.DeviceMonitor
import java.util.Locale

class DeviceInfoActivity : Activity() {
    private lateinit var output: TextView
    private val monitor by lazy { DeviceMonitor(this) }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root=LinearLayout(this).apply{orientation=1;setPadding(dp(16),dp(20),dp(16),dp(20));setBackgroundColor(0xFF080C10.toInt())}
        setContentView(root)
        root.addView(TextView(this).apply{text="DEVICE / PROCESS INFORMATION";textSize=21f;setTextColor(0xFF50FF96.toInt())})
        root.addView(TextView(this).apply{text="Android limits third-party process control. Clear Memory only requests garbage collection for KNOX itself.";setTextColor(-1);setPadding(0,dp(8),0,dp(12))})
        output=TextView(this).apply{textSize=15f;setTextColor(-1)};root.addView(output)
        root.addView(Button(this).apply{text="Refresh Metrics";setOnClickListener{refresh()}})
        root.addView(Button(this).apply{text="Clear KNOX App Memory";setOnClickListener{System.gc();refresh()}})
        root.addView(Button(this).apply{text="Open Android App Storage Settings";setOnClickListener{startActivity(android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:$packageName")))}})
        root.addView(Button(this).apply{text="Close";setOnClickListener{finish()}})
        refresh()
    }
    private fun refresh() {
        val s=monitor.snapshot()
        val am=getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi=ActivityManager.MemoryInfo();am.getMemoryInfo(mi)
        val thermal=when(monitor.thermalStatus()){0->"None";1->"Light";2->"Moderate";3->"Severe";4->"Critical";5->"Emergency";6->"Shutdown";else->"Unavailable"}
        val processes=try{am.runningAppProcesses.orEmpty().take(12).joinToString("\n"){"${it.processName} (importance ${it.importance})"}}catch(_:Exception){"Restricted by Android"}
        output.text="""
            Device: ${s.model}
            OS: ${s.androidVersion}
            CPU usage: ${if(s.cpuUsagePercent>=0)"${s.cpuUsagePercent}%" else "Unavailable"}
            RAM used: ${s.ramUsedMb} / ${s.ramTotalMb} MB
            System available RAM: ${mi.availMem/(1024*1024)} MB
            Storage free: ${s.storageFreeMb} / ${s.storageTotalMb} MB
            Battery: ${s.batteryPercent}%
            Battery temperature: ${if(s.batteryTempC>=0)String.format(Locale.getDefault(),"%.1f°C",s.batteryTempC) else "Unavailable"}
            Thermal status: $thermal

            Visible process list (Android-limited):
            $processes
        """.trimIndent()
    }
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
}