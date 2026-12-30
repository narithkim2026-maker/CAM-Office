package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Brand & Module Accent Tokens (Huawei PC-Engine WPS Office Inspired)
val BrandNavy = Color(0xFF0F172A)
val BrandSapphire = Color(0xFF1E3A8A)
val WriterBlue = Color(0xFF2563EB)
val WriterBlueLight = Color(0xFFEFF6FF)
val WriterBlueDark = Color(0xFF1E3A8A)

val SheetGreen = Color(0xFF059669)
val SheetGreenLight = Color(0xFFECFDF5)
val SheetGreenDark = Color(0xFF065F46)

val SlidesOrange = Color(0xFFEA580C)
val SlidesOrangeLight = Color(0xFFFFF7ED)
val SlidesOrangeDark = Color(0xFF9A3412)

val PdfRed = Color(0xFFDC2626)
val PdfRedLight = Color(0xFFFEF2F2)
val PdfRedDark = Color(0xFF991B1B)

val AccentGold = Color(0xFFD97706)
val AccentTeal = Color(0xFF0D9488)

// Light Mode Neutral Palette
val LightCanvas = Color(0xFFF1F5F9)
val LightSurface = Color(0xFFFFFFFF)
val LightRibbon = Color(0xFFF8FAFC)
val LightRail = Color(0xFFFFFFFF)
val LightBorder = Color(0xFFE2E8F0)
val LightBorderStrong = Color(0xFFCBD5E1)
val LightTextPrimary = Color(0xFF0F172A)
val LightTextSecondary = Color(0xFF475569)
val LightTextMuted = Color(0xFF64748B)
val LightSurfaceVariant = Color(0xFFEEF2F6)

// Dark Mode Neutral Palette
val DarkCanvas = Color(0xFF0B1220)
val DarkSurface = Color(0xFF131D2E)
val DarkRibbon = Color(0xFF162235)
val DarkRail = Color(0xFF0F172A)
val DarkBorder = Color(0xFF23324A)
val DarkBorderStrong = Color(0xFF334766)
val DarkTextPrimary = Color(0xFFF1F5F9)
val DarkTextSecondary = Color(0xFFCBD5E1)
val DarkTextMuted = Color(0xFF94A3B8)
val DarkSurfaceVariant = Color(0xFF1E293B)

// Document Canvas Paper
val PaperWhite = Color(0xFFFFFFFF)
val PaperInk = Color(0xFF0F172A)
val PaperSubtleLine = Color(0xFFE2E8F0)

fun parseHexColor(hex: String?, fallback: Color): Color {
    if (hex.isNullOrBlank()) return fallback
    return try {
        val cleaned = hex.trim().removePrefix("#")
        val value = cleaned.toLong(16)
        when (cleaned.length) {
            6 -> Color(value or 0xFF000000L)
            8 -> Color(value)
            else -> fallback
        }
    } catch (_: Exception) {
        fallback
    }
}
