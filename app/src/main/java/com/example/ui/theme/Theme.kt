package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = FrostPrimaryDark,
    secondary = FrostSecondaryDark,
    tertiary = FrostTertiaryDark,
    background = FrostBackgroundDark,
    surface = FrostSurfaceDark,
    onPrimary = FrostBackgroundDark,
    onSecondary = OnFrostDark,
    onTertiary = OnFrostDark,
    onBackground = OnFrostDark,
    onSurface = OnFrostDark
)

private val LightColorScheme = lightColorScheme(
    primary = FrostPrimaryLight,
    secondary = FrostSecondaryLight,
    tertiary = FrostTertiaryLight,
    background = FrostBackgroundLight,
    surface = FrostSurfaceLight,
    onPrimary = FrostSurfaceLight,
    onSecondary = OnFrostLight,
    onTertiary = OnFrostLight,
    onBackground = OnFrostLight,
    onSurface = OnFrostLight
)

@Composable
fun FrostChatTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
