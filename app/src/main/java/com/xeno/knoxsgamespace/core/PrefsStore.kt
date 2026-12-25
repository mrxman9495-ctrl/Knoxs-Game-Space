package com.xeno.knoxsgamespace.core

import android.content.Context
import android.content.SharedPreferences

/**
 * Simple, dependency-free persistence layer.
 * Uses SharedPreferences with a small manual serialization format so the app
 * remains buildable on GitHub Actions without extra JSON libraries.
 */
class PrefsStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(Constants.PREFS, Context.MODE_PRIVATE)

    // ---- Generic getters/setters ----
    fun putString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    fun getString(key: String, def: String = ""): String =
        prefs.getString(key, def) ?: def

    fun putInt(key: String, value: Int) {
        prefs.edit().putInt(key, value).apply()
    }

    fun getInt(key: String, def: Int = 0): Int =
        prefs.getInt(key, def)

    fun putBoolean(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
    }

    fun getBoolean(key: String, def: Boolean = false): Boolean =
        prefs.getBoolean(key, def)

    fun remove(key: String) {
        prefs.edit().remove(key).apply()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }
}