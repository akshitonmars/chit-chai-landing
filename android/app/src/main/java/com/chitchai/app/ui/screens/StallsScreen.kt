package com.chitchai.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chitchai.app.data.ChitChaiRepository
import com.chitchai.app.ui.theme.ChitAccent
import com.chitchai.app.ui.theme.ChitAccentMuted
import com.chitchai.app.ui.theme.ChitAccentText
import com.chitchai.app.ui.theme.ChitBackground
import com.chitchai.app.ui.theme.ChitBorderSubtle
import com.chitchai.app.ui.theme.ChitSurface
import com.chitchai.app.ui.theme.ChitTextPrimary
import com.chitchai.app.ui.theme.ChitTextSecondary
import com.chitchai.app.ui.theme.ChitSuccess

@Composable
fun StallsScreen(contentPadding: PaddingValues) {
    var selectedStall by rememberSaveable { mutableStateOf(ChitChaiRepository.heroBranches.first().id) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("Stalls", style = MaterialTheme.typography.headlineLarge, color = ChitTextPrimary)
            Text(
                "Your communities, in one place.",
                style = MaterialTheme.typography.bodyMedium,
                color = ChitTextSecondary,
            )
        }

        ChitChaiRepository.heroBranches.forEach { stall ->
            val selected = stall.id == selectedStall
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { selectedStall = stall.id },
                shape = RoundedCornerShape(22.dp),
                color = if (selected) ChitSurface else ChitBackground,
                border = BorderStroke(
                    if (selected) 1.4.dp else 1.dp,
                    if (selected) ChitAccent.copy(alpha = 0.8f) else ChitBorderSubtle,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(17.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stall.name, style = MaterialTheme.typography.titleMedium, color = ChitTextPrimary)
                            Text(stall.branchPath, style = MaterialTheme.typography.labelSmall, color = ChitTextSecondary)
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (selected) ChitAccentMuted else ChitSurface,
                        ) {
                            Text(
                                if (stall.isRoot) "Root" else "Branch",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = ChitAccentText,
                            )
                        }
                    }
                    Text(stall.topic, style = MaterialTheme.typography.bodyMedium, color = ChitTextSecondary)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Spacer(
                            modifier = Modifier.size(7.dp).clip(CircleShape).background(ChitSuccess),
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
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, ChitBorderSubtle),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text("LATEST IN THE STALL", style = MaterialTheme.typography.labelSmall, color = ChitAccentText)
                                    Text(latest.text, style = MaterialTheme.typography.bodySmall, color = ChitTextPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
