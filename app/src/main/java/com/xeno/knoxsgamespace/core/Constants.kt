package com.xeno.knoxsgamespace.core

object Constants {
    const val CHANNEL_ID = "knox_fgs_channel"
    const val NOTIF_ID_PANEL = 1001
    const val NOTIF_ID_CROSSHAIR = 1002
    const val NOTIF_ID_MONITOR = 1003
    const val NOTIF_ID_TAP = 1004
    const val NOTIF_ID_KEYMAP = 1005

    const val PREFS = "knox_prefs"
    const val KEY_KEYMAP_PROFILES = "keymap_profiles"
    const val KEY_MACRO_PROFILES = "macro_profiles"
    const val KEY_CROSSHAIR_PROFILES = "crosshair_profiles"
    const val KEY_TAP_PROFILES = "tap_profiles"
    const val KEY_SENS_PROFILES = "sens_profiles"
    const val KEY_GAME_LIBRARY = "game_library"
    const val KEY_ACTIVE_PROFILE = "active_profile"

    // Actions for accessibility service
    const val ACTION_TAP = "com.xeno.knoxsgamespace.TAP"
    const val ACTION_SWIPE = "com.xeno.knoxsgamespace.SWIPE"
    const val ACTION_MACRO_PLAY = "com.xeno.knoxsgamespace.MACRO_PLAY"
    const val ACTION_MACRO_STOP = "com.xeno.knoxsgamespace.MACRO_STOP"

    // Limits (truthful constraints)
    const val MAX_MACRO_EVENTS = 500
    const val MAX_REPEAT_COUNT = 1000
}