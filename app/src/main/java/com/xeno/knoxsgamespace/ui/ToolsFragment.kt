package com.xeno.knoxsgamespace.ui

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.xeno.knoxsgamespace.R
import com.xeno.knoxsgamespace.core.PermissionManager
import com.xeno.knoxsgamespace.services.FloatingPanelService
import com.xeno.knoxsgamespace.services.MonitorService

class ToolsFragment : Fragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.fragment_tools, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val context = requireContext()
        val permissionManager = PermissionManager(context)
        view.findViewById<Button>(R.id.btnModuleHub).setOnClickListener {
            startActivity(Intent(context, ModuleHubActivity::class.java))
        }
        view.findViewById<Button>(R.id.btnFloatingPanel).setOnClickListener {
            if (!permissionManager.hasOverlayPermission()) {
                permissionManager.openOverlaySettings()
                Toast.makeText(context, "Allow Display over other apps, then tap Start again.", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            try {
                ContextCompat.startForegroundService(context, Intent(context, FloatingPanelService::class.java))
                Toast.makeText(context, "KNOX floating panel started. Open a game and use the K bubble.", Toast.LENGTH_LONG).show()
            } catch (_: Exception) {
                Toast.makeText(context, "Could not start panel. Check notification and overlay permissions.", Toast.LENGTH_LONG).show()
            }
        }
        view.findViewById<Button>(R.id.btnKeymap).setOnClickListener { startActivity(Intent(context, KeymapEditorActivity::class.java)) }
        view.findViewById<Button>(R.id.btnMacro).setOnClickListener { startActivity(Intent(context, MacroEditorActivity::class.java)) }
        view.findViewById<Button>(R.id.btnCrosshair).setOnClickListener { startActivity(Intent(context, CrosshairConfigActivity::class.java)) }
        view.findViewById<Button>(R.id.btnTap).setOnClickListener { startActivity(Intent(context, TapConfigActivity::class.java)) }
        view.findViewById<Button>(R.id.btnMonitor).setOnClickListener {
            if (!permissionManager.hasOverlayPermission()) { permissionManager.openOverlaySettings(); return@setOnClickListener }
            try { ContextCompat.startForegroundService(context, Intent(context, MonitorService::class.java)) }
            catch (_: Exception) { Toast.makeText(context, "Could not start monitor. Check notification and overlay permissions.", Toast.LENGTH_LONG).show() }
        }
        view.findViewById<Button>(R.id.btnSens).setOnClickListener { startActivity(Intent(context, SensitivityActivity::class.java)) }
    }
}