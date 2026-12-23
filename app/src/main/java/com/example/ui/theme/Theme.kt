package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val PakTokDarkColorScheme = darkColorScheme(
    primary = EmeraldPulse,
    onPrimary = ObsidianBlack,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldPulse,
    secondary = RoseElectric,
    onSecondary = InkPrimary,
    secondaryContainer = RoseContainer,
    onSecondaryContainer = RoseElectric,
    tertiary = GoldAccent,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = InkPrimary,
    surface = DeepNight,
    onSurface = InkPrimary,
    surfaceVariant = SlateSurface,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = DeepNight,
    surfaceContainer = SlateSurface,
    surfaceContainerHigh = SlateSurfaceHigh,
    surfaceContainerHighest = SubtleBorder,
    outline = SubtleBorder,
    outlineVariant = ColorTokens.OutlineHairline
)

private object ColorTokens {
    val OutlineHairline = androidx.compose.ui.graphics.Color(0xFF23283A)
}

val PakTokShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun PakTokTheme(
    content: @Composable () -> Unit
) {
    // PakTok is intentionally a dedicated obsidian dark video experience
    MaterialTheme(
        colorScheme = PakTokDarkColorScheme,
        typography = Typography,
        shapes = PakTokShapes,
        content = content
    )
}
