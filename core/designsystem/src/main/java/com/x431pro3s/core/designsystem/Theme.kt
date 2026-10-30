package com.x431pro3s.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Automotive Workshop Dark & Red Accent Palette
val RedPrimary = Color(0xFFD32F2F)
val RedDark = Color(0xFFB71C1C)
val RedAccent = Color(0xFFFF5252)

val DarkSurface = Color(0xFF1E1E1E)
val DarkBackground = Color(0xFF121212)
val DarkCard = Color(0xFF252525)

val DiagnosticGreen = Color(0xFF00E676)
val DiagnosticOrange = Color(0xFFFF9100)
val DiagnosticRed = Color(0xFFFF1744)
val DiagnosticBlue = Color(0xFF2979FF)

private val DarkColorScheme = darkColorScheme(
    primary = RedPrimary,
    onPrimary = Color.White,
    primaryContainer = RedDark,
    secondary = DiagnosticBlue,
    background = DarkBackground,
    surface = DarkSurface,
    surfaceVariant = DarkCard,
    onBackground = Color(0xFFE0E0E0),
    onSurface = Color(0xFFEEEEEE)
)

private val LightColorScheme = lightColorScheme(
    primary = RedPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFCDD2),
    secondary = DiagnosticBlue,
    background = Color(0xFFF5F5F5),
    surface = Color.White,
    surfaceVariant = Color(0xFFEEEEEE),
    onBackground = Color(0xFF212121),
    onSurface = Color(0xFF212121)
)

@Composable
fun X431ProTheme(
    darkTheme: Boolean = true, // Default to workshop dark theme
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography(),
        content = content
    )
}
