package com.repforge.app.wear

import android.content.Context
import com.google.android.gms.wearable.Wearable
import org.json.JSONObject

internal fun wearHandoffReplyMatches(start: WearMeasurementStart?, expiresAt: Long, now: Long, data: JSONObject,
    phoneNode: String, replyNode: String): Boolean =
    phoneNode.isNotBlank() && phoneNode == replyNode && start != null && expiresAt >= now &&
        data.optBoolean("active") && start.matches(data.optString("workoutId"), data.optLong("revision"))

/** Visible phone-start handoff only; messages never start sensors from a background receiver. */
internal object WearWorkoutHandoff {
    const val REQUEST = "/trainpilot/workout-request"
    const val REPLY = "/trainpilot/workout-reply"
    private const val PREFS = "trainpilot_wear_handoff"

    fun request(context: Context, start: WearMeasurementStart, stillRequested: () -> Boolean) {
        Wearable.getNodeClient(context).connectedNodes.addOnSuccessListener { nodes ->
            val phone = nodes.singleOrNull() ?: return@addOnSuccessListener
            if (!stillRequested()) return@addOnSuccessListener
            val now = System.currentTimeMillis()
            val saved = context.getSharedPreferences(PREFS, 0).edit()
                .putString("workoutId", start.workoutId).putLong("minimumRevision", start.minimumRevision)
                .putString("phoneNode", phone.id).putLong("expiresAt", now + 15_000L).commit()
            if (!saved) return@addOnSuccessListener
            val payload = JSONObject().put("workoutId", start.workoutId).put("minimumRevision", start.minimumRevision)
                .put("sentAt", now).toString().toByteArray(Charsets.UTF_8)
            Wearable.getMessageClient(context).sendMessage(phone.id, REQUEST, payload)
        }
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, 0).edit().clear().apply()
    }

    fun accept(context: Context, source: String, raw: String): Boolean {
        val prefs = context.getSharedPreferences(PREFS, 0)
        val start = WearMeasurementStart.parse(prefs.getString("workoutId", null),
            prefs.getLong("minimumRevision", 0).toString()) ?: return false
        val data = try { JSONObject(raw) } catch (_: Exception) { return false }
        if (!wearHandoffReplyMatches(start, prefs.getLong("expiresAt", 0), System.currentTimeMillis(), data,
                prefs.getString("phoneNode", "").orEmpty(), source)) return false
        val workout = WorkoutSnapshotStore.save(context, raw)
        WearHealthService.syncPause(context)
        return start.matches(workout?.workoutId, workout?.revision ?: 0L)
    }
}

/** Only the visible, explicitly requested and matching phone launch may request takeover. */
internal fun wearRemoteOwnershipMayRequest(requested: Boolean, sent: Boolean, visible: Boolean,
    start: WearMeasurementStart?, current: WearWorkout?): Boolean =
    requested && !sent && visible && start != null && current != null &&
        start.matches(current.workoutId, current.revision) && current.ownershipProtocol193 == 1 &&
        current.timerOwner == "phone" && !WearOwnership193.pending(current)
