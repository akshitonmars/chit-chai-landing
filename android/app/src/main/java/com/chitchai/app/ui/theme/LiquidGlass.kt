package com.chitchai.app.ui.theme

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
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
 * Ambient luminous canvas with defined golden chai and cool glacier-sky light ribbons
 * so refractive Liquid Glass chrome visibly bends light and color.
 */
@Composable
fun ChitAmbientBackdrop(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFCF9F0),
                        Color(0xFFF2F6FC),
                        Color(0xFFFAF6EB),
                    ),
                ),
            ),
    ) {
        // Warm chai-gold upper bloom
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 34.dp, y = (-26).dp)
                .size(310.dp)
                .background(
                    Brush.radialGradient(
                        listOf(
                            Color(0x88FFD35A),
                            Color(0x36FFCC00),
                            Color.Transparent,
                        ),
                    ),
                    CircleShape,
                ),
        )
        // Cool sea-glass left mid orb
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = (-68).dp, y = (-50).dp)
                .size(280.dp)
                .background(
                    Brush.radialGradient(
                        listOf(
                            Color(0x5282BCE3),
                            Color(0x1E74B3DB),
                            Color.Transparent,
                        ),
                    ),
                    CircleShape,
                ),
        )
        // Warm honey lower-right bloom
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 24.dp, y = 26.dp)
                .size(290.dp)
                .background(
                    Brush.radialGradient(
                        listOf(
                            Color(0x66FFDC73),
                            Color(0x22FFD24C),
                            Color.Transparent,
                        ),
                    ),
                    CircleShape,
                ),
        )
        // Soft slate-blue lower-left depth field
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-30).dp, y = (-40).dp)
                .size(240.dp)
                .background(
                    Brush.radialGradient(
                        listOf(
                            Color(0x429CC2EA),
                            Color(0x169CC2EA),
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
                color = ChitAccentText.copy(alpha = 0.055f),
                style = Stroke(width = 1.6.dp.toPx()),
            )
            drawPath(
                path = curve2,
                color = Color(0xFF5A8BB0).copy(alpha = 0.06f),
                style = Stroke(width = 1.6.dp.toPx()),
            )
        }
    }
}

/**
 * Simple, light Chit Chai conversation wallpaper with airy gradients and delicate
 * botanical/wave geometry so messages stay crisp and glass chrome refracts subtle detail.
 */
@Composable
fun ChitConversationWallpaper(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFFDFBF5),
                        Color(0xFFF6F8FC),
                        Color(0xFFFCF9F0),
                    ),
                ),
            ),
    ) {
        // Soft light orbs
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = (-50).dp, y = 40.dp)
                .size(240.dp)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0x4AFFDF78), Color.Transparent),
                    ),
                    CircleShape,
                ),
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = 60.dp, y = (-30).dp)
                .size(250.dp)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0x388DC2E6), Color.Transparent),
                    ),
                    CircleShape,
                ),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(x = (-20).dp, y = 40.dp)
                .size(280.dp)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0x45FFE38A), Color.Transparent),
                    ),
                    CircleShape,
                ),
        )

        // Subtle repeating light motif (fine dots + soft wave rings)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val spacing = 36.dp.toPx()
            val dotRadius = 1.25.dp.toPx()
            val dotColor = ChitAccentText.copy(alpha = 0.065f)
            val altDotColor = Color(0xFF5D89AD).copy(alpha = 0.06f)

            var row = 0
            var y = spacing * 0.5f
            while (y < size.height) {
                var col = 0
                var x = if (row % 2 == 0) spacing * 0.5f else spacing
                while (x < size.width) {
                    drawCircle(
                        color = if ((row + col) % 3 == 0) altDotColor else dotColor,
                        radius = dotRadius,
                        center = Offset(x, y),
                    )
                    x += spacing
                    col++
                }
                y += spacing
                row++
            }

            // Delicate light sweeping lines
            val wave1 = Path().apply {
                moveTo(0f, size.height * 0.30f)
                cubicTo(
                    size.width * 0.35f,
                    size.height * 0.22f,
                    size.width * 0.65f,
                    size.height * 0.38f,
                    size.width,
                    size.height * 0.28f,
                )
            }
            val wave2 = Path().apply {
                moveTo(0f, size.height * 0.68f)
                cubicTo(
                    size.width * 0.30f,
                    size.height * 0.76f,
                    size.width * 0.72f,
                    size.height * 0.58f,
                    size.width,
                    size.height * 0.66f,
                )
            }
            drawPath(wave1, color = ChitAccentText.copy(alpha = 0.055f), style = Stroke(1.3.dp.toPx()))
            drawPath(wave2, color = Color(0xFF5D89AD).copy(alpha = 0.055f), style = Stroke(1.3.dp.toPx()))
        }
    }
}

/**
 * Clear, refractive Liquid Glass surface using [LiquidState].
 * IMPORTANT: Never apply to a descendant of a `.liquefiable(liquidState)` using the same instance.
 */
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
    baseColor: Color = Color.White.copy(alpha = 0.16f),
    tintColor: Color = Color.White.copy(alpha = 0.10f),
    elevation: Dp = 12.dp,
    accentGlow: Boolean = false,
): Modifier {
    val shadowColor = if (accentGlow) {
        ChitAccent.copy(alpha = 0.26f)
    } else {
        Color.Black.copy(alpha = 0.14f)
    }
    val rimColors = if (accentGlow) {
        listOf(
            Color.White.copy(alpha = 0.98f),
            Color(0xAAFFE066),
            Color.White.copy(alpha = 0.78f),
        )
    } else {
        listOf(
            Color.White.copy(alpha = 0.98f),
            Color.White.copy(alpha = 0.26f),
            Color.White.copy(alpha = 0.80f),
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
            color = if (liquidState != null) baseColor else Color.White.copy(alpha = 0.82f),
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
            width = 1.1.dp,
            brush = Brush.linearGradient(rimColors),
            shape = shape,
        )
        .specularGlassRim()
}

/**
 * Circular or pill Liquid Glass control with stronger lens curvature and chromatic edge dispersion.
 */
fun Modifier.chitLiquidOrb(
    liquidState: LiquidState?,
    shape: Shape = CircleShape,
    accentTint: Boolean = false,
    elevation: Dp = 12.dp,
): Modifier = chitLiquidGlass(
    liquidState = liquidState,
    shape = shape,
    frost = 7.dp,
    refraction = 0.38f,
    curve = 0.25f,
    edge = 0.042f,
    dispersion = 0.055f,
    saturation = 1.22f,
    contrast = 1.05f,
    baseColor = if (accentTint) Color(0x82FFCC00) else Color.White.copy(alpha = 0.18f),
    tintColor = if (accentTint) ChitAccent.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.10f),
    elevation = elevation,
    accentGlow = accentTint,
)

/**
 * High-framerate translucent frosted glass for scrolling cards, pills, and bubbles.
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
                Color(0xDCFFE169),
                Color(0xC8FFCC00),
                Color(0xD6FFD94A),
            ),
        )
        highlighted -> Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.74f),
                Color(0xB8FFF8DE),
                Color.White.copy(alpha = 0.66f),
            ),
        )
        else -> Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.66f),
                Color.White.copy(alpha = 0.44f),
                Color.White.copy(alpha = 0.58f),
            ),
        )
    }

    val borderBrush = when {
        accentFill -> Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.96f),
                Color(0xB3FFCC00),
                Color.White.copy(alpha = 0.74f),
            ),
        )
        highlighted -> Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.98f),
                ChitAccent.copy(alpha = 0.78f),
                Color.White.copy(alpha = 0.84f),
            ),
        )
        else -> Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.96f),
                Color.White.copy(alpha = 0.34f),
                Color.White.copy(alpha = 0.76f),
            ),
        )
    }

    val shadowColor = if (accentFill || highlighted) {
        ChitAccent.copy(alpha = 0.20f)
    } else {
        Color.Black.copy(alpha = 0.09f)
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

private fun Modifier.specularGlassRim(): Modifier = drawWithCache {
    val line = 1.dp.toPx()
    val highlightBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.55f),
            Color.White.copy(alpha = 0.08f),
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
    val pillWidth by animateDpAsState(
        targetValue = if (expanded) 242.dp else 94.dp,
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
                baseColor = Color.White.copy(alpha = if (expanded) 0.22f else 0.16f),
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
                    text = "Menu",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                    ),
                    color = ChitTextSecondary,
                    modifier = Modifier.padding(start = 13.dp),
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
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
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(18.dp)
                        .background(ChitTextPrimary.copy(alpha = 0.14f)),
                )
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
                        .background(Color.White.copy(alpha = 0.56f)),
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
                            tint = ChitAccentText,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = action.label,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                            ),
                            color = ChitTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
