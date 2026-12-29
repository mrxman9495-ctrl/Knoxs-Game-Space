package com.xeno.knoxsgamespace.ui

import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import com.xeno.knoxsgamespace.core.Constants
import com.xeno.knoxsgamespace.services.VirtualControllerService
import com.xeno.knoxsgamespace.services.ScreenFilterService
import com.xeno.knoxsgamespace.services.MacroAccessibilityService

/** User-facing controls for Android features that are actually exposed to third-party apps. */
class AdvancedToolsActivity : Activity() {
    private val prefs by lazy { getSharedPreferences(Constants.PREFS, MODE_PRIVATE) }
    private lateinit var status: TextView
    private var brightness = 128
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root=LinearLayout(this).apply{orientation=1;setPadding(dp(16),dp(18),dp(16),dp(24));setBackgroundColor(0xFF080C10.toInt())}
        setContentView(android.widget.ScrollView(this).apply{addView(root)})
        root.addView(TextView(this).apply{text="ADVANCED GAME CONTROLS";textSize=22f;setTextColor(0xFF50FF96.toInt())})
        root.addView(TextView(this).apply{text="Virtual input requires both Overlay and the user-enabled KNOX Accessibility service. Game-specific compatibility varies.";setTextColor(Color.LTGRAY);setPadding(0,dp(8),0,dp(12))})
        status=TextView(this).apply{text="Ready";setTextColor(Color.WHITE);textSize=14f};root.addView(status)
        addButton(root,"Start Virtual Mouse / Joystick") { startVirtualController() }
        addButton(root,"Stop Virtual Mouse / Joystick") { stopService(Intent(this,VirtualControllerService::class.java)) }
        addButton(root,"Open Android Magnification Settings") { openSettings(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        addButton(root,"Open Sound & Audio Effects Settings") { openSettings(Intent(Settings.ACTION_SOUND_SETTINGS)) }
        addButton(root,"Open Display / Refresh Rate Settings") { openSettings(Intent(Settings.ACTION_DISPLAY_SETTINGS)) }
        addButton(root,"Screen Filter Overlay: Start") {
            if(!Settings.canDrawOverlays(this)){openSettings(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,android.net.Uri.parse("package:$packageName")));return@addButton}
            prefs.edit().putString("screen_filter_mode","night").apply()
            try{startForegroundService(Intent(this,ScreenFilterService::class.java));status.text="Screen tint overlay started"}catch(e:Exception){status.text="Could not start filter: ${e.javaClass.simpleName}"}
        }
        addButton(root,"Screen Filter Overlay: Stop") { stopService(Intent(this,ScreenFilterService::class.java));status.text="Screen tint overlay stopped" }
        addBrightnessControl(root)
        addButton(root,"Use System Screen Lock") { openSettings(Intent(Settings.ACTION_SECURITY_SETTINGS));status.text="Use your device's normal lock controls. Device-admin locking is not enabled by default." }
        addButton(root,"Open Orientation / Rotation Settings") { openSettings(Intent(Settings.ACTION_DISPLAY_SETTINGS)) }
        addButton(root,"Touch / Gesture Statistics") {
            val count=prefs.getInt("knox_gesture_count",0)
            status.text="KNOX-issued gestures this install: $count\nAndroid does not expose raw Free Fire touch events to ordinary apps."
        }
        addButton(root,"RC Adjustment / Calibration") { showCalibration(root) }
        addButton(root,"Close") { finish() }
    }
    private fun lockScreen() {
        val dpm=getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val admin=ComponentName(this,com.knox.gamespace.KnoxAdminReceiver::class.java)
        if(dpm.isAdminActive(admin)){try{dpm.lockNow()}catch(e:Exception){status.text="Lock failed: ${e.javaClass.simpleName}"};return}
        val request=Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
            .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN,admin)
            .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION,"KNOX uses this only when you tap Screen Off to lock your own device.")
        startActivityForResult(request,710)
        status.text="Approve Device Admin, then tap Screen Off again."
    }
    private fun startVirtualController() {
        if(!Settings.canDrawOverlays(this)){openSettings(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,android.net.Uri.parse("package:$packageName")));status.text="Grant Overlay permission, then start again";return}
        if(MacroAccessibilityService.instance==null){openSettings(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));status.text="Enable KNOX Macro Accessibility, then start again";return}
        try{startForegroundService(Intent(this,VirtualControllerService::class.java));status.text="Virtual controller running"}catch(e:Exception){status.text="Start failed: ${e.javaClass.simpleName}"}
    }
    private fun addBrightnessControl(root:LinearLayout) {
        root.addView(TextView(this).apply{text="In-app brightness";setTextColor(0xFF50FF96.toInt());setPadding(0,dp(12),0,0)})
        val seek=SeekBar(this).apply{max=255;progress=128}
        root.addView(seek)
        seek.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
            override fun onProgressChanged(bar:SeekBar?,value:Int,fromUser:Boolean){brightness=value;window.attributes=window.attributes.apply{screenBrightness=(value/255f).coerceIn(0.02f,1f)}}
            override fun onStartTrackingTouch(bar:SeekBar?){}
            override fun onStopTrackingTouch(bar:SeekBar?){}
        })
        addButton(root,"Open System Brightness Settings") { openSettings(Intent(Settings.ACTION_DISPLAY_SETTINGS)) }
    }
    private fun showCalibration(root:LinearLayout) {
        val x=android.widget.EditText(this).apply{hint="Horizontal offset (-100..100)";inputType=2;setText(prefs.getInt("rc_offset_x",0).toString())}
        val y=android.widget.EditText(this).apply{hint="Vertical offset (-100..100)";inputType=2;setText(prefs.getInt("rc_offset_y",0).toString())}
        val box=LinearLayout(this).apply{orientation=1};box.addView(x);box.addView(y)
        android.app.AlertDialog.Builder(this).setTitle("RC / control calibration").setMessage("Stores reference offsets only; it does not change Free Fire recoil, aim or internal settings.").setView(box)
            .setPositiveButton("Save"){_,_->prefs.edit().putInt("rc_offset_x",x.text.toString().toIntOrNull()?.coerceIn(-100,100)?:0).putInt("rc_offset_y",y.text.toString().toIntOrNull()?.coerceIn(-100,100)?:0).apply();status.text="Calibration reference saved"}
            .setNegativeButton("Cancel",null).show()
    }
    private fun addButton(root:LinearLayout,label:String,action:()->Unit){root.addView(Button(this).apply{text=label;setOnClickListener{action()}},LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(7)})}
    private fun openSettings(intent:Intent){try{startActivity(intent)}catch(_:Exception){startActivity(Intent(Settings.ACTION_SETTINGS))}}
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
}