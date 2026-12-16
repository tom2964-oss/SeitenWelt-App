package com.example.data.repository

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import android.util.Log
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class TodayDeviceEvent(
    val title: String,
    val startMillis: Long,
    val isAllDay: Boolean,
    val formattedTime: String
)

object DeviceCalendarReader {
    private const val TAG = "DeviceCalendarReader"
    private const val GOOGLE_ACCOUNT_TYPE = "com.google"

    fun hasCalendarPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun loadTodayGoogleEvents(context: Context): List<TodayDeviceEvent> =
        withContext(Dispatchers.IO) {
            if (!hasCalendarPermission(context)) {
                return@withContext emptyList()
            }

            val localCal = Calendar.getInstance()
            val todayYear = localCal.get(Calendar.YEAR)
            val todayMonth = localCal.get(Calendar.MONTH)
            val todayDay = localCal.get(Calendar.DAY_OF_MONTH)

            val startOfDayCal = (localCal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val endOfDayCal = (localCal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }
            val startOfDayMillis = startOfDayCal.timeInMillis
            val endOfDayMillis = endOfDayCal.timeInMillis

            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
            val timeFormat = SimpleDateFormat("HH:mm", Locale.GERMANY)

            val projection = arrayOf(
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.END,
                CalendarContract.Instances.ALL_DAY,
                CalendarContract.Instances.CALENDAR_ID,
                CalendarContract.Calendars.ACCOUNT_TYPE,
                CalendarContract.Calendars.VISIBLE
            )

            val uriBuilder = CalendarContract.Instances.CONTENT_URI.buildUpon()
            ContentUris.appendId(uriBuilder, startOfDayMillis)
            ContentUris.appendId(uriBuilder, endOfDayMillis)

            val selection =
                "${CalendarContract.Calendars.ACCOUNT_TYPE} = ? AND ${CalendarContract.Calendars.VISIBLE} = 1"
            val selectionArgs = arrayOf(GOOGLE_ACCOUNT_TYPE)
            val sortOrder = "${CalendarContract.Instances.BEGIN} ASC"

            val collected = mutableListOf<TodayDeviceEvent>()
            val seenKeys = HashSet<String>()

            try {
                context.contentResolver.query(
                    uriBuilder.build(),
                    projection,
                    selection,
                    selectionArgs,
                    sortOrder
                )?.use { cursor ->
                    val titleIdx = cursor.getColumnIndex(CalendarContract.Instances.TITLE)
                    val beginIdx = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
                    val endIdx = cursor.getColumnIndex(CalendarContract.Instances.END)
                    val allDayIdx = cursor.getColumnIndex(CalendarContract.Instances.ALL_DAY)

                    while (cursor.moveToNext()) {
                        val title = if (titleIdx >= 0) cursor.getString(titleIdx)?.trim().orEmpty() else ""
                        if (title.isEmpty()) continue

                        val begin = if (beginIdx >= 0) cursor.getLong(beginIdx) else 0L
                        val end = if (endIdx >= 0) cursor.getLong(endIdx) else begin
                        val isAllDay = allDayIdx >= 0 && cursor.getInt(allDayIdx) == 1

                        if (isAllDay) {
                            // All-day instances use UTC midnight; verify they cover today's local date
                            utcCal.timeInMillis = begin
                            val eventStartUtcDay = utcCal.get(Calendar.YEAR) * 10000 +
                                (utcCal.get(Calendar.MONTH) + 1) * 100 +
                                utcCal.get(Calendar.DAY_OF_MONTH)
                            val todayLocalDay = todayYear * 10000 + (todayMonth + 1) * 100 + todayDay
                            utcCal.timeInMillis = (end - 1L).coerceAtLeast(begin)
                            val eventEndUtcDay = utcCal.get(Calendar.YEAR) * 10000 +
                                (utcCal.get(Calendar.MONTH) + 1) * 100 +
                                utcCal.get(Calendar.DAY_OF_MONTH)
                            if (todayLocalDay !in eventStartUtcDay..eventEndUtcDay) continue
                        } else {
                            if (end <= startOfDayMillis || begin > endOfDayMillis) continue
                        }

                        val formattedTime = if (isAllDay) {
                            ""
                        } else {
                            timeFormat.format(Date(begin.coerceAtLeast(startOfDayMillis)))
                        }
                        val dedupeKey = "$isAllDay|$formattedTime|$title"
                        if (seenKeys.add(dedupeKey)) {
                            collected.add(
                                TodayDeviceEvent(
                                    title = title,
                                    startMillis = begin,
                                    isAllDay = isAllDay,
                                    formattedTime = formattedTime
                                )
                            )
                        }
                    }
                }
            } catch (se: SecurityException) {
                Log.w(TAG, "READ_CALENDAR Berechtigung fehlt beim Lesen.", se)
                return@withContext emptyList()
            } catch (e: Exception) {
                Log.w(TAG, "Fehler beim Lesen der Geräte-Kalendertermine.", e)
                return@withContext emptyList()
            }

            collected.sortedWith(
                compareByDescending<TodayDeviceEvent> { it.isAllDay }
                    .thenBy { it.startMillis }
            )
        }
}
