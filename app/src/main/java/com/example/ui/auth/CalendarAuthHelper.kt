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

private val CALENDAR_SCOPES = listOf(
    Scope("https://www.googleapis.com/auth/calendar.readonly"),
    Scope("https://www.googleapis.com/auth/calendar.events")
)

private tailrec fun Context?.findActivityForAuth(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivityForAuth()
    else -> null
}

fun requestCalendarAuthorization(
    context: Context,
    onTokenAcquired: (String) -> Unit,
    onResolutionRequired: (PendingIntent) -> Unit,
    onError: (String) -> Unit
) {
    val activity = context.findActivityForAuth() ?: run {
        onError("Kalender-Autorisierung erfordert einen aktiven Bildschirmkontext.")
        return
    }

    val request = AuthorizationRequest.Builder()
        .setRequestedScopes(CALENDAR_SCOPES)
        .build()

    Identity.getAuthorizationClient(activity)
        .authorize(request)
        .addOnSuccessListener { result ->
            if (result.hasResolution()) {
                val pendingIntent = result.pendingIntent
                if (pendingIntent != null) {
                    onResolutionRequired(pendingIntent)
                } else {
                    onError("Kalender-Berechtigung konnte nicht gestartet werden.")
                }
            } else {
                val token = result.accessToken
                if (!token.isNullOrBlank()) {
                    onTokenAcquired(token)
                } else {
                    onError("Kein Zugriffstoken für Google Calendar erhalten.")
                }
            }
        }
        .addOnFailureListener { e ->
            Log.w("CalendarAuth", "Authorization request failed", e)
            val detail = if (e is ApiException) {
                "Code ${e.statusCode}: ${e.message ?: e.localizedMessage ?: "ApiException"}"
            } else {
                e.message ?: e.localizedMessage ?: "Verbindung mit Google Calendar fehlgeschlagen."
            }
            onError("Kalender-Autorisierung fehlgeschlagen ($detail)")
        }
}

fun handleCalendarAuthorizationResult(
    context: Context,
    resultCode: Int,
    data: Intent?,
    onTokenAcquired: (String) -> Unit,
    onCancelled: () -> Unit,
    onError: (String) -> Unit
) {
    if (data == null) {
        onCancelled()
        return
    }
    try {
        val result = Identity.getAuthorizationClient(context)
            .getAuthorizationResultFromIntent(data)
        if (resultCode != Activity.RESULT_OK) {
            onCancelled()
            return
        }
        val token = result.accessToken
        if (!token.isNullOrBlank()) {
            onTokenAcquired(token)
        } else {
            onError("Kein Zugriffstoken für Google Calendar erhalten.")
        }
    } catch (e: ApiException) {
        if (e.statusCode == CommonStatusCodes.CANCELED) {
            onCancelled()
        } else {
            Log.w("CalendarAuth", "Authorization intent failed with code ${e.statusCode}", e)
            onError("Kalender-Autorisierung fehlgeschlagen (Code ${e.statusCode}: ${e.message ?: e.localizedMessage ?: "ApiException"})")
        }
    } catch (e: Exception) {
        Log.w("CalendarAuth", "Unexpected error parsing authorization result", e)
        onError("Kalender-Autorisierung fehlgeschlagen (${e.message ?: e.localizedMessage ?: "unbekannt"})")
    }
}
