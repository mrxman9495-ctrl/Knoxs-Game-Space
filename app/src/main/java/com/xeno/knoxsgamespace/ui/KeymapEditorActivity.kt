package com.xeno.knoxsgamespace.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.xeno.knoxsgamespace.R
import com.xeno.knoxsgamespace.core.Constants
import com.xeno.knoxsgamespace.core.PermissionManager
import com.xeno.knoxsgamespace.data.KeymapButton
import com.xeno.knoxsgamespace.data.KeymapProfile
import com.xeno.knoxsgamespace.data.KeymapSerializer
import com.xeno.knoxsgamespace.services.KeymapOverlayService

class KeymapEditorActivity : AppCompatActivity() {

    private val prefs by lazy {
        getSharedPreferences(Constants.PREFS, MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_keymap_editor)

        val nameInput = findViewById<EditText>(R.id.etName)

        findViewById<Button>(R.id.btnSave).setOnClickListener {
            val name = nameInput.text.toString().trim().ifBlank { "Profile" }
            val current = KeymapSerializer.deserialize(
                prefs.getString(Constants.KEY_KEYMAP_PROFILES, "") ?: ""
            ).toMutableList()

            // Initial sample layout; positions are screen-coordinate reference values.
            val newProfile = KeymapProfile(
                name,
                listOf(
                    KeymapButton("b1", 200, 400, label = "A"),
                    KeymapButton("b2", 400, 400, label = "B"),
                    KeymapButton("b3", 600, 400, label = "C")
                )
            )

            current.add(newProfile)
            prefs.edit()
                .putString(Constants.KEY_KEYMAP_PROFILES, KeymapSerializer.serialize(current))
                .putString(Constants.KEY_ACTIVE_PROFILE, name)
                .apply()

            val permissionManager = PermissionManager(this)
            if (!permissionManager.hasOverlayPermission()) {
                Toast.makeText(this, "Grant overlay permission to show the keymap.", Toast.LENGTH_LONG).show()
                permissionManager.openOverlaySettings()
                return@setOnClickListener
            }
            if (!permissionManager.hasAccessibilityPermission()) {
                Toast.makeText(this, "Enable the accessibility service to dispatch keymap gestures.", Toast.LENGTH_LONG).show()
                permissionManager.openAccessibilitySettings()
                return@setOnClickListener
            }

            Toast.makeText(this, "Profile saved. Starting overlay...", Toast.LENGTH_SHORT).show()
            try {
                startForegroundService(Intent(this, KeymapOverlayService::class.java))
            } catch (_: Exception) {
                Toast.makeText(this, "Could not start the keymap service.", Toast.LENGTH_LONG).show()
            }
        }

        findViewById<Button>(R.id.btnStop).setOnClickListener {
            stopService(Intent(this, KeymapOverlayService::class.java))
        }
    }
}
