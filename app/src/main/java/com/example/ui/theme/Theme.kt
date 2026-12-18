package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val FunFlineDarkScheme = darkColorScheme(
    primary = BrandViolet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF28225A),
    onPrimaryContainer = BrandVioletSoft,
    secondary = BrandPink,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF4A1836),
    onSecondaryContainer = Color(0xFFFFB5DB),
    tertiary = BrandCyan,
    onTertiary = Color(0xFF04262E),
    background = ArcadeBg,
    onBackground = TextPrimary,
    surface = ArcadeSurface,
    onSurface = TextPrimary,
    surfaceVariant = ArcadeSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = ArcadeBorder,
    error = BrandCrimson,
    onError = Color.White
)

private val FunFlineShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FunFlineTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = FunFlineDarkScheme,
        typography = AppTypography,
        shapes = FunFlineShapes,
        content = content
    )
}
