package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ChromaDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = VoidBlack,
    primaryContainer = NebulaElevated,
    onPrimaryContainer = ElectricCyan,
    secondary = HyperMagenta,
    onSecondary = VoidBlack,
    secondaryContainer = NebulaCard,
    onSecondaryContainer = HyperMagenta,
    tertiary = AcidLime,
    onTertiary = VoidBlack,
    background = VoidBlack,
    onBackground = MistText,
    surface = ObsidianSurface,
    onSurface = MistText,
    surfaceVariant = NebulaCard,
    onSurfaceVariant = SubtleText,
    outline = NebulaOutline,
    outlineVariant = NebulaElevated,
    error = ErrorRose,
    onError = VoidBlack
)

private val ChromaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun ChromaPulseTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ChromaDarkColorScheme,
        typography = ChromaTypography,
        shapes = ChromaShapes,
        content = content
    )
}
