package com.xx.attocalc.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.xx.attocalc.R

enum class AppThemeMode(val preferenceValue: String, val labelResource: Int) {
    SYSTEM("system", R.string.theme_system),
    LIGHT("light", R.string.theme_light),
    DARK("dark", R.string.theme_dark);

    companion object {
        fun fromPreference(value: String?): AppThemeMode =
            values().firstOrNull { it.preferenceValue == value } ?: SYSTEM
    }
}

private val LightColors = lightColorScheme(
    primary = Color(0xFF005B8F), secondary = Color(0xFF386A20),
    tertiary = Color(0xFF6A5D00), background = Color(0xFFF8F9FD)
)
private val DarkColors = darkColorScheme(
    primary = Color(0xFF82CFFF), secondary = Color(0xFFA2D18A), tertiary = Color(0xFFDACB67)
)

@Composable
fun StrongFieldTheme(
    themeMode: AppThemeMode,
    content: @Composable () -> Unit
) {
    val useDarkColors = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
    val colorScheme = if (useDarkColors) DarkColors else LightColors

    MaterialTheme(colorScheme = colorScheme) {
        val view = LocalView.current
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = colorScheme.surface.toArgb()
            window.navigationBarColor = colorScheme.surface.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !useDarkColors
                isAppearanceLightNavigationBars = !useDarkColors
            }
        }
        content()
    }
}
