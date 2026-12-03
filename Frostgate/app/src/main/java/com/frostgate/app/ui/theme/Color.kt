package com.frostgate.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Brand palette (used when dynamic color is off). Cool ice-blue, low chroma surfaces.
val LightColors = lightColorScheme(
    primary = Color(0xFF00629E), onPrimary = Color.White,
    primaryContainer = Color(0xFFCFE5FF), onPrimaryContainer = Color(0xFF001D34),
    secondary = Color(0xFF526070), secondaryContainer = Color(0xFFD5E4F7), onSecondaryContainer = Color(0xFF0E1D2A),
    background = Color(0xFFF7F9FC), onBackground = Color(0xFF181C20),
    surface = Color(0xFFF7F9FC), onSurface = Color(0xFF181C20),
    surfaceVariant = Color(0xFFDEE3EB), onSurfaceVariant = Color(0xFF42474E),
    surfaceContainerLow = Color(0xFFF1F4F9), surfaceContainer = Color(0xFFEBEEF3),
    surfaceContainerHigh = Color(0xFFE6EAF0), surfaceContainerHighest = Color(0xFFE0E3E8),
    outline = Color(0xFF72777F), outlineVariant = Color(0xFFC2C7CF),
    error = Color(0xFFBA1A1A), errorContainer = Color(0xFFFFDAD6)
)

val DarkColors = darkColorScheme(
    primary = Color(0xFF9DCAFF), onPrimary = Color(0xFF003258),
    primaryContainer = Color(0xFF00497D), onPrimaryContainer = Color(0xFFD1E4FF),
    secondary = Color(0xFFB9C8DA), secondaryContainer = Color(0xFF3A4857), onSecondaryContainer = Color(0xFFD5E4F7),
    background = Color(0xFF0F1418), onBackground = Color(0xFFDFE3E8),
    surface = Color(0xFF0F1418), onSurface = Color(0xFFDFE3E8),
    surfaceVariant = Color(0xFF42474E), onSurfaceVariant = Color(0xFFC2C7CF),
    surfaceContainerLow = Color(0xFF181C20), surfaceContainer = Color(0xFF1C2024),
    surfaceContainerHigh = Color(0xFF262A2F), surfaceContainerHighest = Color(0xFF31353A),
    outline = Color(0xFF8C9199), outlineVariant = Color(0xFF42474E),
    error = Color(0xFFFFB4AB), errorContainer = Color(0xFF93000A)
)
