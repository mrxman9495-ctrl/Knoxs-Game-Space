package com.xeno.knoxsgamespace.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.xeno.knoxsgamespace.R
import com.xeno.knoxsgamespace.core.PermissionManager

class SettingsFragment : Fragment() {

    private var statusView: TextView? = null
    private var permissionManager: PermissionManager? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_settings, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        permissionManager = PermissionManager(requireContext())
        statusView = view.findViewById(R.id.tvPermissionStatus)

        view.findViewById<Button>(R.id.btnOverlay).setOnClickListener {
            permissionManager?.openOverlaySettings()
        }
        view.findViewById<Button>(R.id.btnAccessibility).setOnClickListener {
            permissionManager?.openAccessibilitySettings()
        }
        view.findViewById<Button>(R.id.btnNotification).setOnClickListener {
            permissionManager?.openNotificationSettings()
        }
        view.findViewById<Button>(R.id.btnUsage).setOnClickListener {
            permissionManager?.openUsageAccessSettings()
        }

        view.findViewById<Button>(R.id.btnFullPermissions).setOnClickListener {\n            startActivity(Intent(requireContext(), PermissionsActivity::class.java))\n        }\n\n        refreshPermissionStatus()
    }

    override fun onResume() {
        super.onResume()
        refreshPermissionStatus()
    }

    private fun refreshPermissionStatus() {
        val pm = permissionManager ?: return
        val target = statusView ?: return
        target.text = """
            Overlay: ${if (pm.hasOverlayPermission()) "Granted" else "Not granted"}
            Accessibility: ${if (pm.hasAccessibilityPermission()) "Enabled" else "Disabled"}
            Notifications: ${if (pm.hasNotificationPermission()) "Allowed" else "Not allowed"}
            Usage access: ${if (pm.hasUsageStatsPermission()) "Granted" else "Not granted"}
        """.trimIndent()
    }

    override fun onDestroyView() {
        statusView = null
        permissionManager = null
        super.onDestroyView()
    }
}
