package com.chitchai.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.provider.OpenableColumns
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * On-device AES-256-GCM encrypted media vault.
 * Strips image EXIF metadata on import and never uploads or leaks attached files to Chit Chai's backend.
 */
object SecureMediaVault {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "chitchai_private_media_key_v1"
    private const val AES_GCM = "AES/GCM/NoPadding"
    private const val GCM_IV_LEN = 12
    private const val GCM_TAG_BITS = 128
    private const val MAX_FILE_BYTES = 15 * 1024 * 1024
    private const val VAULT_DIR_NAME = "private_media"

    private fun vaultDir(context: Context): File =
        File(context.filesDir, VAULT_DIR_NAME).apply { if (!exists()) mkdirs() }

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        keyGen.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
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

    private fun encryptAndStore(context: Context, plainBytes: ByteArray): String {
        val key = getOrCreateKey()
        val cipher = Cipher.getInstance(AES_GCM)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plainBytes)

        val fileName = "${UUID.randomUUID()}.enc"
        val outFile = File(vaultDir(context), fileName)
        outFile.outputStream().use { fos ->
            fos.write(iv.size)
            fos.write(iv)
            fos.write(ciphertext)
        }
        return fileName
    }

    suspend fun importFromUri(
        context: Context,
        uri: Uri,
        preferredKind: LocalMediaKind? = null,
    ): LocalMediaAttachment? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri).orEmpty().ifBlank { "application/octet-stream" }
            val kind = preferredKind ?: when {
                mimeType.startsWith("image/") -> LocalMediaKind.IMAGE
                mimeType.startsWith("video/") -> LocalMediaKind.VIDEO
                looksLikeImageUri(resolver, uri) -> LocalMediaKind.IMAGE
                else -> LocalMediaKind.DOCUMENT
            }

            val payloadBytes = if (kind == LocalMediaKind.IMAGE) {
                sanitizeAndCompressImage(resolver, uri) ?: return@runCatching null
            } else {
                resolver.openInputStream(uri)?.use { input ->
                    val buffer = ByteArrayOutputStream()
                    val chunk = ByteArray(16 * 1024)
                    var total = 0
                    while (true) {
                        val read = input.read(chunk)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_FILE_BYTES) return@runCatching null
                        buffer.write(chunk, 0, read)
                    }
                    buffer.toByteArray()
                } ?: return@runCatching null
            }

            if (payloadBytes.isEmpty()) return@runCatching null
            val safeLabel = when (kind) {
                LocalMediaKind.IMAGE -> "Private photo"
                LocalMediaKind.VIDEO -> "Private video"
                LocalMediaKind.DOCUMENT -> querySanitizedDisplayName(resolver, uri) ?: "Private file"
            }

            val encFileName = encryptAndStore(context, payloadBytes)
            LocalMediaAttachment(
                id = UUID.randomUUID().toString(),
                kind = kind,
                mimeType = if (kind == LocalMediaKind.IMAGE) "image/jpeg" else mimeType,
                sizeBytes = payloadBytes.size.toLong(),
                label = safeLabel,
                encryptedFileName = encFileName,
            )
        }.getOrNull()
    }

    suspend fun importDecryptedBytes(
        context: Context,
        bytes: ByteArray,
        kind: LocalMediaKind,
        mimeType: String,
        label: String,
        attachmentId: String = UUID.randomUUID().toString(),
    ): LocalMediaAttachment? = withContext(Dispatchers.IO) {
        if (bytes.isEmpty()) return@withContext null
        runCatching {
            val encFileName = encryptAndStore(context, bytes)
            LocalMediaAttachment(
                id = attachmentId,
                kind = kind,
                mimeType = mimeType,
                sizeBytes = bytes.size.toLong(),
                label = label,
                encryptedFileName = encFileName,
            )
        }.getOrNull()
    }

    suspend fun prepareWireMediaBytes(
        context: Context,
        attachment: LocalMediaAttachment,
        maxImageBytes: Int = 220 * 1024,
        maxOtherBytes: Int = 512 * 1024,
    ): ByteArray? = withContext(Dispatchers.IO) {
        val raw = decryptBytes(context, attachment) ?: return@withContext null
        if (attachment.kind != LocalMediaKind.IMAGE) {
            return@withContext if (raw.size <= maxOtherBytes) raw else null
        }
        if (raw.size <= maxImageBytes) return@withContext raw

        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
            val original = BitmapFactory.decodeByteArray(raw, 0, raw.size) ?: return@runCatching null
            var candidate: ByteArray? = null
            val targets = listOf(1080 to 78, 880 to 72, 720 to 62)
            for ((maxDim, quality) in targets) {
                val maxSide = maxOf(original.width, original.height).coerceAtLeast(1)
                val scaled = if (maxSide > maxDim) {
                    val scale = maxDim.toFloat() / maxSide.toFloat()
                    Bitmap.createScaledBitmap(
                        original,
                        (original.width * scale).toInt().coerceAtLeast(1),
                        (original.height * scale).toInt().coerceAtLeast(1),
                        true,
                    )
                } else {
                    original
                }
                val baos = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                if (scaled !== original) scaled.recycle()
                val attempt = baos.toByteArray()
                candidate = attempt
                if (attempt.size <= maxImageBytes) break
            }
            original.recycle()
            candidate
        }.getOrNull()
    }

    suspend fun importBitmapSnapshot(
        context: Context,
        bitmap: Bitmap,
    ): LocalMediaAttachment? = withContext(Dispatchers.IO) {
        runCatching {
            val baos = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 88, baos)
            val bytes = baos.toByteArray()
            if (bytes.isEmpty()) return@runCatching null
            val encFileName = encryptAndStore(context, bytes)
            LocalMediaAttachment(
                id = UUID.randomUUID().toString(),
                kind = LocalMediaKind.IMAGE,
                mimeType = "image/jpeg",
                sizeBytes = bytes.size.toLong(),
                label = "Camera snapshot",
                encryptedFileName = encFileName,
            )
        }.getOrNull()
    }

    suspend fun decryptBytes(
        context: Context,
        attachment: LocalMediaAttachment,
    ): ByteArray? = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(vaultDir(context), attachment.encryptedFileName)
            if (!file.exists()) return@runCatching null
            val raw = file.readBytes()
            if (raw.size <= GCM_IV_LEN + 1) return@runCatching null
            val ivLen = raw[0].toInt() and 0xFF
            if (ivLen <= 0 || raw.size <= 1 + ivLen) return@runCatching null
            val iv = raw.copyOfRange(1, 1 + ivLen)
            val ciphertext = raw.copyOfRange(1 + ivLen, raw.size)

            val cipher = Cipher.getInstance(AES_GCM)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.doFinal(ciphertext)
        }.getOrNull()
    }

    suspend fun decodeBitmap(
        context: Context,
        attachment: LocalMediaAttachment,
        maxDimensionPx: Int = 1080,
    ): Bitmap? = withContext(Dispatchers.IO) {
        if (attachment.kind != LocalMediaKind.IMAGE) return@withContext null
        val bytes = decryptBytes(context, attachment) ?: return@withContext null
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
            var sample = 1
            while (maxSide / sample > maxDimensionPx) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        }.getOrNull()
    }

    fun deleteAttachment(context: Context, attachment: LocalMediaAttachment) {
        runCatching {
            val file = File(vaultDir(context), attachment.encryptedFileName)
            if (file.exists()) {
                // Overwrite with random bytes before deleting
                val size = file.length().toInt().coerceIn(0, 65536)
                if (size > 0) {
                    val noise = ByteArray(size)
                    SecureRandom().nextBytes(noise)
                    file.writeBytes(noise)
                }
                file.delete()
            }
        }
    }

    fun clearAll(context: Context) {
        runCatching {
            vaultDir(context).deleteRecursively()
        }
    }

    fun formatSize(bytes: Long): String = when {
        bytes < 1024L -> "${bytes} B"
        bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
        else -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
    }

    private fun sanitizeAndCompressImage(
        resolver: android.content.ContentResolver,
        uri: Uri,
    ): ByteArray? {
        val orientation = resolver.openInputStream(uri)?.use { stream ->
            runCatching {
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        val maxSide = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
        var sample = 1
        while (maxSide / sample > 1440) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val rotated = applyExifOrientation(decoded, orientation)
        val baos = ByteArrayOutputStream()
        rotated.compress(Bitmap.CompressFormat.JPEG, 86, baos)
        if (rotated !== decoded) decoded.recycle()
        rotated.recycle()
        return baos.toByteArray()
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            else -> return bitmap
        }
        return runCatching {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }.getOrDefault(bitmap)
    }

    private fun querySanitizedDisplayName(
        resolver: android.content.ContentResolver,
        uri: Uri,
    ): String? {
        return runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        cursor.getString(idx)
                            ?.substringAfterLast('/')
                            ?.substringAfterLast('\\')
                            ?.take(42)
                    } else null
                } else null
            }
        }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    private fun looksLikeImageUri(
        resolver: android.content.ContentResolver,
        uri: Uri,
    ): Boolean = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        bounds.outWidth > 0 && bounds.outHeight > 0
    }.getOrDefault(false)
}
