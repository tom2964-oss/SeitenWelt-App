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
private const val OWN_WEB_CLIENT_ID =
    "780777758032-mc8urlkmrukbuoq943gb6mm9ceabp14o.apps.googleusercontent.com"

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

private fun generateNonce(byteLength: Int = 24): String {
    val randomBytes = ByteArray(byteLength)
    SecureRandom().nextBytes(randomBytes)
    return Base64.encodeToString(randomBytes, Base64.NO_WRAP or Base64.URL_SAFE or Base64.NO_PADDING)
}

private fun formatApiExceptionDetail(e: ApiException): String =
    "Code ${e.statusCode}: ${e.message ?: e.localizedMessage ?: "ApiException"}"

suspend fun signInWithGoogleAndAuthorizeWorkspace(
    context: Context,
    onAccountSignedIn: (email: String, displayName: String) -> Unit,
    onWorkspaceTokenAcquired: (String) -> Unit,
    onWorkspaceResolutionRequired: (PendingIntent) -> Unit,
    onCancelled: (String?) -> Unit,
    onError: (String) -> Unit
) {
    val activity = context.findActivityForGoogleAuth() ?: run {
        onError("Google-Anmeldung erfordert einen aktiven Bildschirmkontext.")
        return
    }

    var credentialErrorDetail: String? = null
    try {
        val credentialManager = CredentialManager.create(activity)
        val googleOption = GetSignInWithGoogleOption.Builder(OWN_WEB_CLIENT_ID)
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
    } catch (e: GetCredentialCancellationException) {
        val detail = "CredentialManager(${e.type}): ${e.errorMessage ?: e.message ?: "abgebrochen"}"
        onCancelled(detail)
        return
    } catch (e: GoogleIdTokenParsingException) {
        credentialErrorDetail = "Token-Parsing: ${e.message ?: e.localizedMessage ?: "ungültig"}"
        Log.w(TAG, "Ungültiges Google-ID-Token", e)
    } catch (e: GetCredentialException) {
        credentialErrorDetail = "CredentialManager(${e.type}): ${e.errorMessage ?: e.message ?: "fehlgeschlagen"}"
        Log.w(TAG, "CredentialManager fehlgeschlagen (${e.type}), wechsle auf OAuth-Direktautorisierung", e)
    } catch (t: Throwable) {
        credentialErrorDetail = "${t::class.java.simpleName}: ${t.message ?: t.localizedMessage ?: "unbekannt"}"
        Log.w(TAG, "Unerwarteter Fehler bei CredentialManager", t)
    }

    // Fallback or direct OAuth flow when Credential Manager is unavailable or has no saved credential
    requestGoogleWorkspaceAuthorization(
        context = activity,
        fallbackContextDetail = credentialErrorDetail,
        onTokenAcquired = onWorkspaceTokenAcquired,
        onResolutionRequired = onWorkspaceResolutionRequired,
        onError = onError
    )
}

fun requestGoogleWorkspaceAuthorization(
    context: Context,
    fallbackContextDetail: String? = null,
    onTokenAcquired: (String) -> Unit,
    onResolutionRequired: (PendingIntent) -> Unit,
    onError: (String) -> Unit
) {
    val activity = context.findActivityForGoogleAuth() ?: run {
        onError("Google-Autorisierung erfordert einen aktiven Bildschirmkontext.")
        return
    }

    val contextSuffix = fallbackContextDetail?.let { " | Vorher: $it" }.orEmpty()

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
                        onError("Google-Berechtigung konnte nicht gestartet werden (PendingIntent=null)$contextSuffix")
                    }
                } else {
                    val token = result.accessToken
                    if (!token.isNullOrBlank()) {
                        onTokenAcquired(token)
                    } else {
                        onError("Kein Zugriffstoken für Calendar & Gmail erhalten.$contextSuffix")
                    }
                }
            }
            .addOnFailureListener { e ->
                Log.w(TAG, "Workspace authorization failed", e)
                val detail = if (e is ApiException) {
                    formatApiExceptionDetail(e)
                } else {
                    "${e::class.java.simpleName}: ${e.message ?: e.localizedMessage ?: "unbekannt"}"
                }
                onError("Google-Anmeldung fehlgeschlagen ($detail$contextSuffix)")
            }
    } catch (t: Throwable) {
        Log.w(TAG, "AuthorizationClient unavailable", t)
        val detail = "${t::class.java.simpleName}: ${t.message ?: t.localizedMessage ?: "unbekannt"}"
        onError("Google-Dienste nicht verfügbar ($detail$contextSuffix)")
    }
}

fun handleGoogleWorkspaceAuthorizationResult(
    context: Context,
    resultCode: Int,
    data: Intent?,
    onTokenAcquired: (String) -> Unit,
    onCancelled: (String?) -> Unit,
    onError: (String) -> Unit
) {
    if (data == null) {
        onCancelled("resultCode=$resultCode, data=null")
        return
    }
    try {
        val result = Identity.getAuthorizationClient(context)
            .getAuthorizationResultFromIntent(data)
        if (resultCode != Activity.RESULT_OK) {
            onCancelled("resultCode=$resultCode")
            return
        }
        val token = result.accessToken
        if (!token.isNullOrBlank()) {
            onTokenAcquired(token)
        } else {
            onError("Kein Zugriffstoken für Calendar & Gmail erhalten (resultCode=$resultCode).")
        }
    } catch (e: ApiException) {
        val detail = formatApiExceptionDetail(e)
        if (e.statusCode == CommonStatusCodes.CANCELED) {
            onCancelled(detail)
        } else {
            Log.w(TAG, "Authorization intent failed with code ${e.statusCode}", e)
            onError("Google-Anmeldung fehlgeschlagen ($detail)")
        }
    } catch (t: Throwable) {
        Log.w(TAG, "Unexpected error parsing authorization result", t)
        val detail = "${t::class.java.simpleName}: ${t.message ?: t.localizedMessage ?: "unbekannt"}"
        onError("Google-Autorisierung fehlgeschlagen ($detail)")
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
