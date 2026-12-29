package com.xeno.knoxsgamespace.core

import android.content.Context
import android.content.pm.PackageManager
import rikka.shizuku.Shizuku
import java.util.concurrent.TimeUnit

/**
 * Shizuku bridge for a small allow-list of user-requested device setup operations.
 * No command text is accepted from UI fields or games.
 */
object ShizukuBridge {
    data class OperationResult(val name: String, val success: Boolean, val detail: String)

    fun isBinderAlive(): Boolean = runCatching { Shizuku.pingBinder() }.getOrDefault(false)

    fun hasPermission(): Boolean = runCatching {
        isBinderAlive() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    fun readAndroidRelease(): String? = runCommand("getprop", "ro.build.version.release")
        .takeIf { it.first }?.second?.trim()?.take(64)?.takeIf { it.isNotBlank() }

    /**
     * Applies only app-ops and the battery idle whitelist, after the user has
     * explicitly granted KNOX Shizuku permission and taps the setup button.
     * Accessibility remains a deliberate Android Settings action.
     */
    fun applySupportedSetup(context: Context): List<OperationResult> {
        if (!hasPermission()) {
            return listOf(OperationResult("Shizuku permission", false, "Bind/start Shizuku and grant KNOX permission first"))
        }
        val pkg = context.packageName
        val results = mutableListOf<OperationResult>()
        listOf(
            "SYSTEM_ALERT_WINDOW" to "Overlay access",
            "WRITE_SETTINGS" to "Modify system settings",
            "GET_USAGE_STATS" to "Usage access"
        ).forEach { (op, label) ->
            val result = runCommand("cmd", "appops", "set", pkg, op, "allow")
            results += OperationResult(label, result.first, result.second.ifBlank { if (result.first) "Allowed" else "Command failed" })
        }
        val battery = runCommand("cmd", "deviceidle", "whitelist", "+$pkg")
        results += OperationResult("Battery optimization exemption", battery.first,
            battery.second.ifBlank { if (battery.first) "Whitelisted" else "Command failed" })
        return results
    }

    private fun runCommand(vararg args: String): Pair<Boolean, String> {
        if (!hasPermission()) return false to "Shizuku permission not granted"
        return try {
            val process = Shizuku.newProcess(args, null, null)
            val finished = process.waitFor(5, TimeUnit.SECONDS)
            if (!finished) {
                process.destroy()
                false to "Timed out"
            } else {
                val stdout = process.inputStream.bufferedReader().use { it.readText() }.take(512)
                val stderr = process.errorStream.bufferedReader().use { it.readText() }.take(512)
                val output = (stdout + " " + stderr).trim()
                (process.exitValue() == 0) to output
            }
        } catch (e: Exception) {
            false to (e.message ?: "Shizuku command unavailable")
        }
    }
}
