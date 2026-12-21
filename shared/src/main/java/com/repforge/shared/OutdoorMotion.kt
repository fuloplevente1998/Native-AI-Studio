package com.repforge.shared

/** Only fresh, accurate, consecutive speed samples can change moving time. */
class MotionPause {
    var stopped = false
        private set
    private var since = -1L
    private var last = -1L

    fun sample(ms: Long, accuracy: Double, speed: Double): Boolean {
        if (ms <= last) return stopped
        if (ms - last > 8000) since = -1L
        last = ms
        if (accuracy !in 0.0..15.0 || speed !in 0.0..20.0 ||
            (if (stopped) speed < 0.8 else speed > 0.35)) {
            since = -1L
            return stopped
        }
        if (since < 0) since = ms
        val threshold = if (stopped) 2500L else 12000L
        if (ms - since >= threshold) {
            stopped = !stopped
            since = -1L
        }
        return stopped
    }
}

/** Input is cumulative accepted distance and moving time. Interpolate the boundary, never GPS coordinates. */
class KilometerLaps(private val offsetMeters: Double = 0.0, private val offsetMs: Long = 0) {
    private var previous = offsetMeters
    private var lastTime = offsetMs
    private var boundary = 0L
    private var next = (offsetMeters / 1000).toInt() + 1
    var latest = ""
        private set

    fun update(meters: Double, ms: Long): Boolean {
        val total = offsetMeters + meters
        val time = offsetMs + ms
        if (!total.isFinite() || total <= previous || time < lastTime || total - previous >= 1000) return false
        val crossed = total >= next * 1000.0
        if (crossed) {
            val at = lastTime + ((time - lastTime) * ((next * 1000.0 - previous) / (total - previous))).toLong()
            val seconds = (at - boundary) / 1000
            // A resumed session does not know the preceding full kilometre's timestamp.
            latest = if (boundary == 0L && offsetMeters >= 1000) "$next km"
                else "$next km · ${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')} /km"
            boundary = at
            next++
        }
        previous = total
        lastTime = time
        return crossed
    }
}
