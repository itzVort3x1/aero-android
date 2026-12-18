package com.aero.travel.data.auth

import android.content.Context
import android.security.keystore.UserNotAuthenticatedException
import androidx.test.core.app.ApplicationProvider
import com.aero.travel.domain.auth.AeroUser
import com.aero.travel.domain.auth.AuthProvider
import com.aero.travel.domain.auth.AuthSession
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import javax.crypto.KeyGenerator

@RunWith(RobolectricTestRunner::class)
class AndroidKeystoreSessionStoreTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun generateTestAesKey() = KeyGenerator.getInstance("AES").apply {
        init(256)
    }.generateKey()

    @Test
    fun saveAndLoadSession_encryptsPayloadWithoutPlaintextLeakage() = runTest {
        val aesKey = generateTestAesKey()
        val store = AndroidKeystoreSessionStore(
            context = context,
            keyProvider = SecretKeyProvider { aesKey }
        )
        val session = AuthSession(
            user = AeroUser("user-123", "Sarah Chen", "sarah.chen@aero.app"),
            provider = AuthProvider.GOOGLE,
            accessToken = "super.secret.jwt.token",
            expiresAtEpochMs = 4_000_000_000_000L
        )

        store.saveSession(session)

        val prefs = context.getSharedPreferences("aero_secure_session_prefs", Context.MODE_PRIVATE)
        val rawStored = prefs.getString("encrypted_auth_session_v2", null)
        assertNotNull(rawStored)
        assertTrue(rawStored!!.contains(":"))
        assertFalse(rawStored.contains("super.secret.jwt.token"))
        assertFalse(rawStored.contains("sarah.chen@aero.app"))

        val loaded = store.loadSession()
        assertEquals(session, loaded)
    }

    @Test
    fun loadSession_wipesTamperedCiphertext() = runTest {
        val aesKey = generateTestAesKey()
        val store = AndroidKeystoreSessionStore(
            context = context,
            keyProvider = SecretKeyProvider { aesKey }
        )
        store.saveSession(
            AuthSession(
                user = AeroUser("u1", "Sarah", "sarah@aero.app"),
                provider = AuthProvider.GOOGLE,
                accessToken = "jwt.token"
            )
        )

        val prefs = context.getSharedPreferences("aero_secure_session_prefs", Context.MODE_PRIVATE)
        prefs.edit().putString("encrypted_auth_session_v2", "AAAA:BBBB").commit()

        assertNull(store.loadSession())
        assertNull(prefs.getString("encrypted_auth_session_v2", null))
    }

    @Test
    fun loadSession_preservesCiphertextWhenDeviceLocked() = runTest {
        val aesKey = generateTestAesKey()
        var simulateLocked = false
        val store = AndroidKeystoreSessionStore(
            context = context,
            keyProvider = SecretKeyProvider {
                if (simulateLocked) throw UserNotAuthenticatedException()
                aesKey
            }
        )
        val session = AuthSession(
            user = AeroUser("u1", "Sarah", "sarah@aero.app"),
            provider = AuthProvider.GOOGLE,
            accessToken = "jwt.token"
        )
        store.saveSession(session)

        simulateLocked = true
        assertNull(store.loadSession())

        // Once unlocked again, the preserved encrypted session loads normally
        simulateLocked = false
        assertEquals(session, store.loadSession())
    }
}
