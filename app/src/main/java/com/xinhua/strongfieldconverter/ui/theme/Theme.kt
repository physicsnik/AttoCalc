package com.xinhua.strongfieldconverter.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF005B8F), secondary = Color(0xFF386A20),
    tertiary = Color(0xFF6A5D00), background = Color(0xFFF8F9FD)
)
private val DarkColors = darkColorScheme(
    primary = Color(0xFF82CFFF), secondary = Color(0xFFA2D18A), tertiary = Color(0xFFDACB67)
)

@Composable
fun StrongFieldTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors, content = content)
}
