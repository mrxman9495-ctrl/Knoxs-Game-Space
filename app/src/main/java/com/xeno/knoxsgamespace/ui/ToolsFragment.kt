package com.xeno.knoxsgamespace.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.xeno.knoxsgamespace.R
import com.xeno.knoxsgamespace.core.PermissionManager
import com.xeno.knoxsgamespace.services.MonitorService

class ToolsFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_tools, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val permissionManager = PermissionManager(requireContext())
        view.findViewById<Button>(R.id.btnModuleHub).setOnClickListener { startActivity(Intent(requireContext(), ModuleHubActivity::class.java)) }

        view.findViewById<Button>(R.id.btnKeymap).setOnClickListener {
            startActivity(Intent(requireContext(), KeymapEditorActivity::class.java))
        }
        view.findViewById<Button>(R.id.btnMacro).setOnClickListener {
            startActivity(Intent(requireContext(), MacroEditorActivity::class.java))
        }
        view.findViewById<Button>(R.id.btnCrosshair).setOnClickListener {
            startActivity(Intent(requireContext(), CrosshairConfigActivity::class.java))
        }
        view.findViewById<Button>(R.id.btnTap).setOnClickListener {
            startActivity(Intent(requireContext(), TapConfigActivity::class.java))
        }
        view.findViewById<Button>(R.id.btnMonitor).setOnClickListener {
            if (!permissionManager.hasOverlayPermission()) {
                permissionManager.openOverlaySettings()
                return@setOnClickListener
            }

            try {
                ContextCompat.startForegroundService(
                    requireContext(),
                    Intent(requireContext(), MonitorService::class.java)
                )
            } catch (_: Exception) {
                Toast.makeText(
                    requireContext(),
                    "Could not start monitor. Check notification and overlay permissions.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
        view.findViewById<Button>(R.id.btnSens).setOnClickListener {
            startActivity(Intent(requireContext(), SensitivityActivity::class.java))
        }
    }
}
