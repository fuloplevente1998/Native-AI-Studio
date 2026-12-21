package com.repforge.app.ui.journal

import com.repforge.app.GpsRouteStore
import com.repforge.shared.GpsRouteLedger193
import com.repforge.shared.GpsRoutePacket193
import com.repforge.shared.KilometerLaps
import java.io.File

/** Reopen the private tracks on demand. No coordinates or derived copy survive route deletion. */
internal object RecordedKilometers {
    data class Fix(val lat: Double, val lon: Double, val elapsed: Long, val epoch: Long)

    fun read(directory: File, keys: List<String>): List<String>? {
        if (keys.isEmpty()) return null
        val parts = mutableListOf<List<Fix>>()
        for (key in keys.distinct()) {
            if (key.startsWith("wear193:")) {
                val view = GpsRouteLedger193.open(directory).view(key)
                if (view.optBoolean("partial", true) || view.optInt("pointCount") <= 0) return null
                val sections = view.getJSONArray("segments")
                for (i in 0 until sections.length()) {
                    val points = sections.getJSONObject(i).getJSONArray("points")
                    parts.add(List(points.length()) { j ->
                        val p = points.getJSONObject(j)
                        Fix(p.getDouble("latitude"), p.getDouble("longitude"),
                            p.getLong("elapsedMillis"), p.getLong("epochMillis"))
                    })
                }
            } else {
                val track = GpsRouteStore(directory).read(key)
                if (track.partial || track.pointCount == 0) return null
                for (section in track.segments) parts.add(section.points.map {
                    Fix(it.latitude, it.longitude, it.elapsedMillis, it.epochMillis)
                })
            }
        }
        return calculate(parts)
    }

    // Wall time orders devices only. Each elapsed clock belongs to its own segment.
    fun calculate(parts: List<List<Fix>>): List<String>? {
        if (parts.isEmpty() || parts.any { it.isEmpty() }) return null
        val laps = KilometerLaps()
        val rows = mutableListOf<String>()
        var meters = 0.0
        var ms = 0L
        var lastEpoch = 0L
        for (segment in parts.sortedBy { it.first().epoch }) {
            if (segment.first().epoch < lastEpoch) return null
            for (i in 1 until segment.size) {
                val a = segment[i - 1]
                val b = segment[i]
                val delta = b.elapsed - a.elapsed
                val distance = GpsRoutePacket193.distance(a.lat, a.lon, b.lat, b.lon)
                if (delta !in 1L..30000L || b.epoch <= a.epoch ||
                    !distance.isFinite() || distance > delta * 0.020) return null
                ms += delta
                meters += distance
                if (laps.update(meters, ms)) rows.add(laps.latest)
            }
            lastEpoch = segment.last().epoch
        }
        return rows
    }
}
