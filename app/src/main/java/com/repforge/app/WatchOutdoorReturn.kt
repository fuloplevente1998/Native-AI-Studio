package com.repforge.app

import android.content.Context
import com.repforge.shared.GpsRouteLedger193
import com.repforge.shared.GpsRoutePacket193
import com.repforge.shared.OutdoorActivities
import org.json.JSONObject

/** A watch-only quick activity returned to this phone. Never infer a route from a translated title. */
internal object WatchOutdoorReturn {
    data class Target(val workout: String, val epoch: Long, val exercise: String, val set: String) {
        val key get() = GpsRoutePacket193.key(workout, set)
    }

    fun target(frame: JSONObject?): Target? {
        if (frame == null || frame.optString("timerOwner") != "phone" || frame.optInt("ownershipProtocol193") != 1 ||
            !frame.optBoolean("quickWorkout", frame.optString("dayId") == "quick" && frame.optString("programId").isBlank())) return null
        val h = frame.optJSONObject("handoff193") ?: return null
        val epoch = frame.optLong("ownerEpoch193")
        if (epoch <= 0 || h.optLong("epoch") != epoch || h.optString("state") != "committed" ||
            h.optString("source") != "watch" || h.optString("target") != "phone") return null
        val ex = frame.optJSONArray("exercises")?.takeIf { it.length() == 1 }?.optJSONObject(0) ?: return null
        if (ex.optString("id") !in OutdoorActivities.ids || !NativeGpsMeasurement.distance(ex)) return null
        val set = ex.optJSONArray("sets")?.optJSONObject(0)?.optString("setId").orEmpty()
        val id = frame.optString("workoutId")
        if (id.isBlank() || set.isBlank()) return null
        return Target(id, epoch, ex.getString("id"), set)
    }

    data class Measurement(val target: Target, val generation: Long, val seconds: Long, val meters: Double, val points: Int) {
        fun applyTo(history: JSONObject) {
            check(target == WatchOutdoorReturn.target(history) && generation == history.optLong("generation"))
            val set = history.getJSONArray("exercises").getJSONObject(0).getJSONArray("sets").getJSONObject(0)
            set.put("gpsRouteKey193", target.key)
            if (!set.optBoolean("done")) set.put("reps", seconds.toString()).put("done", true)
            if (meters > 0 && set.optString("distanceSource") != "manual")
                set.put("distanceMeters", meters).put("distanceSource", "watch_gps")
        }
    }

    // Only accepted GPS fixes for this session and set can unlock an otherwise empty save.
    // Count elapsed time within continuous segments, never across a pause, reboot or missing chunk.
    fun measure(frame: JSONObject, journal: JSONObject, view: JSONObject): Measurement? {
        val t = target(frame) ?: return null
        if (!NativeWatchHandoffReceipt.confirmed(frame, journal, t.workout, "phone") ||
            NativePhoneReturnInstallation.requiresInstallation(frame) || frame.optLong("generation") <= 0 ||
            target(journal.optJSONObject("snapshot")) != t ||
            view.optString("source") != "watch_gps" || view.optString("key") != t.key) return null
        val segments = view.optJSONArray("segments") ?: return null
        var ms = 0L
        var count = 0
        for (i in 0 until segments.length()) {
            val part = segments.optJSONObject(i) ?: return null
            if (part.optLong("ownerEpoch193", -1) !in 0L until t.epoch) return null
            val points = part.optJSONArray("points") ?: return null
            count += points.length()
            if (points.length() < 2) continue
            val first = points.optJSONObject(0)?.optLong("elapsedMillis", -1L) ?: return null
            val last = points.optJSONObject(points.length() - 1)?.optLong("elapsedMillis", -1L) ?: return null
            if (first < 0 || last <= first || last - first > 86_400_000L) return null
            ms += last - first
        }
        val meters = view.optDouble("distanceMeters", Double.NaN)
        if (count != view.optInt("pointCount") || ms !in 1000L..86_400_000L || meters !in 0.0..2_000_000.0) return null
        return Measurement(t, frame.getLong("generation"), ms / 1000, meters, count)
    }

    fun read(context: Context, frame: JSONObject): Measurement? {
        val t = target(frame) ?: return null
        val ledger = GpsRouteLedger193.open(context.noBackupFilesDir)
        val bindings = ledger.bindings(t.workout)
        if ((0 until bindings.length()).none { i ->
                val row = bindings.getJSONObject(i)
                row.optString("exerciseId") == t.exercise && row.optString("setId") == t.set && row.optString("routeKey") == t.key
            }) return null
        return measure(frame, PhoneOwnership193.journal(context).read(), ledger.view(t.key))
    }
}
