package com.xeno.knoxsgamespace.ui

import android.app.Activity
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import com.xeno.knoxsgamespace.engine.GameLibraryManager
import com.xeno.knoxsgamespace.core.Constants

/** Per-game convenience presets. No CPU/GPU overclock, memory injection or anti-cheat changes. */
class GameModeActivity:Activity(){
    private val prefs by lazy{getSharedPreferences(Constants.PREFS,MODE_PRIVATE)}
    private lateinit var games:List<GameLibraryManager.GameEntry>
    private lateinit var spinner:Spinner
    private lateinit var info:TextView
    private var selectedPreset="Performance"
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        val root=LinearLayout(this).apply{orientation=1;setPadding(dp(16),dp(20),dp(16),dp(24));setBackgroundColor(0xFF080C10.toInt())}
        setContentView(android.widget.ScrollView(this).apply{addView(root)})
        root.addView(TextView(this).apply{text="GAME MODE / SESSION PRESETS";textSize=21f;setTextColor(0xFF50FF96.toInt())})
        root.addView(TextView(this).apply{text="Presets control supported Android conveniences only. Android does not let normal apps overclock CPU/GPU or clear other apps' memory.";setTextColor(-1);setPadding(0,dp(8),0,dp(12))})
        games=GameLibraryManager(this).detectGames()
        spinner=Spinner(this)
        val labels=games.map{"${it.label} (${it.packageName})"}.ifEmpty{listOf("No games detected")}
        spinner.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,labels)
        root.addView(spinner)
        info=TextView(this).apply{setTextColor(-1);setPadding(0,dp(12),0,dp(12))};root.addView(info)
        listOf("Performance","Balanced","Battery Saver").forEach{preset->root.addView(Button(this).apply{text="Select $preset";setOnClickListener{selectedPreset=preset;info.text="Selected preset: $preset";}})}
        root.addView(Button(this).apply{text="Save Preset for Selected Game";setOnClickListener{savePreset()}})
        root.addView(Button(this).apply{text="Apply Do Not Disturb";setOnClickListener{applyDnd()}})
        root.addView(Button(this).apply{text="Open Display Settings";setOnClickListener{startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS))}})
        root.addView(Button(this).apply{text="Launch Selected Game";setOnClickListener{val game=games.getOrNull(spinner.selectedItemPosition);if(game==null||!GameLibraryManager(this@GameModeActivity).launchGame(game.packageName))toast("Could not launch selected game")}})
        root.addView(Button(this).apply{text="Close";setOnClickListener{finish()}})
        info.text="Detected games: ${games.size}\nChoose a preset and save it per game."
    }
    private fun savePreset(){
        val game=games.getOrNull(spinner.selectedItemPosition)?:run{toast("No game available");return}
        val (brightness,keep,dnd)=when(selectedPreset){"Performance"->220 to true to true;"Battery Saver"->85 to false to true;else->150 to true to false}
        val values=Triple(brightness.first,brightness.second,keep)
        // Save a stable per-package preset record for future session launches.
        prefs.edit().putString("game_preset_${game.packageName}",selectedPreset).putInt("game_brightness_${game.packageName}",values.first).putBoolean("game_keep_screen_${game.packageName}",values.second).putBoolean("game_dnd_${game.packageName}",dnd).apply()
        info.text="Saved $selectedPreset for ${game.label}\nBrightness target: ${values.first}/255\nKeep-screen preference: ${values.second}\nDND preference: $dnd"
        toast("Game preset saved")
    }
    private fun applyDnd(){
        val nm=getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if(!nm.isNotificationPolicyAccessGranted){startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));toast("Grant DND access, then retry");return}
        nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY);toast("Priority-only DND applied")
    }
    private fun toast(s:String)=Toast.makeText(this,s,Toast.LENGTH_SHORT).show()
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
}