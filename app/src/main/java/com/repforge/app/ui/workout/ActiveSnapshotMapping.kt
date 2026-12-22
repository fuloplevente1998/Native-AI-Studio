package com.repforge.app.ui.workout

import com.repforge.shared.SetEditorRules212
import com.repforge.shared.WorkoutStatsCalculator
import org.json.JSONArray
import org.json.JSONObject

internal data class ActiveSnapshotRows(
    val paused: Boolean,
    val timerOwner: String,
    val ownerEpoch: Long,
    val currentExercise: Int,
    val exercises: List<ActiveExerciseUiModel>
)

internal fun mapActiveSnapshot(snapshot: JSONObject, workoutId: String): ActiveSnapshotRows {
    val isPaused = snapshot.optBoolean("workoutPaused", false)
    val timerOwner = snapshot.optString("timerOwner", "phone")
    val ownerEpoch = snapshot.optLong("ownerEpoch193", 0L)
    val currentExIdx = snapshot.optInt("currentExercise", 0)

    val exercisesList = ArrayList<ActiveExerciseUiModel>()
    val exArray = snapshot.optJSONArray("exercises") ?: JSONArray()

    for (i in 0 until com.repforge.shared.WorkoutExerciseQueue.activeCount(exArray)) {
        val exObj = exArray.optJSONObject(i) ?: continue
        val repUnit = exObj.optString("repUnit", "ism.")
        val exId = exObj.optString("id", "ex-$i")
        val isBilateral = WorkoutStatsCalculator.isBilateralUnit(repUnit, exId)
        val isTimed = isBilateral || WorkoutStatsCalculator.isTimedUnit(repUnit, exId)

        val setsList = ArrayList<ActiveSetUiModel>()
        val setArray = exObj.optJSONArray("sets") ?: JSONArray()
        for (j in 0 until setArray.length()) {
            val sObj = setArray.optJSONObject(j) ?: continue
            val setNum = sObj.optInt("set", sObj.optInt("number", j + 1))
            val setId = sObj.optString("setId", "$workoutId:$exId:$setNum")
            setsList.add(
                ActiveSetUiModel(
                    setId = setId,
                    setNumber = setNum,
                    reps = sObj.opt("reps")?.toString().orEmpty(),
                    weight = sObj.opt("weight")?.toString().orEmpty(),
                    leftSeconds = sObj.optInt("leftSeconds", 0),
                    rightSeconds = sObj.optInt("rightSeconds", 0),
                    isCompleted = sObj.optBoolean("done", false),
                    actualRir = SetEditorRules212.parseActualRir229(sObj),
                    distanceMeters = sObj.optDouble("distanceMeters", 0.0),
                    gpsRouteKey = sObj.optString("gpsRouteKey193").ifBlank { sObj.optString("gpsRouteKey163") }
                )
            )
        }

        exercisesList.add(
            ActiveExerciseUiModel(
                exerciseId = exId,
                name = exObj.optString("name", exObj.optString("hu", exId)),
                repUnit = repUnit,
                loadType = exObj.optString("loadType", "weight"),
                measurementType = exObj.optString("measurementType", "reps"),
                targetReps = exObj.optString("targetReps", "10"),
                isBilateral = isBilateral,
                isTimed = isTimed,
                sets = setsList,
                exerciseRir = SetEditorRules212.parseActualRir229(exObj),
                setRirEnabled = exObj.optBoolean("setRir229", false)
            )
        )
    }
    return ActiveSnapshotRows(isPaused, timerOwner, ownerEpoch, currentExIdx, exercisesList)
}
