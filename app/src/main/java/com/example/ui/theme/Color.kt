package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.data.local.ThemePreset

// Primary brand palette (Deep Ocean Teal + Fresh Mint)
val DeepTeal = Color(0xFF0F3D3E)
val TealAccent = Color(0xFF136F63)
val MintLuminous = Color(0xFF2DD4BF)
val MintSoft = Color(0xFFCCFBF1)

// Light surfaces
val LightBackground = Color(0xFFF3F7F6)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE7F0EE)
val LightTextPrimary = Color(0xFF0F172A)
val LightTextSecondary = Color(0xFF4B5C66)
val LightBorder = Color(0xFFDDE8E5)

// Dark surfaces
val DarkBackground = Color(0xFF0A1214)
val DarkSurface = Color(0xFF132024)
val DarkSurfaceVariant = Color(0xFF1C2E33)
val DarkTextPrimary = Color(0xFFF1F5F9)
val DarkTextSecondary = Color(0xFF94A8B3)
val DarkBorder = Color(0xFF243A40)

// Semantic flow colors (kept universally clear across all presets)
val InflowLight = Color(0xFF059669)
val InflowContainerLight = Color(0xFFD1FAE5)
val InflowDark = Color(0xFF34D399)
val InflowContainerDark = Color(0xFF064E3B)

val OutflowLight = Color(0xFFE5484D)
val OutflowContainerLight = Color(0xFFFFE4E6)
val OutflowDark = Color(0xFFFB7185)
val OutflowContainerDark = Color(0xFF4C1D24)

val WarningLight = Color(0xFFD97706)
val WarningContainerLight = Color(0xFFFEF3C7)
val WarningDark = Color(0xFFFBBF24)
val WarningContainerDark = Color(0xFF451A03)

@Immutable
data class FlowColors(
    val inflow: Color,
    val inflowContainer: Color,
    val onInflowContainer: Color,
    val outflow: Color,
    val outflowContainer: Color,
    val onOutflowContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val heroGradientStart: Color,
    val heroGradientEnd: Color,
    val cardBorder: Color,
    val subtleText: Color
)

@Immutable
data class ThemePresetPalette(
    val lightColorScheme: ColorScheme,
    val darkColorScheme: ColorScheme,
    val lightFlowColors: FlowColors,
    val darkFlowColors: FlowColors
)

val LightFlowColors = FlowColors(
    inflow = InflowLight,
    inflowContainer = InflowContainerLight,
    onInflowContainer = Color(0xFF065F46),
    outflow = OutflowLight,
    outflowContainer = OutflowContainerLight,
    onOutflowContainer = Color(0xFF9F1239),
    warning = WarningLight,
    warningContainer = WarningContainerLight,
    heroGradientStart = Color(0xFF0E3B3D),
    heroGradientEnd = Color(0xFF155E63),
    cardBorder = LightBorder,
    subtleText = LightTextSecondary
)

val DarkFlowColors = FlowColors(
    inflow = InflowDark,
    inflowContainer = InflowContainerDark,
    onInflowContainer = Color(0xFFA7F3D0),
    outflow = OutflowDark,
    outflowContainer = OutflowContainerDark,
    onOutflowContainer = Color(0xFFFECDD3),
    warning = WarningDark,
    warningContainer = WarningContainerDark,
    heroGradientStart = Color(0xFF103235),
    heroGradientEnd = Color(0xFF194F54),
    cardBorder = DarkBorder,
    subtleText = DarkTextSecondary
)

private val OceanTealPalette = ThemePresetPalette(
    lightColorScheme = lightColorScheme(
        primary = DeepTeal,
        onPrimary = Color.White,
        primaryContainer = MintSoft,
        onPrimaryContainer = DeepTeal,
        secondary = TealAccent,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFD5EFEA),
        onSecondaryContainer = Color(0xFF0A3A35),
        tertiary = InflowLight,
        onTertiary = Color.White,
        background = LightBackground,
        onBackground = LightTextPrimary,
        surface = LightSurface,
        onSurface = LightTextPrimary,
        surfaceVariant = LightSurfaceVariant,
        onSurfaceVariant = LightTextSecondary,
        outline = LightBorder,
        outlineVariant = Color(0xFFE7EFEC),
        error = OutflowLight,
        onError = Color.White,
        errorContainer = OutflowContainerLight,
        onErrorContainer = Color(0xFF9F1239)
    ),
    darkColorScheme = darkColorScheme(
        primary = MintLuminous,
        onPrimary = Color(0xFF042F2E),
        primaryContainer = Color(0xFF134E4A),
        onPrimaryContainer = MintSoft,
        secondary = Color(0xFF5EEAD4),
        onSecondary = Color(0xFF042F2E),
        secondaryContainer = Color(0xFF1B3B3E),
        onSecondaryContainer = Color(0xFFCCFBF1),
        tertiary = InflowDark,
        onTertiary = Color(0xFF022C22),
        background = DarkBackground,
        onBackground = DarkTextPrimary,
        surface = DarkSurface,
        onSurface = DarkTextPrimary,
        surfaceVariant = DarkSurfaceVariant,
        onSurfaceVariant = DarkTextSecondary,
        outline = DarkBorder,
        outlineVariant = Color(0xFF1E3238),
        error = OutflowDark,
        onError = Color(0xFF4C0519),
        errorContainer = OutflowContainerDark,
        onErrorContainer = Color(0xFFFECDD3)
    ),
    lightFlowColors = LightFlowColors,
    darkFlowColors = DarkFlowColors
)

private val RoyalIndigoPalette = ThemePresetPalette(
    lightColorScheme = lightColorScheme(
        primary = Color(0xFF3730A3),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE0E7FF),
        onPrimaryContainer = Color(0xFF1E1B4B),
        secondary = Color(0xFF4F46E5),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE8EAFF),
        onSecondaryContainer = Color(0xFF2E2A72),
        tertiary = InflowLight,
        onTertiary = Color.White,
        background = Color(0xFFF4F5FA),
        onBackground = Color(0xFF111827),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF111827),
        surfaceVariant = Color(0xFFE8EBF6),
        onSurfaceVariant = Color(0xFF4B556B),
        outline = Color(0xFFDCE1F0),
        outlineVariant = Color(0xFFE9ECF7),
        error = OutflowLight,
        onError = Color.White,
        errorContainer = OutflowContainerLight,
        onErrorContainer = Color(0xFF9F1239)
    ),
    darkColorScheme = darkColorScheme(
        primary = Color(0xFF818CF8),
        onPrimary = Color(0xFF1E1B4B),
        primaryContainer = Color(0xFF312E81),
        onPrimaryContainer = Color(0xFFE0E7FF),
        secondary = Color(0xFFA5B4FC),
        onSecondary = Color(0xFF1E1B4B),
        secondaryContainer = Color(0xFF252659),
        onSecondaryContainer = Color(0xFFE0E7FF),
        tertiary = InflowDark,
        onTertiary = Color(0xFF022C22),
        background = Color(0xFF0B0D18),
        onBackground = Color(0xFFF1F5F9),
        surface = Color(0xFF14182B),
        onSurface = Color(0xFFF1F5F9),
        surfaceVariant = Color(0xFF1F2540),
        onSurfaceVariant = Color(0xFF9CA6C2),
        outline = Color(0xFF2A3254),
        outlineVariant = Color(0xFF212744),
        error = OutflowDark,
        onError = Color(0xFF4C0519),
        errorContainer = OutflowContainerDark,
        onErrorContainer = Color(0xFFFECDD3)
    ),
    lightFlowColors = LightFlowColors.copy(
        heroGradientStart = Color(0xFF1E1B4B),
        heroGradientEnd = Color(0xFF4338CA),
        cardBorder = Color(0xFFDCE1F0),
        subtleText = Color(0xFF4B556B)
    ),
    darkFlowColors = DarkFlowColors.copy(
        heroGradientStart = Color(0xFF1B1946),
        heroGradientEnd = Color(0xFF3730A3),
        cardBorder = Color(0xFF2A3254),
        subtleText = Color(0xFF9CA6C2)
    )
)

private val EmeraldForestPalette = ThemePresetPalette(
    lightColorScheme = lightColorScheme(
        primary = Color(0xFF065F46),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFD1FAE5),
        onPrimaryContainer = Color(0xFF064E3B),
        secondary = Color(0xFF059669),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFD9F7E8),
        onSecondaryContainer = Color(0xFF064E3B),
        tertiary = Color(0xFF0D9488),
        onTertiary = Color.White,
        background = Color(0xFFF3F8F5),
        onBackground = Color(0xFF0F1D17),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF0F1D17),
        surfaceVariant = Color(0xFFE4F1EA),
        onSurfaceVariant = Color(0xFF445D52),
        outline = Color(0xFFD6E8DF),
        outlineVariant = Color(0xFFE5F1EB),
        error = OutflowLight,
        onError = Color.White,
        errorContainer = OutflowContainerLight,
        onErrorContainer = Color(0xFF9F1239)
    ),
    darkColorScheme = darkColorScheme(
        primary = Color(0xFF34D399),
        onPrimary = Color(0xFF022C22),
        primaryContainer = Color(0xFF065F46),
        onPrimaryContainer = Color(0xFFD1FAE5),
        secondary = Color(0xFF6EE7B7),
        onSecondary = Color(0xFF022C22),
        secondaryContainer = Color(0xFF113E31),
        onSecondaryContainer = Color(0xFFD1FAE5),
        tertiary = Color(0xFF2DD4BF),
        onTertiary = Color(0xFF042F2E),
        background = Color(0xFF08120E),
        onBackground = Color(0xFFF0FDF4),
        surface = Color(0xFF10201A),
        onSurface = Color(0xFFF0FDF4),
        surfaceVariant = Color(0xFF193027),
        onSurfaceVariant = Color(0xFF92B0A3),
        outline = Color(0xFF224236),
        outlineVariant = Color(0xFF1A342A),
        error = OutflowDark,
        onError = Color(0xFF4C0519),
        errorContainer = OutflowContainerDark,
        onErrorContainer = Color(0xFFFECDD3)
    ),
    lightFlowColors = LightFlowColors.copy(
        heroGradientStart = Color(0xFF064E3B),
        heroGradientEnd = Color(0xFF047857),
        cardBorder = Color(0xFFD6E8DF),
        subtleText = Color(0xFF445D52)
    ),
    darkFlowColors = DarkFlowColors.copy(
        heroGradientStart = Color(0xFF073B2D),
        heroGradientEnd = Color(0xFF066348),
        cardBorder = Color(0xFF224236),
        subtleText = Color(0xFF92B0A3)
    )
)

private val SunsetAmberPalette = ThemePresetPalette(
    lightColorScheme = lightColorScheme(
        primary = Color(0xFFB45309),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFEF3C7),
        onPrimaryContainer = Color(0xFF78350F),
        secondary = Color(0xFFD97706),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFDEBC2),
        onSecondaryContainer = Color(0xFF78350F),
        tertiary = InflowLight,
        onTertiary = Color.White,
        background = Color(0xFFFAF6F0),
        onBackground = Color(0xFF1F1610),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF1F1610),
        surfaceVariant = Color(0xFFF3EAE0),
        onSurfaceVariant = Color(0xFF6B5849),
        outline = Color(0xFFEADCC9),
        outlineVariant = Color(0xFFF3E9DB),
        error = OutflowLight,
        onError = Color.White,
        errorContainer = OutflowContainerLight,
        onErrorContainer = Color(0xFF9F1239)
    ),
    darkColorScheme = darkColorScheme(
        primary = Color(0xFFFBBF24),
        onPrimary = Color(0xFF3E1C04),
        primaryContainer = Color(0xFF78350F),
        onPrimaryContainer = Color(0xFFFEF3C7),
        secondary = Color(0xFFFCD34D),
        onSecondary = Color(0xFF3E1C04),
        secondaryContainer = Color(0xFF4A2B14),
        onSecondaryContainer = Color(0xFFFEF3C7),
        tertiary = InflowDark,
        onTertiary = Color(0xFF022C22),
        background = Color(0xFF130F0B),
        onBackground = Color(0xFFFAF5EE),
        surface = Color(0xFF1F1812),
        onSurface = Color(0xFFFAF5EE),
        surfaceVariant = Color(0xFF2D231A),
        onSurfaceVariant = Color(0xFFB9A694),
        outline = Color(0xFF3E3024),
        outlineVariant = Color(0xFF31251B),
        error = OutflowDark,
        onError = Color(0xFF4C0519),
        errorContainer = OutflowContainerDark,
        onErrorContainer = Color(0xFFFECDD3)
    ),
    lightFlowColors = LightFlowColors.copy(
        heroGradientStart = Color(0xFF78350F),
        heroGradientEnd = Color(0xFFC25E0A),
        cardBorder = Color(0xFFEADCC9),
        subtleText = Color(0xFF6B5849)
    ),
    darkFlowColors = DarkFlowColors.copy(
        heroGradientStart = Color(0xFF4F240A),
        heroGradientEnd = Color(0xFF92400E),
        cardBorder = Color(0xFF3E3024),
        subtleText = Color(0xFFB9A694)
    )
)

private val RoseBerryPalette = ThemePresetPalette(
    lightColorScheme = lightColorScheme(
        primary = Color(0xFF9F1239),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFFE4E6),
        onPrimaryContainer = Color(0xFF881337),
        secondary = Color(0xFFBE123C),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFCE2E8),
        onSecondaryContainer = Color(0xFF881337),
        tertiary = InflowLight,
        onTertiary = Color.White,
        background = Color(0xFFFAF4F6),
        onBackground = Color(0xFF1F1218),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF1F1218),
        surfaceVariant = Color(0xFFF4E6EB),
        onSurfaceVariant = Color(0xFF6A4E58),
        outline = Color(0xFFEBD7DF),
        outlineVariant = Color(0xFFF4E7EC),
        error = OutflowLight,
        onError = Color.White,
        errorContainer = OutflowContainerLight,
        onErrorContainer = Color(0xFF9F1239)
    ),
    darkColorScheme = darkColorScheme(
        primary = Color(0xFFFB7185),
        onPrimary = Color(0xFF4C0519),
        primaryContainer = Color(0xFF881337),
        onPrimaryContainer = Color(0xFFFFE4E6),
        secondary = Color(0xFFFDA4AF),
        onSecondary = Color(0xFF4C0519),
        secondaryContainer = Color(0xFF4B1829),
        onSecondaryContainer = Color(0xFFFFE4E6),
        tertiary = InflowDark,
        onTertiary = Color(0xFF022C22),
        background = Color(0xFF140B0F),
        onBackground = Color(0xFFFDF2F6),
        surface = Color(0xFF211319),
        onSurface = Color(0xFFFDF2F6),
        surfaceVariant = Color(0xFF301C25),
        onSurfaceVariant = Color(0xFFBC9BA7),
        outline = Color(0xFF422733),
        outlineVariant = Color(0xFF341E28),
        error = OutflowDark,
        onError = Color(0xFF4C0519),
        errorContainer = OutflowContainerDark,
        onErrorContainer = Color(0xFFFECDD3)
    ),
    lightFlowColors = LightFlowColors.copy(
        heroGradientStart = Color(0xFF6B122C),
        heroGradientEnd = Color(0xFFBE185D),
        cardBorder = Color(0xFFEBD7DF),
        subtleText = Color(0xFF6A4E58)
    ),
    darkFlowColors = DarkFlowColors.copy(
        heroGradientStart = Color(0xFF4C0D21),
        heroGradientEnd = Color(0xFF881337),
        cardBorder = Color(0xFF422733),
        subtleText = Color(0xFFBC9BA7)
    )
)

private val SlateMonoPalette = ThemePresetPalette(
    lightColorScheme = lightColorScheme(
        primary = Color(0xFF1E293B),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE2E8F0),
        onPrimaryContainer = Color(0xFF0F172A),
        secondary = Color(0xFF475569),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFEBF0F5),
        onSecondaryContainer = Color(0xFF1E293B),
        tertiary = InflowLight,
        onTertiary = Color.White,
        background = Color(0xFFF5F6F8),
        onBackground = Color(0xFF0F172A),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF0F172A),
        surfaceVariant = Color(0xFFE9EDF2),
        onSurfaceVariant = Color(0xFF525F70),
        outline = Color(0xFFDCE2EA),
        outlineVariant = Color(0xFFE9EEF3),
        error = OutflowLight,
        onError = Color.White,
        errorContainer = OutflowContainerLight,
        onErrorContainer = Color(0xFF9F1239)
    ),
    darkColorScheme = darkColorScheme(
        primary = Color(0xFFE2E8F0),
        onPrimary = Color(0xFF0F172A),
        primaryContainer = Color(0xFF334155),
        onPrimaryContainer = Color(0xFFF8FAFC),
        secondary = Color(0xFFCBD5E1),
        onSecondary = Color(0xFF0F172A),
        secondaryContainer = Color(0xFF242F40),
        onSecondaryContainer = Color(0xFFF1F5F9),
        tertiary = InflowDark,
        onTertiary = Color(0xFF022C22),
        background = Color(0xFF0B0E13),
        onBackground = Color(0xFFF8FAFC),
        surface = Color(0xFF141922),
        onSurface = Color(0xFFF8FAFC),
        surfaceVariant = Color(0xFF1E2633),
        onSurfaceVariant = Color(0xFF9AA7B8),
        outline = Color(0xFF2B3547),
        outlineVariant = Color(0xFF222B3A),
        error = OutflowDark,
        onError = Color(0xFF4C0519),
        errorContainer = OutflowContainerDark,
        onErrorContainer = Color(0xFFFECDD3)
    ),
    lightFlowColors = LightFlowColors.copy(
        heroGradientStart = Color(0xFF0F172A),
        heroGradientEnd = Color(0xFF334155),
        cardBorder = Color(0xFFDCE2EA),
        subtleText = Color(0xFF525F70)
    ),
    darkFlowColors = DarkFlowColors.copy(
        heroGradientStart = Color(0xFF111827),
        heroGradientEnd = Color(0xFF283548),
        cardBorder = Color(0xFF2B3547),
        subtleText = Color(0xFF9AA7B8)
    )
)

fun paletteForPreset(preset: ThemePreset): ThemePresetPalette = when (preset) {
    ThemePreset.OCEAN_TEAL -> OceanTealPalette
    ThemePreset.ROYAL_INDIGO -> RoyalIndigoPalette
    ThemePreset.EMERALD_FOREST -> EmeraldForestPalette
    ThemePreset.SUNSET_AMBER -> SunsetAmberPalette
    ThemePreset.ROSE_BERRY -> RoseBerryPalette
    ThemePreset.SLATE_MONO -> SlateMonoPalette
}

val LocalFlowColors = staticCompositionLocalOf { LightFlowColors }
