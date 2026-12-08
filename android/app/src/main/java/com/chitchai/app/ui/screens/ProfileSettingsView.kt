package com.chitchai.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.chitchai.app.data.AuthProfileClient
import com.chitchai.app.data.AuthResult
import com.chitchai.app.data.BiometricCapability
import com.chitchai.app.data.BiometricPasskeyManager
import com.chitchai.app.data.ProfileVisibilityResolver
import com.chitchai.app.data.UserProfile
import com.chitchai.app.data.UserSession
import com.chitchai.app.ui.components.openChitChaiWebsite
import com.chitchai.app.ui.components.shareChitChai
import com.chitchai.app.ui.theme.ChitAccent
import com.chitchai.app.ui.theme.ChitAccentText
import com.chitchai.app.ui.theme.ChitAmbientBackdrop
import com.chitchai.app.ui.theme.ChitBorderStrong
import com.chitchai.app.ui.theme.ChitBorderSubtle
import com.chitchai.app.ui.theme.ChitDanger
import com.chitchai.app.ui.theme.ChitGlassIconButton
import com.chitchai.app.ui.theme.ChitOnAccent
import com.chitchai.app.ui.theme.ChitSuccess
import com.chitchai.app.ui.theme.ChitTextPrimary
import com.chitchai.app.ui.theme.ChitTextSecondary
import com.chitchai.app.ui.theme.LocalChitPalette
import com.chitchai.app.ui.theme.chitFrostedGlass
import com.chitchai.app.ui.theme.chitLiquidGlass
import io.github.fletchmckee.liquid.liquefiable
import io.github.fletchmckee.liquid.rememberLiquidState
import kotlinx.coroutines.launch

/**
 * Dedicated Settings & Security destination opened from the Profile top-right menu.
 * Houses all passkey, biometric, key security, Stall privacy, and session controls
 * so the main Profile screen remains clean and editorial.
 */
@Composable
fun ProfileSettingsView(
    contentPadding: PaddingValues,
    session: UserSession,
    profile: UserProfile,
    onUpdateProfileSetting: ((UserProfile) -> UserProfile) -> Unit,
    onEditAnonUsername: () -> Unit,
    onProfileUpdated: (UserProfile) -> Unit,
    onRequestSignOut: () -> Unit,
    onBack: () -> Unit,
    onPreviewSplash: () -> Unit = {},
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val settingsLiquidState = rememberLiquidState()

    BackHandler { onBack() }

    var showChangePin by rememberSaveable(profile.id) { mutableStateOf(false) }
    var showEnableBioPin by rememberSaveable(profile.id) { mutableStateOf(false) }
    var newPin by rememberSaveable { mutableStateOf("") }
    var confirmPin by rememberSaveable { mutableStateOf("") }
    var bioConfirmPin by rememberSaveable { mutableStateOf("") }
    var securityBusy by rememberSaveable { mutableStateOf(false) }
    var securityMsg by rememberSaveable { mutableStateOf("") }
    var securityIsError by rememberSaveable { mutableStateOf(false) }

    var headerHeightPx by remember { mutableIntStateOf(0) }
    val headerHeightDp = with(density) { headerHeightPx.toDp() }
    val statusTopPadding = (contentPadding.calculateTopPadding() - 8.dp).coerceAtLeast(10.dp)
    val topScrollPadding = if (headerHeightDp > 0.dp) statusTopPadding + headerHeightDp + 14.dp else statusTopPadding + 68.dp

    val palette = LocalChitPalette.current
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ChitTextPrimary,
        unfocusedBorderColor = ChitBorderStrong,
        focusedLabelColor = ChitTextSecondary,
        unfocusedLabelColor = ChitTextSecondary,
        focusedTextColor = ChitTextPrimary,
        unfocusedTextColor = ChitTextPrimary,
        cursorColor = ChitTextPrimary,
        focusedContainerColor = palette.inputFocused,
        unfocusedContainerColor = palette.inputUnfocused,
    )

    val bioBoundToCurrent = BiometricPasskeyManager.isBoundToUser(context, session.userId)
    val bioBoundToOther = BiometricPasskeyManager.isBoundToAnotherUser(context, session.userId)
    val deviceCap = BiometricPasskeyManager.getCapability(context)

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .liquefiable(settingsLiquidState),
        ) {
            ChitAmbientBackdrop()

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        top = topScrollPadding,
                        bottom = contentPadding.calculateBottomPadding() + 18.dp,
                    ),
            ) {
                ThemeSettingsSection(onPreviewSplash = onPreviewSplash)

                Spacer(modifier = Modifier.height(22.dp))
                SettingsSectionLabel("ANONYMOUS MODE & STALL PRIVACY")

                HorizontalDivider(color = ChitBorderSubtle, thickness = 0.8.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.rowFillTop)
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    SettingsIconBadge(
                        icon = if (profile.anonymousEnabled) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        tint = ChitAccentText,
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Use Anonymous Profile in Stalls",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp),
                            color = ChitTextPrimary,
                        )
                        Text(
                            text = if (profile.anonymousEnabled) {
                                "Active · 1-on-1 Chats still show Public profile"
                            } else {
                                "Off · Your Public profile is visible everywhere"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = ChitTextSecondary,
                        )
                    }
                    Switch(
                        checked = profile.anonymousEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateProfileSetting { curr ->
                                val ensuredAlias = curr.anonAlias.ifBlank {
                                    ProfileVisibilityResolver.generateDefaultAnonAlias(curr.id)
                                }
                                curr.copy(anonymousEnabled = enabled, anonAlias = ensuredAlias)
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ChitOnAccent,
                            checkedTrackColor = ChitAccent,
                        ),
                    )
                }

                HorizontalDivider(color = ChitBorderSubtle, thickness = 0.8.dp)
                val currentAnonHandle = ProfileVisibilityResolver.sanitizedAnonHandle(
                    profile.anonAlias.ifBlank { ProfileVisibilityResolver.generateDefaultAnonAlias(profile.id) },
                    profile.id,
                )
                SettingsActionRow(
                    icon = Icons.Rounded.AlternateEmail,
                    title = "Anonymous username",
                    subtitle = "$currentAnonHandle · Fixed dark badge (only username can change)",
                    onClick = onEditAnonUsername,
                )

                AnimatedVisibility(visible = profile.anonymousEnabled) {
                    val matrix = remember(profile) { ProfileVisibilityResolver.audienceMatrix(profile) }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.rowFillBottom),
                    ) {
                        HorizontalDivider(color = ChitBorderSubtle, thickness = 0.8.dp)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "WHO SEES YOUR PUBLIC PROFILE IN STALLS?",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.9.sp,
                                ),
                                color = ChitAccentText,
                            )

                            SettingsVisibilityRuleOption(
                                selected = profile.revealPublicToFriendsInStalls,
                                title = "Show Public Profile to 1-on-1 Friends",
                                description = "People you chat 1-on-1 with see your Public profile inside Stalls & Sub-Stalls; strangers see Anonymous.",
                                icon = Icons.Rounded.Group,
                                onClick = {
                                    onUpdateProfileSetting { it.copy(revealPublicToFriendsInStalls = true) }
                                },
                            )

                            SettingsVisibilityRuleOption(
                                selected = !profile.revealPublicToFriendsInStalls,
                                title = "Anonymous Even to 1-on-1 Friends",
                                description = "Stealth mode: even your 1-on-1 friends see your Anonymous username in Stalls and won't know it's you. (1-on-1 Chats remain Public.)",
                                icon = Icons.Rounded.Lock,
                                onClick = {
                                    onUpdateProfileSetting { it.copy(revealPublicToFriendsInStalls = false) }
                                },
                            )

                            HorizontalDivider(
                                modifier = Modifier.padding(top = 4.dp),
                                color = ChitBorderSubtle,
                                thickness = 0.8.dp,
                            )
                            Text(
                                text = "WHO SEES WHAT",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.9.sp,
                                ),
                                color = ChitAccentText,
                            )
                            SettingsAudienceLine("1-on-1 Direct Chats", matrix.directChatsLabel)
                            SettingsAudienceLine("Friends (from 1-on-1s) in Stalls", matrix.friendsInStallsLabel)
                            SettingsAudienceLine("Everyone else in Stalls / Sub-Stalls", matrix.strangersInStallsLabel)
                        }
                    }
                }
                HorizontalDivider(color = ChitBorderSubtle, thickness = 0.8.dp)

                Spacer(modifier = Modifier.height(22.dp))
                SettingsSectionLabel("SECURITY & PASSKEYS")
                HorizontalDivider(color = ChitBorderSubtle, thickness = 0.8.dp)

                // 6-Digit PIN Passkey row + inline editor
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.rowFillTop)
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        SettingsIconBadge(icon = Icons.Rounded.Key, tint = ChitAccentText)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "6-Digit PIN Passkey",
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp),
                                color = ChitTextPrimary,
                            )
                            Text(
                                text = if (profile.passkeyConfigured) "Active · Cross-platform passkey" else "Not configured",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (profile.passkeyConfigured) ChitSuccess else ChitDanger,
                            )
                        }
                        TextButton(onClick = {
                            showChangePin = !showChangePin
                            securityMsg = ""
                        }) {
                            Text(if (showChangePin) "Cancel" else "Change PIN", color = ChitAccentText, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    AnimatedVisibility(visible = showChangePin) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = newPin,
                                onValueChange = { newPin = it.filter(Char::isDigit).take(6) },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("New 6-digit passkey") },
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Next),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors,
                            )
                            OutlinedTextField(
                                value = confirmPin,
                                onValueChange = { confirmPin = it.filter(Char::isDigit).take(6) },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Confirm 6-digit passkey") },
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors,
                            )
                            Button(
                                enabled = !securityBusy,
                                onClick = {
                                    if (!AuthProfileClient.PIN6_REGEX.matches(newPin)) {
                                        securityIsError = true; securityMsg = "Enter 6 numeric digits."; return@Button
                                    }
                                    if (newPin != confirmPin) {
                                        securityIsError = true; securityMsg = "Passkeys do not match."; return@Button
                                    }
                                    securityBusy = true
                                    securityMsg = ""
                                    val chosen = newPin
                                    scope.launch {
                                        when (val res = AuthProfileClient.setPinPasskey(session, chosen)) {
                                            is AuthResult.Success -> {
                                                if (bioBoundToCurrent && activity != null) {
                                                    BiometricPasskeyManager.enrollBiometric(
                                                        activity = activity,
                                                        userId = session.userId,
                                                        email = session.email,
                                                        username = profile.username,
                                                        derivedPinPassword = AuthProfileClient.derivePinPassword(chosen),
                                                        onSuccess = { credId, devHash ->
                                                            scope.launch {
                                                                AuthProfileClient.registerBiometricPasskey(session, credId, devHash)
                                                                securityBusy = false
                                                                showChangePin = false
                                                                newPin = ""
                                                                confirmPin = ""
                                                                securityIsError = false
                                                                securityMsg = "Passkey & fingerprint updated."
                                                            }
                                                        },
                                                        onError = { err ->
                                                            BiometricPasskeyManager.clearVault(context)
                                                            scope.launch { AuthProfileClient.removeBiometricPasskey(session) }
                                                            securityBusy = false
                                                            showChangePin = false
                                                            securityIsError = false
                                                            securityMsg = "PIN updated (re-link fingerprint if needed: $err)."
                                                            onProfileUpdated(profile.copy(passkeyConfigured = true, biometricEnabled = false))
                                                        },
                                                    )
                                                } else {
                                                    securityBusy = false
                                                    showChangePin = false
                                                    newPin = ""
                                                    confirmPin = ""
                                                    securityIsError = false
                                                    securityMsg = "6-digit passkey updated."
                                                    onProfileUpdated(profile.copy(passkeyConfigured = true))
                                                }
                                            }
                                            is AuthResult.Error -> {
                                                securityBusy = false; securityIsError = true; securityMsg = res.message
                                            }
                                            else -> securityBusy = false
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ChitAccent, contentColor = ChitOnAccent),
                            ) { Text("Save new PIN", fontWeight = FontWeight.SemiBold) }
                        }
                    }
                }

                HorizontalDivider(color = ChitBorderSubtle, thickness = 0.8.dp)

                // Biometric Passkey row
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.rowFillTop)
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        SettingsIconBadge(icon = Icons.Rounded.Fingerprint, tint = ChitAccentText)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Fingerprint Passkey",
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp),
                                color = ChitTextPrimary,
                            )
                            Text(
                                when {
                                    bioBoundToCurrent -> "Active · Bound exclusively to @${profile.username}"
                                    bioBoundToOther != null -> "Bound to @${bioBoundToOther.username.ifBlank { bioBoundToOther.email }} on this device"
                                    deviceCap == BiometricCapability.NONE -> "No biometric sensor enrolled on device"
                                    else -> "Optional fingerprint unlock (1 account per device)"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    bioBoundToCurrent -> ChitSuccess
                                    bioBoundToOther != null -> ChitDanger
                                    else -> ChitTextSecondary
                                },
                            )
                        }
                    }

                    if (bioBoundToCurrent) {
                        OutlinedButton(
                            enabled = !securityBusy,
                            onClick = {
                                securityBusy = true
                                BiometricPasskeyManager.clearVault(context)
                                scope.launch {
                                    AuthProfileClient.removeBiometricPasskey(session)
                                    securityBusy = false
                                    securityIsError = false
                                    securityMsg = "Fingerprint passkey removed."
                                    onProfileUpdated(profile.copy(biometricEnabled = false))
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ChitBorderStrong),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ChitTextPrimary),
                        ) { Text("Remove Fingerprint Passkey") }
                    } else if (bioBoundToOther == null && deviceCap != BiometricCapability.NONE) {
                        TextButton(onClick = { showEnableBioPin = !showEnableBioPin; securityMsg = "" }) {
                            Text(
                                if (showEnableBioPin) "Cancel" else "Enable Fingerprint Passkey",
                                color = ChitAccentText,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        AnimatedVisibility(visible = showEnableBioPin) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = bioConfirmPin,
                                    onValueChange = { bioConfirmPin = it.filter(Char::isDigit).take(6) },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Confirm current 6-digit passkey") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = fieldColors,
                                )
                                Button(
                                    enabled = !securityBusy && activity != null,
                                    onClick = {
                                        if (!AuthProfileClient.PIN6_REGEX.matches(bioConfirmPin)) {
                                            securityIsError = true; securityMsg = "Enter your current 6-digit passkey."; return@Button
                                        }
                                        if (activity == null) return@Button
                                        securityBusy = true
                                        securityMsg = ""
                                        val pinEntered = bioConfirmPin
                                        scope.launch {
                                            when (val check = AuthProfileClient.signInWithPinPasskey(session.email, pinEntered)) {
                                                is AuthResult.Success -> {
                                                    BiometricPasskeyManager.enrollBiometric(
                                                        activity = activity,
                                                        userId = session.userId,
                                                        email = session.email,
                                                        username = profile.username,
                                                        derivedPinPassword = AuthProfileClient.derivePinPassword(pinEntered),
                                                        onSuccess = { credId, devHash ->
                                                            scope.launch {
                                                                when (val reg = AuthProfileClient.registerBiometricPasskey(session, credId, devHash)) {
                                                                    is AuthResult.Success -> {
                                                                        securityBusy = false
                                                                        showEnableBioPin = false
                                                                        bioConfirmPin = ""
                                                                        securityIsError = false
                                                                        securityMsg = "Fingerprint passkey linked."
                                                                        onProfileUpdated(profile.copy(biometricEnabled = true))
                                                                    }
                                                                    is AuthResult.DuplicateBiometric -> {
                                                                        BiometricPasskeyManager.clearVault(context)
                                                                        securityBusy = false; securityIsError = true; securityMsg = reg.message
                                                                    }
                                                                    is AuthResult.Error -> {
                                                                        BiometricPasskeyManager.clearVault(context)
                                                                        securityBusy = false; securityIsError = true; securityMsg = reg.message
                                                                    }
                                                                    else -> securityBusy = false
                                                                }
                                                            }
                                                        },
                                                        onError = { err ->
                                                            securityBusy = false; securityIsError = true; securityMsg = err
                                                        },
                                                    )
                                                }
                                                is AuthResult.Error -> {
                                                    securityBusy = false; securityIsError = true; securityMsg = check.message
                                                }
                                                else -> securityBusy = false
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = ChitAccent, contentColor = ChitOnAccent),
                                ) { Text("Scan Fingerprint & Link", fontWeight = FontWeight.SemiBold) }
                            }
                        }
                    }

                    if (securityMsg.isNotBlank()) {
                        Text(
                            text = securityMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (securityIsError) ChitDanger else ChitSuccess,
                        )
                    }
                }

                HorizontalDivider(color = ChitBorderSubtle, thickness = 0.8.dp)

                // On-device E2EE Media Vault info row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.rowFillTop)
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    SettingsIconBadge(icon = Icons.Rounded.Lock, tint = ChitSuccess)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "E2EE Media Encryption",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp),
                            color = ChitTextPrimary,
                        )
                        Text(
                            text = "1-on-1 chat photos & files use device ECDH P-256 + AES-256-GCM keys and zero cloud storage.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ChitTextSecondary,
                        )
                    }
                }
                HorizontalDivider(color = ChitBorderSubtle, thickness = 0.8.dp)

                Spacer(modifier = Modifier.height(22.dp))
                SettingsSectionLabel("ACCOUNT")
                HorizontalDivider(color = ChitBorderSubtle, thickness = 0.8.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.rowFillTop)
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    SettingsIconBadge(icon = Icons.Rounded.Email, tint = ChitAccentText)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Verified Email", style = MaterialTheme.typography.labelMedium, color = ChitTextSecondary)
                        Text(
                            profile.email.ifBlank { session.email },
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = ChitTextPrimary,
                        )
                    }
                }
                HorizontalDivider(color = ChitBorderSubtle, thickness = 0.8.dp)

                SettingsActionRow(
                    icon = Icons.Rounded.OpenInBrowser,
                    title = "Open Chit Chai Web",
                    subtitle = "Visit chitchai.vercel.app",
                    onClick = { openChitChaiWebsite(context) },
                )
                HorizontalDivider(color = ChitBorderSubtle, thickness = 0.8.dp)

                SettingsActionRow(
                    icon = Icons.Rounded.Share,
                    title = "Invite friends to Chit Chai",
                    subtitle = "Share download & web link",
                    onClick = { shareChitChai(context) },
                )
                HorizontalDivider(color = ChitBorderSubtle, thickness = 0.8.dp)

                Spacer(modifier = Modifier.height(20.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .chitFrostedGlass(
                            shape = RoundedCornerShape(18.dp),
                            elevation = 4.dp,
                        )
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onRequestSignOut)
                        .padding(vertical = 15.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            tint = ChitDanger,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Sign out of @${profile.username.ifBlank { "account" }}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = ChitDanger,
                        )
                    }
                }
            }
        }

        // Floating Liquid Glass Top Bar
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .onSizeChanged { headerHeightPx = it.height }
                .padding(top = statusTopPadding, start = 16.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ChitGlassIconButton(
                onClick = onBack,
                liquidState = settingsLiquidState,
                size = 44.dp,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to Profile",
                    tint = ChitTextPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }

            Box(
                modifier = Modifier
                    .chitLiquidGlass(
                        liquidState = settingsLiquidState,
                        shape = CircleShape,
                        frost = 8.dp,
                        refraction = 0.34f,
                        curve = 0.22f,
                        edge = 0.036f,
                        dispersion = 0.042f,
                        elevation = 10.dp,
                    )
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            ) {
                Text(
                    text = "Settings & Security",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = ChitTextPrimary,
                )
            }
        }
    }
}

@Composable
private fun SettingsSectionLabel(title: String) {
    Text(
        text = title,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
        ),
        color = ChitAccentText,
    )
}

@Composable
private fun SettingsIconBadge(
    icon: ImageVector,
    tint: Color,
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(LocalChitPalette.current.rowFillTop)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SettingsIconBadge(icon = icon, tint = ChitAccentText)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp),
                color = ChitTextPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = ChitTextSecondary,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = ChitTextSecondary,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
private fun SettingsVisibilityRuleOption(
    selected: Boolean,
    title: String,
    description: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    val palette = LocalChitPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) palette.surfaceElevated else palette.surface.copy(alpha = 0.72f))
            .border(
                width = if (selected) 1.3.dp else 0.8.dp,
                color = if (selected) ChitAccent else ChitBorderSubtle,
                shape = RoundedCornerShape(16.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(if (selected) ChitAccent.copy(alpha = 0.28f) else ChitBorderSubtle),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) ChitAccentText else ChitTextSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                ),
                color = ChitTextPrimary,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = ChitTextSecondary,
            )
        }
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .border(
                    width = 1.6.dp,
                    color = if (selected) ChitAccent else ChitBorderSubtle,
                    shape = CircleShape,
                )
                .background(if (selected) ChitAccent else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = ChitOnAccent,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}

@Composable
private fun SettingsAudienceLine(
    viewerGroup: String,
    seenProfile: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = viewerGroup,
            style = MaterialTheme.typography.bodySmall,
            color = ChitTextSecondary,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = seenProfile,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = ChitTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
