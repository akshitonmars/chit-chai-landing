package com.chitchai.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.HorizontalDivider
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
import com.chitchai.app.ui.theme.ChitSurface
import com.chitchai.app.ui.theme.ChitTextPrimary
import com.chitchai.app.ui.theme.ChitTextSecondary

@Composable
fun ConceptScreen(
    contentPadding: PaddingValues,
) {
    val haptic = LocalHapticFeedback.current
    val allNodes = listOf(ChitChaiRepository.rootTreeNode) + ChitChaiRepository.childTreeNodes
    var selectedNodeId by rememberSaveable { mutableStateOf(ChitChaiRepository.rootTreeNode.id) }
    val selectedNode = allNodes.firstOrNull { it.id == selectedNodeId } ?: ChitChaiRepository.rootTreeNode

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionEyebrow(text = "The Core Concept")
            Text(
                text = "One community. Multiple spaces.",
                style = MaterialTheme.typography.headlineMedium,
                color = ChitTextPrimary,
            )
            Text(
                text = "Chit Chai is the GitHub of Social Groups—organizing conversations from private 1-on-1 chats up to branchable public communities.",
                style = MaterialTheme.typography.bodyMedium,
                color = ChitTextSecondary,
            )
        }

        // Four Primitives
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ChitChaiRepository.conceptPrimitives.forEach { item ->
                ChitCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = ChitTextPrimary,
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(ChitAccentMuted)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = item.badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = ChitAccentText,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.labelMedium,
                        color = ChitAccentText,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = item.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChitTextSecondary,
                    )
                }
            }
        }

        // Interactive Stall Hierarchy Tree
        ChitCard(borderColor = ChitBorderStrong) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.AccountTree,
                    contentDescription = null,
                    tint = ChitAccentText,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Interactive Stall Architecture",
                    style = MaterialTheme.typography.titleMedium,
                    color = ChitTextPrimary,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Tap any Stall or Sub-Stall branch to inspect its structure.",
                style = MaterialTheme.typography.bodyMedium,
                color = ChitTextSecondary,
            )
            Spacer(modifier = Modifier.height(14.dp))

            // Root node
            TreeNodeRow(
                prefix = "● ",
                title = ChitChaiRepository.rootTreeNode.name,
                subtitle = "${ChitChaiRepository.rootTreeNode.type} · ${ChitChaiRepository.rootTreeNode.members} members",
                selected = selectedNodeId == ChitChaiRepository.rootTreeNode.id,
                isChild = false,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    selectedNodeId = ChitChaiRepository.rootTreeNode.id
                },
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Child branches
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ChitChaiRepository.childTreeNodes.forEachIndexed { idx, child ->
                    val prefix = if (idx == ChitChaiRepository.childTreeNodes.lastIndex) "└── " else "├── "
                    TreeNodeRow(
                        prefix = prefix,
                        title = child.name,
                        subtitle = "${child.scope} · ${child.members} members",
                        selected = selectedNodeId == child.id,
                        isChild = true,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedNodeId = child.id
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = ChitBorderSubtle)
            Spacer(modifier = Modifier.height(14.dp))

            AnimatedContent(targetState = selectedNode, label = "treeInspector") { node ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = node.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = ChitTextPrimary,
                        )
                        Text(
                            text = "${node.keepers} Keepers",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChitAccentText,
                        )
                    }
                    Text(
                        text = node.scope,
                        style = MaterialTheme.typography.labelMedium,
                        color = ChitTextSecondary,
                    )
                    Text(
                        text = node.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChitTextPrimary.copy(alpha = 0.9f),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    node.highlights.forEach { bullet ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = ChitAccentText,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = bullet,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ChitTextSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TreeNodeRow(
    prefix: String,
    title: String,
    subtitle: String,
    selected: Boolean,
    isChild: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = if (isChild) 14.dp else 0.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) ChitAccentMuted else ChitBackground,
        border = BorderStroke(
            1.dp,
            if (selected) ChitAccent else ChitBorderSubtle,
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = prefix,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = if (selected) ChitAccentText else ChitTextSecondary,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp),
                    color = ChitTextPrimary,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp),
                    color = ChitTextSecondary,
                )
            }
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (selected) ChitAccentText else ChitSurface),
            )
        }
    }
}
