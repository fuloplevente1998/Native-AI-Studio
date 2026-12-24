package com.example

import com.example.model.AppLanguage
import com.example.model.LoggedExerciseDetail
import com.example.model.LoggedWorkoutEntry
import com.example.model.PrRecordEntry
import com.example.model.localStartLabel
import com.example.ui.screens.loggedPrRecords
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.ZoneId
import java.util.TimeZone

/** Saved history: UTC starts read as device-local time, and fixed labels follow the app language. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SavedHistoryDisplayRegressionTest {
    private val budapest = ZoneId.of("Europe/Budapest")

    @Test fun storedInstantsAreShownInLocalTime() {
        assertEquals("2026-11-02 00:30", localStartLabel("2026-11-01T23:30:00Z", budapest))
        assertEquals("2026-07-01 12:15", localStartLabel("2026-07-01T10:15:00Z", budapest))
        assertEquals("2026-11-01 10:00", localStartLabel("2026-11-01T11:00:00+02:00", budapest))
        assertEquals("2026-11-01 10:00", localStartLabel("2026-11-01 10:00", budapest))
        assertEquals("2026-11-01", localStartLabel("2026-11-01", budapest))
    }

    @Test fun storedHungarianLabelsFollowTheSelectedLanguage() {
        fun record(type: String) = PrRecordEntry("id", "Evezés", type, "2026-11-01", "—", "60 kg")
        assertEquals("Weight record", record("Súlyrekord").localizedTypeLabel(AppLanguage.EN))
        assertEquals("Wiederholungsrekord", record("Ismétlésrekord").localizedTypeLabel(AppLanguage.DE))
        assertEquals("Record de distanță", record("Távolságrekord").localizedTypeLabel(AppLanguage.RO))
        assertEquals("Súlyrekord", record("Súlyrekord").localizedTypeLabel(AppLanguage.HU))
        val outdoor = LoggedExerciseDetail("Kültéri futás", "Kültéri aktivitás", emptyList())
        assertEquals("Outdoor activity", outdoor.localizedSummaryPrescription(AppLanguage.EN))
        assertEquals("Kültéri aktivitás", outdoor.localizedSummaryPrescription(AppLanguage.HU))
        assertEquals("Outdoor-Aktivität", LoggedWorkoutEntry(id = "out", titleHu = "x",
            summaryExercisesHu = "Kültéri aktivitás").localizedSummaryExercises(AppLanguage.DE))
    }

    @Test fun personalRecordsUseTheLocalDayOfTheWorkout() {
        val previous = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone(budapest))
        try {
            val records = loggedPrRecords(listOf(LoggedWorkoutEntry(id = "late", titleHu = "Late",
                savedStartIso = "2026-11-01T23:30:00Z",
                prRecordsJson = """[{"exerciseName":"Evezés","kind":"maxWeight","value":"60 kg"}]""")))
            assertEquals("2026-11-02", records.single().dateLabel)
        } finally {
            TimeZone.setDefault(previous)
        }
    }
}
