package com.repforge.app

import com.repforge.app.PhoneWorkoutExecutionStore.Companion.blocked
import com.repforge.app.PhoneWorkoutExecutionStore.Companion.current
import com.repforge.app.PhoneWorkoutExecutionStore.Companion.pending
import com.repforge.app.PhoneWorkoutExecutionStore.Companion.save
import org.json.JSONException

/**
 * Lifecycle operations for [PhoneWorkoutExecutionStore] (restore gate, close, discard), split
 * out under docs/REFACTOR_PLAN.md (SourceSizeGuard). Bodies are unchanged; the companion helpers
 * they use (current/save/blocked/pending) were widened from private to internal for this, the
 * same import pattern as the R8 splits. @Synchronized keeps locking on the receiver instance.
 */

@Synchronized
internal fun PhoneWorkoutExecutionStore.restoreBlocked(): Boolean = blocked(readableDatabase)

@Synchronized
internal fun PhoneWorkoutExecutionStore.setRestoreBlocked(value: Boolean) {
    writableDatabase.execSQL(
        "INSERT OR REPLACE INTO flags(name,value) VALUES('restore',?)",
        arrayOf<Any>(if (value) 1 else 0)
    )
}

@Synchronized
@Throws(JSONException::class)
internal fun PhoneWorkoutExecutionStore.closeExecution(workoutId: String, generation: Long, expectedRevision: Long): Boolean {
    return endExecution(workoutId, generation, expectedRevision, false)
}

/** Explicit confirmed discard may abandon pending events; ordinary close still requires reconciliation. */
@Synchronized
@Throws(JSONException::class)
internal fun PhoneWorkoutExecutionStore.discardExecution(workoutId: String, generation: Long, expectedRevision: Long): Boolean {
    return endExecution(workoutId, generation, expectedRevision, true)
}

@Throws(JSONException::class)
private fun PhoneWorkoutExecutionStore.endExecution(
    workoutId: String,
    generation: Long,
    expectedRevision: Long,
    discard: Boolean
): Boolean {
    val db = writableDatabase
    db.beginTransaction()
    try {
        val frame = current(db)
        if (blocked(db) ||
            frame == null ||
            workoutId != frame.getString("workoutId") ||
            generation != frame.getLong("generation") ||
            expectedRevision != frame.getLong("executionRevision") ||
            (!discard && pending(db, workoutId, generation))
        ) {
            return false
        }
        if (frame.getBoolean("active")) {
            frame.put("active", false).put("executionRevision", PhoneWorkoutRecording.advance(expectedRevision))
            save(db, frame)
        }
        db.setTransactionSuccessful()
        return true
    } finally {
        db.endTransaction()
    }
}
