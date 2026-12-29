package com.xeno.knoxsgamespace.services

import android.app.Notification
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.xeno.knoxsgamespace.core.Constants

/** User-operated pointer and gesture overlay. Actions require explicit Accessibility permission. */
class VirtualControllerService : Service() {
    private lateinit var wm: WindowManager
    private val views = mutableListOf<View>()
    private var pointerX = 0
    private var pointerY = 0
    private var pointer: TextView? = null
    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) { stopSelf(); return }
        startForeground(Constants.NOTIF_ID_KEYMAP + 10, notification())
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        pointerX = resources.displayMetrics.widthPixels / 2
        pointerY = resources.displayMetrics.heightPixels / 2
        addPointer(); addPad()
    }
    private fun addPointer() {
        val v = TextView(this).apply { text="＋";textSize=25f;gravity=Gravity.CENTER;setTextColor(Color.WHITE);setBackgroundColor(0xCC087F55.toInt());contentDescription="Drag to move virtual pointer" }
        val p = params(dp(48),dp(48),WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
        p.x=pointerX;p.y=pointerY
        v.setOnTouchListener(object:View.OnTouchListener {
            var sx=0f;var sy=0f;var ox=0;var oy=0
            override fun onTouch(view:View,event:android.view.MotionEvent):Boolean {
                when(event.actionMasked) {
                    android.view.MotionEvent.ACTION_DOWN->{sx=event.rawX;sy=event.rawY;ox=p.x;oy=p.y;return true}
                    android.view.MotionEvent.ACTION_MOVE->{p.x=(ox+event.rawX-sx).toInt().coerceIn(0,resources.displayMetrics.widthPixels-dp(48));p.y=(oy+event.rawY-sy).toInt().coerceIn(0,resources.displayMetrics.heightPixels-dp(48));pointerX=p.x+dp(24);pointerY=p.y+dp(24);try{wm.updateViewLayout(v,p)}catch(_:Exception){};return true}
                };return true
            }
        })
        try{wm.addView(v,p);views.add(v);pointer=v}catch(_:Exception){stopSelf()}
    }
    private fun addPad() {
        val root=LinearLayout(this).apply{orientation=1;setPadding(dp(8),dp(8),dp(8),dp(8));setBackgroundColor(0xDD101820.toInt())}
        root.addView(TextView(this).apply{text="KNOX POINTER / JOYSTICK";setTextColor(0xFF50FF96.toInt());textSize=12f;gravity=Gravity.CENTER})
        row(root,listOf("↑" to {move(0,-dp(24))}))
        row(root,listOf("←" to {move(-dp(24),0)},"TAP" to {tap()},"→" to {move(dp(24),0)}))
        row(root,listOf("↓" to {move(0,dp(24))}))
        row(root,listOf("SCROLL ↑" to {scroll(-1)},"SCROLL ↓" to {scroll(1)}))
        row(root,listOf("LONG PRESS" to {longPress()}))
        row(root,listOf("DRAG / FREE LOOK" to {freeLook()},"CLOSE" to {stopSelf()}))
        val p=params(WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL)
        p.gravity=Gravity.BOTTOM or Gravity.END;p.x=dp(12);p.y=dp(90)
        try{wm.addView(root,p);views.add(root)}catch(_:Exception){stopSelf()}
    }
    private fun row(root:LinearLayout,actions:List<Pair<String,()->Unit>>) {
        val line=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER}
        actions.forEach{(label,action)->line.addView(Button(this).apply{text=label;textSize=10f;setOnClickListener{action()}},LinearLayout.LayoutParams(0,dp(42),1f).apply{setMargins(dp(2),dp(2),dp(2),dp(2))})}
        root.addView(line)
    }
    private fun move(dx:Int,dy:Int) {
        pointerX=(pointerX+dx).coerceIn(dp(24),resources.displayMetrics.widthPixels-dp(24))
        pointerY=(pointerY+dy).coerceIn(dp(24),resources.displayMetrics.heightPixels-dp(24))
        val v=pointer?:return;val p=v.layoutParams as WindowManager.LayoutParams;p.x=pointerX-dp(24);p.y=pointerY-dp(24)
        try{wm.updateViewLayout(v,p)}catch(_:Exception){}
    }
    private fun tap(){if(MacroAccessibilityService.instance?.dispatchTap(pointerX,pointerY,55L)!=true)android.widget.Toast.makeText(this,"Enable KNOX Accessibility first",0).show()}
    private fun longPress(){if(MacroAccessibilityService.instance?.dispatchTap(pointerX,pointerY,900L)!=true)android.widget.Toast.makeText(this,"Enable KNOX Accessibility first",0).show()}
    private fun scroll(direction:Int){val endY=(pointerY+direction*dp(180)).coerceIn(0,resources.displayMetrics.heightPixels-1);MacroAccessibilityService.instance?.dispatchSwipe(pointerX,pointerY,pointerX,endY,280L)}
    private fun freeLook(){val x2=(pointerX+dp(130)).coerceIn(0,resources.displayMetrics.widthPixels-1);val y2=(pointerY-dp(60)).coerceIn(0,resources.displayMetrics.heightPixels-1);MacroAccessibilityService.instance?.dispatchSwipe(pointerX,pointerY,x2,y2,420L)}
    private fun params(w:Int,h:Int,flags:Int)=WindowManager.LayoutParams(w,h,if(Build.VERSION.SDK_INT>=26)WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,flags,PixelFormat.TRANSLUCENT)
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt().coerceAtLeast(1)
    private fun notification():Notification=NotificationCompat.Builder(this,Constants.CHANNEL_ID).setContentTitle("KNOX Virtual Controller").setContentText("Pointer and gesture controls active").setSmallIcon(android.R.drawable.ic_menu_directions).setOngoing(true).build()
    override fun onDestroy(){views.forEach{try{wm.removeView(it)}catch(_:Exception){}};views.clear();pointer=null;super.onDestroy()}
    override fun onBind(intent:Intent?):IBinder?=null
}