package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.CalColorBanana
import com.example.ui.theme.CalColorBasil
import com.example.ui.theme.CalColorBlueberry
import com.example.ui.theme.CalColorFlamingo
import com.example.ui.theme.CalColorGrape
import com.example.ui.theme.CalColorGraphite
import com.example.ui.theme.CalColorLavender
import com.example.ui.theme.CalColorPeacock
import com.example.ui.theme.CalColorSage
import com.example.ui.theme.CalColorTangerine
import com.example.ui.theme.CalColorTomato
import com.squareup.moshi.JsonClass

enum class CalendarViewMode {
    WEEK,
    MONTH
}

enum class CalendarColorCategory(
    val colorId: String?,
    val label: String
) {
    STANDARD(null, "Standard"),
    ARBEIT("9", "Arbeit"),
    PRIVAT("2", "Privat"),
    WICHTIG("11", "Wichtig"),
    PROJEKT("6", "Projekt"),
    FREIZEIT("3", "Freizeit"),
    REISEN("7", "Reisen");

    companion object {
        fun fromColorId(colorId: String?): CalendarColorCategory {
            if (colorId.isNullOrBlank()) return STANDARD
            return entries.firstOrNull { it.colorId == colorId } ?: STANDARD
        }
    }
}

fun colorForGoogleColorId(colorId: String?, defaultColor: Color): Color = when (colorId) {
    "1" -> CalColorLavender
    "2" -> CalColorSage
    "3" -> CalColorGrape
    "4" -> CalColorFlamingo
    "5" -> CalColorBanana
    "6" -> CalColorTangerine
    "7" -> CalColorPeacock
    "8" -> CalColorGraphite
    "9" -> CalColorBlueberry
    "10" -> CalColorBasil
    "11" -> CalColorTomato
    else -> defaultColor
}

enum class CalendarReminderOption(
    val minutes: Int?,
    val label: String
) {
    NONE(null, "Keine Erinnerung"),
    TEN_MINUTES(10, "10 Min. vorher"),
    THIRTY_MINUTES(30, "30 Min. vorher"),
    ONE_HOUR(60, "1 Std. vorher"),
    ONE_DAY(1440, "1 Tag vorher");

    companion object {
        fun fromMinutes(minutes: Int?): CalendarReminderOption {
            return entries.firstOrNull { it.minutes == minutes } ?: NONE
        }
    }
}

data class CalendarEvent(
    val id: String,
    val title: String,
    val description: String,
    val location: String,
    val htmlLink: String?,
    val startMillis: Long,
    val endMillis: Long,
    val startDateUtcMillis: Long,
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val isAllDay: Boolean,
    val dayKey: String,
    val dayHeader: String,
    val timeRange: String,
    val colorId: String? = null,
    val reminderMinutes: Int? = null,
    val usesDefaultReminder: Boolean = false
)

@JsonClass(generateAdapter = true)
data class CalendarEventsResponse(
    val items: List<GoogleCalendarEventDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class GoogleCalendarEventDto(
    val id: String? = null,
    val summary: String? = null,
    val description: String? = null,
    val location: String? = null,
    val htmlLink: String? = null,
    val status: String? = null,
    val colorId: String? = null,
    val start: EventDateTimeDto? = null,
    val end: EventDateTimeDto? = null,
    val reminders: EventRemindersDto? = null
)

@JsonClass(generateAdapter = true)
data class EventDateTimeDto(
    val date: String? = null,
    val dateTime: String? = null,
    val timeZone: String? = null
)

@JsonClass(generateAdapter = true)
data class EventRemindersDto(
    val useDefault: Boolean = false,
    val overrides: List<EventReminderOverrideDto>? = null
)

@JsonClass(generateAdapter = true)
data class EventReminderOverrideDto(
    val method: String = "popup",
    val minutes: Int
)

@JsonClass(generateAdapter = true)
data class CreateCalendarEventRequest(
    val summary: String,
    val description: String? = null,
    val location: String? = null,
    val colorId: String? = null,
    val start: EventDateTimeDto,
    val end: EventDateTimeDto,
    val reminders: EventRemindersDto? = null
)

data class UpdateCalendarEventRequest(
    val summary: String,
    val description: String,
    val location: String,
    val colorId: String?,
    val start: EventDateTimeDto,
    val end: EventDateTimeDto,
    val reminders: EventRemindersDto
)
