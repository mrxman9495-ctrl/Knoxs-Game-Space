package com.xeno.knoxsgamespace.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.xeno.knoxsgamespace.R
import com.xeno.knoxsgamespace.core.Constants
import com.xeno.knoxsgamespace.core.PermissionManager
import com.xeno.knoxsgamespace.data.KeymapButton
import com.xeno.knoxsgamespace.data.KeymapProfile
import com.xeno.knoxsgamespace.data.KeymapSerializer
import com.xeno.knoxsgamespace.services.KeymapOverlayService

class KeymapEditorActivity : AppCompatActivity() {

    private val prefs by lazy { getSharedPreferences(Constants.PREFS, MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_keymap_editor)
        val nameInput = findViewById<EditText>(R.id.etName)

        findViewById<Button>(R.id.btnSave).setOnClickListener {
            val name = nameInput.text.toString().trim().ifBlank { "Profile" }
            val metrics = resources.displayMetrics
            val width = metrics.widthPixels
            val height = metrics.heightPixels
            val buttonHalf = (36f * metrics.density).toInt()
            val rowY = (height * 0.62f).toInt().coerceAtLeast(buttonHalf)
            val xPositions = listOf(0.25f, 0.50f, 0.75f).map { fraction ->
                ((width * fraction).toInt() - buttonHalf).coerceIn(0, (width - buttonHalf * 2).coerceAtLeast(0))
            }
            val current = KeymapSerializer.deserialize(
                prefs.getString(Constants.KEY_KEYMAP_PROFILES, "") ?: ""
            ).toMutableList()
            current.removeAll { it.name.equals(name, ignoreCase = true) }
            current.add(
                KeymapProfile(
                    name,
                    listOf(
                        KeymapButton("b1", xPositions[0], rowY, label = "A"),
                        KeymapButton("b2", xPositions[1], rowY, label = "B"),
                        KeymapButton("b3", xPositions[2], rowY, label = "C")
                    )
                )
            )
            prefs.edit()
                .putString(Constants.KEY_KEYMAP_PROFILES, KeymapSerializer.serialize(current))
                .putString(Constants.KEY_ACTIVE_PROFILE, name)
                .apply()

            val permissions = PermissionManager(this)
            if (!permissions.hasOverlayPermission()) {
                Toast.makeText(this, "Grant overlay permission to show the keymap.", Toast.LENGTH_LONG).show()
                permissions.openOverlaySettings()
                return@setOnClickListener
            }
            if (!permissions.hasAccessibilityPermission()) {
                Toast.makeText(this, "Enable the accessibility service to dispatch keymap gestures.", Toast.LENGTH_LONG).show()
                permissions.openAccessibilitySettings()
                return@setOnClickListener
            }
            Toast.makeText(this, "Profile saved. Starting overlay...", Toast.LENGTH_SHORT).show()
            try {
                ContextCompat.startForegroundService(this, Intent(this, KeymapOverlayService::class.java))
            } catch (_: Exception) {
                Toast.makeText(this, "Could not start the keymap service.", Toast.LENGTH_LONG).show()
            }
        }

        findViewById<Button>(R.id.btnStop).setOnClickListener {
            stopService(Intent(this, KeymapOverlayService::class.java))
        }
    }
}
