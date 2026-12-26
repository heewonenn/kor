package com.team5.movieguide.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Burgundy = Color(0xFF810C2D)
private val Rose = Color(0xFFFFB1BF)
private val Ink = Color(0xFF100E10)
private val Ivory = Color(0xFFFFF9F8)

private val LightColors = lightColorScheme(
    primary = Burgundy,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFD9DF),
    onPrimaryContainer = Color(0xFF420016),
    inversePrimary = Rose,
    secondary = Color(0xFF784550),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF9D8E0),
    onSecondaryContainer = Burgundy,
    tertiary = Color(0xFF815300),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE1A6),
    onTertiaryContainer = Color(0xFF442B00),
    background = Ivory,
    onBackground = Ink,
    surface = Ivory,
    onSurface = Ink,
    surfaceVariant = Color(0xFFF0E3E6),
    onSurfaceVariant = Color(0xFF55484C),
    surfaceTint = Burgundy,
    inverseSurface = Color(0xFF342E31),
    inverseOnSurface = Ivory,
    outline = Color(0xFF827377),
    outlineVariant = Color(0xFFD6C4C8),
    surfaceBright = Ivory,
    surfaceDim = Color(0xFFE2D8DA),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFCF3F4),
    surfaceContainer = Color(0xFFF7EFF0),
    surfaceContainerHigh = Color(0xFFF2E9EB),
    surfaceContainerHighest = Color(0xFFECE3E5)
)

private val DarkColors = darkColorScheme(
    primary = Rose,
    onPrimary = Color(0xFF53001A),
    primaryContainer = Burgundy,
    onPrimaryContainer = Color.White,
    inversePrimary = Burgundy,
    secondary = Color(0xFFE8B9C4),
    onSecondary = Color(0xFF45212B),
    secondaryContainer = Burgundy,
    onSecondaryContainer = Color.White,
    tertiary = Color(0xFFFFC861),
    onTertiary = Color(0xFF422A00),
    tertiaryContainer = Color(0xFF5F4000),
    onTertiaryContainer = Color(0xFFFFE1A6),
    background = Ink,
    onBackground = Ivory,
    surface = Ink,
    onSurface = Ivory,
    surfaceVariant = Color(0xFF44383D),
    onSurfaceVariant = Color(0xFFD7C5CA),
    surfaceTint = Rose,
    inverseSurface = Color(0xFFF0E3E6),
    inverseOnSurface = Ink,
    outline = Color(0xFFA38F95),
    outlineVariant = Color(0xFF51454A),
    surfaceBright = Color(0xFF40393C),
    surfaceDim = Ink,
    surfaceContainerLowest = Color(0xFF090809),
    surfaceContainerLow = Color(0xFF191618),
    surfaceContainer = Color(0xFF201C1E),
    surfaceContainerHigh = Color(0xFF2B2629),
    surfaceContainerHighest = Color(0xFF363033)
)

@Composable
fun MovieGuideTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
