package com.chitchai.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chitchai.app.data.ChitChaiRepository
import com.chitchai.app.ui.components.SectionEyebrow
import com.chitchai.app.ui.theme.ChitAccentText
import com.chitchai.app.ui.theme.ChitGlassPanel
import com.chitchai.app.ui.theme.ChitSuccess
import com.chitchai.app.ui.theme.ChitTextPrimary
import com.chitchai.app.ui.theme.ChitTextSecondary
import com.chitchai.app.ui.theme.chitFrostedGlass
import io.github.fletchmckee.liquid.LiquidState

@Composable
fun StallsScreen(
    contentPadding: PaddingValues,
    liquidState: LiquidState? = null,
) {
    var selectedStall by rememberSaveable { mutableStateOf(ChitChaiRepository.heroBranches.first().id) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionEyebrow(text = "Branchable Communities")
            Text("Stalls", style = MaterialTheme.typography.headlineLarge, color = ChitTextPrimary)
            Text(
                "Your communities, in one place.",
                style = MaterialTheme.typography.bodyMedium,
                color = ChitTextSecondary,
            )
        }

        ChitChaiRepository.heroBranches.forEach { stall ->
            val selected = stall.id == selectedStall
            val cardShape = RoundedCornerShape(24.dp)

            val cardContent: @Composable () -> Unit = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stall.name, style = MaterialTheme.typography.titleMedium, color = ChitTextPrimary)
                            Text(stall.branchPath, style = MaterialTheme.typography.labelSmall, color = ChitTextSecondary)
                        }
                        Box(
                            modifier = Modifier
                                .chitFrostedGlass(
                                    shape = CircleShape,
                                    accentFill = selected,
                                    elevation = if (selected) 4.dp else 2.dp,
                                )
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                        ) {
                            Text(
                                if (stall.isRoot) "Root" else "Branch",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) ChitTextPrimary else ChitAccentText,
                            )
                        }
                    }
                    Text(stall.topic, style = MaterialTheme.typography.bodyMedium, color = ChitTextSecondary)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Spacer(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(ChitSuccess),
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        Text(
                            "${stall.activeNow} active · ${stall.membersCount} members",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChitTextSecondary,
                        )
                    }
                    if (selected) {
                        stall.messages.lastOrNull()?.let { latest ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .chitFrostedGlass(
                                        shape = RoundedCornerShape(16.dp),
                                        elevation = 2.dp,
                                    )
                                    .padding(13.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    "LATEST IN THE STALL",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ChitAccentText,
                                )
                                Text(latest.text, style = MaterialTheme.typography.bodySmall, color = ChitTextPrimary)
                            }
                        }
                    }
                }
            }

            if (selected && liquidState != null) {
                ChitGlassPanel(
                    liquidState = liquidState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .clickable { selectedStall = stall.id },
                    shape = cardShape,
                    elevation = 10.dp,
                    accentGlow = true,
                    contentPadding = PaddingValues(18.dp),
                ) {
                    cardContent()
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .chitFrostedGlass(
                            shape = cardShape,
                            highlighted = selected,
                            elevation = if (selected) 8.dp else 4.dp,
                        )
                        .clickable { selectedStall = stall.id }
                        .padding(18.dp),
                ) {
                    cardContent()
                }
            }
        }
    }
}
