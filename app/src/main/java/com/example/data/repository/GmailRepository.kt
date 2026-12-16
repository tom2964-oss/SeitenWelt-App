package com.example.data.repository

import android.util.Base64
import android.util.Log
import android.util.Patterns
import androidx.core.text.HtmlCompat
import com.example.data.model.GmailMessageDto
import com.example.data.model.GmailPayloadDto
import com.example.data.model.MailMessage
import com.example.data.model.ModifyGmailMessageRequest
import com.example.data.model.SendGmailMessageRequest
import com.example.data.remote.GmailApiService
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class GmailUnauthorizedException(message: String) : Exception(message)

class GmailRepository(
    private val apiService: GmailApiService = createDefaultApiService()
) {

    suspend fun fetchMessages(
        accessToken: String,
        query: String
    ): Result<List<MailMessage>> = withContext(Dispatchers.IO) {
        if (accessToken.isBlank()) {
            return@withContext Result.failure(GmailUnauthorizedException("Kein gültiges Gmail-Token vorhanden."))
        }
        val cleanQuery = query.trim().take(200)
        try {
            val bearer = "Bearer $accessToken"
            val listResponse = apiService.listMessages(
                bearerToken = bearer,
                query = cleanQuery.ifBlank { null },
                labelId = if (cleanQuery.isBlank()) "INBOX" else null,
                maxResults = 20
            )
            val refs = listResponse.messages.orEmpty()
            if (refs.isEmpty()) {
                return@withContext Result.success(emptyList())
            }

            val messages = coroutineScope {
                refs.map { ref ->
                    async {
                        if (!SAFE_ID_REGEX.matches(ref.id)) return@async null
                        try {
                            apiService.getMessage(bearerToken = bearer, messageId = ref.id)
                                .toDomainModel()
                        } catch (e: HttpException) {
                            if (e.code() == 401 || e.code() == 403) throw e
                            Log.w(TAG, "Skipping message fetch error (${e.code()})")
                            null
                        }
                    }
                }.awaitAll()
            }.filterNotNull().sortedByDescending { it.dateMillis }

            Result.success(messages)
        } catch (e: HttpException) {
            Log.w(TAG, "Gmail API HTTP error: ${e.code()}")
            if (e.code() == 401 || e.code() == 403) {
                Result.failure(GmailUnauthorizedException("Gmail-Zugriff abgelaufen oder nicht autorisiert."))
            } else {
                Result.failure(Exception("Gmail Fehler (${e.code()})."))
            }
        } catch (e: Exception) {
            Log.w(TAG, "Gmail fetch failed", e)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        accessToken: String,
        to: String,
        subject: String,
        body: String,
        replyToThreadId: String? = null,
        inReplyToMessageId: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (accessToken.isBlank()) {
            return@withContext Result.failure(GmailUnauthorizedException("Kein gültiges Gmail-Token vorhanden."))
        }
        val sanitizedTo = extractValidEmailAddress(to)
            ?: return@withContext Result.failure(IllegalArgumentException("Ungültige Empfänger-E-Mail-Adresse."))
        val cleanSubject = stripHeaderBreaks(subject).trim()
        if (cleanSubject.isEmpty() || cleanSubject.length > 300) {
            return@withContext Result.failure(IllegalArgumentException("Ungültiger Betreff."))
        }
        val cleanBody = body.trim()
        if (cleanBody.isEmpty() || cleanBody.length > 20000) {
            return@withContext Result.failure(IllegalArgumentException("Ungültiger Nachrichtentext."))
        }

        val mimeBuilder = StringBuilder().apply {
            append("To: ").append(sanitizedTo).append("\r\n")
            append("Subject: ").append(encodeRfc2047Subject(cleanSubject)).append("\r\n")
            val safeReplyHeader = inReplyToMessageId?.let { stripHeaderBreaks(it).trim() }
                ?.takeIf { it.isNotBlank() && it.length <= 300 }
            if (safeReplyHeader != null) {
                append("In-Reply-To: ").append(safeReplyHeader).append("\r\n")
                append("References: ").append(safeReplyHeader).append("\r\n")
            }
            append("MIME-Version: 1.0\r\n")
            append("Content-Type: text/plain; charset=\"UTF-8\"\r\n")
            append("Content-Transfer-Encoding: 8bit\r\n")
            append("\r\n")
            append(cleanBody.replace("\r\n", "\n").replace("\n", "\r\n"))
        }

        val rawEncoded = Base64.encodeToString(
            mimeBuilder.toString().toByteArray(StandardCharsets.UTF_8),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )

        val safeThreadId = replyToThreadId?.takeIf { SAFE_ID_REGEX.matches(it) }

        try {
            apiService.sendMessage(
                bearerToken = "Bearer $accessToken",
                request = SendGmailMessageRequest(
                    raw = rawEncoded,
                    threadId = safeThreadId
                )
            )
            Result.success(Unit)
        } catch (e: HttpException) {
            Log.w(TAG, "Gmail send HTTP error: ${e.code()}")
            if (e.code() == 401 || e.code() == 403) {
                Result.failure(GmailUnauthorizedException("Gmail-Zugriff abgelaufen oder nicht autorisiert."))
            } else {
                Result.failure(Exception("E-Mail konnte nicht gesendet werden (${e.code()})."))
            }
        } catch (e: Exception) {
            Log.w(TAG, "Gmail send failed", e)
            Result.failure(e)
        }
    }

    suspend fun markAsRead(accessToken: String, messageId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (accessToken.isBlank()) {
                return@withContext Result.failure(GmailUnauthorizedException("Kein gültiges Gmail-Token vorhanden."))
            }
            if (!SAFE_ID_REGEX.matches(messageId)) {
                return@withContext Result.failure(IllegalArgumentException("Ungültige Nachrichten-ID."))
            }
            try {
                apiService.modifyMessage(
                    bearerToken = "Bearer $accessToken",
                    messageId = messageId,
                    request = ModifyGmailMessageRequest(removeLabelIds = listOf("UNREAD"))
                )
                Result.success(Unit)
            } catch (e: HttpException) {
                if (e.code() == 401 || e.code() == 403) {
                    Result.failure(GmailUnauthorizedException("Gmail-Zugriff abgelaufen oder nicht autorisiert."))
                } else {
                    Result.failure(Exception("Status konnte nicht aktualisiert werden (${e.code()})."))
                }
            } catch (e: Exception) {
                Log.w(TAG, "Gmail markAsRead failed", e)
                Result.failure(e)
            }
        }

    suspend fun trashMessage(accessToken: String, messageId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (accessToken.isBlank()) {
                return@withContext Result.failure(GmailUnauthorizedException("Kein gültiges Gmail-Token vorhanden."))
            }
            if (!SAFE_ID_REGEX.matches(messageId)) {
                return@withContext Result.failure(IllegalArgumentException("Ungültige Nachrichten-ID."))
            }
            try {
                apiService.trashMessage(
                    bearerToken = "Bearer $accessToken",
                    messageId = messageId
                )
                Result.success(Unit)
            } catch (e: HttpException) {
                Log.w(TAG, "Gmail trash HTTP error: ${e.code()}")
                if (e.code() == 401 || e.code() == 403) {
                    Result.failure(GmailUnauthorizedException("Gmail-Zugriff abgelaufen oder nicht autorisiert."))
                } else {
                    Result.failure(Exception("E-Mail konnte nicht gelöscht werden (${e.code()})."))
                }
            } catch (e: Exception) {
                Log.w(TAG, "Gmail trash failed", e)
                Result.failure(e)
            }
        }

    private fun GmailMessageDto.toDomainModel(): MailMessage? {
        val msgId = id?.takeIf { it.isNotBlank() } ?: return null
        val headers = payload?.headers.orEmpty()

        val rawFrom = findHeader(headers, "From").orEmpty()
        val (senderName, senderEmail) = parseSender(rawFrom)
        val toHeader = findHeader(headers, "To").orEmpty()
        val subject = findHeader(headers, "Subject")?.trim().takeUnless { it.isNullOrEmpty() }
            ?: "(Kein Betreff)"
        val messageIdHeader = findHeader(headers, "Message-ID")?.trim()

        val dateMillis = internalDate?.toLongOrNull() ?: System.currentTimeMillis()
        val formattedDate = formatGermanMailDate(dateMillis)
        val isUnread = labelIds.orEmpty().contains("UNREAD")

        val decodedSnippet = snippet?.let {
            HtmlCompat.fromHtml(it, HtmlCompat.FROM_HTML_MODE_COMPACT).toString().trim()
        }.orEmpty()

        val extractedBody = extractReadableBody(payload).ifBlank { decodedSnippet }

        return MailMessage(
            id = msgId,
            threadId = threadId ?: msgId,
            senderName = senderName,
            senderEmail = senderEmail,
            to = toHeader,
            subject = subject,
            snippet = decodedSnippet,
            body = extractedBody,
            dateMillis = dateMillis,
            formattedDate = formattedDate,
            isUnread = isUnread,
            messageIdHeader = messageIdHeader
        )
    }

    private fun findHeader(headers: List<com.example.data.model.GmailHeaderDto>, name: String): String? {
        return headers.firstOrNull { it.name.equals(name, ignoreCase = true) }?.value
    }

    private fun parseSender(rawFrom: String): Pair<String, String> {
        val trimmed = rawFrom.trim()
        if (trimmed.isEmpty()) return "Unbekannt" to ""
        val angleMatch = ANGLE_EMAIL_REGEX.find(trimmed)
        return if (angleMatch != null) {
            val email = angleMatch.groupValues[1].trim()
            val name = trimmed.substringBefore("<")
                .trim()
                .removeSurrounding("\"")
                .ifBlank { email }
            name to email
        } else {
            trimmed to trimmed
        }
    }

    private fun extractReadableBody(payload: GmailPayloadDto?): String {
        if (payload == null) return ""
        val plain = findBodyByMime(payload, "text/plain")
        if (!plain.isNullOrBlank()) return plain.trim()

        val html = findBodyByMime(payload, "text/html")
        if (!html.isNullOrBlank()) {
            return HtmlCompat.fromHtml(html, HtmlCompat.FROM_HTML_MODE_COMPACT)
                .toString()
                .trim()
        }
        return ""
    }

    private fun findBodyByMime(part: GmailPayloadDto, targetMime: String): String? {
        if (part.mimeType.equals(targetMime, ignoreCase = true)) {
            val encoded = part.body?.data
            if (!encoded.isNullOrBlank()) {
                return decodeBase64Url(encoded)
            }
        }
        for (child in part.parts.orEmpty()) {
            val found = findBodyByMime(child, targetMime)
            if (!found.isNullOrBlank()) return found
        }
        return null
    }

    private fun decodeBase64Url(encoded: String): String {
        return try {
            val normalized = encoded.replace('-', '+').replace('_', '/')
            val bytes = Base64.decode(normalized, Base64.DEFAULT)
            String(bytes, StandardCharsets.UTF_8)
        } catch (_: Exception) {
            ""
        }
    }

    companion object {
        private const val TAG = "GmailRepo"
        private const val BASE_URL = "https://gmail.googleapis.com/gmail/v1/"
        private val SAFE_ID_REGEX = Regex("^[A-Za-z0-9_-]+$")
        private val ANGLE_EMAIL_REGEX = Regex("<([^<>\\s]+)>")

        private fun createDefaultApiService(): GmailApiService {
            val client = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .writeTimeout(15, TimeUnit.SECONDS)
                .build()

            val moshi = Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(GmailApiService::class.java)
        }

        fun extractValidEmailAddress(raw: String): String? {
            val cleaned = stripHeaderBreaks(raw).trim()
            val candidate = ANGLE_EMAIL_REGEX.find(cleaned)?.groupValues?.get(1)?.trim() ?: cleaned
            if (candidate.isEmpty() || candidate.length > 254) return null
            return if (Patterns.EMAIL_ADDRESS.matcher(candidate).matches()) candidate else null
        }

        private fun stripHeaderBreaks(value: String): String =
            value.replace("\r", " ").replace("\n", " ")

        private fun encodeRfc2047Subject(subject: String): String {
            val isPureAscii = subject.all { it.code in 32..126 }
            if (isPureAscii) return subject
            val b64 = Base64.encodeToString(
                subject.toByteArray(StandardCharsets.UTF_8),
                Base64.NO_WRAP
            )
            return "=?UTF-8?B?$b64?="
        }

        private fun formatGermanMailDate(millis: Long): String {
            val msgCal = Calendar.getInstance().apply { timeInMillis = millis }
            val todayCal = Calendar.getInstance()
            val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }

            return when {
                isSameDay(msgCal, todayCal) ->
                    SimpleDateFormat("HH:mm", Locale.GERMAN).format(Date(millis))
                isSameDay(msgCal, yesterdayCal) ->
                    "Gestern"
                msgCal.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) ->
                    SimpleDateFormat("d. MMM", Locale.GERMAN).format(Date(millis))
                else ->
                    SimpleDateFormat("dd.MM.yy", Locale.GERMAN).format(Date(millis))
            }
        }

        private fun isSameDay(a: Calendar, b: Calendar): Boolean =
            a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
                a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
    }
}
