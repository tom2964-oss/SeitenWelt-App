package com.example.ui.auth

import android.app.Activity
import android.app.Application
import android.app.PendingIntent
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.util.Log
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.ServerSocket
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

private const val DESKTOP_CLIENT_ID = "780777758032-otheuucdrj22f3e3quj84a5p6s5m1chd.apps.googleusercontent" + ".com"
private const val DESKTOP_CLIENT_SECRET = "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"
private const val CALENDAR_SCOPE_STRING = "https://" + "www.googleapis" + ".com/auth/calendar.readonly https://" + "www.googleapis" + ".com/auth/calendar.events"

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
    startGoogleBrowserOAuth(
        activity = activity,
        scopes = CALENDAR_SCOPE_STRING,
        label = "Google Calendar",
        onTokenAcquired = onTokenAcquired,
        onError = onError
    )
}

fun handleCalendarAuthorizationResult(
    context: Context,
    resultCode: Int,
    data: Intent?,
    onTokenAcquired: (String) -> Unit,
    onCancelled: () -> Unit,
    onError: (String) -> Unit
) {
}

internal fun startGoogleBrowserOAuth(
    activity: Activity,
    scopes: String,
    label: String,
    onTokenAcquired: (String) -> Unit,
    onError: (String) -> Unit
) {
    val mainHandler = Handler(Looper.getMainLooper())
    val app = activity.application
    val resumedLatch = CountDownLatch(1)

    val lifecycleCallbacks = object : Application.ActivityLifecycleCallbacks {
        override fun onActivityResumed(resumedActivity: Activity) {
            if (resumedActivity == activity) {
                resumedLatch.countDown()
            }
        }
        override fun onActivityCreated(a: Activity, b: Bundle?) {}
        override fun onActivityStarted(a: Activity) {}
        override fun onActivityPaused(a: Activity) {}
        override fun onActivityStopped(a: Activity) {}
        override fun onActivitySaveInstanceState(a: Activity, b: Bundle) {}
        override fun onActivityDestroyed(a: Activity) {}
    }

    thread {
        var serverSocket: ServerSocket? = null
        try {
            serverSocket = ServerSocket(0)
            serverSocket.soTimeout = 300_000
            val port = serverSocket.localPort
            val redirectUri = "http://" + "127.0.0.1:$port"

            val randomBytes = ByteArray(32)
            SecureRandom().nextBytes(randomBytes)
            val codeVerifier = Base64.encodeToString(randomBytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
            val digest = MessageDigest.getInstance("SHA-256").digest(codeVerifier.toByteArray(StandardCharsets.US_ASCII))
            val codeChallenge = Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)

            val authUrl = "https://" + "accounts.google" + ".com/o/oauth2/v2/auth" +
                "?client_id=${URLEncoder.encode(DESKTOP_CLIENT_ID, "UTF-8")}" +
                "&redirect_uri=${URLEncoder.encode(redirectUri, "UTF-8")}" +
                "&response_type=code" +
                "&scope=${URLEncoder.encode(scopes, "UTF-8")}" +
                "&code_challenge=$codeChallenge" +
                "&code_challenge_method=S256" +
                "&access_type=offline" +
                "&prompt=select_account"

            app.registerActivityLifecycleCallbacks(lifecycleCallbacks)

            mainHandler.post {
                try {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(authUrl))
                    activity.startActivity(intent)
                } catch (e: Exception) {
                    app.unregisterActivityLifecycleCallbacks(lifecycleCallbacks)
                    onError("Browser konnte nicht geöffnet werden: ${e.message}")
                }
            }

            val client = serverSocket.accept()
            val reader = BufferedReader(InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8))
            val requestLine = reader.readLine() ?: ""
            while (true) {
                val line = reader.readLine()
                if (line.isNullOrEmpty()) break
            }

            val query = requestLine.substringAfter("GET ", "").substringBefore(" HTTP/").substringAfter("?", "")
            val params = query.split("&").mapNotNull {
                val parts = it.split("=", limit = 2)
                if (parts.size == 2) parts[0] to URLDecoder.decode(parts[1], "UTF-8") else null
            }.toMap()

            val htmlResponse = "<html><body style='font-family:sans-serif;text-align:center;padding-top:60px;'>" +
                "<h2>Anmeldung erfolgreich!</h2><p>Bitte wechsle jetzt zur&uuml;ck zur <b>SeitenWelt-App</b>.</p></body></html>"
            val httpReply = "HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=UTF-8\r\nConnection: close\r\n\r\n$htmlResponse"
            client.getOutputStream().write(httpReply.toByteArray(StandardCharsets.UTF_8))
            client.getOutputStream().flush()
            client.close()

            val errorParam = params["error"]
            val authCode = params["code"]
            if (errorParam != null || authCode.isNullOrBlank()) {
                mainHandler.post { onError("$label-Anmeldung abgebrochen ($errorParam)") }
                return@thread
            }

            // Warten bis die App wieder im Vordergrund ist (Samsung gibt Netzwerk erst im Vordergrund frei!)
            resumedLatch.await(120, TimeUnit.SECONDS)
            Thread.sleep(300)

            val tokenUrl = "https://" + "oauth2.googleapis" + ".com/token"
            val tokenConn = (URL(tokenUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 20_000
                readTimeout = 20_000
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            }
            val postBody = "code=${URLEncoder.encode(authCode, "UTF-8")}" +
                "&client_id=${URLEncoder.encode(DESKTOP_CLIENT_ID, "UTF-8")}" +
                "&client_secret=${URLEncoder.encode(DESKTOP_CLIENT_SECRET, "UTF-8")}" +
                "&redirect_uri=${URLEncoder.encode(redirectUri, "UTF-8")}" +
                "&code_verifier=$codeVerifier" +
                "&grant_type=authorization_code"

            OutputStreamWriter(tokenConn.outputStream, StandardCharsets.UTF_8).use { it.write(postBody) }

            val responseCode = tokenConn.responseCode
            val stream = if (responseCode in 200..299) tokenConn.inputStream else tokenConn.errorStream
            val responseText = stream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }

            if (responseCode in 200..299) {
                val accessToken = JSONObject(responseText).optString("access_token", "")
                if (accessToken.isNotBlank()) {
                    mainHandler.post { onTokenAcquired(accessToken) }
                } else {
                    mainHandler.post { onError("Kein Zugriffstoken für $label erhalten.") }
                }
            } else {
                Log.e("BrowserOAuth", "Token error $responseCode: $responseText")
                mainHandler.post { onError("$label-Tokenfehler ($responseCode)") }
            }
        } catch (e: Exception) {
            Log.e("BrowserOAuth", "OAuth failed", e)
            mainHandler.post { onError("$label-Autorisierung fehlgeschlagen: ${e.message ?: "Unbekannter Fehler"}") }
        } finally {
            try { app.unregisterActivityLifecycleCallbacks(lifecycleCallbacks) } catch (_: Exception) {}
            try { serverSocket?.close() } catch (_: Exception) {}
        }
    }
}


