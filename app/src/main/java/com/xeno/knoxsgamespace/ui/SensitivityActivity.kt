package com.xeno.knoxsgamespace.ui

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.xeno.knoxsgamespace.R
import com.xeno.knoxsgamespace.core.Constants
import com.xeno.knoxsgamespace.data.SensitivitySerializer

/**
 * Displays saved sensitivity profiles.
 *
 * These are reference values only. Android does not allow an app to
 * change another game's internal sensitivity settings.
 */
class SensitivityActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sensitivity)

        val infoView = findViewById<TextView>(R.id.tvInfo)
        val prefs = getSharedPreferences(Constants.PREFS, MODE_PRIVATE)
        val profiles = SensitivitySerializer.deserialize(
            prefs.getString(Constants.KEY_SENS_PROFILES, "") ?: ""
        )

        infoView.text = buildString {
            appendLine("These profiles are for reference only.")
            appendLine("Android does not allow changing another app's internal settings.")
            appendLine()

            if (profiles.isEmpty()) {
                appendLine("No profiles saved.")
            } else {
                profiles.forEach { profile ->
                    appendLine(
                        "${profile.name}: Gen=${profile.general} RedDot=${profile.redDot} " +
                            "2X=${profile.scope2x} 4X=${profile.scope4x} " +
                            "Sniper=${profile.sniper} FreeLook=${profile.freeLook}"
                    )
                }
            }
        }
    }
}
