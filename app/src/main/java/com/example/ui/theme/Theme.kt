package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CreatorDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = StudioVoid,
    primaryContainer = NeonCyanDark,
    onPrimaryContainer = TextPrimary,
    secondary = NeonEmerald,
    onSecondary = StudioVoid,
    secondaryContainer = NeonEmeraldDark,
    onSecondaryContainer = TextPrimary,
    tertiary = TrophyGold,
    onTertiary = StudioVoid,
    tertiaryContainer = TrophyGoldDark,
    onTertiaryContainer = StudioVoid,
    background = StudioVoid,
    onBackground = TextPrimary,
    surface = StudioDeep,
    onSurface = TextPrimary,
    surfaceVariant = StudioCard,
    onSurfaceVariant = TextSecondary,
    outline = StudioBorder,
    error = RedDiamond,
    onError = TextPrimary
)

val StudioShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TheBestYouTuberTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CreatorDarkColorScheme,
        typography = Typography,
        shapes = StudioShapes,
        content = content
    )
}
