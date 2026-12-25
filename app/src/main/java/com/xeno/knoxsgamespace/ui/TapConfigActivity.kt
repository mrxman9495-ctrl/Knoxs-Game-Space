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
import com.xeno.knoxsgamespace.services.CrazyTapService

class TapConfigActivity : AppCompatActivity() {

    private val prefs by lazy { getSharedPreferences(Constants.PREFS, MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tap_config)

        val etX = findViewById<EditText>(R.id.etX)
        val etY = findViewById<EditText>(R.id.etY)
        val etInt = findViewById<EditText>(R.id.etInterval)
        val etCnt = findViewById<EditText>(R.id.etCount)

        etX.setText(prefs.getInt("tap_x", 500).toString())
        etY.setText(prefs.getInt("tap_y", 500).toString())
        etInt.setText(prefs.getLong("tap_interval", 100L).toString())
        etCnt.setText(prefs.getInt("tap_count", 0).toString())

        fun saveSettings() {
            val x = etX.text.toString().toIntOrNull()?.coerceAtLeast(0) ?: 500
            val y = etY.text.toString().toIntOrNull()?.coerceAtLeast(0) ?: 500
            val interval = etInt.text.toString().toLongOrNull()?.coerceIn(50L, 60_000L) ?: 100L
            val count = etCnt.text.toString().toIntOrNull()?.coerceIn(0, 100_000) ?: 0
            prefs.edit()
                .putInt("tap_x", x)
                .putInt("tap_y", y)
                .putLong("tap_interval", interval)
                .putInt("tap_count", count)
                .apply()
            etX.setText(x.toString())
            etY.setText(y.toString())
            etInt.setText(interval.toString())
            etCnt.setText(count.toString())
        }

        findViewById<Button>(R.id.btnSave).setOnClickListener { saveSettings() }
        findViewById<Button>(R.id.btnStart).setOnClickListener {
            saveSettings()
            if (!PermissionManager(this).hasAccessibilityPermission()) {
                PermissionManager(this).openAccessibilitySettings()
                return@setOnClickListener
            }
            try {
                ContextCompat.startForegroundService(this, Intent(this, CrazyTapService::class.java))
            } catch (_: Exception) {
                // Android may reject a foreground-service start in restricted states.
            }
        }
        findViewById<Button>(R.id.btnStop).setOnClickListener {
            stopService(Intent(this, CrazyTapService::class.java))
        }
    }
}
