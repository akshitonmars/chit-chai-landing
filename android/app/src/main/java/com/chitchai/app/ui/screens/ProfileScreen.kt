package com.chitchai.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.chitchai.app.data.AuthProfileClient
import com.chitchai.app.data.AuthResult
import com.chitchai.app.data.BiometricCapability
import com.chitchai.app.data.BiometricPasskeyManager
import com.chitchai.app.data.UserProfile
import com.chitchai.app.data.UserSession
import com.chitchai.app.ui.components.MinimalProfileForm
import com.chitchai.app.ui.components.SectionEyebrow
import com.chitchai.app.ui.theme.ChitAccent
import com.chitchai.app.ui.theme.ChitAccentText
import com.chitchai.app.ui.theme.ChitBorderStrong
import com.chitchai.app.ui.theme.ChitDanger
import com.chitchai.app.ui.theme.ChitGlassPanel
import com.chitchai.app.ui.theme.ChitSuccess
import com.chitchai.app.ui.theme.ChitTextPrimary
import com.chitchai.app.ui.theme.ChitTextSecondary
import com.chitchai.app.ui.theme.chitFrostedGlass
import io.github.fletchmckee.liquid.LiquidState
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    contentPadding: PaddingValues,
    session: UserSession,
    profile: UserProfile,
    liquidState: LiquidState? = null,
    onProfileUpdated: (UserProfile) -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val scope = rememberCoroutineScope()

    var editing by rememberSaveable(profile.id) { mutableStateOf(false) }
    var showChangePin by rememberSaveable(profile.id) { mutableStateOf(false) }
    var showEnableBioPin by rememberSaveable(profile.id) { mutableStateOf(false) }
    var newPin by rememberSaveable { mutableStateOf("") }
    var confirmPin by rememberSaveable { mutableStateOf("") }
    var bioConfirmPin by rememberSaveable { mutableStateOf("") }
    var securityBusy by rememberSaveable { mutableStateOf(false) }
    var securityMsg by rememberSaveable { mutableStateOf("") }
    var securityIsError by rememberSaveable { mutableStateOf(false) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ChitTextPrimary,
        unfocusedBorderColor = Color.White.copy(alpha = 0.78f),
        focusedLabelColor = ChitTextSecondary,
        unfocusedLabelColor = ChitTextSecondary,
        focusedTextColor = ChitTextPrimary,
        unfocusedTextColor = ChitTextPrimary,
        cursorColor = ChitTextPrimary,
        focusedContainerColor = Color.White.copy(alpha = 0.56f),
        unfocusedContainerColor = Color.White.copy(alpha = 0.44f),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = 22.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SectionEyebrow(text = "Identity & Passkey")
            Text("Profile", style = MaterialTheme.typography.headlineLarge, color = ChitTextPrimary)
            Text("Your Chit Chai identity & passkey security.", style = MaterialTheme.typography.bodyMedium, color = ChitTextSecondary)
        }

        if (editing) {
            ChitGlassPanel(
                liquidState = liquidState,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                elevation = 10.dp,
            ) {
                MinimalProfileForm(
                    session = session,
                    initialProfile = profile,
                    submitLabel = "Save changes",
                    onSaved = {
                        editing = false
                        onProfileUpdated(it)
                    },
                    onCancel = { editing = false },
                )
            }
        } else {
            ChitGlassPanel(
                liquidState = liquidState,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                elevation = 10.dp,
                accentGlow = true,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .chitFrostedGlass(
                                    shape = CircleShape,
                                    accentFill = true,
                                    elevation = 5.dp,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                profile.fullName.trim().take(1).uppercase().ifBlank { "C" },
                                style = MaterialTheme.typography.headlineMedium,
                                color = ChitTextPrimary,
                            )
                        }
                        Column(
                            modifier = Modifier.padding(start = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(profile.fullName, style = MaterialTheme.typography.titleLarge, color = ChitTextPrimary)
                            Text("@${profile.username}", style = MaterialTheme.typography.labelMedium, color = ChitAccentText)
                        }
                    }
                    if (profile.bio.isNotBlank()) {
                        Text(profile.bio, style = MaterialTheme.typography.bodyMedium, color = ChitTextPrimary)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Verified, contentDescription = null, tint = ChitSuccess, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(7.dp))
                        Text("Verified email", style = MaterialTheme.typography.labelMedium, color = ChitTextSecondary)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Email, contentDescription = null, tint = ChitAccentText, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(7.dp))
                        Text(profile.email.ifBlank { session.email }, style = MaterialTheme.typography.bodyMedium, color = ChitTextPrimary)
                    }
                    if (profile.city.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LocationCity, contentDescription = null, tint = ChitAccentText, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(7.dp))
                            Text(profile.city, style = MaterialTheme.typography.bodyMedium, color = ChitTextPrimary)
                        }
                    }
                }
            }

            // Passkeys & Biometric Liquid Glass Card
            val bioBoundToCurrent = BiometricPasskeyManager.isBoundToUser(context, session.userId)
            val bioBoundToOther = BiometricPasskeyManager.isBoundToAnotherUser(context, session.userId)
            val deviceCap = BiometricPasskeyManager.getCapability(context)

            ChitGlassPanel(
                liquidState = liquidState,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                elevation = 9.dp,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Passkey & Biometric", style = MaterialTheme.typography.titleMedium, color = ChitTextPrimary)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Key, contentDescription = null, tint = ChitAccentText, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("6-Digit PIN Passkey", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = ChitTextPrimary)
                                Text(
                                    if (profile.passkeyConfigured) "Active" else "Not configured",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (profile.passkeyConfigured) ChitSuccess else ChitDanger,
                                )
                            }
                        }
                        TextButton(onClick = { showChangePin = !showChangePin; securityMsg = "" }) {
                            Text(if (showChangePin) "Cancel" else "Change PIN", color = ChitAccentText)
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
                                colors = ButtonDefaults.buttonColors(containerColor = ChitAccent, contentColor = ChitTextPrimary),
                            ) { Text("Save new PIN", fontWeight = FontWeight.SemiBold) }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = ChitAccentText, modifier = Modifier.size(19.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Fingerprint Passkey (Optional)", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = ChitTextPrimary)
                            Text(
                                when {
                                    bioBoundToCurrent -> "Active · Bound exclusively to @${profile.username}"
                                    bioBoundToOther != null -> "Bound to @${bioBoundToOther.username.ifBlank { bioBoundToOther.email }} on this device"
                                    deviceCap == BiometricCapability.NONE -> "No biometric sensor enrolled on device"
                                    else -> "Optional fingerprint unlock (1 account max per device)"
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
                            Text(if (showEnableBioPin) "Cancel" else "Enable Fingerprint Passkey", color = ChitAccentText)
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
                                    colors = ButtonDefaults.buttonColors(containerColor = ChitAccent, contentColor = ChitTextPrimary),
                                ) { Text("Scan Fingerprint & Link", fontWeight = FontWeight.SemiBold) }
                            }
                        }
                    }

                    if (securityMsg.isNotBlank()) {
                        Text(
                            securityMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (securityIsError) ChitDanger else ChitSuccess,
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .chitFrostedGlass(
                        shape = RoundedCornerShape(18.dp),
                        accentFill = true,
                        elevation = 7.dp,
                    )
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { editing = true }
                    .padding(vertical = 15.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = ChitTextPrimary, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Edit profile",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = ChitTextPrimary,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .chitFrostedGlass(
                        shape = RoundedCornerShape(18.dp),
                        elevation = 4.dp,
                    )
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onSignOut)
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = ChitDanger, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Sign out",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = ChitDanger,
                    )
                }
            }
        }
    }
}
