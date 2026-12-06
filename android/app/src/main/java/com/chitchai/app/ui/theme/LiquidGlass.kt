package com.chitchai.app.ui.theme

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight

/** Glass is reserved for floating app chrome; content itself stays opaque. */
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
