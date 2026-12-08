package com.example.strikezone.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val StrikeZoneColorScheme = darkColorScheme(
    primary = StrikeZonePalette.PrimaryGold,
    onPrimary = StrikeZonePalette.DarkOnGold,
    secondary = StrikeZonePalette.CyberCyan,
    onSecondary = StrikeZonePalette.DarkOnGold,
    tertiary = StrikeZonePalette.MythicMagenta,
    background = StrikeZonePalette.Background,
    onBackground = StrikeZonePalette.TextPrimary,
    surface = StrikeZonePalette.SurfaceDark,
    onSurface = StrikeZonePalette.TextPrimary,
    surfaceVariant = StrikeZonePalette.SurfaceCard,
    onSurfaceVariant = StrikeZonePalette.TextMuted,
    error = StrikeZonePalette.AlertRed,
    outline = StrikeZonePalette.BorderSubtle
)

private val StrikeZoneShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp)
)

@Composable
fun StrikeZoneTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = StrikeZoneColorScheme,
        typography = StrikeZoneTypography,
        shapes = StrikeZoneShapes,
        content = content
    )
}
