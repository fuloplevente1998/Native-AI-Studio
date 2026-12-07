package com.repforge.shared

import org.json.JSONArray
import org.json.JSONObject

/** Replaced exercises with recordings remain at the end of the canonical rows for saving. */
object WorkoutExerciseQueue {
    const val REMOVED = "removedFromExerciseQueue"

    fun activeCount(rows: JSONArray): Int =
        (0 until rows.length()).firstOrNull { rows.optJSONObject(it)?.optBoolean(REMOVED) == true } ?: rows.length()

    fun recorded(set: JSONObject): Boolean = set.optBoolean("done") ||
        set.optLong("leftSeconds") > 0 || set.optLong("rightSeconds") > 0 || set.optBoolean("leftRecorded") ||
        set.optBoolean("rightRecorded") || set.optDouble("distanceMeters") > 0
}
