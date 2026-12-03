package com.example.margin.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.margin.domain.model.ThemeMode

private val MarginDarkScheme = darkColorScheme(
    primary = DarkMarginColors.primary,
    onPrimary = DarkMarginColors.onPrimary,
    secondary = DarkMarginColors.secondary,
    onSecondary = DarkMarginColors.onSecondary,
    background = DarkMarginColors.background,
    onBackground = DarkMarginColors.textPrimary,
    surface = DarkMarginColors.surface,
    onSurface = DarkMarginColors.textPrimary,
    surfaceVariant = DarkMarginColors.surfaceElevated,
    onSurfaceVariant = DarkMarginColors.textSecondary,
    outline = DarkMarginColors.divider,
    error = DarkMarginColors.coral,
)

private val MarginLightScheme = lightColorScheme(
    primary = LightMarginColors.primary,
    onPrimary = LightMarginColors.onPrimary,
    secondary = LightMarginColors.secondary,
    onSecondary = LightMarginColors.onSecondary,
    background = LightMarginColors.background,
    onBackground = LightMarginColors.textPrimary,
    surface = LightMarginColors.surface,
    onSurface = LightMarginColors.textPrimary,
    surfaceVariant = LightMarginColors.surfaceElevated,
    onSurfaceVariant = LightMarginColors.textSecondary,
    outline = LightMarginColors.divider,
    error = LightMarginColors.coral,
)

val MarginShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

object MarginThemeTokens {
    val colors: MarginColors
        @Composable
        get() = LocalMarginColors.current
}

@Composable
fun MarginTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val extendedColors = if (useDark) DarkMarginColors else LightMarginColors
    val colorScheme = if (useDark) MarginDarkScheme else MarginLightScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !useDark
                controller.isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    CompositionLocalProvider(LocalMarginColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MarginTypography,
            shapes = MarginShapes,
            content = content,
        )
    }
}
