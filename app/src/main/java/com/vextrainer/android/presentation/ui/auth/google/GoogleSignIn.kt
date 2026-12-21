package com.vextrainer.android.presentation.ui.auth.google

import android.content.Context
import android.util.Base64
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.vextrainer.android.BuildConfig
import java.security.SecureRandom

/** Outcome of asking Google for an ID token on this device. */
sealed class GoogleIdTokenResult {
    data class Success(val idToken: String, val nonce: String, val displayName: String?) : GoogleIdTokenResult()
    /** The user closed the account picker: show nothing. */
    object Cancelled : GoogleIdTokenResult()
    /** No Google account can be used on this device. */
    object NoAccount : GoogleIdTokenResult()
    data class Failed(val reason: String) : GoogleIdTokenResult()
}

/**
 * "Sign in with Google" through Credential Manager. Shows Google's account
 * picker (with "add account") and returns an ID token issued for our Web client
 * ID, which POST /Auth/external accepts. A fresh nonce is sent with every
 * request and checked by the API against the token.
 *
 * Google also verifies the app itself: the Cloud project must have an Android
 * OAuth client for com.vextrainer.android with the SHA-1 of the key that
 * signed this build, or the request fails with a developer-console error.
 */
object GoogleSignIn {
    private const val TAG = "GoogleSignIn"

    /** [activityContext] must be an Activity context: the picker is shown over it. */
    suspend fun requestIdToken(activityContext: Context): GoogleIdTokenResult {
        val nonce = newNonce()
        val option = GetSignInWithGoogleOption.Builder(BuildConfig.GOOGLE_WEB_CLIENT_ID)
            .setNonce(nonce)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()

        return try {
            val credential = CredentialManager.create(activityContext)
                .getCredential(activityContext, request)
                .credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val google = GoogleIdTokenCredential.createFrom(credential.data)
                GoogleIdTokenResult.Success(google.idToken, nonce, google.displayName)
            } else {
                GoogleIdTokenResult.Failed("Unexpected credential type: ${credential.type}")
            }
        } catch (_: GetCredentialCancellationException) {
            GoogleIdTokenResult.Cancelled
        } catch (_: NoCredentialException) {
            GoogleIdTokenResult.NoAccount
        } catch (e: GetCredentialException) {
            Log.w(TAG, "Sign in with Google failed: ${e.type} ${e.message}")
            GoogleIdTokenResult.Failed(e.message ?: e.type)
        } catch (e: GoogleIdTokenParsingException) {
            Log.w(TAG, "Google ID token could not be read", e)
            GoogleIdTokenResult.Failed(e.message ?: "Unreadable Google credential")
        }
    }

    private fun newNonce(): String {
        val bytes = ByteArray(24).also { SecureRandom().nextBytes(it) }
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
    }
}
