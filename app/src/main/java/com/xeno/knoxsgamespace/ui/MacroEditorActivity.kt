package com.xeno.knoxsgamespace.ui

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.xeno.knoxsgamespace.R
import com.xeno.knoxsgamespace.core.Constants
import com.xeno.knoxsgamespace.core.PermissionManager
import com.xeno.knoxsgamespace.data.MacroEvent
import com.xeno.knoxsgamespace.data.MacroProfile
import com.xeno.knoxsgamespace.data.MacroSerializer
import com.xeno.knoxsgamespace.services.MacroAccessibilityService

class MacroEditorActivity : AppCompatActivity() {

    private val prefs by lazy {
        getSharedPreferences(Constants.PREFS, MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_macro_editor)

        val nameInput = findViewById<EditText>(R.id.etName)

        findViewById<Button>(R.id.btnSave).setOnClickListener {
            val name = nameInput.text.toString().trim().ifBlank { "Macro" }
            val current = MacroSerializer.deserialize(
                prefs.getString(Constants.KEY_MACRO_PROFILES, "") ?: ""
            ).toMutableList()

            // Sample sequence: two taps followed by one swipe.
            val profile = MacroProfile(
                name,
                events = listOf(
                    MacroEvent("TAP", 500, 900, durationMs = 80, delayAfterMs = 200),
                    MacroEvent("TAP", 700, 900, durationMs = 80, delayAfterMs = 200),
                    MacroEvent("SWIPE", 400, 800, 800, 800, durationMs = 250, delayAfterMs = 200)
                ),
                repeatCount = 1
            )

            current.add(profile)
            prefs.edit()
                .putString(Constants.KEY_MACRO_PROFILES, MacroSerializer.serialize(current))
                .apply()

            Toast.makeText(this, "Macro saved.", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnPlay).setOnClickListener {
            val profiles = MacroSerializer.deserialize(
                prefs.getString(Constants.KEY_MACRO_PROFILES, "") ?: ""
            )
            val profile = profiles.lastOrNull()

            if (profile == null) {
                Toast.makeText(this, "No macro saved.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (!PermissionManager(this).hasAccessibilityPermission()) {
                Toast.makeText(this, "Enable the Accessibility service first.", Toast.LENGTH_LONG).show()
                PermissionManager(this).openAccessibilitySettings()
                return@setOnClickListener
            }

            val accessibilityService = MacroAccessibilityService.instance
            if (accessibilityService == null) {
                Toast.makeText(this, "Accessibility service is not connected yet.", Toast.LENGTH_LONG).show()
            } else {
                accessibilityService.playMacro(profile)
                Toast.makeText(this, "Playing macro: ${profile.name}", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<Button>(R.id.btnStop).setOnClickListener {
            val service = MacroAccessibilityService.instance
            if (service != null) {
                service.stopMacro()
            } else {
                Toast.makeText(this, "Macro service is not connected.", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
