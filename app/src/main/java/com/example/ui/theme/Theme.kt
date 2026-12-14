package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class MultiScanColors(
    val isDark: Boolean,
    val bgBase: Color,
    val bgSubtle: Color,
    val bgCard: Color,
    val bgElevated: Color,
    val bgInput: Color,
    val border: Color,
    val borderSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val primary: Color,
    val accent: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val dangerContainer: Color,
    val successContainer: Color,
    val infoBannerBg: Color,
    val navBarBg: Color,
    val plantFg: Color,
    val plantBg: Color,
    val landmarkFg: Color,
    val landmarkBg: Color,
    val productFg: Color,
    val productBg: Color,
    val animalFg: Color,
    val animalBg: Color,
    val foodFg: Color,
    val foodBg: Color
)

private val DarkMultiScanPalette = MultiScanColors(
    isDark = true,
    bgBase = DarkBgBase,
    bgSubtle = DarkBgSubtle,
    bgCard = DarkBgCard,
    bgElevated = DarkBgElevated,
    bgInput = DarkBgInput,
    border = DarkBorder,
    borderSubtle = DarkBorderSubtle,
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    textTertiary = DarkTextTertiary,
    primary = DarkPrimary,
    accent = DarkAccent,
    success = DarkSuccess,
    warning = DarkWarning,
    danger = DarkDanger,
    dangerContainer = Color(0xFF2B1822),
    successContainer = Color(0xFF122C24),
    infoBannerBg = Color(0xFF19223B),
    navBarBg = DarkBgSubtle,
    plantFg = PlantDarkFg,
    plantBg = PlantDarkBg,
    landmarkFg = LandmarkDarkFg,
    landmarkBg = LandmarkDarkBg,
    productFg = ProductDarkFg,
    productBg = ProductDarkBg,
    animalFg = AnimalDarkFg,
    animalBg = AnimalDarkBg,
    foodFg = FoodDarkFg,
    foodBg = FoodDarkBg
)

private val LightMultiScanPalette = MultiScanColors(
    isDark = false,
    bgBase = LightBgBase,
    bgSubtle = LightBgSubtle,
    bgCard = LightBgCard,
    bgElevated = LightBgElevated,
    bgInput = LightBgInput,
    border = LightBorder,
    borderSubtle = LightBorderSubtle,
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    textTertiary = LightTextTertiary,
    primary = LightPrimary,
    accent = LightAccent,
    success = LightSuccess,
    warning = LightWarning,
    danger = LightDanger,
    dangerContainer = Color(0xFFFEF2F2),
    successContainer = Color(0xFFECFDF5),
    infoBannerBg = Color(0xFFF3F0FF),
    navBarBg = LightBgCard,
    plantFg = PlantLightFg,
    plantBg = PlantLightBg,
    landmarkFg = LandmarkLightFg,
    landmarkBg = LandmarkLightBg,
    productFg = ProductLightFg,
    productBg = ProductLightBg,
    animalFg = AnimalLightFg,
    animalBg = AnimalLightBg,
    foodFg = FoodLightFg,
    foodBg = FoodLightBg
)

val LocalMultiScanColors = staticCompositionLocalOf { DarkMultiScanPalette }

private val DarkMaterialColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = Color.White,
    secondary = DarkAccent,
    onSecondary = Color.White,
    background = DarkBgBase,
    onBackground = DarkTextPrimary,
    surface = DarkBgCard,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkBgElevated,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    error = DarkDanger,
    onError = Color.White
)

private val LightMaterialColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    secondary = LightAccent,
    onSecondary = Color.White,
    background = LightBgBase,
    onBackground = LightTextPrimary,
    surface = LightBgCard,
    onSurface = LightTextPrimary,
    surfaceVariant = LightBgSubtle,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    error = LightDanger,
    onError = Color.White
)

val MultiScanShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

object MultiScanTheme {
    val colors: MultiScanColors
        @Composable get() = LocalMultiScanColors.current
}

@Composable
fun MultiScanTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val figmaColors = if (darkTheme) DarkMultiScanPalette else LightMultiScanPalette
    val colorScheme = if (darkTheme) DarkMaterialColorScheme else LightMaterialColorScheme

    CompositionLocalProvider(LocalMultiScanColors provides figmaColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MultiScanTypography,
            shapes = MultiScanShapes,
            content = content
        )
    }
}
