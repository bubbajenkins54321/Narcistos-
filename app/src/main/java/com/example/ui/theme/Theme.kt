package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val NarcistosDarkColorScheme = darkColorScheme(
    primary = CrimsonAccent,
    onPrimary = ObsidianBg,
    primaryContainer = CrimsonDim,
    onPrimaryContainer = CrimsonGlow,
    secondary = CobaltJudo,
    onSecondary = ObsidianBg,
    secondaryContainer = CobaltSurface,
    onSecondaryContainer = CobaltJudo,
    tertiary = AmberFallacy,
    onTertiary = ObsidianBg,
    tertiaryContainer = AmberSurface,
    onTertiaryContainer = AmberFallacy,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = TextSecondary,
    outline = ObsidianBorder,
    error = CrimsonAccent,
    onError = ObsidianBg
)

@Composable
fun NarcistosTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = NarcistosDarkColorScheme,
        typography = NarcistosTypography,
        content = content
    )
}
