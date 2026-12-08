package com.chitchai.app.ui.theme

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

/** Glass is reserved for floating app chrome and hero surfaces; dense lists use lightweight frosted glass. */
enum class ChitGlassEdge { Top, Bottom }

fun Modifier.chitGlassSource(backdrop: LayerBackdrop?): Modifier =
    if (backdrop == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) this else layerBackdrop(backdrop)

@Composable
fun Modifier.chitGlassChrome(
    backdrop: Backdrop?,
    shape: Shape,
    edge: ChitGlassEdge,
): Modifier {
    val palette = LocalChitPalette.current
    val view = LocalView.current
    if (backdrop == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S || !view.isHardwareAccelerated) {
        return this
            .clip(shape)
            .background(palette.glassFrostedTop)
            .border(1.dp, palette.glassBorderNeutral, shape)
    }

    val surfaceColors = if (palette.isDark) {
        listOf(
            palette.surfaceElevated.copy(alpha = 0.58f),
            palette.surface.copy(alpha = 0.44f),
            palette.surfaceElevated.copy(alpha = 0.52f),
        )
    } else {
        listOf(
            Color.White.copy(alpha = 0.42f),
            Color.White.copy(alpha = 0.24f),
            Color.White.copy(alpha = 0.34f),
        )
    }
    val edgeLineColor = palette.glassRimBright
    val chromeBorderColor = palette.glassBorderNeutral

    return this.drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        highlight = { Highlight.Default },
        effects = {
            colorControls(brightness = if (palette.isDark) -0.02f else 0.035f, contrast = 1.02f, saturation = 1.22f)
            blur(18.dp.toPx())
            lens(14.dp.toPx(), size.minDimension * 0.48f, false)
        },
        onDrawBackdrop = { drawBackdrop -> drawBackdrop() },
        onDrawSurface = {
            drawRect(Brush.verticalGradient(surfaceColors))
            val y = when (edge) {
                ChitGlassEdge.Top -> 0f
                ChitGlassEdge.Bottom -> size.height - 1.dp.toPx()
            }
            drawLine(
                color = edgeLineColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx(),
            )
        },
    ).border(1.dp, chromeBorderColor, shape)
}

/**
 * Ambient luminous canvas with defined golden chai and cool glacier-sky light ribbons
 * so refractive Liquid Glass chrome visibly bends light and color.
 */
@Composable
fun ChitAmbientBackdrop(modifier: Modifier = Modifier) {
    val palette = LocalChitPalette.current
    val primaryCurveColor = palette.accentText.copy(alpha = if (palette.isDark) 0.12f else 0.055f)
    val secondaryCurveColor = palette.auroraSecondary.copy(alpha = if (palette.isDark) 0.16f else 0.09f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        palette.backdropTop,
                        palette.backdropBottom,
                        palette.glassCanvas,
                    ),
                ),
            ),
    ) {
        // Accent upper bloom
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 34.dp, y = (-26).dp)
                .size(310.dp)
                .background(
                    Brush.radialGradient(
                        listOf(
                            palette.auroraPrimary.copy(alpha = (palette.auroraPrimary.alpha * 2.2f).coerceAtMost(0.55f)),
                            palette.auroraPrimary,
                            Color.Transparent,
                        ),
                    ),
                    CircleShape,
                ),
        )
        // Secondary ambient left mid orb
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = (-68).dp, y = (-50).dp)
                .size(280.dp)
                .background(
                    Brush.radialGradient(
                        listOf(
                            palette.auroraSecondary.copy(alpha = (palette.auroraSecondary.alpha * 2.1f).coerceAtMost(0.45f)),
                            palette.auroraSecondary,
                            Color.Transparent,
                        ),
                    ),
                    CircleShape,
                ),
        )
        // Warm highlight lower-right bloom
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 24.dp, y = 26.dp)
                .size(290.dp)
                .background(
                    Brush.radialGradient(
                        listOf(
                            palette.auroraTertiary,
                            palette.auroraPrimary.copy(alpha = palette.auroraPrimary.alpha * 0.7f),
                            Color.Transparent,
                        ),
                    ),
                    CircleShape,
                ),
        )
        // Soft depth field lower-left
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-30).dp, y = (-40).dp)
                .size(240.dp)
                .background(
                    Brush.radialGradient(
                        listOf(
                            palette.auroraSecondary.copy(alpha = palette.auroraSecondary.alpha * 1.45f),
                            palette.auroraSecondary.copy(alpha = palette.auroraSecondary.alpha * 0.45f),
                            Color.Transparent,
                        ),
                    ),
                    CircleShape,
                ),
        )
        // Subtle crisp ambient contour curves so refraction shows visible edge bending
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val curve1 = Path().apply {
                moveTo(-w * 0.1f, h * 0.24f)
                cubicTo(w * 0.28f, h * 0.14f, w * 0.68f, h * 0.34f, w * 1.1f, h * 0.20f)
            }
            val curve2 = Path().apply {
                moveTo(-w * 0.1f, h * 0.72f)
                cubicTo(w * 0.32f, h * 0.84f, w * 0.72f, h * 0.62f, w * 1.1f, h * 0.78f)
            }
            drawPath(
                path = curve1,
                color = primaryCurveColor,
                style = Stroke(width = 1.6.dp.toPx()),
            )
            drawPath(
                path = curve2,
                color = secondaryCurveColor,
                style = Stroke(width = 1.6.dp.toPx()),
            )
        }
    }
}

/**
 * WhatsApp-inspired doodle wallpaper reimagined in Chit Chai style:
 * theme-reactive parchment or dark obsidian base layered with tilted vector doodles.
 */
@Composable
fun ChitConversationWallpaper(modifier: Modifier = Modifier) {
    val palette = LocalChitPalette.current
    val warmInk = palette.wallpaperInkPrimary.copy(alpha = if (palette.isDark) 0.12f else 0.088f)
    val darkInk = if (palette.isDark) {
        Color(0xFFF5F4EF).copy(alpha = 0.062f)
    } else {
        Color(0xFF3E382E).copy(alpha = 0.068f)
    }
    val accentDot = palette.wallpaperInkSecondary.copy(alpha = if (palette.isDark) 0.14f else 0.085f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.wallpaperBgTop,
                        palette.wallpaperBgBottom,
                        palette.wallpaperBgTop,
                    ),
                ),
            ),
    ) {
        // Gentle theme accent glow & soft mist bloom underneath doodles
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 40.dp, y = (-20).dp)
                .size(280.dp)
                .background(
                    Brush.radialGradient(
                        listOf(
                            palette.auroraPrimary.copy(alpha = if (palette.isDark) 0.20f else 0.24f),
                            Color.Transparent,
                        ),
                    ),
                    CircleShape,
                ),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-40).dp, y = 30.dp)
                .size(270.dp)
                .background(
                    Brush.radialGradient(
                        listOf(
                            palette.auroraSecondary.copy(alpha = if (palette.isDark) 0.16f else 0.18f),
                            Color.Transparent,
                        ),
                    ),
                    CircleShape,
                ),
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val tileSize = 210.dp.toPx()
            val u = 1.dp.toPx()
            val strokeWidth = 1.35.dp.toPx()

            val cols = (size.width / tileSize).toInt() + 2
            val rows = (size.height / tileSize).toInt() + 2

            for (row in 0 until rows) {
                val xStagger = if (row % 2 == 1) -tileSize * 0.48f else 0f
                for (col in 0 until cols) {
                    val ox = col * tileSize + xStagger
                    val oy = row * tileSize

                    translate(left = ox, top = oy) {
                        // Row 0 of tile
                        drawDoodleAt(32f * u, 30f * u, -14f) { drawChaiCupDoodle(u, warmInk, strokeWidth) }
                        drawDoodleAt(106f * u, 26f * u, 11f) { drawChatBubblesDoodle(u, darkInk, strokeWidth) }
                        drawDoodleAt(178f * u, 36f * u, -9f) { drawBranchTreeDoodle(u, warmInk, strokeWidth) }

                        // Row 1 of tile
                        drawDoodleAt(42f * u, 102f * u, 16f) { drawChaiLeafDoodle(u, darkInk, strokeWidth) }
                        drawDoodleAt(114f * u, 98f * u, -12f) { drawPaperPlaneDoodle(u, warmInk, strokeWidth) }
                        drawDoodleAt(182f * u, 108f * u, 10f) { drawLockDoodle(u, darkInk, strokeWidth) }

                        // Row 2 of tile
                        drawDoodleAt(30f * u, 174f * u, 8f) { drawSmileBubbleDoodle(u, darkInk, strokeWidth) }
                        drawDoodleAt(104f * u, 178f * u, -13f) { drawStallCanopyDoodle(u, warmInk, strokeWidth) }
                        drawDoodleAt(176f * u, 172f * u, 18f) { drawSparkleDoodle(u, warmInk, strokeWidth) }

                        // Micro filler accents between doodles (dots & tiny swirls)
                        drawCircle(accentDot, radius = 1.6f * u, center = Offset(70f * u, 64f * u))
                        drawCircle(darkInk, radius = 1.4f * u, center = Offset(146f * u, 66f * u))
                        drawCircle(accentDot, radius = 1.7f * u, center = Offset(74f * u, 140f * u))
                        drawCircle(darkInk, radius = 1.5f * u, center = Offset(148f * u, 142f * u))
                        drawCircle(accentDot, radius = 1.4f * u, center = Offset(12f * u, 138f * u))
                        drawCircle(darkInk, radius = 1.5f * u, center = Offset(198f * u, 68f * u))
                    }
                }
            }
        }
    }
}

private inline fun DrawScope.drawDoodleAt(
    cx: Float,
    cy: Float,
    angleDeg: Float,
    crossinline block: DrawScope.() -> Unit,
) {
    translate(left = cx, top = cy) {
        rotate(degrees = angleDeg, pivot = Offset.Zero) {
            block()
        }
    }
}

private fun DrawScope.drawChaiCupDoodle(u: Float, color: Color, sw: Float) {
    val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val cup = Path().apply {
        moveTo(-7f * u, -1f * u)
        lineTo(7f * u, -1f * u)
        lineTo(5f * u, 7f * u)
        cubicTo(4.2f * u, 9.2f * u, -4.2f * u, 9.2f * u, -5f * u, 7f * u)
        close()
    }
    drawPath(cup, color = color, style = stroke)

    val handle = Path().apply {
        moveTo(6.6f * u, 0.4f * u)
        cubicTo(10.5f * u, 0.2f * u, 10.5f * u, 5.8f * u, 5.7f * u, 5.5f * u)
    }
    drawPath(handle, color = color, style = stroke)

    val saucer = Path().apply {
        moveTo(-9f * u, 10.5f * u)
        quadraticTo(0f, 12.6f * u, 9f * u, 10.5f * u)
    }
    drawPath(saucer, color = color, style = stroke)

    val steam1 = Path().apply {
        moveTo(-2.6f * u, -3.5f * u)
        cubicTo(-4.4f * u, -6f * u, -0.6f * u, -7.8f * u, -2.2f * u, -10.5f * u)
    }
    val steam2 = Path().apply {
        moveTo(2.4f * u, -3.5f * u)
        cubicTo(0.8f * u, -6f * u, 4.4f * u, -7.8f * u, 2.8f * u, -10.2f * u)
    }
    drawPath(steam1, color = color, style = stroke)
    drawPath(steam2, color = color, style = stroke)
}

private fun DrawScope.drawChatBubblesDoodle(u: Float, color: Color, sw: Float) {
    val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val main = Path().apply {
        moveTo(-9f * u, -8f * u)
        lineTo(3f * u, -8f * u)
        quadraticTo(6f * u, -8f * u, 6f * u, -5f * u)
        lineTo(6f * u, 1f * u)
        quadraticTo(6f * u, 4f * u, 3f * u, 4f * u)
        lineTo(-5f * u, 4f * u)
        lineTo(-8.5f * u, 7f * u)
        lineTo(-8f * u, 3.6f * u)
        quadraticTo(-11f * u, 3f * u, -11f * u, 0.5f * u)
        lineTo(-11f * u, -5f * u)
        quadraticTo(-11f * u, -8f * u, -9f * u, -8f * u)
        close()
    }
    drawPath(main, color = color, style = stroke)
    drawLine(color, Offset(-7.2f * u, -3.5f * u), Offset(2f * u, -3.5f * u), strokeWidth = sw, cap = StrokeCap.Round)
    drawLine(color, Offset(-7.2f * u, -0.2f * u), Offset(-0.5f * u, -0.2f * u), strokeWidth = sw, cap = StrokeCap.Round)

    drawRoundRect(
        color = color,
        topLeft = Offset(0.5f * u, 1.5f * u),
        size = Size(10f * u, 7f * u),
        cornerRadius = CornerRadius(3f * u, 3f * u),
        style = stroke,
    )
}

private fun DrawScope.drawBranchTreeDoodle(u: Float, color: Color, sw: Float) {
    val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawLine(color, Offset(-5.5f * u, -6.5f * u), Offset(-5.5f * u, 6.5f * u), strokeWidth = sw, cap = StrokeCap.Round)
    drawCircle(color, radius = 2.4f * u, center = Offset(-5.5f * u, -8.8f * u), style = stroke)
    drawCircle(color, radius = 2.4f * u, center = Offset(-5.5f * u, 8.8f * u), style = stroke)

    val branch = Path().apply {
        moveTo(-5.5f * u, 1.5f * u)
        cubicTo(-5.5f * u, -3.5f * u, 4.5f * u, -1.5f * u, 5.5f * u, -4.5f * u)
    }
    drawPath(branch, color = color, style = stroke)
    drawCircle(color, radius = 2.4f * u, center = Offset(5.8f * u, -6.8f * u), style = stroke)

    val subBranch = Path().apply {
        moveTo(-5.5f * u, 3.5f * u)
        cubicTo(-1f * u, 3.5f * u, 2f * u, 6f * u, 4.5f * u, 6.2f * u)
    }
    drawPath(subBranch, color = color, style = stroke)
    drawCircle(color, radius = 2f * u, center = Offset(6.5f * u, 6.2f * u), style = stroke)
}

private fun DrawScope.drawChaiLeafDoodle(u: Float, color: Color, sw: Float) {
    val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val leaf = Path().apply {
        moveTo(-7f * u, 7f * u)
        cubicTo(-9.5f * u, -2f * u, -1.5f * u, -9.5f * u, 8.5f * u, -8.5f * u)
        cubicTo(9.5f * u, 1.5f * u, 2f * u, 9.5f * u, -7f * u, 7f * u)
        close()
    }
    drawPath(leaf, color = color, style = stroke)
    drawLine(color, Offset(-9f * u, 9f * u), Offset(5f * u, -5f * u), strokeWidth = sw, cap = StrokeCap.Round)
    drawLine(color, Offset(-1.5f * u, 1.5f * u), Offset(-2.5f * u, -3f * u), strokeWidth = sw * 0.85f, cap = StrokeCap.Round)
    drawLine(color, Offset(1f * u, -1f * u), Offset(5f * u, 0.2f * u), strokeWidth = sw * 0.85f, cap = StrokeCap.Round)
}

private fun DrawScope.drawPaperPlaneDoodle(u: Float, color: Color, sw: Float) {
    val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val plane = Path().apply {
        moveTo(9.5f * u, -5.5f * u)
        lineTo(-9.5f * u, -0.5f * u)
        lineTo(-2f * u, 2.8f * u)
        lineTo(1.2f * u, 8.5f * u)
        close()
    }
    drawPath(plane, color = color, style = stroke)
    drawLine(color, Offset(-2f * u, 2.8f * u), Offset(9.5f * u, -5.5f * u), strokeWidth = sw, cap = StrokeCap.Round)
}

private fun DrawScope.drawLockDoodle(u: Float, color: Color, sw: Float) {
    val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawRoundRect(
        color = color,
        topLeft = Offset(-7f * u, -1f * u),
        size = Size(14f * u, 10.5f * u),
        cornerRadius = CornerRadius(3f * u, 3f * u),
        style = stroke,
    )
    val shackle = Path().apply {
        moveTo(-4f * u, -1f * u)
        lineTo(-4f * u, -4.8f * u)
        cubicTo(-4f * u, -9.2f * u, 4f * u, -9.2f * u, 4f * u, -4.8f * u)
        lineTo(4f * u, -1f * u)
    }
    drawPath(shackle, color = color, style = stroke)
    drawCircle(color, radius = 1.4f * u, center = Offset(0f, 3.8f * u))
}

private fun DrawScope.drawSmileBubbleDoodle(u: Float, color: Color, sw: Float) {
    val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawCircle(color, radius = 8.8f * u, center = Offset.Zero, style = stroke)
    drawCircle(color, radius = 1.1f * u, center = Offset(-2.8f * u, -1.8f * u))
    drawCircle(color, radius = 1.1f * u, center = Offset(2.8f * u, -1.8f * u))
    drawArc(
        color = color,
        startAngle = 22f,
        sweepAngle = 136f,
        useCenter = false,
        topLeft = Offset(-4.5f * u, -1.5f * u),
        size = Size(9f * u, 6.2f * u),
        style = stroke,
    )
}

private fun DrawScope.drawStallCanopyDoodle(u: Float, color: Color, sw: Float) {
    val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val roof = Path().apply {
        moveTo(-7.5f * u, -7.5f * u)
        lineTo(7.5f * u, -7.5f * u)
        lineTo(9.8f * u, -2f * u)
        lineTo(-9.8f * u, -2f * u)
        close()
    }
    drawPath(roof, color = color, style = stroke)
    drawLine(color, Offset(-7.2f * u, -2f * u), Offset(-7.2f * u, 8f * u), strokeWidth = sw, cap = StrokeCap.Round)
    drawLine(color, Offset(7.2f * u, -2f * u), Offset(7.2f * u, 8f * u), strokeWidth = sw, cap = StrokeCap.Round)
    drawLine(color, Offset(-9f * u, 3.5f * u), Offset(9f * u, 3.5f * u), strokeWidth = sw, cap = StrokeCap.Round)
    drawLine(color, Offset(-9f * u, 8f * u), Offset(9f * u, 8f * u), strokeWidth = sw, cap = StrokeCap.Round)
}

private fun DrawScope.drawSparkleDoodle(u: Float, color: Color, sw: Float) {
    val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val star = Path().apply {
        moveTo(0f, -8.5f * u)
        quadraticTo(0.8f * u, -0.8f * u, 8.5f * u, 0f)
        quadraticTo(0.8f * u, 0.8f * u, 0f, 8.5f * u)
        quadraticTo(-0.8f * u, 0.8f * u, -8.5f * u, 0f)
        quadraticTo(-0.8f * u, -0.8f * u, 0f, -8.5f * u)
        close()
    }
    drawPath(star, color = color, style = stroke)
    drawCircle(color, radius = 1.3f * u, center = Offset(7.5f * u, -7f * u))
    drawCircle(color, radius = 1.1f * u, center = Offset(-7.2f * u, 6.8f * u))
}

/**
 * Clear, refractive Liquid Glass surface using [LiquidState].
 * IMPORTANT: Never apply to a descendant of a `.liquefiable(liquidState)` using the same instance.
 */
@Composable
fun Modifier.chitLiquidGlass(
    liquidState: LiquidState?,
    shape: Shape = RoundedCornerShape(24.dp),
    frost: Dp = 8.dp,
    refraction: Float = 0.34f,
    curve: Float = 0.22f,
    edge: Float = 0.038f,
    dispersion: Float = 0.045f,
    saturation: Float = 1.20f,
    contrast: Float = 1.04f,
    baseColor: Color = Color.Unspecified,
    tintColor: Color = Color.Unspecified,
    elevation: Dp = 12.dp,
    accentGlow: Boolean = false,
): Modifier {
    val palette = LocalChitPalette.current
    val resolvedBase = if (baseColor != Color.Unspecified) {
        baseColor
    } else if (palette.isDark) {
        palette.surfaceElevated.copy(alpha = 0.44f)
    } else {
        Color.White.copy(alpha = 0.16f)
    }
    val resolvedTint = if (tintColor != Color.Unspecified) {
        tintColor
    } else if (palette.isDark) {
        palette.surfaceElevated.copy(alpha = 0.22f)
    } else {
        Color.White.copy(alpha = 0.10f)
    }
    val fallbackBg = if (palette.isDark) {
        palette.surface.copy(alpha = 0.90f)
    } else {
        Color.White.copy(alpha = 0.82f)
    }
    val shadowColor = if (accentGlow) {
        palette.accent.copy(alpha = if (palette.isDark) 0.34f else 0.26f)
    } else {
        palette.glassShadowNeutral
    }
    val rimColors = if (accentGlow) {
        listOf(
            palette.glassRimBright,
            palette.accent.copy(alpha = if (palette.isDark) 0.72f else 0.66f),
            palette.glassRimSoft,
        )
    } else {
        listOf(
            palette.glassRimBright,
            palette.glassRimSoft,
            palette.glassBorderNeutral,
        )
    }

    val base = this
        .shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = shadowColor.copy(alpha = shadowColor.alpha * 0.65f),
            spotColor = shadowColor,
        )
        .background(
            color = if (liquidState != null) resolvedBase else fallbackBg,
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
            this.tint = resolvedTint
        }
    } else {
        base
    }

    return refracted
        .border(
            width = 1.1.dp,
            brush = Brush.linearGradient(rimColors),
            shape = shape,
        )
        .specularGlassRim()
}

/**
 * Circular or pill Liquid Glass control with stronger lens curvature and chromatic edge dispersion.
 */
@Composable
fun Modifier.chitLiquidOrb(
    liquidState: LiquidState?,
    shape: Shape = CircleShape,
    accentTint: Boolean = false,
    elevation: Dp = 12.dp,
): Modifier {
    val palette = LocalChitPalette.current
    return chitLiquidGlass(
        liquidState = liquidState,
        shape = shape,
        frost = 7.dp,
        refraction = 0.38f,
        curve = 0.25f,
        edge = 0.042f,
        dispersion = 0.055f,
        saturation = 1.22f,
        contrast = 1.05f,
        baseColor = if (accentTint) {
            palette.accent.copy(alpha = if (palette.isDark) 0.44f else 0.52f)
        } else if (palette.isDark) {
            palette.surfaceElevated.copy(alpha = 0.46f)
        } else {
            Color.White.copy(alpha = 0.18f)
        },
        tintColor = if (accentTint) {
            palette.accent.copy(alpha = 0.24f)
        } else if (palette.isDark) {
            palette.surfaceElevated.copy(alpha = 0.18f)
        } else {
            Color.White.copy(alpha = 0.10f)
        },
        elevation = elevation,
        accentGlow = accentTint,
    )
}

/**
 * High-framerate translucent frosted glass for scrolling cards, pills, and bubbles.
 */
@Composable
fun Modifier.chitFrostedGlass(
    shape: Shape = RoundedCornerShape(20.dp),
    highlighted: Boolean = false,
    accentFill: Boolean = false,
    elevation: Dp = 5.dp,
    borderWidth: Dp = 1.dp,
): Modifier {
    val palette = LocalChitPalette.current
    val fillBrush = when {
        accentFill -> Brush.verticalGradient(
            listOf(
                palette.glassAccentTop,
                palette.accent.copy(alpha = if (palette.isDark) 0.88f else 0.82f),
                palette.glassAccentBottom,
            ),
        )
        highlighted -> Brush.verticalGradient(
            listOf(
                palette.glassFrostedTop,
                palette.accentMuted.copy(alpha = if (palette.isDark) 0.26f else 0.32f),
                palette.glassFrostedBottom,
            ),
        )
        else -> Brush.verticalGradient(
            listOf(
                palette.glassFrostedTop,
                palette.glassFrostedBottom,
                palette.glassFrostedTop.copy(alpha = (palette.glassFrostedTop.alpha * 0.92f).coerceIn(0f, 1f)),
            ),
        )
    }

    val borderBrush = when {
        accentFill -> Brush.linearGradient(
            listOf(
                palette.glassRimBright,
                palette.accent.copy(alpha = 0.72f),
                palette.glassBorderNeutral,
            ),
        )
        highlighted -> Brush.linearGradient(
            listOf(
                palette.glassRimBright,
                palette.accent.copy(alpha = 0.78f),
                palette.glassRimBright,
            ),
        )
        else -> Brush.linearGradient(
            listOf(
                palette.glassRimBright,
                palette.glassRimSoft,
                palette.glassBorderNeutral,
            ),
        )
    }

    val shadowColor = if (accentFill || highlighted) {
        palette.accent.copy(alpha = if (palette.isDark) 0.28f else 0.20f)
    } else {
        palette.glassShadowNeutral
    }

    return this
        .shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = shadowColor.copy(alpha = shadowColor.alpha * 0.65f),
            spotColor = shadowColor,
        )
        .clip(shape)
        .background(fillBrush, shape)
        .border(borderWidth, borderBrush, shape)
        .specularGlassRim()
}

@Composable
private fun Modifier.specularGlassRim(): Modifier {
    val palette = LocalChitPalette.current
    val rimTop = if (palette.isDark) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.55f)
    val rimMid = if (palette.isDark) Color.White.copy(alpha = 0.04f) else Color.White.copy(alpha = 0.08f)
    return drawWithCache {
        val line = 1.dp.toPx()
        val highlightBrush = Brush.verticalGradient(
            colors = listOf(
                rimTop,
                rimMid,
                Color.Transparent,
            ),
            startY = 0f,
            endY = size.height * 0.50f,
        )
        onDrawWithContent {
            drawContent()
            drawRoundRect(
                brush = highlightBrush,
                topLeft = Offset(line, line),
                size = Size((size.width - line * 2f).coerceAtLeast(0f), (size.height * 0.48f).coerceAtLeast(0f)),
                cornerRadius = CornerRadius(size.height * 0.25f),
                style = Stroke(width = line),
            )
        }
    }
}

@Composable
fun ChitGlassPanel(
    liquidState: LiquidState?,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    frost: Dp = 9.dp,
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
                        elevation = 8.dp,
                    )
                } else {
                    Modifier.chitFrostedGlass(
                        shape = CircleShape,
                        accentFill = accentTint,
                        elevation = 4.dp,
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
                elevation = if (accentTint) 12.dp else 9.dp,
            )
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

data class ChitGlassMenuAction(
    val label: String,
    val icon: ImageVector,
    val destructive: Boolean = false,
    val onClick: () -> Unit,
)

/**
 * Top-right Search + Hamburger pill that physically morphs and expands as a single
 * refractive Liquid Glass droplet surface when opened, rather than spawning an opaque popup.
 */
@Composable
fun ChitLiquidExpandingActionPill(
    liquidState: LiquidState?,
    expanded: Boolean,
    searchContentDescription: String,
    menuContentDescription: String,
    actions: List<ChitGlassMenuAction>,
    onSearchClick: () -> Unit,
    onToggleMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ChitLiquidExpandingShell(
        liquidState = liquidState,
        expanded = expanded,
        collapsedWidth = 94.dp,
        expandedWidth = 246.dp,
        expandedTitle = "Menu",
        menuContentDescription = menuContentDescription,
        actions = actions,
        onToggleMenu = onToggleMenu,
        modifier = modifier,
    ) {
        IconButton(
            onClick = onSearchClick,
            modifier = Modifier.size(42.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = searchContentDescription,
                tint = ChitTextPrimary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/**
 * Profile top-right action pill mirroring [ChitLiquidExpandingActionPill] where the leading
 * search button is replaced by a sliding Liquid Glass Public / Anonymous profile selector.
 */
@Composable
fun ChitLiquidProfileActionPill(
    liquidState: LiquidState?,
    expanded: Boolean,
    showAnonymousProfile: Boolean,
    anonymousActive: Boolean,
    menuContentDescription: String,
    actions: List<ChitGlassMenuAction>,
    onSelectMode: (Boolean) -> Unit,
    onToggleMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ChitLiquidExpandingShell(
        liquidState = liquidState,
        expanded = expanded,
        collapsedWidth = 170.dp,
        expandedWidth = 252.dp,
        expandedTitle = if (showAnonymousProfile) "Anonymous" else "Public Profile",
        menuContentDescription = menuContentDescription,
        actions = actions,
        onToggleMenu = onToggleMenu,
        modifier = modifier,
    ) {
        val segmentWidth = 54.dp
        val pillOffset by animateDpAsState(
            targetValue = if (showAnonymousProfile) segmentWidth else 0.dp,
            animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f),
            label = "profileModeSelectorOffset",
        )

        val palette = LocalChitPalette.current
        Box(
            modifier = Modifier
                .padding(start = 3.dp)
                .width(segmentWidth * 2)
                .height(36.dp)
                .clip(CircleShape)
                .background(
                    if (palette.isDark) palette.surface.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.24f),
                    CircleShape,
                ),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .offset(x = pillOffset)
                    .padding(2.dp)
                    .width(segmentWidth - 4.dp)
                    .height(32.dp)
                    .chitFrostedGlass(
                        shape = CircleShape,
                        accentFill = !showAnonymousProfile,
                        highlighted = showAnonymousProfile,
                        elevation = 3.dp,
                    )
                    .then(
                        if (showAnonymousProfile) {
                            Modifier.background(palette.scrimDark, CircleShape)
                        } else {
                            Modifier
                        },
                    ),
            )

            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .width(segmentWidth)
                        .height(36.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { onSelectMode(false) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Public",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            fontWeight = if (!showAnonymousProfile) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (!showAnonymousProfile) ChitOnAccent else ChitTextSecondary,
                        maxLines = 1,
                    )
                }

                Box(
                    modifier = Modifier
                        .width(segmentWidth)
                        .height(36.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { onSelectMode(true) },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (anonymousActive) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(if (showAnonymousProfile) ChitAccent else ChitSuccess),
                            )
                        }
                        Text(
                            text = "Anon",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.5.sp,
                                fontWeight = if (showAnonymousProfile) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (showAnonymousProfile) Color.White else ChitTextSecondary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChitLiquidExpandingShell(
    liquidState: LiquidState?,
    expanded: Boolean,
    collapsedWidth: Dp,
    expandedWidth: Dp,
    expandedTitle: String,
    menuContentDescription: String,
    actions: List<ChitGlassMenuAction>,
    onToggleMenu: () -> Unit,
    modifier: Modifier = Modifier,
    leadingControl: @Composable RowScope.() -> Unit,
) {
    val pillWidth by animateDpAsState(
        targetValue = if (expanded) expandedWidth else collapsedWidth,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 430f),
        label = "expandingGlassPillWidth",
    )
    val cornerRadius by animateDpAsState(
        targetValue = if (expanded) 24.dp else 23.dp,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f),
        label = "expandingGlassPillCorner",
    )
    val shape = RoundedCornerShape(cornerRadius)

    Column(
        modifier = modifier
            .width(pillWidth)
            .chitLiquidGlass(
                liquidState = liquidState,
                shape = shape,
                frost = if (expanded) 10.dp else 8.dp,
                refraction = if (expanded) 0.32f else 0.36f,
                curve = if (expanded) 0.20f else 0.24f,
                edge = 0.038f,
                dispersion = 0.048f,
                baseColor = if (LocalChitPalette.current.isDark) {
                    LocalChitPalette.current.surfaceElevated.copy(alpha = if (expanded) 0.72f else 0.56f)
                } else {
                    Color.White.copy(alpha = if (expanded) 0.24f else 0.16f)
                },
                elevation = if (expanded) 18.dp else 12.dp,
            )
            .clip(shape)
            .animateContentSize(
                animationSpec = spring(dampingRatio = 0.80f, stiffness = 420f),
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 3.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (expanded) {
                Text(
                    text = expandedTitle,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                    ),
                    color = ChitTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(start = 13.dp, end = 4.dp),
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!expanded) {
                    leadingControl()
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 2.dp)
                            .width(1.dp)
                            .height(18.dp)
                            .background(ChitTextPrimary.copy(alpha = 0.14f)),
                    )
                }
                IconButton(
                    onClick = onToggleMenu,
                    modifier = Modifier.size(42.dp),
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.Close else Icons.Rounded.Menu,
                        contentDescription = menuContentDescription,
                        tint = ChitTextPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(tween(180)) + expandVertically(
                animationSpec = spring(dampingRatio = 0.84f, stiffness = 460f),
            ),
            exit = fadeOut(tween(120)) + shrinkVertically(
                animationSpec = tween(140),
            ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .height(1.dp)
                        .background(LocalChitPalette.current.borderSubtle),
                )
                actions.forEach { action ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = action.onClick)
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = action.icon,
                            contentDescription = null,
                            tint = if (action.destructive) ChitDanger else ChitAccentText,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = action.label,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                            ),
                            color = if (action.destructive) ChitDanger else ChitTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
