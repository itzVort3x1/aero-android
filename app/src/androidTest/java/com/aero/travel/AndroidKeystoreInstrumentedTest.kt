package com.aero.travel

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aero.travel.data.auth.AndroidKeystoreSessionStore
import com.aero.travel.domain.auth.AeroUser
import com.aero.travel.domain.auth.AuthProvider
import com.aero.travel.domain.auth.AuthSession
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AndroidKeystoreInstrumentedTest {

    @Test
    fun androidKeystoreSessionStore_roundTripsAndClearsOnDevice() = runBlocking {
        val context: Context = ApplicationProvider.getApplicationContext()
        val store = AndroidKeystoreSessionStore(context)
        val session = AuthSession(
            user = AeroUser("usr-1", "Device Test", "device@aero.app"),
            provider = AuthProvider.GOOGLE,
            accessToken = "device.jwt.token",
            expiresAtEpochMs = 4_000_000_000_000L
        )

        store.saveSession(session)
        assertEquals(session, store.loadSession())

        store.clearSession()
        assertNull(store.loadSession())
    }
}
