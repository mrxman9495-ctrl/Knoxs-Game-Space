package com.xeno.knoxsgamespace.ui

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

/** Presets preview inside KNOX only; no silent global display modification. */
class ScreenFilterActivity : Activity() {
    private lateinit var sample: TextView
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root=LinearLayout(this).apply{orientation=1;setPadding(dp(16),dp(20),dp(16),dp(20));setBackgroundColor(0xFF080C10.toInt())}
        setContentView(root)
        root.addView(TextView(this).apply{text="SCREEN FILTER PRESETS";textSize=22f;setTextColor(0xFF50FF96.toInt())})
        root.addView(TextView(this).apply{text="Local previews only. Applying filters over Free Fire requires a user-approved screen-capture pipeline.";setTextColor(-1);setPadding(0,dp(10),0,dp(14))})
        sample=TextView(this).apply{text="KNOX GAME SPACE\nPreview Area\n1234567890";textSize=24f;gravity=17;setTextColor(Color.WHITE);setBackgroundColor(Color.DKGRAY);setPadding(dp(20),dp(40),dp(20),dp(40))}
        root.addView(sample,LinearLayout.LayoutParams(-1,dp(180)))
        listOf("Hawkeye","Light","Night","Pure","Reverse","Sharpen","Sketch").forEach { preset -> root.addView(Button(this).apply{text=preset;setOnClickListener{applyPreview(preset)}}) }
        root.addView(Button(this).apply{text="Close";setOnClickListener{finish()}})
    }
    private fun applyPreview(name:String) {
        val (bg,fg)=when(name) {
            "Night"->0xFF10182B.toInt() to 0xFF7FA8FF.toInt()
            "Light"->Color.WHITE to Color.BLACK
            "Pure"->Color.BLACK to Color.WHITE
            "Reverse"->Color.WHITE to 0xFF111111.toInt()
            "Sketch"->0xFFDDDDDD.toInt() to 0xFF333333.toInt()
            "Sharpen"->0xFF263238.toInt() to 0xFFFFE082.toInt()
            else->0xFF102B20.toInt() to 0xFF8CFFB5.toInt()
        }
        sample.setBackgroundColor(bg);sample.setTextColor(fg);sample.text="KNOX GAME SPACE\n$name PREVIEW\n1234567890"
        Toast.makeText(this,"$name preview applied in this screen only",Toast.LENGTH_SHORT).show()
    }
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
}