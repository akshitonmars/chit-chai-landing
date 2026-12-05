package com.chitchai.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.chitchai.app.ui.components.ChitCard
import com.chitchai.app.ui.components.ChitChaiLogoMark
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
import com.chitchai.app.ui.theme.ChitSurfaceElevated
import com.chitchai.app.ui.theme.ChitTextPrimary
import com.chitchai.app.ui.theme.ChitTextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class OnboardingSlide(
    val eyebrow: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val icon: ImageVector,
)

private enum class OnboardingAuthStep {
    PHONE_ENTRY,
    OTP_VERIFY,
    PROFILE_SETUP,
}

private val ONBOARDING_SLIDES = listOf(
    OnboardingSlide(
        eyebrow = "Welcome to Chit Chai",
        title = "Good conversations deserve better spaces.",
        subtitle = "Start with quiet 1-on-1 chats or step into lively city Stalls—designed for belonging without the group chat chaos.",
        badge = "TALK · Independent",
        icon = Icons.Rounded.ChatBubbleOutline,
    ),
    OnboardingSlide(
        eyebrow = "Branch Like Code",
        title = "Stalls grow cleanly into Sub-Stalls.",
        subtitle = "Instead of drowning everyone in one noisy timeline, growing Stalls branch by topic, city meetup, or marketplace thread.",
        badge = "Root -> Sub-Stalls",
        icon = Icons.Rounded.AccountTree,
    ),
    OnboardingSlide(
        eyebrow = "Privacy & Keepers",
        title = "Public, anonymous, or invite-only.",
        subtitle = "Switch identity per Stall, discover nearby communities by broad area zones only, and rely on accountable Keepers.",
        badge = "Your identity, your choice",
        icon = Icons.Rounded.Shield,
    ),
)

private val COUNTRY_CODES = listOf("+91", "+1", "+44", "+65")

@Composable
fun OnboardingScreen(
    activeSession: UserSession?,
    activeProfile: UserProfile?,
    onAuthCompleted: (UserSession, UserProfile) -> Unit,
    onFinishOnboarding: () -> Unit,
    onOpenEmailWaitlist: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { ONBOARDING_SLIDES.size })

    var authStep by rememberSaveable(activeSession?.userId) {
        mutableStateOf(
            if (activeSession != null && activeProfile?.profileCompleted != true) {
                OnboardingAuthStep.PROFILE_SETUP
            } else {
                OnboardingAuthStep.PHONE_ENTRY
            }
        )
    }

    var isSignUpMode by rememberSaveable { mutableStateOf(true) }
    var countryCode by rememberSaveable { mutableStateOf("+91") }
    var phoneDigits by rememberSaveable { mutableStateOf("") }
    var otpCode by rememberSaveable { mutableStateOf("") }
    var resendSecondsLeft by rememberSaveable { mutableIntStateOf(0) }

    var sessionObj by remember(activeSession?.userId) {
        mutableStateOf<UserSession?>(activeSession)
    }
    var profileDraft by remember(activeProfile?.id) {
        mutableStateOf<UserProfile?>(activeProfile)
    }

    var loadingOtpSend by rememberSaveable { mutableStateOf(false) }
    var loadingOtpVerify by rememberSaveable { mutableStateOf(false) }
    var authError by rememberSaveable { mutableStateOf("") }
    var showSmsProviderHelper by rememberSaveable { mutableStateOf(false) }
    var showOfferSwitchToSignUp by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(resendSecondsLeft) {
        if (resendSecondsLeft > 0) {
            delay(1_000L)
            resendSecondsLeft -= 1
        }
    }

    val currentE164Phone = AuthProfileClient.formatE164Phone(countryCode, phoneDigits)

    fun requestOtp() {
        if (loadingOtpSend) return
        val cleanDigits = phoneDigits.filter { it.isDigit() }
        if (cleanDigits.length < 7) {
            authError = "Enter a valid mobile number (at least 7 digits)."
            return
        }
        focusManager.clearFocus()
        loadingOtpSend = true
        authError = ""
        showSmsProviderHelper = false
        showOfferSwitchToSignUp = false

        scope.launch {
            when (val res = AuthProfileClient.sendPhoneOtp(currentE164Phone, isSignUpMode)) {
                is AuthResult.Success -> {
                    loadingOtpSend = false
                    otpCode = ""
                    resendSecondsLeft = 30
                    authStep = OnboardingAuthStep.OTP_VERIFY
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                is AuthResult.SmsProviderUnavailable -> {
                    loadingOtpSend = false
                    authError = res.message
                    showSmsProviderHelper = true
                }
                is AuthResult.AccountNotFound -> {
                    loadingOtpSend = false
                    authError = res.message
                    showOfferSwitchToSignUp = true
                }
                is AuthResult.Error -> {
                    loadingOtpSend = false
                    authError = res.message
                }
            }
        }
    }

    fun verifyOtpCode() {
        if (loadingOtpVerify) return
        val cleanOtp = otpCode.filter { it.isDigit() }
        if (cleanOtp.length != 6) {
            authError = "Enter the 6-digit verification code."
            return
        }
        focusManager.clearFocus()
        loadingOtpVerify = true
        authError = ""

        scope.launch {
            when (val res = AuthProfileClient.verifyPhoneOtp(currentE164Phone, cleanOtp)) {
                is AuthResult.Success -> {
                    val session = res.data
                    sessionObj = session
                    when (val profileRes = AuthProfileClient.fetchProfile(session)) {
                        is AuthResult.Success -> {
                            loadingOtpVerify = false
                            val loaded = profileRes.data
                            profileDraft = loaded
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onAuthCompleted(session, loaded)
                            if (loaded.profileCompleted) {
                                onFinishOnboarding()
                            } else {
                                authStep = OnboardingAuthStep.PROFILE_SETUP
                            }
                        }
                        is AuthResult.Error -> {
                            loadingOtpVerify = false
                            val emptyProfile = UserProfile(
                                id = session.userId,
                                phone = AuthProfileClient.formatDisplayPhone(session.phone),
                            )
                            profileDraft = emptyProfile
                            onAuthCompleted(session, emptyProfile)
                            authStep = OnboardingAuthStep.PROFILE_SETUP
                        }
                        else -> loadingOtpVerify = false
                    }
                }
                is AuthResult.Error -> {
                    loadingOtpVerify = false
                    authError = res.message
                }
                else -> loadingOtpVerify = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ChitBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Top Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ChitChaiLogoMark(size = 34.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Chit Chai",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = ChitTextPrimary,
                )
            }
            TextButton(onClick = onFinishOnboarding) {
                Text(
                    text = if (authStep == OnboardingAuthStep.PROFILE_SETUP) "Do Later" else "Skip",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = ChitTextSecondary,
                )
            }
        }

        AnimatedContent(targetState = authStep, label = "onboardingAuthStep") { step ->
            when (step) {
                OnboardingAuthStep.PROFILE_SETUP -> {
                    val activeSess = sessionObj ?: activeSession
                    val activeDraft = profileDraft ?: activeProfile ?: activeSess?.let {
                        UserProfile(
                            id = it.userId,
                            phone = AuthProfileClient.formatDisplayPhone(it.phone),
                        )
                    }
                    if (activeSess != null && activeDraft != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            SectionEyebrow(text = "Step 2 of 2 · Complete Your Profile")
                            Text(
                                text = "Set up your Chit Chai identity.",
                                style = MaterialTheme.typography.headlineMedium,
                                color = ChitTextPrimary,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = null,
                                    tint = ChitSuccess,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Mobile verified: ${AuthProfileClient.formatDisplayPhone(activeSess.phone)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ChitSuccess,
                                )
                            }

                            ProfileSetupForm(
                                session = activeSess,
                                initialProfile = activeDraft,
                                submitLabel = "Save Profile & Enter Chit Chai",
                                onSaved = { saved ->
                                    profileDraft = saved
                                    onAuthCompleted(activeSess, saved)
                                    onFinishOnboarding()
                                },
                            )
                        }
                    }
                }

                OnboardingAuthStep.OTP_VERIFY -> {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        SectionEyebrow(text = if (isSignUpMode) "Verify Sign Up" else "Verify Login")
                        Text(
                            text = "Enter the 6-digit OTP.",
                            style = MaterialTheme.typography.headlineMedium,
                            color = ChitTextPrimary,
                        )
                        Text(
                            text = "We sent a one-time code to $currentE164Phone via Supabase Auth.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = ChitTextSecondary,
                        )

                        if (AuthProfileClient.isConfiguredTestNumber(currentE164Phone)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ChitAccentMuted)
                                    .border(1.dp, ChitAccent.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = ChitAccentText,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Supabase test OTP active for $currentE164Phone — enter code 123456.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ChitTextPrimary,
                                )
                            }
                        }

                        ChitCard(
                            containerColor = ChitSurface,
                            borderColor = ChitBorderStrong,
                        ) {
                            OutlinedTextField(
                                value = otpCode,
                                onValueChange = { raw ->
                                    otpCode = raw.filter { it.isDigit() }.take(6)
                                    authError = ""
                                },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("6-digit verification code") },
                                placeholder = { Text("123456") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Sms,
                                        contentDescription = null,
                                        tint = ChitAccentText,
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done,
                                ),
                                keyboardActions = KeyboardActions(onDone = { verifyOtpCode() }),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ChitTextPrimary,
                                    unfocusedBorderColor = ChitBorderStrong,
                                    focusedLabelColor = ChitTextPrimary,
                                    unfocusedLabelColor = ChitTextSecondary,
                                    focusedTextColor = ChitTextPrimary,
                                    unfocusedTextColor = ChitTextPrimary,
                                    cursorColor = ChitTextPrimary,
                                    focusedContainerColor = ChitBackground,
                                    unfocusedContainerColor = ChitBackground,
                                ),
                            )

                            if (authError.isNotBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = authError,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                                    color = ChitDanger,
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Button(
                                onClick = { verifyOtpCode() },
                                enabled = !loadingOtpVerify,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ChitAccent,
                                    contentColor = ChitTextPrimary,
                                ),
                                contentPadding = PaddingValues(vertical = 14.dp),
                            ) {
                                if (loadingOtpVerify) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = ChitTextPrimary,
                                        strokeWidth = 2.dp,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Verifying OTP...",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    )
                                } else {
                                    Text(
                                        text = if (isSignUpMode) "Verify & Create Profile" else "Verify & Log In",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TextButton(
                                    onClick = {
                                        authError = ""
                                        otpCode = ""
                                        authStep = OnboardingAuthStep.PHONE_ENTRY
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = null,
                                        tint = ChitTextSecondary,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Change number",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ChitTextSecondary,
                                    )
                                }

                                TextButton(
                                    enabled = resendSecondsLeft == 0 && !loadingOtpSend,
                                    onClick = { requestOtp() },
                                ) {
                                    Text(
                                        text = if (resendSecondsLeft > 0) {
                                            "Resend in ${resendSecondsLeft}s"
                                        } else {
                                            "Resend OTP"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (resendSecondsLeft > 0) ChitTextSecondary else ChitAccentText,
                                    )
                                }
                            }
                        }
                    }
                }

                OnboardingAuthStep.PHONE_ENTRY -> {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        // 3-Slide Interactive Pager
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxWidth(),
                        ) { page ->
                            val slide = ONBOARDING_SLIDES[page]
                            ChitCard(
                                containerColor = ChitSurface,
                                borderColor = ChitBorderSubtle,
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    SectionEyebrow(text = slide.eyebrow)
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(ChitBackground)
                                            .border(1.dp, ChitBorderSubtle, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = slide.icon,
                                            contentDescription = null,
                                            tint = ChitAccentText,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = slide.title,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = ChitTextPrimary,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = slide.subtitle,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = ChitTextSecondary,
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(ChitBackground)
                                        .border(1.dp, ChitBorderSubtle, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                ) {
                                    Text(
                                        text = slide.badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ChitAccentText,
                                    )
                                }
                            }
                        }

                        // Pager Indicators + Next Control
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                repeat(ONBOARDING_SLIDES.size) { index ->
                                    val active = pagerState.currentPage == index
                                    Box(
                                        modifier = Modifier
                                            .height(7.dp)
                                            .width(if (active) 24.dp else 7.dp)
                                            .clip(CircleShape)
                                            .background(if (active) ChitTextPrimary else ChitBorderStrong)
                                            .clickable {
                                                scope.launch { pagerState.animateScrollToPage(index) }
                                            },
                                    )
                                }
                            }

                            if (pagerState.currentPage < ONBOARDING_SLIDES.lastIndex) {
                                TextButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                    },
                                ) {
                                    Text(
                                        text = "Next slide",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = ChitTextPrimary,
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        tint = ChitTextPrimary,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                            } else {
                                Text(
                                    text = "Step 3 of 3",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChitTextSecondary,
                                )
                            }
                        }

                        // Live Mobile OTP Login / Sign Up Card
                        ChitCard(
                            containerColor = ChitSurface,
                            borderColor = ChitBorderStrong,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Phone,
                                        contentDescription = null,
                                        tint = ChitTextPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isSignUpMode) "Sign Up with Mobile OTP" else "Log In with Mobile OTP",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ChitTextPrimary,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(ChitAccentMuted)
                                        .border(1.dp, ChitAccent.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = "OTP AUTH",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = ChitAccentText,
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Sign Up vs Login segmented switch
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ChitBackground)
                                    .border(1.dp, ChitBorderSubtle, RoundedCornerShape(12.dp))
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                listOf(true to "Sign Up", false to "Login").forEach { (signUpFlag, label) ->
                                    val selected = isSignUpMode == signUpFlag
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                isSignUpMode = signUpFlag
                                                authError = ""
                                                showOfferSwitchToSignUp = false
                                            },
                                        shape = RoundedCornerShape(9.dp),
                                        color = if (selected) ChitAccent else ChitBackground,
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 9.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                ),
                                                color = if (selected) ChitTextPrimary else ChitTextSecondary,
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Country code chips
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                COUNTRY_CODES.forEach { code ->
                                    val selected = countryCode == code
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) ChitTextPrimary else ChitBackground,
                                        border = BorderStroke(1.dp, if (selected) ChitTextPrimary else ChitBorderSubtle),
                                        modifier = Modifier.clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            countryCode = code
                                            authError = ""
                                        },
                                    ) {
                                        Text(
                                            text = code,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (selected) ChitBackground else ChitTextSecondary,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = phoneDigits,
                                onValueChange = { input ->
                                    phoneDigits = input.filter { it.isDigit() }.take(12)
                                    authError = ""
                                    showSmsProviderHelper = false
                                    showOfferSwitchToSignUp = false
                                },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Mobile number") },
                                placeholder = { Text("9876543210") },
                                leadingIcon = {
                                    Text(
                                        text = countryCode,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ChitTextPrimary,
                                        modifier = Modifier.padding(start = 12.dp),
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Phone,
                                    imeAction = ImeAction.Done,
                                ),
                                keyboardActions = KeyboardActions(onDone = { requestOtp() }),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ChitTextPrimary,
                                    unfocusedBorderColor = ChitBorderStrong,
                                    focusedLabelColor = ChitTextPrimary,
                                    unfocusedLabelColor = ChitTextSecondary,
                                    focusedTextColor = ChitTextPrimary,
                                    unfocusedTextColor = ChitTextPrimary,
                                    cursorColor = ChitTextPrimary,
                                    focusedContainerColor = ChitBackground,
                                    unfocusedContainerColor = ChitBackground,
                                ),
                            )

                            if (authError.isNotBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = authError,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                                    color = ChitDanger,
                                )
                            }

                            AnimatedVisibility(visible = showOfferSwitchToSignUp) {
                                OutlinedButton(
                                    onClick = {
                                        isSignUpMode = true
                                        authError = ""
                                        showOfferSwitchToSignUp = false
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, ChitAccent),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ChitTextPrimary),
                                ) {
                                    Text(
                                        text = "Switch to Sign Up for this number",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    )
                                }
                            }

                            AnimatedVisibility(visible = showSmsProviderHelper) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 10.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ChitBackground)
                                        .border(1.dp, ChitAccent.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "Instant Test OTP Numbers (OTP: 123456)",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = ChitAccentText,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                countryCode = "+91"
                                                phoneDigits = "9876543210"
                                                authError = ""
                                                showSmsProviderHelper = false
                                            },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, ChitBorderStrong),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ChitTextPrimary),
                                        ) {
                                            Text(
                                                text = "+91 98765 43210",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                countryCode = "+1"
                                                phoneDigits = "5555550100"
                                                authError = ""
                                                showSmsProviderHelper = false
                                            },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, ChitBorderStrong),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ChitTextPrimary),
                                        ) {
                                            Text(
                                                text = "+1 555 555 0100",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Button(
                                onClick = { requestOtp() },
                                enabled = !loadingOtpSend,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ChitAccent,
                                    contentColor = ChitTextPrimary,
                                ),
                                contentPadding = PaddingValues(vertical = 14.dp),
                            ) {
                                if (loadingOtpSend) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = ChitTextPrimary,
                                        strokeWidth = 2.dp,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Sending OTP...",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Sms,
                                        contentDescription = null,
                                        modifier = Modifier.size(17.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isSignUpMode) "Send Sign-Up OTP" else "Send Login OTP",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    )
                                }
                            }
                        }

                        // Secondary Entry Actions
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onFinishOnboarding()
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, ChitBorderStrong),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = ChitSurfaceElevated,
                                    contentColor = ChitTextPrimary,
                                ),
                                contentPadding = PaddingValues(vertical = 13.dp),
                            ) {
                                Text(
                                    text = "Browse Chit Chai First",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp,
                                    ),
                                )
                            }

                            TextButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenEmailWaitlist()
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "Or join the Email Early Access Waitlist",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ChitAccentText,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
