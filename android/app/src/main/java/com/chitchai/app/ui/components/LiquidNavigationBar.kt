package com.chitchai.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chitchai.app.ui.theme.ChitAccent
import com.chitchai.app.ui.theme.ChitAccentText
import com.chitchai.app.ui.theme.ChitTextPrimary
import com.chitchai.app.ui.theme.ChitTextSecondary
import io.github.fletchmckee.liquid.LiquidState
import io.github.fletchmckee.liquid.liquid
import kotlin.math.abs

internal enum class AppTab(
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
) {
    CHAT("Chat", Icons.Rounded.ChatBubbleOutline),
    STALLS("Stalls", Icons.Rounded.Home),
    DISCOVER("Discover", Icons.Rounded.Explore),
}

/** Three destinations in one liquid rail, with Profile as its own glass button. */
@Composable
internal fun ChitChaiBottomBar(
    currentTab: AppTab,
    profileIsOpen: Boolean,
    liquidState: LiquidState,
    unreadChatCount: Int = 0,
    onSelectTab: (AppTab) -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val currentIndex = AppTab.entries.indexOf(currentTab).coerceAtLeast(0)
    val lensIndex by animateFloatAsState(
        targetValue = currentIndex.toFloat(),
        animationSpec = spring(dampingRatio = 0.76f, stiffness = 480f),
        label = "chitLiquidDockPosition",
    )
    val lensVisibility by animateFloatAsState(
        targetValue = if (profileIsOpen) 0f else 1f,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = 420f),
        label = "chitLiquidDockVisibility",
    )
    val lensTravel = if (profileIsOpen) 0f else abs(currentIndex.toFloat() - lensIndex).coerceIn(0f, 1f)
    val density = LocalDensity.current

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .height(64.dp)
                .shadow(
                    elevation = 12.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.10f),
                    spotColor = Color.Black.copy(alpha = 0.15f),
                )
                .background(Color.White.copy(alpha = 0.28f), CircleShape)
                .liquid(liquidState) {
                    shape = CircleShape
                    frost = 15.dp
                    refraction = 0.16f
                    curve = 0.12f
                    edge = 0.025f
                    dispersion = 0.018f
                    saturation = 1.10f
                    tint = Color.White.copy(alpha = 0.13f)
                }
                .border(
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.92f),
                            Color.White.copy(alpha = 0.30f),
                            Color.White.copy(alpha = 0.66f),
                        ),
                    ),
                    width = 1.dp,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.CenterStart,
        ) {
            val tabWidth = maxWidth / AppTab.entries.size
            val tabWidthPx = with(density) { (maxWidth - 8.dp).toPx() / AppTab.entries.size }

            Box(
                modifier = Modifier
                    .offset(x = tabWidth * lensIndex + 4.dp, y = 4.dp)
                    .width(tabWidth - 8.dp)
                    .height(56.dp)
                    .graphicsLayer {
                        alpha = lensVisibility
                        scaleX = 1f + lensTravel * 0.10f
                        scaleY = 1f + lensTravel * 0.025f
                        translationY = -lensTravel * 1.4.dp.toPx()
                        shape = CircleShape
                        clip = false
                        shadowElevation = (2f + lensTravel * 2f).dp.toPx()
                        ambientShadowColor = Color.Black.copy(alpha = 0.08f)
                        spotShadowColor = Color.Black.copy(alpha = 0.15f)
                    }
                    .background(Color.White.copy(alpha = 0.11f), CircleShape)
                    .liquid(liquidState) {
                        shape = CircleShape
                        frost = 0.dp
                        refraction = 0.38f + 0.13f * lensTravel
                        curve = 0.19f + 0.07f * lensTravel
                        edge = 0.028f + 0.018f * lensTravel
                        dispersion = 0.045f + 0.08f * lensTravel
                        saturation = 1.18f
                        contrast = 1.04f
                        tint = ChitAccent.copy(alpha = 0.045f)
                    }
                    .liquidLensHighlight(),
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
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
                    val selected = !profileIsOpen && tab == currentTab
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .selectable(
                                selected = selected,
                                role = Role.Tab,
                                onClick = {
                                    if (!selected) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectTab(tab)
                                    }
                                },
                            )
                            .padding(vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = if (selected) ChitAccentText else ChitTextSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                            if (tab == AppTab.CHAT && unreadChatCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .offset(x = 7.dp, y = (-3).dp)
                                        .clip(CircleShape)
                                        .background(ChitAccent)
                                        .border(1.dp, Color.White, CircleShape)
                                        .padding(horizontal = 4.dp, vertical = 0.5.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = if (unreadChatCount > 99) "99+" else unreadChatCount.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = ChitTextPrimary,
                                    )
                                }
                            }
                        }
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

        Box(
            modifier = Modifier
                .size(56.dp)
                .shadow(
                    elevation = if (profileIsOpen) 15.dp else 10.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.10f),
                    spotColor = Color.Black.copy(alpha = 0.16f),
                )
                .background(Color.White.copy(alpha = 0.30f), CircleShape)
                .liquid(liquidState) {
                    shape = CircleShape
                    frost = 13.dp
                    refraction = 0.28f
                    curve = 0.20f
                    edge = 0.034f
                    dispersion = 0.045f
                    saturation = 1.12f
                    tint = if (profileIsOpen) ChitAccent.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.10f)
                }
                .border(1.dp, Color.White.copy(alpha = 0.84f), CircleShape)
                .clickable {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenProfile()
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = "Profile",
                tint = if (profileIsOpen) ChitAccentText else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(23.dp),
            )
        }
    }
}

private fun Modifier.liquidLensHighlight(): Modifier = drawWithCache {
    val line = 1.dp.toPx()
    val rim = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.94f),
            Color.White.copy(alpha = 0.18f),
            Color.White.copy(alpha = 0.07f),
            Color.White.copy(alpha = 0.70f),
        ),
    )
    onDrawWithContent {
        drawContent()
        drawRoundRect(
            brush = rim,
            topLeft = Offset(line / 2f, line / 2f),
            size = Size(size.width - line, size.height - line),
            cornerRadius = CornerRadius(size.height / 2f),
            style = Stroke(width = line),
        )
        drawLine(
            color = Color.White.copy(alpha = 0.72f),
            start = Offset(size.width * 0.24f, line * 1.3f),
            end = Offset(size.width * 0.76f, line * 1.3f),
            strokeWidth = line,
        )
    }
}
