package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = MarigoldSecondary,
    onSecondary = Color.White,
    secondaryContainer = MarigoldContainer,
    onSecondaryContainer = OnMarigoldContainer,
    tertiary = CrimsonTertiary,
    onTertiary = Color.White,
    tertiaryContainer = CrimsonContainer,
    onTertiaryContainer = OnCrimsonContainer,
    background = IvoryBackground,
    onBackground = InkDark,
    surface = CardSurfaceLight,
    onSurface = InkDark,
    surfaceVariant = CreamSurfaceVariant,
    onSurfaceVariant = MutedSlate,
    outline = HairlineOutline,
    outlineVariant = HairlineOutline
)

private val DarkColors = darkColorScheme(
    primary = EmeraldLightDark,
    onPrimary = OnEmeraldContainer,
    primaryContainer = EmeraldPrimary,
    onPrimaryContainer = EmeraldContainer,
    secondary = MarigoldLightDark,
    onSecondary = OnMarigoldContainer,
    secondaryContainer = Color(0xFF4B2B05),
    onSecondaryContainer = MarigoldContainer,
    tertiary = Color(0xFFFCA5A5),
    onTertiary = OnCrimsonContainer,
    tertiaryContainer = CrimsonTertiary,
    onTertiaryContainer = CrimsonContainer,
    background = PineBackgroundDark,
    onBackground = IvoryTextDark,
    surface = PineSurfaceDark,
    onSurface = IvoryTextDark,
    surfaceVariant = PineSurfaceVariantDark,
    onSurfaceVariant = Color(0xFFA7B8B0),
    outline = Color(0xFF2D4238),
    outlineVariant = Color(0xFF25372E)
)

private val NagarPathauShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NagarPathauTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colors,
        typography = NagarPathauTypography,
        shapes = NagarPathauShapes,
        content = content
    )
}
