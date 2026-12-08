package com.chitchai.app.ui.theme

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import io.github.fletchmckee.liquid.LiquidState
import io.github.fletchmckee.liquid.liquid

/** Glass is reserved for floating app chrome and hero surfaces; lists use lightweight frosted glass. */
enum class ChitGlassEdge { Top, Bottom }

fun Modifier.chitGlassSource(backdrop: LayerBackdrop?): Modifier =
    if (backdrop == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) this else layerBackdrop(backdrop)

@Composable
fun Modifier.chitGlassChrome(
    backdrop: Backdrop?,
    shape: Shape,
    edge: ChitGlassEdge,
): Modifier {
    val view = LocalView.current
    if (backdrop == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S || !view.isHardwareAccelerated) {
        return this
            .clip(shape)
            .background(Color.White.copy(alpha = 0.94f))
            .border(1.dp, Color.White.copy(alpha = 0.9f), shape)
    }

    return this.drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        highlight = { Highlight.Default },
        effects = {
            colorControls(brightness = 0.035f, contrast = 1.02f, saturation = 1.22f)
            blur(18.dp.toPx())
            lens(14.dp.toPx(), size.minDimension * 0.48f, false)
        },
        onDrawBackdrop = { drawBackdrop -> drawBackdrop() },
        onDrawSurface = {
            drawRect(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.42f),
                        Color.White.copy(alpha = 0.24f),
                        Color.White.copy(alpha = 0.34f),
                    ),
                ),
            )
            val y = when (edge) {
                ChitGlassEdge.Top -> 0f
                ChitGlassEdge.Bottom -> size.height - 1.dp.toPx()
            }
            drawLine(
                color = Color.White.copy(alpha = 0.82f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx(),
            )
        },
    ).border(1.dp, Color.White.copy(alpha = 0.56f), shape)
}

/**
 * Ambient luminous canvas behind scrollable screens so Liquid Glass chrome and frosted cards
 * refract real warm chai-gold and cool misty-sky gradients.
 */
@Composable
fun ChitAmbientBackdrop(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFFDFCF8),
                        Color(0xFFF5F7FB),
                        Color(0xFFFCFBF6),
                    ),
                ),
            ),
    ) {
        // Top-right warm chai glow
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 46.dp, y = (-20).dp)
                .size(290.dp)
                .background(
                    Brush.radialGradient(
                        listOf(
                            Color(0x58FFD76A),
                            Color(0x1CFFD76A),
                            Color.Transparent,
                        ),
                    ),
                    CircleShape,
                ),
        )
        // Mid-left soft sky mist orb
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = (-60).dp, y = (-40).dp)
                .size(250.dp)
                .background(
                    Brush.radialGradient(
                        listOf(
                            Color(0x3087B8D9),
                            Color(0x127AB1CE),
                            Color.Transparent,
                        ),
                    ),
                    CircleShape,
                ),
        )
        // Bottom-right soft golden aura
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 30.dp, y = 24.dp)
                .size(260.dp)
                .background(
                    Brush.radialGradient(
                        listOf(
                            Color(0x40FFE082),
                            Color(0x14FFD54F),
                            Color.Transparent,
                        ),
                    ),
                    CircleShape,
                ),
        )
        // Bottom-left gentle lavender-slate depth orb
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-24).dp, y = (-70).dp)
                .size(210.dp)
                .background(
                    Brush.radialGradient(
                        listOf(
                            Color(0x249EBCE0),
                            Color(0x0B9EBCE0),
                            Color.Transparent,
                        ),
                    ),
                    CircleShape,
                ),
        )
    }
}

/**
 * Shader-backed Liquid Glass surface using [LiquidState].
 * IMPORTANT: Never apply to a descendant of a `.liquefiable(liquidState)` using the same instance.
 */
fun Modifier.chitLiquidGlass(
    liquidState: LiquidState?,
    shape: Shape = RoundedCornerShape(24.dp),
    frost: Dp = 14.dp,
    refraction: Float = 0.24f,
    curve: Float = 0.16f,
    edge: Float = 0.028f,
    dispersion: Float = 0.024f,
    saturation: Float = 1.14f,
    contrast: Float = 1.03f,
    baseColor: Color = Color.White.copy(alpha = 0.30f),
    tintColor: Color = Color.White.copy(alpha = 0.14f),
    elevation: Dp = 10.dp,
    accentGlow: Boolean = false,
): Modifier {
    val shadowColor = if (accentGlow) {
        ChitAccent.copy(alpha = 0.24f)
    } else {
        Color.Black.copy(alpha = 0.12f)
    }
    val rimColors = if (accentGlow) {
        listOf(
            Color.White.copy(alpha = 0.96f),
            Color(0x99FFE066),
            Color.White.copy(alpha = 0.72f),
        )
    } else {
        listOf(
            ChitGlassRimBright,
            Color.White.copy(alpha = 0.32f),
            Color.White.copy(alpha = 0.72f),
        )
    }

    val base = this
        .shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = shadowColor.copy(alpha = shadowColor.alpha * 0.7f),
            spotColor = shadowColor,
        )
        .background(
            color = if (liquidState != null) baseColor else Color.White.copy(alpha = 0.86f),
            shape = shape,
        )

    val refracted = if (liquidState != null) {
        base.liquid(liquidState) {
            this.shape = shape
            this.frost = frost
            this.refraction = refraction
            this.curve = curve
            this.edge = edge
            this.dispersion = dispersion
            this.saturation = saturation
            this.contrast = contrast
            this.tint = tintColor
        }
    } else {
        base
    }

    return refracted
        .border(
            width = 1.dp,
            brush = Brush.linearGradient(rimColors),
            shape = shape,
        )
        .specularTopSheen()
}

/**
 * Circular or pill Liquid Glass control (floating buttons, back orbs, send orbs, status capsules).
 */
fun Modifier.chitLiquidOrb(
    liquidState: LiquidState?,
    shape: Shape = CircleShape,
    accentTint: Boolean = false,
    elevation: Dp = 10.dp,
): Modifier = chitLiquidGlass(
    liquidState = liquidState,
    shape = shape,
    frost = 12.dp,
    refraction = 0.30f,
    curve = 0.22f,
    edge = 0.032f,
    dispersion = 0.032f,
    saturation = 1.16f,
    contrast = 1.04f,
    baseColor = if (accentTint) Color(0x99FFCC00) else Color.White.copy(alpha = 0.34f),
    tintColor = if (accentTint) ChitAccent.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.14f),
    elevation = elevation,
    accentGlow = accentTint,
)

/**
 * High-framerate frosted specular glass for repeating scrolling items (cards, list rows, bubbles).
 */
fun Modifier.chitFrostedGlass(
    shape: Shape = RoundedCornerShape(20.dp),
    highlighted: Boolean = false,
    accentFill: Boolean = false,
    elevation: Dp = 5.dp,
    borderWidth: Dp = 1.dp,
): Modifier {
    val fillBrush = when {
        accentFill -> Brush.verticalGradient(
            listOf(
                ChitGlassAccentTop,
                ChitGlassAccentBottom,
            ),
        )
        highlighted -> Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.88f),
                Color(0xD8FFFBEB),
                Color.White.copy(alpha = 0.78f),
            ),
        )
        else -> Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.80f),
                Color.White.copy(alpha = 0.60f),
                Color.White.copy(alpha = 0.72f),
            ),
        )
    }

    val borderBrush = when {
        accentFill -> Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.90f),
                Color(0x99FFCC00),
                Color.White.copy(alpha = 0.58f),
            ),
        )
        highlighted -> Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.96f),
                ChitAccent.copy(alpha = 0.72f),
                Color.White.copy(alpha = 0.78f),
            ),
        )
        else -> Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.95f),
                Color.White.copy(alpha = 0.36f),
                Color(0x240D0D0D),
            ),
        )
    }

    val shadowColor = if (accentFill || highlighted) {
        ChitAccent.copy(alpha = 0.18f)
    } else {
        Color.Black.copy(alpha = 0.08f)
    }

    return this
        .shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = shadowColor.copy(alpha = shadowColor.alpha * 0.7f),
            spotColor = shadowColor,
        )
        .clip(shape)
        .background(fillBrush, shape)
        .border(borderWidth, borderBrush, shape)
}

private fun Modifier.specularTopSheen(): Modifier = drawWithCache {
    val line = 1.dp.toPx()
    val highlightBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.44f),
            Color.White.copy(alpha = 0.06f),
            Color.Transparent,
        ),
        startY = 0f,
        endY = size.height * 0.45f,
    )
    onDrawWithContent {
        drawContent()
        drawRoundRect(
            brush = highlightBrush,
            topLeft = Offset(line, line),
            size = Size((size.width - line * 2f).coerceAtLeast(0f), (size.height * 0.45f).coerceAtLeast(0f)),
            cornerRadius = CornerRadius(size.height * 0.25f),
            style = Stroke(width = line),
        )
    }
}

@Composable
fun ChitGlassPanel(
    liquidState: LiquidState?,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    frost: Dp = 14.dp,
    elevation: Dp = 10.dp,
    accentGlow: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .chitLiquidGlass(
                liquidState = liquidState,
                shape = shape,
                frost = frost,
                elevation = elevation,
                accentGlow = accentGlow,
            )
            .padding(contentPadding),
        content = content,
    )
}

@Composable
fun ChitGlassPill(
    liquidState: LiquidState?,
    modifier: Modifier = Modifier,
    accentTint: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .then(
                if (liquidState != null) {
                    Modifier.chitLiquidOrb(
                        liquidState = liquidState,
                        shape = CircleShape,
                        accentTint = accentTint,
                        elevation = 6.dp,
                    )
                } else {
                    Modifier.chitFrostedGlass(
                        shape = CircleShape,
                        accentFill = accentTint,
                        elevation = 3.dp,
                    )
                },
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
fun ChitGlassIconButton(
    onClick: () -> Unit,
    liquidState: LiquidState?,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    enabled: Boolean = true,
    accentTint: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .size(size)
            .chitLiquidOrb(
                liquidState = liquidState,
                shape = CircleShape,
                accentTint = accentTint,
                elevation = if (accentTint) 12.dp else 8.dp,
            )
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
        content = content,
    )
}
