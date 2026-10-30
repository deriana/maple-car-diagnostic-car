package com.x431pro3s.core.designsystem

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Maple Color Palette (Warm Golden Amber, Rich Burgundy, Cat-Eye Emerald, Espresso Dark Surface)
val MapleGold = Color(0xFFE5A93C)           // Blonde / Maple Gold (Primary)
val MapleGoldDark = Color(0xFFB87B1A)       // Deep Gold / Honey Container
val MapleGoldLight = Color(0xFFFFD580)      // Soft Golden Highlight

val MapleBurgundy = Color(0xFF8C3244)       // Plaid Burgundy / Bordeaux Wine (Secondary)
val MapleBurgundyDark = Color(0xFF5A1A26)   // Dark Wine Container

val MapleGreen = Color(0xFF2A9D6A)          // Cat-eye Emerald Green (Accent / Connected)
val MapleGreenLight = Color(0xFF48C78E)

val MapleCream = Color(0xFFFFF8EE)          // Cream White On-Surface
val MapleCreamMuted = Color(0xFFE2D4C3)

// Warm Dark Mode Surfaces (Espresso Slate)
val MapleDarkBackground = Color(0xFF161210) // Deep warm cocoa dark
val MapleDarkSurface = Color(0xFF221B18)    // Warm chocolate surface
val MapleDarkCard = Color(0xFF2E2420)       // Warm card container
val MapleDarkCardHighlight = Color(0xFF3D302B)

// Automotive Diagnostic States
val DiagnosticGreen = MapleGreen
val DiagnosticOrange = MapleGold
val DiagnosticRed = Color(0xFFE04848)
val DiagnosticBlue = Color(0xFF4A90E2)

private val MapleDarkColorScheme = darkColorScheme(
    primary = MapleGold,
    onPrimary = Color(0xFF221603),
    primaryContainer = MapleGoldDark,
    onPrimaryContainer = MapleCream,
    secondary = MapleBurgundy,
    onSecondary = Color.White,
    secondaryContainer = MapleBurgundyDark,
    onSecondaryContainer = MapleCream,
    tertiary = MapleGreen,
    onTertiary = Color.White,
    background = MapleDarkBackground,
    surface = MapleDarkSurface,
    surfaceVariant = MapleDarkCard,
    onBackground = MapleCream,
    onSurface = MapleCream,
    onSurfaceVariant = MapleCreamMuted
)

private val MapleLightColorScheme = lightColorScheme(
    primary = MapleGoldDark,
    onPrimary = Color.White,
    primaryContainer = MapleGoldLight,
    secondary = MapleBurgundy,
    onSecondary = Color.White,
    tertiary = MapleGreen,
    background = Color(0xFFFAF7F2),
    surface = Color.White,
    surfaceVariant = Color(0xFFF3ECE2),
    onBackground = Color(0xFF251F1A),
    onSurface = Color(0xFF251F1A)
)

@Composable
fun X431ProTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) MapleDarkColorScheme else MapleLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography(),
        content = content
    )
}
