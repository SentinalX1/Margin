package com.example.margin.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild

/**
 * Shared HazeState for the root scaffold content so floating glass surfaces
 * (ONLY floating bottom nav, floating "+" button, bottom sheets, and wallet cards)
 * can apply real backdrop blur while keeping all other surfaces solid.
 */
val LocalHazeState = staticCompositionLocalOf<HazeState?> { null }

@Composable
fun Modifier.marginGlass(
    shape: Shape,
    hazeState: HazeState? = LocalHazeState.current,
    tintColor: Color = MarginThemeTokens.colors.glassFill,
    borderColor: Color = MarginThemeTokens.colors.glassBorder,
    highlightColor: Color = MarginThemeTokens.colors.glassHighlight,
    blurRadius: Dp = 20.dp,
): Modifier {
    val base = this
        .clip(shape)
        .let { mod ->
            if (hazeState != null) {
                mod.hazeChild(
                    state = hazeState,
                    style = HazeStyle(
                        backgroundColor = tintColor,
                        tint = HazeTint(tintColor),
                        blurRadius = blurRadius,
                    ),
                )
            } else {
                mod.background(
                    brush = Brush.verticalGradient(
                        colors = listOf(tintColor.copy(alpha = 0.92f), tintColor.copy(alpha = 0.86f))
                    ),
                    shape = shape,
                )
            }
        }
        .background(
            brush = Brush.verticalGradient(
                colors = listOf(highlightColor, Color.Transparent)
            ),
            shape = shape,
        )
        .border(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = listOf(borderColor, borderColor.copy(alpha = 0.25f))
            ),
            shape = shape,
        )
    return base
}
