package com.xeno.knoxsgamespace.ui

import android.app.AlertDialog
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.xeno.knoxsgamespace.R
import com.xeno.knoxsgamespace.core.Constants
import com.xeno.knoxsgamespace.core.PermissionManager
import com.xeno.knoxsgamespace.data.MacroEvent
import com.xeno.knoxsgamespace.data.MacroProfile
import com.xeno.knoxsgamespace.data.MacroSerializer
import com.xeno.knoxsgamespace.services.MacroAccessibilityService
import kotlin.math.hypot

class MacroEditorActivity : AppCompatActivity() {
    private val prefs by lazy { getSharedPreferences(Constants.PREFS, MODE_PRIVATE) }
    private val events = mutableListOf<MacroEvent>()
    private lateinit var eventView: TextView
    private lateinit var nameInput: EditText
    private lateinit var repeatInput: EditText
    private lateinit var x1: EditText
    private lateinit var y1: EditText
    private lateinit var x2: EditText
    private lateinit var y2: EditText
    private lateinit var duration: EditText
    private lateinit var delay: EditText
    private lateinit var loopInput: CheckBox

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_macro_editor)
        nameInput=findViewById(R.id.etName);repeatInput=findViewById(R.id.etRepeat)
        x1=findViewById(R.id.etX1);y1=findViewById(R.id.etY1);x2=findViewById(R.id.etX2);y2=findViewById(R.id.etY2)
        duration=findViewById(R.id.etDuration);delay=findViewById(R.id.etDelay);eventView=findViewById(R.id.tvEvents)
        findViewById<Button>(R.id.btnAddTap).setOnClickListener{addEvent("TAP")}
        findViewById<Button>(R.id.btnAddHold).setOnClickListener{addEvent("HOLD")}
        findViewById<Button>(R.id.btnAddSwipe).setOnClickListener{addEvent("SWIPE")}
        findViewById<Button>(R.id.btnSave).setOnClickListener{saveMacro()}
        findViewById<Button>(R.id.btnPlay).setOnClickListener{playMacro()}
        findViewById<Button>(R.id.btnStop).setOnClickListener{MacroAccessibilityService.instance?.stopMacro();toast("Macro stopped")}
        val root=findViewById<LinearLayout>(R.id.macroRoot)
        loopInput = CheckBox(this).apply {
            text = "Loop continuously until Stop is pressed"
            setTextColor(Color.WHITE)
        }
        root.addView(loopInput)
        root.addView(TextView(this).apply{text="RECORD GESTURES ON THIS PAD";textSize=16f;setTextColor(0xFF50FF96.toInt());setPadding(0,dp(16),0,dp(6))})
        root.addView(GesturePadView(),LinearLayout.LayoutParams(-1,dp(210)))
        addButton(root,"Remove Last Event"){if(events.isNotEmpty()){events.removeAt(events.lastIndex);renderEvents()}}
        addButton(root,"Clear Events"){events.clear();renderEvents()}
        addButton(root,"Load Saved Macro"){loadSavedMacro()}
        addButton(root,"Delete Saved Macro"){deleteSavedMacro()}
        renderEvents()
    }

    private fun addEvent(type:String) {
        if(events.size>=Constants.MAX_MACRO_EVENTS){toast("Maximum ${Constants.MAX_MACRO_EVENTS} events reached");return}
        val sx=x1.number(0);val sy=y1.number(0);val ex=if(type=="SWIPE")x2.number(sx) else sx;val ey=if(type=="SWIPE")y2.number(sy) else sy
        events+=MacroEvent(type,sx,sy,ex,ey,duration.number(80).toLong().coerceIn(20L,60000L),delay.number(150).toLong().coerceIn(0L,60000L))
        renderEvents()
    }
    private fun addRecordedGesture(type:String,sx:Int,sy:Int,ex:Int,ey:Int,durationMs:Long) {
        if(events.size>=Constants.MAX_MACRO_EVENTS){toast("Maximum event limit reached");return}
        events+=MacroEvent(type,sx,sy,ex,ey,durationMs.coerceIn(20L,60000L),delay.number(150).toLong().coerceIn(0L,60000L))
        x1.setText(sx.toString());y1.setText(sy.toString());x2.setText(ex.toString());y2.setText(ey.toString());duration.setText(durationMs.toString())
        renderEvents()
    }
    private fun saveMacro() {
        if(events.isEmpty()){toast("Record or add at least one gesture first");return}
        val name=nameInput.text.toString().trim().ifBlank{"Macro ${System.currentTimeMillis()%10000}"}
        val profile=MacroProfile(name,events.toList(),repeatInput.number(1).coerceIn(1,Constants.MAX_REPEAT_COUNT),loopInput.isChecked)
        val list=MacroSerializer.deserialize(prefs.getString(Constants.KEY_MACRO_PROFILES,"").orEmpty()).filterNot{it.name==name}.toMutableList()
        list+=profile;prefs.edit().putString(Constants.KEY_MACRO_PROFILES,MacroSerializer.serialize(list)).apply()
        toast("Saved ${profile.events.size} gestures in $name")
    }
    private fun loadSavedMacro() {
        val list=MacroSerializer.deserialize(prefs.getString(Constants.KEY_MACRO_PROFILES,"").orEmpty())
        if(list.isEmpty()){toast("No saved macros");return}
        AlertDialog.Builder(this).setTitle("Choose macro").setItems(list.map{it.name}.toTypedArray()){_,which->
            val selected=list[which];events.clear();events.addAll(selected.events);nameInput.setText(selected.name);repeatInput.setText(selected.repeatCount.toString());loopInput.isChecked=selected.loop;renderEvents();toast("Loaded ${selected.name}")
        }.setNegativeButton("Cancel",null).show()
    }
    private fun deleteSavedMacro() {
        val list = MacroSerializer.deserialize(prefs.getString(Constants.KEY_MACRO_PROFILES, "").orEmpty())
        if (list.isEmpty()) { toast("No saved macros"); return }
        AlertDialog.Builder(this).setTitle("Delete saved macro")
            .setItems(list.map { it.name }.toTypedArray()) { _, which ->
                val selected = list[which]
                val remaining = list.filterNot { it.name == selected.name }
                prefs.edit().putString(Constants.KEY_MACRO_PROFILES, MacroSerializer.serialize(remaining)).apply()
                if (nameInput.text.toString().trim() == selected.name) {
                    nameInput.setText("")
                    events.clear()
                    renderEvents()
                }
                toast("Deleted ${selected.name}")
            }.setNegativeButton("Cancel", null).show()
    }

    private fun playMacro() {
        val list=MacroSerializer.deserialize(prefs.getString(Constants.KEY_MACRO_PROFILES,"").orEmpty())
        val profile=list.lastOrNull{it.name==nameInput.text.toString().trim()}?:list.lastOrNull()
        if(profile==null){toast("Save a macro first");return}
        val pm=PermissionManager(this)
        if(!pm.hasAccessibilityPermission()){toast("Enable KNOX Macro Accessibility first");pm.openAccessibilitySettings();return}
        val service=MacroAccessibilityService.instance
        if(service==null){toast("Accessibility service is not connected");return}
        if(!service.playMacro(profile))toast("Macro could not start") else toast("Playing ${profile.name}")
    }
    private fun renderEvents(){eventView.text=if(events.isEmpty())"No events recorded" else events.mapIndexed{i,e->"${i+1}. ${e.type}: (${e.x1},${e.y1}) → (${e.x2},${e.y2}), ${e.durationMs}ms, wait ${e.delayAfterMs}ms"}.joinToString("\n")}
    private fun addButton(root:LinearLayout,label:String,action:()->Unit){root.addView(Button(this).apply{text=label;setOnClickListener{action()}},LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(6)})}
    private fun EditText.number(default:Int)=text.toString().toIntOrNull()?:default
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
    private fun toast(s:String)=Toast.makeText(this,s,Toast.LENGTH_SHORT).show()

    private inner class GesturePadView:View(this@MacroEditorActivity) {
        private val paint=Paint(Paint.ANTI_ALIAS_FLAG)
        private var downX=0f;private var downY=0f;private var downAt=0L;private var currentX=0f;private var currentY=0f
        init{setBackgroundColor(0xFF17232B.toInt());contentDescription="Gesture recording pad. Draw a swipe or tap and hold to record."}
        override fun onDraw(canvas:Canvas){
            super.onDraw(canvas);paint.color=0xFF38534A.toInt();paint.strokeWidth=1f
            for(i in 1..3){val x=width*i/4f;val y=height*i/4f;canvas.drawLine(x,0f,x,height.toFloat(),paint);canvas.drawLine(0f,y,width.toFloat(),y,paint)}
            paint.color=0xFF50FF96.toInt();paint.textSize=dp(14).toFloat();canvas.drawText("Touch / draw here to record",dp(12).toFloat(),dp(24).toFloat(),paint)
            if(downAt>0){paint.strokeWidth=dp(3).toFloat();canvas.drawLine(downX,downY,currentX,currentY,paint);canvas.drawCircle(downX,downY,dp(6).toFloat(),paint)}
        }
        override fun onTouchEvent(event:MotionEvent):Boolean{
            when(event.actionMasked){
                MotionEvent.ACTION_DOWN->{downX=event.x;downY=event.y;currentX=event.x;currentY=event.y;downAt=event.eventTime;invalidate();return true}
                MotionEvent.ACTION_MOVE->{currentX=event.x;currentY=event.y;invalidate();return true}
                MotionEvent.ACTION_UP->{
                    currentX=event.x;currentY=event.y
                    val elapsed=(event.eventTime-downAt).coerceAtLeast(20L)
                    val dist=hypot((currentX-downX).toDouble(),(currentY-downY).toDouble())
                    val sw=dist>dp(35)
                    val type=if(sw)"SWIPE" else if(elapsed>=450)"HOLD" else "TAP"
                    val dm=resources.displayMetrics
                    fun sx(v:Float)=(v/width.coerceAtLeast(1)*dm.widthPixels).toInt().coerceIn(0,dm.widthPixels-1)
                    fun sy(v:Float)=(v/height.coerceAtLeast(1)*dm.heightPixels).toInt().coerceIn(0,dm.heightPixels-1)
                    val ax=sx(downX);val ay=sy(downY);val bx=sx(currentX);val by=sy(currentY)
                    addRecordedGesture(type,ax,ay,bx,by,if(type=="TAP")60L else elapsed)
                    downAt=0;invalidate();return true
                }
                MotionEvent.ACTION_CANCEL->{downAt=0;invalidate();return true}
            }
            return true
        }
    }
}