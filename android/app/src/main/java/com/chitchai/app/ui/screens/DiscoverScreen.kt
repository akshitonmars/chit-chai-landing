package com.chitchai.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.Surface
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
import com.chitchai.app.ui.theme.ChitAccent
import com.chitchai.app.ui.theme.ChitAccentText
import com.chitchai.app.ui.theme.ChitBackground
import com.chitchai.app.ui.theme.ChitBorderStrong
import com.chitchai.app.ui.theme.ChitBorderSubtle
import com.chitchai.app.ui.theme.ChitSuccess
import com.chitchai.app.ui.theme.ChitSurface
import com.chitchai.app.ui.theme.ChitTextPrimary
import com.chitchai.app.ui.theme.ChitTextSecondary
import kotlin.math.roundToInt

@Composable
fun DiscoverScreen(
    contentPadding: PaddingValues,
) {
    val haptic = LocalHapticFeedback.current
    var selectedStallId by rememberSaveable { mutableStateOf(ChitChaiRepository.discoverStalls.first().id) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = 20.dp, vertical = 20.dp),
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

        // Stylized Generalized Location Map
        ChitCard(borderColor = ChitBorderStrong) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "BROAD ZONE MAP (STYLIZED)",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChitAccentText,
                )
                Text(
                    text = "City-level only",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChitTextSecondary,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ChitBackground)
                    .border(1.dp, ChitBorderSubtle, RoundedCornerShape(14.dp)),
            ) {
                val widthPx = constraints.maxWidth.toFloat()
                val heightPx = constraints.maxHeight.toFloat()

                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Subtle grid lines for light map canvas
                    val gridStep = 36.dp.toPx()
                    var x = gridStep
                    while (x < size.width) {
                        drawLine(
                            color = ChitTextPrimary.copy(alpha = 0.06f),
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = 1f,
                        )
                        x += gridStep
                    }
                    var y = gridStep
                    while (y < size.height) {
                        drawLine(
                            color = ChitTextPrimary.copy(alpha = 0.06f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1f,
                        )
                        y += gridStep
                    }

                    // Broad proximity rings (conceptual only)
                    val center = Offset(size.width * 0.5f, size.height * 0.5f)
                    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                    drawCircle(
                        color = ChitAccentText.copy(alpha = 0.22f),
                        radius = size.minDimension * 0.28f,
                        center = center,
                        style = Stroke(width = 1.5f, pathEffect = dash),
                    )
                    drawCircle(
                        color = ChitAccentText.copy(alpha = 0.14f),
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
                            .clip(CircleShape)
                            .background(if (isSelected) ChitAccent else ChitSurface)
                            .border(
                                width = 1.5.dp,
                                color = if (isSelected) ChitTextPrimary else ChitBorderStrong,
                                shape = CircleShape,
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
                                tint = if (isSelected) ChitTextPrimary else ChitAccentText,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = stall.category,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = ChitTextPrimary,
                            )
                        }
                    }
                }
            }
        }

        // Synchronized Stall Cards
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ChitChaiRepository.discoverStalls.forEach { stall ->
                val selected = stall.id == selectedStallId
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedStallId = stall.id
                        },
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) ChitSurface else ChitBackground,
                    border = BorderStroke(
                        1.dp,
                        if (selected) ChitAccent else ChitBorderSubtle,
                    ),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(ChitSuccess),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stall.activity,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChitTextPrimary,
                                )
                            }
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
