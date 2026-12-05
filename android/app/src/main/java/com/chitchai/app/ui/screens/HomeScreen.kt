package com.chitchai.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chitchai.app.data.ChitChaiRepository
import com.chitchai.app.ui.components.ChitCard
import com.chitchai.app.ui.components.SectionEyebrow
import com.chitchai.app.ui.theme.ChitAccent
import com.chitchai.app.ui.theme.ChitAccentMuted
import com.chitchai.app.ui.theme.ChitAccentText
import com.chitchai.app.ui.theme.ChitBackground
import com.chitchai.app.ui.theme.ChitBorderStrong
import com.chitchai.app.ui.theme.ChitBorderSubtle
import com.chitchai.app.ui.theme.ChitDanger
import com.chitchai.app.ui.theme.ChitSuccess
import com.chitchai.app.ui.theme.ChitSurface
import com.chitchai.app.ui.theme.ChitSurfaceElevated
import com.chitchai.app.ui.theme.ChitTextPrimary
import com.chitchai.app.ui.theme.ChitTextSecondary

@Composable
fun HomeScreen(
    contentPadding: PaddingValues,
    onNavigateToConcept: () -> Unit,
    onNavigateToEarlyAccess: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    var selectedBranchId by rememberSaveable { mutableStateOf(ChitChaiRepository.heroBranches.first().id) }
    val activeBranch = ChitChaiRepository.heroBranches.firstOrNull { it.id == selectedBranchId }
        ?: ChitChaiRepository.heroBranches.first()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        // Hero Header
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SectionEyebrow(text = "Chit Chai · Talk")

            Text(
                text = "Good conversations deserve better spaces.",
                style = MaterialTheme.typography.headlineLarge,
                color = ChitTextPrimary,
            )

            Text(
                text = "From private conversations to growing communities, Chit Chai gives every group a space to connect, branch out and belong.",
                style = MaterialTheme.typography.bodyLarge,
                color = ChitTextSecondary,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNavigateToEarlyAccess()
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ChitAccent,
                        contentColor = ChitTextPrimary,
                    ),
                    contentPadding = PaddingValues(vertical = 14.dp, horizontal = 12.dp),
                ) {
                    Text(
                        text = "Get Early Access",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                        ),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                }

                OutlinedButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNavigateToConcept()
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ChitBorderStrong),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ChitTextPrimary),
                    contentPadding = PaddingValues(vertical = 14.dp, horizontal = 12.dp),
                ) {
                    Text(
                        text = "Discover Concept",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                        ),
                    )
                }
            }
        }

        // Interactive Social Stall Preview
        ChitCard(
            borderColor = ChitBorderStrong,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SOCIAL STALL WORKSPACE",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChitAccentText,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = activeBranch.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = ChitTextPrimary,
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(ChitBackground)
                        .border(1.dp, ChitBorderSubtle, CircleShape)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(ChitSuccess),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${activeBranch.activeNow} live",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChitTextPrimary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = activeBranch.topic,
                style = MaterialTheme.typography.bodyMedium,
                color = ChitTextSecondary,
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Branch switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ChitChaiRepository.heroBranches.forEach { branch ->
                    val selected = branch.id == activeBranch.id
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) ChitAccentMuted else ChitBackground,
                        border = BorderStroke(
                            1.dp,
                            if (selected) ChitAccent else ChitBorderSubtle,
                        ),
                        modifier = Modifier.clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedBranchId = branch.id
                        },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountTree,
                                contentDescription = null,
                                tint = if (selected) ChitAccentText else ChitTextSecondary,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = branch.branchPath,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (selected) ChitTextPrimary else ChitTextSecondary,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = ChitBorderSubtle)
            Spacer(modifier = Modifier.height(12.dp))

            // Messages list for active branch
            AnimatedContent(
                targetState = activeBranch,
                label = "branchMessages",
            ) { branch ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    branch.messages.forEach { msg ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ChitBackground)
                                .border(1.dp, ChitBorderSubtle, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = msg.author,
                                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp),
                                        color = ChitTextPrimary,
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = msg.handle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (msg.anonymous) ChitAccentText else ChitTextSecondary,
                                    )
                                    if (msg.role == "Keeper") {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(ChitAccentMuted)
                                                .padding(horizontal = 5.dp, vertical = 1.dp),
                                        ) {
                                            Text(
                                                text = "Keeper",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = ChitAccentText,
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = msg.time,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChitTextSecondary,
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ChitTextPrimary.copy(alpha = 0.9f),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Active members bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Rounded.People,
                    contentDescription = null,
                    tint = ChitTextSecondary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${activeBranch.membersCount} members in ${activeBranch.name}",
                    style = MaterialTheme.typography.labelMedium,
                    color = ChitTextSecondary,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ChitChaiRepository.heroMembers.forEach { member ->
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(ChitSurfaceElevated)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (member.anonymous) ChitAccent else ChitSuccess),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${member.name} · ${member.role}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChitTextPrimary,
                        )
                    }
                }
            }
        }

        // The Problem Section
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionEyebrow(text = "The Problem")
            Text(
                text = "Groups grow. Conversations get lost.",
                style = MaterialTheme.typography.headlineMedium,
                color = ChitTextPrimary,
            )
            Text(
                text = "Traditional single-thread group chats break past a few dozen people. Route plans, classifieds, and niche help drown in one noisy feed.",
                style = MaterialTheme.typography.bodyMedium,
                color = ChitTextSecondary,
            )

            // Noisy legacy chat card
            ChitCard(
                borderColor = ChitDanger.copy(alpha = 0.35f),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = ChitDanger,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Traditional Group Chat · 418 unread",
                        style = MaterialTheme.typography.titleMedium,
                        color = ChitDanger,
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChitChaiRepository.overcrowdedNoise.forEach { noise ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(ChitBackground)
                                .padding(10.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(ChitDanger.copy(alpha = 0.16f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = noise.tag,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = ChitDanger,
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = noise.sender,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChitTextSecondary,
                                )
                                Text(
                                    text = noise.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ChitTextPrimary.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }
                }
            }

            // Clean Chit Chai way card
            ChitCard(
                borderColor = ChitAccent.copy(alpha = 0.7f),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.ChatBubbleOutline,
                        contentDescription = null,
                        tint = ChitAccentText,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Chit Chai Stalls · Branched clarity",
                        style = MaterialTheme.typography.titleMedium,
                        color = ChitAccentText,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Every growing Stall branches into dedicated Sub-Stalls so regional meetups, builds, and marketplace swaps stay organized—without splitting your community.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ChitTextPrimary,
                )
            }
        }
    }
}
