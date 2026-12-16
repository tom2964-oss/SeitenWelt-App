package com.example.data.repository

import android.util.Log
import com.example.data.model.CalendarEvent
import com.example.data.model.CreateCalendarEventRequest
import com.example.data.model.EventDateTimeDto
import com.example.data.model.EventReminderOverrideDto
import com.example.data.model.EventRemindersDto
import com.example.data.model.GoogleCalendarEventDto
import com.example.data.model.UpdateCalendarEventRequest
import com.example.data.remote.CalendarApiService
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.JsonReader
import com.squareup.moshi.JsonWriter
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

class CalendarUnauthorizedException(message: String) : Exception(message)

class CalendarRepository(
    private val apiService: CalendarApiService = createDefaultApiService()
) {

    suspend fun fetchEventsInRange(
        accessToken: String,
        rangeStartMillis: Long,
        rangeEndMillis: Long
    ): Result<List<CalendarEvent>> = withContext(Dispatchers.IO) {
        if (accessToken.isBlank()) {
            return@withContext Result.failure(CalendarUnauthorizedException("Kein gültiges Token vorhanden."))
        }
        try {
            val timeMin = formatUtcIso(rangeStartMillis)
            val timeMax = formatUtcIso(rangeEndMillis)
            val response = apiService.listPrimaryEvents(
                bearerToken = "Bearer $accessToken",
                timeMin = timeMin,
                timeMax = timeMax
            )
            val events = response.items
                .filter { it.status != "cancelled" }
                .mapNotNull { it.toDomainModel() }
                .sortedBy { it.startMillis }
            Result.success(events)
        } catch (e: HttpException) {
            Log.w(TAG, "Calendar API HTTP error: ${e.code()}")
            if (e.code() == 401 || e.code() == 403) {
                Result.failure(CalendarUnauthorizedException("Kalender-Zugriff abgelaufen oder nicht autorisiert."))
            } else {
                Result.failure(Exception("Google Calendar Fehler (${e.code()})."))
            }
        } catch (e: Exception) {
            Log.w(TAG, "Calendar fetch failed", e)
            Result.failure(e)
        }
    }

    suspend fun createEvent(
        accessToken: String,
        title: String,
        description: String,
        location: String,
        dateMillis: Long,
        isAllDay: Boolean,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int,
        colorId: String?,
        reminderMinutes: Int?
    ): Result<CalendarEvent> = withContext(Dispatchers.IO) {
        if (accessToken.isBlank()) {
            return@withContext Result.failure(CalendarUnauthorizedException("Kein gültiges Token vorhanden."))
        }
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty() || cleanTitle.length > 200) {
            return@withContext Result.failure(IllegalArgumentException("Ungültiger Termintitel."))
        }
        val cleanColorId = sanitizeColorId(colorId)
        if (!isAllDay && (endHour * 60 + endMinute) <= (startHour * 60 + startMinute)) {
            return@withContext Result.failure(IllegalArgumentException("Die Endzeit muss nach der Startzeit liegen."))
        }

        val (startDto, endDto) = buildDateTimePair(
            dateMillis = dateMillis,
            isAllDay = isAllDay,
            startHour = startHour,
            startMinute = startMinute,
            endHour = endHour,
            endMinute = endMinute
        )
        val remindersDto = buildRemindersDto(reminderMinutes)

        val request = CreateCalendarEventRequest(
            summary = cleanTitle,
            description = description.trim().take(1000).ifBlank { null },
            location = location.trim().take(200).ifBlank { null },
            colorId = cleanColorId,
            start = startDto,
            end = endDto,
            reminders = remindersDto
        )

        try {
            val created = apiService.createPrimaryEvent(
                bearerToken = "Bearer $accessToken",
                body = request
            )
            val domain = created.toDomainModel()
                ?: return@withContext Result.failure(Exception("Erstellter Termin konnte nicht verarbeitet werden."))
            Result.success(domain)
        } catch (e: HttpException) {
            Log.w(TAG, "Calendar create HTTP error: ${e.code()}")
            if (e.code() == 401 || e.code() == 403) {
                Result.failure(CalendarUnauthorizedException("Kalender-Zugriff abgelaufen oder nicht autorisiert."))
            } else {
                Result.failure(Exception("Termin konnte nicht erstellt werden (${e.code()})."))
            }
        } catch (e: Exception) {
            Log.w(TAG, "Calendar create failed", e)
            Result.failure(e)
        }
    }

    suspend fun updateEvent(
        accessToken: String,
        eventId: String,
        title: String,
        description: String,
        location: String,
        dateMillis: Long,
        isAllDay: Boolean,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int,
        colorId: String?,
        reminderMinutes: Int?
    ): Result<CalendarEvent> = withContext(Dispatchers.IO) {
        if (accessToken.isBlank()) {
            return@withContext Result.failure(CalendarUnauthorizedException("Kein gültiges Token vorhanden."))
        }
        if (!SAFE_EVENT_ID_REGEX.matches(eventId)) {
            return@withContext Result.failure(IllegalArgumentException("Ungültige Termin-ID."))
        }
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty() || cleanTitle.length > 200) {
            return@withContext Result.failure(IllegalArgumentException("Ungültiger Termintitel."))
        }
        if (!isAllDay && (endHour * 60 + endMinute) <= (startHour * 60 + startMinute)) {
            return@withContext Result.failure(IllegalArgumentException("Die Endzeit muss nach der Startzeit liegen."))
        }

        val (startDto, endDto) = buildDateTimePair(
            dateMillis = dateMillis,
            isAllDay = isAllDay,
            startHour = startHour,
            startMinute = startMinute,
            endHour = endHour,
            endMinute = endMinute
        )

        val request = UpdateCalendarEventRequest(
            summary = cleanTitle,
            description = description.trim().take(1000),
            location = location.trim().take(200),
            colorId = sanitizeColorId(colorId),
            start = startDto,
            end = endDto,
            reminders = buildRemindersDto(reminderMinutes)
        )

        try {
            val updated = apiService.patchPrimaryEvent(
                bearerToken = "Bearer $accessToken",
                eventId = eventId,
                body = request
            )
            val domain = updated.toDomainModel()
                ?: return@withContext Result.failure(Exception("Aktualisierter Termin konnte nicht verarbeitet werden."))
            Result.success(domain)
        } catch (e: HttpException) {
            Log.w(TAG, "Calendar patch HTTP error: ${e.code()}")
            if (e.code() == 401 || e.code() == 403) {
                Result.failure(CalendarUnauthorizedException("Kalender-Zugriff abgelaufen oder nicht autorisiert."))
            } else {
                Result.failure(Exception("Termin konnte nicht aktualisiert werden (${e.code()})."))
            }
        } catch (e: Exception) {
            Log.w(TAG, "Calendar update failed", e)
            Result.failure(e)
        }
    }

    suspend fun deleteEvent(accessToken: String, eventId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (accessToken.isBlank()) {
                return@withContext Result.failure(CalendarUnauthorizedException("Kein gültiges Token vorhanden."))
            }
            if (!SAFE_EVENT_ID_REGEX.matches(eventId)) {
                return@withContext Result.failure(IllegalArgumentException("Ungültige Termin-ID."))
            }
            try {
                val response = apiService.deletePrimaryEvent(
                    bearerToken = "Bearer $accessToken",
                    eventId = eventId
                )
                if (response.isSuccessful) {
                    Result.success(Unit)
                } else if (response.code() == 401 || response.code() == 403) {
                    Result.failure(CalendarUnauthorizedException("Kalender-Zugriff abgelaufen oder nicht autorisiert."))
                } else {
                    Result.failure(Exception("Termin konnte nicht gelöscht werden (${response.code()})."))
                }
            } catch (e: Exception) {
                Log.w(TAG, "Calendar delete failed", e)
                Result.failure(e)
            }
        }

    private fun buildDateTimePair(
        dateMillis: Long,
        isAllDay: Boolean,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int
    ): Pair<EventDateTimeDto, EventDateTimeDto> {
        val dateCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = dateMillis
        }
        val year = dateCal.get(Calendar.YEAR)
        val month = dateCal.get(Calendar.MONTH)
        val day = dateCal.get(Calendar.DAY_OF_MONTH)

        return if (isAllDay) {
            val startDay = Calendar.getInstance().apply {
                clear()
                set(year, month, day)
            }
            val endDay = Calendar.getInstance().apply {
                clear()
                set(year, month, day)
                add(Calendar.DAY_OF_MONTH, 1)
            }
            EventDateTimeDto(date = formatLocalDate(startDay.timeInMillis)) to
                EventDateTimeDto(date = formatLocalDate(endDay.timeInMillis))
        } else {
            val localZone = TimeZone.getDefault()
            val startCal = Calendar.getInstance(localZone).apply {
                clear()
                set(year, month, day, startHour, startMinute, 0)
            }
            val endCal = Calendar.getInstance(localZone).apply {
                clear()
                set(year, month, day, endHour, endMinute, 0)
            }
            EventDateTimeDto(
                dateTime = formatUtcIso(startCal.timeInMillis),
                timeZone = localZone.id
            ) to EventDateTimeDto(
                dateTime = formatUtcIso(endCal.timeInMillis),
                timeZone = localZone.id
            )
        }
    }

    private fun buildRemindersDto(reminderMinutes: Int?): EventRemindersDto {
        val validMinutes = reminderMinutes?.takeIf { it in 0..40320 }
        return if (validMinutes == null) {
            EventRemindersDto(useDefault = false, overrides = emptyList())
        } else {
            EventRemindersDto(
                useDefault = false,
                overrides = listOf(EventReminderOverrideDto(method = "popup", minutes = validMinutes))
            )
        }
    }

    private fun sanitizeColorId(colorId: String?): String? {
        val trimmed = colorId?.trim() ?: return null
        val numeric = trimmed.toIntOrNull() ?: return null
        return if (numeric in 1..11) numeric.toString() else null
    }

    private fun GoogleCalendarEventDto.toDomainModel(): CalendarEvent? {
        val eventId = id?.takeIf { it.isNotBlank() } ?: return null
        val startDto = start ?: return null
        val endDto = end ?: startDto

        val isAllDay = !startDto.date.isNullOrBlank() && startDto.dateTime.isNullOrBlank()
        val startMillis = if (isAllDay) {
            parseDateOnlyLocalMillis(startDto.date!!) ?: return null
        } else {
            parseIsoDateTimeMillis(startDto.dateTime.orEmpty()) ?: return null
        }
        val endMillis = if (isAllDay) {
            parseDateOnlyLocalMillis(endDto.date ?: startDto.date!!) ?: (startMillis + DAY_MILLIS)
        } else {
            parseIsoDateTimeMillis(endDto.dateTime ?: startDto.dateTime.orEmpty()) ?: startMillis
        }

        val startLocalCal = Calendar.getInstance().apply { timeInMillis = startMillis }
        val endLocalCal = Calendar.getInstance().apply { timeInMillis = endMillis }

        val startDateUtcMillis = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                startLocalCal.get(Calendar.YEAR),
                startLocalCal.get(Calendar.MONTH),
                startLocalCal.get(Calendar.DAY_OF_MONTH)
            )
        }.timeInMillis

        val startHour = if (isAllDay) 9 else startLocalCal.get(Calendar.HOUR_OF_DAY)
        val startMinute = if (isAllDay) 0 else startLocalCal.get(Calendar.MINUTE)
        val endHour = if (isAllDay) 10 else endLocalCal.get(Calendar.HOUR_OF_DAY)
        val endMinute = if (isAllDay) 0 else endLocalCal.get(Calendar.MINUTE)

        val dayKey = formatLocalDate(startMillis)
        val dayHeader = formatGermanDayHeader(startMillis)
        val timeRange = if (isAllDay) {
            "Ganztägig"
        } else {
            val timeFmt = SimpleDateFormat("HH:mm", Locale.GERMAN)
            "${timeFmt.format(Date(startMillis))} – ${timeFmt.format(Date(endMillis))}"
        }

        val safeLink = htmlLink?.trim()?.takeIf {
            it.startsWith("https://", ignoreCase = true)
        }

        val usesDefaultReminder = reminders?.useDefault == true
        val parsedReminderMinutes = if (usesDefaultReminder) {
            null
        } else {
            reminders?.overrides?.firstOrNull()?.minutes
        }

        return CalendarEvent(
            id = eventId,
            title = summary?.trim().takeUnless { it.isNullOrEmpty() } ?: "(Ohne Titel)",
            description = description?.trim().orEmpty(),
            location = location?.trim().orEmpty(),
            htmlLink = safeLink,
            startMillis = startMillis,
            endMillis = endMillis,
            startDateUtcMillis = startDateUtcMillis,
            startHour = startHour,
            startMinute = startMinute,
            endHour = endHour,
            endMinute = endMinute,
            isAllDay = isAllDay,
            dayKey = dayKey,
            dayHeader = dayHeader,
            timeRange = timeRange,
            colorId = sanitizeColorId(colorId),
            reminderMinutes = parsedReminderMinutes,
            usesDefaultReminder = usesDefaultReminder
        )
    }

    private class UpdateCalendarEventRequestAdapter : JsonAdapter<UpdateCalendarEventRequest>() {
        override fun fromJson(reader: JsonReader): UpdateCalendarEventRequest? = null

        override fun toJson(writer: JsonWriter, value: UpdateCalendarEventRequest?) {
            if (value == null) {
                writer.nullValue()
                return
            }
            val prevSerializeNulls = writer.serializeNulls
            writer.serializeNulls = true
            try {
                writer.beginObject()
                writer.name("summary").value(value.summary)
                writer.name("description").value(value.description)
                writer.name("location").value(value.location)
                writer.name("colorId")
                if (value.colorId != null) writer.value(value.colorId) else writer.nullValue()

                writer.name("start")
                writePatchDateTime(writer, value.start)

                writer.name("end")
                writePatchDateTime(writer, value.end)

                writer.name("reminders")
                writer.beginObject()
                writer.name("useDefault").value(value.reminders.useDefault)
                writer.name("overrides")
                writer.beginArray()
                value.reminders.overrides.orEmpty().forEach { ov ->
                    writer.beginObject()
                    writer.name("method").value(ov.method)
                    writer.name("minutes").value(ov.minutes)
                    writer.endObject()
                }
                writer.endArray()
                writer.endObject()

                writer.endObject()
            } finally {
                writer.serializeNulls = prevSerializeNulls
            }
        }

        private fun writePatchDateTime(writer: JsonWriter, dt: EventDateTimeDto) {
            writer.beginObject()
            writer.name("date")
            if (dt.date != null) writer.value(dt.date) else writer.nullValue()
            writer.name("dateTime")
            if (dt.dateTime != null) writer.value(dt.dateTime) else writer.nullValue()
            if (dt.timeZone != null) {
                writer.name("timeZone").value(dt.timeZone)
            }
            writer.endObject()
        }
    }

    companion object {
        private const val TAG = "CalendarRepo"
        private const val BASE_URL = "https://www.googleapis.com/calendar/v3/"
        private const val DAY_MILLIS = 24L * 60L * 60L * 1000L
        private val SAFE_EVENT_ID_REGEX = Regex("^[A-Za-z0-9_@.-]+$")

        private fun createDefaultApiService(): CalendarApiService {
            val client = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .writeTimeout(15, TimeUnit.SECONDS)
                .build()

            val moshi = Moshi.Builder()
                .add(UpdateCalendarEventRequest::class.java, UpdateCalendarEventRequestAdapter())
                .addLast(KotlinJsonAdapterFactory())
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(CalendarApiService::class.java)
        }

        private fun formatUtcIso(millis: Long): String {
            val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            return fmt.format(Date(millis))
        }

        private fun formatLocalDate(millis: Long): String {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            return fmt.format(Date(millis))
        }

        private fun parseDateOnlyLocalMillis(dateStr: String): Long? {
            return try {
                val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                    isLenient = false
                }
                fmt.parse(dateStr)?.time
            } catch (_: Exception) {
                null
            }
        }

        private fun parseIsoDateTimeMillis(raw: String): Long? {
            if (raw.isBlank()) return null
            val normalized = raw
                .replace(Regex("\\.\\d+(?=(Z|[+-]\\d{2}:?\\d{2})$)"), "")
            val patterns = listOf(
                "yyyy-MM-dd'T'HH:mm:ss'Z'",
                "yyyy-MM-dd'T'HH:mm:ssXXX",
                "yyyy-MM-dd'T'HH:mm:ssZ"
            )
            for (pattern in patterns) {
                try {
                    val fmt = SimpleDateFormat(pattern, Locale.US).apply {
                        if (pattern.endsWith("'Z'")) {
                            timeZone = TimeZone.getTimeZone("UTC")
                        }
                    }
                    val parsed = fmt.parse(normalized)
                    if (parsed != null) return parsed.time
                } catch (_: Exception) {
                    // Try next format
                }
            }
            return null
        }

        private fun formatGermanDayHeader(millis: Long): String {
            val eventCal = Calendar.getInstance().apply { timeInMillis = millis }
            val todayCal = Calendar.getInstance()
            val tomorrowCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }

            val datePart = SimpleDateFormat("EE., d. MMM", Locale.GERMAN).format(Date(millis))
            return when {
                isSameDay(eventCal, todayCal) -> "Heute · $datePart"
                isSameDay(eventCal, tomorrowCal) -> "Morgen · $datePart"
                else -> SimpleDateFormat("EEEE, d. MMMM", Locale.GERMAN).format(Date(millis))
            }
        }

        private fun isSameDay(a: Calendar, b: Calendar): Boolean {
            return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
                a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
        }
    }
}
