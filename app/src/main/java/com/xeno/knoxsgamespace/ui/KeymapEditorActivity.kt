package com.xeno.knoxsgamespace.ui

import android.content.Intent
import android.os.Bundle
import android.app.AlertDialog
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.xeno.knoxsgamespace.R
import com.xeno.knoxsgamespace.core.Constants
import com.xeno.knoxsgamespace.core.PermissionManager
import com.xeno.knoxsgamespace.data.KeymapButton
import com.xeno.knoxsgamespace.data.KeymapProfile
import com.xeno.knoxsgamespace.data.KeymapSerializer
import com.xeno.knoxsgamespace.services.KeymapOverlayService

/** Editor for up to 24 user-positioned controls in each saved layout. */
class KeymapEditorActivity : AppCompatActivity() {
    private val prefs by lazy { getSharedPreferences(Constants.PREFS, MODE_PRIVATE) }
    private val buttons = mutableListOf<KeymapButton>()
    private lateinit var name: EditText
    private lateinit var label: EditText
    private lateinit var x: EditText
    private lateinit var y: EditText
    private lateinit var size: EditText
    private lateinit var repeat: EditText
    private lateinit var type: EditText
    private var activeName = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_keymap_editor)
        name = findViewById(R.id.etName)
        label = findViewById(R.id.etLabel)
        x = findViewById(R.id.etX)
        y = findViewById(R.id.etY)
        size = findViewById(R.id.etSize)
        repeat = findViewById(R.id.etRepeatMs)
        type = findViewById(R.id.etType)
        findViewById<Button>(R.id.btnSave).setOnClickListener { addButton() }
        findViewById<Button>(R.id.btnStop).setOnClickListener {
            stopService(Intent(this, KeymapOverlayService::class.java))
            toast("Keymap overlay stopped")
        }
        val root = findViewById<Button>(R.id.btnStop).parent as LinearLayout
        addAction(root, "Remove Last Button") {
            if (buttons.isNotEmpty()) {
                buttons.removeAt(buttons.lastIndex)
                persistCurrent(false)
                toast("Last button removed; ${buttons.size} remain")
            } else toast("No buttons to remove")
        }
        addAction(root, "Clear Current Layout") {
            AlertDialog.Builder(this).setTitle("Clear layout?")
                .setMessage("Remove every button from this layout?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Clear") { _, _ ->
                    buttons.clear()
                    persistCurrent(false)
                    toast("Layout cleared")
                }.show()
        }
        addAction(root, "Load Saved Layout") { loadLayout() }
        addAction(root, "Show Saved Layouts") { showLayouts() }
        addAction(root, "Start Overlay") { startOverlay() }
        addAction(root, "Delete Current Layout") { deleteCurrent() }
    }

    private fun addAction(root: LinearLayout, title: String, action: () -> Unit) {
        root.addView(Button(this).apply { text = title; setOnClickListener { action() } })
    }

    private fun addButton() {
        val profileName = name.text.toString().trim().ifBlank { "Game Layout" }
        if (activeName.isNotBlank() && activeName != profileName) { persistCurrent(false); buttons.clear() }
        activeName = profileName
        name.setText(profileName)
        if (buttons.size >= 24) { toast("Maximum 24 buttons per layout"); return }
        val dm = resources.displayMetrics
        val buttonType = type.text.toString().trim().lowercase()
            .let { if (it in setOf("tap", "hold", "repeat")) it else "tap" }
        val button = KeymapButton(
            id = "key_${System.currentTimeMillis()}_${buttons.size}",
            x = x.text.toString().toIntOrNull()?.coerceIn(0, dm.widthPixels) ?: dm.widthPixels / 2,
            y = y.text.toString().toIntOrNull()?.coerceIn(0, dm.heightPixels) ?: dm.heightPixels / 2,
            size = size.text.toString().toIntOrNull()?.coerceIn(36, 160) ?: 72,
            type = buttonType,
            repeatMs = repeat.text.toString().toLongOrNull()?.coerceIn(20L, 5000L) ?: 100L,
            label = label.text.toString().trim().ifBlank { "A" }.take(4),
            target = "tap"
        )
        buttons += button
        persistCurrent(false)
        toast("Added ${button.label}; layout has ${buttons.size} buttons")
    }

    private fun persistCurrent(activate: Boolean) {
        val profileName = (activeName.ifBlank { name.text.toString().trim() }).ifBlank { "Game Layout" }
        activeName = profileName
        name.setText(profileName)
        val all = KeymapSerializer.deserialize(prefs.getString(Constants.KEY_KEYMAP_PROFILES, "").orEmpty())
            .filterNot { it.name == profileName }.toMutableList()
        all += KeymapProfile(profileName, buttons.toList())
        val editor = prefs.edit().putString(Constants.KEY_KEYMAP_PROFILES, KeymapSerializer.serialize(all))
        if (activate) editor.putString(Constants.KEY_ACTIVE_PROFILE, profileName)
        editor.apply()
    }

    private fun loadLayout() {
        val list = KeymapSerializer.deserialize(prefs.getString(Constants.KEY_KEYMAP_PROFILES, "").orEmpty())
        if (list.isEmpty()) { toast("No saved layouts"); return }
        AlertDialog.Builder(this).setTitle("Choose layout")
            .setItems(list.map { "${it.name} (${it.buttons.size} buttons)" }.toTypedArray()) { _, which ->
                val selected = list[which]
                activeName = selected.name
                name.setText(selected.name)
                buttons.clear()
                buttons.addAll(selected.buttons)
                prefs.edit().putString(Constants.KEY_ACTIVE_PROFILE, selected.name).apply()
                toast("Loaded ${selected.name}")
            }.setNegativeButton("Cancel", null).show()
    }

    private fun showLayouts() {
        val list = KeymapSerializer.deserialize(prefs.getString(Constants.KEY_KEYMAP_PROFILES, "").orEmpty())
        if (list.isEmpty()) { toast("No saved layouts"); return }
        AlertDialog.Builder(this).setTitle("Saved layouts")
            .setItems(list.map { p ->
                "${p.name} — ${p.buttons.size} controls"
            }.toTypedArray()) { _, which ->
                val p = list[which]
                AlertDialog.Builder(this).setTitle(p.name)
                    .setMessage(p.buttons.joinToString("\n") {
                        "${it.label}: ${it.type} at ${it.x},${it.y}, size ${it.size}"
                    }).setPositiveButton("OK", null).show()
            }.setNegativeButton("Close", null).show()
    }

    private fun deleteCurrent() {
        val current = activeName.ifBlank { name.text.toString().trim() }
        if (current.isBlank()) { toast("Load or name a layout first"); return }
        AlertDialog.Builder(this).setTitle("Delete $current?")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->
                val all = KeymapSerializer.deserialize(prefs.getString(Constants.KEY_KEYMAP_PROFILES, "").orEmpty())
                    .filterNot { it.name == current }
                prefs.edit().putString(Constants.KEY_KEYMAP_PROFILES, KeymapSerializer.serialize(all))
                    .remove(Constants.KEY_ACTIVE_PROFILE).apply()
                activeName = ""
                buttons.clear()
                name.setText("")
                toast("Layout deleted")
            }.show()
    }

    private fun startOverlay() {
        if (buttons.isEmpty()) { toast("Add or load buttons first"); return }
        persistCurrent(true)
        val pm = PermissionManager(this)
        if (!pm.hasOverlayPermission()) {
            pm.openOverlaySettings()
            toast("Allow display over other apps, then tap Start Overlay")
            return
        }
        if (!pm.hasAccessibilityPermission()) {
            pm.openAccessibilitySettings()
            toast("Enable KNOX Accessibility, then tap Start Overlay")
            return
        }
        try {
            stopService(Intent(this, KeymapOverlayService::class.java))
            startForegroundService(Intent(this, KeymapOverlayService::class.java))
            toast("Overlay started with ${buttons.size} controls")
        } catch (_: Exception) { toast("Could not start overlay") }
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}
