package com.xeno.knoxsgamespace.ui

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.xeno.knoxsgamespace.R
import com.xeno.knoxsgamespace.core.Constants
import com.xeno.knoxsgamespace.core.PermissionManager
import com.xeno.knoxsgamespace.services.CrazyTapService
import org.json.JSONArray
import org.json.JSONObject

class TapConfigActivity : AppCompatActivity() {
    private val prefs by lazy { getSharedPreferences(Constants.PREFS, MODE_PRIVATE) }
    private lateinit var etX: EditText
    private lateinit var etY: EditText
    private lateinit var etInt: EditText
    private lateinit var etCnt: EditText
    private lateinit var etProfile: EditText
    private data class TapPreset(val name: String, val x: Int, val y: Int, val interval: Long, val count: Int)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tap_config)
        etX = findViewById(R.id.etX); etY = findViewById(R.id.etY)
        etInt = findViewById(R.id.etInterval); etCnt = findViewById(R.id.etCount)
        etX.setText(prefs.getInt("tap_x", 500).toString())
        etY.setText(prefs.getInt("tap_y", 500).toString())
        etInt.setText(prefs.getLong("tap_interval", 100L).toString())
        etCnt.setText(prefs.getInt("tap_count", 0).toString())

        val root = etX.parent as LinearLayout
        etProfile = EditText(this).apply { hint = "Tap profile name" }
        root.addView(etProfile, root.indexOfChild(findViewById(R.id.btnSave)))
        addAction(root, "Save as Tap Profile") { saveProfile() }
        addAction(root, "Load Tap Profile") { loadProfile() }
        addAction(root, "Delete Tap Profile") { deleteProfile() }

        findViewById<Button>(R.id.btnSave).setOnClickListener { saveSettings() }
        findViewById<Button>(R.id.btnStart).setOnClickListener {
            saveSettings()
            val pm = PermissionManager(this)
            if (!pm.hasAccessibilityPermission()) {
                pm.openAccessibilitySettings()
                toast("Enable KNOX Accessibility, then start again")
                return@setOnClickListener
            }
            try { startForegroundService(Intent(this, CrazyTapService::class.java)) }
            catch (_: Exception) { toast("Android blocked the tap service") }
        }
        findViewById<Button>(R.id.btnStop).setOnClickListener {
            stopService(Intent(this, CrazyTapService::class.java))
            toast("Tap service stopped")
        }
    }

    private fun addAction(root: LinearLayout, title: String, action: () -> Unit) {
        root.addView(Button(this).apply { text = title; setOnClickListener { action() } },
            root.indexOfChild(findViewById(R.id.btnSave)))
    }

    private fun readSettings(): TapPreset = TapPreset(
        etProfile.text.toString().trim().ifBlank { "Tap Profile" }.take(80),
        etX.text.toString().toIntOrNull()?.coerceAtLeast(0) ?: 500,
        etY.text.toString().toIntOrNull()?.coerceAtLeast(0) ?: 500,
        etInt.text.toString().toLongOrNull()?.coerceIn(20L, 60_000L) ?: 100L,
        etCnt.text.toString().toIntOrNull()?.coerceIn(0, 100_000) ?: 0
    )

    private fun saveSettings() {
        val p = readSettings()
        prefs.edit().putInt("tap_x", p.x).putInt("tap_y", p.y)
            .putLong("tap_interval", p.interval).putInt("tap_count", p.count).apply()
        etX.setText(p.x.toString()); etY.setText(p.y.toString())
        etInt.setText(p.interval.toString()); etCnt.setText(p.count.toString())
        toast("Tap settings saved")
    }

    private fun profiles(): List<TapPreset> = runCatching {
        val json = JSONArray(prefs.getString(Constants.KEY_TAP_PROFILES, "").orEmpty())
        (0 until json.length()).mapNotNull { i ->
            val o = json.optJSONObject(i) ?: return@mapNotNull null
            TapPreset(o.optString("name", "Tap").take(80),
                o.optInt("x", 500).coerceAtLeast(0), o.optInt("y", 500).coerceAtLeast(0),
                o.optLong("interval", 100L).coerceIn(20L, 60_000L),
                o.optInt("count", 0).coerceIn(0, 100_000))
        }.take(100)
    }.getOrDefault(emptyList())

    private fun writeProfiles(items: List<TapPreset>) {
        val json = JSONArray()
        items.take(100).forEach { p ->
            json.put(JSONObject().put("name", p.name).put("x", p.x).put("y", p.y)
                .put("interval", p.interval).put("count", p.count))
        }
        prefs.edit().putString(Constants.KEY_TAP_PROFILES, json.toString()).apply()
    }

    private fun saveProfile() {
        val p = readSettings()
        val all = profiles().filterNot { it.name.equals(p.name, true) }.toMutableList()
        if (all.size >= 100) { toast("Maximum 100 tap profiles"); return }
        all += p
        writeProfiles(all)
        saveSettings()
        toast("Tap profile '${p.name}' saved")
    }

    private fun loadProfile() {
        val all = profiles()
        if (all.isEmpty()) { toast("No saved tap profiles"); return }
        AlertDialog.Builder(this).setTitle("Load Tap Profile")
            .setItems(all.map { it.name }.toTypedArray()) { _, index ->
                val p = all[index]
                etProfile.setText(p.name); etX.setText(p.x.toString()); etY.setText(p.y.toString())
                etInt.setText(p.interval.toString()); etCnt.setText(p.count.toString())
                saveSettings()
                toast("Loaded ${p.name}")
            }.setNegativeButton("Cancel", null).show()
    }

    private fun deleteProfile() {
        val all = profiles()
        if (all.isEmpty()) { toast("No saved tap profiles"); return }
        AlertDialog.Builder(this).setTitle("Delete Tap Profile")
            .setItems(all.map { it.name }.toTypedArray()) { _, index ->
                val removed = all[index]
                writeProfiles(all.filterNot { it.name == removed.name })
                if (etProfile.text.toString().trim() == removed.name) etProfile.setText("")
                toast("Deleted ${removed.name}")
            }.setNegativeButton("Cancel", null).show()
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}
