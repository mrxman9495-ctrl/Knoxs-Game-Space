package com.xeno.knoxsgamespace.ui

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import com.xeno.knoxsgamespace.R
import com.xeno.knoxsgamespace.core.Constants
import com.xeno.knoxsgamespace.data.KeymapSerializer
import com.xeno.knoxsgamespace.data.MacroSerializer
import com.xeno.knoxsgamespace.data.CrosshairSerializer
import com.xeno.knoxsgamespace.data.SensitivitySerializer

class ProfilesFragment : Fragment() {
    private var profilesView: TextView? = null
    private val exportLauncher = registerForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) exportBackup(uri)
    }
    private val importLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) importBackup(uri)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.fragment_profiles, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        profilesView = view.findViewById(R.id.tvProfiles)
        view.findViewById<Button>(R.id.btnExportProfiles).setOnClickListener {
            exportLauncher.launch("knox-game-space-backup.knox")
        }
        view.findViewById<Button>(R.id.btnImportProfiles).setOnClickListener {
            importLauncher.launch(arrayOf("text/plain", "application/octet-stream"))
        }
        refreshProfileCounts()
    }

    override fun onResume() { super.onResume(); refreshProfileCounts() }

    private fun refreshProfileCounts() {
        val ctx = context ?: return
        val target = profilesView ?: return
        val prefs = ctx.getSharedPreferences(Constants.PREFS, Context.MODE_PRIVATE)
        val keymaps = KeymapSerializer.deserialize(prefs.getString(Constants.KEY_KEYMAP_PROFILES, "").orEmpty()).size
        val macros = MacroSerializer.deserialize(prefs.getString(Constants.KEY_MACRO_PROFILES, "").orEmpty()).size
        val crosshairs = CrosshairSerializer.deserialize(prefs.getString(Constants.KEY_CROSSHAIR_PROFILES, "").orEmpty()).size
        val sensitivities = SensitivitySerializer.deserialize(prefs.getString(Constants.KEY_SENS_PROFILES, "").orEmpty()).size
        val tapProfiles = runCatching {
            JSONArray(prefs.getString(Constants.KEY_TAP_PROFILES, "").orEmpty()).length()
        }.getOrDefault(0)
        val gamePresets = prefs.all.keys.filter { it.startsWith("game_session_") && it.endsWith("_mode") }.size
        target.text = """
            Keymap profiles: $keymaps
            Macro profiles: $macros
            Crosshair profiles: $crosshairs
            Tap profiles: $tapProfiles
            Sensitivity profiles: $sensitivities
            Game session presets: $gamePresets
        """.trimIndent()
    }

    private fun exportBackup(uri: Uri) {
        try {
            val prefs = requireContext().getSharedPreferences(Constants.PREFS, Context.MODE_PRIVATE)
            val lines = mutableListOf("KNOX_BACKUP|1")
            prefs.all.toSortedMap().forEach { (key, value) ->
                val type: String
                val raw: String
                when (value) {
                    is String -> { type = "S"; raw = value }
                    is Int -> { type = "I"; raw = value.toString() }
                    is Long -> { type = "L"; raw = value.toString() }
                    is Boolean -> { type = "B"; raw = value.toString() }
                    is Float -> { type = "F"; raw = value.toString() }
                    is Set<*> -> {
                        type = "SS"
                        raw = value.filterIsInstance<String>().map {
                            Base64.encodeToString(it.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
                        }.joinToString(",")
                    }
                    else -> return@forEach
                }
                val k = Base64.encodeToString(key.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
                val v = Base64.encodeToString(raw.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
                lines += "$type|$k|$v"
            }
            requireContext().contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(lines.joinToString("\n")) }
                ?: error("Cannot open destination")
            toast("Backup exported")
        } catch (e: Exception) { toast("Export failed: ${e.message ?: "unknown error"}") }
    }

    private fun importBackup(uri: Uri) {
        try {
            val source = requireContext().contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: error("Cannot read backup")
            require(source.length <= 2_000_000) { "Backup file is too large" }
            val lines = source.lineSequence().toList()
            require(lines.firstOrNull() == "KNOX_BACKUP|1") { "Invalid KNOX backup file" }
            require(lines.size <= 10001) { "Too many backup entries" }

            // Parse and validate everything before clearing or changing existing preferences.
            val restored = linkedMapOf<String, Any>()
            lines.drop(1).filter { it.isNotBlank() }.forEach { line ->
                val parts = line.split("|", limit = 3)
                require(parts.size == 3) { "Malformed backup entry" }
                val key = String(Base64.decode(parts[1], Base64.DEFAULT), Charsets.UTF_8)
                val value = String(Base64.decode(parts[2], Base64.DEFAULT), Charsets.UTF_8)
                require(key.isNotBlank() && key.length <= 256) { "Invalid preference key" }
                val parsed: Any = when (parts[0]) {
                    "S" -> value
                    "I" -> value.toIntOrNull() ?: error("Invalid integer value for $key")
                    "L" -> value.toLongOrNull() ?: error("Invalid long value for $key")
                    "B" -> value.toBooleanStrictOrNull() ?: error("Invalid boolean value for $key")
                    "F" -> value.toFloatOrNull()?.takeIf { it.isFinite() } ?: error("Invalid float value for $key")
                    "SS" -> if (value.isBlank()) emptySet<String>() else value.split(",").map {
                        String(Base64.decode(it, Base64.DEFAULT), Charsets.UTF_8)
                    }.toSet()
                    else -> error("Unsupported backup value type")
                }
                restored[key] = parsed
            }

            val editor = requireContext().getSharedPreferences(Constants.PREFS, Context.MODE_PRIVATE).edit().clear()
            restored.forEach { (key, value) ->
                when (value) {
                    is String -> editor.putString(key, value)
                    is Int -> editor.putInt(key, value)
                    is Long -> editor.putLong(key, value)
                    is Boolean -> editor.putBoolean(key, value)
                    is Float -> editor.putFloat(key, value)
                    is Set<*> -> editor.putStringSet(key, value.filterIsInstance<String>())
                }
            }
            check(editor.commit()) { "Could not save imported settings" }
            refreshProfileCounts()
            toast("Backup restored")
        } catch (e: Exception) {
            toast("Import failed; existing profiles were not changed: ${e.message ?: "invalid backup"}")
        }
    }

    private fun toast(message: String) = Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
    override fun onDestroyView() { profilesView = null; super.onDestroyView() }
}