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
    private lateinit var eventView: TextView
    private lateinit var nameInput: EditText
    private lateinit var repeatInput: EditText
    private lateinit var x1: EditText
    private lateinit var y1: EditText
    private lateinit var x2: EditText
    private lateinit var y2: EditText
    private lateinit var duration: EditText
    private lateinit var delay: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_macro_editor)
        nameInput = findViewById(R.id.etName)
        repeatInput = findViewById(R.id.etRepeat)
        x1 = findViewById(R.id.etX1); y1 = findViewById(R.id.etY1)
        x2 = findViewById(R.id.etX2); y2 = findViewById(R.id.etY2)
        duration = findViewById(R.id.etDuration); delay = findViewById(R.id.etDelay)
        eventView = findViewById(R.id.tvEvents)
        findViewById<Button>(R.id.btnAddTap).setOnClickListener { addEvent("TAP") }
        findViewById<Button>(R.id.btnAddHold).setOnClickListener { addEvent("HOLD") }
        findViewById<Button>(R.id.btnAddSwipe).setOnClickListener { addEvent("SWIPE") }
        findViewById<Button>(R.id.btnSave).setOnClickListener { saveMacro() }
        findViewById<Button>(R.id.btnPlay).setOnClickListener { playMacro() }
        findViewById<Button>(R.id.btnStop).setOnClickListener {
            MacroAccessibilityService.instance?.stopMacro()
            toast("Macro stopped")
        }
        renderEvents()
    }

    private fun addEvent(type: String) {
        if (events.size >= Constants.MAX_MACRO_EVENTS) {
            toast("Maximum ${Constants.MAX_MACRO_EVENTS} events reached"); return
        }
        val sx = x1.number(0); val sy = y1.number(0)
        val ex = if (type == "SWIPE") x2.number(sx) else sx
        val ey = if (type == "SWIPE") y2.number(sy) else sy
        events += MacroEvent(type, sx, sy, ex, ey,
            duration.number(80).toLong().coerceIn(20L, 60000L),
            delay.number(150).toLong().coerceIn(0L, 60000L))
        renderEvents()
    }

    private fun saveMacro() {
        if (events.isEmpty()) { toast("Add at least one gesture first"); return }
        val name = nameInput.text.toString().trim().ifBlank { "Macro ${System.currentTimeMillis() % 10000}" }
        val profile = MacroProfile(name, events.toList(),
            repeatInput.number(1).coerceIn(1, Constants.MAX_REPEAT_COUNT))
        val list = MacroSerializer.deserialize(prefs.getString(Constants.KEY_MACRO_PROFILES, "").orEmpty())
            .filterNot { it.name == name }.toMutableList()
        list += profile
        prefs.edit().putString(Constants.KEY_MACRO_PROFILES, MacroSerializer.serialize(list)).apply()
        toast("Saved ${profile.events.size} events in $name")
    }

    private fun playMacro() {
        val list = MacroSerializer.deserialize(prefs.getString(Constants.KEY_MACRO_PROFILES, "").orEmpty())
        val profile = list.lastOrNull()
        if (profile == null) { toast("Save a macro first"); return }
        val pm = PermissionManager(this)
        if (!pm.hasAccessibilityPermission()) { toast("Enable Knox Macro Accessibility first"); pm.openAccessibilitySettings(); return }
        val service = MacroAccessibilityService.instance
        if (service == null) { toast("Accessibility service is not connected"); return }
        if (!service.playMacro(profile)) toast("Macro could not start")
        else toast("Playing ${profile.name}")
    }

    private fun renderEvents() {
        eventView.text = if (events.isEmpty()) "No events added" else events.mapIndexed { i, e ->
            "${i + 1}. ${e.type}: (${e.x1},${e.y1}) → (${e.x2},${e.y2}), ${e.durationMs}ms, wait ${e.delayAfterMs}ms"
        }.joinToString("\n")
    }
    private fun EditText.number(default: Int) = text.toString().toIntOrNull() ?: default
    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}