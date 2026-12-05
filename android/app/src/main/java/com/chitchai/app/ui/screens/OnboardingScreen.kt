package com.chitchai.app.ui.screens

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chitchai.app.data.EarlyAccessClient
import com.chitchai.app.ui.components.ChitCard
import com.chitchai.app.ui.components.ChitChaiLogoMark
import com.chitchai.app.ui.components.SectionEyebrow
import com.chitchai.app.ui.theme.ChitAccent
import com.chitchai.app.ui.theme.ChitAccentMuted
import com.chitchai.app.ui.theme.ChitAccentText
import com.chitchai.app.ui.theme.ChitBackground
import com.chitchai.app.ui.theme.ChitBorderStrong
import com.chitchai.app.ui.theme.ChitBorderSubtle
import com.chitchai.app.ui.theme.ChitSurface
import com.chitchai.app.ui.theme.ChitSurfaceElevated
import com.chitchai.app.ui.theme.ChitTextPrimary
import com.chitchai.app.ui.theme.ChitTextSecondary
import kotlinx.coroutines.launch

private data class OnboardingSlide(
    val eyebrow: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val icon: ImageVector,
)

private val ONBOARDING_SLIDES = listOf(
    OnboardingSlide(
        eyebrow = "Welcome to Chit Chai",
        title = "Good conversations deserve better spaces.",
        subtitle = "Start with quiet 1-on-1 chats or step into lively city Stalls—designed for people who love belonging without the group chat chaos.",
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
    onFinishOnboarding: () -> Unit,
    onOpenEmailWaitlist: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { ONBOARDING_SLIDES.size })

    var countryCode by rememberSaveable { mutableStateOf("+91") }
    var phoneNumber by rememberSaveable { mutableStateOf("") }
    var showComingSoonNotice by rememberSaveable { mutableStateOf(false) }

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
                    text = "Skip",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = ChitTextSecondary,
                )
            }
        }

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
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = slide.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = ChitTextPrimary,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = slide.subtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = ChitTextSecondary,
                )
                Spacer(modifier = Modifier.height(14.dp))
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

        // Pager Indicator + Next Step Controls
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

        // Mobile Number Sign-Up Card (UI Buttons Not Yet Active — Supabase Phone Auth Setup)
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
                        text = "Sign up with Mobile Number",
                        style = MaterialTheme.typography.titleMedium,
                        color = ChitTextPrimary,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(ChitAccentMuted)
                        .border(1.dp, ChitAccent.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "COMING SOON",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = ChitAccentText,
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Supabase Phone Auth schema & endpoint are configured on backend; SMS OTP buttons are staged for activation.",
                style = MaterialTheme.typography.bodyMedium,
                color = ChitTextSecondary,
            )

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
                value = phoneNumber,
                onValueChange = { input ->
                    phoneNumber = input.filter { it.isDigit() || it == ' ' }.take(15)
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Mobile number") },
                placeholder = { Text("$countryCode 98765 43210") },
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

            Spacer(modifier = Modifier.height(12.dp))

            // Two UI preview buttons for Mobile Number Auth (not yet active)
            Button(
                onClick = {
                    focusManager.clearFocus()
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    showComingSoonNotice = true
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ChitSurfaceElevated,
                    contentColor = ChitTextPrimary,
                ),
                contentPadding = PaddingValues(vertical = 13.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Phone,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Sign up with Phone Number (Preview)",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                    ),
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = {
                    focusManager.clearFocus()
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    showComingSoonNotice = true
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ChitBorderStrong),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ChitTextSecondary),
                contentPadding = PaddingValues(vertical = 12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Sms,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Verify via SMS OTP (Coming Soon)",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                )
            }

            AnimatedVisibility(visible = showComingSoonNotice) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ChitBackground)
                        .border(1.dp, ChitAccent.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = ChitAccentText,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = EarlyAccessClient.PHONE_OTP_PENDING_MESSAGE,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        color = ChitTextPrimary,
                    )
                }
            }
        }

        // Primary App Entry Actions
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onFinishOnboarding()
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ChitAccent,
                    contentColor = ChitTextPrimary,
                ),
                contentPadding = PaddingValues(vertical = 15.dp),
            ) {
                Text(
                    text = "Explore Chit Chai App",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }

            OutlinedButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenEmailWaitlist()
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, ChitBorderStrong),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ChitTextPrimary),
                contentPadding = PaddingValues(vertical = 13.dp),
            ) {
                Text(
                    text = "Join Email Early Access Waitlist",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                    ),
                )
            }
        }
    }
}
