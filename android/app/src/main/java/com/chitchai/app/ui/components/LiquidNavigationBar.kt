package com.chitchai.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chitchai.app.data.ProfileMediaSlot
import com.chitchai.app.data.UserProfile
import com.chitchai.app.data.rememberProfileSlotBitmap
import com.chitchai.app.ui.theme.ChitAccent
import com.chitchai.app.ui.theme.ChitAccentText
import com.chitchai.app.ui.theme.ChitOnAccent
import com.chitchai.app.ui.theme.ChitTextSecondary
import com.chitchai.app.ui.theme.LocalChitPalette
import io.github.fletchmckee.liquid.LiquidState
import io.github.fletchmckee.liquid.liquid
import kotlin.math.abs

internal enum class AppTab(
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
) {
    CHAT("Chat", Icons.Rounded.ChatBubbleOutline),
    STALLS("Stalls", Icons.Rounded.Storefront),
    DISCOVER("Discover", Icons.Rounded.Explore),
}

/**
 * Three destinations in one refractive liquid rail, with Profile as its own glass orb.
 * Tab icons and labels render crisply above the sliding liquid lens while the lens refracts
 * everything scrolling behind the bar, with symmetric 5dp padding on all edges.
 */
@Composable
internal fun ChitChaiBottomBar(
    currentTab: AppTab,
    profileIsOpen: Boolean,
    liquidState: LiquidState,
    unreadChatCount: Int = 0,
    profile: UserProfile? = null,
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
        val palette = LocalChitPalette.current
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .height(64.dp)
                .shadow(
                    elevation = 14.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = palette.glassShadowNeutral.copy(alpha = palette.glassShadowNeutral.alpha * 0.65f),
                    spotColor = palette.glassShadowNeutral,
                )
                .background(
                    if (palette.isDark) palette.surfaceElevated.copy(alpha = 0.56f) else Color.White.copy(alpha = 0.22f),
                    CircleShape,
                )
                .liquid(liquidState) {
                    shape = CircleShape
                    frost = 12.dp
                    refraction = 0.20f
                    curve = 0.14f
                    edge = 0.028f
                    dispersion = 0.025f
                    saturation = 1.16f
                    tint = if (palette.isDark) palette.surfaceElevated.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.12f)
                }
                .border(
                    brush = Brush.linearGradient(
                        listOf(
                            palette.glassRimBright,
                            palette.glassRimSoft,
                            palette.glassBorderNeutral,
                        ),
                    ),
                    width = 1.dp,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.TopStart,
        ) {
            val innerPad = 5.dp
            val slotWidth = (maxWidth - innerPad * 2) / AppTab.entries.size
            val lensHeight = 64.dp - innerPad * 2
            val slotWidthPx = with(density) { slotWidth.toPx() }

            // Sliding Liquid Glass Lens refracting everything behind the bar,
            // symmetrically inset by innerPad (5dp) on top, bottom, left, and right.
            Box(
                modifier = Modifier
                    .offset(
                        x = innerPad + slotWidth * lensIndex,
                        y = innerPad,
                    )
                    .width(slotWidth)
                    .height(lensHeight)
                    .graphicsLayer {
                        alpha = lensVisibility
                        scaleX = 1f + lensTravel * 0.08f
                        scaleY = 1f + lensTravel * 0.03f
                        translationY = -lensTravel * 1.2.dp.toPx()
                        shape = CircleShape
                        clip = false
                        shadowElevation = (2.5f + lensTravel * 2f).dp.toPx()
                        ambientShadowColor = palette.glassShadowNeutral.copy(alpha = palette.glassShadowNeutral.alpha * 0.65f)
                        spotShadowColor = palette.glassShadowNeutral
                    }
                    .background(
                        if (palette.isDark) palette.surfaceElevated.copy(alpha = 0.36f) else Color.White.copy(alpha = 0.14f),
                        CircleShape,
                    )
                    .liquid(liquidState) {
                        shape = CircleShape
                        frost = 0.dp
                        refraction = 0.38f + 0.12f * lensTravel
                        curve = 0.22f + 0.07f * lensTravel
                        edge = 0.032f + 0.018f * lensTravel
                        dispersion = 0.045f + 0.06f * lensTravel
                        saturation = 1.18f
                        contrast = 1.04f
                        tint = palette.accent.copy(alpha = if (palette.isDark) 0.12f else 0.06f)
                    }
                    .liquidLensHighlight(),
            )

            // Crisp, un-distorted tab icons and labels above the lens.
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPad)
                    .selectableGroup()
                    .pointerInput(slotWidthPx) {
                        detectDragGestures(
                            onDragStart = { point ->
                                val index = (point.x / slotWidthPx).toInt().coerceIn(0, AppTab.entries.lastIndex)
                                onSelectTab(AppTab.entries[index])
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val index = (change.position.x / slotWidthPx).toInt().coerceIn(0, AppTab.entries.lastIndex)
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
                                        .border(1.dp, palette.background, CircleShape)
                                        .padding(horizontal = 4.dp, vertical = 0.5.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = if (unreadChatCount > 99) "99+" else unreadChatCount.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = ChitOnAccent,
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

        val profilePhotoBitmap = rememberProfileSlotBitmap(
            userId = profile?.id.orEmpty(),
            slot = ProfileMediaSlot.PUBLIC_AVATAR,
            remoteUrl = profile?.avatarUrl.orEmpty(),
        )
        val innerPhotoRingColor = if (profileIsOpen) {
            ChitAccent
        } else if (palette.isDark) {
            Color.White.copy(alpha = 0.42f)
        } else {
            Color.White.copy(alpha = 0.92f)
        }
        val innerPhotoRingWidth = if (profileIsOpen) 2.dp else 1.2.dp

        Box(
            modifier = Modifier
                .size(56.dp)
                .shadow(
                    elevation = if (profileIsOpen) 15.dp else 11.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = palette.glassShadowNeutral.copy(alpha = palette.glassShadowNeutral.alpha * 0.65f),
                    spotColor = palette.glassShadowNeutral,
                )
                .background(
                    if (palette.isDark) palette.surfaceElevated.copy(alpha = 0.56f) else Color.White.copy(alpha = 0.20f),
                    CircleShape,
                )
                .liquid(liquidState) {
                    shape = CircleShape
                    frost = 9.dp
                    refraction = 0.34f
                    curve = 0.24f
                    edge = 0.040f
                    dispersion = 0.055f
                    saturation = 1.18f
                    tint = if (profileIsOpen) {
                        palette.accent.copy(alpha = 0.16f)
                    } else if (palette.isDark) {
                        palette.surfaceElevated.copy(alpha = 0.18f)
                    } else {
                        Color.White.copy(alpha = 0.10f)
                    }
                }
                .border(1.dp, palette.glassBorderNeutral, CircleShape)
                .clip(CircleShape)
                .clickable {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenProfile()
                },
            contentAlignment = Alignment.Center,
        ) {
            if (profilePhotoBitmap != null) {
                val imageBitmap = remember(profilePhotoBitmap) { profilePhotoBitmap.asImageBitmap() }
                Image(
                    bitmap = imageBitmap,
                    contentDescription = "Profile",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .border(innerPhotoRingWidth, innerPhotoRingColor, CircleShape),
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = "Profile",
                    tint = if (profileIsOpen) ChitAccentText else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun Modifier.liquidLensHighlight(): Modifier {
    val palette = LocalChitPalette.current
    val rimBright = palette.glassRimBright
    val rimSoft = palette.glassRimSoft
    val rimBorder = palette.glassBorderNeutral
    val highlightLineColor = if (palette.isDark) Color.White.copy(alpha = 0.32f) else Color.White.copy(alpha = 0.80f)
    return drawWithCache {
        val line = 1.dp.toPx()
        val rim = Brush.verticalGradient(
            colors = listOf(
                rimBright,
                rimSoft,
                rimSoft.copy(alpha = rimSoft.alpha * 0.45f),
                rimBorder,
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
                color = highlightLineColor,
                start = Offset(size.width * 0.22f, line * 1.4f),
                end = Offset(size.width * 0.78f, line * 1.4f),
                strokeWidth = line,
            )
        }
    }
}
