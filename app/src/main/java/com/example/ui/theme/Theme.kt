package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val MomoDarkColorScheme = darkColorScheme(
    primary = SakuraPink,
    onPrimary = Color(0xFF2B0018),
    primaryContainer = BerryGlow,
    onPrimaryContainer = RoseGoldSparkle,
    secondary = ElectricViolet,
    onSecondary = Color(0xFF220047),
    secondaryContainer = PlumGlow,
    onSecondaryContainer = ElectricVioletLight,
    tertiary = RoseGoldSparkle,
    onTertiary = Color(0xFF3A0024),
    tertiaryContainer = Color(0xFF4F1D48),
    onTertiaryContainer = Color(0xFFFFDCEE),
    background = StudioDarkBackground,
    onBackground = StudioDarkOnSurface,
    surface = StudioDarkSurface,
    onSurface = StudioDarkOnSurface,
    surfaceVariant = StudioDarkSurfaceMid,
    onSurfaceVariant = StudioDarkOnSurfaceVariant,
    surfaceContainerLowest = StudioDarkBackground,
    surfaceContainerLow = StudioDarkSurfaceLow,
    surfaceContainer = StudioDarkSurfaceMid,
    surfaceContainerHigh = StudioDarkSurfaceHigh,
    surfaceContainerHighest = Color(0xFF402366),
    outline = StudioDarkOutline,
    outlineVariant = StudioDarkOutlineVariant,
    error = CoralError,
    onError = Color(0xFF3D0011),
)

private val MomoLightColorScheme = lightColorScheme(
    primary = SakuraPinkDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFD9EC),
    onPrimaryContainer = Color(0xFF4B0027),
    secondary = RoyalAmethyst,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDD9FF),
    onSecondaryContainer = Color(0xFF2A0052),
    tertiary = Color(0xFFAC3B7B),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFD8EE),
    onTertiaryContainer = Color(0xFF3F0028),
    background = BlushLightBackground,
    onBackground = BlushLightOnSurface,
    surface = BlushLightSurface,
    onSurface = BlushLightOnSurface,
    surfaceVariant = BlushLightSurfaceMid,
    onSurfaceVariant = BlushLightOnSurfaceVariant,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = BlushLightSurfaceLow,
    surfaceContainer = BlushLightSurfaceMid,
    surfaceContainerHigh = BlushLightSurfaceHigh,
    surfaceContainerHighest = Color(0xFFE3C1E4),
    outline = BlushLightOutline,
    outlineVariant = BlushLightOutlineVariant,
    error = Color(0xFFC81E52),
    onError = Color.White,
)

val MomoShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun MomoStudioTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) MomoDarkColorScheme else MomoLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MomoTypography,
        shapes = MomoShapes,
        content = content,
    )
}
