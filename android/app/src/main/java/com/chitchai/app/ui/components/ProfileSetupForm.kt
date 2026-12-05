package com.chitchai.app.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chitchai.app.data.AuthProfileClient
import com.chitchai.app.data.AuthResult
import com.chitchai.app.data.UserProfile
import com.chitchai.app.data.UserSession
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
import kotlinx.coroutines.launch

@Composable
fun ProfileSetupForm(
    session: UserSession,
    initialProfile: UserProfile,
    submitLabel: String,
    onSaved: (UserProfile) -> Unit,
    onCancel: (() -> Unit)? = null,
) {
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    var fullName by rememberSaveable(initialProfile.id) { mutableStateOf(initialProfile.fullName) }
    var username by rememberSaveable(initialProfile.id) { mutableStateOf(initialProfile.username) }
    var city by rememberSaveable(initialProfile.id) { mutableStateOf(initialProfile.city) }
    var bio by rememberSaveable(initialProfile.id) { mutableStateOf(initialProfile.bio) }
    var identityMode by rememberSaveable(initialProfile.id) {
        mutableStateOf(initialProfile.identityMode.ifBlank { "public" })
    }
    var anonAlias by rememberSaveable(initialProfile.id) { mutableStateOf(initialProfile.anonAlias) }
    var selectedInterestsRaw by rememberSaveable(initialProfile.id) {
        mutableStateOf(initialProfile.interests.joinToString("\n"))
    }
    val selectedInterests = selectedInterestsRaw.split("\n").filter { it.isNotBlank() }
    var avatarColor by rememberSaveable(initialProfile.id) {
        mutableStateOf(initialProfile.avatarColor.ifBlank { "#FFCC00" })
    }

    var handleCheckMessage by rememberSaveable { mutableStateOf("") }
    var handleAvailable by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var checkingHandle by rememberSaveable { mutableStateOf(false) }

    var saving by rememberSaveable { mutableStateOf(false) }
    var errorMessage by rememberSaveable { mutableStateOf("") }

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

    fun submitProfile() {
        if (saving) return
        val cleanName = fullName.trim()
        val cleanHandle = username.trim().lowercase()
        if (cleanName.length < 2) {
            errorMessage = "Please enter your display name (at least 2 characters)."
            return
        }
        if (!AuthProfileClient.USERNAME_REGEX.matches(cleanHandle)) {
            errorMessage = "Handle must be 3–24 lowercase letters, numbers, or underscores."
            return
        }
        if (city.trim().isEmpty()) {
            errorMessage = "Add your broad city or metro zone (e.g. Chandigarh)."
            return
        }
        if ((identityMode == "hybrid" || identityMode == "anonymous") && anonAlias.trim().length < 2) {
            errorMessage = "Set an anonymous alias to use in anonymous mode."
            return
        }

        focusManager.clearFocus()
        saving = true
        errorMessage = ""

        scope.launch {
            val draft = UserProfile(
                id = session.userId,
                phone = AuthProfileClient.formatDisplayPhone(session.phone),
                fullName = cleanName,
                username = cleanHandle,
                bio = bio.trim(),
                city = city.trim(),
                identityMode = identityMode,
                anonAlias = anonAlias.trim(),
                interests = selectedInterests,
                avatarColor = avatarColor,
                profileCompleted = true,
            )
            when (val res = AuthProfileClient.saveProfile(session, draft)) {
                is AuthResult.Success -> {
                    saving = false
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSaved(res.data)
                }
                is AuthResult.Error -> {
                    saving = false
                    errorMessage = res.message
                }
                else -> {
                    saving = false
                    errorMessage = "Unable to save profile right now."
                }
            }
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ChitTextPrimary,
        unfocusedBorderColor = ChitBorderStrong,
        focusedLabelColor = ChitTextPrimary,
        unfocusedLabelColor = ChitTextSecondary,
        focusedTextColor = ChitTextPrimary,
        unfocusedTextColor = ChitTextPrimary,
        cursorColor = ChitTextPrimary,
        focusedContainerColor = ChitBackground,
        unfocusedContainerColor = ChitBackground,
    )

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Live Identity Preview Card
        ChitCard(
            containerColor = ChitSurface,
            borderColor = ChitBorderStrong,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                val badgeBg = parseColorSafe(avatarColor)
                val badgeFg = if (avatarColor.equals("#FFCC00", ignoreCase = true)) ChitTextPrimary else Color.White
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(badgeBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = initialsFor(fullName, username),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = badgeFg,
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = fullName.trim().ifBlank { "Your Display Name" },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = ChitTextPrimary,
                    )
                    Text(
                        text = buildString {
                            append(if (username.isNotBlank()) "@${username.trim().lowercase()}" else "@your_handle")
                            if (city.isNotBlank()) append(" · ${city.trim()}")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = ChitAccentText,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Verified phone: ${AuthProfileClient.formatDisplayPhone(session.phone)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChitTextSecondary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "AVATAR ACCENT COLOR",
                style = MaterialTheme.typography.labelSmall,
                color = ChitTextSecondary,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AuthProfileClient.avatarSwatchHexes.forEach { hex ->
                    val active = avatarColor.equals(hex, ignoreCase = true)
                    val swatchColor = parseColorSafe(hex)
                    val checkInk = if (hex.equals("#FFCC00", ignoreCase = true)) ChitTextPrimary else Color.White
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(
                                width = if (active) 2.5.dp else 1.dp,
                                color = if (active) ChitTextPrimary else ChitBorderSubtle,
                                shape = CircleShape,
                            )
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                avatarColor = hex
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (active) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = checkInk,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }

        // Core Profile Fields
        ChitCard(
            containerColor = ChitSurface,
            borderColor = ChitBorderSubtle,
        ) {
            Text(
                text = "Profile Identity",
                style = MaterialTheme.typography.titleMedium,
                color = ChitTextPrimary,
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = fullName,
                onValueChange = {
                    fullName = it.take(40)
                    errorMessage = ""
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Display name") },
                placeholder = { Text("e.g. Kabir Malhotra") },
                leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = username,
                onValueChange = { raw ->
                    username = raw.lowercase().filter { it.isLetterOrDigit() || it == '_' }.take(24)
                    handleAvailable = null
                    handleCheckMessage = ""
                    errorMessage = ""
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Unique handle") },
                placeholder = { Text("kabir_m") },
                leadingIcon = { Icon(Icons.Rounded.AlternateEmail, contentDescription = null) },
                trailingIcon = {
                    TextButton(
                        enabled = !checkingHandle && username.length >= 3,
                        onClick = {
                            checkingHandle = true
                            handleCheckMessage = ""
                            scope.launch {
                                when (val res = AuthProfileClient.checkUsernameAvailable(username, session.accessToken)) {
                                    is AuthResult.Success -> {
                                        handleAvailable = res.data
                                        handleCheckMessage = if (res.data) "@$username is available" else "@$username is taken"
                                    }
                                    is AuthResult.Error -> {
                                        handleAvailable = null
                                        handleCheckMessage = res.message
                                    }
                                    else -> Unit
                                }
                                checkingHandle = false
                            }
                        },
                    ) {
                        Text(
                            text = if (checkingHandle) "..." else "Check",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ChitAccentText,
                        )
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
            )

            if (handleCheckMessage.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = handleCheckMessage,
                    style = MaterialTheme.typography.labelSmall,
                    color = when (handleAvailable) {
                        true -> ChitSuccess
                        false -> ChitDanger
                        null -> ChitTextSecondary
                    },
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = city,
                onValueChange = {
                    city = it.take(40)
                    errorMessage = ""
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Broad city / metro zone") },
                placeholder = { Text("e.g. Chandigarh / South Bengaluru") },
                leadingIcon = { Icon(Icons.Rounded.LocationCity, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Used only for broad metro Stall discovery—never exact coordinates.",
                style = MaterialTheme.typography.labelSmall,
                color = ChitTextSecondary,
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it.take(160) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Short bio (${bio.length}/160)") },
                placeholder = { Text("Weekend drives, chai runs & building mobile software.") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
            )
        }

        // Default Stall Identity Mode
        ChitCard(
            containerColor = ChitSurface,
            borderColor = ChitBorderSubtle,
        ) {
            Text(
                text = "Default Stall Identity",
                style = MaterialTheme.typography.titleMedium,
                color = ChitTextPrimary,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AuthProfileClient.identityModeOptions.forEach { mode ->
                    val active = identityMode == mode.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                identityMode = mode.id
                                errorMessage = ""
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) ChitAccentMuted else ChitBackground,
                        border = BorderStroke(1.dp, if (active) ChitAccent else ChitBorderSubtle),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = ChitTextPrimary,
                            )
                            Text(
                                text = mode.subtitle,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                color = ChitTextSecondary,
                            )
                        }
                    }
                }
            }

            if (identityMode == "hybrid" || identityMode == "anonymous") {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = anonAlias,
                    onValueChange = {
                        anonAlias = it.filter { ch -> ch.isLetterOrDigit() || ch == '_' || ch == ' ' }.take(28)
                        errorMessage = ""
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Anonymous Stall alias") },
                    placeholder = { Text("e.g. midnight_wrench") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                )
            }
        }

        // Community Interests Selector
        ChitCard(
            containerColor = ChitSurface,
            borderColor = ChitBorderSubtle,
        ) {
            Text(
                text = "Community Interests",
                style = MaterialTheme.typography.titleMedium,
                color = ChitTextPrimary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Pick topics to customize Stall recommendations.",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                color = ChitTextSecondary,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AuthProfileClient.profileInterestOptions.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        pair.forEach { tag ->
                            val selected = tag in selectedInterests
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedInterestsRaw = (if (selected) {
                                            selectedInterests - tag
                                        } else {
                                            selectedInterests + tag
                                        }).joinToString("\n")
                                    },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) ChitAccentMuted else ChitBackground,
                                border = BorderStroke(1.dp, if (selected) ChitAccent else ChitBorderSubtle),
                            ) {
                                Text(
                                    text = tag,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = ChitTextPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (errorMessage.isNotBlank()) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                color = ChitDanger,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { submitProfile() },
                enabled = !saving,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ChitAccent,
                    contentColor = ChitTextPrimary,
                ),
                contentPadding = PaddingValues(vertical = 15.dp),
            ) {
                if (saving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = ChitTextPrimary,
                        strokeWidth = 2.dp,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Saving to Supabase...",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                } else {
                    Text(
                        text = submitLabel,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }

            if (onCancel != null) {
                TextButton(
                    onClick = onCancel,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Cancel editing",
                        style = MaterialTheme.typography.labelMedium,
                        color = ChitTextSecondary,
                    )
                }
            }
        }
    }
}
