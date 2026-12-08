package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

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

// Semantic flow colors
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

val LocalFlowColors = staticCompositionLocalOf { LightFlowColors }
