package com.example.guildboard

import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate

// zapamiętuje wybrany motyw w SharedPreferences
object ThemeManager {

    enum class Mode(val label: String, val nightMode: Int) {
        LIGHT("Jasny", AppCompatDelegate.MODE_NIGHT_NO),
        DARK("Ciemny", AppCompatDelegate.MODE_NIGHT_YES),
        SYSTEM("Zgodnie z systemem", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
    }

    private const val PREFS = "guildboard_settings"
    private const val KEY_MODE = "theme_mode"

    // domyślnie ciemny
    fun getMode(context: Context): Mode {
        val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_MODE, Mode.DARK.name)
        return Mode.entries.firstOrNull { it.name == saved } ?: Mode.DARK
    }

    fun applySaved(context: Context) {
        AppCompatDelegate.setDefaultNightMode(getMode(context).nightMode)
    }

    fun setMode(context: Context, mode: Mode) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_MODE, mode.name).commit()
        AppCompatDelegate.setDefaultNightMode(mode.nightMode)
    }

    fun isNightActive(context: Context): Boolean =
        (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
}
