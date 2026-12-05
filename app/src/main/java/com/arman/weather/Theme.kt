package com.arman.weather

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val WeatherColorScheme = darkColorScheme(
    primary = Color(0xFF9CC4FF),
    onPrimary = Color(0xFF0B2038),
    primaryContainer = Color(0xFF2F5D96),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFFFFC94D),
    onSecondary = Color(0xFF241A00),
    background = Color(0xFF0E1B33),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF16294A),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF223A60),
    onSurfaceVariant = Color(0xFFD6E2F5),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

@Composable
fun ArmanWeatherTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = WeatherColorScheme,
        typography = Typography(),
        content = content
    )
}
