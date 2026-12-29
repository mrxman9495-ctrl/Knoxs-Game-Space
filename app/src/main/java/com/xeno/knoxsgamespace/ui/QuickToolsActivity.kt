package com.xeno.knoxsgamespace.ui

import android.app.Activity
import android.app.AlertDialog
import android.app.NotificationManager
import android.content.Context
import android.os.Bundle
import android.os.CountDownTimer
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class QuickToolsActivity : Activity() {
    private lateinit var status: TextView
    private val handler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor()
    private var watchStarted = 0L
    private var watchAccumulated = 0L
    private var watchRunning = false
    private var timer: CountDownTimer? = null
    private var sessionStarted = 0L
    private val ticker = object : Runnable {
        override fun run() {
            if (watchRunning) status.text = "Stopwatch: ${format(watchAccumulated + System.currentTimeMillis() - watchStarted)}"
            handler.postDelayed(this, 250)
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply { orientation = 1; gravity = Gravity.TOP; setPadding(dp(18),dp(22),dp(18),dp(22)); setBackgroundColor(0xFF080C10.toInt()) }
        setContentView(root)
        root.addView(TextView(this).apply { text="KNOX QUICK GAMING TOOLS"; textSize=22f; setTextColor(0xFF50FF96.toInt()) })
        status = TextView(this).apply { text="Ready"; textSize=16f; setTextColor(-1); setPadding(0,dp(16),0,dp(16)) }
        root.addView(status)
        addButton(root,"Start Stopwatch") { if (!watchRunning) { watchStarted=System.currentTimeMillis(); watchRunning=true; handler.post(ticker) } }
        addButton(root,"Pause Stopwatch") { if(watchRunning){watchAccumulated+=System.currentTimeMillis()-watchStarted;watchRunning=false};status.text="Stopwatch: ${format(watchAccumulated)}" }
        addButton(root,"Reset Stopwatch") { watchAccumulated=0;watchRunning=false;status.text="Stopwatch: 00:00:00" }
        addButton(root,"Start Session Timer") { sessionStarted=System.currentTimeMillis();getPreferences(0).edit().putLong("session_started",sessionStarted).apply();status.text="Session started" }
        addButton(root,"Stop Session Timer") { val start=if(sessionStarted>0)sessionStarted else getPreferences(0).getLong("session_started",0L);if(start<=0)toast("No active session") else {status.text="Last session: ${format(System.currentTimeMillis()-start)}";sessionStarted=0;getPreferences(0).edit().remove("session_started").apply()} }
        addButton(root,"Countdown Timer") { askCountdown() }
        addButton(root,"Keep Screen On") { window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);toast("Screen stays on while this screen is open") }
        addButton(root,"Restore Screen Timeout") { window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);toast("Normal timeout restored") }
        addButton(root,"Toggle Do Not Disturb") { toggleDnd() }
        addButton(root,"Ping Test (Cloudflare HTTPS)") { pingTest() }
        addButton(root,"Close") { finish() }
        handler.post(ticker)
    }
    private fun askCountdown() {
        val input=EditText(this).apply { hint="Seconds";inputType=android.text.InputType.TYPE_CLASS_NUMBER;setText("300") }
        AlertDialog.Builder(this).setTitle("Countdown timer").setView(input).setPositiveButton("Start"){_,_->val seconds=input.text.toString().toLongOrNull()?.coerceIn(1L,86400L)?:300L;timer?.cancel();timer=object:CountDownTimer(seconds*1000,1000){override fun onTick(ms:Long){status.text="Timer: ${ms/1000}s remaining"};override fun onFinish(){status.text="Timer finished";toast("Gaming timer finished")}}.start()}.setNegativeButton("Cancel",null).show()
    }
    private fun toggleDnd() {
        val nm=getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if(!nm.isNotificationPolicyAccessGranted){toast("Grant Do Not Disturb access");startActivity(android.content.Intent(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));return}
        val next=if(nm.currentInterruptionFilter==NotificationManager.INTERRUPTION_FILTER_NONE)NotificationManager.INTERRUPTION_FILTER_ALL else NotificationManager.INTERRUPTION_FILTER_NONE
        nm.setInterruptionFilter(next);status.text=if(next==NotificationManager.INTERRUPTION_FILTER_NONE)"Do Not Disturb enabled" else "Do Not Disturb disabled"
    }
    private fun pingTest() {
        status.text="Testing network latency…"
        executor.execute {
            val start=System.nanoTime()
            val result=try { val c=URL("https://www.cloudflare.com/").openConnection() as HttpURLConnection;c.connectTimeout=4000;c.readTimeout=4000;c.requestMethod="HEAD";c.connect();val code=c.responseCode;c.disconnect();"${(System.nanoTime()-start)/1_000_000} ms (HTTPS $code)" } catch(e:Exception){"Failed: ${e.javaClass.simpleName}"}
            runOnUiThread { status.text="Network latency: $result" }
        }
    }
    private fun addButton(root:LinearLayout,label:String,action:()->Unit){root.addView(Button(this).apply{text=label;setOnClickListener{action()}},LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(7)})}
    private fun format(ms:Long):String{val s=ms/1000;return "%02d:%02d:%02d".format(s/3600,(s/60)%60,s%60)}
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
    private fun toast(s:String)=Toast.makeText(this,s,Toast.LENGTH_SHORT).show()
    override fun onDestroy(){handler.removeCallbacksAndMessages(null);timer?.cancel();executor.shutdownNow();super.onDestroy()}
}