package com.repforge.app

import com.repforge.app.PhoneWorkoutExecutionStore.Companion.anchorManual
import com.repforge.app.PhoneWorkoutExecutionStore.Companion.blocked
import com.repforge.app.PhoneWorkoutExecutionStore.Companion.current
import com.repforge.app.PhoneWorkoutExecutionStore.Companion.findSet
import com.repforge.app.PhoneWorkoutExecutionStore.Companion.save
import android.content.ContentValues
import com.repforge.shared.IntervalTimeline193
import kotlin.math.floor
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * Timer/GPS/stopwatch checkpoints and manual-work start for [PhoneWorkoutExecutionStore],
 * split out under docs/REFACTOR_PLAN.md (SourceSizeGuard). Bodies are unchanged; the companion
 * helpers they use are imported from the companion (current/save/blocked already internal,
 * findSet/anchorManual widened for this), and the member helper retireIntervalPlan was widened
 * to internal. @Synchronized keeps locking on the receiver instance.
 */

/** Cumulative checkpoints stay in the snapshot; only completed sets create journal events. */
@Synchronized
@Throws(JSONException::class)
internal fun PhoneWorkoutExecutionStore.checkpointTimer(timer: JSONObject, monotonic: Long): Boolean {
    val db = writableDatabase
    db.beginTransaction()
    try {
        val frame = current(db)
        if (frame == null ||
            !frame.optBoolean("active") ||
            frame.optString("workoutId") != timer.optString("workoutId") ||
            frame.optLong("generation") != timer.optLong("generation")
        ) {
            return false
        }
        val retired = frame.optJSONArray("retiredTimers188")
        if (retired != null) {
            for (r in 0 until retired.length()) {
                if (retired.getString(r) == timer.optString("key")) return false
            }
        }
        val ledger = timer.getJSONObject("ledger")
        val logs = frame.optJSONObject("timeLogs162") ?: JSONObject()
        val key = PhoneWorkoutRecording.id(timer, "key")
        val previous = logs.optJSONObject(key)
        val local = PhoneOwnershipResume193.localLog(timer, ledger)
        if (previous != null && (
            local.getLong("positionMs") < previous.getLong("positionMs") ||
                local.getLong("workMs") < previous.getLong("workMs") ||
                local.getLong("restMs") < previous.getLong("restMs") ||
                local.getLong("pausedMs") < previous.getLong("pausedMs")
            )
        ) {
            return false
        }
        val log = JSONObject(local.toString())
            .put("key", key)
            .put("phase", timer.optString("phase"))
            .put("interrupted", timer.optBoolean("interrupted"))
            .put("stopped", timer.optBoolean("stopped"))
        logs.put(key, log)
        frame.put("timeLogs162", logs).put("latestTimer162", timer)
        timer.optJSONObject("remoteRestProof367")?.let { frame.put("remoteRest367", JSONObject(it.toString())) }
        val restPlan = frame.optJSONObject("transition")?.optJSONObject("plan")
        if (restPlan?.optString("key") == key && timer.has("restOverridesMs367")) {
            IntervalTimeline193.readRestOverrides(timer)
            restPlan.put("restOverridesMs367", JSONObject(timer.getJSONObject("restOverridesMs367").toString()))
        }
        if (frame.optInt("nativeEditorProjection") == 1 && timer.optBoolean("restOnly") &&
            restPlan != null && restPlan.optString("key") == key && restPlan.optBoolean("restOnly")) {
            val rows = timer.getJSONArray("steps")
            val priorRows = restPlan.getJSONArray("steps")
            check(rows.length() == 1 && priorRows.length() == 1 && rows.getJSONObject(0).optString("exerciseId") == priorRows.getJSONObject(0).optString("exerciseId") &&
                rows.getJSONObject(0).optString("setId") == priorRows.getJSONObject(0).optString("setId")) { "Rest target changed" }
            val rest = rows.getJSONObject(0).getInt("rest")
            check(rest in 0..3600)
            restPlan.put("steps", JSONArray(rows.toString())).put("rest", rest)
        }
        val beforeUndo188 = JSONObject(frame.toString())
        val changes = JSONArray()
        val rows = timer.getJSONArray("steps")
        val parts = ledger.getJSONArray("steps")
        if (timer.optBoolean("autoAdvance") && !timer.optBoolean("restOnly")) {
            for (i in 0 until timer.optInt("completed")) {
                val row = rows.getJSONObject(i)
                val part = parts.getJSONObject(i)
                val set = findSet(frame, row) ?: throw IllegalArgumentException("timerTargetRemoved")
                if (!set.getBoolean("done")) {
                    val before = JSONObject().put("reps", set.opt("reps"))
                    val reps = floor(
                        row.optDouble("baseSeconds", 0.0) +
                            (part.getLong("workMs") + if (frame.optInt("nativeEditorProjection") == 1) 0L else part.getLong("restMs")) / 1000.0
                    ).toLong().toString()
                    set.put("done", true).put("reps", reps)
                    changes.put(
                        JSONObject()
                            .put("exerciseId", row.getString("exerciseId"))
                            .put("setId", row.getString("setId"))
                            .put("values", JSONObject().put("done", true).put("reps", reps))
                            .put("before", before)
                    )
                }
            }
        }
        if (changes.length() > 0) {
            frame.put("executionRevision", PhoneWorkoutRecording.advance(frame.getLong("executionRevision")))
            val event = JSONObject()
                .put("kind", "timedSets")
                .put("workoutId", frame.getString("workoutId"))
                .put("generation", frame.getLong("generation"))
                .put("executionRevision", frame.getLong("executionRevision"))
                .put("key", key)
                .put("changes", changes)
            val row = ContentValues().apply {
                put("command_id", "timer:$key:${timer.getInt("completed")}")
                put("workout_id", frame.getString("workoutId"))
                put("generation", frame.getLong("generation"))
                put("fingerprint", event.toString())
                put("event", event.toString())
            }
            db.insertOrThrow("recordings", null, row)
            val lastChange = changes.getJSONObject(changes.length() - 1)
            frame.put(
                "lastRecord188",
                WorkoutUndo188.capture(beforeUndo188, frame, lastChange, "timer:$key:${timer.getInt("completed")}")
            )
        }
        if (frame.optInt("nativeEditorProjection") == 1 && !timer.optBoolean("restOnly") &&
            (timer.optBoolean("stopped") || timer.optBoolean("interrupted") ||
                (!timer.optBoolean("autoAdvance") && timer.optString("phase") == "complete"))) {
            val from = if (timer.optBoolean("autoAdvance")) timer.optInt("completed") else 0
            for (i in from until rows.length()) {
                val row = rows.getJSONObject(i); val part = parts.getJSONObject(i)
                val set = findSet(frame, row) ?: throw IllegalArgumentException("timerTargetRemoved")
                if (!set.optBoolean("done") && part.getLong("workMs") > 0L) {
                    set.put("reps", floor(row.optDouble("baseSeconds", 0.0) + part.getLong("workMs") / 1000.0).toLong().toString())
                }
            }
        }
        // A finished single-set timer has no automatic completion event to reconcile.
        // Retire its plan so the user's manual OK/restart can use the existing command path.
        if (frame.optInt("nativeEditorProjection") == 1 && !timer.optBoolean("restOnly") &&
            !timer.optBoolean("autoAdvance") && timer.optString("phase") == "complete") {
            retireIntervalPlan(frame, key)
        }
        if (timer.optBoolean("autoAdvance")) {
            val step = rows.getJSONObject(timer.optInt("stepIndex"))
            val exercises = frame.getJSONArray("exercises")
            for (e in 0 until exercises.length()) {
                if (findSet(JSONObject().put("exercises", JSONArray().put(exercises.getJSONObject(e))), step) != null) {
                    var selected = e
                    if ("complete" == timer.optString("phase") && e + 1 < exercises.length()) {
                        selected = e + 1
                    }
                    frame.put("currentExercise", selected)
                    break
                }
            }
        }
        if ("complete" == timer.optString("phase") && !timer.optBoolean("stopped")) {
            anchorManual(frame, monotonic)
        }
        save(db, frame)
        db.setTransactionSuccessful()
        return changes.length() > 0
    } finally {
        db.endTransaction()
    }
}

@Synchronized
@Throws(JSONException::class)
internal fun PhoneWorkoutExecutionStore.beginManualWork(workoutId: String, generation: Long, monotonic: Long) {
    val db = writableDatabase
    db.beginTransaction()
    try {
        val frame = current(db)
        if (frame != null &&
            frame.optBoolean("active") &&
            workoutId == frame.optString("workoutId") &&
            generation == frame.optLong("generation")
        ) {
            if (frame.optJSONObject("transition") != null &&
                "paused" == frame.getJSONObject("transition").optString("state")
            ) {
                return
            }
            val timer = frame.optJSONObject("latestTimer162")
            if (timer != null &&
                !timer.optBoolean("stopped") &&
                !timer.optBoolean("interrupted") &&
                "complete" != timer.optString("phase")
            ) {
                return
            }
            anchorManual(frame, monotonic)
            save(db, frame)
            db.setTransactionSuccessful()
        }
    } finally {
        db.endTransaction()
    }
}

/** Native GPS summaries are recoverable metadata; only an explicit command completes a set. */
@Synchronized
internal fun PhoneWorkoutExecutionStore.checkpointGps(status: JSONObject): Boolean {
    val db = writableDatabase
    db.beginTransaction()
    try {
        val frame = current(db) ?: return false
        if (blocked(db) || commandsSuspended() || !frame.optBoolean("active") || frame.optString("timerOwner") != "phone") return false
        if (!NativeGpsMeasurement.capture(frame, status)) return false
        save(db, frame)
        db.setTransactionSuccessful()
        return true
    } finally { db.endTransaction() }
}

/** Controller checkpoints never complete a measured set or advance its command revision. */
@Synchronized
internal fun PhoneWorkoutExecutionStore.checkpointStopwatch(workoutId: String, generation: Long, monotonic: Long, pause: Boolean = false): Boolean {
    val db = writableDatabase
    db.beginTransaction()
    try {
        val frame = current(db) ?: return false
        if (blocked(db) || !frame.optBoolean("active") || frame.optString("timerOwner") != "phone" ||
            workoutId != frame.optString("workoutId") || generation != frame.optLong("generation") ||
            frame.optJSONObject(NativeSetStopwatch.FIELD)?.optBoolean("running") != true) return false
        if (pause || frame.optBoolean("workoutPaused")) NativeSetStopwatch.pause(frame, monotonic)
        else NativeSetStopwatch.checkpoint(frame, monotonic)
        save(db, frame)
        db.setTransactionSuccessful()
        return NativeSetStopwatch.running(frame.getJSONObject(NativeSetStopwatch.FIELD))
    } finally { db.endTransaction() }
}
