package com.chitchai.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chitchai.app.data.AuthProfileClient
import com.chitchai.app.data.AuthResult
import com.chitchai.app.data.ProfileMediaSlot
import com.chitchai.app.data.ProfileVisibilityResolver
import com.chitchai.app.data.UserProfile
import com.chitchai.app.data.UserSession
import com.chitchai.app.ui.theme.ChitAccent
import com.chitchai.app.ui.theme.ChitAccentText
import com.chitchai.app.ui.theme.ChitBorderStrong
import com.chitchai.app.ui.theme.ChitBorderSubtle
import com.chitchai.app.ui.theme.ChitDanger
import com.chitchai.app.ui.theme.ChitGlassCanvas
import com.chitchai.app.ui.theme.ChitSuccess
import com.chitchai.app.ui.theme.ChitTextPrimary
import com.chitchai.app.ui.theme.ChitTextSecondary
import com.chitchai.app.ui.theme.chitFrostedGlass
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProfileMediaPickerSheet(
    slot: ProfileMediaSlot,
    hasExistingImage: Boolean,
    selectedColorHex: String,
    isUploading: Boolean,
    onDismiss: () -> Unit,
    onChooseFromGallery: () -> Unit,
    onRemoveMedia: () -> Unit,
    onSelectSwatchColor: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ChitGlassCanvas,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        val label = when (slot) {
            ProfileMediaSlot.PUBLIC_AVATAR -> "Public Profile Photo"
            ProfileMediaSlot.PUBLIC_BANNER -> "Public Profile Banner"
            ProfileMediaSlot.ANON_AVATAR -> "Anonymous Avatar Photo"
            ProfileMediaSlot.ANON_BANNER -> "Anonymous Profile Banner"
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = ChitTextPrimary,
            )
            Text(
                text = if (slot.isBanner) {
                    "Wide edge-to-edge header shown behind your profile identity."
                } else {
                    "Shown on your profile" + if (slot == ProfileMediaSlot.PUBLIC_AVATAR) " and inside the bottom navigation bar." else " when posting anonymously in Stalls."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = ChitTextSecondary,
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .chitFrostedGlass(
                        shape = RoundedCornerShape(18.dp),
                        accentFill = true,
                        elevation = 6.dp,
                    )
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(enabled = !isUploading, onClick = onChooseFromGallery)
                    .padding(horizontal = 18.dp, vertical = 15.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (isUploading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = ChitTextPrimary,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            tint = ChitTextPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Text(
                        text = if (hasExistingImage) "Replace from photo library" else "Choose from photo library",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = ChitTextPrimary,
                    )
                }
            }

            if (hasExistingImage) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .chitFrostedGlass(shape = RoundedCornerShape(18.dp), elevation = 2.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(enabled = !isUploading, onClick = onRemoveMedia)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = ChitDanger,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = if (slot.isBanner) "Remove banner" else "Remove photo",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                            color = ChitDanger,
                        )
                    }
                }
            }

            if (!slot.isBanner) {
                HorizontalDivider(color = ChitBorderSubtle)
                Text(
                    text = "Fallback badge color",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = ChitTextSecondary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AuthProfileClient.avatarSwatchHexes.forEach { hex ->
                        val color = parseAvatarHexColor(hex)
                        val selected = selectedColorHex.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) ChitTextPrimary else Color.White,
                                    shape = CircleShape,
                                )
                                .clickable { onSelectSwatchColor(hex) },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected swatch",
                                    tint = contrastingAvatarForeground(color),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun ProfileEditModalSheet(
    editingAnonymous: Boolean,
    session: UserSession,
    initialProfile: UserProfile,
    onDismiss: () -> Unit,
    onSaved: (UserProfile) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    var displayName by rememberSaveable(initialProfile.id, editingAnonymous) { mutableStateOf(initialProfile.fullName) }
    var username by rememberSaveable(initialProfile.id, editingAnonymous) { mutableStateOf(initialProfile.username) }
    var city by rememberSaveable(initialProfile.id, editingAnonymous) { mutableStateOf(initialProfile.city) }
    var bio by rememberSaveable(initialProfile.id, editingAnonymous) { mutableStateOf(initialProfile.bio) }
    var selectedInterests by remember(initialProfile.id, editingAnonymous) { mutableStateOf(initialProfile.interests) }

    var anonAlias by rememberSaveable(initialProfile.id, editingAnonymous) {
        mutableStateOf(
            initialProfile.anonAlias.ifBlank {
                ProfileVisibilityResolver.generateDefaultAnonAlias(initialProfile.id)
            },
        )
    }
    var anonBio by rememberSaveable(initialProfile.id, editingAnonymous) { mutableStateOf(initialProfile.anonBio) }

    var handleHint by rememberSaveable { mutableStateOf("") }
    var handleOk by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var checkingHandle by rememberSaveable { mutableStateOf(false) }
    var saving by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf("") }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ChitTextPrimary,
        unfocusedBorderColor = ChitBorderStrong,
        focusedLabelColor = ChitTextSecondary,
        unfocusedLabelColor = ChitTextSecondary,
        focusedTextColor = ChitTextPrimary,
        unfocusedTextColor = ChitTextPrimary,
        cursorColor = ChitTextPrimary,
        focusedContainerColor = Color.White,
        unfocusedContainerColor = Color.White.copy(alpha = 0.80f),
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ChitGlassCanvas,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (editingAnonymous) "Edit Anonymous Persona" else "Edit Public Profile",
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 22.sp),
                color = ChitTextPrimary,
            )
            Text(
                text = if (editingAnonymous) {
                    "Visible in Stalls & Sub-Stalls whenever Anonymous Mode is active."
                } else {
                    "Visible in 1-on-1 chats, friends, and public Stalls."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = ChitTextSecondary,
            )

            if (editingAnonymous) {
                OutlinedTextField(
                    value = anonAlias,
                    onValueChange = {
                        anonAlias = it.filter { ch -> ch.isLetterOrDigit() || ch == '_' || ch == ' ' }.take(28)
                        error = ""
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Anonymous alias") },
                    placeholder = { Text("e.g. VelvetKulhad") },
                    trailingIcon = {
                        TextButton(onClick = {
                            anonAlias = ProfileVisibilityResolver.generateRandomAnonAlias()
                        }) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Casino,
                                    contentDescription = "Generate alias",
                                    tint = ChitAccentText,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text("Shuffle", color = ChitAccentText)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = fieldColors,
                )

                OutlinedTextField(
                    value = anonBio,
                    onValueChange = { anonBio = it.take(140) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Anonymous intro (${anonBio.length}/140)") },
                    placeholder = { Text("Optional bio shown only with your anonymous persona") },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(16.dp),
                    colors = fieldColors,
                )
            } else {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = {
                        displayName = it.take(40)
                        error = ""
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Display name") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    shape = RoundedCornerShape(16.dp),
                    colors = fieldColors,
                )

                OutlinedTextField(
                    value = username,
                    onValueChange = {
                        username = it.lowercase().filter { ch -> ch.isLetterOrDigit() || ch == '_' }.take(24)
                        handleHint = ""
                        handleOk = null
                        error = ""
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Username") },
                    prefix = { Text("@", color = ChitAccentText) },
                    trailingIcon = {
                        TextButton(
                            enabled = !checkingHandle && username.length >= 3,
                            onClick = {
                                checkingHandle = true
                                handleHint = ""
                                scope.launch {
                                    when (val res = AuthProfileClient.checkUsernameAvailable(username, session.accessToken)) {
                                        is AuthResult.Success -> {
                                            handleOk = res.data
                                            handleHint = if (res.data) "@$username available" else "@$username taken"
                                        }
                                        is AuthResult.Error -> {
                                            handleOk = null
                                            handleHint = res.message
                                        }
                                        else -> Unit
                                    }
                                    checkingHandle = false
                                }
                            },
                        ) {
                            Text(if (checkingHandle) "…" else "Check", color = ChitAccentText)
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    shape = RoundedCornerShape(16.dp),
                    colors = fieldColors,
                )

                if (handleHint.isNotBlank()) {
                    Text(
                        text = handleHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = when (handleOk) {
                            true -> ChitSuccess
                            false -> ChitDanger
                            null -> ChitTextSecondary
                        },
                    )
                }

                OutlinedTextField(
                    value = city,
                    onValueChange = {
                        city = it.take(40)
                        error = ""
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("City or metro zone") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    shape = RoundedCornerShape(16.dp),
                    colors = fieldColors,
                )

                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it.take(160) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Bio (${bio.length}/160)") },
                    placeholder = { Text("Share what you're into") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(16.dp),
                    colors = fieldColors,
                )

                Text(
                    text = "Interests",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = ChitTextSecondary,
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AuthProfileClient.profileInterestOptions.forEach { option ->
                        val active = option in selectedInterests
                        Box(
                            modifier = Modifier
                                .chitFrostedGlass(
                                    shape = CircleShape,
                                    accentFill = active,
                                    elevation = if (active) 4.dp else 1.dp,
                                )
                                .clip(CircleShape)
                                .clickable {
                                    selectedInterests = if (active) {
                                        selectedInterests - option
                                    } else {
                                        (selectedInterests + option).take(6)
                                    }
                                }
                                .padding(horizontal = 13.dp, vertical = 7.dp),
                        ) {
                            Text(
                                text = option,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (active) ChitTextPrimary else ChitTextSecondary,
                            )
                        }
                    }
                }
            }

            if (error.isNotBlank()) {
                Text(text = error, style = MaterialTheme.typography.bodySmall, color = ChitDanger)
            }

            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = {
                    val draft = if (editingAnonymous) {
                        val cleanAlias = anonAlias.trim()
                        if (cleanAlias.length < 3) {
                            error = "Choose an anonymous alias with at least 3 characters."
                            return@Button
                        }
                        initialProfile.copy(
                            anonAlias = cleanAlias,
                            anonBio = anonBio.trim(),
                        )
                    } else {
                        val cleanName = displayName.trim()
                        val cleanUsername = username.trim().lowercase()
                        val cleanCity = city.trim()
                        when {
                            cleanName.length < 2 -> {
                                error = "Enter a display name with at least 2 characters."
                                return@Button
                            }
                            !AuthProfileClient.USERNAME_REGEX.matches(cleanUsername) -> {
                                error = "Use 3–24 lowercase letters, numbers or underscores."
                                return@Button
                            }
                            cleanCity.isEmpty() -> {
                                error = "Enter your city or broad metro zone."
                                return@Button
                            }
                            else -> initialProfile.copy(
                                email = session.email,
                                fullName = cleanName,
                                username = cleanUsername,
                                city = cleanCity,
                                bio = bio.trim(),
                                interests = selectedInterests,
                                profileCompleted = true,
                            )
                        }
                    }

                    saving = true
                    error = ""
                    scope.launch {
                        when (val result = AuthProfileClient.saveProfile(session, draft)) {
                            is AuthResult.Success -> {
                                saving = false
                                onSaved(result.data)
                            }
                            is AuthResult.Error -> {
                                saving = false
                                error = result.message
                            }
                            else -> {
                                saving = false
                                error = "Unable to save changes right now."
                            }
                        }
                    }
                },
                enabled = !saving,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ChitAccent, contentColor = ChitTextPrimary),
                contentPadding = PaddingValues(vertical = 15.dp),
            ) {
                if (saving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = ChitTextPrimary,
                        strokeWidth = 2.dp,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Saving…", fontWeight = FontWeight.SemiBold)
                } else {
                    Text("Save changes", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

@Composable
internal fun ConfirmSignOutDialog(
    username: String,
    onDismiss: () -> Unit,
    onConfirmSignOut: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ChitGlassCanvas,
        title = {
            Text(
                text = "Sign out?",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = ChitTextPrimary,
            )
        },
        text = {
            Text(
                text = "You can sign back in anytime to @${username.ifBlank { "your account" }} using your 6-digit passkey or email OTP.",
                style = MaterialTheme.typography.bodyMedium,
                color = ChitTextSecondary,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirmSignOut) {
                Text("Sign out", color = ChitDanger, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = ChitTextSecondary)
            }
        },
    )
}
