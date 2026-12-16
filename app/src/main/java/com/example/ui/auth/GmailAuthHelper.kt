package com.example.ui.auth

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.util.Log
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope

private val GMAIL_SCOPES = listOf(
    Scope("https://www.googleapis.com/auth/gmail.modify"),
    Scope("https://www.googleapis.com/auth/gmail.send")
)

private tailrec fun Context?.findActivityForGmailAuth(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivityForGmailAuth()
    else -> null
}

fun requestGmailAuthorization(
    context: Context,
    onTokenAcquired: (String) -> Unit,
    onResolutionRequired: (PendingIntent) -> Unit,
    onError: (String) -> Unit
) {
    val activity = context.findActivityForGmailAuth() ?: run {
        onError("Gmail-Autorisierung erfordert einen aktiven Bildschirmkontext.")
        return
    }

    val request = AuthorizationRequest.Builder()
        .setRequestedScopes(GMAIL_SCOPES)
        .build()

    Identity.getAuthorizationClient(activity)
        .authorize(request)
        .addOnSuccessListener { result ->
            if (result.hasResolution()) {
                val pendingIntent = result.pendingIntent
                if (pendingIntent != null) {
                    onResolutionRequired(pendingIntent)
                } else {
                    onError("Gmail-Berechtigung konnte nicht gestartet werden.")
                }
            } else {
                val token = result.accessToken
                if (!token.isNullOrBlank()) {
                    onTokenAcquired(token)
                } else {
                    onError("Kein Zugriffstoken für Gmail erhalten.")
                }
            }
        }
        .addOnFailureListener { e ->
            Log.w("GmailAuth", "Authorization request failed", e)
            onError(e.localizedMessage ?: "Verbindung mit Gmail fehlgeschlagen.")
        }
}

fun handleGmailAuthorizationResult(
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
            onError("Kein Zugriffstoken für Gmail erhalten.")
        }
    } catch (e: ApiException) {
        if (e.statusCode == CommonStatusCodes.CANCELED) {
            onCancelled()
        } else {
            Log.w("GmailAuth", "Authorization intent failed with code ${e.statusCode}", e)
            onError(e.localizedMessage ?: "Gmail-Autorisierung fehlgeschlagen.")
        }
    } catch (e: Exception) {
        Log.w("GmailAuth", "Unexpected error parsing authorization result", e)
        onError(e.localizedMessage ?: "Gmail-Autorisierung fehlgeschlagen.")
    }
}
