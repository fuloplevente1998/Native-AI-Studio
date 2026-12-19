package com.example.ui.screens

import com.example.model.LoggedWorkoutEntry
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class JournalEntryFilterTest {
    private val month = YearMonth.of(2024, 2)
    private val rows = List(1000) { LoggedWorkoutEntry(id = it.toString(), titleHu = "Test") }

    @Test fun allMonthsSkipsDatesAndPreservesSearchOrder() {
        var dates = 0
        var searches = 0
        fun date(row: LoggedWorkoutEntry): LocalDate {
            dates++
            return month.atDay(1).plusDays(row.id.toLong())
        }
        fun match(row: LoggedWorkoutEntry): Boolean {
            searches++
            return row.id.endsWith("2")
        }
        val original = rows.filter { row ->
            val matches = match(row)
            date(row) // The previous loop resolved every date before checking allMonths.
            matches
        }
        assertEquals(1000, dates)
        dates = 0
        searches = 0
        assertSame(rows, filterJournalEntries(rows, month, "feb.", true, null, null, true, ::date, ::match))
        assertEquals(0, searches)
        assertEquals(original, filterJournalEntries(rows, month, "feb.", true, null, null, false, ::date, ::match))
        assertEquals(0, dates)
        assertEquals(1000, searches)
    }

    @Test fun intervalTakesPriorityAndOnlyMatchingDaysNeedTextSearch() {
        var searches = 0
        val result = filterJournalEntries(rows, month, "feb.", true, 28, 31, false,
            dateOf = { month.atDay(1).plusDays(it.id.toLong()) }) {
            searches++
            it.id == "28"
        }
        assertEquals(listOf(rows[28]), result)
        assertEquals(2, searches)
    }

    @Test fun legacyLabelsOnlyApplyToMonthSelection() {
        val legacy = rows[0].copy(dateLabelHu = "FEB.", savedStartIso = "invalid")
        val leap = rows[1].copy(savedStartIso = "2024-02-29")
        val other = rows[2].copy(savedStartIso = "2023-02-28")
        val input = listOf(legacy, leap, other)
        fun select(day: Int?) = filterJournalEntries(input, month, "feb.", false, day, day, true) {
            error("Blank queries must skip text search")
        }
        assertEquals(listOf(legacy, leap), select(null))
        assertEquals(listOf(leap), select(29))
    }
}
