package com.xeno.knoxsgamespace.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.xeno.knoxsgamespace.R
import com.xeno.knoxsgamespace.core.Constants
import com.xeno.knoxsgamespace.core.PermissionManager
import com.xeno.knoxsgamespace.services.CrosshairService

class CrosshairConfigActivity : AppCompatActivity() {

    private val prefs by lazy { getSharedPreferences(Constants.PREFS, MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_crosshair_config)

        val etSize = findViewById<EditText>(R.id.etSize)
        val etStroke = findViewById<EditText>(R.id.etStroke)
        val etAlpha = findViewById<EditText>(R.id.etAlpha)

        etSize.setText(prefs.getInt("crosshair_size", 40).toString())
        etStroke.setText(prefs.getInt("crosshair_stroke", 4).toString())
        etAlpha.setText(prefs.getInt("crosshair_alpha", 220).toString())

        fun saveSettings() {
            val size = etSize.text.toString().toIntOrNull()?.coerceIn(8, 300) ?: 40
            val stroke = etStroke.text.toString().toIntOrNull()?.coerceIn(1, size) ?: 4
            val alpha = etAlpha.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 220
            prefs.edit()
                .putInt("crosshair_size", size)
                .putInt("crosshair_stroke", stroke)
                .putInt("crosshair_alpha", alpha)
                .apply()
            etSize.setText(size.toString())
            etStroke.setText(stroke.toString())
            etAlpha.setText(alpha.toString())
        }

        findViewById<Button>(R.id.btnSave).setOnClickListener { saveSettings() }
        findViewById<Button>(R.id.btnStart).setOnClickListener {
            saveSettings()
            if (!PermissionManager(this).hasOverlayPermission()) {
                PermissionManager(this).openOverlaySettings()
                return@setOnClickListener
            }
            try {
                ContextCompat.startForegroundService(this, Intent(this, CrosshairService::class.java))
            } catch (_: Exception) {
                // Android may reject a foreground-service start in restricted states.
            }
        }
        findViewById<Button>(R.id.btnStop).setOnClickListener {
            stopService(Intent(this, CrosshairService::class.java))
        }
    }
}
