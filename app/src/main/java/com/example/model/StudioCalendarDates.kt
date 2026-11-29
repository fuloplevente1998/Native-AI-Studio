package com.example.model

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

internal object StudioCalendarDates {
    fun canStart(event: CalendarDayEvent, now: Instant = Instant.now(), zone: ZoneId = ZoneId.systemDefault()): Boolean =
        event.status == CalendarEventStatus.PLANNED && event.programId.isNotBlank() && event.dayId.isNotBlank() &&
            runCatching {
                val end = window(event, zone).second
                // A scheduled time is a suggestion within today's local calendar day.
                // Keep the existing admission for future and still-open overnight windows.
                LocalDate.parse(event.dateIso) == now.atZone(zone).toLocalDate() || end.isAfter(now)
            }.getOrDefault(false)

    fun window(event: CalendarDayEvent, zone: ZoneId): Pair<Instant, Instant> {
        require(event.durationMinutes in 1..1440)
        val start = LocalDate.parse(event.dateIso).atTime(LocalTime.parse(event.timeLabel)).atZone(zone).toInstant()
        return start to start.plusSeconds(event.durationMinutes * 60L)
    }
}
