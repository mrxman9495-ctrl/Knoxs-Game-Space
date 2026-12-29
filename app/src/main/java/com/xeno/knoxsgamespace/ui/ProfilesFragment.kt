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
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import com.xeno.knoxsgamespace.R
import com.xeno.knoxsgamespace.core.Constants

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
        fun count(key: String) = prefs.getString(key, "").orEmpty().let { raw ->
            if (raw.isBlank()) 0 else raw.split("====").count { it.isNotBlank() }
        }
        target.text = """
            Keymap profiles: ${count(Constants.KEY_KEYMAP_PROFILES)}
            Macro profiles: ${count(Constants.KEY_MACRO_PROFILES)}
            Crosshair profiles: ${count(Constants.KEY_CROSSHAIR_PROFILES)}
            Tap profiles: ${count(Constants.KEY_TAP_PROFILES)}
            Sensitivity profiles: ${count(Constants.KEY_SENS_PROFILES)}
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
            val text = requireContext().contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: error("Cannot read backup")
            val lines = text.lineSequence().toList()
            require(lines.firstOrNull() == "KNOX_BACKUP|1") { "Invalid KNOX backup file" }
            val editor = requireContext().getSharedPreferences(Constants.PREFS, Context.MODE_PRIVATE).edit().clear()
            lines.drop(1).forEach { line ->
                val p = line.split("|", limit = 3)
                if (p.size != 3) return@forEach
                val key = String(Base64.decode(p[1], Base64.DEFAULT), Charsets.UTF_8)
                val value = String(Base64.decode(p[2], Base64.DEFAULT), Charsets.UTF_8)
                when (p[0]) {
                    "S" -> editor.putString(key, value)
                    "I" -> value.toIntOrNull()?.let { editor.putInt(key, it) }
                    "L" -> value.toLongOrNull()?.let { editor.putLong(key, it) }
                    "B" -> editor.putBoolean(key, value.toBoolean())
                    "F" -> value.toFloatOrNull()?.let { editor.putFloat(key, it) }
                }
            }
            check(editor.commit()) { "Could not save imported settings" }
            refreshProfileCounts()
            toast("Backup restored")
        } catch (e: Exception) { toast("Import failed: ${e.message ?: "unknown error"}") }
    }

    private fun toast(message: String) = Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
    override fun onDestroyView() { profilesView = null; super.onDestroyView() }
}