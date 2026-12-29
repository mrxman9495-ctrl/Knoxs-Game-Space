package com.xeno.knoxsgamespace.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.xeno.knoxsgamespace.R
import com.xeno.knoxsgamespace.core.Constants
import com.xeno.knoxsgamespace.core.PermissionManager
import com.xeno.knoxsgamespace.services.ScreenFilterService

class ScreenFilterActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_screen_filter)
        val presets = mapOf(
            R.id.btnHawkeye to "hawkeye", R.id.btnLight to "light",
            R.id.btnNight to "night", R.id.btnPure to "pure",
            R.id.btnReverse to "reverse", R.id.btnSharpen to "sharpen",
            R.id.btnSketch to "sketch"
        )
        presets.forEach { (id, mode) ->
            findViewById<Button>(id).setOnClickListener {
                if (!PermissionManager(this).hasOverlayPermission()) {
                    PermissionManager(this).openOverlaySettings()
                    Toast.makeText(this, "Allow display over other apps, then select a filter.", Toast.LENGTH_LONG).show()
                    return@setOnClickListener
                }
                getSharedPreferences(Constants.PREFS, MODE_PRIVATE).edit().putString("screen_filter_mode", mode).apply()
                stopService(Intent(this, ScreenFilterService::class.java))
                startForegroundService(Intent(this, ScreenFilterService::class.java))
            }
        }
        findViewById<Button>(R.id.btnStopFilter).setOnClickListener {
            stopService(Intent(this, ScreenFilterService::class.java))
        }
    }
}