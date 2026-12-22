package com.example

import com.example.ui.viewmodel.mapLoggedWorkout
import com.repforge.app.NativeGpsMeasurement
import com.repforge.app.data.db.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WorkoutHistoryMappingTest {
    private fun entry(seconds: Int, origin: String = "phone", raw: String = "{}"): com.example.model.LoggedWorkoutEntry {
        val start = "2026-02-01T10:00:00Z"
        val end = "2026-02-01T11:00:00Z"
        val workout = WorkoutHistoryEntity(id = "edit-workout", workoutKey = "edit-workout", syncId = "edit-workout",
            started = start, finished = end, startedEpochMs = java.time.Instant.parse(start).toEpochMilli(),
            finishedEpochMs = java.time.Instant.parse(end).toEpochMilli(), durationSeconds = seconds,
            programId = "ab", programName = "Otthoni A/B", dayId = "a", dayName = "A", scheduleId = "",
            quickWorkout = false, originDevice = origin, ownershipProtocol193 = 0, ownerEpoch193 = 0,
            effortFeedback = null, feedbackSkipped = false, feedbackUpdatedAt = 0, totalVolumeKg = 825.0,
            completedSetsCount = 10, totalSetsCount = 10, totalRepsCount = 150, hasPr226 = false,
            prRecordsJson226 = "[]", wearMetricsJson = null, health240Json = null, timeLogs162Json = null,
            activeIntervalsJson = null, editedAt = null, rawJson = raw)
        val exercise = WorkoutHistoryExerciseEntity(rowId = 1, workoutHistoryId = workout.id,
            exerciseId = "goblet", nameHu = "", nameEn = "Goblet squat", loadType = "total",
            repUnit = "ism.", measurementType = "reps", orderIndex = 0, actualRir = null, setRir229 = true)
        val row = WorkoutHistoryExerciseWithSets(exercise, emptyList())
        return mapLoggedWorkout(WorkoutHistoryWithDetails(workout, listOf(row), emptyList()), emptyMap())
    }

    @Test fun canonicalDurationAlreadyExcludesPauses() {
        val rows = listOf(0, 60, 61).map { entry(it, raw = """{"pausedSeconds":120}""") }
        assertEquals(listOf(0, 1, 2), rows.map { it.durationMinutes })
        assertEquals(listOf("—", "01:00", "01:01"), rows.map { it.workTimeLabel })
        assertEquals("Gyakorlat", rows.first().exerciseDetails.single().nameHu)
    }

    @Test fun externalMetadataAndGpsAreReadIndependently() {
        val raw = """{"externalWorkout359":{"source":"watch","provider":"hc"},"${NativeGpsMeasurement.FIELD}":{}}"""
        val row = entry(61, "external", raw)
        assertTrue(row.isOutdoorRun)
        assertEquals("watch", row.externalSource)
        assertEquals("hc", row.externalProvider)
        assertEquals("—", row.workTimeLabel)
        assertNull(entry(61, raw = raw).externalSource)
    }
}
