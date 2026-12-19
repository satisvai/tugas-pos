package id.unsia.kasirku.util

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

object StorePreferences {
    private const val PREF_NAME = "kasirku_prefs"
    private const val KEY_DARK_MODE = "dark_mode"
    private const val KEY_STORE_NAME = "store_name"
    private const val KEY_STORE_ADDRESS = "store_address"

    private const val DEFAULT_STORE_NAME = "KasirKu Store"
    private const val DEFAULT_STORE_ADDRESS = "Jl. Merdeka No. 18, Jakarta"

    fun isDarkMode(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_DARK_MODE, false)
    }

    fun setDarkMode(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DARK_MODE, enabled)
            .apply()
        applyMode(enabled)
    }

    fun toggleTheme(context: Context): Boolean {
        val nextDark = !isDarkMode(context)
        setDarkMode(context, nextDark)
        return nextDark
    }

    fun applySavedTheme(context: Context) {
        applyMode(isDarkMode(context))
    }

    fun getStoreName(context: Context): String {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_STORE_NAME, DEFAULT_STORE_NAME).orEmpty().ifBlank { DEFAULT_STORE_NAME }
    }

    fun getStoreAddress(context: Context): String {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_STORE_ADDRESS, DEFAULT_STORE_ADDRESS).orEmpty().ifBlank { DEFAULT_STORE_ADDRESS }
    }

    fun saveStoreProfile(context: Context, name: String, address: String) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_STORE_NAME, name.trim().ifBlank { DEFAULT_STORE_NAME })
            .putString(KEY_STORE_ADDRESS, address.trim().ifBlank { DEFAULT_STORE_ADDRESS })
            .apply()
    }

    private fun applyMode(isDark: Boolean) {
        val mode = if (isDark) {
            AppCompatDelegate.MODE_NIGHT_YES
        } else {
            AppCompatDelegate.MODE_NIGHT_NO
        }
        AppCompatDelegate.setDefaultNightMode(mode)
    }
}
