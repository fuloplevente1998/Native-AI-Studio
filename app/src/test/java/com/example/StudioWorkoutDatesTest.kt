package com.example

import com.example.model.AppLanguage
import com.example.localization.StudioLocale
import com.example.model.LoggedWorkoutEntry
import com.example.model.localWorkoutDate
import com.example.model.localWorkoutDateTimeLabel
import com.example.model.workoutsInWeekEnding
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class StudioWorkoutDatesTest {
    private val zone = ZoneId.of("Europe/Budapest")
    private val today = LocalDate.of(2026, 11, 2)
    private fun workout(id: String, started: String, km: Float = 1f) = LoggedWorkoutEntry(
        id, "", "Run", 20, "20:00", "0:00", 0, 100, "",
        distanceKm = km, savedStartIso = started)

    @Test fun journalHeaderUsesLocalWinterSummerAndMidnightTime() {
        assertEquals("2026. 11. 25. 22:57", workout("winter", "2026-11-25T21:57:36Z").localWorkoutDateTimeLabel(AppLanguage.HU, zone))
        assertEquals("2026. 07. 26. 00:57", workout("summer", "2026-07-25T22:57:36Z").localWorkoutDateTimeLabel(AppLanguage.HU, zone))
        assertEquals("2026. 11. 25. 22:57", workout("offset", "2026-11-25T22:57:36+01:00").localWorkoutDateTimeLabel(AppLanguage.HU, zone))
    }

    @Test fun journalUsesTheSelectedLanguageAndHandlesLegacyLabels() {
        val date = LocalDate.of(2026, 12, 19)
        val entry = workout("local", "2026-12-18T23:15:00Z")
        for (lang in listOf(AppLanguage.EN, AppLanguage.DE, AppLanguage.RO)) {
            val label = date.format(StudioLocale.displayDate(lang.code))
            assertEquals("$label 00:15", entry.localWorkoutDateTimeLabel(lang, zone))
            assertEquals(label, entry.copy(savedStartIso = "", dateLabelHu = "2026.dec.19.").localWorkoutDateTimeLabel(lang, zone))
            assertEquals("$label 07:15", entry.copy(savedStartIso = "", dateLabelHu = "2026.dec.19. 07:15")
                .localWorkoutDateTimeLabel(lang, zone))
        }
        assertEquals("2026. 12. 19.", entry.copy(savedStartIso = "2026-12-19").localWorkoutDateTimeLabel(AppLanguage.HU, zone))
    }

    @Test fun weeklyDistanceIncludesSevenLocalDaysAndExcludesOlderFutureAndUndatedRows() {
        val rows = listOf(
            workout("today", "2026-11-02T12:00:00Z", 2f),
            workout("oldest", "2026-10-26T23:00:00Z", 3f), // Oct 27 locally
            workout("too-old", "2026-10-26T22:59:59Z", 50f),
            workout("tomorrow", "2026-11-02T23:00:00Z", 100f),
            workout("unknown", "", 200f),
            workout("invalid", "broken", 400f))
        val week = rows.workoutsInWeekEnding(today, zone)
        assertEquals(listOf("today", "oldest"), week.map { it.id })
        assertEquals(5.0, week.sumOf { it.distanceKm.toDouble() }, 0.001)
        assertEquals(200, week.sumOf { it.totalVolumeKg })
    }

    @Test fun adjacentWeeklyBucketsDoNotOverlapAndUseLocalTimeAcrossDst() {
        val rows = listOf(workout("sunday", "2026-10-25T00:30:00Z"),
            workout("monday", "2026-10-26T23:30:00Z"))
        assertEquals(listOf("monday"), rows.workoutsInWeekEnding(today, zone).map { it.id })
        assertEquals(listOf("sunday"), rows.workoutsInWeekEnding(today.minusWeeks(1), zone).map { it.id })
    }

    @Test fun datedLegacyRowsRemainVisibleButInvalidTimestampCannotBecomeCurrentWeek() {
        assertEquals(LocalDate.of(2026, 11, 2),
            workout("legacy", "").copy(dateLabelHu = "2026-11-02 10:20").localWorkoutDate(zone))
        assertEquals(today, workout("local", "2026-11-02T01:00:00").localWorkoutDate(zone))
        assertNull(workout("broken", "invalid").copy(dateLabelHu = "2026-11-02").localWorkoutDate(zone))
    }

    @Test fun malformedCanonicalTimeCannotBeRescuedByItsDatePrefixOrDisplayLabel() {
        val malformed = listOf("2026-11-02T25:00:00", "2026-11-02T01:00:00junk", "2026-11-02broken")
            .mapIndexed { index, value -> workout("invalid-$index", value).copy(dateLabelHu = "2026. nov. 2.") }
        malformed.forEach { assertNull(it.savedStartIso, it.localWorkoutDate(zone)) }
        assertTrue(malformed.workoutsInWeekEnding(today, zone).isEmpty())
        assertEquals(today, workout("space-time", "2026-11-02 01:00:00").localWorkoutDate(zone))
    }

}
