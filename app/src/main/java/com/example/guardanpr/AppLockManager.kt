package com.example.guardanpr

import android.content.Context
import android.content.SharedPreferences

object AppLockManager {

    private const val PREFS_NAME = "app_lock_prefs"
    private const val KEY_PIN = "pin_code"
    private const val KEY_LOCK_ENABLED = "lock_enabled"
    private const val DEFAULT_PIN = "1234"  // PIN по умолчанию

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun savePin(context: Context, pin: String) {
        getPrefs(context).edit().putString(KEY_PIN, pin).apply()
    }

    fun getPin(context: Context): String {
        return getPrefs(context).getString(KEY_PIN, DEFAULT_PIN) ?: DEFAULT_PIN
    }

    fun isPinCorrect(context: Context, inputPin: String): Boolean {
        return inputPin == getPin(context)
    }

    fun setLockEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_LOCK_ENABLED, enabled).apply()
    }

    fun isLockEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_LOCK_ENABLED, false)
    }

    fun resetLock(context: Context) {
        setLockEnabled(context, false)
    }

    fun shouldShowLockScreen(context: Context): Boolean {
        return isLockEnabled(context)
    }
}