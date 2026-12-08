package com.chitchai.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chitchai.app.data.ChitChaiRepository
import com.chitchai.app.ui.components.ChitCard
import com.chitchai.app.ui.components.SectionEyebrow
import com.chitchai.app.ui.theme.ChitAccentText
import com.chitchai.app.ui.theme.ChitBorderSubtle
import com.chitchai.app.ui.theme.ChitOnAccent
import com.chitchai.app.ui.theme.ChitTextPrimary
import com.chitchai.app.ui.theme.ChitTextSecondary
import com.chitchai.app.ui.theme.LocalChitPalette
import com.chitchai.app.ui.theme.chitFrostedGlass
import io.github.fletchmckee.liquid.LiquidState
import kotlin.math.roundToInt

@Composable
fun DiscoverScreen(
    contentPadding: PaddingValues,
    liquidState: LiquidState? = null,
    joinedStallIds: Set<String> = emptySet(),
    onToggleJoinStall: ((String) -> Unit)? = null,
) {
    val haptic = LocalHapticFeedback.current
    var selectedStallId by rememberSaveable { mutableStateOf(ChitChaiRepository.discoverStalls.first().id) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionEyebrow(text = "Discover Stalls")
            Text(
                text = "Find conversations around you.",
                style = MaterialTheme.typography.headlineMedium,
                color = ChitTextPrimary,
            )
            Text(
                text = "Browse Social Stalls across broad city zones—never exposing exact user locations or street coordinates.",
                style = MaterialTheme.typography.bodyMedium,
                color = ChitTextSecondary,
            )
        }

        // Stylized Generalized Location Map inside a real Liquid Glass panel
        ChitCard(
            liquidState = liquidState,
            highlighted = true,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "BROAD ZONE MAP (STYLIZED)",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = ChitAccentText,
                )
                Text(
                    text = "City-level only",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChitTextSecondary,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            val palette = LocalChitPalette.current
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.surface.copy(alpha = 0.84f))
                    .border(1.dp, ChitBorderSubtle, RoundedCornerShape(16.dp)),
            ) {
                val widthPx = constraints.maxWidth.toFloat()
                val heightPx = constraints.maxHeight.toFloat()

                val gridInk = palette.textPrimary.copy(alpha = 0.06f)
                val ringInnerColor = palette.accentText.copy(alpha = 0.24f)
                val ringOuterColor = palette.accentText.copy(alpha = 0.14f)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val gridStep = 36.dp.toPx()
                    var x = gridStep
                    while (x < size.width) {
                        drawLine(
                            color = gridInk,
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = 1f,
                        )
                        x += gridStep
                    }
                    var y = gridStep
                    while (y < size.height) {
                        drawLine(
                            color = gridInk,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1f,
                        )
                        y += gridStep
                    }

                    val center = Offset(size.width * 0.5f, size.height * 0.5f)
                    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                    drawCircle(
                        color = ringInnerColor,
                        radius = size.minDimension * 0.28f,
                        center = center,
                        style = Stroke(width = 1.5f, pathEffect = dash),
                    )
                    drawCircle(
                        color = ringOuterColor,
                        radius = size.minDimension * 0.45f,
                        center = center,
                        style = Stroke(width = 1.5f, pathEffect = dash),
                    )
                }

                // Community Zone Pins
                ChitChaiRepository.discoverStalls.forEach { stall ->
                    val isSelected = stall.id == selectedStallId
                    val pinSizePx = if (isSelected) 40 else 32
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = (widthPx * stall.pinX).roundToInt() - pinSizePx,
                                    y = (heightPx * stall.pinY).roundToInt() - pinSizePx,
                                )
                            }
                            .chitFrostedGlass(
                                shape = CircleShape,
                                accentFill = isSelected,
                                elevation = if (isSelected) 7.dp else 3.dp,
                            )
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedStallId = stall.id
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = stall.name,
                                tint = if (isSelected) ChitOnAccent else ChitAccentText,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = stall.category,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = if (isSelected) ChitOnAccent else ChitTextPrimary,
                            )
                        }
                    }
                }
            }
        }

        // Synchronized Frosted Glass Stall Cards
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ChitChaiRepository.discoverStalls.forEach { stall ->
                val selected = stall.id == selectedStallId
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .chitFrostedGlass(
                            shape = RoundedCornerShape(22.dp),
                            highlighted = selected,
                            elevation = if (selected) 8.dp else 4.dp,
                        )
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedStallId = stall.id
                        }
                        .padding(16.dp),
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stall.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (selected) ChitAccentText else ChitTextPrimary,
                            )
                            Text(
                                text = stall.area,
                                style = MaterialTheme.typography.labelSmall,
                                color = ChitTextSecondary,
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stall.preview,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ChitTextSecondary,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${stall.activity} · ${stall.keeper}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = ChitTextPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            if (onToggleJoinStall != null) {
                                val isJoined = stall.id in joinedStallIds
                                Box(
                                    modifier = Modifier
                                        .chitFrostedGlass(
                                            shape = CircleShape,
                                            accentFill = isJoined,
                                            elevation = if (isJoined) 4.dp else 2.dp,
                                        )
                                        .clip(CircleShape)
                                        .clickable { onToggleJoinStall(stall.id) }
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = if (isJoined) "Joined" else "Join",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isJoined) ChitOnAccent else ChitAccentText,
                                    )
                                }
                            } else {
                                Text(
                                    text = "${stall.branches} Sub-Stalls · ${stall.keeper}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChitTextSecondary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
