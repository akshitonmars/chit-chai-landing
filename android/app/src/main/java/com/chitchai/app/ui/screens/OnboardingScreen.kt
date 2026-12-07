package com.chitchai.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chitchai.app.data.AuthProfileClient
import com.chitchai.app.data.AuthResult
import com.chitchai.app.data.UserProfile
import com.chitchai.app.data.UserSession
import com.chitchai.app.ui.components.ChitChaiLogoMark
import com.chitchai.app.ui.components.MinimalProfileForm
import com.chitchai.app.ui.theme.ChitAccent
import com.chitchai.app.ui.theme.ChitAccentMuted
import com.chitchai.app.ui.theme.ChitAccentText
import com.chitchai.app.ui.theme.ChitBackground
import com.chitchai.app.ui.theme.ChitBorderStrong
import com.chitchai.app.ui.theme.ChitDanger
import com.chitchai.app.ui.theme.ChitTextPrimary
import com.chitchai.app.ui.theme.ChitTextSecondary
import io.github.fletchmckee.liquid.LiquidState
import io.github.fletchmckee.liquid.liquid
import io.github.fletchmckee.liquid.liquefiable
import io.github.fletchmckee.liquid.rememberLiquidState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class AuthStep {
    WELCOME,
    PHONE,
    OTP,
    EXISTING_PROFILE,
    PROFILE_SETUP,
}

private val COUNTRY_CODES = listOf("+91", "+1", "+44", "+65")

@Composable
fun OnboardingScreen(
    activeSession: UserSession?,
    activeProfile: UserProfile?,
    onComplete: (UserSession, UserProfile) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val liquidState = rememberLiquidState()

    var step by rememberSaveable(activeSession?.userId) {
        mutableStateOf(
            when {
                activeSession == null -> AuthStep.WELCOME
                activeProfile?.profileCompleted == true -> AuthStep.EXISTING_PROFILE
                else -> AuthStep.PROFILE_SETUP
            },
        )
    }
    var countryCode by rememberSaveable { mutableStateOf("+91") }
    var phoneDigits by rememberSaveable { mutableStateOf("") }
    var otp by rememberSaveable { mutableStateOf("") }
    var resendSeconds by rememberSaveable { mutableIntStateOf(0) }
    var pendingSession by remember(activeSession?.userId) { mutableStateOf(activeSession) }
    var profileDraft by remember(activeProfile?.id) { mutableStateOf(activeProfile) }
    var sendingCode by rememberSaveable { mutableStateOf(false) }
    var verifyingCode by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(resendSeconds) {
        if (resendSeconds > 0) {
            delay(1_000L)
            resendSeconds -= 1
        }
    }

    val e164Phone = AuthProfileClient.formatE164Phone(countryCode, phoneDigits)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ChitTextPrimary,
        unfocusedBorderColor = ChitBorderStrong,
        focusedLabelColor = ChitTextSecondary,
        unfocusedLabelColor = ChitTextSecondary,
        focusedTextColor = ChitTextPrimary,
        unfocusedTextColor = ChitTextPrimary,
        cursorColor = ChitTextPrimary,
        focusedContainerColor = Color.White.copy(alpha = 0.24f),
        unfocusedContainerColor = Color.White.copy(alpha = 0.24f),
    )

    fun requestOtp() {
        if (sendingCode) return
        if (phoneDigits.filter(Char::isDigit).length < 7) {
            error = "Enter a valid phone number."
            return
        }
        focusManager.clearFocus()
        sendingCode = true
        error = ""
        scope.launch {
            when (val result = AuthProfileClient.sendPhoneOtp(e164Phone)) {
                is AuthResult.Success -> {
                    sendingCode = false
                    otp = ""
                    resendSeconds = 30
                    step = AuthStep.OTP
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                is AuthResult.SmsProviderUnavailable -> {
                    sendingCode = false
                    error = result.message
                }
                is AuthResult.AccountNotFound -> {
                    sendingCode = false
                    error = result.message
                }
                is AuthResult.Error -> {
                    sendingCode = false
                    error = result.message
                }
            }
        }
    }

    fun verifyOtp() {
        if (verifyingCode) return
        if (otp.filter(Char::isDigit).length != 6) {
            error = "Enter the 6-digit code."
            return
        }
        focusManager.clearFocus()
        verifyingCode = true
        error = ""
        scope.launch {
            when (val result = AuthProfileClient.verifyPhoneOtp(e164Phone, otp)) {
                is AuthResult.Success -> {
                    val verifiedSession = result.data
                    when (val profileResult = AuthProfileClient.fetchProfile(verifiedSession)) {
                        is AuthResult.Success -> {
                            pendingSession = verifiedSession
                            profileDraft = profileResult.data
                            verifyingCode = false
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            step = if (profileResult.data.profileCompleted) {
                                AuthStep.EXISTING_PROFILE
                            } else {
                                AuthStep.PROFILE_SETUP
                            }
                        }
                        is AuthResult.Error -> {
                            verifyingCode = false
                            error = profileResult.message
                        }
                        else -> {
                            verifyingCode = false
                            error = "Unable to load your profile."
                        }
                    }
                }
                is AuthResult.Error -> {
                    verifyingCode = false
                    error = result.message
                }
                else -> {
                    verifyingCode = false
                    error = "Unable to verify this code."
                }
            }
        }
    }

    fun resetToPhone() {
        val token = pendingSession?.accessToken.orEmpty()
        pendingSession = null
        profileDraft = null
        otp = ""
        error = ""
        step = AuthStep.PHONE
        if (token.isNotBlank()) scope.launch { AuthProfileClient.signOut(token) }
    }

    BackHandler(enabled = step != AuthStep.WELCOME) {
        when (step) {
            AuthStep.PHONE -> step = AuthStep.WELCOME
            AuthStep.OTP -> {
                otp = ""
                error = ""
                step = AuthStep.PHONE
            }
            AuthStep.EXISTING_PROFILE -> resetToPhone()
            AuthStep.PROFILE_SETUP -> if (pendingSession == null) step = AuthStep.PHONE
            AuthStep.WELCOME -> Unit
        }
    }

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
                            listOf(Color(0x66FFD76A), Color(0x18FFD76A), Color.Transparent),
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
                            listOf(Color(0x3387B8D9), Color(0x127AB1CE), Color.Transparent),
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
                            AuthStep.PHONE -> "Continue with your number."
                            AuthStep.OTP -> "One quick verification."
                            AuthStep.EXISTING_PROFILE -> "Welcome back."
                            AuthStep.PROFILE_SETUP -> "Set up your profile."
                        },
                        style = MaterialTheme.typography.headlineLarge,
                        color = ChitTextPrimary,
                    )
                    Text(
                        text = when (step) {
                            AuthStep.WELCOME -> "A simple place for your private chats and communities."
                            AuthStep.PHONE -> "We’ll send a one-time code to verify your phone number."
                            AuthStep.OTP -> "Enter the code sent to $e164Phone."
                            AuthStep.EXISTING_PROFILE -> "Do you want to continue with your profile?"
                            AuthStep.PROFILE_SETUP -> "Choose the name and username people will see."
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = ChitTextSecondary,
                    )
                }
            }

            AuthGlassPanel(
                liquidState = liquidState,
                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
            ) {
                AnimatedContent(targetState = step, label = "phoneAuthSteps") { currentStep ->
                    when (currentStep) {
                        AuthStep.WELCOME -> {
                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                Text(
                                    "Your number is your sign-in.",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ChitTextPrimary,
                                )
                                Text(
                                    "No password and no separate login or sign-up choice.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ChitTextSecondary,
                                )
                                PrimaryAuthButton(
                                    label = "Continue with phone number",
                                    onClick = {
                                        error = ""
                                        step = AuthStep.PHONE
                                    },
                                )
                            }
                        }

                        AuthStep.PHONE -> {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    COUNTRY_CODES.forEach { code ->
                                        val selected = countryCode == code
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (selected) ChitTextPrimary else Color.White.copy(alpha = 0.45f))
                                                .border(
                                                    1.dp,
                                                    if (selected) ChitTextPrimary else ChitBorderStrong,
                                                    RoundedCornerShape(10.dp),
                                                )
                                                .clickable { countryCode = code },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                code,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = if (selected) Color.White else ChitTextSecondary,
                                            )
                                        }
                                    }
                                }
                                OutlinedTextField(
                                    value = phoneDigits,
                                    onValueChange = {
                                        phoneDigits = it.filter(Char::isDigit).take(14)
                                        error = ""
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Phone number") },
                                    placeholder = { Text("98765 43210") },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Phone, contentDescription = null, tint = ChitAccentText)
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Phone,
                                        imeAction = ImeAction.Done,
                                    ),
                                    keyboardActions = KeyboardActions(onDone = { requestOtp() }),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = fieldColors,
                                )
                                if (error.isNotBlank()) AuthErrorText(error)
                                PrimaryAuthButton(
                                    label = "Send verification code",
                                    loading = sendingCode,
                                    onClick = { requestOtp() },
                                )
                                TextButton(
                                    onClick = { step = AuthStep.WELCOME; error = "" },
                                    modifier = Modifier.align(Alignment.CenterHorizontally),
                                ) { Text("Back", color = ChitTextSecondary) }
                            }
                        }

                        AuthStep.OTP -> {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                OutlinedTextField(
                                    value = otp,
                                    onValueChange = {
                                        otp = it.filter(Char::isDigit).take(6)
                                        error = ""
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("6-digit code") },
                                    placeholder = { Text("123456") },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Sms, contentDescription = null, tint = ChitAccentText)
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Done,
                                    ),
                                    keyboardActions = KeyboardActions(onDone = { verifyOtp() }),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = fieldColors,
                                )
                                if (AuthProfileClient.isConfiguredTestNumber(e164Phone)) {
                                    Text(
                                        "Test OTP is enabled for this configured number: 123456",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ChitAccentText,
                                    )
                                }
                                if (error.isNotBlank()) AuthErrorText(error)
                                PrimaryAuthButton(
                                    label = "Verify and continue",
                                    loading = verifyingCode,
                                    onClick = { verifyOtp() },
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    TextButton(onClick = { resetToPhone() }) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Change number")
                                    }
                                    TextButton(
                                        enabled = resendSeconds == 0 && !sendingCode,
                                        onClick = { requestOtp() },
                                    ) {
                                        Text(if (resendSeconds > 0) "Resend in ${resendSeconds}s" else "Resend code")
                                    }
                                }
                            }
                        }

                        AuthStep.EXISTING_PROFILE -> {
                            val session = pendingSession
                            val profile = profileDraft
                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                if (profile != null) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(Color.White.copy(alpha = 0.38f))
                                            .border(1.dp, Color.White.copy(alpha = 0.72f), RoundedCornerShape(18.dp))
                                            .padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(CircleShape)
                                                .background(ChitAccentMuted),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                profile.fullName.trim().take(1).uppercase().ifBlank { "C" },
                                                style = MaterialTheme.typography.titleLarge,
                                                color = ChitTextPrimary,
                                            )
                                        }
                                        Column(
                                            modifier = Modifier.padding(start = 12.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Text(profile.fullName, style = MaterialTheme.typography.titleMedium, color = ChitTextPrimary)
                                            Text("@${profile.username}", style = MaterialTheme.typography.labelMedium, color = ChitAccentText)
                                            Text(profile.phone, style = MaterialTheme.typography.labelSmall, color = ChitTextSecondary)
                                        }
                                    }
                                }
                                PrimaryAuthButton(
                                    label = "Continue with this profile",
                                    onClick = {
                                        if (session != null && profile != null) onComplete(session, profile)
                                    },
                                )
                                TextButton(
                                    onClick = { resetToPhone() },
                                    modifier = Modifier.align(Alignment.CenterHorizontally),
                                ) { Text("Use a different number", color = ChitTextSecondary) }
                            }
                        }

                        AuthStep.PROFILE_SETUP -> {
                            val session = pendingSession
                            val profile = profileDraft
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
                                            "Phone verified · ${AuthProfileClient.formatDisplayPhone(session.phone)}",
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
                "Phone verification keeps your account connected to you.",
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
    val shape = RoundedCornerShape(30.dp)
    Column(
        modifier = modifier
            .background(Color.White.copy(alpha = 0.26f), shape)
            .liquid(liquidState) {
                this.shape = shape
                frost = 8.dp
                refraction = 0.34f
                curve = 0.22f
                edge = 0.032f
                dispersion = 0.025f
                saturation = 1.12f
                contrast = 1.03f
                tint = Color.White.copy(alpha = 0.09f)
            }
            .border(
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.94f),
                        Color.White.copy(alpha = 0.26f),
                        Color.White.copy(alpha = 0.62f),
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
            contentColor = ChitTextPrimary,
        ),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 15.dp),
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = ChitTextPrimary,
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
