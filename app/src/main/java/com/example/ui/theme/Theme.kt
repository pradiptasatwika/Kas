package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.data.local.AppFontOption
import com.example.data.local.AppLanguage
import com.example.data.local.FontSizeOption
import com.example.data.local.ThemeMode
import com.example.data.local.ThemePreset
import com.example.util.DateUtils

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun InOutFlowTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    themePreset: ThemePreset = ThemePreset.OCEAN_TEAL,
    fontOption: AppFontOption = AppFontOption.PLUS_JAKARTA,
    fontSize: FontSizeOption = FontSizeOption.NORMAL,
    language: AppLanguage = AppLanguage.INDONESIAN,
    content: @Composable () -> Unit
) {
    DateUtils.currentLanguage = language
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val palette = remember(themePreset) { paletteForPreset(themePreset) }
    val colorScheme = if (isDark) palette.darkColorScheme else palette.lightColorScheme
    val flowColors = if (isDark) palette.darkFlowColors else palette.lightFlowColors
    val typography = remember(fontOption) { buildAppTypography(fontOption) }

    val baseDensity = LocalDensity.current
    val scaledDensity = remember(baseDensity, fontSize) {
        Density(
            density = baseDensity.density,
            fontScale = (baseDensity.fontScale * fontSize.scale).coerceIn(0.75f, 1.85f)
        )
    }

    CompositionLocalProvider(
        LocalFlowColors provides flowColors,
        LocalDensity provides scaledDensity,
        LocalAppLanguage provides language
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = AppShapes,
            content = content
        )
    }
}
