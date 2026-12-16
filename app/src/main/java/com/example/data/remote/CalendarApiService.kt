package com.example.data.remote

import com.example.data.model.CalendarEventsResponse
import com.example.data.model.CreateCalendarEventRequest
import com.example.data.model.GoogleCalendarEventDto
import com.example.data.model.UpdateCalendarEventRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface CalendarApiService {

    @GET("calendars/primary/events")
    suspend fun listPrimaryEvents(
        @Header("Authorization") bearerToken: String,
        @Query("timeMin") timeMin: String,
        @Query("timeMax") timeMax: String? = null,
        @Query("singleEvents") singleEvents: Boolean = true,
        @Query("orderBy") orderBy: String = "startTime",
        @Query("maxResults") maxResults: Int = 250
    ): CalendarEventsResponse

    @POST("calendars/primary/events")
    suspend fun createPrimaryEvent(
        @Header("Authorization") bearerToken: String,
        @Body body: CreateCalendarEventRequest
    ): GoogleCalendarEventDto

    @PATCH("calendars/primary/events/{eventId}")
    suspend fun patchPrimaryEvent(
        @Header("Authorization") bearerToken: String,
        @Path("eventId") eventId: String,
        @Body body: UpdateCalendarEventRequest
    ): GoogleCalendarEventDto

    @DELETE("calendars/primary/events/{eventId}")
    suspend fun deletePrimaryEvent(
        @Header("Authorization") bearerToken: String,
        @Path("eventId") eventId: String
    ): Response<Unit>
}
