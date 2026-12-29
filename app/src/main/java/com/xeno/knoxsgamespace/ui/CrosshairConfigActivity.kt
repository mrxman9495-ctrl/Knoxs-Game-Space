package com.xeno.knoxsgamespace.ui

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.xeno.knoxsgamespace.R
import com.xeno.knoxsgamespace.core.Constants
import com.xeno.knoxsgamespace.core.PermissionManager
import com.xeno.knoxsgamespace.data.CrosshairProfile
import com.xeno.knoxsgamespace.data.CrosshairSerializer
import com.xeno.knoxsgamespace.services.CrosshairService

class CrosshairConfigActivity : AppCompatActivity() {
    private val prefs by lazy { getSharedPreferences(Constants.PREFS, MODE_PRIVATE) }
    private lateinit var etSize: EditText
    private lateinit var etStroke: EditText
    private lateinit var etAlpha: EditText
    private lateinit var profileName: EditText
    private lateinit var shape: Spinner

    private val shapes = listOf("cross", "circle", "dot", "t_shape")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_crosshair_config)

        etSize = findViewById(R.id.etSize)
        etStroke = findViewById(R.id.etStroke)
        etAlpha = findViewById(R.id.etAlpha)
        etSize.setText(prefs.getInt("crosshair_size", 40).toString())
        etStroke.setText(prefs.getInt("crosshair_stroke", 4).toString())
        etAlpha.setText(prefs.getInt("crosshair_alpha", 220).toString())

        val root = etSize.parent as LinearLayout
        profileName = EditText(this).apply {
            hint = "Crosshair profile name"
            setTextColor(0xFFFFFFFF.toInt())
        }
        root.addView(profileName, root.indexOfChild(findViewById(R.id.btnSave)))
        shape = Spinner(this).apply {
            adapter = ArrayAdapter(this@CrosshairConfigActivity,
                android.R.layout.simple_spinner_dropdown_item, shapes)
            setSelection(shapes.indexOf(prefs.getString("crosshair_shape", "cross")).coerceAtLeast(0))
        }
        root.addView(shape, root.indexOfChild(findViewById(R.id.btnSave)))
        addAction(root, "Save as Crosshair Profile") { saveProfile() }
        addAction(root, "Load Crosshair Profile") { loadProfile() }
        addAction(root, "Delete Crosshair Profile") { deleteProfile() }

        findViewById<Button>(R.id.btnSave).setOnClickListener { persistSettings(); toast("Crosshair settings saved") }
        findViewById<Button>(R.id.btnStart).setOnClickListener {
            persistSettings()
            val permissionManager = PermissionManager(this)
            if (!permissionManager.hasOverlayPermission()) {
                permissionManager.openOverlaySettings()
                return@setOnClickListener
            }
            try {
                stopService(Intent(this, CrosshairService::class.java))
                startForegroundService(Intent(this, CrosshairService::class.java))
            } catch (_: Exception) {
                toast("Could not start crosshair overlay")
            }
        }
        findViewById<Button>(R.id.btnStop).setOnClickListener {
            stopService(Intent(this, CrosshairService::class.java))
        }
    }

    private fun addAction(root: LinearLayout, label: String, action: () -> Unit) {
        root.addView(Button(this).apply { text = label; setOnClickListener { action() } },
            root.indexOfChild(findViewById(R.id.btnSave)))
    }

    private fun currentProfile(name: String): CrosshairProfile = CrosshairProfile(
        name = name,
        shape = shapes.getOrElse(shape.selectedItemPosition) { "cross" },
        color = prefs.getInt("crosshair_color", 0xFFFF3B3B.toInt()),
        sizePx = etSize.text.toString().toIntOrNull()?.coerceIn(8, 300) ?: 40,
        strokePx = etStroke.text.toString().toIntOrNull()?.coerceIn(1, 30) ?: 4,
        alpha = etAlpha.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 220,
        xOffset = prefs.getInt("crosshair_x", 100),
        yOffset = prefs.getInt("crosshair_y", 100),
        centered = prefs.getBoolean("crosshair_centered", true)
    )

    private fun persistSettings() {
        val size = etSize.text.toString().toIntOrNull()?.coerceIn(8, 300) ?: 40
        val stroke = etStroke.text.toString().toIntOrNull()?.coerceIn(1, 30) ?: 4
        val alpha = etAlpha.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 220
        etSize.setText(size.toString())
        etStroke.setText(stroke.toString())
        etAlpha.setText(alpha.toString())
        prefs.edit()
            .putInt("crosshair_size", size)
            .putInt("crosshair_stroke", stroke)
            .putInt("crosshair_alpha", alpha)
            .putString("crosshair_shape", shapes.getOrElse(shape.selectedItemPosition) { "cross" })
            .apply()
    }

    private fun saveProfile() {
        val name = profileName.text.toString().trim().ifBlank {
            "Crosshair ${System.currentTimeMillis() % 10000}"
        }
        persistSettings()
        val all = CrosshairSerializer.deserialize(
            prefs.getString(Constants.KEY_CROSSHAIR_PROFILES, "").orEmpty()
        ).filterNot { it.name == name }.toMutableList()
        all += currentProfile(name)
        prefs.edit().putString(Constants.KEY_CROSSHAIR_PROFILES, CrosshairSerializer.serialize(all)).apply()
        profileName.setText(name)
        toast("Saved crosshair profile: $name")
    }

    private fun loadProfile() {
        val all = CrosshairSerializer.deserialize(
            prefs.getString(Constants.KEY_CROSSHAIR_PROFILES, "").orEmpty()
        )
        if (all.isEmpty()) { toast("No crosshair profiles saved"); return }
        AlertDialog.Builder(this).setTitle("Choose crosshair profile")
            .setItems(all.map { it.name }.toTypedArray()) { _, index ->
                val p = all[index]
                profileName.setText(p.name)
                etSize.setText(p.sizePx.toString())
                etStroke.setText(p.strokePx.toString())
                etAlpha.setText(p.alpha.toString())
                shape.setSelection(shapes.indexOf(p.shape).coerceAtLeast(0))
                prefs.edit()
                    .putInt("crosshair_color", p.color)
                    .putInt("crosshair_x", p.xOffset)
                    .putInt("crosshair_y", p.yOffset)
                    .putBoolean("crosshair_centered", p.centered)
                    .apply()
                persistSettings()
                toast("Loaded ${p.name}")
            }.setNegativeButton("Cancel", null).show()
    }

    private fun deleteProfile() {
        val all = CrosshairSerializer.deserialize(
            prefs.getString(Constants.KEY_CROSSHAIR_PROFILES, "").orEmpty()
        )
        if (all.isEmpty()) { toast("No profiles to delete"); return }
        AlertDialog.Builder(this).setTitle("Delete crosshair profile")
            .setItems(all.map { it.name }.toTypedArray()) { _, index ->
                val selected = all[index]
                val remaining = all.filterNot { it.name == selected.name }
                prefs.edit().putString(Constants.KEY_CROSSHAIR_PROFILES, CrosshairSerializer.serialize(remaining)).apply()
                if (profileName.text.toString() == selected.name) profileName.setText("")
                toast("Deleted ${selected.name}")
            }.setNegativeButton("Cancel", null).show()
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}
