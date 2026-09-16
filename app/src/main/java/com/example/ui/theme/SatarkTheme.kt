package com.example.ui.theme

import com.example.ui.theme.LocalSatarkColors

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class SatarkColors(
    val background: Color,
    val surface: Color,
    val surfaceSecondary: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val tertiaryText: Color,
    val primary: Color,
    val primaryLight: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val border: Color,
    val disabled: Color,
    val isDark: Boolean = false
)

val LocalSatarkColors = staticCompositionLocalOf {
    SatarkColors(
        background = Color.Unspecified,
        surface = Color.Unspecified,
        surfaceSecondary = Color.Unspecified,
        primaryText = Color.Unspecified,
        secondaryText = Color.Unspecified,
        tertiaryText = Color.Unspecified,
        primary = Color.Unspecified,
        primaryLight = Color.Unspecified,
        success = Color.Unspecified,
        warning = Color.Unspecified,
        danger = Color.Unspecified,
        border = Color.Unspecified,
        disabled = Color.Unspecified,
        isDark = false
    )
}

val LightSatarkColors = SatarkColors(
    background = Color(0xFFF8FAFC),
    surface = Color(0xFFFFFFFF),
    surfaceSecondary = Color(0xFFF1F5F9),
    primaryText = Color(0xFF0F172A),
    secondaryText = Color(0xFF475569),
    tertiaryText = Color(0xFF94A3B8),
    primary = Color(0xFF3B82F6),
    primaryLight = Color(0xFFEFF6FF),
    success = Color(0xFF10B981),
    warning = Color(0xFFF59E0B),
    danger = Color(0xFFEF4444),
    border = Color(0xFFE2E8F0),
    disabled = Color(0xFFCBD5E1),
    isDark = false
)

val DarkSatarkColors = SatarkColors(
    background = Color(0xFF0F172A), // Deep Navy background
    surface = Color(0xFF1E293B), // Slightly lighter surface
    surfaceSecondary = Color(0xFF334155),
    primaryText = Color(0xFFF8FAFC), // White/Off-white text
    secondaryText = Color(0xFF94A3B8), // Light-gray secondary
    tertiaryText = Color(0xFF64748B),
    primary = Color(0xFF60A5FA), // Lightened SATARK blue
    primaryLight = Color(0xFF1E3A8A), // Darkened primary light
    success = Color(0xFF34D399), // Adjusted green for dark mode
    warning = Color(0xFFFBBF24), // Adjusted amber for dark mode
    danger = Color(0xFFF87171), // Adjusted red for dark mode
    border = Color(0xFF334155),
    disabled = Color(0xFF475569),
    isDark = true
)
