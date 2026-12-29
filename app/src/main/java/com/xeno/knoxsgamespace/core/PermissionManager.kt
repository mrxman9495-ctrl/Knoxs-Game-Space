package com.xeno.knoxsgamespace.core

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import java.util.concurrent.TimeUnit
import android.provider.Settings
import androidx.core.content.ContextCompat

/** Permission checks and user-facing settings routes. Nothing is enabled silently. */
class PermissionManager(private val ctx: Context) {
    fun hasOverlayPermission(): Boolean = Settings.canDrawOverlays(ctx)
    fun hasAccessibilityPermission(): Boolean {
        val enabled = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        val expected = "${ctx.packageName}/com.xeno.knoxsgamespace.services.MacroAccessibilityService"
        return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
    }
    fun hasNotificationPermission(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    fun hasUsageStatsPermission(): Boolean {
        val appOps = ctx.getSystemService(Context.APP_OPS_SERVICE) as android.app.AppOpsManager
        return appOps.unsafeCheckOpNoThrow(android.app.AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), ctx.packageName) == android.app.AppOpsManager.MODE_ALLOWED
    }
    fun hasWriteSettingsPermission(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.System.canWrite(ctx)
    fun hasDndPermission(): Boolean {
        val manager = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.M || manager.isNotificationPolicyAccessGranted
    }
    fun isShizukuInstalled(): Boolean = try {
        ctx.packageManager.getPackageInfo("moe.shizuku.privileged.api", 0); true
    } catch (_: Exception) { false }
    fun hasRootBinary(): Boolean = listOf("/system/bin/su", "/system/xbin/su", "/sbin/su", "/vendor/bin/su").any { java.io.File(it).exists() }
    fun openOverlaySettings() = launch(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}")))
    fun openAccessibilitySettings() = launch(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    fun openNotificationSettings() = launch(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName))
    fun openUsageAccessSettings() = launch(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
    fun openWriteSettings() = launch(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${ctx.packageName}")))
    fun openDndSettings() = launch(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
    fun openBatterySettings() = launch(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
    fun openDeveloperSettings() = launch(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
    fun openShizuku(): Boolean {
        val intent = ctx.packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api") ?: return false
        launch(intent); return true
    }
    fun requestRoot(onResult: (Boolean) -> Unit) {
        Thread {
            val granted = try {
                val process = Runtime.getRuntime().exec(arrayOf("su", "-c", "id"))
                val finished = process.waitFor(15, TimeUnit.SECONDS)
                if (!finished) {
                    process.destroyForcibly()
                    false
                } else {
                    val output = process.inputStream.bufferedReader().use { it.readText() }
                    process.exitValue() == 0 && output.contains("uid=0")
                }
            } catch (_: Exception) { false }
            onResult(granted)
        }.start()
    }
    private fun launch(intent: Intent) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try { ctx.startActivity(intent) } catch (_: Exception) {
            ctx.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}