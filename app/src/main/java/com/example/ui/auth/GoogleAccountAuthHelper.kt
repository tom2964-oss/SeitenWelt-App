package com.example.ui.auth

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.util.Log
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.auth.api.signin.GoogleSignInStatusCodes
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

private const val TAG = "GoogleAccountAuth"
private const val OWN_WEB_CLIENT_ID =
    "780777758032-mc8urlkmrukbuoq943gb6mm9ceabp14o.apps.googleusercontent.com"

private val CALENDAR_READONLY_SCOPE = Scope("https://www.googleapis.com/auth/calendar.readonly")
private val CALENDAR_EVENTS_SCOPE = Scope("https://www.googleapis.com/auth/calendar.events")
private val GMAIL_MODIFY_SCOPE = Scope("https://www.googleapis.com/auth/gmail.modify")
private val GMAIL_SEND_SCOPE = Scope("https://www.googleapis.com/auth/gmail.send")

private val GOOGLE_WORKSPACE_SCOPES = listOf(
    CALENDAR_READONLY_SCOPE,
    CALENDAR_EVENTS_SCOPE,
    GMAIL_MODIFY_SCOPE,
    GMAIL_SEND_SCOPE
)

private tailrec fun Context?.findActivityForGoogleAuth(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivityForGoogleAuth()
    else -> null
}

private fun formatApiExceptionDetail(e: ApiException): String =
    "Code ${e.statusCode}: ${e.message ?: e.localizedMessage ?: "ApiException"}"

@Suppress("DEPRECATION")
private fun buildGoogleSignInClient(context: Context): GoogleSignInClient {
    val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
        .requestEmail()
        .requestIdToken(OWN_WEB_CLIENT_ID)
        .requestScopes(
            CALENDAR_READONLY_SCOPE,
            CALENDAR_EVENTS_SCOPE,
            GMAIL_MODIFY_SCOPE,
            GMAIL_SEND_SCOPE
        )
        .build()
    val hostContext = context.findActivityForGoogleAuth() ?: context.applicationContext
    return GoogleSignIn.getClient(hostContext, gso)
}

@Suppress("DEPRECATION")
fun createGoogleSignInIntent(context: Context): Intent =
    buildGoogleSignInClient(context).signInIntent

@Suppress("DEPRECATION")
fun handleGoogleSignInIntentResult(
    context: Context,
    resultCode: Int,
    data: Intent?,
    onAccountSignedIn: (email: String, displayName: String) -> Unit,
    onWorkspaceTokenAcquired: (String) -> Unit,
    onWorkspaceResolutionRequired: (PendingIntent) -> Unit,
    onCancelled: (String?) -> Unit,
    onError: (String) -> Unit
) {
    if (data == null) {
        onCancelled("resultCode=$resultCode, data=null")
        return
    }
    try {
        val account = GoogleSignIn.getSignedInAccountFromIntent(data)
            .getResult(ApiException::class.java)
        if (resultCode != Activity.RESULT_OK) {
            onCancelled("resultCode=$resultCode")
            return
        }
        val email = account.email?.trim().orEmpty()
        if (email.isBlank()) {
            onError("Kein Google-Konto in der Antwort gefunden.")
            return
        }
        val displayName = account.displayName?.trim().orEmpty()
            .ifBlank { email.substringBefore('@') }
        onAccountSignedIn(email, displayName)
        requestGoogleWorkspaceAuthorization(
            context = context,
            onTokenAcquired = onWorkspaceTokenAcquired,
            onResolutionRequired = onWorkspaceResolutionRequired,
            onError = onError
        )
    } catch (e: ApiException) {
        val detail = formatApiExceptionDetail(e)
        if (e.statusCode == GoogleSignInStatusCodes.SIGN_IN_CANCELLED ||
            e.statusCode == CommonStatusCodes.CANCELED
        ) {
            onCancelled(detail)
        } else {
            Log.w(TAG, "GoogleSignIn failed with code ${e.statusCode}", e)
            onError("Google-Anmeldung fehlgeschlagen ($detail)")
        }
    } catch (t: Throwable) {
        Log.w(TAG, "Unexpected error in GoogleSignIn result", t)
        val detail = "${t::class.java.simpleName}: ${t.message ?: t.localizedMessage ?: "unbekannt"}"
        onError("Google-Anmeldung fehlgeschlagen ($detail)")
    }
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
                        onError("Google-Berechtigung konnte nicht gestartet werden (PendingIntent=null)")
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
                val detail = if (e is ApiException) {
                    formatApiExceptionDetail(e)
                } else {
                    "${e::class.java.simpleName}: ${e.message ?: e.localizedMessage ?: "unbekannt"}"
                }
                onError("Google-Anmeldung fehlgeschlagen ($detail)")
            }
    } catch (t: Throwable) {
        Log.w(TAG, "AuthorizationClient unavailable", t)
        val detail = "${t::class.java.simpleName}: ${t.message ?: t.localizedMessage ?: "unbekannt"}"
        onError("Google-Dienste nicht verfügbar ($detail)")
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

@Suppress("DEPRECATION")
suspend fun clearGoogleCredentialState(context: Context) {
    try {
        val client = buildGoogleSignInClient(context)
        suspendCancellableCoroutine<Unit> { cont ->

            client.signOut().addOnCompleteListener {
                if (cont.isActive) cont.resume(Unit)
            }
        }
    } catch (t: Throwable) {
        Log.d(TAG, "GoogleSignIn signOut skipped", t)
    }
}
