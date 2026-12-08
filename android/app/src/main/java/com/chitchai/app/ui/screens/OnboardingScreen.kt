package com.chitchai.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.chitchai.app.data.AuthProfileClient
import com.chitchai.app.data.AuthResult
import com.chitchai.app.data.BiometricCapability
import com.chitchai.app.data.BiometricPasskeyManager
import com.chitchai.app.data.ResolvedAccount
import com.chitchai.app.data.UserProfile
import com.chitchai.app.data.UserSession
import com.chitchai.app.ui.components.ChitChaiLogoMark
import com.chitchai.app.ui.components.MinimalProfileForm
import com.chitchai.app.ui.theme.ChitAccent
import com.chitchai.app.ui.theme.ChitAccentMuted
import com.chitchai.app.ui.theme.ChitAccentText
import com.chitchai.app.ui.theme.ChitBackground
import com.chitchai.app.ui.theme.ChitBorderStrong
import com.chitchai.app.ui.theme.ChitBorderSubtle
import com.chitchai.app.ui.theme.ChitDanger
import com.chitchai.app.ui.theme.ChitOnAccent
import com.chitchai.app.ui.theme.ChitSuccess
import com.chitchai.app.ui.theme.ChitTextPrimary
import com.chitchai.app.ui.theme.ChitTextSecondary
import com.chitchai.app.ui.theme.LocalChitPalette
import io.github.fletchmckee.liquid.LiquidState
import io.github.fletchmckee.liquid.liquid
import io.github.fletchmckee.liquid.liquefiable
import io.github.fletchmckee.liquid.rememberLiquidState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class AuthStep {
    WELCOME,
    IDENTIFIER,
    VERIFY_EMAIL_OTP,
    VERIFY_PASSKEY,
    CREATE_PASSKEY,
    PROFILE_SETUP,
}

@Composable
fun OnboardingScreen(
    activeSession: UserSession?,
    activeProfile: UserProfile?,
    onSessionUpdated: (UserSession, UserProfile) -> Unit,
    onComplete: (UserSession, UserProfile) -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val focusManager = LocalFocusManager.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val liquidState = rememberLiquidState()

    var step by rememberSaveable(activeSession?.userId) {
        mutableStateOf(
            when {
                activeSession == null -> AuthStep.WELCOME
                activeProfile?.passkeyConfigured != true -> AuthStep.CREATE_PASSKEY
                activeProfile.profileCompleted != true -> AuthStep.PROFILE_SETUP
                else -> AuthStep.WELCOME
            },
        )
    }

    var identifier by rememberSaveable { mutableStateOf("") }
    var pendingEmail by rememberSaveable { mutableStateOf(activeSession?.email.orEmpty()) }
    var emailOtp by rememberSaveable { mutableStateOf("") }
    var pinVerifyInput by rememberSaveable { mutableStateOf("") }
    var newPin1 by rememberSaveable { mutableStateOf("") }
    var newPin2 by rememberSaveable { mutableStateOf("") }
    var enableBiometricOpt by rememberSaveable { mutableStateOf(false) }
    var resettingPasskey by rememberSaveable { mutableStateOf(false) }
    var resendSeconds by rememberSaveable { mutableIntStateOf(0) }

    var resolvedAccount by remember { mutableStateOf<ResolvedAccount?>(null) }
    var pendingSession by remember(activeSession?.userId) { mutableStateOf(activeSession) }
    var profileDraft by remember(activeProfile?.id) { mutableStateOf(activeProfile) }

    var busy by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf("") }
    var infoMsg by rememberSaveable { mutableStateOf("") }

    // Advance cleanly when user returns from email link callback
    LaunchedEffect(activeSession?.userId, activeProfile?.passkeyConfigured, activeProfile?.profileCompleted) {
        if (activeSession != null && activeProfile != null) {
            pendingSession = activeSession
            profileDraft = activeProfile
            pendingEmail = activeSession.email
            if (!activeProfile.passkeyConfigured) {
                step = AuthStep.CREATE_PASSKEY
            } else if (!activeProfile.profileCompleted) {
                step = AuthStep.PROFILE_SETUP
            }
        }
    }

    LaunchedEffect(resendSeconds) {
        if (resendSeconds > 0) {
            delay(1_000L)
            resendSeconds -= 1
        }
    }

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

    fun submitIdentifier() {
        if (busy) return
        val clean = identifier.trim()
        if (clean.isEmpty()) {
            error = "Enter your email address or @username."
            return
        }
        val looksLikeEmail = clean.contains("@") && !clean.startsWith("@")
        if (looksLikeEmail && !AuthProfileClient.EMAIL_REGEX.matches(clean.lowercase())) {
            error = "Enter a valid email address or your @username."
            return
        }
        focusManager.clearFocus()
        busy = true
        error = ""
        infoMsg = ""

        scope.launch {
            when (val res = AuthProfileClient.resolveLoginAccount(clean)) {
                is AuthResult.Success -> {
                    val account = res.data
                    resolvedAccount = account
                    if (account.exists && account.emailConfirmed && account.passkeyConfigured) {
                        busy = false
                        pendingEmail = account.email
                        pinVerifyInput = ""
                        step = AuthStep.VERIFY_PASSKEY
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    } else if (!looksLikeEmail) {
                        busy = false
                        error = "No Chit Chai account found for @$clean. Enter your email to register."
                    } else {
                        val normalizedEmail = clean.lowercase()
                        pendingEmail = normalizedEmail
                        when (val otpRes = AuthProfileClient.sendEmailVerificationOtp(normalizedEmail, createUser = true)) {
                            is AuthResult.Success -> {
                                busy = false
                                emailOtp = ""
                                resendSeconds = 30
                                resettingPasskey = false
                                step = AuthStep.VERIFY_EMAIL_OTP
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            is AuthResult.RateLimited -> {
                                busy = false
                                error = otpRes.message
                            }
                            is AuthResult.Error -> {
                                busy = false
                                error = otpRes.message
                            }
                            else -> busy = false
                        }
                    }
                }
                is AuthResult.Error -> {
                    busy = false
                    error = res.message
                }
                else -> busy = false
            }
        }
    }

    fun resendEmailOtp(createUser: Boolean) {
        if (busy || resendSeconds > 0 || pendingEmail.isBlank()) return
        busy = true
        error = ""
        infoMsg = ""
        scope.launch {
            when (val res = AuthProfileClient.sendEmailVerificationOtp(pendingEmail, createUser = createUser)) {
                is AuthResult.Success -> {
                    busy = false
                    resendSeconds = 30
                    infoMsg = "6-digit verification code re-sent to $pendingEmail."
                }
                is AuthResult.RateLimited -> {
                    busy = false
                    error = res.message
                }
                is AuthResult.Error -> {
                    busy = false
                    error = res.message
                }
                else -> busy = false
            }
        }
    }

    fun submitEmailOtp() {
        if (busy) return
        if (emailOtp.filter(Char::isDigit).length != 6) {
            error = "Enter the 6-digit verification code from your email."
            return
        }
        focusManager.clearFocus()
        busy = true
        error = ""
        infoMsg = ""

        scope.launch {
            when (val res = AuthProfileClient.verifyEmailOtp(pendingEmail, emailOtp)) {
                is AuthResult.Success -> {
                    val sess = res.data
                    pendingSession = sess
                    when (val pRes = AuthProfileClient.fetchProfile(sess)) {
                        is AuthResult.Success -> {
                            busy = false
                            val loaded = pRes.data
                            profileDraft = loaded
                            onSessionUpdated(sess, loaded)
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            step = when {
                                resettingPasskey || !loaded.passkeyConfigured -> {
                                    newPin1 = ""
                                    newPin2 = ""
                                    enableBiometricOpt = false
                                    AuthStep.CREATE_PASSKEY
                                }
                                !loaded.profileCompleted -> AuthStep.PROFILE_SETUP
                                else -> {
                                    onComplete(sess, loaded)
                                    AuthStep.PROFILE_SETUP
                                }
                            }
                        }
                        else -> {
                            busy = false
                            val emptyProfile = UserProfile(id = sess.userId, email = sess.email)
                            profileDraft = emptyProfile
                            onSessionUpdated(sess, emptyProfile)
                            newPin1 = ""
                            newPin2 = ""
                            step = AuthStep.CREATE_PASSKEY
                        }
                    }
                }
                is AuthResult.Error -> {
                    busy = false
                    error = res.message
                }
                else -> busy = false
            }
        }
    }

    fun submitCreatePasskey() {
        if (busy) return
        val sess = pendingSession ?: activeSession ?: return
        if (!AuthProfileClient.PIN6_REGEX.matches(newPin1)) {
            error = "Passkey must be 6 numeric digits."
            return
        }
        if (newPin1 != newPin2) {
            error = "Passkeys do not match."
            return
        }
        focusManager.clearFocus()
        busy = true
        error = ""
        infoMsg = ""
        val chosenPin = newPin1

        scope.launch {
            when (val res = AuthProfileClient.setPinPasskey(sess, chosenPin)) {
                is AuthResult.Success -> {
                    val baseProfile = (profileDraft ?: activeProfile ?: UserProfile(
                        id = sess.userId,
                        email = sess.email,
                    )).copy(passkeyConfigured = true)

                    if (enableBiometricOpt && activity != null) {
                        val derived = AuthProfileClient.derivePinPassword(chosenPin)
                        BiometricPasskeyManager.enrollBiometric(
                            activity = activity,
                            userId = sess.userId,
                            email = sess.email,
                            username = baseProfile.username,
                            derivedPinPassword = derived,
                            onSuccess = { credId, devHash ->
                                scope.launch {
                                    when (val bioRes = AuthProfileClient.registerBiometricPasskey(sess, credId, devHash)) {
                                        is AuthResult.Success -> {
                                            val updated = baseProfile.copy(biometricEnabled = true)
                                            profileDraft = updated
                                            onSessionUpdated(sess, updated)
                                            busy = false
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            if (updated.profileCompleted) onComplete(sess, updated)
                                            else step = AuthStep.PROFILE_SETUP
                                        }
                                        is AuthResult.DuplicateBiometric, is AuthResult.Error -> {
                                            BiometricPasskeyManager.clearVault(context)
                                            busy = false
                                            error = (bioRes as? AuthResult.DuplicateBiometric)?.message
                                                ?: (bioRes as? AuthResult.Error)?.message.orEmpty()
                                            profileDraft = baseProfile
                                            onSessionUpdated(sess, baseProfile)
                                            if (baseProfile.profileCompleted) onComplete(sess, baseProfile)
                                            else step = AuthStep.PROFILE_SETUP
                                        }
                                        else -> busy = false
                                    }
                                }
                            },
                            onError = { bioErr ->
                                busy = false
                                infoMsg = "PIN saved; biometric skipped ($bioErr)."
                                profileDraft = baseProfile
                                onSessionUpdated(sess, baseProfile)
                                if (baseProfile.profileCompleted) onComplete(sess, baseProfile)
                                else step = AuthStep.PROFILE_SETUP
                            },
                        )
                    } else {
                        busy = false
                        profileDraft = baseProfile
                        onSessionUpdated(sess, baseProfile)
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (baseProfile.profileCompleted) onComplete(sess, baseProfile)
                        else step = AuthStep.PROFILE_SETUP
                    }
                }
                is AuthResult.Error -> {
                    busy = false
                    error = res.message
                }
                else -> busy = false
            }
        }
    }

    fun submitPasskeyLogin(derivedPasswordOrNull: String? = null) {
        if (busy) return
        val emailTarget = resolvedAccount?.email?.ifBlank { pendingEmail } ?: pendingEmail
        if (emailTarget.isBlank()) {
            error = "Enter your email or @username first."
            return
        }
        if (derivedPasswordOrNull == null && !AuthProfileClient.PIN6_REGEX.matches(pinVerifyInput)) {
            error = "Enter your 6-digit passkey."
            return
        }

        focusManager.clearFocus()
        busy = true
        error = ""
        infoMsg = ""

        scope.launch {
            val res = if (derivedPasswordOrNull != null) {
                AuthProfileClient.signInWithDerivedCredential(emailTarget, derivedPasswordOrNull)
            } else {
                AuthProfileClient.signInWithPinPasskey(emailTarget, pinVerifyInput)
            }

            when (res) {
                is AuthResult.Success -> {
                    val sess = res.data
                    pendingSession = sess
                    val pRes = AuthProfileClient.fetchProfile(sess)
                    busy = false
                    val loaded = (pRes as? AuthResult.Success)?.data
                        ?: UserProfile(id = sess.userId, email = sess.email, passkeyConfigured = true)
                    profileDraft = loaded
                    onSessionUpdated(sess, loaded)
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (loaded.profileCompleted) {
                        onComplete(sess, loaded)
                    } else {
                        step = AuthStep.PROFILE_SETUP
                    }
                }
                is AuthResult.Error -> {
                    busy = false
                    error = if (derivedPasswordOrNull != null && res.message.lowercase().contains("incorrect")) {
                        "Your 6-digit passkey was changed on another device. Enter your current 6-digit passkey."
                    } else {
                        res.message
                    }
                }
                else -> busy = false
            }
        }
    }

    fun resetPasskeyViaEmail() {
        if (busy) return
        val targetEmail = resolvedAccount?.email?.ifBlank { pendingEmail } ?: pendingEmail
        if (targetEmail.isBlank()) return
        busy = true
        error = ""
        infoMsg = ""
        pendingEmail = targetEmail
        scope.launch {
            when (val res = AuthProfileClient.sendEmailVerificationOtp(targetEmail, createUser = false)) {
                is AuthResult.Success -> {
                    busy = false
                    resettingPasskey = true
                    emailOtp = ""
                    resendSeconds = 30
                    step = AuthStep.VERIFY_EMAIL_OTP
                    infoMsg = "6-digit code sent to $targetEmail."
                }
                is AuthResult.RateLimited -> {
                    busy = false
                    error = res.message
                }
                is AuthResult.Error -> {
                    busy = false
                    error = res.message
                }
                else -> busy = false
            }
        }
    }

    fun resetToIdentifier() {
        val token = pendingSession?.accessToken.orEmpty()
        pendingSession = null
        profileDraft = null
        resolvedAccount = null
        emailOtp = ""
        pinVerifyInput = ""
        newPin1 = ""
        newPin2 = ""
        error = ""
        infoMsg = ""
        step = AuthStep.IDENTIFIER
        if (token.isNotBlank()) scope.launch { AuthProfileClient.signOut(token) }
    }

    BackHandler(enabled = step != AuthStep.WELCOME) {
        when (step) {
            AuthStep.IDENTIFIER -> step = AuthStep.WELCOME
            AuthStep.VERIFY_EMAIL_OTP, AuthStep.VERIFY_PASSKEY -> resetToIdentifier()
            AuthStep.CREATE_PASSKEY, AuthStep.PROFILE_SETUP -> if (pendingSession == null) step = AuthStep.IDENTIFIER
            AuthStep.WELCOME -> Unit
        }
    }

    val palette = LocalChitPalette.current
    Box(
        modifier = Modifier.fillMaxSize().background(ChitBackground),
    ) {
        // The color field behind this layer gives the shader something to refract.
        Box(modifier = Modifier.fillMaxSize().liquefiable(liquidState)) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 90.dp, end = 10.dp)
                    .size(260.dp)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                palette.auroraPrimary.copy(alpha = (palette.auroraPrimary.alpha * 2.4f).coerceAtMost(0.55f)),
                                palette.auroraPrimary,
                                Color.Transparent,
                            ),
                        ),
                        CircleShape,
                    ),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 8.dp, bottom = 90.dp)
                    .size(230.dp)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                palette.auroraSecondary.copy(alpha = (palette.auroraSecondary.alpha * 2.0f).coerceAtMost(0.45f)),
                                palette.auroraSecondary,
                                Color.Transparent,
                            ),
                        ),
                        CircleShape,
                    ),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ChitChaiLogoMark(size = 38.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            "Chit Chai",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = ChitTextPrimary,
                        )
                        Text(
                            "TALK",
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 1.4.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = ChitAccentText,
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = when (step) {
                            AuthStep.WELCOME -> "Conversations start here."
                            AuthStep.IDENTIFIER -> "Continue with email."
                            AuthStep.VERIFY_EMAIL_OTP -> "Verify your email."
                            AuthStep.VERIFY_PASSKEY -> "Welcome back."
                            AuthStep.CREATE_PASSKEY -> "Create your passkey."
                            AuthStep.PROFILE_SETUP -> "Set up your profile."
                        },
                        style = MaterialTheme.typography.headlineLarge,
                        color = ChitTextPrimary,
                    )
                    Text(
                        text = when (step) {
                            AuthStep.WELCOME -> "A quiet space for private threads and branched communities."
                            AuthStep.IDENTIFIER -> "Enter your email to register, or your email / @username to sign in."
                            AuthStep.VERIFY_EMAIL_OTP -> "Enter the 6-digit code sent to $pendingEmail or confirm via link in email."
                            AuthStep.VERIFY_PASSKEY -> "Verify with your 6-digit passkey or linked biometric."
                            AuthStep.CREATE_PASSKEY -> "Set a 6-digit PIN passkey (plus optional fingerprint) to secure your account."
                            AuthStep.PROFILE_SETUP -> "Choose your display name, unique handle, and Stall intro."
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = ChitTextSecondary,
                    )
                }
            }

            AuthGlassPanel(
                liquidState = liquidState,
                modifier = Modifier.fillMaxWidth().padding(vertical = 22.dp),
            ) {
                AnimatedContent(targetState = step, label = "emailPasskeySteps") { currentStep ->
                    when (currentStep) {
                        AuthStep.WELCOME -> {
                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                Text(
                                    "Email OTP + 6-digit passkey access.",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ChitTextPrimary,
                                )
                                Text(
                                    "New emails verify once and create a personal 6-digit passkey with optional fingerprint unlock.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ChitTextSecondary,
                                )
                                PrimaryAuthButton(
                                    label = "Continue with email",
                                    onClick = {
                                        error = ""
                                        step = AuthStep.IDENTIFIER
                                    },
                                )
                            }
                        }

                        AuthStep.IDENTIFIER -> {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                OutlinedTextField(
                                    value = identifier,
                                    onValueChange = {
                                        identifier = it.take(80)
                                        error = ""
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Email or @username") },
                                    placeholder = { Text("you@example.com or kabir_m") },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Email, contentDescription = null, tint = ChitAccentText)
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Email,
                                        imeAction = ImeAction.Done,
                                    ),
                                    keyboardActions = KeyboardActions(onDone = { submitIdentifier() }),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = fieldColors,
                                )
                                if (error.isNotBlank()) AuthErrorText(error)
                                PrimaryAuthButton(
                                    label = "Continue",
                                    loading = busy,
                                    onClick = { submitIdentifier() },
                                )
                                TextButton(
                                    onClick = { step = AuthStep.WELCOME; error = "" },
                                    modifier = Modifier.align(Alignment.CenterHorizontally),
                                ) { Text("Back", color = ChitTextSecondary) }
                            }
                        }

                        AuthStep.VERIFY_EMAIL_OTP -> {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(ChitAccentMuted)
                                        .border(1.dp, ChitAccent.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Icon(Icons.Rounded.MarkEmailRead, contentDescription = null, tint = ChitAccentText, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "Enter the 6-digit verification code sent to $pendingEmail (check Spam/Updates if missing).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ChitTextPrimary,
                                    )
                                }
                                OutlinedTextField(
                                    value = emailOtp,
                                    onValueChange = {
                                        emailOtp = it.filter(Char::isDigit).take(6)
                                        error = ""
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("6-digit verification code") },
                                    placeholder = { Text("123456") },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Email, contentDescription = null, tint = ChitAccentText)
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Done,
                                    ),
                                    keyboardActions = KeyboardActions(onDone = { submitEmailOtp() }),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = fieldColors,
                                )
                                if (infoMsg.isNotBlank()) Text(infoMsg, style = MaterialTheme.typography.bodySmall, color = ChitSuccess)
                                if (error.isNotBlank()) AuthErrorText(error)
                                PrimaryAuthButton(
                                    label = "Verify email & continue",
                                    loading = busy,
                                    onClick = { submitEmailOtp() },
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    TextButton(onClick = { resetToIdentifier() }) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Change email")
                                    }
                                    TextButton(
                                        enabled = resendSeconds == 0 && !busy,
                                        onClick = { resendEmailOtp(createUser = !resettingPasskey) },
                                    ) {
                                        Text(if (resendSeconds > 0) "Resend in ${resendSeconds}s" else "Resend code")
                                    }
                                }
                            }
                        }

                        AuthStep.CREATE_PASSKEY -> {
                            val sess = pendingSession ?: activeSession
                            val uid = sess?.userId.orEmpty()
                            val bioOther = if (uid.isNotBlank()) BiometricPasskeyManager.isBoundToAnotherUser(context, uid) else null
                            val bioCap = BiometricPasskeyManager.getCapability(context)
                            val canOfferBio = bioOther == null && bioCap != BiometricCapability.NONE && activity != null

                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ChitSuccess, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        "Verified · ${sess?.email ?: pendingEmail}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ChitTextSecondary,
                                    )
                                }
                                OutlinedTextField(
                                    value = newPin1,
                                    onValueChange = {
                                        newPin1 = it.filter(Char::isDigit).take(6)
                                        error = ""
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Create 6-digit passkey") },
                                    placeholder = { Text("6 numeric digits") },
                                    leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null, tint = ChitAccentText) },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Next),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = fieldColors,
                                )
                                OutlinedTextField(
                                    value = newPin2,
                                    onValueChange = {
                                        newPin2 = it.filter(Char::isDigit).take(6)
                                        error = ""
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Confirm 6-digit passkey") },
                                    placeholder = { Text("Re-enter 6 digits") },
                                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = ChitAccentText) },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = { submitCreatePasskey() }),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = fieldColors,
                                )
                                Surface(
                                    shape = RoundedCornerShape(15.dp),
                                    color = if (enableBiometricOpt) ChitAccentMuted else palette.surface.copy(alpha = 0.78f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (enableBiometricOpt) ChitAccent else ChitBorderSubtle,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = canOfferBio) { enableBiometricOpt = !enableBiometricOpt },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            Icons.Rounded.Fingerprint,
                                            contentDescription = null,
                                            tint = if (canOfferBio) ChitAccentText else ChitTextSecondary,
                                            modifier = Modifier.size(21.dp),
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                "Add Fingerprint Passkey (Optional)",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = ChitTextPrimary,
                                            )
                                            Text(
                                                when {
                                                    bioOther != null ->
                                                        "Already bound to @${bioOther.username.ifBlank { bioOther.email }} on this phone (1 account max)."
                                                    bioCap == BiometricCapability.NONE -> "No biometric sensor enrolled on device."
                                                    else -> "Bound exclusively to this single Chit Chai account."
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (bioOther != null) ChitDanger else ChitTextSecondary,
                                            )
                                        }
                                        if (canOfferBio) {
                                            Checkbox(
                                                checked = enableBiometricOpt,
                                                onCheckedChange = { enableBiometricOpt = it },
                                                colors = CheckboxDefaults.colors(
                                                    checkedColor = ChitAccent,
                                                    checkmarkColor = ChitTextPrimary,
                                                ),
                                            )
                                        }
                                    }
                                }
                                if (infoMsg.isNotBlank()) Text(infoMsg, style = MaterialTheme.typography.bodySmall, color = ChitTextSecondary)
                                if (error.isNotBlank()) AuthErrorText(error)
                                PrimaryAuthButton(
                                    label = "Save passkey & continue",
                                    loading = busy,
                                    onClick = { submitCreatePasskey() },
                                )
                            }
                        }

                        AuthStep.VERIFY_PASSKEY -> {
                            val account = resolvedAccount
                            val emailTarget = account?.email?.ifBlank { pendingEmail } ?: pendingEmail
                            val displayName = account?.fullName?.ifBlank { account.username.ifBlank { emailTarget } } ?: emailTarget
                            val canBiometric = account != null &&
                                activity != null &&
                                account.biometricEnabled &&
                                BiometricPasskeyManager.canUnlockForUser(context, account.userId, account.biometricCredentialId)
                            val boundOther = account?.let { BiometricPasskeyManager.isBoundToAnotherUser(context, it.userId) }

                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(palette.cardSurface)
                                        .border(1.dp, palette.glassBorderNeutral, RoundedCornerShape(18.dp))
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier.size(44.dp).clip(CircleShape).background(ChitAccentMuted),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            displayName.take(1).uppercase().ifBlank { "C" },
                                            style = MaterialTheme.typography.titleLarge,
                                            color = ChitTextPrimary,
                                        )
                                    }
                                    Column(modifier = Modifier.padding(start = 12.dp)) {
                                        Text(displayName, style = MaterialTheme.typography.titleMedium, color = ChitTextPrimary)
                                        Text(
                                            if (!account?.username.isNullOrBlank()) "@${account?.username} · $emailTarget" else emailTarget,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ChitAccentText,
                                        )
                                    }
                                }

                                if (canBiometric) {
                                    Button(
                                        enabled = !busy,
                                        onClick = {
                                            if (activity == null || account == null) return@Button
                                            BiometricPasskeyManager.authenticateForAccount(
                                                activity = activity,
                                                expectedUserId = account.userId,
                                                displayAccountLabel = displayName,
                                                onSuccess = { derived -> submitPasskeyLogin(derived) },
                                                onError = { bioErr -> error = bioErr },
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(15.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = ChitAccent, contentColor = ChitOnAccent),
                                        contentPadding = PaddingValues(vertical = 15.dp),
                                    ) {
                                        Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Unlock with Fingerprint Passkey", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        HorizontalDivider(modifier = Modifier.weight(1f), color = ChitBorderSubtle)
                                        Text("OR PIN PASSKEY", style = MaterialTheme.typography.labelSmall, color = ChitTextSecondary)
                                        HorizontalDivider(modifier = Modifier.weight(1f), color = ChitBorderSubtle)
                                    }
                                } else if (boundOther != null) {
                                    Text(
                                        "Biometric on this phone is bound to @${boundOther.username.ifBlank { boundOther.email }}. Enter your 6-digit PIN passkey.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ChitTextSecondary,
                                    )
                                }

                                OutlinedTextField(
                                    value = pinVerifyInput,
                                    onValueChange = {
                                        pinVerifyInput = it.filter(Char::isDigit).take(6)
                                        error = ""
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("6-digit passkey") },
                                    placeholder = { Text("••••••") },
                                    leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null, tint = ChitAccentText) },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = { submitPasskeyLogin() }),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = fieldColors,
                                )

                                if (error.isNotBlank()) AuthErrorText(error)

                                if (canBiometric) {
                                    OutlinedButton(
                                        enabled = !busy,
                                        onClick = { submitPasskeyLogin() },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(15.dp),
                                        border = BorderStroke(1.dp, ChitBorderStrong),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ChitTextPrimary),
                                        contentPadding = PaddingValues(vertical = 13.dp),
                                    ) {
                                        Text(if (busy) "Verifying…" else "Verify PIN passkey")
                                    }
                                } else {
                                    PrimaryAuthButton(
                                        label = "Verify passkey & sign in",
                                        loading = busy,
                                        onClick = { submitPasskeyLogin() },
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    TextButton(onClick = { resetToIdentifier() }) { Text("Switch account", color = ChitTextSecondary) }
                                    TextButton(enabled = !busy, onClick = { resetPasskeyViaEmail() }) {
                                        Text("Forgot passkey?", color = ChitAccentText)
                                    }
                                }
                            }
                        }

                        AuthStep.PROFILE_SETUP -> {
                            val session = pendingSession ?: activeSession
                            val profile = profileDraft ?: activeProfile ?: session?.let {
                                UserProfile(id = it.userId, email = it.email, passkeyConfigured = true)
                            }
                            if (session != null && profile != null) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = Color(0xFF16834A),
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            "Verified & passkey locked · ${session.email}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ChitTextSecondary,
                                        )
                                    }
                                    MinimalProfileForm(
                                        session = session,
                                        initialProfile = profile,
                                        submitLabel = "Create profile",
                                        onSaved = { saved -> onComplete(session, saved) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Text(
                "One biometric passkey belongs strictly to one Chit Chai account.",
                modifier = Modifier.align(Alignment.CenterHorizontally),
                style = MaterialTheme.typography.labelSmall,
                color = ChitTextSecondary.copy(alpha = 0.8f),
            )
        }
    }
}

@Composable
private fun AuthGlassPanel(
    liquidState: LiquidState,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalChitPalette.current
    val shape = RoundedCornerShape(30.dp)
    Column(
        modifier = modifier
            .background(
                if (palette.isDark) palette.surfaceElevated.copy(alpha = 0.56f) else Color.White.copy(alpha = 0.26f),
                shape,
            )
            .liquid(liquidState) {
                this.shape = shape
                frost = 8.dp
                refraction = 0.34f
                curve = 0.22f
                edge = 0.032f
                dispersion = 0.025f
                saturation = 1.12f
                contrast = 1.03f
                tint = if (palette.isDark) palette.surfaceElevated.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.09f)
            }
            .border(
                brush = Brush.linearGradient(
                    listOf(
                        palette.glassRimBright,
                        palette.glassRimSoft,
                        palette.glassBorderNeutral,
                    ),
                ),
                width = 1.dp,
                shape = shape,
            )
            .padding(20.dp),
        content = content,
    )
}

@Composable
private fun PrimaryAuthButton(
    label: String,
    onClick: () -> Unit,
    loading: Boolean = false,
) {
    Button(
        onClick = onClick,
        enabled = !loading,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(15.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = ChitAccent,
            contentColor = ChitOnAccent,
        ),
        contentPadding = PaddingValues(vertical = 15.dp),
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = ChitOnAccent,
                strokeWidth = 2.dp,
            )
            Spacer(modifier = Modifier.width(9.dp))
            Text("Please wait…", fontWeight = FontWeight.SemiBold)
        } else {
            Text(label, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
            Spacer(modifier = Modifier.width(7.dp))
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun AuthErrorText(message: String) {
    Text(message, style = MaterialTheme.typography.bodySmall, color = ChitDanger)
}
