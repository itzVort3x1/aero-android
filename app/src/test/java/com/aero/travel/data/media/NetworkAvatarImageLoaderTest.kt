package com.aero.travel.data.media

import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import com.aero.travel.data.auth.JwtExpiryDecoder
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest

@RunWith(RobolectricTestRunner::class)
class NetworkAvatarImageLoaderTest {

    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun sanitizeHttpsAvatarUrl_enforcesStrictHttps() {
        assertEquals(
            "https://lh3.googleusercontent.com/a/photo=s96-c",
            JwtExpiryDecoder.sanitizeHttpsAvatarUrl("  https://lh3.googleusercontent.com/a/photo=s96-c  ")
        )
        assertNull(JwtExpiryDecoder.sanitizeHttpsAvatarUrl("http://lh3.googleusercontent.com/a/photo"))
        assertNull(JwtExpiryDecoder.sanitizeHttpsAvatarUrl("file:///etc/passwd"))
        assertNull(JwtExpiryDecoder.sanitizeHttpsAvatarUrl("   "))
        assertNull(JwtExpiryDecoder.sanitizeHttpsAvatarUrl(null))
    }

    @Test
    fun loadAvatar_rejectsHttpWithoutNetworkCallAndServesOfflineDiskCache() = runTest {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val loader = NetworkAvatarImageLoader(context = context, okHttpClient = OkHttpClient())
        loader.clearCache()

        // 1) Insecure URL never leaves the device
        server.enqueue(MockResponse().setResponseCode(200))
        val insecureUrl = server.url("/avatar.png").toString()
        assertTrue(insecureUrl.startsWith("http://"))
        assertNull(loader.loadAvatar(insecureUrl))
        assertEquals(0, server.requestCount)

        // 2) Pre-populated offline cache file loads cleanly in Airplane Mode
        val httpsUrl = "https://lh3.googleusercontent.com/a/cached-user=s96-c"
        val pngBytes = ByteArrayOutputStream().use { out ->
            val bmp = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            bmp.recycle()
            out.toByteArray()
        }
        val digest = MessageDigest.getInstance("SHA-256").digest(httpsUrl.toByteArray())
            .joinToString("") { "%02x".format(it) }
        val cacheDir = File(context.cacheDir, "aero_avatars").apply { mkdirs() }
        File(cacheDir, "$digest.img").writeBytes(pngBytes)

        val cachedBitmap = loader.loadAvatar(httpsUrl)
        assertNotNull(cachedBitmap)
        assertEquals(16, cachedBitmap!!.width)

        loader.clearCache()
        assertEquals(false, cacheDir.exists())
    }
}
