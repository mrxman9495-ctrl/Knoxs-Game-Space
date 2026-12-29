package com.xeno.knoxsgamespace.ui

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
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

class MacroEditorActivity : AppCompatActivity() {
    private val prefs by lazy { getSharedPreferences(Constants.PREFS, MODE_PRIVATE) }
    private val events = mutableListOf<MacroEvent>()
    private lateinit var eventSummary: TextView
    private lateinit var nameInput: EditText
    private lateinit var repeatInput: EditText
    private var savedProfileName = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_macro_editor)
        nameInput = findViewById(R.id.etName)
        repeatInput = findViewById(R.id.etRepeat)
        eventSummary = findViewById(R.id.tvEvents)
        findViewById<Button>(R.id.btnAddTap).setOnClickListener { addEvent("TAP") }
        findViewById<Button>(R.id.btnAddHold).setOnClickListener { addEvent("HOLD") }
        findViewById<Button>(R.id.btnAddSwipe).setOnClickListener { addEvent("SWIPE") }

        findViewById<Button>(R.id.btnSave).setOnClickListener {
            if (events.isEmpty()) { toast("Add at least one gesture first."); return@setOnClickListener }
            val name = nameInput.text.toString().trim().ifBlank { "Macro" }
            val repeat = repeatInput.text.toString().toIntOrNull()?.coerceIn(1, 100) ?: 1
            val profiles = MacroSerializer.deserialize(prefs.getString(Constants.KEY_MACRO_PROFILES, "") ?: "")
                .filterNot { it.name == name }.toMutableList()
            profiles.add(MacroProfile(name, events.toList(), repeatCount = repeat))
            prefs.edit().putString(Constants.KEY_MACRO_PROFILES, MacroSerializer.serialize(profiles)).apply()
            savedProfileName = name
            toast("Saved $name (${events.size} events).")
        }

        findViewById<Button>(R.id.btnPlay).setOnClickListener {
            val profiles = MacroSerializer.deserialize(prefs.getString(Constants.KEY_MACRO_PROFILES, "") ?: "")
            val profile = profiles.lastOrNull { it.name == savedProfileName } ?: profiles.lastOrNull()
            if (profile == null) { toast("Save a macro first."); return@setOnClickListener }
            val permissions = PermissionManager(this)
            if (!permissions.hasAccessibilityPermission()) {
                toast("Enable KNOX Accessibility Service first.")
                permissions.openAccessibilitySettings()
                return@setOnClickListener
            }
            val service = MacroAccessibilityService.instance
            if (service == null) toast("Accessibility service is not connected. Return after enabling it.")
            else if (service.playMacro(profile)) toast("Playing ${profile.name}")
            else toast("Macro could not start. Check the event list.")
        }

        findViewById<Button>(R.id.btnStop).setOnClickListener {
            MacroAccessibilityService.instance?.stopMacro()
            toast("Stop requested.")
        }
    }

    private fun addEvent(type: String) {
        fun number(id: Int, fallback: Int): Int = findViewById<EditText>(id).text.toString().toIntOrNull() ?: fallback
        val x1 = number(R.id.etX1, -1)
        val y1 = number(R.id.etY1, -1)
        val x2 = number(R.id.etX2, x1)
        val y2 = number(R.id.etY2, y1)
        if (x1 < 0 || y1 < 0 || (type == "SWIPE" && (x2 < 0 || y2 < 0))) {
            toast("Enter valid screen coordinates.")
            return
        }
        val duration = findViewById<EditText>(R.id.etDuration).text.toString().toLongOrNull()?.coerceIn(20L, 60_000L) ?: 80L
        val delay = findViewById<EditText>(R.id.etDelay).text.toString().toLongOrNull()?.coerceIn(0L, 60_000L) ?: 150L
        events.add(MacroEvent(type, x1, y1, x2, y2, duration, delay))
        renderEvents()
    }

    private fun renderEvents() {
        eventSummary.text = if (events.isEmpty()) "No events added" else events.mapIndexed { i, e ->
            "${i + 1}. ${e.type} (${e.x1},${e.y1}) -> (${e.x2},${e.y2}), ${e.durationMs}ms + ${e.delayAfterMs}ms delay"
        }.joinToString("\n")
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()
}