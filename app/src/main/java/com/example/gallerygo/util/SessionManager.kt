package com.example.gallerygo.util

import android.content.Context
import android.content.SharedPreferences

class SessionManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    companion object {
        // SharedPreference storage file identity name
        private const val PREF_NAME = "gallery_go_session"
        // Storage key string for holding user login timestamp
        private const val KEY_LOGIN_TIME = "login_time"
        // Total allowed session validity timeline limit (24 hours)
        private const val SESSION_DURATION = 24 * 60 * 60 * 1000L // 24 hours in milliseconds

        // Key for theme preference
        private const val KEY_APP_THEME = "app_theme"
        // Key for text size preference
        private const val KEY_TEXT_SIZE = "text_size"
    }

    // Saves current timestamp to start user session
    fun startSession() {
        prefs.edit().putLong(KEY_LOGIN_TIME, System.currentTimeMillis()).apply()
    }

    // Checks if current session is within valid duration limits
    fun isSessionValid(): Boolean {
        val loginTime = prefs.getLong(KEY_LOGIN_TIME, 0L)
        if (loginTime == 0L) return false
        
        val currentTime = System.currentTimeMillis()
        return (currentTime - loginTime) < SESSION_DURATION
    }

    // Verifies if a login timestamp exists in preferences
    fun hasSession(): Boolean {
        return prefs.contains(KEY_LOGIN_TIME)
    }

    // Deletes saved login timestamp to end user session
    fun clearSession() {
        prefs.edit().remove(KEY_LOGIN_TIME).apply()
    }

    // Saves the selected app theme (Light, Dark, or System)
    fun setAppTheme(themeMode: Int) {
        prefs.edit().putInt(KEY_APP_THEME, themeMode).apply()
    }

    // Retrieves the currently saved app theme
    fun getAppTheme(): Int {
        // Default to system settings if nothing is saved
        return prefs.getInt(KEY_APP_THEME, -1) // -1 can represent MODE_NIGHT_FOLLOW_SYSTEM
    }

    // Saves the selected text size preference
    fun setTextSize(size: String) {
        prefs.edit().putString(KEY_TEXT_SIZE, size).apply()
    }

    // Retrieves the currently saved text size preference
    fun getTextSize(): String {
        return prefs.getString(KEY_TEXT_SIZE, "medium") ?: "medium"
    }
}
