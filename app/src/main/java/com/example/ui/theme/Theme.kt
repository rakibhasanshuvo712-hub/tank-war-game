package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val IronVanguardColorScheme = darkColorScheme(
    primary = TacticalAmber,
    onPrimary = ObsidianBg,
    primaryContainer = TacticalAmberDark,
    onPrimaryContainer = TacticalAmberLight,
    secondary = FlirEmerald,
    onSecondary = ObsidianBg,
    secondaryContainer = FlirEmeraldDark,
    onSecondaryContainer = FlirEmerald,
    tertiary = SteelBlue,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = GunmetalSurface,
    onSurface = TextPrimary,
    surfaceVariant = SteelSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    surfaceContainerHigh = ArmorSurfaceHigh,
    outline = BrushedBorder,
    outlineVariant = Color(0xFF232D38),
    error = AlertCrimson,
    onError = TextPrimary,
    errorContainer = AlertCrimsonDark,
    onErrorContainer = Color(0xFFFFB4B6)
)

private val TacticalShapes = Shapes(
    extraSmall = RoundedCornerShape(3.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(18.dp)
)

@Composable
fun IronVanguardTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = IronVanguardColorScheme,
        typography = AppTypography,
        shapes = TacticalShapes,
        content = content
    )
}
