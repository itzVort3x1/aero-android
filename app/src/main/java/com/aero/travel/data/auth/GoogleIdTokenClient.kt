package com.aero.travel.data.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID

sealed interface GoogleCredentialResult {
    data class Success(
        val idToken: String,
        val profilePictureUrl: String? = null
    ) : GoogleCredentialResult
    data class Cancelled(val reason: String? = null) : GoogleCredentialResult
    data class Error(val message: String) : GoogleCredentialResult
}

/**
 * Port retrieving and clearing Google ID Tokens from the platform UI.
 */
interface GoogleIdTokenClient {
    suspend fun requestGoogleIdToken(activityContext: Context): GoogleCredentialResult
    suspend fun clearCredentialState() {}
}

/**
 * Maps Credential Manager exceptions to user-safe messages without misattributing
 * cancellations or transient network outages to OAuth SHA-1 registration.
 */
internal object CredentialErrorMapper {

    fun mapCancellation(errorMessage: String?): GoogleCredentialResult {
        if (isNetworkOrServiceUnavailable(errorMessage)) {
            return GoogleCredentialResult.Error(
                "Google Sign-In couldn't reach the network right now. Check your connection and try again."
            )
        }
        return GoogleCredentialResult.Cancelled(
            reason = "Google sign-in didn't complete. Please try again."
        )
    }

    fun mapNoCredential(errorMessage: String?): String {
        if (isNetworkOrServiceUnavailable(errorMessage)) {
            return "Google Sign-In is temporarily unavailable. Check your connection and try again."
        }
        return "No Google account available for sign-in on this device. Make sure a Google account is active and try again."
    }

    fun mapGenericException(errorMessage: String?): String {
        if (isNetworkOrServiceUnavailable(errorMessage)) {
            return "Google Sign-In is temporarily unavailable. Check your connection and try again."
        }
        return errorMessage?.takeIf { it.isNotBlank() } ?: "Google sign-in failed. Please try again."
    }

    private fun isNetworkOrServiceUnavailable(raw: String?): Boolean {
        val lower = raw?.lowercase(Locale.US) ?: return false
        return lower.contains("network") ||
            lower.contains("timeout") ||
            lower.contains("timed out") ||
            lower.contains("connection") ||
            lower.contains("unavailable") ||
            lower.contains("offline") ||
            lower.contains("status code: 7") ||
            lower.contains("status code: 16")
    }
}

/**
 * Uses Jetpack Credential Manager with [GetSignInWithGoogleOption] to obtain a Google ID token
 * targeted at the backend's Web Client ID (`GOOGLE_CLIENT_ID`).
 */
class CredentialManagerGoogleIdTokenClient(
    private val applicationContext: Context,
    private val webClientId: String
) : GoogleIdTokenClient {

    override suspend fun requestGoogleIdToken(activityContext: Context): GoogleCredentialResult {
        if (webClientId.isBlank()) {
            return GoogleCredentialResult.Error("Google Web Client ID is not configured.")
        }

        val hostActivity = activityContext.findActivity() ?: activityContext
        val option = GetSignInWithGoogleOption.Builder(webClientId)
            .setNonce(generateHashedNonce())
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()

        return try {
            val credentialManager = CredentialManager.create(hostActivity)
            val result = credentialManager.getCredential(
                request = request,
                context = hostActivity
            )
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val sanitizedAvatar = JwtExpiryDecoder.sanitizeHttpsAvatarUrl(
                    googleCredential.profilePictureUri?.toString()
                ) ?: JwtExpiryDecoder.decodePictureUrl(googleCredential.idToken)
                GoogleCredentialResult.Success(
                    idToken = googleCredential.idToken,
                    profilePictureUrl = sanitizedAvatar
                )
            } else {
                GoogleCredentialResult.Error("Unexpected credential type returned by Google.")
            }
        } catch (ex: GetCredentialCancellationException) {
            Log.w(TAG, "Google sign-in cancelled/aborted (check Logcat if unexpected): type=${ex.type} msg=${ex.errorMessage}")
            CredentialErrorMapper.mapCancellation(ex.errorMessage?.toString())
        } catch (ex: NoCredentialException) {
            Log.w(TAG, "No Google credential available (verify Google account & SHA-1 if 28444): ${ex.errorMessage}")
            GoogleCredentialResult.Error(
                CredentialErrorMapper.mapNoCredential(ex.errorMessage?.toString())
            )
        } catch (ex: GetCredentialProviderConfigurationException) {
            Log.w(TAG, "Credential Manager provider missing: ${ex.errorMessage}")
            GoogleCredentialResult.Error(
                "Google Play Services Credential Manager is not available on this device/emulator."
            )
        } catch (ex: GoogleIdTokenParsingException) {
            Log.w(TAG, "Failed to parse Google ID token: ${ex.message}")
            GoogleCredentialResult.Error(ex.message ?: "Failed to parse Google ID token.")
        } catch (ex: GetCredentialException) {
            Log.w(TAG, "Credential Manager error: ${ex::class.java.simpleName} type=${ex.type} msg=${ex.errorMessage}")
            GoogleCredentialResult.Error(
                CredentialErrorMapper.mapGenericException(ex.errorMessage?.toString())
            )
        }
    }

    override suspend fun clearCredentialState() {
        runCatching {
            CredentialManager.create(applicationContext)
                .clearCredentialState(ClearCredentialStateRequest())
        }
    }

    private fun generateHashedNonce(): String {
        val raw = UUID.randomUUID().toString()
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
        return digest.joinToString(separator = "") { byte -> "%02x".format(byte) }
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    companion object {
        private const val TAG = "AeroAuth"
    }
}
