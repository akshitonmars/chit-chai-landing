package com.chitchai.app.data

import android.content.Context
import com.chitchai.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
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
    val avatarUrl: String = "",
    val bannerUrl: String = "",
    val anonymousEnabled: Boolean = false,
    val anonBio: String = "",
    val anonAvatarColor: String = "#0D0D0D",
    val anonAvatarUrl: String = "",
    val anonBannerUrl: String = "",
    val revealPublicToFriendsInStalls: Boolean = true,
    val joinedStallIds: List<String> = emptyList(),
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
                        "Unable to deliver verification code to $email right now. Check the email address and try again."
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
            val userMeta = fetchAuthUserMetadata(baseUrl, anonKey, session.accessToken)
            val (code, body) = executeHttp(
                url = "$baseUrl/rest/v1/profiles?id=eq.${session.userId}&limit=1",
                method = "GET",
                anonKey = anonKey,
                bearerToken = session.accessToken,
            )
            if (code in 200..299) {
                val arr = runCatching { JSONArray(body) }.getOrNull()
                if (arr != null && arr.length() > 0) {
                    AuthResult.Success(parseProfile(arr.getJSONObject(0), session, userMeta))
                } else {
                    AuthResult.Success(
                        mergeUserMetadata(
                            UserProfile(
                                id = session.userId,
                                email = session.email,
                            ),
                            userMeta,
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
        val syncedIdentityMode = when {
            !profile.anonymousEnabled -> "public"
            profile.revealPublicToFriendsInStalls -> "hybrid"
            else -> "anonymous"
        }
        val normalizedProfile = profile.copy(
            username = cleanHandle,
            identityMode = syncedIdentityMode,
            anonAlias = profile.anonAlias.trim(),
            anonBio = profile.anonBio.trim(),
            profileCompleted = true,
        )

        val interestsJson = JSONArray().apply {
            normalizedProfile.interests.forEach { put(it) }
        }
        val joinedStallsJson = JSONArray().apply {
            normalizedProfile.joinedStallIds.distinct().forEach { put(it) }
        }

        val corePayloadObj = JSONObject()
            .put("id", session.userId)
            .put("email", session.email.lowercase())
            .put("full_name", normalizedProfile.fullName.trim())
            .put("username", if (cleanHandle.isEmpty()) JSONObject.NULL else cleanHandle)
            .put("bio", normalizedProfile.bio.trim())
            .put("city", normalizedProfile.city.trim())
            .put("identity_mode", normalizedProfile.identityMode)
            .put("anon_alias", normalizedProfile.anonAlias)
            .put("interests", interestsJson)
            .put("avatar_color", normalizedProfile.avatarColor)
            .put("profile_completed", true)

        val fullPayloadObj = JSONObject(corePayloadObj.toString())
            .put("avatar_url", normalizedProfile.avatarUrl)
            .put("banner_url", normalizedProfile.bannerUrl)
            .put("anonymous_enabled", normalizedProfile.anonymousEnabled)
            .put("anon_bio", normalizedProfile.anonBio)
            .put("anon_avatar_color", normalizedProfile.anonAvatarColor)
            .put("anon_avatar_url", normalizedProfile.anonAvatarUrl)
            .put("anon_banner_url", normalizedProfile.anonBannerUrl)
            .put("reveal_public_to_friends_in_stalls", normalizedProfile.revealPublicToFriendsInStalls)
            .put("joined_stall_ids", joinedStallsJson)

        return withContext(Dispatchers.IO) {
            var (code, body) = executeHttp(
                url = "$baseUrl/rest/v1/profiles?on_conflict=id",
                method = "POST",
                anonKey = anonKey,
                bearerToken = session.accessToken,
                body = fullPayloadObj.toString(),
                extraHeaders = mapOf("Prefer" to "resolution=merge-duplicates,return=representation"),
            )

            // Fall back cleanly if the optional profile_identity SQL migration hasn't been run yet.
            if (code !in 200..299 && isMissingColumnError(code, body)) {
                val fallback = executeHttp(
                    url = "$baseUrl/rest/v1/profiles?on_conflict=id",
                    method = "POST",
                    anonKey = anonKey,
                    bearerToken = session.accessToken,
                    body = corePayloadObj.toString(),
                    extraHeaders = mapOf("Prefer" to "resolution=merge-duplicates,return=representation"),
                )
                code = fallback.first
                body = fallback.second
            }

            if (code in 200..299) {
                syncProfileToAuthMetadata(baseUrl, anonKey, session.accessToken, normalizedProfile)
                val userMeta = buildMetadataJson(normalizedProfile)
                val arr = runCatching { JSONArray(body) }.getOrNull()
                if (arr != null && arr.length() > 0) {
                    val serverParsed = parseProfile(arr.getJSONObject(0), session, userMeta)
                    AuthResult.Success(mergeLocalOverrides(serverParsed, normalizedProfile))
                } else {
                    AuthResult.Success(normalizedProfile)
                }
            } else if (body.contains("23505")) {
                AuthResult.Error("That @username is already taken. Try another one.")
            } else {
                AuthResult.Error(extractErrorMessage(body, "Could not save profile (HTTP $code)."))
            }
        }
    }

    /**
     * Uploads an optimized JPEG profile avatar or banner into Supabase Storage (`profile-media` bucket).
     * Returns the public image URL on success, or null if Storage bucket is not provisioned yet.
     */
    suspend fun uploadProfileMediaBytes(
        session: UserSession,
        objectPath: String,
        jpegBytes: ByteArray,
    ): String? {
        val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
        val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
        if (baseUrl.isEmpty() || anonKey.isEmpty() || jpegBytes.isEmpty()) return null

        val cleanPath = objectPath.trimStart('/')
        return withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder()
                    .url("$baseUrl/storage/v1/object/profile-media/$cleanPath")
                    .header("apikey", anonKey)
                    .header("Authorization", "Bearer ${session.accessToken}")
                    .header("x-upsert", "true")
                    .header("Content-Type", "image/jpeg")
                    .post(jpegBytes.toRequestBody("image/jpeg".toMediaType()))
                    .build()

                DirectChatClient.httpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        "$baseUrl/storage/v1/object/public/profile-media/$cleanPath?v=${System.currentTimeMillis()}"
                    } else {
                        null
                    }
                }
            }.getOrNull()
        }
    }

    suspend fun removeProfileMediaObject(
        session: UserSession,
        objectPath: String,
    ) {
        val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
        val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
        if (baseUrl.isEmpty() || anonKey.isEmpty()) return
        val cleanPath = objectPath.trimStart('/')
        withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder()
                    .url("$baseUrl/storage/v1/object/profile-media/$cleanPath")
                    .header("apikey", anonKey)
                    .header("Authorization", "Bearer ${session.accessToken}")
                    .delete()
                    .build()
                DirectChatClient.httpClient.newCall(req).execute().close()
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

    private fun parseProfile(
        obj: JSONObject,
        session: UserSession,
        userMeta: JSONObject? = null,
    ): UserProfile {
        val interests = parseStringList(obj.optJSONArray("interests"))
        val rawUsername = if (obj.isNull("username")) "" else obj.optString("username", "")
        val rawEmail = obj.optString("email").ifBlank { session.email }.lowercase()
        val identityMode = obj.optString("identity_mode", "public")
        val hasAnonFlag = obj.has("anonymous_enabled")
        val hasRevealFlag = obj.has("reveal_public_to_friends_in_stalls")
        val base = UserProfile(
            id = obj.optString("id", session.userId),
            email = rawEmail,
            fullName = obj.optString("full_name", ""),
            username = rawUsername,
            bio = obj.optString("bio", ""),
            city = obj.optString("city", ""),
            identityMode = identityMode,
            anonAlias = obj.optString("anon_alias", ""),
            interests = interests,
            avatarColor = obj.optString("avatar_color", "#FFCC00").ifBlank { "#FFCC00" },
            avatarUrl = optCleanString(obj, "avatar_url"),
            bannerUrl = optCleanString(obj, "banner_url"),
            anonymousEnabled = if (hasAnonFlag) {
                obj.optBoolean("anonymous_enabled", false)
            } else {
                identityMode == "anonymous" || identityMode == "hybrid"
            },
            anonBio = optCleanString(obj, "anon_bio"),
            anonAvatarColor = optCleanString(obj, "anon_avatar_color").ifBlank { "#0D0D0D" },
            anonAvatarUrl = optCleanString(obj, "anon_avatar_url"),
            anonBannerUrl = optCleanString(obj, "anon_banner_url"),
            revealPublicToFriendsInStalls = if (hasRevealFlag) {
                obj.optBoolean("reveal_public_to_friends_in_stalls", true)
            } else {
                identityMode != "anonymous"
            },
            joinedStallIds = parseStringList(obj.optJSONArray("joined_stall_ids")),
            passkeyConfigured = obj.optBoolean("passkey_configured", false),
            biometricEnabled = obj.optBoolean("biometric_enabled", false),
            profileCompleted = obj.optBoolean("profile_completed", false),
        )
        return mergeUserMetadata(base, userMeta)
    }

    private fun mergeUserMetadata(base: UserProfile, meta: JSONObject?): UserProfile {
        if (meta == null) return base
        val metaJoined = parseStringList(meta.optJSONArray("joined_stall_ids"))
        return base.copy(
            avatarUrl = base.avatarUrl.ifBlank { optCleanString(meta, "avatar_url") },
            bannerUrl = base.bannerUrl.ifBlank { optCleanString(meta, "banner_url") },
            anonymousEnabled = if (meta.has("anonymous_enabled")) {
                meta.optBoolean("anonymous_enabled", base.anonymousEnabled)
            } else {
                base.anonymousEnabled
            },
            anonAlias = base.anonAlias.ifBlank { optCleanString(meta, "anon_alias") },
            anonBio = base.anonBio.ifBlank { optCleanString(meta, "anon_bio") },
            anonAvatarColor = if (base.anonAvatarColor != "#0D0D0D") {
                base.anonAvatarColor
            } else {
                optCleanString(meta, "anon_avatar_color").ifBlank { "#0D0D0D" }
            },
            anonAvatarUrl = base.anonAvatarUrl.ifBlank { optCleanString(meta, "anon_avatar_url") },
            anonBannerUrl = base.anonBannerUrl.ifBlank { optCleanString(meta, "anon_banner_url") },
            revealPublicToFriendsInStalls = if (meta.has("reveal_public_to_friends_in_stalls")) {
                meta.optBoolean("reveal_public_to_friends_in_stalls", base.revealPublicToFriendsInStalls)
            } else {
                base.revealPublicToFriendsInStalls
            },
            joinedStallIds = base.joinedStallIds.ifEmpty { metaJoined },
        )
    }

    private fun mergeLocalOverrides(server: UserProfile, local: UserProfile): UserProfile = server.copy(
        avatarUrl = server.avatarUrl.ifBlank { local.avatarUrl },
        bannerUrl = server.bannerUrl.ifBlank { local.bannerUrl },
        anonymousEnabled = local.anonymousEnabled,
        anonAlias = local.anonAlias,
        anonBio = local.anonBio,
        anonAvatarColor = local.anonAvatarColor,
        anonAvatarUrl = local.anonAvatarUrl,
        anonBannerUrl = local.anonBannerUrl,
        revealPublicToFriendsInStalls = local.revealPublicToFriendsInStalls,
        joinedStallIds = local.joinedStallIds,
    )

    private fun parseStringList(arr: JSONArray?): List<String> = buildList {
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val value = arr.optString(i).trim()
                if (value.isNotEmpty()) add(value)
            }
        }
    }

    private fun optCleanString(obj: JSONObject, key: String): String =
        if (obj.isNull(key)) "" else obj.optString(key, "")

    private fun isMissingColumnError(code: Int, body: String): Boolean {
        if (code !in 400..499) return false
        val upper = body.uppercase()
        return upper.contains("PGRST204") ||
            upper.contains("42703") ||
            upper.contains("COULD NOT FIND") ||
            upper.contains("COLUMN")
    }

    private fun fetchAuthUserMetadata(
        baseUrl: String,
        anonKey: String,
        accessToken: String,
    ): JSONObject? = runCatching {
        val (code, body) = executeHttp(
            url = "$baseUrl/auth/v1/user",
            method = "GET",
            anonKey = anonKey,
            bearerToken = accessToken,
        )
        if (code in 200..299) {
            JSONObject(body).optJSONObject("user_metadata")
        } else {
            null
        }
    }.getOrNull()

    private fun buildMetadataJson(profile: UserProfile): JSONObject {
        val stallsArr = JSONArray().apply { profile.joinedStallIds.distinct().forEach { put(it) } }
        return JSONObject()
            .put("avatar_url", profile.avatarUrl)
            .put("banner_url", profile.bannerUrl)
            .put("anonymous_enabled", profile.anonymousEnabled)
            .put("anon_alias", profile.anonAlias)
            .put("anon_bio", profile.anonBio)
            .put("anon_avatar_color", profile.anonAvatarColor)
            .put("anon_avatar_url", profile.anonAvatarUrl)
            .put("anon_banner_url", profile.anonBannerUrl)
            .put("reveal_public_to_friends_in_stalls", profile.revealPublicToFriendsInStalls)
            .put("joined_stall_ids", stallsArr)
    }

    private fun syncProfileToAuthMetadata(
        baseUrl: String,
        anonKey: String,
        accessToken: String,
        profile: UserProfile,
    ) {
        runCatching {
            val payload = JSONObject().put("data", buildMetadataJson(profile)).toString()
            executeHttp(
                url = "$baseUrl/auth/v1/user",
                method = "PUT",
                anonKey = anonKey,
                bearerToken = accessToken,
                body = payload,
            )
        }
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
