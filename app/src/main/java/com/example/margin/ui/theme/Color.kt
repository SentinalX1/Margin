package com.example.margin.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Dark theme palette (default)
val DarkBackground = Color(0xFF0C1210)
val DarkSurface = Color(0xFF141D19)
val DarkSurfaceElevated = Color(0xFF1B2621)
val DarkPrimarySage = Color(0xFF9DB8A3)
val DarkSecondaryGold = Color(0xFFD4B36A)
val DarkTextPrimary = Color(0xFFF2EFE8)
val DarkTextSecondary = Color(0xFF8A9A90)
val DarkDivider = Color(0xFF23302A)
val DarkCoral = Color(0xFFE07A6B)
val DarkAmber = Color(0xFFE5A94C)

// Light theme palette (warm editorial off-white, intentionally crafted)
val LightBackground = Color(0xFFF7F5EF)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceElevated = Color(0xFFEFECE3)
val LightPrimaryForest = Color(0xFF1F4D3A)
val LightSecondaryGold = Color(0xFFB8923F)
val LightTextPrimary = Color(0xFF1B1F1D)
val LightTextSecondary = Color(0xFF5E6862)
val LightDivider = Color(0xFFE4E0D4)
val LightCoral = Color(0xFFD06253)
val LightAmber = Color(0xFFC48422)

@Immutable
data class MarginColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val primary: Color,
    val onPrimary: Color,
    val secondary: Color,
    val onSecondary: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val divider: Color,
    val income: Color,
    val expense: Color,
    val coral: Color,
    val warning: Color,
    val glassFill: Color,
    val glassBorder: Color,
    val glassHighlight: Color,
)

val DarkMarginColors = MarginColors(
    isDark = true,
    background = DarkBackground,
    surface = DarkSurface,
    surfaceElevated = DarkSurfaceElevated,
    primary = DarkPrimarySage,
    onPrimary = Color(0xFF0B1410),
    secondary = DarkSecondaryGold,
    onSecondary = Color(0xFF181308),
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    divider = DarkDivider,
    income = DarkPrimarySage,
    expense = DarkTextPrimary,
    coral = DarkCoral,
    warning = DarkAmber,
    glassFill = Color(0xCC16211C),
    glassBorder = Color(0x2EFFFFFF),
    glassHighlight = Color(0x18F2EFE8),
)

val LightMarginColors = MarginColors(
    isDark = false,
    background = LightBackground,
    surface = LightSurface,
    surfaceElevated = LightSurfaceElevated,
    primary = LightPrimaryForest,
    onPrimary = Color(0xFFF7F5EF),
    secondary = LightSecondaryGold,
    onSecondary = Color(0xFFFFFFFF),
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    divider = LightDivider,
    income = LightPrimaryForest,
    expense = LightTextPrimary,
    coral = LightCoral,
    warning = LightAmber,
    glassFill = Color(0xD9FFFFFF),
    glassBorder = Color(0x1F1B1F1D),
    glassHighlight = Color(0x66FFFFFF),
)

val LocalMarginColors = staticCompositionLocalOf { DarkMarginColors }
