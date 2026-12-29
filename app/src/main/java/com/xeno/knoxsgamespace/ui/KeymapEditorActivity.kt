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
    private val prefs by lazy { getSharedPreferences(Constants.PREFS, MODE_PRIVATE) }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_keymap_editor)
        val name = findViewById<EditText>(R.id.etName)
        val label = findViewById<EditText>(R.id.etLabel)
        val x = findViewById<EditText>(R.id.etX)
        val y = findViewById<EditText>(R.id.etY)
        val size = findViewById<EditText>(R.id.etSize)
        val repeat = findViewById<EditText>(R.id.etRepeatMs)
        val type = findViewById<EditText>(R.id.etType)
        findViewById<Button>(R.id.btnSave).setOnClickListener {
            val profileName = name.text.toString().trim().ifBlank { "Free Fire Layout" }
            val buttonLabel = label.text.toString().trim().ifBlank { "A" }.take(4)
            val buttonType = type.text.toString().trim().lowercase().let { if (it in setOf("tap","hold","repeat")) it else "tap" }
            val button = KeymapButton("key_${System.currentTimeMillis()}", x.text.toString().toIntOrNull()?.coerceAtLeast(0) ?: 500,
                y.text.toString().toIntOrNull()?.coerceAtLeast(0) ?: 900,
                size.text.toString().toIntOrNull()?.coerceIn(36,160) ?: 72,
                buttonType, repeat.text.toString().toLongOrNull()?.coerceIn(20L,5000L) ?: 100L, buttonLabel)
            val profiles = KeymapSerializer.deserialize(prefs.getString(Constants.KEY_KEYMAP_PROFILES, "").orEmpty())
            val existing = profiles.firstOrNull { it.name == profileName }
            val updatedProfile = KeymapProfile(profileName, (existing?.buttons.orEmpty() + button).takeLast(24))
            val updatedProfiles = profiles.filterNot { it.name == profileName }.toMutableList()
            updatedProfiles += updatedProfile
            prefs.edit().putString(Constants.KEY_KEYMAP_PROFILES, KeymapSerializer.serialize(updatedProfiles))
                .putString(Constants.KEY_ACTIVE_PROFILE, profileName).apply()
            val pm = PermissionManager(this)
            if (!pm.hasOverlayPermission()) { pm.openOverlaySettings(); toast("Grant overlay permission then press Save again"); return@setOnClickListener }
            if (!pm.hasAccessibilityPermission()) { pm.openAccessibilitySettings(); toast("Enable Accessibility then press Save again"); return@setOnClickListener }
            try { startForegroundService(Intent(this, KeymapOverlayService::class.java)); toast("Layout saved with ${updatedProfile.buttons.size} buttons; overlay started") }
            catch (_: Exception) { toast("Could not start overlay") }
        }
        findViewById<Button>(R.id.btnStop).setOnClickListener { stopService(Intent(this, KeymapOverlayService::class.java)) }
    }
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
}