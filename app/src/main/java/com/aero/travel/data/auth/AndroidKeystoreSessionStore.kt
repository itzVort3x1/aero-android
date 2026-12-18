package com.aero.travel.data.auth

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.security.keystore.UserNotAuthenticatedException
import com.aero.travel.domain.auth.AeroUser
import com.aero.travel.domain.auth.AuthProvider
import com.aero.travel.domain.auth.AuthSession
import com.aero.travel.domain.auth.SessionStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

@Serializable
private data class PersistedSessionDto(
    val userId: String,
    val displayName: String,
    val email: String,
    val avatarUrl: String? = null,
    val providerName: String,
    val isGuestDemo: Boolean = false,
    val accessToken: String? = null,
    val expiresAtEpochMs: Long? = null
)

internal fun interface SecretKeyProvider {
    fun getOrCreateKey(): SecretKey
}

/**
 * Stores the active AERO session encrypted via hardware-backed AndroidKeyStore AES-256-GCM
 * with Additional Authenticated Data (AAD) binding and unlocked-device enforcement (API 28+).
 */
class AndroidKeystoreSessionStore internal constructor(
    context: Context,
    private val json: Json = Json { ignoreUnknownKeys = true },
    private val keyProvider: SecretKeyProvider
) : SessionStore {

    constructor(
        context: Context,
        json: Json = Json { ignoreUnknownKeys = true }
    ) : this(
        context = context,
        json = json,
        keyProvider = SecretKeyProvider { AndroidKeyStoreKeyFactory.getOrCreateSecretKey(KEY_ALIAS) }
    )

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override suspend fun loadSession(): AuthSession? = withContext(Dispatchers.IO) {
        val encoded = prefs.getString(KEY_ENCRYPTED_SESSION, null) ?: return@withContext null
        val decrypted = try {
            decrypt(encoded)
        } catch (_: UserNotAuthenticatedException) {
            // Preserve stored ciphertext if device is temporarily locked.
            return@withContext null
        } catch (_: Throwable) {
            prefs.edit().remove(KEY_ENCRYPTED_SESSION).apply()
            return@withContext null
        }

        val dto = runCatching {
            json.decodeFromString(PersistedSessionDto.serializer(), decrypted)
        }.getOrElse {
            prefs.edit().remove(KEY_ENCRYPTED_SESSION).apply()
            return@withContext null
        }

        val provider = runCatching { AuthProvider.valueOf(dto.providerName) }
            .getOrDefault(AuthProvider.GOOGLE)

        AuthSession(
            user = AeroUser(
                id = dto.userId,
                displayName = dto.displayName,
                email = dto.email,
                avatarUrl = dto.avatarUrl
            ),
            provider = provider,
            isGuestDemo = dto.isGuestDemo,
            accessToken = dto.accessToken,
            expiresAtEpochMs = dto.expiresAtEpochMs
        )
    }

    override suspend fun saveSession(session: AuthSession) = withContext(Dispatchers.IO) {
        val dto = PersistedSessionDto(
            userId = session.user.id,
            displayName = session.user.displayName,
            email = session.user.email,
            avatarUrl = session.user.avatarUrl,
            providerName = session.provider.name,
            isGuestDemo = session.isGuestDemo,
            accessToken = session.accessToken,
            expiresAtEpochMs = session.expiresAtEpochMs
        )
        val payload = json.encodeToString(PersistedSessionDto.serializer(), dto)
        val encrypted = encrypt(payload)
        prefs.edit()
            .remove(LEGACY_KEY_ENCRYPTED_SESSION)
            .putString(KEY_ENCRYPTED_SESSION, encrypted)
            .apply()
    }

    override suspend fun clearSession() = withContext(Dispatchers.IO) {
        prefs.edit()
            .remove(LEGACY_KEY_ENCRYPTED_SESSION)
            .remove(KEY_ENCRYPTED_SESSION)
            .apply()
    }

    private fun encrypt(plaintext: String): String {
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, keyProvider.getOrCreateKey())
        cipher.updateAAD(SESSION_AAD)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val encoder = Base64.getEncoder()
        return "${encoder.encodeToString(iv)}:${encoder.encodeToString(ciphertext)}"
    }

    private fun decrypt(encoded: String): String {
        val parts = encoded.split(':', limit = 2)
        require(parts.size == 2) { "Corrupt encrypted session payload" }
        val iv = Base64.getDecoder().decode(parts[0])
        val ciphertext = Base64.getDecoder().decode(parts[1])
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, keyProvider.getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(SESSION_AAD)
        return cipher.doFinal(ciphertext).toString(Charsets.UTF_8)
    }

    companion object {
        private const val KEY_ALIAS = "aero_session_aes_key_v2"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
        private const val PREFS_NAME = "aero_secure_session_prefs"
        private const val LEGACY_KEY_ENCRYPTED_SESSION = "encrypted_auth_session_v1"
        private const val KEY_ENCRYPTED_SESSION = "encrypted_auth_session_v2"
        private val SESSION_AAD = "$PREFS_NAME:$KEY_ENCRYPTED_SESSION".toByteArray(Charsets.UTF_8)
    }
}

private object AndroidKeyStoreKeyFactory {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"

    fun getOrCreateSecretKey(alias: String): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(alias, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val builder = KeyGenParameterSpec.Builder(
            alias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            builder.setUnlockedDeviceRequired(true)
        }

        generator.init(builder.build())
        return generator.generateKey()
    }
}
