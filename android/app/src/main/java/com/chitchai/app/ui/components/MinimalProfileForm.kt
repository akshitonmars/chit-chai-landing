package com.chitchai.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.chitchai.app.data.AuthProfileClient
import com.chitchai.app.data.AuthResult
import com.chitchai.app.data.UserProfile
import com.chitchai.app.data.UserSession
import com.chitchai.app.ui.theme.ChitAccent
import com.chitchai.app.ui.theme.ChitAccentText
import com.chitchai.app.ui.theme.ChitBorderStrong
import com.chitchai.app.ui.theme.ChitDanger
import com.chitchai.app.ui.theme.ChitTextPrimary
import com.chitchai.app.ui.theme.ChitTextSecondary
import kotlinx.coroutines.launch

@Composable
fun MinimalProfileForm(
    session: UserSession,
    initialProfile: UserProfile,
    submitLabel: String,
    onSaved: (UserProfile) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var displayName by rememberSaveable(initialProfile.id) { mutableStateOf(initialProfile.fullName) }
    var username by rememberSaveable(initialProfile.id) { mutableStateOf(initialProfile.username) }
    var saving by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf("") }

    val colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ChitTextPrimary,
        unfocusedBorderColor = ChitBorderStrong,
        focusedLabelColor = ChitTextSecondary,
        unfocusedLabelColor = ChitTextSecondary,
        focusedTextColor = ChitTextPrimary,
        unfocusedTextColor = ChitTextPrimary,
        cursorColor = ChitTextPrimary,
        focusedContainerColor = Color.White.copy(alpha = 0.38f),
        unfocusedContainerColor = Color.White.copy(alpha = 0.38f),
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = displayName,
            onValueChange = {
                displayName = it.take(40)
                error = ""
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Display name") },
            placeholder = { Text("Your name") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            shape = RoundedCornerShape(15.dp),
            colors = colors,
        )
        OutlinedTextField(
            value = username,
            onValueChange = {
                username = it.lowercase().filter { ch -> ch.isLetterOrDigit() || ch == '_' }.take(24)
                error = ""
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Username") },
            placeholder = { Text("your_username") },
            prefix = { Text("@", color = ChitAccentText) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            shape = RoundedCornerShape(15.dp),
            colors = colors,
        )
        Text(
            "Username: 3–24 lowercase letters, numbers or underscores.",
            style = MaterialTheme.typography.labelSmall,
            color = ChitTextSecondary,
        )
        if (error.isNotBlank()) Text(error, style = MaterialTheme.typography.bodySmall, color = ChitDanger)

        Button(
            onClick = {
                val cleanName = displayName.trim()
                val cleanUsername = username.trim().lowercase()
                when {
                    cleanName.length < 2 -> error = "Enter a display name with at least 2 characters."
                    !AuthProfileClient.USERNAME_REGEX.matches(cleanUsername) ->
                        error = "Use 3–24 lowercase letters, numbers or underscores."
                    else -> {
                        saving = true
                        error = ""
                        scope.launch {
                            val draft = initialProfile.copy(
                                fullName = cleanName,
                                username = cleanUsername,
                                profileCompleted = true,
                            )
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
                                    error = "Unable to save your profile right now."
                                }
                            }
                        }
                    }
                }
            },
            enabled = !saving,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(15.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ChitAccent, contentColor = ChitTextPrimary),
            contentPadding = PaddingValues(vertical = 14.dp),
        ) {
            if (saving) {
                CircularProgressIndicator(
                    modifier = Modifier.height(18.dp).width(18.dp),
                    color = ChitTextPrimary,
                    strokeWidth = 2.dp,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Saving…", fontWeight = FontWeight.SemiBold)
            } else {
                Text(submitLabel, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
            }
        }
    }
}
