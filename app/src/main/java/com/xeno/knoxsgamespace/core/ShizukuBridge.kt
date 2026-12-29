package com.xeno.knoxsgamespace.core

import android.content.pm.PackageManager
import rikka.shizuku.Shizuku
import java.util.concurrent.TimeUnit

/**
 * Narrow Shizuku bridge. Only exposes a harmless read-only Android property query;
 * it never runs arbitrary shell text supplied by the UI or a game.
 */
object ShizukuBridge {
    fun isBinderAlive(): Boolean = runCatching { Shizuku.pingBinder() }.getOrDefault(false)

    fun hasPermission(): Boolean = runCatching {
        isBinderAlive() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    fun readAndroidRelease(): String? {
        if (!hasPermission()) return null
        return try {
            val process = Shizuku.newProcess(arrayOf("getprop", "ro.build.version.release"), null, null)
            if (!process.waitFor(3, TimeUnit.SECONDS)) {
                process.destroy()
                return null
            }
            if (process.exitValue() != 0) return null
            process.inputStream.bufferedReader().use { it.readText().trim().take(64) }
                .takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }
}
