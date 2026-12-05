package com.chitchai.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Verified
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chitchai.app.data.AuthProfileClient
import com.chitchai.app.data.UserProfile
import com.chitchai.app.data.UserSession
import com.chitchai.app.ui.components.ChitCard
import com.chitchai.app.ui.components.ProfileSetupForm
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
import com.chitchai.app.ui.theme.ChitTextPrimary
import com.chitchai.app.ui.theme.ChitTextSecondary

@Composable
fun ProfileScreen(
    contentPadding: PaddingValues,
    session: UserSession?,
    profile: UserProfile?,
    onStartAuthOnboarding: () -> Unit,
    onProfileUpdated: (UserProfile) -> Unit,
    onSignOut: () -> Unit,
) {
    var editing by rememberSaveable(session?.userId) { mutableStateOf(false) }

    fun parseColorSafe(hex: String): Color =
        runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrElse { ChitAccent }

    fun initialsFor(name: String, handle: String): String {
        val parts = name.trim().split(" ").filter { it.isNotBlank() }
        return when {
            parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}".uppercase()
            parts.size == 1 -> parts[0].take(2).uppercase()
            handle.isNotBlank() -> handle.take(2).uppercase()
            else -> "CC"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionEyebrow(text = "Your Chit Chai Identity")
            Text(
                text = if (session == null) "Sign in with Mobile OTP" else "Your Profile",
                style = MaterialTheme.typography.headlineMedium,
                color = ChitTextPrimary,
            )
            Text(
                text = if (session == null) {
                    "Verify your phone number once via Supabase OTP to unlock your persistent Chit Chai handle, interests, and Stall identity."
                } else {
                    "Synced with your Supabase Auth account. Customize how you appear across Stalls."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = ChitTextSecondary,
            )
        }

        if (session == null) {
            ChitCard(
                containerColor = ChitSurface,
                borderColor = ChitBorderStrong,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(ChitAccentMuted),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Phone,
                            contentDescription = null,
                            tint = ChitAccentText,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "No mobile session active",
                            style = MaterialTheme.typography.titleMedium,
                            color = ChitTextPrimary,
                        )
                        Text(
                            text = "Sign up or log in using SMS OTP verification.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ChitTextSecondary,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onStartAuthOnboarding,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ChitAccent,
                        contentColor = ChitTextPrimary,
                    ),
                    contentPadding = PaddingValues(vertical = 14.dp),
                ) {
                    Text(
                        text = "Sign Up / Log In with Mobile OTP",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        } else if (editing || profile?.profileCompleted != true) {
            val baseProfile = profile ?: UserProfile(
                id = session.userId,
                phone = AuthProfileClient.formatDisplayPhone(session.phone),
            )
            ProfileSetupForm(
                session = session,
                initialProfile = baseProfile,
                submitLabel = if (baseProfile.profileCompleted) "Save Profile Changes" else "Complete Profile Setup",
                onSaved = { updated ->
                    editing = false
                    onProfileUpdated(updated)
                },
                onCancel = if (baseProfile.profileCompleted) { { editing = false } } else null,
            )
        } else {
            val activeProfile = profile
            val badgeBg = parseColorSafe(activeProfile.avatarColor)
            val badgeFg = if (activeProfile.avatarColor.equals("#FFCC00", ignoreCase = true)) {
                ChitTextPrimary
            } else {
                Color.White
            }

            // Profile Summary Card
            ChitCard(
                containerColor = ChitSurface,
                borderColor = ChitBorderStrong,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .clip(CircleShape)
                            .background(badgeBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = initialsFor(activeProfile.fullName, activeProfile.username),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = badgeFg,
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeProfile.fullName.ifBlank { "Chit Chai Member" },
                            style = MaterialTheme.typography.titleLarge,
                            color = ChitTextPrimary,
                        )
                        Text(
                            text = "@${activeProfile.username}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = ChitAccentText,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = ChitSuccess,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = AuthProfileClient.formatDisplayPhone(activeProfile.phone),
                                style = MaterialTheme.typography.labelSmall,
                                color = ChitTextSecondary,
                            )
                        }
                    }
                }

                if (activeProfile.bio.isNotBlank()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = activeProfile.bio,
                        style = MaterialTheme.typography.bodyLarge,
                        color = ChitTextPrimary,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = ChitBorderSubtle)
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = ChitBackground,
                        border = BorderStroke(1.dp, ChitBorderSubtle),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationCity,
                                    contentDescription = null,
                                    tint = ChitAccentText,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "METRO ZONE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChitTextSecondary,
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = activeProfile.city.ifBlank { "Not set" },
                                style = MaterialTheme.typography.titleMedium,
                                color = ChitTextPrimary,
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = ChitBackground,
                        border = BorderStroke(1.dp, ChitBorderSubtle),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = ChitAccentText,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "IDENTITY MODE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChitTextSecondary,
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = when (activeProfile.identityMode) {
                                    "hybrid" -> "Hybrid"
                                    "anonymous" -> "Anonymous"
                                    else -> "Public"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = ChitTextPrimary,
                            )
                            if (activeProfile.anonAlias.isNotBlank() && activeProfile.identityMode != "public") {
                                Text(
                                    text = "Alias: ${activeProfile.anonAlias}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChitTextSecondary,
                                )
                            }
                        }
                    }
                }

                if (activeProfile.interests.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "STALL INTERESTS",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChitTextSecondary,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        activeProfile.interests.chunked(2).forEach { rowTags ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                rowTags.forEach { tag ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(ChitAccentMuted)
                                            .border(1.dp, ChitAccent.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                    ) {
                                        Text(
                                            text = tag,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = ChitAccentText,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { editing = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ChitAccent,
                    contentColor = ChitTextPrimary,
                ),
                contentPadding = PaddingValues(vertical = 14.dp),
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Edit Full Profile",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }

            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, ChitDanger.copy(alpha = 0.35f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ChitDanger),
                contentPadding = PaddingValues(vertical = 13.dp),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Sign Out",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                )
            }
        }
    }
}
