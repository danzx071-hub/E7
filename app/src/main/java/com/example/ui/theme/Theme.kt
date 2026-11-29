package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class AccentTheme(val primary: Color, val secondary: Color, val labelKey: String) {
    ARCANE_BLUE(E7TechBlue, E7MysticPurple, "Arcane Blue"),
    MYSTIC_VIOLET(E7MysticPurple, E7TechBlue, "Mystic Violet"),
    SOVEREIGN_GOLD(E7Gold, E7TechBlue, "Sovereign Gold")
}

val E7Shapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun EpicSevenOptimizerTheme(
    accentTheme: AccentTheme = AccentTheme.ARCANE_BLUE,
    content: @Composable () -> Unit
) {
    val colorScheme = darkColorScheme(
        primary = accentTheme.primary,
        onPrimary = E7BgPrimary,
        primaryContainer = accentTheme.primary.copy(alpha = 0.18f),
        onPrimaryContainer = E7TextPrimary,
        secondary = accentTheme.secondary,
        onSecondary = E7BgPrimary,
        secondaryContainer = accentTheme.secondary.copy(alpha = 0.18f),
        onSecondaryContainer = E7TextPrimary,
        tertiary = E7Gold,
        onTertiary = E7BgPrimary,
        tertiaryContainer = E7Gold.copy(alpha = 0.18f),
        onTertiaryContainer = E7Gold,
        background = E7BgPrimary,
        onBackground = E7TextPrimary,
        surface = E7BgSecondary,
        onSurface = E7TextPrimary,
        surfaceVariant = E7CardSurface,
        onSurfaceVariant = E7TextSecondary,
        surfaceContainerLowest = E7BgPrimary,
        surfaceContainerLow = E7BgSecondary,
        surfaceContainer = E7CardSurface,
        surfaceContainerHigh = E7CardSurfaceElevated,
        surfaceContainerHighest = Color(0xFF313950),
        outline = E7BorderSubtle,
        outlineVariant = E7BorderSubtle.copy(alpha = 0.5f),
        error = E7Red,
        onError = E7BgPrimary,
        errorContainer = E7Red.copy(alpha = 0.18f),
        onErrorContainer = E7Red
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = E7Typography,
        shapes = E7Shapes,
        content = content
    )
}
