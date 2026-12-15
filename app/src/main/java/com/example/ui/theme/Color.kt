package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Default Vision Purple Palette (Section 76 specification)
val ApexBg = Color(0xFF080C14)
val ApexSurface = Color(0xFF111827)
val ApexElevated = Color(0xFF1E293B)
val ApexPrimaryViolet = Color(0xFFA78BFA)
val ApexSecondaryGold = Color(0xFFF5C76B)
val ApexManifestLavender = Color(0xFFC4B5FD)
val ApexSuccess = Color(0xFF22C55E)
val ApexFinanceEmerald = Color(0xFF10B981)
val ApexCareerSky = Color(0xFF38BDF8)
val ApexWarningAmber = Color(0xFFF59E0B)
val ApexErrorRed = Color(0xFFEF4444)
val ApexTextPrimary = Color(0xFFF8FAFC)
val ApexTextSecondary = Color(0xFF94A3B8)

data class ApexPaletteSpec(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val elevated: Color,
    val primary: Color,
    val onPrimary: Color,
    val secondary: Color,
    val onSecondary: Color,
    val tertiary: Color,
    val onBackground: Color,
    val onSurfaceVariant: Color,
    val outline: Color
)

fun parseHexColor(hex: String, fallback: Color = ApexPrimaryViolet): Color {
    return try {
        val clean = hex.trim().removePrefix("#")
        val value = clean.toLong(16)
        if (clean.length == 6) Color(0xFF000000L or value) else Color(value)
    } catch (_: Exception) {
        fallback
    }
}
