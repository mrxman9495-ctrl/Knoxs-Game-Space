package com.xeno.knoxsgamespace.ui

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.xeno.knoxsgamespace.R
import com.xeno.knoxsgamespace.core.PermissionManager
import com.xeno.knoxsgamespace.core.ShizukuBridge
import android.content.pm.PackageManager
import rikka.shizuku.Shizuku

class PermissionsActivity : AppCompatActivity() {
    private lateinit var permissionManager: PermissionManager
    private lateinit var statusView: TextView
    private val shizukuRequestCode = 7401
    private val shizukuPermissionListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == shizukuRequestCode) {
            val granted = grantResult == PackageManager.PERMISSION_GRANTED
            Toast.makeText(this, if (granted) "Shizuku permission granted to KNOX" else "Shizuku permission denied", Toast.LENGTH_LONG).show()
            refreshPermissionStatus()
        }
    }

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
            if (!permissionManager.isShizukuInstalled()) {
                Toast.makeText(this, "Install the official Shizuku app first.", Toast.LENGTH_LONG).show()
            } else if (!Shizuku.pingBinder()) {
                permissionManager.openShizuku()
                Toast.makeText(this, "Start Shizuku service using Wireless debugging or root, then return here.", Toast.LENGTH_LONG).show()
            } else if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Reading Android release through Shizuku...", Toast.LENGTH_SHORT).show()
                Thread {
                    val release = ShizukuBridge.readAndroidRelease()
                    runOnUiThread {
                        Toast.makeText(this, release?.let { "Shizuku Binder OK — Android $it" }
                            ?: "Shizuku command unavailable", Toast.LENGTH_LONG).show()
                        refreshPermissionStatus()
                    }
                }.start()
            } else {
                try { Shizuku.requestPermission(shizukuRequestCode) }
                catch (_: Exception) { Toast.makeText(this, "Could not request Shizuku permission.", Toast.LENGTH_LONG).show() }
            }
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

    override fun onStart() {
        super.onStart()
        Shizuku.addRequestPermissionResultListener(shizukuPermissionListener)
    }

    override fun onStop() {
        Shizuku.removeRequestPermissionResultListener(shizukuPermissionListener)
        super.onStop()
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
            Shizuku service: ${status(ShizukuBridge.isBinderAlive())}
            Shizuku permission: ${status(ShizukuBridge.hasPermission())}
            Root binary: ${status(permissionManager.hasRootBinary())}
            Root grant: request when needed
            Wireless debugging: enable from Developer Options
        """.trimIndent()
    }

    private fun status(value: Boolean) = if (value) "AVAILABLE" else "NOT GRANTED"
}