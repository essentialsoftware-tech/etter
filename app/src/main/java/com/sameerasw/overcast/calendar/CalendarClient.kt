package com.sameerasw.overcast.calendar

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Instant
import java.time.LocalDateTime

data class CalendarEvent(
    val id: String,
    val calendarId: String,
    val title: String,
    val description: String?,
    val location: String?,
    val startTime: LocalDateTime,
    val endTime: LocalDateTime,
    val isAllDay: Boolean = false,
    val attendees: List<String> = emptyList(),
    val reminders: List<Reminder> = emptyList()
)

data class Reminder(val minutesBefore: Int)

data class Calendar(
    val id: String,
    val name: String,
    val color: Long,
    val isPrimary: Boolean = false,
    val isVisible: Boolean = true
)

interface CalendarClient {
    val calendars: Flow<List<Calendar>>
    val upcomingEvents: Flow<List<CalendarEvent>>

    suspend fun fetchCalendars()
    suspend fun fetchEvents(calendarId: String? = null, startTime: Instant? = null, endTime: Instant? = null): List<CalendarEvent>
    suspend fun createEvent(event: CalendarEvent): String
    suspend fun updateEvent(event: CalendarEvent)
    suspend fun deleteEvent(eventId: String)
}

class CalendarClientImpl : CalendarClient {
    private val _calendars = MutableStateFlow<List<Calendar>>(emptyList())
    override val calendars = _calendars.asStateFlow()

    private val _upcomingEvents = MutableStateFlow<List<CalendarEvent>>(emptyList())
    override val upcomingEvents = _upcomingEvents.asStateFlow()

    override suspend fun fetchCalendars() {
        // TODO: Implementar fetch de calendars via ContentProvider
    }

    override suspend fun fetchEvents(calendarId: String?, startTime: Instant?, endTime: Instant?): List<CalendarEvent> {
        // TODO: Implementar fetch de eventos
        return emptyList()
    }

    override suspend fun createEvent(event: CalendarEvent): String {
        // TODO: Implementar creación de evento
        return "event_placeholder"
    }

    override suspend fun updateEvent(event: CalendarEvent) {
        // TODO: Implementar actualización
    }

    override suspend fun deleteEvent(eventId: String) {
        // TODO: Implementar eliminación
    }
}
