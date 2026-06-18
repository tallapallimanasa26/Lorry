package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkBentoColorScheme = darkColorScheme(
    primary = BentoAccentBlue,
    onPrimary = Color.White,
    primaryContainer = BentoLightBlue,
    onPrimaryContainer = BentoDarkBlueText,
    secondary = BentoSecondaryGray,
    onSecondary = BentoNeutralDark,
    background = Color(0xFF0F172A), // Dark mode background slate
    onBackground = Color.White,
    surface = Color(0xFF1E293B),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF334155),
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF475569)
)

private val LightBentoColorScheme = lightColorScheme(
    primary = BentoAccentBlue,
    onPrimary = Color.White,
    primaryContainer = BentoLightBlue,
    onPrimaryContainer = BentoDarkBlueText,
    secondary = BentoSecondaryGray,
    onSecondary = BentoNeutralDark,
    background = BentoBackground,
    onBackground = BentoNeutralDark,
    surface = Color.White,
    onSurface = BentoNeutralDark,
    surfaceVariant = BentoSecondaryGray,
    onSurfaceVariant = BentoSubtextGray,
    outline = BentoBorderGray
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Set to false to enforce our beautiful Bento palette
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) {
        DarkBentoColorScheme
    } else {
        LightBentoColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
