package com.example.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.SurfaceStyle

/**
 * Current surface rendering style. All glass styles use lightweight
 * layered gradients + specular hairline borders (zero offscreen blur passes)
 * so rendering stays smooth on low-end GPUs and emulators.
 */
val LocalSurfaceStyle = compositionLocalOf { SurfaceStyle.FROSTED }

/**
 * When true, disables continuous infinite animations (equalizer bars, shimmer)
 * and artwork spring scaling to minimize GPU wake-ups and battery draw.
 */
val LocalReduceMotion = compositionLocalOf { false }

/**
 * Applies Solid, Frosted Glass, or Liquid Glass styling to any surface
 * without expensive per-frame RenderEffect/blur passes.
 */
@Composable
fun Modifier.cadenceGlass(
    shape: Shape,
    style: SurfaceStyle = LocalSurfaceStyle.current,
    emphasized: Boolean = false,
    borderWidth: Dp = 1.dp
): Modifier {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f

    return when (style) {
        SurfaceStyle.SOLID -> {
            val bg = if (emphasized) colorScheme.surfaceContainerHigh else colorScheme.surfaceContainer
            this
                .clip(shape)
                .background(bg, shape)
        }

        SurfaceStyle.FROSTED -> {
            val tint = if (isDark) {
                if (emphasized) colorScheme.surfaceContainerHigh.copy(alpha = 0.80f)
                else colorScheme.surfaceContainer.copy(alpha = 0.72f)
            } else {
                if (emphasized) colorScheme.surfaceContainerLowest.copy(alpha = 0.82f)
                else colorScheme.surfaceContainer.copy(alpha = 0.72f)
            }
            val topHighlight = if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.75f)
            val bottomEdge = if (isDark) Color.White.copy(alpha = 0.04f) else colorScheme.outline.copy(alpha = 0.25f)
            val rimBrush = remember(isDark) {
                Brush.verticalGradient(listOf(topHighlight, bottomEdge))
            }
            val sheenBrush = remember(isDark, emphasized) {
                Brush.verticalGradient(
                    colors = listOf(
                        if (isDark) Color.White.copy(alpha = if (emphasized) 0.09f else 0.05f)
                        else Color.White.copy(alpha = if (emphasized) 0.48f else 0.30f),
                        Color.Transparent
                    )
                )
            }
            this
                .clip(shape)
                .background(tint, shape)
                .background(sheenBrush, shape)
                .border(borderWidth, rimBrush, shape)
        }

        SurfaceStyle.LIQUID -> {
            val primaryTint = colorScheme.primary
            val baseFill = if (isDark) {
                Brush.linearGradient(
                    colors = listOf(
                        if (emphasized) Color(0xCC2C2520) else Color(0xB8211C18),
                        if (emphasized) Color(0xB81E1A16) else Color(0xA6161311),
                        primaryTint.copy(alpha = if (emphasized) 0.16f else 0.10f)
                    ),
                    start = Offset.Zero,
                    end = Offset(900f, 900f)
                )
            } else {
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xDCFFFFFF),
                        colorScheme.surfaceContainer.copy(alpha = 0.74f),
                        primaryTint.copy(alpha = if (emphasized) 0.14f else 0.08f)
                    ),
                    start = Offset.Zero,
                    end = Offset(900f, 900f)
                )
            }
            val specularBorder = if (isDark) {
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.34f),
                        primaryTint.copy(alpha = 0.24f),
                        Color.White.copy(alpha = 0.06f),
                        Color.White.copy(alpha = 0.18f)
                    )
                )
            } else {
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.95f),
                        primaryTint.copy(alpha = 0.28f),
                        colorScheme.outline.copy(alpha = 0.30f),
                        Color.White.copy(alpha = 0.75f)
                    )
                )
            }
            val topRibbonAlpha = if (isDark) 0.13f else 0.55f
            this
                .clip(shape)
                .background(baseFill, shape)
                .drawWithCache {
                    val ribbonHeight = (size.height * 0.42f).coerceAtLeast(12f)
                    val ribbonBrush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = topRibbonAlpha),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = ribbonHeight
                    )
                    val radius = (size.height * 0.22f).coerceAtMost(24.dp.toPx())
                    onDrawBehind {
                        drawRoundRect(
                            brush = ribbonBrush,
                            topLeft = Offset.Zero,
                            size = Size(size.width, ribbonHeight),
                            cornerRadius = CornerRadius(radius, radius)
                        )
                    }
                }
                .border(borderWidth, specularBorder, shape)
        }
    }
}

/**
 * Lightweight glass/solid background helper for full-width docked bars (bottom bar / rail).
 */
@Composable
fun glassBarColor(style: SurfaceStyle = LocalSurfaceStyle.current): Color {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f
    return when (style) {
        SurfaceStyle.SOLID -> colorScheme.surface
        SurfaceStyle.FROSTED -> colorScheme.surface.copy(alpha = if (isDark) 0.84f else 0.88f)
        SurfaceStyle.LIQUID -> colorScheme.surface.copy(alpha = if (isDark) 0.76f else 0.82f)
    }
}
