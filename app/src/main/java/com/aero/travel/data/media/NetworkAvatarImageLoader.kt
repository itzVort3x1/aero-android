package com.aero.travel.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.aero.travel.data.auth.JwtExpiryDecoder
import com.aero.travel.domain.media.AvatarImageLoader
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest

/**
 * Offline-capable avatar image loader backed by an unauthenticated [OkHttpClient],
 * in-memory [LruCache], and sandbox disk cache (`cacheDir/aero_avatars`).
 */
class NetworkAvatarImageLoader(
    context: Context,
    private val okHttpClient: OkHttpClient,
    private val maxDimensionPx: Int = 256
) : AvatarImageLoader {

    private val cacheRoot = File(context.applicationContext.cacheDir, AVATAR_CACHE_DIR)
    private val memoryCache = object : LruCache<String, Bitmap>(16) {}

    override suspend fun loadAvatar(url: String): ImageBitmap? = withContext(Dispatchers.IO) {
        val validUrl = JwtExpiryDecoder.sanitizeHttpsAvatarUrl(url) ?: return@withContext null

        memoryCache.get(validUrl)?.let { cached ->
            return@withContext cached.asImageBitmap()
        }

        val diskFile = cacheFileFor(validUrl)
        if (diskFile.exists() && diskFile.length() in 1L..MAX_AVATAR_BYTES) {
            decodeBoundedBitmap(diskFile.readBytes())?.let { bitmap ->
                memoryCache.put(validUrl, bitmap)
                return@withContext bitmap.asImageBitmap()
            }
        }

        val bytes = fetchImageBytes(validUrl) ?: return@withContext null
        val bitmap = decodeBoundedBitmap(bytes) ?: return@withContext null

        writeDiskCache(diskFile, bytes)
        memoryCache.put(validUrl, bitmap)
        bitmap.asImageBitmap()
    }

    override suspend fun clearCache() = withContext(Dispatchers.IO) {
        memoryCache.evictAll()
        if (cacheRoot.exists()) {
            cacheRoot.deleteRecursively()
        }
    }

    private fun fetchImageBytes(url: String): ByteArray? = try {
        val request = Request.Builder()
            .url(url)
            .get()
            .header("Accept", "image/*")
            .build()

        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val contentType = response.header("Content-Type").orEmpty()
            if (!contentType.startsWith("image/", ignoreCase = true)) return null

            val contentLength = response.header("Content-Length")?.toLongOrNull()
            if (contentLength != null && contentLength > MAX_AVATAR_BYTES) return null

            val body = response.body ?: return null
            val buffer = body.source()
            if (buffer.request(MAX_AVATAR_BYTES + 1)) {
                // Reject oversized payloads above 2 MB
                return null
            }
            buffer.readByteArray()
        }
    } catch (cancel: CancellationException) {
        throw cancel
    } catch (_: Throwable) {
        null
    }

    private fun decodeBoundedBitmap(bytes: ByteArray): Bitmap? {
        if (bytes.isEmpty() || bytes.size > MAX_AVATAR_BYTES) return null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimensionPx)
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
    }

    private fun calculateInSampleSize(width: Int, height: Int, targetMax: Int): Int {
        var sample = 1
        while (width / (sample * 2) >= targetMax && height / (sample * 2) >= targetMax) {
            sample *= 2
        }
        return sample
    }

    private fun cacheFileFor(url: String): File {
        val digest = MessageDigest.getInstance("SHA-256").digest(url.toByteArray())
        val hexName = digest.joinToString(separator = "") { "%02x".format(it) }
        return File(cacheRoot, "$hexName.img")
    }

    private fun writeDiskCache(target: File, bytes: ByteArray) {
        runCatching {
            cacheRoot.mkdirs()
            val temp = File(cacheRoot, "${target.name}.tmp")
            temp.writeBytes(bytes)
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
        }
    }

    private companion object {
        const val AVATAR_CACHE_DIR = "aero_avatars"
        const val MAX_AVATAR_BYTES = 2L * 1024L * 1024L
    }
}
