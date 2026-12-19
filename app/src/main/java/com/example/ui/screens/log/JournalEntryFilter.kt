package com.example.ui.screens

import com.example.model.LoggedWorkoutEntry
import com.example.model.localWorkoutDate
import java.time.LocalDate
import java.time.YearMonth

internal fun filterJournalEntries(
    entries: List<LoggedWorkoutEntry>,
    month: YearMonth,
    monthPrefixHu: String,
    allMonths: Boolean,
    firstDay: Int?,
    lastDay: Int?,
    blankQuery: Boolean,
    dateOf: (LoggedWorkoutEntry) -> LocalDate? = { it.localWorkoutDate() },
    matchesSearch: (LoggedWorkoutEntry) -> Boolean
): List<LoggedWorkoutEntry> {
    if (allMonths && (firstDay == null || lastDay == null)) {
        return if (blankQuery) entries else entries.filter(matchesSearch)
    }

    val range = if (firstDay != null && lastDay != null) {
        val days = month.lengthOfMonth()
        month.atDay(firstDay.coerceIn(1, days))..month.atDay(lastDay.coerceIn(1, days))
    } else null

    return entries.filter { entry ->
        val date = dateOf(entry)
        val inPeriod = when {
            range != null -> date != null && date in range
            date != null -> date.year == month.year && date.monthValue == month.monthValue
            else -> entry.dateLabelHu.contains(monthPrefixHu, ignoreCase = true) ||
                entry.dateLabelHu.contains("${month.year}. ${"%02d".format(month.monthValue)}")
        }
        inPeriod && (blankQuery || matchesSearch(entry))
    }
}
