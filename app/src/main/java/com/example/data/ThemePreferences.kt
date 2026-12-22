package com.example.data

import android.content.Context

object ThemePreferences {
    private const val PREFS_NAME = "cardwise_theme_prefs"
    private const val KEY_THEME_MODE = "theme_mode"
    const val DEFAULT_THEME_MODE = "PREMIUM_LIGHT"

    fun getSavedThemeMode(context: Context?): String {
        if (context == null) return DEFAULT_THEME_MODE
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_THEME_MODE, DEFAULT_THEME_MODE)?.takeIf { it.isNotBlank() }
            ?: DEFAULT_THEME_MODE
    }

    fun hasExplicitThemeChoice(context: Context?): Boolean {
        if (context == null) return false
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.contains(KEY_THEME_MODE)
    }

    fun saveThemeMode(context: Context?, themeMode: String) {
        if (context == null || themeMode.isBlank()) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_THEME_MODE, themeMode).apply()
    }
}
