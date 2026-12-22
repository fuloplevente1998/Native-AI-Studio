package com.example.ui.viewmodel

import com.example.model.SubScreen
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.util.UUID

internal fun TrainPilotViewModel.buildCanonicalSessionJsonFromState(state: TrainPilotUiState): JSONObject {
    val wId = state.activeWorkoutId.ifBlank { UUID.randomUUID().toString() }
    val startedMs = if (state.workoutStartedEpochMs > 0L) state.workoutStartedEpochMs else System.currentTimeMillis()
    val startedIso = Instant.ofEpochMilli(startedMs).toString()
    val workoutExs = state.activeWorkoutExercises
    val currentEx = workoutExs.getOrNull(state.activeExerciseIndex)
    val allSetsMap = state.activeSetsByExerciseId.toMutableMap()
    if (currentEx != null) {
        allSetsMap[currentEx.id] = state.activeSets
    }

    val exercisesArray = JSONArray()
    workoutExs.forEachIndexed { exIdx, exItem ->
        val setsForEx = allSetsMap[exItem.id] ?: buildDefaultSetsForExercise(exItem)
        val setsArray = JSONArray()
        setsForEx.forEachIndexed { idx, s ->
            setsArray.put(JSONObject().apply {
                put("setId", s.id.ifBlank { "${exItem.id}_set_${s.setNumber}" })
                put("set", idx + 1)
                put("setNumber", s.setNumber)
                put("weight", s.weightKg.toDouble())
                put("reps", s.reps.toString())
                put("done", s.completed)
                if (s.actualRirProvided) put("actualRir", s.rir)
                put("leftSec", s.leftSec)
                put("rightSec", s.rightSec)
                put("leftRecorded", s.leftRecorded)
                put("rightRecorded", s.rightRecorded)
            })
        }
        exercisesArray.put(JSONObject().apply {
            put("id", exItem.id)
            put("exerciseId", exItem.id)
            put("name", exItem.nameHu)
            put("nameHu", exItem.nameHu)
            put("nameEn", exItem.nameEn)
            put("loadType", exItem.loadType.ifBlank { if (exItem.defaultWeightKg <= 0f) "bodyweight" else "weight" })
            put("repUnit", exItem.repUnit.ifBlank { when {
                exItem.id == "outdoor_run_ex" && state.outdoorGpsEnabled -> "km"
                exItem.isBilateral -> "mp/oldal"
                exItem.isTimed -> "sec"
                else -> "reps"
            } })
            put("measurementType", exItem.measurementType.ifBlank { when {
                exItem.id == "outdoor_run_ex" && state.outdoorGpsEnabled -> "distance"
                exItem.isBilateral -> "bilateral_time"
                exItem.isTimed -> "time"
                else -> "reps"
            } })
            put("orderIndex", exIdx)
            put("sets", setsArray)
        })
    }

    val title = state.activeWorkoutTitleHu.ifBlank { DEFAULT_SESSION_TITLE }
    return JSONObject().apply {
        put("schema", 1)
        put("active", state.isWorkoutSessionActive)
        put("id", wId)
        put("workoutId", wId)
        put("workoutKey", wId)
        put("syncId", wId)
        put("started", startedIso)
        put("startedEpochMs", startedMs)
        put("activeIntervals", JSONArray().put(JSONObject().put("start", startedIso).put("end", JSONObject.NULL)))
        put("programId", if (state.activeWorkoutSubScreen == SubScreen.ACTIVE_OUTDOOR_GPS) "outdoor" else state.editingProgramId.ifBlank { "program_custom" })
        put("programName", title)
        put("dayId", "session")
        put("dayName", title)
        put("workout", title)
        put("currentExercise", state.activeExerciseIndex.coerceAtLeast(0))
        put("timerOwner", if (state.phoneControlsWorkout) "phone" else "watch")
        put("originDevice", "phone")
        put("workoutPaused", false)
        if (state.activeWorkoutSubScreen == SubScreen.ACTIVE_OUTDOOR_GPS) {
            put("studioGpsKey", state.outdoorRouteKey)
            put("studioIndoor", !state.outdoorGpsEnabled)
        }
        put("restSeconds", state.defaultRestSec)
        put("restEndAt", if (state.restTimerRunning && state.restTimerEndEpochMs > 0L) state.restTimerEndEpochMs else 0L)
        put("exercises", exercisesArray)
    }
}
