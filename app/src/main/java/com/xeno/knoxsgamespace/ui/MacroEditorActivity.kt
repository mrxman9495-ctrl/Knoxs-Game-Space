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

    private val prefs by lazy { getSharedPreferences(Constants.PREFS, MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_macro_editor)
        val nameInput = findViewById<EditText>(R.id.etName)

        findViewById<Button>(R.id.btnSave).setOnClickListener {
            val name = nameInput.text.toString().trim().ifBlank { "Macro" }
            val width = resources.displayMetrics.widthPixels
            val height = resources.displayMetrics.heightPixels
            val yTap = (height * 0.60f).toInt()
            val current = MacroSerializer.deserialize(
                prefs.getString(Constants.KEY_MACRO_PROFILES, "") ?: ""
            ).toMutableList()
            current.removeAll { it.name.equals(name, ignoreCase = true) }

            val profile = MacroProfile(
                name,
                events = listOf(
                    MacroEvent("TAP", (width * 0.35f).toInt(), yTap, durationMs = 80, delayAfterMs = 200),
                    MacroEvent("TAP", (width * 0.65f).toInt(), yTap, durationMs = 80, delayAfterMs = 200),
                    MacroEvent(
                        "SWIPE",
                        (width * 0.30f).toInt(), (height * 0.65f).toInt(),
                        (width * 0.70f).toInt(), (height * 0.65f).toInt(),
                        durationMs = 250, delayAfterMs = 200
                    )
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
            val permissions = PermissionManager(this)
            if (!permissions.hasAccessibilityPermission()) {
                Toast.makeText(this, "Enable the Accessibility service first.", Toast.LENGTH_LONG).show()
                permissions.openAccessibilitySettings()
                return@setOnClickListener
            }
            val service = MacroAccessibilityService.instance
            if (service == null) {
                Toast.makeText(this, "Accessibility service is not connected yet.", Toast.LENGTH_LONG).show()
            } else if (service.playMacro(profile)) {
                Toast.makeText(this, "Playing macro: ${profile.name}", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Macro could not start. Stop the current macro and try again.", Toast.LENGTH_LONG).show()
            }
        }

        findViewById<Button>(R.id.btnStop).setOnClickListener {
            val service = MacroAccessibilityService.instance
            if (service != null) service.stopMacro()
            else Toast.makeText(this, "Macro service is not connected.", Toast.LENGTH_SHORT).show()
        }
    }
}
