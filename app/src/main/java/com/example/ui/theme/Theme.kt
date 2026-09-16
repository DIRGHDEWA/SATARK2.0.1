package com.example.ui.theme

import com.example.ui.theme.LocalSatarkColors

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

import androidx.compose.runtime.CompositionLocalProvider

private val DarkColorScheme =
  darkColorScheme(
    primary = SatarkCyan,
    onPrimary = SatarkBackgroundDark,
    primaryContainer = SatarkPrimaryContainer,
    onPrimaryContainer = SatarkOnPrimaryContainer,
    secondary = SatarkSecondary,
    onSecondary = SatarkOnSecondary,
    tertiary = SatarkWarningAmber,
    error = SatarkDangerRed,
    background = SatarkBackgroundDark,
    surface = SatarkSurfaceDark,
    surfaceVariant = SatarkSurfaceVariantDark,
    onBackground = SatarkBackgroundLight,
    onSurface = SatarkBackgroundLight,
    outline = SatarkOutlineDark
  )

private val LightColorScheme =
  lightColorScheme(
    primary = SatarkPrimary,
    onPrimary = SatarkOnPrimary,
    primaryContainer = SatarkPrimaryContainer,
    onPrimaryContainer = SatarkOnPrimaryContainer,
    secondary = SatarkSecondary,
    onSecondary = SatarkOnSecondary,
    tertiary = SatarkWarningAmber,
    error = SatarkEmergencyCrimson,
    background = SatarkBackgroundLight,
    surface = SatarkSurfaceLight,
    surfaceVariant = SatarkSurfaceVariantLight,
    onBackground = SatarkBackgroundDark,
    onSurface = SatarkBackgroundDark,
    outline = SatarkOutlineLight
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Dynamic color is available on Android 12+
  dynamicColor: Boolean = true,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }

      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  val satarkColors = if (darkTheme) DarkSatarkColors else LightSatarkColors

  CompositionLocalProvider(LocalSatarkColors provides satarkColors) {
    MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
  }
}
