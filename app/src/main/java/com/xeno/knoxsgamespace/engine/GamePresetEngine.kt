package com.xeno.knoxsgamespace.engine

import android.content.Context
import android.content.SharedPreferences
import com.xeno.knoxsgamespace.core.Constants

/**
 * Persists safe, per-game Android session preferences.
 *
 * This engine deliberately does not claim to tune CPU/GPU clocks or modify
 * another app's private settings. It stores values that GameModeActivity can
 * apply through public Android APIs after the user grants the required access.
 */
class GamePresetEngine(context: Context) {
    enum class Mode { PERFORMANCE, BALANCED, BATTERY_SAVER }

    data class Preset(
        val mode: Mode,
        val brightness: Int,
        val keepScreenOn: Boolean,
        val requestDnd: Boolean
    )

    private val prefs: SharedPreferences = context.applicationContext
        .getSharedPreferences(Constants.PREFS, Context.MODE_PRIVATE)

    fun presetFor(mode: Mode): Preset = when (mode) {
        Mode.PERFORMANCE -> Preset(mode, 220, true, true)
        Mode.BALANCED -> Preset(mode, 150, true, false)
        Mode.BATTERY_SAVER -> Preset(mode, 85, false, true)
    }

    fun save(packageName: String, preset: Preset) {
        require(packageName.isNotBlank()) { "Game package name is required" }
        val key = key(packageName)
        prefs.edit()
            .putString("${key}_mode", preset.mode.name)
            .putInt("${key}_brightness", preset.brightness.coerceIn(10, 255))
            .putBoolean("${key}_keep_screen", preset.keepScreenOn)
            .putBoolean("${key}_dnd", preset.requestDnd)
            .apply()
    }

    fun load(packageName: String): Preset? {
        if (packageName.isBlank()) return null
        val key = key(packageName)
        val mode = runCatching {
            Mode.valueOf(prefs.getString("${key}_mode", null) ?: return null)
        }.getOrNull() ?: return null
        if (!prefs.contains("${key}_brightness")) return null
        return Preset(
            mode = mode,
            brightness = prefs.getInt("${key}_brightness", 128).coerceIn(10, 255),
            keepScreenOn = prefs.getBoolean("${key}_keep_screen", false),
            requestDnd = prefs.getBoolean("${key}_dnd", false)
        )
    }

    fun remove(packageName: String) {
        if (packageName.isBlank()) return
        val key = key(packageName)
        prefs.edit()
            .remove("${key}_mode")
            .remove("${key}_brightness")
            .remove("${key}_keep_screen")
            .remove("${key}_dnd")
            .apply()
    }

    private fun key(packageName: String) = "game_session_${packageName}"
}
