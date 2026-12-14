package com.example.data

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
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL

sealed interface GoogleCredentialOutcome {
    data class Success(val idToken: String) : GoogleCredentialOutcome
    data object Cancelled : GoogleCredentialOutcome
    data class Error(val message: String) : GoogleCredentialOutcome
}

object GoogleAuthCredentialHelper {

    private const val TAG = "Auth"

    suspend fun requestInteractiveGoogleIdToken(context: Context): GoogleCredentialOutcome {
        val clientId = runCatching { context.getString(R.string.default_web_client_id) }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: return GoogleCredentialOutcome.Error(
                "Google Sign-In configuration missing: default_web_client_id not found."
            )

        val activityContext = context.findActivity() ?: context
        val credentialManager = CredentialManager.create(activityContext)

        // Single credential option per GetCredentialRequest keeps Android 16 (API 36) bottom sheet responsive.
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        return try {
            val result = credentialManager.getCredential(
                context = activityContext,
                request = request
            )
            val credential = result.credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                GoogleCredentialOutcome.Success(googleIdTokenCredential.idToken)
            } else {
                GoogleCredentialOutcome.Error("Unexpected credential type returned by Google Sign-In.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google Sign-In cancelled or dismissed: ${e.message}", e)
            GoogleCredentialOutcome.Cancelled
        } catch (e: NoCredentialException) {
            Log.w(TAG, "No Google credentials available: ${e.message}", e)
            GoogleCredentialOutcome.Error(
                "No Google account is signed in on this device. Add a Google account in device Settings and try again."
            )
        } catch (e: GetCredentialProviderConfigurationException) {
            Log.e(TAG, "Google Sign-In provider configuration error", e)
            GoogleCredentialOutcome.Error(
                "Google Sign-In is not configured on this device or build. Verify Google Play services and SHA-1 registration."
            )
        } catch (e: GetCredentialUnsupportedException) {
            Log.e(TAG, "Credential Manager unsupported on this device", e)
            GoogleCredentialOutcome.Error("Google Sign-In is not supported on this device.")
        } catch (e: GetCredentialException) {
            Log.e(TAG, "Google Sign-In credential error", e)
            GoogleCredentialOutcome.Error(
                e.localizedMessage ?: "Google Sign-In failed. Check your connection and try again."
            )
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected Google Sign-In error", e)
            GoogleCredentialOutcome.Error(
                e.localizedMessage ?: "Google Sign-In failed. Please try again."
            )
        }
    }

    suspend fun clearCredentialState(context: Context) {
        runCatching {
            CredentialManager.create(context.applicationContext)
                .clearCredentialState(ClearCredentialStateRequest())
        }.onFailure { error ->
            Log.w(TAG, "Failed to clear Credential Manager state: ${error.message}")
        }
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
