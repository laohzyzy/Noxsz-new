package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val NoxszDarkColorScheme = darkColorScheme(
    primary = NoxszCyan,
    onPrimary = NoxszObsidian,
    primaryContainer = NoxszCyanContainerDark,
    onPrimaryContainer = NoxszCyan,
    secondary = NoxszViolet,
    onSecondary = Color.White,
    secondaryContainer = NoxszVioletContainerDark,
    onSecondaryContainer = Color(0xFFDCD0FF),
    tertiary = NoxszEmerald,
    onTertiary = NoxszObsidian,
    background = NoxszObsidian,
    onBackground = NoxszTextPrimaryDark,
    surface = NoxszSurfaceDark,
    onSurface = NoxszTextPrimaryDark,
    surfaceVariant = NoxszSurfaceElevatedDark,
    onSurfaceVariant = NoxszTextSecondaryDark,
    surfaceContainerLow = NoxszSurfaceDark,
    surfaceContainer = NoxszSurfaceElevatedDark,
    surfaceContainerHigh = NoxszSurfaceHighDark,
    outline = NoxszOutlineDark,
    error = NoxszCoralError,
    onError = Color.White,
    errorContainer = NoxszCoralContainerDark,
    onErrorContainer = Color(0xFFFFD9DF)
)

private val NoxszLightColorScheme = lightColorScheme(
    primary = NoxszCyanDeep,
    onPrimary = Color.White,
    primaryContainer = NoxszCyanContainerLight,
    onPrimaryContainer = Color(0xFF003642),
    secondary = NoxszVioletDeep,
    onSecondary = Color.White,
    secondaryContainer = NoxszVioletContainerLight,
    onSecondaryContainer = Color(0xFF2E1065),
    tertiary = NoxszEmerald,
    onTertiary = Color.White,
    background = NoxszSnow,
    onBackground = NoxszTextPrimaryLight,
    surface = NoxszSurfaceLight,
    onSurface = NoxszTextPrimaryLight,
    surfaceVariant = NoxszSurfaceElevatedLight,
    onSurfaceVariant = NoxszTextSecondaryLight,
    surfaceContainerLow = NoxszSurfaceLight,
    surfaceContainer = NoxszSurfaceElevatedLight,
    surfaceContainerHigh = NoxszSurfaceHighLight,
    outline = NoxszOutlineLight,
    error = NoxszCoralError,
    onError = Color.White
)

private val NoxszShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NoxszTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) NoxszDarkColorScheme else NoxszLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = NoxszTypography,
        shapes = NoxszShapes,
        content = content
    )
}
