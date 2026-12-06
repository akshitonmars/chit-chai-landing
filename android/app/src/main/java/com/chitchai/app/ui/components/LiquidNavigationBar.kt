package com.chitchai.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.input.pointer.pointerInput
import com.chitchai.app.ui.theme.ChitAccentMuted
import com.chitchai.app.ui.theme.ChitAccentText
import com.chitchai.app.ui.theme.ChitGlassEdge
import com.chitchai.app.ui.theme.ChitTextSecondary
import com.chitchai.app.ui.theme.chitGlassChrome
import com.kyant.backdrop.Backdrop
import io.github.fletchmckee.liquid.LiquidState
import io.github.fletchmckee.liquid.liquid
import kotlin.math.abs

internal enum class AppTab(
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
) {
    HOME("Stalls", Icons.Rounded.Home),
    CONCEPT("Concept", Icons.Rounded.AccountTree),
    DISCOVER("Discover", Icons.Rounded.Explore),
    ACCESS("Access", Icons.Rounded.AutoAwesome),
    PROFILE("Profile", Icons.Rounded.Person),
}

/**
 * A floating glass dock with a shader-backed liquid lens.
 *
 * The lens is one moving surface rather than a highlight painted into each tab.
 * Its spring position, stretch and refraction all settle together when a tab changes.
 */
@Composable
internal fun ChitChaiBottomBar(
    currentTab: AppTab,
    backdrop: Backdrop?,
    liquidState: LiquidState,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val currentIndex = AppTab.entries.indexOf(currentTab).coerceAtLeast(0)
    val lensIndex by animateFloatAsState(
        targetValue = currentIndex.toFloat(),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 520f),
        label = "liquidDockPosition",
    )
    val travel = abs(currentIndex.toFloat() - lensIndex).coerceIn(0f, 1f)
    val railShape = CircleShape
    val lensShape = RoundedCornerShape(22.dp)
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(76.dp)
            .shadow(
                elevation = 11.dp,
                shape = railShape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.09f),
                spotColor = Color.Black.copy(alpha = 0.13f),
            )
            .chitGlassChrome(backdrop, railShape, ChitGlassEdge.Top),
        contentAlignment = Alignment.TopStart,
    ) {
        val tabWidth = maxWidth / AppTab.entries.size
        val tabWidthPx = with(density) { tabWidth.toPx() }

        // The capsule follows the finger on a horizontal scrub and springs to a tab
        // when released. A slight stretch during travel gives the lens a fluid edge.
        Box(
            modifier = Modifier
                .offset(x = tabWidth * lensIndex + 4.dp, y = 4.dp)
                .width(tabWidth - 8.dp)
                .height(68.dp)
                .graphicsLayer {
                    scaleX = 1f + travel * 0.12f
                    scaleY = 1f + travel * 0.025f
                    translationY = -travel * 1.2.dp.toPx()
                    shape = lensShape
                    clip = false
                    shadowElevation = (1.5f + travel * 2.5f).dp.toPx()
                    ambientShadowColor = Color.Black.copy(alpha = 0.07f)
                    spotShadowColor = Color.Black.copy(alpha = 0.12f)
                }
                .liquid(liquidState) {
                    shape = lensShape
                    frost = 0.dp
                    refraction = 0.20f + 0.20f * travel
                    curve = 0.09f + 0.09f * travel
                    edge = 0.016f + 0.022f * travel
                    dispersion = 0.015f + 0.105f * travel
                    saturation = 1.12f
                    contrast = 1.02f
                    tint = Color.White.copy(alpha = 0.025f)
                }
                .liquidLensRim(),
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 4.dp)
                .selectableGroup()
                .pointerInput(tabWidthPx) {
                    detectDragGestures(
                        onDragStart = { point ->
                            val index = (point.x / tabWidthPx).toInt().coerceIn(0, AppTab.entries.lastIndex)
                            onSelectTab(AppTab.entries[index])
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val index = (change.position.x / tabWidthPx).toInt().coerceIn(0, AppTab.entries.lastIndex)
                            onSelectTab(AppTab.entries[index])
                        },
                    )
                },
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppTab.entries.forEach { tab ->
                val selected = tab == currentTab
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(
                            selected = selected,
                            role = Role.Tab,
                            onClick = {
                                if (!selected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectTab(tab)
                                }
                            },
                        )
                        .padding(vertical = 3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = if (selected) ChitAccentText else ChitTextSecondary,
                        modifier = Modifier.height(21.dp).width(21.dp),
                    )
                    Text(
                        text = tab.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 10.sp,
                        ),
                        color = if (selected) ChitAccentText else ChitTextSecondary,
                    )
                }
            }
        }
    }
}

/** Convex specular rim: intentionally restrained so the lens still reads as glass. */
private fun Modifier.liquidLensRim(): Modifier = drawWithCache {
    val stroke = 1.dp.toPx()
    val rim = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.90f),
            Color.White.copy(alpha = 0.24f),
            Color.White.copy(alpha = 0.10f),
            Color.White.copy(alpha = 0.62f),
        ),
        startY = 0f,
        endY = size.height,
    )
    val highlight = Brush.horizontalGradient(
        colors = listOf(
            Color.Transparent,
            Color.White.copy(alpha = 0.72f),
            Color.White.copy(alpha = 0.46f),
            Color.Transparent,
        ),
        startX = size.width * 0.18f,
        endX = size.width * 0.82f,
    )

    onDrawWithContent {
        drawContent()
        drawRoundRect(
            brush = rim,
            topLeft = Offset(stroke / 2f, stroke / 2f),
            size = Size(size.width - stroke, size.height - stroke),
            cornerRadius = CornerRadius((size.height - stroke) / 2f),
            style = Stroke(width = stroke),
        )
        drawLine(
            brush = highlight,
            start = Offset(size.width * 0.20f, stroke * 1.3f),
            end = Offset(size.width * 0.80f, stroke * 1.3f),
            strokeWidth = stroke,
        )
    }
}
