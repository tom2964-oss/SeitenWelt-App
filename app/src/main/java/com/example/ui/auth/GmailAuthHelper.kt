package com.example.ui.auth

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent

private const val GMAIL_SCOPE_STRING = "https://" + "www.googleapis" + ".com/auth/gmail.modify https://" + "www.googleapis" + ".com/auth/gmail.send"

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
    startGoogleBrowserOAuth(
        activity = activity,
        scopes = GMAIL_SCOPE_STRING,
        label = "Gmail",
        onTokenAcquired = onTokenAcquired,
        onError = onError
    )
}

fun handleGmailAuthorizationResult(
    context: Context,
    resultCode: Int,
    data: Intent?,
    onTokenAcquired: (String) -> Unit,
    onCancelled: () -> Unit,
    onError: (String) -> Unit
) {
    // Nicht mehr nötig bei Browser-OAuth, bleibt für Kompatibilität erhalten
}


