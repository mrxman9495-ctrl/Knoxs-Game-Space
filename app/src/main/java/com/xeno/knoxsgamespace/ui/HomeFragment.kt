package com.xeno.knoxsgamespace.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.xeno.knoxsgamespace.R
import com.xeno.knoxsgamespace.core.PermissionManager
import com.xeno.knoxsgamespace.services.FloatingPanelService

class HomeFragment : Fragment() {

    private var statusView: TextView? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_home, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        statusView = view.findViewById(R.id.tvStatus)

        view.findViewById<Button>(R.id.btnPermissions).setOnClickListener {
            startActivity(Intent(requireContext(), PermissionsActivity::class.java))
        }

        view.findViewById<Button>(R.id.btnOpenPanel).setOnClickListener {
            val permissionManager = PermissionManager(requireContext())
            if (!permissionManager.hasOverlayPermission()) {
                permissionManager.openOverlaySettings()
                return@setOnClickListener
            }

            try {
                ContextCompat.startForegroundService(
                    requireContext(),
                    Intent(requireContext(), FloatingPanelService::class.java)
                )
            } catch (_: Exception) {
                Toast.makeText(
                    requireContext(),
                    "Could not start floating panel. Check notification and overlay permissions.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        refreshPermissionStatus()
    }

    override fun onResume() {
        super.onResume()
        refreshPermissionStatus()
    }

    private fun refreshPermissionStatus() {
        val context = context ?: return
        val target = statusView ?: return
        val permissions = PermissionManager(context)
        target.text = buildString {
            append("Overlay permission: ")
            append(if (permissions.hasOverlayPermission()) "Granted" else "Denied")
            append("\nAccessibility: ")
            append(if (permissions.hasAccessibilityPermission()) "Enabled" else "Disabled")
            append("\nNotifications: ")
            append(if (permissions.hasNotificationPermission()) "Allowed" else "Not allowed")
        }
    }

    override fun onDestroyView() {
        statusView = null
        super.onDestroyView()
    }
}
