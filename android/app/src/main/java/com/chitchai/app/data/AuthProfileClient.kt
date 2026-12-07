package com.chitchai.app.data

import android.content.Context
import com.chitchai.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class UserSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String,
    val expiresAtEpochSec: Long,
)

data class ResolvedAccount(
    val exists: Boolean,
    val userId: String = "",
    val email: String = "",
    val emailConfirmed: Boolean = false,
    val passkeyConfigured: Boolean = false,
    val biometricEnabled: Boolean = false,
    val biometricCredentialId: String = "",
    val deviceKeyHash: String = "",
    val username: String = "",
    val fullName: String = "",
    val profileCompleted: Boolean = false,
    val avatarColor: String = "#FFCC00",
)

data class UserProfile(
    val id: String,
    val email: String,
    val fullName: String = "",
    val username: String = "",
    val bio: String = "",
    val city: String = "",
    val identityMode: String = "public",
    val anonAlias: String = "",
    val interests: List<String> = emptyList(),
    val avatarColor: String = "#FFCC00",
    val passkeyConfigured: Boolean = false,
    val biometricEnabled: Boolean = false,
    val profileCompleted: Boolean = false,
)

data class IdentityModeOption(
    val id: String,
    val label: String,
    val subtitle: String,
)

sealed interface AuthResult<out T> {
    data class Success<T>(val data: T) : AuthResult<T>
    data class RateLimited(val message: String) : AuthResult<Nothing>
    data class DuplicateBiometric(val message: String) : AuthResult<Nothing>
    data class Error(val message: String) : AuthResult<Nothing>
}

class AuthSessionStore(context: Context) {
    private val prefs = context.getSharedPreferences("chitchai_auth_prefs", Context.MODE_PRIVATE)

    fun loadSession(): UserSession? {
        val accessToken = prefs.getString("access_token", null)?.takeIf { it.isNotBlank() } ?: return null
        val refreshToken = prefs.getString("refresh_token", null).orEmpty()
        val userId = prefs.getString("user_id", null)?.takeIf { it.isNotBlank() } ?: return null
        val email = prefs.getString("email", null).orEmpty()
        val expiresAt = prefs.getLong("expires_at", 0L)
        return UserSession(
            accessToken = accessToken,
            refreshToken = refreshToken,
            userId = userId,
            email = email,
            expiresAtEpochSec = expiresAt,
        )
    }

    fun saveSession(session: UserSession) {
        prefs.edit()
            .putString("access_token", session.accessToken)
            .putString("refresh_token", session.refreshToken)
            .putString("user_id", session.userId)
            .putString("email", session.email)
            .putLong("expires_at", session.expiresAtEpochSec)
            .apply()
    }

    fun clearSession() {
        prefs.edit().clear().apply()
    }
}

object AuthProfileClient {
    val EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
    val PIN6_REGEX = Regex("^\\d{6}$")
    val USERNAME_REGEX = Regex("^[a-z0-9_]{3,24}$")

    val profileInterestOptions = listOf(
        "Tech & Builders",
        "Cars & Motorsport",
        "Local Meetups",
        "Founders & Indie",
        "Photography",
        "Music & Vinyl",
        "Design",
        "Sports & Running",
    )

    val identityModeOptions = listOf(
        IdentityModeOption(
            id = "public",
            label = "Public Profile",
            subtitle = "Join Stalls with your verified name & @handle",
        ),
        IdentityModeOption(
            id = "hybrid",
            label = "Hybrid per Stall",
            subtitle = "Choose public or anonymous alias on each Stall",
        ),
        IdentityModeOption(
            id = "anonymous",
            label = "Anonymous First",
            subtitle = "Use your anonymous alias by default in public Stalls",
        ),
    )

    val avatarSwatchHexes = listOf(
        "#FFCC00",
        "#0D0D0D",
        "#15803D",
        "#2563EB",
        "#EA580C",
        "#7C3AED",
    )

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    /**
     * Produces identical derived passkey credentials across Android and Web
     * so a user's 6-digit PIN works seamlessly across both platforms.
     */
    fun derivePinPassword(pin6: String): String =
        "CcPin1_${sha256Hex("chitchai-passkey-v1:${pin6.trim()}").take(48)}"

    suspend fun resolveLoginAccount(identifier: String): AuthResult<ResolvedAccount> {
        val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
        val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
        if (baseUrl.isEmpty() || anonKey.isEmpty()) {
            return AuthResult.Error("Supabase credentials are not bundled in this build.")
        }

        val payload = JSONObject().put("identifier", identifier.trim()).toString()
        return withContext(Dispatchers.IO) {
            val (code, body) = executeHttp(
                url = "$baseUrl/rest/v1/rpc/resolve_login_account",
                method = "POST",
                anonKey = anonKey,
                bearerToken = anonKey,
                body = payload,
            )
            if (code in 200..299) {
                val obj = runCatching { JSONObject(body) }.getOrNull()
                    ?: return@withContext AuthResult.Error("Unexpected lookup response from server.")
                AuthResult.Success(
                    ResolvedAccount(
                        exists = obj.optBoolean("exists", false),
                        userId = obj.optString("user_id", ""),
                        email = obj.optString("email", ""),
                        emailConfirmed = obj.optBoolean("email_confirmed", false),
                        passkeyConfigured = obj.optBoolean("passkey_configured", false),
                        biometricEnabled = obj.optBoolean("biometric_enabled", false),
                        biometricCredentialId = obj.optString("biometric_credential_id", ""),
                        deviceKeyHash = obj.optString("device_key_hash", ""),
                        username = obj.optString("username", ""),
                        fullName = obj.optString("full_name", ""),
                        profileCompleted = obj.optBoolean("profile_completed", false),
                        avatarColor = obj.optString("avatar_color", "#FFCC00").ifBlank { "#FFCC00" },
                    )
                )
            } else {
                AuthResult.Error(extractErrorMessage(body, "Unable to check account right now (HTTP $code)."))
            }
        }
    }

    suspend fun sendEmailVerificationOtp(rawEmail: String, createUser: Boolean): AuthResult<Unit> {
        val email = rawEmail.trim().lowercase()
        val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
        val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
        if (baseUrl.isEmpty() || anonKey.isEmpty()) {
            return AuthResult.Error("Supabase credentials are not bundled in this build.")
        }

        val payload = JSONObject()
            .put("email", email)
            .put("create_user", createUser)
            .toString()

        return withContext(Dispatchers.IO) {
            val (code, body) = executeHttp(
                url = "$baseUrl/auth/v1/otp",
                method = "POST",
                anonKey = anonKey,
                bearerToken = anonKey,
                body = payload,
            )
            when {
                code in 200..299 -> AuthResult.Success(Unit)
                code == 429 || body.lowercase().contains("rate limit") ->
                    AuthResult.RateLimited(
                        "Too many verification codes requested. Wait ~30 seconds and try again."
                    )
                code >= 500 || body.lowercase().contains("error sending") ->
                    AuthResult.Error(
                        "Resend could not deliver to $email. Without a verified custom domain, Resend sandbox (onboarding@resend.dev) only delivers to your own Resend account email."
                    )
                else -> AuthResult.Error(extractErrorMessage(body, "Failed to send verification code (HTTP $code)."))
            }
        }
    }

    suspend fun verifyEmailOtp(rawEmail: String, otpCode: String): AuthResult<UserSession> {
        val email = rawEmail.trim().lowercase()
        val cleanOtp = otpCode.trim()
        val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
        val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
        if (baseUrl.isEmpty() || anonKey.isEmpty()) {
            return AuthResult.Error("Supabase credentials are not bundled in this build.")
        }

        return withContext(Dispatchers.IO) {
            suspend fun attempt(verifyType: String): Pair<Int, String> {
                val payload = JSONObject()
                    .put("email", email)
                    .put("token", cleanOtp)
                    .put("type", verifyType)
                    .toString()
                return executeHttp(
                    url = "$baseUrl/auth/v1/verify",
                    method = "POST",
                    anonKey = anonKey,
                    bearerToken = anonKey,
                    body = payload,
                )
            }

            var (code, body) = attempt("email")
            if (code !in 200..299) {
                val (signupCode, signupBody) = attempt("signup")
                if (signupCode in 200..299) {
                    code = signupCode
                    body = signupBody
                }
            }

            if (code in 200..299) {
                parseSession(body)?.let { AuthResult.Success(it) }
                    ?: AuthResult.Error("Unexpected verification response from server.")
            } else {
                AuthResult.Error(extractErrorMessage(body, "Invalid or expired verification code (HTTP $code)."))
            }
        }
    }

    suspend fun hydrateSessionFromTokens(
        accessToken: String,
        refreshToken: String,
    ): AuthResult<UserSession> {
        val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
        val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
        if (baseUrl.isEmpty() || anonKey.isEmpty() || accessToken.isBlank()) {
            return AuthResult.Error("Invalid authentication callback token.")
        }

        return withContext(Dispatchers.IO) {
            val (code, body) = executeHttp(
                url = "$baseUrl/auth/v1/user",
                method = "GET",
                anonKey = anonKey,
                bearerToken = accessToken,
            )
            if (code in 200..299) {
                val obj = runCatching { JSONObject(body) }.getOrNull()
                    ?: return@withContext AuthResult.Error("Could not read user info from token.")
                val userId = obj.optString("id")
                val email = obj.optString("email").lowercase()
                if (userId.isBlank()) {
                    AuthResult.Error("Missing user ID in verified callback.")
                } else {
                    AuthResult.Success(
                        UserSession(
                            accessToken = accessToken,
                            refreshToken = refreshToken,
                            userId = userId,
                            email = email,
                            expiresAtEpochSec = System.currentTimeMillis() / 1000L + 3500L,
                        )
                    )
                }
            } else {
                AuthResult.Error(extractErrorMessage(body, "Email verification link expired or invalid."))
            }
        }
    }

    suspend fun setPinPasskey(session: UserSession, pin6: String): AuthResult<Unit> {
        if (!PIN6_REGEX.matches(pin6.trim())) {
            return AuthResult.Error("Passkey must be exactly 6 digits.")
        }
        val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
        val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
        if (baseUrl.isEmpty() || anonKey.isEmpty()) {
            return AuthResult.Error("Supabase credentials missing.")
        }

        val derivedPassword = derivePinPassword(pin6)
        val userPayload = JSONObject().put("password", derivedPassword).toString()

        return withContext(Dispatchers.IO) {
            val (code, body) = executeHttp(
                url = "$baseUrl/auth/v1/user",
                method = "PUT",
                anonKey = anonKey,
                bearerToken = session.accessToken,
                body = userPayload,
            )
            if (code !in 200..299) {
                return@withContext AuthResult.Error(
                    extractErrorMessage(body, "Could not set 6-digit passkey (HTTP $code).")
                )
            }

            val profilePatch = JSONObject()
                .put("id", session.userId)
                .put("email", session.email.lowercase())
                .put("passkey_configured", true)
                .toString()

            val (pCode, pBody) = executeHttp(
                url = "$baseUrl/rest/v1/profiles?on_conflict=id",
                method = "POST",
                anonKey = anonKey,
                bearerToken = session.accessToken,
                body = profilePatch,
                extraHeaders = mapOf("Prefer" to "resolution=merge-duplicates,return=minimal"),
            )
            if (pCode in 200..299) {
                AuthResult.Success(Unit)
            } else {
                AuthResult.Error(extractErrorMessage(pBody, "Failed to update passkey flag."))
            }
        }
    }

    suspend fun signInWithPinPasskey(email: String, pin6: String): AuthResult<UserSession> {
        if (!PIN6_REGEX.matches(pin6.trim())) {
            return AuthResult.Error("Enter your 6-digit numeric passkey.")
        }
        return signInWithDerivedCredential(email, derivePinPassword(pin6))
    }

    suspend fun signInWithDerivedCredential(
        rawEmail: String,
        derivedPassword: String,
    ): AuthResult<UserSession> {
        val email = rawEmail.trim().lowercase()
        val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
        val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
        if (baseUrl.isEmpty() || anonKey.isEmpty()) {
            return AuthResult.Error("Supabase credentials missing.")
        }

        val payload = JSONObject()
            .put("email", email)
            .put("password", derivedPassword)
            .toString()

        return withContext(Dispatchers.IO) {
            val (code, body) = executeHttp(
                url = "$baseUrl/auth/v1/token?grant_type=password",
                method = "POST",
                anonKey = anonKey,
                bearerToken = anonKey,
                body = payload,
            )
            if (code in 200..299) {
                parseSession(body)?.let { AuthResult.Success(it) }
                    ?: AuthResult.Error("Could not parse login session.")
            } else {
                val msg = extractErrorMessage(body, "Incorrect passkey.")
                if (msg.lowercase().contains("invalid login credentials")) {
                    AuthResult.Error("Incorrect 6-digit passkey. Try again or reset via Email OTP.")
                } else {
                    AuthResult.Error(msg)
                }
            }
        }
    }

    suspend fun registerBiometricPasskey(
        session: UserSession,
        credentialId: String,
        deviceKeyHash: String,
        label: String = "Android Fingerprint Passkey",
    ): AuthResult<Unit> {
        val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
        val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
        if (baseUrl.isEmpty() || anonKey.isEmpty()) {
            return AuthResult.Error("Supabase credentials missing.")
        }

        return withContext(Dispatchers.IO) {
            // Clear any prior record belonging to this same user only, preserving uniqueness across users
            executeHttp(
                url = "$baseUrl/rest/v1/user_biometric_passkeys?user_id=eq.${session.userId}",
                method = "DELETE",
                anonKey = anonKey,
                bearerToken = session.accessToken,
            )

            val payload = JSONObject()
                .put("user_id", session.userId)
                .put("credential_id", credentialId)
                .put("device_key_hash", deviceKeyHash)
                .put("platform", "android")
                .put("label", label)
                .toString()

            val (code, body) = executeHttp(
                url = "$baseUrl/rest/v1/user_biometric_passkeys",
                method = "POST",
                anonKey = anonKey,
                bearerToken = session.accessToken,
                body = payload,
                extraHeaders = mapOf("Prefer" to "return=minimal"),
            )

            if (code in 200..299) {
                val rpcPayload = JSONObject().put("is_enabled", true).toString()
                executeHttp(
                    url = "$baseUrl/rest/v1/rpc/mark_biometric_state",
                    method = "POST",
                    anonKey = anonKey,
                    bearerToken = session.accessToken,
                    body = rpcPayload,
                )
                AuthResult.Success(Unit)
            } else if (code == 409 || body.contains("23505")) {
                AuthResult.DuplicateBiometric(
                    "This device's biometric passkey is already bound exclusively to another Chit Chai account."
                )
            } else {
                AuthResult.Error(extractErrorMessage(body, "Failed to register biometric passkey (HTTP $code)."))
            }
        }
    }

    suspend fun removeBiometricPasskey(session: UserSession): AuthResult<Unit> {
        val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
        val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
        if (baseUrl.isEmpty() || anonKey.isEmpty()) {
            return AuthResult.Error("Supabase credentials missing.")
        }

        return withContext(Dispatchers.IO) {
            val (code, body) = executeHttp(
                url = "$baseUrl/rest/v1/user_biometric_passkeys?user_id=eq.${session.userId}",
                method = "DELETE",
                anonKey = anonKey,
                bearerToken = session.accessToken,
            )
            if (code in 200..299 || code == 204) {
                val rpcPayload = JSONObject().put("is_enabled", false).toString()
                executeHttp(
                    url = "$baseUrl/rest/v1/rpc/mark_biometric_state",
                    method = "POST",
                    anonKey = anonKey,
                    bearerToken = session.accessToken,
                    body = rpcPayload,
                )
                AuthResult.Success(Unit)
            } else {
                AuthResult.Error(extractErrorMessage(body, "Unable to remove biometric passkey."))
            }
        }
    }

    suspend fun refreshSession(refreshToken: String): AuthResult<UserSession> {
        val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
        val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
        if (baseUrl.isEmpty() || anonKey.isEmpty() || refreshToken.isBlank()) {
            return AuthResult.Error("Session expired. Please sign in again.")
        }

        val payload = JSONObject().put("refresh_token", refreshToken).toString()
        return withContext(Dispatchers.IO) {
            val (code, body) = executeHttp(
                url = "$baseUrl/auth/v1/token?grant_type=refresh_token",
                method = "POST",
                anonKey = anonKey,
                bearerToken = anonKey,
                body = payload,
            )
            if (code in 200..299) {
                parseSession(body)?.let { AuthResult.Success(it) }
                    ?: AuthResult.Error("Could not parse refreshed session.")
            } else {
                AuthResult.Error("Session expired. Please sign in again.")
            }
        }
    }

    suspend fun signOut(accessToken: String) {
        val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
        val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
        if (baseUrl.isEmpty() || anonKey.isEmpty() || accessToken.isBlank()) return

        withContext(Dispatchers.IO) {
            runCatching {
                executeHttp(
                    url = "$baseUrl/auth/v1/logout",
                    method = "POST",
                    anonKey = anonKey,
                    bearerToken = accessToken,
                    body = "{}",
                )
            }
        }
    }

    suspend fun fetchProfile(session: UserSession): AuthResult<UserProfile> {
        val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
        val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
        if (baseUrl.isEmpty() || anonKey.isEmpty()) {
            return AuthResult.Error("Supabase credentials missing.")
        }

        return withContext(Dispatchers.IO) {
            val (code, body) = executeHttp(
                url = "$baseUrl/rest/v1/profiles?id=eq.${session.userId}&limit=1",
                method = "GET",
                anonKey = anonKey,
                bearerToken = session.accessToken,
            )
            if (code in 200..299) {
                val arr = runCatching { JSONArray(body) }.getOrNull()
                if (arr != null && arr.length() > 0) {
                    AuthResult.Success(parseProfile(arr.getJSONObject(0), session))
                } else {
                    AuthResult.Success(
                        UserProfile(
                            id = session.userId,
                            email = session.email,
                        )
                    )
                }
            } else {
                AuthResult.Error(extractErrorMessage(body, "Unable to load profile (HTTP $code)."))
            }
        }
    }

    suspend fun checkUsernameAvailable(username: String, accessToken: String?): AuthResult<Boolean> {
        val clean = username.trim().lowercase()
        if (!USERNAME_REGEX.matches(clean)) {
            return AuthResult.Error("Use 3–24 lowercase letters, numbers, or underscores.")
        }
        val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
        val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
        if (baseUrl.isEmpty() || anonKey.isEmpty()) {
            return AuthResult.Error("Supabase credentials missing.")
        }

        val payload = JSONObject().put("desired_username", clean).toString()
        return withContext(Dispatchers.IO) {
            val (code, body) = executeHttp(
                url = "$baseUrl/rest/v1/rpc/is_username_available",
                method = "POST",
                anonKey = anonKey,
                bearerToken = accessToken ?: anonKey,
                body = payload,
            )
            if (code in 200..299) {
                AuthResult.Success(body.trim() == "true")
            } else {
                AuthResult.Error(extractErrorMessage(body, "Unable to check handle availability."))
            }
        }
    }

    suspend fun saveProfile(session: UserSession, profile: UserProfile): AuthResult<UserProfile> {
        val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
        val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
        if (baseUrl.isEmpty() || anonKey.isEmpty()) {
            return AuthResult.Error("Supabase credentials missing.")
        }

        val cleanHandle = profile.username.trim().lowercase()
        val interestsJson = JSONArray().apply {
            profile.interests.forEach { put(it) }
        }
        val payload = JSONObject()
            .put("id", session.userId)
            .put("email", session.email.lowercase())
            .put("full_name", profile.fullName.trim())
            .put("username", if (cleanHandle.isEmpty()) JSONObject.NULL else cleanHandle)
            .put("bio", profile.bio.trim())
            .put("city", profile.city.trim())
            .put("identity_mode", profile.identityMode)
            .put("anon_alias", profile.anonAlias.trim())
            .put("interests", interestsJson)
            .put("avatar_color", profile.avatarColor)
            .put("profile_completed", true)
            .toString()

        return withContext(Dispatchers.IO) {
            val (code, body) = executeHttp(
                url = "$baseUrl/rest/v1/profiles?on_conflict=id",
                method = "POST",
                anonKey = anonKey,
                bearerToken = session.accessToken,
                body = payload,
                extraHeaders = mapOf("Prefer" to "resolution=merge-duplicates,return=representation"),
            )
            if (code in 200..299) {
                val arr = runCatching { JSONArray(body) }.getOrNull()
                if (arr != null && arr.length() > 0) {
                    AuthResult.Success(parseProfile(arr.getJSONObject(0), session))
                } else {
                    AuthResult.Success(profile.copy(username = cleanHandle, profileCompleted = true))
                }
            } else if (body.contains("23505")) {
                AuthResult.Error("That @username is already taken. Try another one.")
            } else {
                AuthResult.Error(extractErrorMessage(body, "Could not save profile (HTTP $code)."))
            }
        }
    }

    private fun parseSession(jsonText: String): UserSession? {
        val obj = runCatching { JSONObject(jsonText) }.getOrNull() ?: return null
        val accessToken = obj.optString("access_token")
        val refreshToken = obj.optString("refresh_token")
        val user = obj.optJSONObject("user") ?: return null
        val userId = user.optString("id")
        if (accessToken.isBlank() || userId.isBlank()) return null
        val email = user.optString("email").lowercase()
        val expiresAt = obj.optLong("expires_at", System.currentTimeMillis() / 1000L + 3600L)
        return UserSession(
            accessToken = accessToken,
            refreshToken = refreshToken,
            userId = userId,
            email = email,
            expiresAtEpochSec = expiresAt,
        )
    }

    private fun parseProfile(obj: JSONObject, session: UserSession): UserProfile {
        val interestsArr = obj.optJSONArray("interests")
        val interests = buildList {
            if (interestsArr != null) {
                for (i in 0 until interestsArr.length()) {
                    add(interestsArr.optString(i))
                }
            }
        }
        val rawUsername = if (obj.isNull("username")) "" else obj.optString("username", "")
        val rawEmail = obj.optString("email").ifBlank { session.email }.lowercase()
        return UserProfile(
            id = obj.optString("id", session.userId),
            email = rawEmail,
            fullName = obj.optString("full_name", ""),
            username = rawUsername,
            bio = obj.optString("bio", ""),
            city = obj.optString("city", ""),
            identityMode = obj.optString("identity_mode", "public"),
            anonAlias = obj.optString("anon_alias", ""),
            interests = interests,
            avatarColor = obj.optString("avatar_color", "#FFCC00").ifBlank { "#FFCC00" },
            passkeyConfigured = obj.optBoolean("passkey_configured", false),
            biometricEnabled = obj.optBoolean("biometric_enabled", false),
            profileCompleted = obj.optBoolean("profile_completed", false),
        )
    }

    private fun extractErrorMessage(body: String, fallback: String): String {
        val obj = runCatching { JSONObject(body) }.getOrNull() ?: return fallback
        return obj.optString("msg")
            .ifBlank { obj.optString("message") }
            .ifBlank { obj.optString("error_description") }
            .ifBlank { fallback }
    }

    private fun executeHttp(
        url: String,
        method: String,
        anonKey: String,
        bearerToken: String,
        body: String? = null,
        extraHeaders: Map<String, String> = emptyMap(),
    ): Pair<Int, String> {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = 12_000
                readTimeout = 12_000
                setRequestProperty("apikey", anonKey)
                setRequestProperty("Authorization", "Bearer $bearerToken")
                setRequestProperty("Content-Type", "application/json")
                extraHeaders.forEach { (k, v) -> setRequestProperty(k, v) }
                if (body != null) {
                    doOutput = true
                }
            }
            if (body != null) {
                OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(body)
                    writer.flush()
                }
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val responseText = stream?.let { s ->
                BufferedReader(InputStreamReader(s, Charsets.UTF_8)).use { it.readText() }
            } ?: ""
            code to responseText
        } catch (e: Exception) {
            -1 to "{\"message\":\"${e.localizedMessage ?: "Network error"}\"}"
        } finally {
            connection?.disconnect()
        }
    }
}
