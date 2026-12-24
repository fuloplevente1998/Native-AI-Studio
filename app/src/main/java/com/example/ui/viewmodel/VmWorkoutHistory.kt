package com.example.ui.viewmodel

import com.example.model.ExerciseItem
import com.example.model.ExerciseSetItem
import com.example.model.LoggedWorkoutEntry
import org.json.JSONObject
import kotlin.math.roundToInt

internal fun mapLoggedWorkout(
    detail: com.repforge.app.data.db.WorkoutHistoryWithDetails,
    exercisesMap: Map<String, ExerciseItem>
): LoggedWorkoutEntry {
    val w = detail.workout
    val external = if (w.originDevice == "external")
        runCatching { JSONObject(w.rawJson).optJSONObject("externalWorkout359") }.getOrNull() else null
    val exerciseNames = detail.exercises.joinToString(", ") { exWithSets ->
        val ex = exWithSets.exercise
        ex.nameHu.ifBlank { exercisesMap[ex.exerciseId]?.nameHu.orEmpty() }.ifBlank { "Gyakorlat" }
    }
    val allSets = detail.exercises.flatMap { it.sets }
    val completedDbSets = allSets.filter { it.done }
    val isOutdoor = detail.exercises.any {
        val ex = it.exercise
        ex.measurementType == "distance" || ex.repUnit == "km"
    } || runCatching { JSONObject(w.rawJson).has(com.repforge.app.NativeGpsMeasurement.FIELD) }.getOrDefault(false)
    // Long pauses are already excluded from the canonical Room duration.
    val elapsedSec = w.durationSeconds.coerceAtLeast(0)
    val realDurationMin = if (elapsedSec > 0) (elapsedSec + 59) / 60 else 0
    val realWorkLabel = if (elapsedSec > 0) String.format("%02d:%02d", elapsedSec / 60, elapsedSec % 60) else "—"
    val mappedDetails = detail.exercises.map { exWithSets ->
        val ex = exWithSets.exercise
        val exName = ex.nameHu.ifBlank { exercisesMap[ex.exerciseId]?.nameHu.orEmpty() }.ifBlank { "Gyakorlat" }
        val mappedSets = exWithSets.sets.mapIndexed { sIdx, sEntity ->
            ExerciseSetItem(
                setNumber = if (sEntity.setNumber > 0) sEntity.setNumber else (sIdx + 1),
                weightKg = (sEntity.weight ?: 0.0).toFloat(),
                reps = sEntity.reps.toIntOrNull() ?: 0,
                rir = sEntity.actualRir ?: 2, actualRirProvided = sEntity.actualRir != null,
                completed = sEntity.done,
                distanceMeters = sEntity.distanceMeters
            )
        }
        com.example.model.LoggedExerciseDetail(
            nameHu = exName,
            summaryPrescription = if (isOutdoor || ex.measurementType == "distance") "Kültéri aktivitás" else "${mappedSets.count { it.completed }}/${mappedSets.size} sorozat",
            sets = mappedSets,
            measurementType = ex.measurementType,
            repUnit = ex.repUnit
        )
    }
    return LoggedWorkoutEntry(
        id = w.id,
        dateLabelHu = com.example.model.localStartLabel(w.started),
        titleHu = w.programName.ifBlank { w.dayName }.ifBlank { "Edzés" },
        programId = w.programId, dayId = if (w.quickWorkout) "" else w.dayId,
        dayName = if (w.quickWorkout) "" else w.dayName,
        scheduleId = w.scheduleId.orEmpty(),
        durationMinutes = realDurationMin,
        workTimeLabel = if (w.originDevice == "external") "—" else realWorkLabel,
        restTimeLabel = "—",
        totalSets = if (w.completedSetsCount > 0) w.completedSetsCount else completedDbSets.size,
        totalVolumeKg = if (w.totalVolumeKg > 0.0) w.totalVolumeKg.roundToInt() else completedDbSets.sumOf { (it.weight ?: 0.0) * (it.reps.toDoubleOrNull() ?: 0.0) }.roundToInt(),
        summaryExercisesHu = if (isOutdoor) w.programName.ifBlank { "Kültéri aktivitás" } else exerciseNames.ifBlank { "Rögzített gyakorlatok" },
        hasPr = w.hasPr226,
        prRecordsJson = w.prRecordsJson226,
        isOutdoorRun = isOutdoor,
        routeKeys = detail.exercises.flatMap { it.sets }.flatMap {
            listOfNotNull(it.gpsRouteKey163, it.gpsRouteKey193)
        }.filter(String::isNotBlank).distinct(),
        sourceWatch = com.repforge.app.NativeSavedWearHealth.read(w) != null, sourceHealthConnect = !w.health240Json.isNullOrBlank(),
        distanceKm = (completedDbSets.sumOf { it.distanceMeters ?: 0.0 } / 1000.0).toFloat(),
        paceLabel = completedDbSets.sumOf { it.distanceMeters ?: 0.0 }.takeIf { it > 0 && elapsedSec > 0 }?.let { meters ->
            val secondsPerKm = (elapsedSec / (meters / 1000.0)).toInt()
            "%d:%02d /km".format(secondsPerKm / 60, secondsPerKm % 60)
        } ?: "—",
        originDevice = w.originDevice,
        externalSource = external?.optString("source")?.takeIf { it.isNotBlank() },
        externalProvider = external?.optString("provider")?.takeIf { it.isNotBlank() },
        externalUserTitle = if (w.originDevice == "external") runCatching {
            com.repforge.app.NativeJournalEditor.savedTitle(JSONObject(w.rawJson)) }.getOrNull()?.takeIf { it.isNotBlank() } else null,
        savedStartIso = w.started,
        savedFinishIso = w.finished,
        photoCount = detail.photos.size,
        exerciseDetails = mappedDetails
    )
}
