package com.chitchai.app.data

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class BiometricVaultRecord(
    val userId: String,
    val email: String,
    val username: String,
    val credentialId: String,
    val deviceKeyHash: String,
    val encryptedCredentialB64: String,
    val ivB64: String,
    val usesStrongCrypto: Boolean,
)

enum class BiometricCapability {
    STRONG_HARDWARE,
    WEAK_BIOMETRIC,
    NONE,
}

/**
 * Manages optional Fingerprint / Biometric passkey binding on Android.
 * Enforces strictly ONE device biometric passkey <-> ONE Chit Chai account.
 */
object BiometricPasskeyManager {
    private const val PREFS_NAME = "chitchai_biometric_vault"
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val STRONG_KEY_ALIAS = "chitchai_bio_strong_aes"
    private const val APP_KEY_ALIAS = "chitchai_bio_app_aes"

    @SuppressLint("HardwareIds")
    fun getDeviceKeyHash(context: Context): String {
        val androidId = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull().orEmpty().ifBlank { "fallback-android-device" }
        return AuthProfileClient.sha256Hex("chitchai-bio-device:$androidId")
    }

    fun getCapability(context: Context): BiometricCapability {
        val mgr = BiometricManager.from(context)
        return when {
            mgr.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
                BiometricManager.BIOMETRIC_SUCCESS -> BiometricCapability.STRONG_HARDWARE
            mgr.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
                BiometricManager.BIOMETRIC_SUCCESS -> BiometricCapability.WEAK_BIOMETRIC
            else -> BiometricCapability.NONE
        }
    }

    fun getBoundRecord(context: Context): BiometricVaultRecord? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val userId = prefs.getString("user_id", null)?.takeIf { it.isNotBlank() } ?: return null
        val email = prefs.getString("email", null).orEmpty()
        val username = prefs.getString("username", null).orEmpty()
        val credentialId = prefs.getString("credential_id", null)?.takeIf { it.isNotBlank() } ?: return null
        val deviceKeyHash = prefs.getString("device_key_hash", null).orEmpty()
        val cipherB64 = prefs.getString("encrypted_cred", null)?.takeIf { it.isNotBlank() } ?: return null
        val ivB64 = prefs.getString("iv", null)?.takeIf { it.isNotBlank() } ?: return null
        val usesStrongCrypto = prefs.getBoolean("uses_strong_crypto", false)
        return BiometricVaultRecord(
            userId = userId,
            email = email,
            username = username,
            credentialId = credentialId,
            deviceKeyHash = deviceKeyHash,
            encryptedCredentialB64 = cipherB64,
            ivB64 = ivB64,
            usesStrongCrypto = usesStrongCrypto,
        )
    }

    fun isBoundToUser(context: Context, userId: String): Boolean {
        val bound = getBoundRecord(context) ?: return false
        return bound.userId == userId
    }

    fun isBoundToAnotherUser(context: Context, userId: String): BiometricVaultRecord? {
        val bound = getBoundRecord(context) ?: return null
        return if (bound.userId != userId) bound else null
    }

    fun canUnlockForUser(
        context: Context,
        userId: String,
        expectedCredentialId: String,
    ): Boolean {
        val bound = getBoundRecord(context) ?: return false
        if (bound.userId != userId) return false
        if (expectedCredentialId.isNotBlank() && bound.credentialId != expectedCredentialId) return false
        return getCapability(context) != BiometricCapability.NONE
    }

    fun clearVault(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply()
        runCatching {
            val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            ks.deleteEntry(STRONG_KEY_ALIAS)
            ks.deleteEntry(APP_KEY_ALIAS)
        }
    }

    fun enrollBiometric(
        activity: FragmentActivity,
        userId: String,
        email: String,
        username: String,
        derivedPinPassword: String,
        onSuccess: (credentialId: String, deviceKeyHash: String) -> Unit,
        onError: (String) -> Unit,
    ) {
        val existingOther = isBoundToAnotherUser(activity, userId)
        if (existingOther != null) {
            val label = existingOther.username.ifBlank { existingOther.email }
            onError(
                "This device's biometric passkey is already bound to @$label. A single biometric passkey can only be used with one account."
            )
            return
        }

        val capability = getCapability(activity)
        if (capability == BiometricCapability.NONE) {
            onError("No fingerprint or biometric sensor is enrolled on this device.")
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val deviceHash = getDeviceKeyHash(activity)
        val credentialId = "android_${UUID.randomUUID()}"

        val cryptoCipher = if (capability == BiometricCapability.STRONG_HARDWARE) {
            runCatching { getOrCreateStrongEncryptCipher() }.getOrNull()
        } else {
            null
        }

        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    runCatching {
                        val encResult = result.cryptoObject?.cipher
                        val usesStrong = encResult != null
                        val (cipherBytes, ivBytes) = if (encResult != null) {
                            encResult.doFinal(derivedPinPassword.toByteArray(Charsets.UTF_8)) to encResult.iv
                        } else {
                            val appCipher = getOrCreateAppEncryptCipher()
                            appCipher.doFinal(derivedPinPassword.toByteArray(Charsets.UTF_8)) to appCipher.iv
                        }

                        activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                            .putString("user_id", userId)
                            .putString("email", email.lowercase())
                            .putString("username", username.lowercase())
                            .putString("credential_id", credentialId)
                            .putString("device_key_hash", deviceHash)
                            .putString("encrypted_cred", Base64.encodeToString(cipherBytes, Base64.NO_WRAP))
                            .putString("iv", Base64.encodeToString(ivBytes, Base64.NO_WRAP))
                            .putBoolean("uses_strong_crypto", usesStrong)
                            .apply()

                        onSuccess(credentialId, deviceHash)
                    }.onFailure { err ->
                        onError("Failed to seal biometric passkey: ${err.localizedMessage ?: "KeyStore error"}")
                    }
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    onError(errString.toString())
                }

                override fun onAuthenticationFailed() {
                    // System shows "Try again" automatically until canceled or succeeded
                }
            },
        )

        val promptInfoBuilder = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Link Fingerprint Passkey")
            .setSubtitle("Bind exclusively to ${if (username.isNotBlank()) "@$username" else email}")
            .setNegativeButtonText("Cancel")

        if (cryptoCipher != null) {
            promptInfoBuilder.setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            prompt.authenticate(promptInfoBuilder.build(), BiometricPrompt.CryptoObject(cryptoCipher))
        } else {
            promptInfoBuilder.setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK
            )
            prompt.authenticate(promptInfoBuilder.build())
        }
    }

    fun authenticateForAccount(
        activity: FragmentActivity,
        expectedUserId: String,
        displayAccountLabel: String,
        onSuccess: (derivedPinPassword: String) -> Unit,
        onError: (String) -> Unit,
    ) {
        val bound = getBoundRecord(activity)
        if (bound == null || bound.userId != expectedUserId) {
            onError("No biometric passkey is registered for this account on this device.")
            return
        }

        val capability = getCapability(activity)
        if (capability == BiometricCapability.NONE) {
            onError("Biometric authentication is unavailable. Enter your 6-digit PIN passkey instead.")
            return
        }

        val iv = Base64.decode(bound.ivB64, Base64.NO_WRAP)
        val cipherBytes = Base64.decode(bound.encryptedCredentialB64, Base64.NO_WRAP)
        val decryptCipher = if (bound.usesStrongCrypto) {
            runCatching { getStrongDecryptCipher(iv) }.getOrNull()
        } else {
            null
        }

        if (bound.usesStrongCrypto && decryptCipher == null) {
            clearVault(activity)
            onError("Biometric hardware key was invalidated. Sign in with your 6-digit PIN to re-enable biometric.")
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    runCatching {
                        val plainBytes = if (result.cryptoObject?.cipher != null) {
                            result.cryptoObject!!.cipher!!.doFinal(cipherBytes)
                        } else {
                            val appCipher = getAppDecryptCipher(iv)
                            appCipher.doFinal(cipherBytes)
                        }
                        onSuccess(String(plainBytes, Charsets.UTF_8))
                    }.onFailure {
                        onError("Could not unlock biometric vault. Use your 6-digit PIN passkey.")
                    }
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    onError(errString.toString())
                }

                override fun onAuthenticationFailed() {
                    // User can retry fingerprint cleanly
                }
            },
        )

        val builder = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Chit Chai Biometric Passkey")
            .setSubtitle("Unlock $displayAccountLabel")
            .setNegativeButtonText("Use 6-Digit PIN")

        if (decryptCipher != null) {
            builder.setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            prompt.authenticate(builder.build(), BiometricPrompt.CryptoObject(decryptCipher))
        } else {
            builder.setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK
            )
            prompt.authenticate(builder.build())
        }
    }

    private fun getOrCreateStrongEncryptCipher(): Cipher {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        ks.deleteEntry(STRONG_KEY_ALIAS)

        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val specBuilder = KeyGenParameterSpec.Builder(
            STRONG_KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setUserAuthenticationRequired(true)
            .setInvalidatedByBiometricEnrollment(false)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            specBuilder.setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
        } else {
            @Suppress("DEPRECATION")
            specBuilder.setUserAuthenticationValidityDurationSeconds(-1)
        }

        keyGen.init(specBuilder.build())
        val secretKey = keyGen.generateKey()
        return Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.ENCRYPT_MODE, secretKey)
        }
    }

    private fun getStrongDecryptCipher(iv: ByteArray): Cipher {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val key = ks.getKey(STRONG_KEY_ALIAS, null) as SecretKey
        return Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        }
    }

    private fun getOrCreateAppEncryptCipher(): Cipher {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val key = (ks.getKey(APP_KEY_ALIAS, null) as? SecretKey) ?: run {
            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
            keyGen.init(
                KeyGenParameterSpec.Builder(
                    APP_KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build()
            )
            keyGen.generateKey()
        }
        return Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.ENCRYPT_MODE, key)
        }
    }

    private fun getAppDecryptCipher(iv: ByteArray): Cipher {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val key = ks.getKey(APP_KEY_ALIAS, null) as SecretKey
        return Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        }
    }
}
