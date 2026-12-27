package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorAlphaOutline = StudioBorder.copy(alpha = 0.6f)

private val MelodyColorScheme = darkColorScheme(
    primary = ElectricCoral,
    onPrimary = ObsidianBg,
    primaryContainer = CoralContainer,
    onPrimaryContainer = ElectricCoralSoft,
    secondary = LuminousTeal,
    onSecondary = ObsidianBg,
    secondaryContainer = TealContainer,
    onSecondaryContainer = LuminousTeal,
    tertiary = WarmAmber,
    onTertiary = ObsidianBg,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = WarmAmber,
    background = ObsidianBg,
    onBackground = InkPrimary,
    surface = StudioSurface,
    onSurface = InkPrimary,
    surfaceVariant = StudioSurfaceElevated,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = StudioSurface,
    surfaceContainer = StudioSurfaceElevated,
    surfaceContainerHigh = StudioSurfaceBright,
    surfaceContainerHighest = StudioBorder,
    outline = StudioBorder,
    outlineVariant = ColorAlphaOutline,
    error = ErrorRose,
    onError = ObsidianBg
)

val MelodyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MelodyKeysTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MelodyColorScheme,
        typography = MelodyTypography,
        shapes = MelodyShapes,
        content = content
    )
}
