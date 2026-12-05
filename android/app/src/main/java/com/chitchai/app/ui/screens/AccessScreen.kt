package com.chitchai.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chitchai.app.data.ChitChaiRepository
import com.chitchai.app.data.EarlyAccessClient
import com.chitchai.app.data.EarlyAccessResult
import com.chitchai.app.ui.components.ChitCard
import com.chitchai.app.ui.components.SectionEyebrow
import com.chitchai.app.ui.components.openChitChaiWebsite
import com.chitchai.app.ui.theme.ChitAccent
import com.chitchai.app.ui.theme.ChitAccentMuted
import com.chitchai.app.ui.theme.ChitAccentText
import com.chitchai.app.ui.theme.ChitBackground
import com.chitchai.app.ui.theme.ChitBorderStrong
import com.chitchai.app.ui.theme.ChitBorderSubtle
import com.chitchai.app.ui.theme.ChitDanger
import com.chitchai.app.ui.theme.ChitTextPrimary
import com.chitchai.app.ui.theme.ChitTextSecondary
import kotlinx.coroutines.launch

private enum class FormStatus {
    IDLE, LOADING, SUCCESS, DUPLICATE, ERROR
}

@Composable
fun AccessScreen(
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    var email by rememberSaveable { mutableStateOf("") }
    var selectedInterest by rememberSaveable { mutableStateOf("both") }
    var status by rememberSaveable { mutableStateOf(FormStatus.IDLE) }
    var errorMessage by rememberSaveable { mutableStateOf("") }

    fun submit() {
        if (status == FormStatus.LOADING) return
        focusManager.clearFocus()
        status = FormStatus.LOADING
        errorMessage = ""
        scope.launch {
            when (val res = EarlyAccessClient.submitWaitlist(email, selectedInterest)) {
                is EarlyAccessResult.Success -> {
                    email = ""
                    status = FormStatus.SUCCESS
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                is EarlyAccessResult.Duplicate -> {
                    status = FormStatus.DUPLICATE
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                is EarlyAccessResult.Error -> {
                    status = FormStatus.ERROR
                    errorMessage = res.message
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // Privacy Section
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionEyebrow(text = "Privacy & Control")
            Text(
                text = "Your identity. Your choice.",
                style = MaterialTheme.typography.headlineMedium,
                color = ChitTextPrimary,
            )
            Text(
                text = "Designed around user choice—switch between public and anonymous identities across Stalls while keeping private threads strictly off discovery.",
                style = MaterialTheme.typography.bodyMedium,
                color = ChitTextSecondary,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ChitChaiRepository.privacyPillars.forEach { pillar ->
                ChitCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = ChitAccentText,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = pillar.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = ChitTextPrimary,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = pillar.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChitTextSecondary,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = pillar.detail,
                        style = MaterialTheme.typography.labelSmall,
                        color = ChitAccentText,
                    )
                }
            }
        }

        HorizontalDivider(color = ChitBorderSubtle)

        // Native Supabase Waitlist Form
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionEyebrow(text = "Early Access")
            Text(
                text = "Your next community starts here.",
                style = MaterialTheme.typography.headlineMedium,
                color = ChitTextPrimary,
            )
            Text(
                text = "Be among the first to experience a different way to connect.",
                style = MaterialTheme.typography.bodyMedium,
                color = ChitTextSecondary,
            )
        }

        ChitCard(borderColor = ChitBorderStrong) {
            if (status == FormStatus.SUCCESS || status == FormStatus.DUPLICATE) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(ChitAccentMuted),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = ChitAccentText,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = if (status == FormStatus.DUPLICATE) {
                            "You're already on the list"
                        } else {
                            "You're on the Early Access list"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = ChitTextPrimary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (status == FormStatus.DUPLICATE) {
                            "We already have your email reserved for the Chit Chai rollout. Stay tuned."
                        } else {
                            "Thank you for joining. We will reach out as Stalls open up in your area."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChitTextSecondary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    TextButton(onClick = { status = FormStatus.IDLE }) {
                        Text(
                            text = "Register another email",
                            color = ChitAccentText,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            } else {
                Text(
                    text = "HOW DO YOU PLAN TO USE CHIT CHAI?",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChitTextSecondary,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChitChaiRepository.interestOptions.forEach { option ->
                        val active = selectedInterest == option.id
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedInterest = option.id
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) ChitAccentMuted else ChitBackground,
                            border = BorderStroke(1.dp, if (active) ChitAccent else ChitBorderSubtle),
                        ) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                ),
                                color = if (active) ChitTextPrimary else ChitTextSecondary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        if (status == FormStatus.ERROR) status = FormStatus.IDLE
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Email address") },
                    placeholder = { Text("you@example.com") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ChitAccentText,
                        unfocusedBorderColor = ChitBorderStrong,
                        focusedLabelColor = ChitAccentText,
                        unfocusedLabelColor = ChitTextSecondary,
                        focusedTextColor = ChitTextPrimary,
                        unfocusedTextColor = ChitTextPrimary,
                        cursorColor = ChitAccentText,
                        focusedContainerColor = ChitBackground,
                        unfocusedContainerColor = ChitBackground,
                    ),
                )

                if (status == FormStatus.ERROR && errorMessage.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                        color = ChitDanger,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = { submit() },
                    enabled = status != FormStatus.LOADING,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ChitAccent,
                        contentColor = ChitTextPrimary,
                    ),
                    contentPadding = PaddingValues(vertical = 15.dp),
                ) {
                    if (status == FormStatus.LOADING) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = ChitTextPrimary,
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Joining...",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    } else {
                        Text(
                            text = "Join the Early Access List",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        // Brand Footer Notice
        ChitCard(
            containerColor = ChitBackground,
            borderColor = ChitBorderSubtle,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = ChitTextSecondary,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Chit Chai · TALK",
                        style = MaterialTheme.typography.labelMedium,
                        color = ChitTextPrimary,
                    )
                }
                TextButton(onClick = { openChitChaiWebsite(context) }) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInBrowser,
                        contentDescription = null,
                        tint = ChitAccentText,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "chitchai.vercel.app",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChitAccentText,
                    )
                }
            }
            Text(
                text = "Independent native Android build. Chit Chai has no connection to SPARKS.",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                color = ChitTextSecondary,
            )
        }
    }
}
