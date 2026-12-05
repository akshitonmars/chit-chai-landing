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

data class UserSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val phone: String,
    val expiresAtEpochSec: Long,
)

data class UserProfile(
    val id: String,
    val phone: String,
    val fullName: String = "",
    val username: String = "",
    val bio: String = "",
    val city: String = "",
    val identityMode: String = "public",
    val anonAlias: String = "",
    val interests: List<String> = emptyList(),
    val avatarColor: String = "#FFCC00",
    val profileCompleted: Boolean = false,
)

data class IdentityModeOption(
    val id: String,
    val label: String,
    val subtitle: String,
)

sealed interface AuthResult<out T> {
    data class Success<T>(val data: T) : AuthResult<T>
    data class SmsProviderUnavailable(val message: String) : AuthResult<Nothing>
    data class AccountNotFound(val message: String) : AuthResult<Nothing>
    data class Error(val message: String) : AuthResult<Nothing>
}

class AuthSessionStore(context: Context) {
    private val prefs = context.getSharedPreferences("chitchai_auth_prefs", Context.MODE_PRIVATE)

    fun loadSession(): UserSession? {
        val accessToken = prefs.getString("access_token", null)?.takeIf { it.isNotBlank() } ?: return null
        val refreshToken = prefs.getString("refresh_token", null).orEmpty()
        val userId = prefs.getString("user_id", null)?.takeIf { it.isNotBlank() } ?: return null
        val phone = prefs.getString("phone", null).orEmpty()
        val expiresAt = prefs.getLong("expires_at", 0L)
        return UserSession(
            accessToken = accessToken,
            refreshToken = refreshToken,
            userId = userId,
            phone = phone,
            expiresAtEpochSec = expiresAt,
        )
    }

    fun saveSession(session: UserSession) {
        prefs.edit()
            .putString("access_token", session.accessToken)
            .putString("refresh_token", session.refreshToken)
            .putString("user_id", session.userId)
            .putString("phone", session.phone)
            .putLong("expires_at", session.expiresAtEpochSec)
            .apply()
    }

    fun clearSession() {
        prefs.edit().clear().apply()
    }
}

object AuthProfileClient {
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

    fun formatE164Phone(countryCode: String, rawDigits: String): String {
        val codeDigits = countryCode.filter { it.isDigit() }
        val numberDigits = rawDigits.filter { it.isDigit() }
        return "+$codeDigits$numberDigits"
    }

    fun formatDisplayPhone(rawPhone: String): String {
        val trimmed = rawPhone.trim()
        if (trimmed.isEmpty()) return ""
        return if (trimmed.startsWith("+")) trimmed else "+$trimmed"
    }

    fun isConfiguredTestNumber(e164Phone: String): Boolean {
        val digits = e164Phone.filter { it.isDigit() }
        return digits == "919876543210" || digits == "15555550100"
    }

    suspend fun sendPhoneOtp(e164Phone: String, isSignUp: Boolean): AuthResult<Unit> {
        val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
        val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
        if (baseUrl.isEmpty() || anonKey.isEmpty()) {
            return AuthResult.Error("Supabase credentials are not bundled in this build.")
        }

        val payload = JSONObject()
            .put("phone", e164Phone)
            .put("create_user", isSignUp)
            .toString()

        return withContext(Dispatchers.IO) {
            val (code, body) = executeHttp(
                url = "$baseUrl/auth/v1/otp",
                method = "POST",
                anonKey = anonKey,
                bearerToken = anonKey,
                body = payload,
            )
            if (code in 200..299) {
                AuthResult.Success(Unit)
            } else {
                classifyOtpError(code, body)
            }
        }
    }

    suspend fun verifyPhoneOtp(e164Phone: String, otpCode: String): AuthResult<UserSession> {
        val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
        val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
        if (baseUrl.isEmpty() || anonKey.isEmpty()) {
            return AuthResult.Error("Supabase credentials are not bundled in this build.")
        }

        val payload = JSONObject()
            .put("phone", e164Phone)
            .put("token", otpCode.trim())
            .put("type", "sms")
            .toString()

        return withContext(Dispatchers.IO) {
            val (code, body) = executeHttp(
                url = "$baseUrl/auth/v1/verify",
                method = "POST",
                anonKey = anonKey,
                bearerToken = anonKey,
                body = payload,
            )
            if (code in 200..299) {
                parseSession(body)?.let { AuthResult.Success(it) }
                    ?: AuthResult.Error("Unexpected verification response from server.")
            } else {
                AuthResult.Error(extractErrorMessage(body, "Invalid or expired OTP code (HTTP $code)."))
            }
        }
    }

    suspend fun refreshSession(refreshToken: String): AuthResult<UserSession> {
        val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
        val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
        if (baseUrl.isEmpty() || anonKey.isEmpty() || refreshToken.isBlank()) {
            return AuthResult.Error("Session expired. Please verify your phone again.")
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
                            phone = formatDisplayPhone(session.phone),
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
            .put("phone", session.phone.filter { it.isDigit() })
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
        val phone = user.optString("phone")
        val expiresAt = obj.optLong("expires_at", System.currentTimeMillis() / 1000L + 3600L)
        return UserSession(
            accessToken = accessToken,
            refreshToken = refreshToken,
            userId = userId,
            phone = phone,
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
        val rawPhone = obj.optString("phone").ifBlank { session.phone }
        return UserProfile(
            id = obj.optString("id", session.userId),
            phone = formatDisplayPhone(rawPhone),
            fullName = obj.optString("full_name", ""),
            username = rawUsername,
            bio = obj.optString("bio", ""),
            city = obj.optString("city", ""),
            identityMode = obj.optString("identity_mode", "public"),
            anonAlias = obj.optString("anon_alias", ""),
            interests = interests,
            avatarColor = obj.optString("avatar_color", "#FFCC00").ifBlank { "#FFCC00" },
            profileCompleted = obj.optBoolean("profile_completed", false),
        )
    }

    private fun classifyOtpError(code: Int, body: String): AuthResult<Nothing> {
        val lower = body.lowercase()
        return when {
            lower.contains("unable to get sms provider") || lower.contains("sms_send_failed") ->
                AuthResult.SmsProviderUnavailable(
                    "Live carrier SMS delivery is awaiting Twilio configuration in Supabase Auth. Use a test mobile number below (`+91 98765 43210` with OTP `123456`) to verify the live Supabase OTP & Profile flow right now."
                )
            lower.contains("otp_disabled") || lower.contains("signups not allowed") ->
                AuthResult.AccountNotFound(
                    "No Chit Chai account is registered with that mobile number yet. Switch to Sign Up to register."
                )
            else ->
                AuthResult.Error(extractErrorMessage(body, "Failed to send OTP (HTTP $code)."))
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
