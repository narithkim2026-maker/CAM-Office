package com.example.ui.theme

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
import androidx.compose.foundation.shape.RoundedCornerShape

@Immutable
data class OfficeChromeColors(
    val canvas: Color,
    val ribbon: Color,
    val rail: Color,
    val border: Color,
    val borderStrong: Color,
    val textMuted: Color,
    val tabBar: Color,
    val isDark: Boolean
)

val LocalOfficeChromeColors = staticCompositionLocalOf {
    OfficeChromeColors(
        canvas = LightCanvas,
        ribbon = LightRibbon,
        rail = LightRail,
        border = LightBorder,
        borderStrong = LightBorderStrong,
        textMuted = LightTextMuted,
        tabBar = Color(0xFFE7EDF5),
        isDark = false
    )
}

private val LightColorScheme = lightColorScheme(
    primary = WriterBlue,
    onPrimary = Color.White,
    primaryContainer = WriterBlueLight,
    onPrimaryContainer = BrandSapphire,
    secondary = SheetGreen,
    onSecondary = Color.White,
    secondaryContainer = SheetGreenLight,
    onSecondaryContainer = SheetGreenDark,
    tertiary = SlidesOrange,
    onTertiary = Color.White,
    tertiaryContainer = SlidesOrangeLight,
    onTertiaryContainer = SlidesOrangeDark,
    error = PdfRed,
    onError = Color.White,
    errorContainer = PdfRedLight,
    onErrorContainer = PdfRedDark,
    background = LightCanvas,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    outlineVariant = LightBorderStrong
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = Color(0xFF0B1220),
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFF34D399),
    onSecondary = Color(0xFF062C22),
    secondaryContainer = Color(0xFF064E3B),
    onSecondaryContainer = Color(0xFFD1FAE5),
    tertiary = Color(0xFFFB923C),
    onTertiary = Color(0xFF431407),
    tertiaryContainer = Color(0xFF7C2D12),
    onTertiaryContainer = Color(0xFFFFEDD5),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2),
    background = DarkCanvas,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    outlineVariant = DarkBorderStrong
)

private val CamOfficeShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun CamOfficeTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val chrome = if (darkTheme) {
        OfficeChromeColors(
            canvas = DarkCanvas,
            ribbon = DarkRibbon,
            rail = DarkRail,
            border = DarkBorder,
            borderStrong = DarkBorderStrong,
            textMuted = DarkTextMuted,
            tabBar = Color(0xFF0D1524),
            isDark = true
        )
    } else {
        OfficeChromeColors(
            canvas = LightCanvas,
            ribbon = LightRibbon,
            rail = LightRail,
            border = LightBorder,
            borderStrong = LightBorderStrong,
            textMuted = LightTextMuted,
            tabBar = Color(0xFFE7EDF5),
            isDark = false
        )
    }

    CompositionLocalProvider(LocalOfficeChromeColors provides chrome) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CamOfficeTypography,
            shapes = CamOfficeShapes,
            content = content
        )
    }
}
