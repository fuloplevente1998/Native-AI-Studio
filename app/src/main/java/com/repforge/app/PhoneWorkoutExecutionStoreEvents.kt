package com.repforge.app

import android.content.ContentValues
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * Recorded-event reads and acknowledgement for [PhoneWorkoutExecutionStore], split out under
 * docs/REFACTOR_PLAN.md (SourceSizeGuard). Bodies are unchanged; the extension form keeps the
 * same receiver monitor for @Synchronized, and callers stay in this package.
 */

@Synchronized
@Throws(JSONException::class)
internal fun PhoneWorkoutExecutionStore.pendingEvents(workoutId: String, generation: Long, afterSequence: Long): JSONArray {
    if (afterSequence < 0L) throw IllegalArgumentException("invalidEventCursor")
    val events = JSONArray()
    readableDatabase.rawQuery(
        "SELECT seq, event FROM recordings WHERE workout_id=? AND generation=? AND imported=0 AND seq>? ORDER BY seq LIMIT 128",
        arrayOf(workoutId, generation.toString(), afterSequence.toString())
    ).use { c ->
        while (c.moveToNext()) {
            events.put(JSONObject(c.getString(1)).put("sequence", c.getLong(0)))
        }
    }
    return events
}

/** Called only after the UI has durably saved its draft and last-applied sequence together. */
@Synchronized
internal fun PhoneWorkoutExecutionStore.acknowledgeEvents(workoutId: String, generation: Long, throughSequence: Long): Boolean {
    val db = writableDatabase
    db.beginTransaction()
    try {
        db.rawQuery(
            "SELECT seq FROM recordings WHERE seq=? AND workout_id=? AND generation=?",
            arrayOf(throughSequence.toString(), workoutId, generation.toString())
        ).use { c ->
            if (!c.moveToFirst()) return false
        }
        val values = ContentValues().apply { put("imported", 1) }
        db.update(
            "recordings",
            values,
            "workout_id=? AND generation=? AND seq<=?",
            arrayOf(workoutId, generation.toString(), throughSequence.toString())
        )
        db.setTransactionSuccessful()
        return true
    } finally {
        db.endTransaction()
    }
}
