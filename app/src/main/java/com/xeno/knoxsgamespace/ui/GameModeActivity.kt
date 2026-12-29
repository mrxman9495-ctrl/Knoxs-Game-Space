package com.xeno.knoxsgamespace.ui

import android.app.Activity
import android.app.NotificationManager
import android.widget.AdapterView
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
import com.xeno.knoxsgamespace.engine.GamePresetEngine
import com.xeno.knoxsgamespace.core.Constants

/** Per-game convenience presets. No CPU/GPU overclock, memory injection or anti-cheat changes. */
class GameModeActivity:Activity(){
    private val prefs by lazy{getSharedPreferences(Constants.PREFS,MODE_PRIVATE)}
    private val presetEngine by lazy{GamePresetEngine(this)}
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
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) { }
            override fun onItemSelected(parent: AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                val game = games.getOrNull(position) ?: return
                val saved = presetEngine.load(game.packageName)
                if (saved == null) {
                    info.text = "No saved preset for ${game.label}. Choose a mode and save it."
                } else {
                    selectedPreset = when (saved.mode) {
                        GamePresetEngine.Mode.PERFORMANCE -> "Performance"
                        GamePresetEngine.Mode.BALANCED -> "Balanced"
                        GamePresetEngine.Mode.BATTERY_SAVER -> "Battery Saver"
                    }
                    info.text = "Saved preset for ${game.label}: $selectedPreset\nBrightness: ${saved.brightness}/255\nKeep screen on: ${saved.keepScreenOn}\nDND: ${saved.requestDnd}"
                }
            }
        }
        listOf("Performance","Balanced","Battery Saver").forEach{preset->root.addView(Button(this).apply{text="Select $preset";setOnClickListener{selectedPreset=preset;info.text="Selected preset: $preset";}})}
        root.addView(Button(this).apply{text="Save Preset for Selected Game";setOnClickListener{savePreset()}})
        root.addView(Button(this).apply{text="Apply Saved Preset to Android";setOnClickListener{applySavedPreset()}})
        root.addView(Button(this).apply{text="Delete Saved Preset";setOnClickListener{
            val game=games.getOrNull(spinner.selectedItemPosition)
            if(game==null) toast("No game selected") else {
                presetEngine.remove(game.packageName)
                info.text="Removed saved preset for ${game.label}"
                toast("Preset deleted")
            }
        }})
        root.addView(Button(this).apply{text="Restore Previous Display Settings";setOnClickListener{restoreTimeout()}})
        root.addView(Button(this).apply{text="Apply Do Not Disturb Only";setOnClickListener{applyDnd()}})
        root.addView(Button(this).apply{text="Open Display Settings";setOnClickListener{startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS))}})
        root.addView(Button(this).apply{text="Launch Selected Game";setOnClickListener{val game=games.getOrNull(spinner.selectedItemPosition);if(game==null||!GameLibraryManager(this@GameModeActivity).launchGame(game.packageName))toast("Could not launch selected game")}})
        root.addView(Button(this).apply{text="Close";setOnClickListener{finish()}})
        info.text="Detected games: ${games.size}\nChoose a preset and save it per game."
    }
    private fun savePreset(){
        val game=games.getOrNull(spinner.selectedItemPosition)?:run{toast("No game available");return}
        val mode=when(selectedPreset){
            "Performance"->GamePresetEngine.Mode.PERFORMANCE
            "Battery Saver"->GamePresetEngine.Mode.BATTERY_SAVER
            else->GamePresetEngine.Mode.BALANCED
        }
        val preset=presetEngine.presetFor(mode)
        presetEngine.save(game.packageName,preset)
        info.text="Saved ${preset.mode.name.replace('_',' ')} for ${game.label}\nBrightness target: ${preset.brightness}/255\nKeep-screen preference: ${preset.keepScreenOn}\nDND preference: ${preset.requestDnd}"
        toast("Game preset saved")
    }
    private fun applySavedPreset(){
        val game=games.getOrNull(spinner.selectedItemPosition)?:run{toast("No game selected");return}
        val preset=presetEngine.load(game.packageName)
        if(preset==null){toast("Save a preset for this game first");return}
        if(!Settings.System.canWrite(this)){
            startActivity(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,android.net.Uri.parse("package:$packageName")))
            toast("Allow Modify System Settings, then apply again");return
        }
        try{
            if(!prefs.contains("previous_screen_timeout") || !prefs.contains("previous_screen_brightness"))prefs.edit().putInt("previous_screen_timeout",Settings.System.getInt(contentResolver,Settings.System.SCREEN_OFF_TIMEOUT,60000)).putInt("previous_screen_brightness",Settings.System.getInt(contentResolver,Settings.System.SCREEN_BRIGHTNESS,128)).apply()
            Settings.System.putInt(contentResolver,Settings.System.SCREEN_BRIGHTNESS,preset.brightness)
            Settings.System.putInt(contentResolver,Settings.System.SCREEN_OFF_TIMEOUT,if(preset.keepScreenOn)1800000 else 60000)
            if(preset.requestDnd){
                val nm=getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if(nm.isNotificationPolicyAccessGranted){
                    if(!prefs.contains("previous_dnd_filter")){
                        prefs.edit().putInt("previous_dnd_filter",nm.currentInterruptionFilter).apply()
                    }
                    nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                } else startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
            }
            info.text="Applied saved preset: ${preset.mode.name.replace('_',' ')}\nBrightness and screen timeout updated. DND requested: ${preset.requestDnd}"
            toast("Android session settings applied")
        }catch(e:Exception){toast("Could not apply settings: ${e.javaClass.simpleName}")}
    }
    private fun restoreTimeout(){
        var restored = false
        val oldTimeout=prefs.getInt("previous_screen_timeout",-1)
        val oldBrightness=prefs.getInt("previous_screen_brightness",-1)
        if(oldTimeout>=0 || oldBrightness>=0){
            if(!Settings.System.canWrite(this)){
                startActivity(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,android.net.Uri.parse("package:$packageName")))
                toast("Allow Modify System Settings, then tap Restore again")
                return
            }
            if(oldTimeout>=0)Settings.System.putInt(contentResolver,Settings.System.SCREEN_OFF_TIMEOUT,oldTimeout)
            if(oldBrightness>=0)Settings.System.putInt(contentResolver,Settings.System.SCREEN_BRIGHTNESS,oldBrightness)
            prefs.edit().remove("previous_screen_timeout").remove("previous_screen_brightness").apply()
            restored = true
        }
        val oldDnd=prefs.getInt("previous_dnd_filter",-1)
        if(oldDnd>=0){
            val nm=getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if(nm.isNotificationPolicyAccessGranted){
                nm.setInterruptionFilter(oldDnd)
                prefs.edit().remove("previous_dnd_filter").apply()
                restored = true
            } else {
                startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                toast("Grant DND access, then tap Restore again")
                return
            }
        }
        toast(if(restored) "Previous display and DND settings restored" else "No saved system settings to restore")
    }
    private fun applyDnd(){
        val nm=getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if(!nm.isNotificationPolicyAccessGranted){startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));toast("Grant DND access, then retry");return}
        if(!prefs.contains("previous_dnd_filter")){
            prefs.edit().putInt("previous_dnd_filter",nm.currentInterruptionFilter).apply()
        }
        nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY);toast("Priority-only DND applied")
    }
    private fun toast(s:String)=Toast.makeText(this,s,Toast.LENGTH_SHORT).show()
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
}