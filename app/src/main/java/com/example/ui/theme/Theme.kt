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

private val GarbieLightColorScheme = lightColorScheme(
    primary = GarbiePink,
    onPrimary = Color.White,
    primaryContainer = GarbiePinkSoft,
    onPrimaryContainer = GarbiePinkOnSoft,
    secondary = DumpsterGreen,
    onSecondary = Color.White,
    secondaryContainer = RecycleLimeSoft,
    onSecondaryContainer = RecycleLimeOnSoft,
    tertiary = SparkleGoldDeep,
    onTertiary = Color.White,
    tertiaryContainer = SparkleGoldSoft,
    onTertiaryContainer = SparkleGoldOnSoft,
    background = BlushBackground,
    onBackground = BlushOnBackground,
    surface = BlushSurface,
    onSurface = BlushOnBackground,
    surfaceVariant = BlushSurfaceVariant,
    onSurfaceVariant = BlushOnSurfaceVariant,
    surfaceContainerLowest = BlushSurface,
    surfaceContainerLow = BlushSurfaceLow,
    surfaceContainer = BlushSurfaceContainer,
    surfaceContainerHigh = BlushSurfaceHigh,
    surfaceContainerHighest = BlushSurfaceHighest,
    outline = BlushOutline,
    outlineVariant = BlushOutlineVariant,
    error = CoralAlert,
    errorContainer = CoralSoft
)

private val GarbieDarkColorScheme = darkColorScheme(
    primary = DarkGarbiePink,
    onPrimary = DarkGarbieOnPink,
    primaryContainer = DarkGarbieContainer,
    onPrimaryContainer = DarkGarbieOnContainer,
    secondary = DarkDumpsterGreen,
    onSecondary = DarkDumpsterOnGreen,
    secondaryContainer = DarkDumpsterContainer,
    onSecondaryContainer = DarkDumpsterOnContainer,
    tertiary = DarkGoldTertiary,
    onTertiary = DarkGoldOnTertiary,
    tertiaryContainer = DarkGoldContainer,
    onTertiaryContainer = DarkGoldOnContainer,
    background = BerryBackground,
    onBackground = BerryOnBackground,
    surface = BerrySurface,
    onSurface = BerryOnBackground,
    surfaceVariant = BerrySurfaceVariant,
    onSurfaceVariant = BerryOnSurfaceVariant,
    surfaceContainerLowest = BerryBackground,
    surfaceContainerLow = BerrySurfaceLow,
    surfaceContainer = BerrySurfaceContainer,
    surfaceContainerHigh = BerrySurfaceHigh,
    surfaceContainerHighest = BerrySurfaceHighest,
    outline = BerryOutline,
    outlineVariant = BerryOutlineVariant,
    error = CoralAlert,
    errorContainer = Color(0xFF4F1326)
)

val GarbieShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

@Composable
fun GarbieTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) GarbieDarkColorScheme else GarbieLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = GarbieTypography,
        shapes = GarbieShapes,
        content = content
    )
}
