package com.example.ui.auth

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.MutableContextWrapper
import android.util.Base64
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import java.security.SecureRandom
import kotlinx.coroutines.CancellationException

private const val TAG = "GoogleAccountAuth"

private val GOOGLE_WORKSPACE_SCOPES = listOf(
    Scope("https://www.googleapis.com/auth/calendar.readonly"),
    Scope("https://www.googleapis.com/auth/calendar.events"),
    Scope("https://www.googleapis.com/auth/gmail.modify"),
    Scope("https://www.googleapis.com/auth/gmail.send")
)

private tailrec fun Context?.findActivityForGoogleAuth(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivityForGoogleAuth()
    else -> null
}

private fun resolveWebClientId(context: Context): String? = try {
    val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    if (resId != 0) context.getString(resId).takeIf { it.isNotBlank() } else null
} catch (t: Throwable) {
    Log.w(TAG, "default_web_client_id konnte nicht geladen werden", t)
    null
}

private fun generateNonce(byteLength: Int = 24): String {
    val randomBytes = ByteArray(byteLength)
    SecureRandom().nextBytes(randomBytes)
    return Base64.encodeToString(randomBytes, Base64.NO_WRAP or Base64.URL_SAFE or Base64.NO_PADDING)
}

suspend fun signInWithGoogleAndAuthorizeWorkspace(
    context: Context,
    onAccountSignedIn: (email: String, displayName: String) -> Unit,
    onWorkspaceTokenAcquired: (String) -> Unit,
    onWorkspaceResolutionRequired: (PendingIntent) -> Unit,
    onCancelled: () -> Unit,
    onError: (String) -> Unit
) {
    val activity = context.findActivityForGoogleAuth() ?: run {
        onError("Google-Anmeldung erfordert einen aktiven Bildschirmkontext.")
        return
    }

    val webClientId = resolveWebClientId(activity)
    if (webClientId != null) {
        try {
            val credentialManager = CredentialManager.create(activity)
            val googleOption = GetSignInWithGoogleOption.Builder(webClientId)
                .setNonce(generateNonce())
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleOption)
                .build()

            val response = credentialManager.getCredential(
                context = MutableContextWrapper(activity),
                request = request
            )
            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleId = GoogleIdTokenCredential.createFrom(credential.data)
                val email = googleId.id.trim()
                val displayName = googleId.displayName?.trim().orEmpty()
                    .ifBlank { email.substringBefore('@') }
                onAccountSignedIn(email, displayName)
                requestGoogleWorkspaceAuthorization(
                    context = activity,
                    onTokenAcquired = onWorkspaceTokenAcquired,
                    onResolutionRequired = onWorkspaceResolutionRequired,
                    onError = onError
                )
                return
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: GetCredentialCancellationException) {
            onCancelled()
            return
        } catch (e: GoogleIdTokenParsingException) {
            Log.w(TAG, "Ungültiges Google-ID-Token", e)
        } catch (e: GetCredentialException) {
            Log.w(TAG, "CredentialManager fehlgeschlagen (${e.type}), wechsle auf OAuth-Direktautorisierung", e)
        } catch (t: Throwable) {
            Log.w(TAG, "Unerwarteter Fehler bei CredentialManager", t)
        }
    }

    // Fallback or direct OAuth flow when Credential Manager is unavailable or has no saved credential
    requestGoogleWorkspaceAuthorization(
        context = activity,
        onTokenAcquired = onWorkspaceTokenAcquired,
        onResolutionRequired = onWorkspaceResolutionRequired,
        onError = onError
    )
}

fun requestGoogleWorkspaceAuthorization(
    context: Context,
    onTokenAcquired: (String) -> Unit,
    onResolutionRequired: (PendingIntent) -> Unit,
    onError: (String) -> Unit
) {
    val activity = context.findActivityForGoogleAuth() ?: run {
        onError("Google-Autorisierung erfordert einen aktiven Bildschirmkontext.")
        return
    }

    try {
        val request = AuthorizationRequest.Builder()
            .setRequestedScopes(GOOGLE_WORKSPACE_SCOPES)
            .build()

        Identity.getAuthorizationClient(activity)
            .authorize(request)
            .addOnSuccessListener { result ->
                if (result.hasResolution()) {
                    val pendingIntent = result.pendingIntent
                    if (pendingIntent != null) {
                        onResolutionRequired(pendingIntent)
                    } else {
                        onError("Google-Berechtigung konnte nicht gestartet werden.")
                    }
                } else {
                    val token = result.accessToken
                    if (!token.isNullOrBlank()) {
                        onTokenAcquired(token)
                    } else {
                        onError("Kein Zugriffstoken für Calendar & Gmail erhalten.")
                    }
                }
            }
            .addOnFailureListener { e ->
                Log.w(TAG, "Workspace authorization failed", e)
                onError(e.localizedMessage ?: "Google-Konto konnte auf diesem Gerät nicht autorisiert werden.")
            }
    } catch (t: Throwable) {
        Log.w(TAG, "AuthorizationClient unavailable", t)
        onError(t.localizedMessage ?: "Google-Dienste auf diesem Gerät nicht verfügbar.")
    }
}

fun handleGoogleWorkspaceAuthorizationResult(
    context: Context,
    resultCode: Int,
    data: Intent?,
    onTokenAcquired: (String) -> Unit,
    onCancelled: () -> Unit,
    onError: (String) -> Unit
) {
    if (resultCode != Activity.RESULT_OK || data == null) {
        onCancelled()
        return
    }
    try {
        val result = Identity.getAuthorizationClient(context)
            .getAuthorizationResultFromIntent(data)
        val token = result.accessToken
        if (!token.isNullOrBlank()) {
            onTokenAcquired(token)
        } else {
            onError("Kein Zugriffstoken für Calendar & Gmail erhalten.")
        }
    } catch (e: ApiException) {
        if (e.statusCode == CommonStatusCodes.CANCELED) {
            onCancelled()
        } else {
            Log.w(TAG, "Authorization intent failed with code ${e.statusCode}", e)
            onError(e.localizedMessage ?: "Google-Autorisierung fehlgeschlagen.")
        }
    } catch (t: Throwable) {
        Log.w(TAG, "Unexpected error parsing authorization result", t)
        onError(t.localizedMessage ?: "Google-Autorisierung fehlgeschlagen.")
    }
}

fun trySilentWorkspaceAuthorization(
    context: Context,
    onTokenAcquired: (String) -> Unit
) {
    val activity = context.findActivityForGoogleAuth() ?: return
    try {
        val request = AuthorizationRequest.Builder()
            .setRequestedScopes(GOOGLE_WORKSPACE_SCOPES)
            .build()
        Identity.getAuthorizationClient(activity)
            .authorize(request)
            .addOnSuccessListener { result ->
                if (!result.hasResolution()) {
                    val token = result.accessToken
                    if (!token.isNullOrBlank()) {
                        onTokenAcquired(token)
                    }
                }
            }
            .addOnFailureListener { e ->
                Log.d(TAG, "Silent workspace auth skipped: ${e.message}")
            }
    } catch (t: Throwable) {
        Log.d(TAG, "Silent workspace auth unavailable", t)
    }
}

suspend fun clearGoogleCredentialState(context: Context) {
    try {
        CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
    } catch (e: CancellationException) {
        throw e
    } catch (t: Throwable) {
        Log.d(TAG, "Credential state clear skipped", t)
    }
}
