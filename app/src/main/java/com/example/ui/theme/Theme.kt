package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MauryaDarkColorScheme = darkColorScheme(
    primary = GoldPrimary,
    onPrimary = ObsidianBlack,
    primaryContainer = ObsidianElevated,
    onPrimaryContainer = GoldBright,
    secondary = GoldMuted,
    onSecondary = ObsidianBlack,
    secondaryContainer = ObsidianCard,
    onSecondaryContainer = IvoryLight,
    tertiary = EmeraldAccent,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = IvoryLight,
    surface = ObsidianSurface,
    onSurface = IvoryLight,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = IvoryMuted,
    outline = ObsidianBorder,
    outlineVariant = ObsidianCard,
    error = CrimsonCheck,
    onError = IvoryLight
)

val MauryaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MauryaChessTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MauryaDarkColorScheme,
        typography = Typography,
        shapes = MauryaShapes,
        content = content
    )
}
