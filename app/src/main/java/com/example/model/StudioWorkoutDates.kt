package com.example.model

import com.example.localization.StudioLocale
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** Assign timestamped workouts to the user's local day, never to a display-string UTC day. */
internal fun LoggedWorkoutEntry.localWorkoutDate(zone: ZoneId = ZoneId.systemDefault()): LocalDate? {
    if (savedStartIso.isNotBlank()) {
        // A present canonical timestamp is authoritative, including a parse failure.
        return runCatching { Instant.parse(savedStartIso).atZone(zone).toLocalDate() }.getOrNull()
            ?: runCatching { java.time.OffsetDateTime.parse(savedStartIso).atZoneSameInstant(zone).toLocalDate() }.getOrNull()
            ?: runCatching { LocalDateTime.parse(savedStartIso.replace(' ', 'T')).toLocalDate() }.getOrNull()
            ?: runCatching { LocalDate.parse(savedStartIso) }.getOrNull()
    }
    return parseFlexibleWorkoutDate(dateLabelHu)
}

/** Display the local workout time using the app language. Stored timestamps drive date grouping. */
internal fun LoggedWorkoutEntry.localWorkoutDateTimeLabel(
    language: AppLanguage,
    zone: ZoneId = ZoneId.systemDefault()
): String = displayWorkoutStart(savedStartIso.ifBlank { dateLabelHu }, language, zone)
    ?: localWorkoutDate(zone)?.let { date ->
        val legacyTime = if (savedStartIso.isBlank()) legacyDisplayTime.find(dateLabelHu)?.value else null
        date.format(StudioLocale.displayDate(language.code)) + legacyTime?.let { " ${it.trim()}" }.orEmpty()
    }
    ?: dateLabelHu

private val legacyDisplayTime = Regex("""(?:^|\s)\d{1,2}:\d{2}$""")

internal fun displayWorkoutStart(raw: String, language: AppLanguage, zone: ZoneId = ZoneId.systemDefault()): String? =
    parseLocalStart(raw, zone)?.format(StudioLocale.displayDateTime(language.code))
        ?: runCatching { LocalDate.parse(raw).format(StudioLocale.displayDate(language.code)) }.getOrNull()

/** Keep the legacy label format for data mappings and fallbacks that still consume it. */
internal fun localStartLabel(started: String, zone: ZoneId = ZoneId.systemDefault()): String =
    parseLocalStart(started, zone)?.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
        ?: started.take(16).replace('T', ' ')

private fun parseLocalStart(started: String, zone: ZoneId): LocalDateTime? =
    runCatching { Instant.parse(started).atZone(zone).toLocalDateTime() }.getOrNull()
        ?: runCatching { java.time.OffsetDateTime.parse(started).atZoneSameInstant(zone).toLocalDateTime() }.getOrNull()
        ?: runCatching { LocalDateTime.parse(started.replace(' ', 'T')) }.getOrNull()

private fun parseFlexibleWorkoutDate(raw: String): LocalDate? {
    val text = raw.trim()
    if (text.isEmpty()) return null
    runCatching { LocalDate.parse(text.take(10)) }.getOrNull()?.let { return it }
    Regex("(\\d{4})-(\\d{1,2})-(\\d{1,2})").find(text)?.let { m ->
        val y = m.groupValues[1].toIntOrNull()
        val mo = m.groupValues[2].toIntOrNull()
        val d = m.groupValues[3].toIntOrNull()
        if (y != null && mo != null && d != null) {
            runCatching { LocalDate.of(y, mo, d) }.getOrNull()?.let { return it }
        }
    }
    Regex("(\\d{4})\\.\\s*(\\d{1,2})\\.\\s*(\\d{1,2})\\.?").find(text)?.let { m ->
        val y = m.groupValues[1].toIntOrNull()
        val mo = m.groupValues[2].toIntOrNull()
        val d = m.groupValues[3].toIntOrNull()
        if (y != null && mo != null && d != null) {
            runCatching { LocalDate.of(y, mo, d) }.getOrNull()?.let { return it }
        }
    }
    Regex("(\\d{4})\\.\\s*([\\p{L}]+)\\.?\\s*(\\d{1,2})\\.?", RegexOption.IGNORE_CASE).find(text)?.let { m ->
        val y = m.groupValues[1].toIntOrNull()
        val monthToken = m.groupValues[2].lowercase(java.util.Locale.ROOT)
        val d = m.groupValues[3].toIntOrNull()
        val mo = monthNumberFromToken(monthToken)
        if (y != null && mo != null && d != null) {
            runCatching { LocalDate.of(y, mo, d) }.getOrNull()?.let { return it }
        }
    }
    return null
}

private fun monthNumberFromToken(token: String): Int? = when {
    token.startsWith("jan") || token.startsWith("ian") -> 1
    token.startsWith("feb") -> 2
    token.startsWith("már") || token.startsWith("mar") || token.startsWith("mär") -> 3
    token.startsWith("ápr") || token.startsWith("apr") -> 4
    token.startsWith("máj") || token.startsWith("maj") || token.startsWith("may") || token.startsWith("mai") -> 5
    token.startsWith("jún") || token.startsWith("jun") || token.startsWith("iun") -> 6
    token.startsWith("júl") || token.startsWith("jul") || token.startsWith("iul") -> 7
    token.startsWith("aug") -> 8
    token.startsWith("szep") || token.startsWith("sep") -> 9
    token.startsWith("okt") || token.startsWith("oct") -> 10
    token.startsWith("nov") -> 11
    token.startsWith("dec") || token.startsWith("dez") -> 12
    else -> null
}

/** Inclusive rolling seven-day window; previous windows end before the next starts. */
internal fun List<LoggedWorkoutEntry>.workoutsInWeekEnding(
    end: LocalDate,
    zone: ZoneId = ZoneId.systemDefault()
): List<LoggedWorkoutEntry> = filter { workout ->
    val day = workout.localWorkoutDate(zone)
    day != null && !day.isBefore(end.minusDays(6)) && !day.isAfter(end)
}

internal fun List<LoggedWorkoutEntry>.workoutsOn(
    date: LocalDate, zone: ZoneId = ZoneId.systemDefault()
): List<LoggedWorkoutEntry> = filter { it.localWorkoutDate(zone) == date }

/** Completed history in the current local calendar week, Monday through today; never lifetime totals. Deduplicates by ID. */
internal fun List<LoggedWorkoutEntry>.workoutsInCalendarWeekToDate(
    today: LocalDate, zone: ZoneId = ZoneId.systemDefault()
): List<LoggedWorkoutEntry> {
    val monday = today.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
    return filter { row -> row.localWorkoutDate(zone)?.let { !it.isBefore(monday) && !it.isAfter(today) } == true }.distinctBy { it.id }
}

/** Completed history in the current local calendar month, 1st through today; never lifetime totals. Deduplicates by ID. */
internal fun List<LoggedWorkoutEntry>.workoutsInCalendarMonthToDate(
    today: LocalDate, zone: ZoneId = ZoneId.systemDefault()
): List<LoggedWorkoutEntry> {
    val firstDay = today.withDayOfMonth(1)
    return filter { row -> row.localWorkoutDate(zone)?.let { !it.isBefore(firstDay) && !it.isAfter(today) } == true }.distinctBy { it.id }
}

internal fun List<LoggedWorkoutEntry>.workoutsInPeriodToDate(
    period: WorkoutGoalPeriod,
    today: LocalDate = LocalDate.now(),
    zone: ZoneId = ZoneId.systemDefault()
): List<LoggedWorkoutEntry> = when (period) {
    WorkoutGoalPeriod.WEEKLY -> workoutsInCalendarWeekToDate(today, zone)
    WorkoutGoalPeriod.MONTHLY -> workoutsInCalendarMonthToDate(today, zone)
}

