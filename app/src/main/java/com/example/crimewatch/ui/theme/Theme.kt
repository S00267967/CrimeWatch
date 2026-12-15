package com.example.crimewatch.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color


private val LightColorScheme = lightColorScheme(
    primary = SafetyRed,
    onPrimary = White,
    secondary = Slate,
    onSecondary = White,
    secondaryContainer = MistDark,
    onSecondaryContainer = Navy,
    tertiary = SafetyRed,
    onTertiary = White,
    background = Mist,
    onBackground = Navy,
    surface = White,
    onSurface = Navy,
    surfaceVariant = MistDark,
    onSurfaceVariant = GreyDark,
    outline = OutlineLight,
    // Container tones used by dialogs, menus and chips
    surfaceContainerLowest = White,
    surfaceContainerLow = Color(0xFFF9FAFB),
    surfaceContainer = Color(0xFFF1F3F5),
    surfaceContainerHigh = Color(0xFFECEFF2),
    surfaceContainerHighest = Color(0xFFE5E8EC)
)

private val DarkColorScheme = darkColorScheme(
    primary = SafetyRed,
    onPrimary = White,
    secondary = Grey,
    onSecondary = Navy,
    secondaryContainer = SlateLight,
    onSecondaryContainer = White,
    tertiary = RedOnDark,
    onTertiary = Navy,
    background = Navy,
    onBackground = White,
    surface = Slate,
    onSurface = White,
    surfaceVariant = SlateLight,
    onSurfaceVariant = Grey,
    outline = OutlineDark,
    surfaceContainerLowest = Color(0xFF10161E),
    surfaceContainerLow = Color(0xFF1B2430),
    surfaceContainer = Slate,
    surfaceContainerHigh = Color(0xFF2A3646),
    surfaceContainerHighest = Color(0xFF334052)
)

@Composable
fun CrimeWatchTheme(
    // Follows the device's light/dark setting
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // Dynamic (wallpaper) colour is deliberately not used,
    // so the CrimeWatch palette looks the same on every device
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
