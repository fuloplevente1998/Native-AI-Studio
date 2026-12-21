package com.repforge.app

import android.content.Context
import com.repforge.shared.GpsRouteLedger193
import com.repforge.shared.GpsRoutePacket193
import com.repforge.shared.OutdoorActivities
import org.json.JSONObject
import java.time.Instant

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

    // Separate files and clocks. Never draw or charge distance across a device handoff.
    data class PhonePart(val meters: Double, val seconds: Long, val points: Int, val key: String)

    fun phonePart(frame: JSONObject, live: JSONObject? = null): PhonePart? {
        val t = target(frame) ?: return null
        val b = frame.optJSONObject(NativeGpsMeasurement.FIELD) ?: return null
        if (b.optString("continuedRoute") != t.key || b.optLong("ownerEpoch193") != t.epoch ||
            b.optString("workoutId") != t.workout || b.optLong("generation") != frame.optLong("generation") ||
            b.optString("exerciseId") != t.exercise || b.optString("setId") != t.set) return null
        val key = b.getString("key")
        val c = live?.takeIf { it.optString("measurementId") == b.getString("id") && it.optString("key") == key }
            ?: b.optJSONObject("capture")
        val distance = b.getDouble("baseMeters") + (c?.optDouble("distanceMeters", 0.0) ?: 0.0)
        val time = b.getLong("baseSeconds") + (c?.optLong("elapsedSeconds") ?: 0L)
        if (distance !in 0.0..2_000_000.0 || time !in 0L..86400L) return null
        return PhonePart(distance, time, b.optInt("priorPoints") + (c?.optInt("routeSavedPoints") ?: 0), key)
    }

    data class Measurement(val target: Target, val generation: Long, val seconds: Long, val meters: Double, val points: Int) {
        val timeOnly get() = points == 0

        fun applyTo(history: JSONObject) {
            check(target == WatchOutdoorReturn.target(history) && generation == history.optLong("generation"))
            // The finalizer already saves activeIntervals. Never invent a route or a completed set.
            if (timeOnly) return
            val set = history.getJSONArray("exercises").getJSONObject(0).getJSONArray("sets").getJSONObject(0)
            set.put("gpsRouteKey193", target.key)
            val phone = phonePart(history)
            if (phone != null && phone.points > 0) set.put("gpsRouteKey163", phone.key)
            if (!set.optBoolean("done")) set.put("reps", (seconds + (phone?.seconds ?: 0L)).toString()).put("done", true)
            val totalMeters = meters + (phone?.meters ?: 0.0)
            if (totalMeters > 0 && set.optString("distanceSource") != "manual")
                set.put("distanceMeters", totalMeters).put("distanceSource", if (phone == null) "watch_gps" else "gps")
        }
    }

    // Only accepted GPS fixes can supply route evidence.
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
        val journal = PhoneOwnership193.journal(context).read()
        return route(context, frame, journal, t) ?: timeOnly(frame, journal)
    }

    /** The watch closes its active windows before committing the transfer, even without GPS.
     * Only accept those exact windows in the installed session. Never use reps or wall time alone. */
    fun timeOnly(frame: JSONObject, journal: JSONObject): Measurement? {
        val t = target(frame) ?: return null
        val saved = journal.optJSONObject("snapshot") ?: return null
        if (!NativeWatchHandoffReceipt.confirmed(frame, journal, t.workout, "phone") ||
            NativePhoneReturnInstallation.requiresInstallation(frame) || frame.optLong("generation") <= 0 ||
            target(saved) != t || !saved.optBoolean("workoutPaused") ||
            saved.optString("started") != frame.optString("started")) return null
        val closed = saved.optJSONArray("activeIntervals") ?: return null
        val current = frame.optJSONArray("activeIntervals") ?: return null
        val cutoff = saved.optJSONObject("handoff193")?.optLong("createdAt") ?: return null
        if (cutoff <= 0 || closed.length() == 0 || current.length() < closed.length()) return null
        val finish = Instant.ofEpochMilli(cutoff)
        val seconds = runCatching {
            var previous = Instant.parse(saved.getString("started"))
            for (i in 0 until closed.length()) {
                val row = closed.getJSONObject(i)
                val installed = current.getJSONObject(i)
                val start = Instant.parse(row.getString("start"))
                val end = Instant.parse(row.getString("end"))
                if (start < previous || end < start || end > finish ||
                    start != Instant.parse(installed.getString("start")) ||
                    end != Instant.parse(installed.getString("end"))) return null
                previous = end
            }
            StudioWorkoutSessionPresentation.elapsedSeconds(saved, finish)
        }.getOrNull() ?: return null
        if (seconds !in 1L..86400L) return null
        return Measurement(t, frame.getLong("generation"), seconds, 0.0, 0)
    }

    private fun route(context: Context, frame: JSONObject, journal: JSONObject, t: Target): Measurement? {
        val ledger = GpsRouteLedger193.open(context.noBackupFilesDir)
        val bindings = ledger.bindings(t.workout)
        if ((0 until bindings.length()).none { i ->
                val row = bindings.getJSONObject(i)
                row.optString("exerciseId") == t.exercise && row.optString("setId") == t.set && row.optString("routeKey") == t.key
            }) return null
        return measure(frame, journal, ledger.view(t.key))
    }
}
