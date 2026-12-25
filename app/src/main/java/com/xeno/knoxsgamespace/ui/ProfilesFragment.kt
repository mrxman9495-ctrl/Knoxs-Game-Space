package com.xeno.knoxsgamespace.ui

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.xeno.knoxsgamespace.R
import com.xeno.knoxsgamespace.core.Constants

class ProfilesFragment : Fragment() {

    private var profilesView: TextView? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_profiles, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        profilesView = view.findViewById(R.id.tvProfiles)
        refreshProfileCounts()
    }

    override fun onResume() {
        super.onResume()
        refreshProfileCounts()
    }

    private fun refreshProfileCounts() {
        val context = context ?: return
        val target = profilesView ?: return
        val prefs = context.getSharedPreferences(Constants.PREFS, Context.MODE_PRIVATE)

        fun countProfiles(key: String): Int {
            val raw = prefs.getString(key, "").orEmpty()
            if (raw.isBlank()) return 0
            return raw.split("====").count { it.isNotBlank() }
        }

        target.text = """
            Keymap profiles: ${countProfiles(Constants.KEY_KEYMAP_PROFILES)}
            Macro profiles: ${countProfiles(Constants.KEY_MACRO_PROFILES)}
            Crosshair profiles: ${countProfiles(Constants.KEY_CROSSHAIR_PROFILES)}
            Tap profiles: ${countProfiles(Constants.KEY_TAP_PROFILES)}
            Sensitivity profiles: ${countProfiles(Constants.KEY_SENS_PROFILES)}
        """.trimIndent()
    }

    override fun onDestroyView() {
        profilesView = null
        super.onDestroyView()
    }
}
