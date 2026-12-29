package com.xeno.knoxsgamespace.ui

import android.os.Bundle
import android.app.AlertDialog
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.xeno.knoxsgamespace.core.Constants
import com.xeno.knoxsgamespace.data.SensitivityProfile
import com.xeno.knoxsgamespace.data.SensitivitySerializer

class SensitivityActivity : AppCompatActivity() {
    private val prefs by lazy { getSharedPreferences(Constants.PREFS, MODE_PRIVATE) }
    private val fields = linkedMapOf<String, EditText>()
    private lateinit var profileName: EditText
    private lateinit var saved: TextView
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply { orientation=1;setPadding(dp(16),dp(18),dp(16),dp(24));setBackgroundColor(0xFF080C10.toInt()) }
        setContentView(ScrollView(this).apply { addView(root) })
        root.addView(TextView(this).apply { text="FREE FIRE SENSITIVITY PROFILES";textSize=21f;setTextColor(0xFF50FF96.toInt()) })
        root.addView(TextView(this).apply { text="Reference values only. KNOX cannot change Free Fire's internal settings.";setTextColor(0xFFBBBBBB.toInt());setPadding(0,dp(8),0,dp(12)) })
        profileName=EditText(this).apply { hint="Profile name";setTextColor(-1) };root.addView(profileName)
        listOf("General","Red Dot","2x Scope","4x Scope","Sniper","Free Look").forEach { label ->
            root.addView(TextView(this).apply { text=label;setTextColor(0xFF50FF96.toInt()) })
            val input=EditText(this).apply { hint="$label (0–200)";inputType=android.text.InputType.TYPE_CLASS_NUMBER;setText("100");setTextColor(-1) }
            fields[label]=input;root.addView(input)
        }
        root.addView(Button(this).apply { text="Save Sensitivity Profile";setOnClickListener { saveProfile() } })
        root.addView(Button(this).apply { text="Load Saved Profile";setOnClickListener { loadProfile() } })
        root.addView(Button(this).apply { text="Delete Saved Profile";setOnClickListener { deleteProfile() } })
        saved=TextView(this).apply { setTextColor(-1);setPadding(0,dp(14),0,dp(8)) };root.addView(saved)
        renderSaved()
    }
    private fun saveProfile() {
        val name=profileName.text.toString().trim().ifBlank { "Free Fire ${System.currentTimeMillis()%10000}" }
        val values=fields.values.map { it.text.toString().toIntOrNull()?.coerceIn(0,200) ?: 100 }
        val profile=SensitivityProfile(name,values[0],values[1],values[2],values[3],values[4],values[5])
        val list=SensitivitySerializer.deserialize(prefs.getString(Constants.KEY_SENS_PROFILES,"").orEmpty()).filterNot{it.name==name}.toMutableList()
        list+=profile;prefs.edit().putString(Constants.KEY_SENS_PROFILES,SensitivitySerializer.serialize(list)).apply()
        Toast.makeText(this,"Profile saved",Toast.LENGTH_SHORT).show();renderSaved()
    }
    private fun loadProfile() {
        val list = SensitivitySerializer.deserialize(prefs.getString(Constants.KEY_SENS_PROFILES, "").orEmpty())
        if (list.isEmpty()) { Toast.makeText(this, "No saved profiles", Toast.LENGTH_SHORT).show(); return }
        AlertDialog.Builder(this).setTitle("Choose sensitivity profile")
            .setItems(list.map { it.name }.toTypedArray()) { _, index ->
                val p = list[index]
                profileName.setText(p.name)
                val values = listOf(p.general, p.redDot, p.scope2x, p.scope4x, p.sniper, p.freeLook)
                fields.values.forEachIndexed { i, field -> field.setText(values[i].toString()) }
                Toast.makeText(this, "Loaded ${p.name}", Toast.LENGTH_SHORT).show()
            }.setNegativeButton("Cancel", null).show()
    }

    private fun deleteProfile() {
        val list = SensitivitySerializer.deserialize(prefs.getString(Constants.KEY_SENS_PROFILES, "").orEmpty())
        if (list.isEmpty()) { Toast.makeText(this, "No profiles to delete", Toast.LENGTH_SHORT).show(); return }
        AlertDialog.Builder(this).setTitle("Delete sensitivity profile")
            .setItems(list.map { it.name }.toTypedArray()) { _, index ->
                val selected = list[index]
                val remaining = list.filterNot { it.name == selected.name }
                prefs.edit().putString(Constants.KEY_SENS_PROFILES, SensitivitySerializer.serialize(remaining)).apply()
                if (profileName.text.toString() == selected.name) profileName.setText("")
                Toast.makeText(this, "Deleted ${selected.name}", Toast.LENGTH_SHORT).show()
                renderSaved()
            }.setNegativeButton("Cancel", null).show()
    }

    private fun renderSaved() {
        val list=SensitivitySerializer.deserialize(prefs.getString(Constants.KEY_SENS_PROFILES,"").orEmpty())
        saved.text=if(list.isEmpty())"No profiles saved." else list.joinToString("\n\n"){p->"${p.name}\nGeneral ${p.general} • Red Dot ${p.redDot} • 2x ${p.scope2x} • 4x ${p.scope4x} • Sniper ${p.sniper} • Free Look ${p.freeLook}"}
    }
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
}