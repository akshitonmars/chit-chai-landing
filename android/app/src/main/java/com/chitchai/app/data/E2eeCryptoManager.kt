package com.chitchai.app.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.PublicKey
import java.security.SecureRandom
import java.security.spec.ECGenParameterSpec
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Forward-secret End-to-End Encryption for ephemeral media over Realtime:
 * - Persistent ECDH P-256 (secp256r1) identity keypair sealed with Android Keystore AES-256-GCM
 * - Per-message ephemeral ECDH key exchange + HKDF-SHA256 + AES-256-GCM authentication
 */
object E2eeCryptoManager {
    private const val PREFS_NAME = "chitchai_e2ee_keys_v1"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val WRAP_KEY_ALIAS = "chitchai_e2ee_wrap_aes_v1"
    private const val AES_GCM = "AES/GCM/NoPadding"
    private const val GCM_IV_LEN = 12
    private const val GCM_TAG_BITS = 128

    private val secureRandom = SecureRandom()

    data class EncryptedPayload(
        val ephemeralPubKeyB64: String,
        val ivB64: String,
        val ciphertextB64: String,
    )

    fun generateEcKeyPair(): KeyPair {
        val kpg = KeyPairGenerator.getInstance("EC")
        kpg.initialize(ECGenParameterSpec("secp256r1"), secureRandom)
        return kpg.generateKeyPair()
    }

    fun encodePublicKey(publicKey: PublicKey): String =
        Base64.getEncoder().encodeToString(publicKey.encoded)

    fun decodePublicKey(pubKeyB64: String): PublicKey {
        val raw = Base64.getDecoder().decode(pubKeyB64)
        val kf = KeyFactory.getInstance("EC")
        return kf.generatePublic(X509EncodedKeySpec(raw))
    }

    fun decodePrivateKey(privBytes: ByteArray): PrivateKey {
        val kf = KeyFactory.getInstance("EC")
        return kf.generatePrivate(PKCS8EncodedKeySpec(privBytes))
    }

    fun encryptForPeer(
        peerPublicKeyB64: String,
        plaintext: ByteArray,
        contextInfo: String,
    ): EncryptedPayload {
        val peerPublicKey = decodePublicKey(peerPublicKeyB64)
        val ephemeralPair = generateEcKeyPair()
        val aesKey = deriveSharedAesKey(
            myPrivateKey = ephemeralPair.private,
            peerPublicKey = peerPublicKey,
            info = contextInfo.toByteArray(Charsets.UTF_8),
        )

        val iv = ByteArray(GCM_IV_LEN).also { secureRandom.nextBytes(it) }
        val cipher = Cipher.getInstance(AES_GCM)
        cipher.init(Cipher.ENCRYPT_MODE, aesKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(contextInfo.toByteArray(Charsets.UTF_8))
        val ciphertext = cipher.doFinal(plaintext)

        return EncryptedPayload(
            ephemeralPubKeyB64 = encodePublicKey(ephemeralPair.public),
            ivB64 = Base64.getEncoder().encodeToString(iv),
            ciphertextB64 = Base64.getEncoder().encodeToString(ciphertext),
        )
    }

    fun decryptFromPeer(
        myPrivateKey: PrivateKey,
        ephemeralPubKeyB64: String,
        ivB64: String,
        ciphertextB64: String,
        contextInfo: String,
    ): ByteArray {
        val ephemeralPublicKey = decodePublicKey(ephemeralPubKeyB64)
        val aesKey = deriveSharedAesKey(
            myPrivateKey = myPrivateKey,
            peerPublicKey = ephemeralPublicKey,
            info = contextInfo.toByteArray(Charsets.UTF_8),
        )
        val iv = Base64.getDecoder().decode(ivB64)
        val ciphertext = Base64.getDecoder().decode(ciphertextB64)
        val cipher = Cipher.getInstance(AES_GCM)
        cipher.init(Cipher.DECRYPT_MODE, aesKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(contextInfo.toByteArray(Charsets.UTF_8))
        return cipher.doFinal(ciphertext)
    }

    internal fun deriveSharedAesKey(
        myPrivateKey: PrivateKey,
        peerPublicKey: PublicKey,
        info: ByteArray,
    ): SecretKeySpec {
        val ka = KeyAgreement.getInstance("ECDH")
        ka.init(myPrivateKey)
        ka.doPhase(peerPublicKey, true)
        val sharedSecret = ka.generateSecret()

        // HKDF-SHA256 Extract & Expand (single 32-byte AES-256 key)
        val salt = ByteArray(32)
        val prk = hmacSha256(salt, sharedSecret)
        val okm = hmacSha256(prk, info + byteArrayOf(0x01))
        sharedSecret.fill(0)
        prk.fill(0)
        return SecretKeySpec(okm, "AES")
    }

    private fun hmacSha256(key: ByteArray, data: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        return mac.doFinal(data)
    }

    @Synchronized
    fun getOrCreateIdentityKeyPair(context: Context, userId: String): KeyPair {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedPub = prefs.getString("id_pub_$userId", null)
        val savedPrivEnc = prefs.getString("id_priv_$userId", null)
        val savedPrivIv = prefs.getString("id_priv_iv_$userId", null)

        if (!savedPub.isNullOrBlank() && !savedPrivEnc.isNullOrBlank() && !savedPrivIv.isNullOrBlank()) {
            val loaded = runCatching {
                val privBytes = unwrapWithKeystore(
                    Base64.getDecoder().decode(savedPrivEnc),
                    Base64.getDecoder().decode(savedPrivIv),
                )
                KeyPair(decodePublicKey(savedPub), decodePrivateKey(privBytes))
            }.getOrNull()
            if (loaded != null) return loaded
        }

        val fresh = generateEcKeyPair()
        val pubB64 = encodePublicKey(fresh.public)
        val (wrappedPriv, iv) = wrapWithKeystore(fresh.private.encoded)
        prefs.edit()
            .putString("id_pub_$userId", pubB64)
            .putString("id_priv_$userId", Base64.getEncoder().encodeToString(wrappedPriv))
            .putString("id_priv_iv_$userId", Base64.getEncoder().encodeToString(iv))
            .apply()
        return fresh
    }

    fun savePeerPublicKey(
        context: Context,
        myUserId: String,
        peerUserId: String,
        pubKeyB64: String,
    ) {
        if (peerUserId.isBlank() || pubKeyB64.isBlank()) return
        // Validate curve point before storing
        val valid = runCatching { decodePublicKey(pubKeyB64) }.isSuccess
        if (!valid) return
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("peer_pub_${myUserId}_$peerUserId", pubKeyB64)
            .apply()
    }

    fun getPeerPublicKey(
        context: Context,
        myUserId: String,
        peerUserId: String,
    ): String? = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .getString("peer_pub_${myUserId}_$peerUserId", null)
        ?.takeIf { it.isNotBlank() }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply()
        runCatching {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            ks.deleteEntry(WRAP_KEY_ALIAS)
        }
    }

    private fun getOrCreateWrapKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getKey(WRAP_KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        keyGen.init(
            KeyGenParameterSpec.Builder(
                WRAP_KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build(),
        )
        return keyGen.generateKey()
    }

    private fun wrapWithKeystore(rawBytes: ByteArray): Pair<ByteArray, ByteArray> {
        val cipher = Cipher.getInstance(AES_GCM)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateWrapKey())
        return cipher.doFinal(rawBytes) to cipher.iv
    }

    private fun unwrapWithKeystore(ciphertext: ByteArray, iv: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(AES_GCM)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateWrapKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(ciphertext)
    }
}
