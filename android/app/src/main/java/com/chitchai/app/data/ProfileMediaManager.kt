package com.chitchai.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

enum class ProfileMediaSlot(
    val fileName: String,
    val remoteName: String,
    val isBanner: Boolean,
) {
    PUBLIC_AVATAR("public_avatar.jpg", "public_avatar.jpg", false),
    PUBLIC_BANNER("public_banner.jpg", "public_banner.jpg", true),
    ANON_AVATAR("anon_avatar.jpg", "anon_avatar.jpg", false),
    ANON_BANNER("anon_banner.jpg", "anon_banner.jpg", true),
}

data class ProcessedProfileMedia(
    val localBitmap: Bitmap,
    val uploadJpegBytes: ByteArray,
    val compactDataUrl: String,
)

/**
 * Stores local cropped avatar & banner JPEGs per user, caches decoded Bitmaps in memory,
 * and falls back cleanly between Storage URLs and compact metadata URLs.
 */
object ProfileMediaManager {
    private val _mediaVersion = MutableStateFlow(0)
    val mediaVersion: StateFlow<Int> = _mediaVersion.asStateFlow()

    private val bitmapCache = object : LruCache<String, Bitmap>(24) {}

    private fun userDir(context: Context, userId: String): File =
        File(File(context.filesDir, "profile_media"), userId.ifBlank { "default" }).apply {
            if (!exists()) mkdirs()
        }

    fun slotFile(context: Context, userId: String, slot: ProfileMediaSlot): File =
        File(userDir(context, userId), slot.fileName)

    private fun slotCacheKey(userId: String, slot: ProfileMediaSlot): String =
        "slot:${userId}:${slot.fileName}"

    fun peekCachedSlot(userId: String, slot: ProfileMediaSlot): Bitmap? =
        bitmapCache.get(slotCacheKey(userId, slot))

    fun peekCachedRemote(remoteUrl: String, maxDimensionPx: Int = 256): Bitmap? =
        remoteUrl.takeIf { it.isNotBlank() }?.let { bitmapCache.get("url:$maxDimensionPx:$it") }

    suspend fun importMediaFromUri(
        context: Context,
        userId: String,
        slot: ProfileMediaSlot,
        uri: Uri,
    ): ProcessedProfileMedia? = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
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
        val rawMax = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
        val targetDecodeMax = if (slot.isBanner) 1600 else 960
        var sample = 1
        while (rawMax / sample > targetDecodeMax) {
            sample *= 2
        }

        val decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(
                stream,
                null,
                BitmapFactory.Options().apply { inSampleSize = sample },
            )
        } ?: return@withContext null

        val oriented = applyExifOrientation(decoded, orientation)
        if (oriented !== decoded) decoded.recycle()

        val processed = if (slot.isBanner) {
            scaleBannerBitmap(oriented, maxWidth = 1440)
        } else {
            cropSquareBitmap(oriented, targetSize = 512)
        }
        if (processed !== oriented) oriented.recycle()

        val uploadBytes = compressJpeg(processed, quality = if (slot.isBanner) 85 else 88)
        val compactDataUrl = buildCompactDataUrl(processed, slot.isBanner)

        val targetFile = slotFile(context, userId, slot)
        FileOutputStream(targetFile).use { fos ->
            fos.write(uploadBytes)
            fos.flush()
        }

        bitmapCache.put(slotCacheKey(userId, slot), processed)
        _mediaVersion.value += 1
        ProcessedProfileMedia(
            localBitmap = processed,
            uploadJpegBytes = uploadBytes,
            compactDataUrl = compactDataUrl,
        )
    }

    suspend fun loadSlotBitmap(
        context: Context,
        userId: String,
        slot: ProfileMediaSlot,
        remoteUrl: String,
    ): Bitmap? {
        if (userId.isBlank()) return null
        peekCachedSlot(userId, slot)?.let { return it }

        return withContext(Dispatchers.IO) {
            val file = slotFile(context, userId, slot)
            if (file.exists() && file.length() > 0L) {
                val decoded = runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
                if (decoded != null) {
                    bitmapCache.put(slotCacheKey(userId, slot), decoded)
                    return@withContext decoded
                }
            }

            if (remoteUrl.isNotBlank()) {
                val downloaded = decodeRemoteOrDataUrl(remoteUrl, if (slot.isBanner) 1440 else 512)
                if (downloaded != null) {
                    runCatching {
                        FileOutputStream(file).use { fos ->
                            downloaded.compress(Bitmap.CompressFormat.JPEG, 86, fos)
                        }
                    }
                    bitmapCache.put(slotCacheKey(userId, slot), downloaded)
                    return@withContext downloaded
                }
            }
            null
        }
    }

    suspend fun loadRemoteBitmap(
        context: Context,
        remoteUrl: String,
        maxDimensionPx: Int = 256,
    ): Bitmap? {
        val clean = remoteUrl.trim()
        if (clean.isEmpty()) return null
        peekCachedRemote(clean, maxDimensionPx)?.let { return it }

        return withContext(Dispatchers.IO) {
            val bmp = decodeRemoteOrDataUrl(clean, maxDimensionPx)
            if (bmp != null) {
                bitmapCache.put("url:$maxDimensionPx:$clean", bmp)
            }
            bmp
        }
    }

    fun removeSlotMedia(context: Context, userId: String, slot: ProfileMediaSlot) {
        bitmapCache.remove(slotCacheKey(userId, slot))
        runCatching { slotFile(context, userId, slot).delete() }
        _mediaVersion.value += 1
    }

    fun clearAllMemoryCache() {
        bitmapCache.evictAll()
        _mediaVersion.value += 1
    }

    fun clearUserMedia(context: Context, userId: String) {
        ProfileMediaSlot.entries.forEach { slot ->
            bitmapCache.remove(slotCacheKey(userId, slot))
        }
        runCatching { userDir(context, userId).deleteRecursively() }
        _mediaVersion.value += 1
    }

    private fun decodeRemoteOrDataUrl(rawUrl: String, maxDim: Int): Bitmap? {
        val clean = rawUrl.trim()
        if (clean.startsWith("data:image/", ignoreCase = true)) {
            val comma = clean.indexOf(',')
            if (comma <= 0 || comma >= clean.length - 1) return null
            val bytes = runCatching { Base64.decode(clean.substring(comma + 1), Base64.DEFAULT) }.getOrNull()
                ?: return null
            return decodeSampledBytes(bytes, maxDim)
        }
        if (clean.startsWith("https://", ignoreCase = true) || clean.startsWith("http://", ignoreCase = true)) {
            val bytes = runCatching {
                val req = Request.Builder().url(clean).get().build()
                DirectChatClient.httpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) resp.body?.bytes() else null
                }
            }.getOrNull() ?: return null
            return decodeSampledBytes(bytes, maxDim)
        }
        return null
    }

    private fun decodeSampledBytes(bytes: ByteArray, maxDim: Int): Bitmap? {
        if (bytes.isEmpty()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val maxSide = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
        var sample = 1
        while (maxSide / sample > maxDim) {
            sample *= 2
        }
        return BitmapFactory.decodeByteArray(
            bytes,
            0,
            bytes.size,
            BitmapFactory.Options().apply { inSampleSize = sample },
        )
    }

    private fun cropSquareBitmap(source: Bitmap, targetSize: Int): Bitmap {
        val side = minOf(source.width, source.height).coerceAtLeast(1)
        val left = ((source.width - side) / 2).coerceAtLeast(0)
        val top = ((source.height - side) / 2).coerceAtLeast(0)
        val square = if (source.width == source.height) {
            source
        } else {
            Bitmap.createBitmap(source, left, top, side, side)
        }
        val finalSize = minOf(side, targetSize).coerceAtLeast(1)
        return if (square.width == finalSize && square.height == finalSize) {
            square
        } else {
            val scaled = Bitmap.createScaledBitmap(square, finalSize, finalSize, true)
            if (square !== source) square.recycle()
            scaled
        }
    }

    private fun scaleBannerBitmap(source: Bitmap, maxWidth: Int): Bitmap {
        val ratio = source.width.toFloat() / source.height.coerceAtLeast(1).toFloat()
        val cropped = if (ratio < 1.35f) {
            val targetH = (source.width / 2.2f).toInt().coerceIn(1, source.height)
            val top = ((source.height - targetH) / 2).coerceAtLeast(0)
            Bitmap.createBitmap(source, 0, top, source.width, targetH)
        } else {
            source
        }
        if (cropped.width <= maxWidth) return cropped
        val targetH = (cropped.height * (maxWidth.toFloat() / cropped.width.toFloat())).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(cropped, maxWidth, targetH, true)
        if (cropped !== source) cropped.recycle()
        return scaled
    }

    private fun buildCompactDataUrl(source: Bitmap, isBanner: Boolean): String {
        val maxW = if (isBanner) 520 else 160
        val w = source.width.coerceAtLeast(1)
        val h = source.height.coerceAtLeast(1)
        val thumb = if (w <= maxW) {
            source
        } else {
            val scaledH = (h * (maxW.toFloat() / w.toFloat())).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(source, maxW, scaledH, true)
        }
        val bytes = compressJpeg(thumb, quality = if (isBanner) 58 else 64)
        if (thumb !== source) thumb.recycle()
        return "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    private fun compressJpeg(bitmap: Bitmap, quality: Int): ByteArray {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        return out.toByteArray()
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
}

@Composable
fun rememberProfileSlotBitmap(
    userId: String,
    slot: ProfileMediaSlot,
    remoteUrl: String,
): Bitmap? {
    val context = LocalContext.current
    val version by ProfileMediaManager.mediaVersion.collectAsState()
    var bitmap by remember(userId, slot, remoteUrl) {
        mutableStateOf(ProfileMediaManager.peekCachedSlot(userId, slot))
    }

    LaunchedEffect(userId, slot, remoteUrl, version) {
        bitmap = ProfileMediaManager.loadSlotBitmap(context, userId, slot, remoteUrl)
    }
    return bitmap
}

@Composable
fun rememberRemoteProfileBitmap(
    remoteUrl: String,
    maxDimensionPx: Int = 280,
): Bitmap? {
    val context = LocalContext.current
    var bitmap by remember(remoteUrl, maxDimensionPx) {
        mutableStateOf(ProfileMediaManager.peekCachedRemote(remoteUrl, maxDimensionPx))
    }

    LaunchedEffect(remoteUrl, maxDimensionPx) {
        bitmap = if (remoteUrl.isBlank()) {
            null
        } else {
            ProfileMediaManager.loadRemoteBitmap(context, remoteUrl, maxDimensionPx = maxDimensionPx)
        }
    }
    return bitmap
}

@Composable
fun rememberRemoteAvatarBitmap(remoteUrl: String): Bitmap? =
    rememberRemoteProfileBitmap(remoteUrl = remoteUrl, maxDimensionPx = 280)

/**
 * Persists joined Stalls and instant identity toggles locally per user so edits reflect
 * immediately on Profile and Stalls before or alongside Supabase network sync.
 */
class LocalProfilePreferencesStore(context: Context) {
    private val prefs = context.getSharedPreferences("chitchai_profile_prefs_v1", Context.MODE_PRIVATE)

    fun loadJoinedStallIds(userId: String): List<String> {
        if (userId.isBlank()) return defaultJoinedIds()
        if (!prefs.getBoolean("stalls_init_$userId", false)) {
            val defaults = defaultJoinedIds()
            saveJoinedStallIds(userId, defaults)
            return defaults
        }
        val raw = prefs.getString("stalls_$userId", "[]") ?: "[]"
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val id = arr.optString(i).trim()
                if (id.isNotEmpty()) add(id)
            }
        }
    }

    fun saveJoinedStallIds(userId: String, stallIds: List<String>) {
        if (userId.isBlank()) return
        val arr = JSONArray().apply { stallIds.distinct().forEach { put(it) } }
        prefs.edit()
            .putBoolean("stalls_init_$userId", true)
            .putString("stalls_$userId", arr.toString())
            .apply()
    }

    fun mergeLocalIdentityCache(profile: UserProfile): UserProfile {
        val raw = prefs.getString("id_cfg_${profile.id}", null) ?: run {
            val joined = if (profile.joinedStallIds.isNotEmpty()) {
                profile.joinedStallIds
            } else {
                loadJoinedStallIds(profile.id)
            }
            return profile.copy(joinedStallIds = joined)
        }
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return profile
        val joined = if (profile.joinedStallIds.isNotEmpty()) {
            profile.joinedStallIds
        } else {
            loadJoinedStallIds(profile.id)
        }
        return profile.copy(
            avatarUrl = profile.avatarUrl.ifBlank { obj.optString("avatarUrl", "") },
            bannerUrl = profile.bannerUrl.ifBlank { obj.optString("bannerUrl", "") },
            anonymousEnabled = if (obj.has("anonymousEnabled")) obj.optBoolean("anonymousEnabled", profile.anonymousEnabled) else profile.anonymousEnabled,
            anonAlias = profile.anonAlias.ifBlank { obj.optString("anonAlias", "") },
            anonBio = profile.anonBio.ifBlank { obj.optString("anonBio", "") },
            anonAvatarColor = obj.optString("anonAvatarColor", profile.anonAvatarColor).ifBlank { "#0D0D0D" },
            anonAvatarUrl = profile.anonAvatarUrl.ifBlank { obj.optString("anonAvatarUrl", "") },
            anonBannerUrl = profile.anonBannerUrl.ifBlank { obj.optString("anonBannerUrl", "") },
            revealPublicToFriendsInStalls = if (obj.has("revealPublicToFriendsInStalls")) {
                obj.optBoolean("revealPublicToFriendsInStalls", profile.revealPublicToFriendsInStalls)
            } else {
                profile.revealPublicToFriendsInStalls
            },
            joinedStallIds = joined,
        )
    }

    fun saveIdentityCache(profile: UserProfile) {
        if (profile.id.isBlank()) return
        saveJoinedStallIds(profile.id, profile.joinedStallIds)
        val obj = JSONObject()
            .put("avatarUrl", profile.avatarUrl)
            .put("bannerUrl", profile.bannerUrl)
            .put("anonymousEnabled", profile.anonymousEnabled)
            .put("anonAlias", profile.anonAlias)
            .put("anonBio", profile.anonBio)
            .put("anonAvatarColor", profile.anonAvatarColor)
            .put("anonAvatarUrl", profile.anonAvatarUrl)
            .put("anonBannerUrl", profile.anonBannerUrl)
            .put("revealPublicToFriendsInStalls", profile.revealPublicToFriendsInStalls)
        prefs.edit().putString("id_cfg_${profile.id}", obj.toString()).apply()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    companion object {
        fun defaultJoinedIds(): List<String> =
            ChitChaiRepository.heroBranches.map { it.id }
    }
}
