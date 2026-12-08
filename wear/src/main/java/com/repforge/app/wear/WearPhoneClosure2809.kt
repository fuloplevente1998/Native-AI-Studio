package com.repforge.app.wear

import com.repforge.shared.WorkoutOwnership193
import org.json.JSONObject

/**
 * 2809: phone closures the watch must apply even when the Data Layer skipped a state.
 *
 * The Data Layer keeps only the newest item per path, so a terminal snapshot of workout X can be
 * replaced by a later state (another workout, or its terminal) before the watch sees it. Before
 * 2809 an epoch-fenced phone mirror of X then stayed on the watch forever: every later snapshot
 * was "stale" for it, the phone could not discard it (it no longer had X), and each time the
 * watch app was opened (for example after an update) it looked like a workout started by itself.
 */
internal object WearPhoneClosure2809 {
    /**
     * A phone-owned mirror is superseded when the phone's canonical store (one monotonic revision
     * counter for all workouts) has moved past it to a state that is not this workout. The phone
     * holds exactly one current snapshot, so this workout is no longer active there. Watch-owned
     * workouts, pending handoffs and durable local control intents are never dropped this way.
     */
    fun mirrorSuperseded(current: WearWorkout, incoming: JSONObject): Boolean =
        current.workoutId.isNotBlank() && incoming.optString("workoutId") != current.workoutId &&
            current.timerOwner == "phone" && current.automation?.owner != "watch" &&
            current.revision > 0L && incoming.optLong("revision", 0L) > current.revision &&
            !WearOwnership193.pending(current) && current.controlIntent367 == null && current.resumeIntent193 == null &&
            !incomingProvablyOlder510(current, incoming)

    /**
     * #510 (device report: a new phone workout was tombstoned as `mirrorSuperseded`): a state that
     * provably belongs to the time before this mirror started never supersedes it, whatever its
     * revision (a reset phone counter makes old replays look newer). Active: its own `started`
     * precedes the mirror's. Inactive (a terminal has no `started`): the phone saved it (`syncedAt`,
     * phone clock) before the mirror started. A missing or unparsable instant proves nothing and
     * keeps the 2809 rule unchanged; the caller separately ignores closed (tombstoned) IDs.
     */
    fun incomingProvablyOlder510(current: WearWorkout, incoming: JSONObject): Boolean {
        val mirrorStart = instant510(current.started) ?: return false
        if (!incoming.optBoolean("active", true)) return incoming.optLong("syncedAt", 0L) in 1L until mirrorStart
        val incomingStart = instant510(incoming.optString("started")) ?: return false
        return incomingStart < mirrorStart
    }

    /**
     * #510: a phone-owned mirror left behind (for example after a pause, app close and discard) is
     * replaced by an explicit, active, phone-owned new workout that provably started later, even
     * when the phone's revision is not higher (a reset phone counter or a mirror revision raised by
     * the watch's own merges). The newer-signal is the workout's `started` instant: the phone writes
     * it once at start (phone `NativeWorkoutSession`) and never rewrites it; `syncedAt`
     * (phone clock, written on every phone save) must not precede it. No epoch/transfer, intent,
     * pending handoff or watch automation on either side; the caller checks the durable outbox and
     * the tombstone of the new ID.
     */
    fun mirrorStartedBefore510(current: WearWorkout, incoming: JSONObject): Boolean {
        val incomingId = incoming.optString("workoutId")
        if (current.workoutId.isBlank() || incomingId.isBlank() || incomingId == current.workoutId) return false
        if (current.timerOwner != "phone" || current.automation?.owner == "watch" || current.revision <= 0L ||
            WearOwnership193.pending(current) || current.controlIntent367 != null || current.resumeIntent193 != null) return false
        if (!incoming.has("active") || !incoming.optBoolean("active", false) || incoming.optString("timerOwner") != "phone" ||
            incoming.optJSONObject("automation")?.optString("owner") == "watch" || incoming.optLong("ownerEpoch193") != 0L ||
            incoming.has("handoff193") || incoming.has("resumeIntent193") || incoming.has("controlIntent367")) return false
        val oldStart = instant510(current.started) ?: return false
        val newStart = instant510(incoming.optString("started")) ?: return false
        val syncedAt = incoming.optLong("syncedAt")
        return newStart > oldStart && syncedAt >= newStart
    }

    /** Only the phone's own UTC form (`Instant.toString()`, ends in Z); offsets prove nothing on every runtime. */
    private fun instant510(value: String): Long? =
        if (!value.endsWith("Z")) null else runCatching { java.time.Instant.parse(value).toEpochMilli() }.getOrNull()

    /** The explicit, confirmed phone discard of exactly this workout (the phone tombstoned it). */
    fun phoneDiscard(current: WearWorkout?, terminal: JSONObject): Boolean =
        current != null && WorkoutOwnership193.phoneDiscardTargets(terminal, current.workoutId)

    /**
     * The watch's acknowledgement, sent through the durable outbox. The phone already holds the
     * tombstone, so it answers with the existing "discarded" receipt and never re-applies it.
     */
    fun acknowledgement(current: WearWorkout, commandId: String, now: Long): JSONObject = JSONObject()
        .put("schema", 1).put("commandId", commandId).put("workoutId", current.workoutId)
        .put("baseRevision", current.revision).put("watchSequence", current.localSequence)
        .put("action", "discardWorkout").put("confirmed", true)
        .put(WorkoutOwnership193.PHONE_DISCARD_2809, true)
        .put("finishedAt", java.time.Instant.ofEpochMilli(now).toString()).put("createdAt", now)
        .put("ownerEpoch193", current.ownerEpoch193)
        .put("finalSnapshot", WorkoutSnapshotStore.encode(current))
}

/**
 * 2809: automatic (non-explicit) recording start. A watch-owned workout is the watch's own state.
 * A phone-owned copy restored from disk after an update/reboot/process start must first be
 * confirmed by the phone's current Data Layer state, which may already have closed it.
 */
internal fun wearMayAutoRecord2809(workout: WearWorkout, phoneStateApplied: Boolean, explicitPhoneStart: Boolean): Boolean =
    workout.timerOwner != "phone" || phoneStateApplied || explicitPhoneStart
