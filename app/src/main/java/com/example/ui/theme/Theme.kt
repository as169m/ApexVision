package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.core.model.AppThemeId

data class ApexExtendedColors(
    val gold: Color = ApexSecondaryGold,
    val manifestAccent: Color = ApexManifestLavender,
    val success: Color = ApexSuccess,
    val finance: Color = ApexFinanceEmerald,
    val career: Color = ApexCareerSky,
    val warning: Color = ApexWarningAmber,
    val elevatedSurface: Color = ApexElevated,
    val isDark: Boolean = true
)

val LocalApexColors = staticCompositionLocalOf { ApexExtendedColors() }

fun paletteForTheme(themeId: AppThemeId, customAccentHex: String = "#A78BFA"): ApexPaletteSpec {
    return when (themeId) {
        AppThemeId.VISION_PURPLE -> ApexPaletteSpec(
            true, ApexBg, ApexSurface, ApexElevated,
            ApexPrimaryViolet, Color(0xFF140D26),
            ApexSecondaryGold, Color(0xFF211600),
            ApexManifestLavender, ApexTextPrimary, ApexTextSecondary, Color(0xFF334155)
        )
        AppThemeId.ROYAL_GOLD -> ApexPaletteSpec(
            true, Color(0xFF0A0907), Color(0xFF16130E), Color(0xFF241E15),
            Color(0xFFF5C76B), Color(0xFF221800),
            Color(0xFFE0A94D), Color(0xFF1E1400),
            Color(0xFFFDE68A), Color(0xFFFAF6EE), Color(0xFFB5A992), Color(0xFF3D3324)
        )
        AppThemeId.MIDNIGHT_AMOLED -> ApexPaletteSpec(
            true, Color(0xFF000000), Color(0xFF0A0D14), Color(0xFF141B29),
            Color(0xFFA78BFA), Color(0xFF110A21),
            Color(0xFF38BDF8), Color(0xFF021926),
            Color(0xFFF5C76B), Color(0xFFF8FAFC), Color(0xFF94A3B8), Color(0xFF263042)
        )
        AppThemeId.COSMIC_DREAMS -> ApexPaletteSpec(
            true, Color(0xFF090617), Color(0xFF140F2D), Color(0xFF221A47),
            Color(0xFFC084FC), Color(0xFF1A062E),
            Color(0xFFF472B6), Color(0xFF2B0719),
            Color(0xFF818CF8), Color(0xFFF5F3FF), Color(0xFFA5B4FC), Color(0xFF372C69)
        )
        AppThemeId.EMERALD_GROWTH -> ApexPaletteSpec(
            true, Color(0xFF06110E), Color(0xFF0D1F1A), Color(0xFF16322A),
            Color(0xFF10B981), Color(0xFF021C14),
            Color(0xFFF5C76B), Color(0xFF211700),
            Color(0xFF34D399), Color(0xFFECFDF5), Color(0xFF86B5A5), Color(0xFF234D41)
        )
        AppThemeId.OCEAN_CALM -> ApexPaletteSpec(
            true, Color(0xFF061019), Color(0xFF0E1D2B), Color(0xFF172E42),
            Color(0xFF38BDF8), Color(0xFF021A29),
            Color(0xFF2DD4BF), Color(0xFF02201D),
            Color(0xFF93C5FD), Color(0xFFF0F9FF), Color(0xFF90B3CC), Color(0xFF264561)
        )
        AppThemeId.SUNRISE -> ApexPaletteSpec(
            false, Color(0xFFFFFAF4), Color(0xFFFFF3E4), Color(0xFFFCE7D2),
            Color(0xFFD97706), Color(0xFFFFFFFF),
            Color(0xFF9333EA), Color(0xFFFFFFFF),
            Color(0xFFE11D48), Color(0xFF1F1610), Color(0xFF6B5546), Color(0xFFE2C9B3)
        )
        AppThemeId.SUNSET_MOTIVATION -> ApexPaletteSpec(
            true, Color(0xFF140A0E), Color(0xFF221118), Color(0xFF331A24),
            Color(0xFFFB923C), Color(0xFF2B1000),
            Color(0xFFF472B6), Color(0xFF2B0719),
            Color(0xFFFDE047), Color(0xFFFFF7ED), Color(0xFFC9A4B1), Color(0xFF4F2A38)
        )
        AppThemeId.MINIMAL_WHITE -> ApexPaletteSpec(
            false, Color(0xFFF8FAFC), Color(0xFFFFFFFF), Color(0xFFF1F5F9),
            Color(0xFF5B46D6), Color(0xFFFFFFFF),
            Color(0xFFB45309), Color(0xFFFFFFFF),
            Color(0xFF0F766E), Color(0xFF0F172A), Color(0xFF475569), Color(0xFFCBD5E1)
        )
        AppThemeId.FOREST_FOCUS -> ApexPaletteSpec(
            true, Color(0xFF08100B), Color(0xFF111E16), Color(0xFF1C3023),
            Color(0xFF4ADE80), Color(0xFF04200E),
            Color(0xFFFACC15), Color(0xFF211A00),
            Color(0xFFA3E635), Color(0xFFF0FDF4), Color(0xFF94B59E), Color(0xFF2A4734)
        )
        AppThemeId.ROSE_QUARTZ -> ApexPaletteSpec(
            false, Color(0xFFFFF5F7), Color(0xFFFFFFFF), Color(0xFFFCE7EE),
            Color(0xFFBE185D), Color(0xFFFFFFFF),
            Color(0xFF7C3AED), Color(0xFFFFFFFF),
            Color(0xFFD97706), Color(0xFF27101A), Color(0xFF6E4B5B), Color(0xFFEBC3D2)
        )
        AppThemeId.DEEP_NAVY -> ApexPaletteSpec(
            true, Color(0xFF050B18), Color(0xFF0E1A30), Color(0xFF182A4A),
            Color(0xFF60A5FA), Color(0xFF041730),
            Color(0xFFF5C76B), Color(0xFF211600),
            Color(0xFFA78BFA), Color(0xFFF1F5F9), Color(0xFF94A9C9), Color(0xFF28426E)
        )
        AppThemeId.VINTAGE_JOURNAL -> ApexPaletteSpec(
            false, Color(0xFFF7F2E7), Color(0xFFFFFBF2), Color(0xFFEDE4D1),
            Color(0xFF7C4A2D), Color(0xFFFFFFFF),
            Color(0xFF3F6212), Color(0xFFFFFFFF),
            Color(0xFFB45309), Color(0xFF241B14), Color(0xFF68594A), Color(0xFFD6C8B0)
        )
        AppThemeId.MATERIAL_YOU -> ApexPaletteSpec(
            true, ApexBg, ApexSurface, ApexElevated,
            ApexPrimaryViolet, Color(0xFF140D26),
            ApexSecondaryGold, Color(0xFF211600),
            ApexManifestLavender, ApexTextPrimary, ApexTextSecondary, Color(0xFF334155)
        )
        AppThemeId.CUSTOM -> {
            val customPrimary = parseHexColor(customAccentHex, ApexPrimaryViolet)
            ApexPaletteSpec(
                true, ApexBg, ApexSurface, ApexElevated,
                customPrimary, Color(0xFF0B0E17),
                ApexSecondaryGold, Color(0xFF211600),
                customPrimary.copy(alpha = 0.85f), ApexTextPrimary, ApexTextSecondary, Color(0xFF334155)
            )
        }
    }
}

val ApexShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun ApexVisionTheme(
    themeId: AppThemeId = AppThemeId.VISION_PURPLE,
    customAccentHex: String = "#A78BFA",
    highContrast: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val spec = paletteForTheme(themeId, customAccentHex)

    val colorScheme: ColorScheme = if (themeId == AppThemeId.MATERIAL_YOU && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        dynamicDarkColorScheme(context)
    } else if (spec.isDark) {
        darkColorScheme(
            primary = spec.primary,
            onPrimary = spec.onPrimary,
            primaryContainer = spec.primary.copy(alpha = 0.18f),
            onPrimaryContainer = spec.primary,
            secondary = spec.secondary,
            onSecondary = spec.onSecondary,
            secondaryContainer = spec.secondary.copy(alpha = 0.16f),
            onSecondaryContainer = spec.secondary,
            tertiary = spec.tertiary,
            background = if (highContrast) Color.Black else spec.background,
            onBackground = spec.onBackground,
            surface = if (highContrast) Color(0xFF0A0A0A) else spec.surface,
            onSurface = spec.onBackground,
            surfaceVariant = spec.elevated,
            onSurfaceVariant = if (highContrast) Color(0xFFE2E8F0) else spec.onSurfaceVariant,
            outline = if (highContrast) Color(0xFF94A3B8) else spec.outline,
            error = ApexErrorRed,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = spec.primary,
            onPrimary = spec.onPrimary,
            primaryContainer = spec.primary.copy(alpha = 0.12f),
            onPrimaryContainer = spec.primary,
            secondary = spec.secondary,
            onSecondary = spec.onSecondary,
            secondaryContainer = spec.secondary.copy(alpha = 0.12f),
            onSecondaryContainer = spec.secondary,
            tertiary = spec.tertiary,
            background = spec.background,
            onBackground = spec.onBackground,
            surface = spec.surface,
            onSurface = spec.onBackground,
            surfaceVariant = spec.elevated,
            onSurfaceVariant = spec.onSurfaceVariant,
            outline = spec.outline,
            error = ApexErrorRed,
            onError = Color.White
        )
    }

    val extended = ApexExtendedColors(
        gold = spec.secondary,
        manifestAccent = spec.tertiary,
        elevatedSurface = spec.elevated,
        isDark = spec.isDark
    )

    CompositionLocalProvider(LocalApexColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ApexTypography,
            shapes = ApexShapes,
            content = content
        )
    }
}

@Composable
fun MyApplicationTheme(content: @Composable () -> Unit) {
    ApexVisionTheme(content = content)
}
