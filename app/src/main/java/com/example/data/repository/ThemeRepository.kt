package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode {
    LIGHT, DARK, SYSTEM_DEFAULT
}

class ThemeRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("satark_theme_prefs", Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(getSavedThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private fun getSavedThemeMode(): ThemeMode {
        val saved = prefs.getString("theme_mode", ThemeMode.SYSTEM_DEFAULT.name)
        return try {
            ThemeMode.valueOf(saved ?: ThemeMode.SYSTEM_DEFAULT.name)
        } catch (e: Exception) {
            ThemeMode.SYSTEM_DEFAULT
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString("theme_mode", mode.name).apply()
        _themeMode.value = mode
    }
}
