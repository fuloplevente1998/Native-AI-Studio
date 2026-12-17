package com.repforge.app.wear

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields
import java.time.format.DateTimeFormatter
import kotlin.math.min

internal data class WearCalendarPoint(val x: Float, val y: Float)
internal data class WearCalendarLayout(
    val buttonSize: Float,
    val monthTop: Float,
    val weekTop: Float,
    val menuTop: Float,
    val days: List<WearCalendarPoint>
)

internal fun wearCalendarLayout(width: Float, height: Float): WearCalendarLayout {
    val diameter = min(width, height)
    val inset = (height - diameter) / 2f
    val button = min(44f, diameter * .205f)
    val stride = button + min(4f, diameter * .02f)
    val days = (0..6).map { index ->
        val x = if (index < 4) (index - 1.5f) * stride else (index - 5f) * stride
        // 2777: rows a little higher so the back + "Program days" row fits inside the round bottom.
        WearCalendarPoint(x, inset + diameter * if (index < 4) .395f else .595f)
    }
    return WearCalendarLayout(button, inset + diameter * .07f, inset + diameter * .215f,
        inset + diameter * .76f, days)
}

internal data class WearCalendarCaption(val month: String, val dates: String)

internal fun wearCalendarCaption(week: LocalDate, today: LocalDate, locale: java.util.Locale = java.util.Locale.forLanguageTag("hu")): WearCalendarCaption {
    val end=week.plusDays(6)
    val month=if(week.month==end.month && week.year==end.year)week.format(DateTimeFormatter.ofPattern("MMMM",locale))
        else "${week.format(DateTimeFormatter.ofPattern("MMM",locale))}–${end.format(DateTimeFormatter.ofPattern("MMM",locale))}"
    val year=if(end.year==today.year)"" else " ${end.year}"
    val number=week.get(WeekFields.ISO.weekOfWeekBasedYear())
    val label=when(locale.language) { "hu" -> "$number. hét"; "de" -> "KW $number"; "ro" -> "Săpt. $number"; else -> "Week $number" }
    val overlayLabel=WearOverlay.tr("%d. hét",locale.language)?.let { String.format(java.util.Locale.ROOT,it,number) }
    return WearCalendarCaption(month+year,"${week.dayOfMonth}–${end.dayOfMonth}. · ${overlayLabel ?: label}")
}

internal fun wearCalendarDayLabel(index: Int, language: String): String {
    WearOverlay.tr(listOf("H","K","Sze","Cs","P","Szo","V")[index], language)?.let { return it }
    return when(language) {
        "hu" -> listOf("H","K","Sze","Cs","P","Szo","V")
        "de" -> listOf("Mo","Di","Mi","Do","Fr","Sa","So")
        "ro" -> listOf("Lu","Ma","Mi","Jo","Vi","Sâ","Du")
        else -> listOf("Mon","Tue","Wed","Thu","Fri","Sat","Sun")
    }[index]
}

internal fun wearCalendarTodayEntries(entries: List<WatchCalendarEntry>, today: LocalDate) =
    entries.filter { wearCalendarDate(it)==today }.sortedBy { it.plannedStart }

internal fun wearCalendarMonday(date: LocalDate): LocalDate =
    date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

internal fun wearCalendarDate(entry: WatchCalendarEntry): LocalDate? =
    runCatching { LocalDate.parse(entry.date) }.getOrNull()

internal fun wearCalendarWeeks(entries: List<WatchCalendarEntry>, today: LocalDate): List<LocalDate> =
    entries.mapNotNull(::wearCalendarDate).map(::wearCalendarMonday).distinct().sorted()
        .ifEmpty { listOf(wearCalendarMonday(today)) }

internal fun wearCalendarCanStart(entry: WatchCalendarEntry, today: LocalDate, canStart: Boolean): Boolean =
    canStart && entry.status == "planned" && entry.day != null &&
        wearCalendarDate(entry)?.let { !it.isBefore(today) } == true
