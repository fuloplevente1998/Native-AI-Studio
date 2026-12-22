package com.example

import com.repforge.app.ui.workout.mapActiveSnapshot
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ActiveSnapshotMappingTest {
    @Test fun missingFieldsAndLegacySetNumbersKeepStableDefaults() {
        val empty = mapActiveSnapshot(JSONObject(), "w")
        assertTrue(empty.exercises.isEmpty())
        assertFalse(empty.paused)
        assertEquals(0, empty.currentExercise)
        assertEquals("phone", empty.timerOwner)
        assertEquals(0L, empty.ownerEpoch)
        val old = JSONObject("""{"exercises":[{"hu":"Plank","sets":[{"number":3,"gpsRouteKey163":"route"}]}]}""")
        val exercise = mapActiveSnapshot(old, "w").exercises.single()
        assertEquals("Plank", exercise.name)
        assertEquals("w:ex-0:3", exercise.sets.single().setId)
        assertEquals("route", exercise.sets.single().gpsRouteKey)
    }

    @Test fun watchOwnershipAndSelectionSurviveWithArchivedTailExcluded() {
        val frame = JSONObject("""{"workoutPaused":true,"timerOwner":"watch","ownerEpoch193":9,
            "currentExercise":1,"exercises":[{"id":"a"},{"id":"b"},{"removedFromExerciseQueue":true}]}""")
        val rows = mapActiveSnapshot(frame, "w")
        assertTrue(rows.paused)
        assertEquals("watch", rows.timerOwner)
        assertEquals(9L, rows.ownerEpoch)
        assertEquals(2, rows.exercises.size)
        assertEquals("b", rows.exercises[rows.currentExercise].exerciseId)
    }
}
