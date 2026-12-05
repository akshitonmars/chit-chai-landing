package com.chitchai.app.data

import com.chitchai.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

sealed interface EarlyAccessResult {
    data object Success : EarlyAccessResult
    data object Duplicate : EarlyAccessResult
    data class Error(val message: String) : EarlyAccessResult
}

object EarlyAccessClient {
    private val EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

    /**
     * Supabase Auth Phone OTP endpoint (`external_phone_enabled = true`) & `public.mobile_signups`
     * schema are prepared on the backend. SMS gateway credentials are pending, so onboarding phone
     * buttons surface an honest status message instead of claiming to send an SMS.
     */
    const val PHONE_OTP_PENDING_MESSAGE =
        "Mobile OTP sign-up is prepared in Supabase Auth and awaiting SMS provider setup (coming soon)."

    fun phoneOtpEndpoint(): String =
        "${BuildConfig.SUPABASE_URL.trimEnd('/')}/auth/v1/otp"

    suspend fun submitWaitlist(rawEmail: String, interest: String): EarlyAccessResult {
        val email = rawEmail.trim().lowercase()
        if (email.isEmpty() || !EMAIL_REGEX.matches(email)) {
            return EarlyAccessResult.Error("Please enter a valid email address.")
        }

        val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
        val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
        if (baseUrl.isEmpty() || anonKey.isEmpty()) {
            return EarlyAccessResult.Error(
                "Waitlist endpoint is not bundled in this local build. Open chitchai.vercel.app or set SUPABASE_URL / SUPABASE_ANON_KEY at build time."
            )
        }

        return withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                val endpoint = URL("$baseUrl/rest/v1/early_access")
                connection = (endpoint.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 10_000
                    readTimeout = 10_000
                    doOutput = true
                    setRequestProperty("apikey", anonKey)
                    setRequestProperty("Authorization", "Bearer $anonKey")
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("Prefer", "return=minimal")
                }

                val payload = JSONObject()
                    .put("email", email)
                    .put("interest", interest)
                    .toString()

                OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(payload)
                    writer.flush()
                }

                val statusCode = connection.responseCode
                if (statusCode in 200..299) {
                    return@withContext EarlyAccessResult.Success
                }

                val errorBody = connection.errorStream?.let { stream ->
                    BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
                } ?: ""

                if (statusCode == HttpURLConnection.HTTP_CONFLICT || errorBody.contains("23505")) {
                    EarlyAccessResult.Duplicate
                } else {
                    EarlyAccessResult.Error("Unable to join right now (HTTP $statusCode). Please try again.")
                }
            } catch (_: Exception) {
                EarlyAccessResult.Error("Network error while connecting. Check your internet and retry.")
            } finally {
                connection?.disconnect()
            }
        }
    }
}
