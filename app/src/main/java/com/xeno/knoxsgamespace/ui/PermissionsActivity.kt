package com.xeno.knoxsgamespace.ui

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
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

        findViewById<Button>(R.id.btnOverlay).setOnClickListener {
            permissionManager.openOverlaySettings()
        }
        findViewById<Button>(R.id.btnAcc).setOnClickListener {
            permissionManager.openAccessibilitySettings()
        }
        findViewById<Button>(R.id.btnNotif).setOnClickListener {
            permissionManager.openNotificationSettings()
        }
        findViewById<Button>(R.id.btnUsage).setOnClickListener {
            permissionManager.openUsageAccessSettings()
        }

        refreshPermissionStatus()
    }

    override fun onResume() {
        super.onResume()
        if (::permissionManager.isInitialized && ::statusView.isInitialized) {
            refreshPermissionStatus()
        }
    }

    private fun refreshPermissionStatus() {
        statusView.text = """
            Overlay: ${if (permissionManager.hasOverlayPermission()) "OK" else "MISSING"}
            Accessibility: ${if (permissionManager.hasAccessibilityPermission()) "OK" else "MISSING"}
            Notifications: ${if (permissionManager.hasNotificationPermission()) "OK" else "MISSING"}
            Usage stats: ${if (permissionManager.hasUsageStatsPermission()) "OK" else "MISSING"}
        """.trimIndent()
    }
}
