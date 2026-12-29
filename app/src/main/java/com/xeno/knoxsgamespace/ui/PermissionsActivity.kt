package com.xeno.knoxsgamespace.ui

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.xeno.knoxsgamespace.R
import com.xeno.knoxsgamespace.core.PermissionManager

class PermissionsActivity : AppCompatActivity() {
    private lateinit var permissionManager: PermissionManager
    private lateinit var statusView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_permissions)
        permissionManager = PermissionManager(this)
        statusView = findViewById(R.id.tvStatus)
        findViewById<Button>(R.id.btnOverlay).setOnClickListener { permissionManager.openOverlaySettings() }
        findViewById<Button>(R.id.btnAcc).setOnClickListener { permissionManager.openAccessibilitySettings() }
        findViewById<Button>(R.id.btnNotif).setOnClickListener { permissionManager.openNotificationSettings() }
        findViewById<Button>(R.id.btnUsage).setOnClickListener { permissionManager.openUsageAccessSettings() }
        findViewById<Button>(R.id.btnWriteSettings).setOnClickListener { permissionManager.openWriteSettings() }
        findViewById<Button>(R.id.btnDnd).setOnClickListener { permissionManager.openDndSettings() }
        findViewById<Button>(R.id.btnBattery).setOnClickListener { permissionManager.openBatterySettings() }
        findViewById<Button>(R.id.btnWireless).setOnClickListener { permissionManager.openDeveloperSettings() }
        findViewById<Button>(R.id.btnShizuku).setOnClickListener {
            if (!permissionManager.openShizuku()) Toast.makeText(this, "Install Shizuku first, then start its service and authorize KNOX.", Toast.LENGTH_LONG).show()
        }
        findViewById<Button>(R.id.btnRoot).setOnClickListener {
            Toast.makeText(this, "Approve the superuser prompt if your device has a root manager.", Toast.LENGTH_LONG).show()
            permissionManager.requestRoot { granted ->
                runOnUiThread {
                    Toast.makeText(this, if (granted) "Root access granted" else "Root access unavailable or denied", Toast.LENGTH_LONG).show()
                    refreshPermissionStatus()
                }
            }
        }
        refreshPermissionStatus()
    }

    override fun onResume() {
        super.onResume()
        if (::permissionManager.isInitialized && ::statusView.isInitialized) refreshPermissionStatus()
    }

    private fun refreshPermissionStatus() {
        statusView.text = """
            Overlay: ${status(permissionManager.hasOverlayPermission())}
            Accessibility: ${status(permissionManager.hasAccessibilityPermission())}
            Notifications: ${status(permissionManager.hasNotificationPermission())}
            Usage access: ${status(permissionManager.hasUsageStatsPermission())}
            Modify settings: ${status(permissionManager.hasWriteSettingsPermission())}
            DND access: ${status(permissionManager.hasDndPermission())}
            Shizuku app: ${status(permissionManager.isShizukuInstalled())}
            Root binary: ${status(permissionManager.hasRootBinary())}
            Root grant: request when needed
            Wireless debugging: enable from Developer Options
        """.trimIndent()
    }

    private fun status(value: Boolean) = if (value) "AVAILABLE" else "NOT GRANTED"
}