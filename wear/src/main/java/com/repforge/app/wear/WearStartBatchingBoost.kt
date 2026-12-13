package com.repforge.app.wear

/** FIXES 185/A: hard upper bound of the start-only 5 s heart-rate batching override. */
internal const val WEAR_START_BATCHING_MAX_MS = 90_000L

/**
 * FIXES 185/A: the 5 s heart-rate batching override is requested only for a phone-requested
 * (background) start, and only when the watch lists the mode as supported. A visible start keeps
 * the default batching (empty override set).
 */
internal fun wearStartBatchingWanted(backgroundStart: Boolean, modeSupported: Boolean): Boolean =
    backgroundStart && modeSupported

/**
 * FIXES 185/A: one-shot start window of the 5 s heart-rate batching override. [arm] records the
 * heart-rate sample time the service started from; [onPersist] answers true exactly once, when a
 * newer sample has been persisted or the bounded window ([maxMs]) has passed, and the caller then
 * returns batching to the default. After that (or [cancel]) it never answers true again until a
 * new [arm]. Pure state: no Android or Health Services calls, so it cannot fail a recording.
 */
internal class WearStartBatchingBoost(
    maxMs: Long = WEAR_START_BATCHING_MAX_MS,
    private val clock: () -> Long,
) {
    val maxMs: Long = maxMs.coerceIn(1L, WEAR_START_BATCHING_MAX_MS)
    private var armed = false
    private var baselineSampleAt = 0L
    private var deadline = 0L

    @Synchronized fun isArmed(): Boolean = armed

    /** A started background exercise with the override: re-arming replaces (never stacks) the window. */
    @Synchronized fun arm(sampleAtStart: Long) {
        armed = true
        // 0 or a negative stored value means "no sample yet": only a real (positive) newer sample counts.
        baselineSampleAt = sampleAtStart.coerceAtLeast(0L)
        deadline = clock() + maxMs
    }

    /** True once: the first persisted sample newer than the start, or the bound has passed. */
    @Synchronized fun onPersist(lastSampleAt: Long): Boolean {
        if (!armed) return false
        if (lastSampleAt <= baselineSampleAt && clock() - deadline < 0L) return false
        clear()
        return true
    }

    /** A terminal path (finish, fail, end, destroy): the exercise ends, nothing to restore. */
    @Synchronized fun cancel(): Boolean {
        val wasArmed = armed
        clear()
        return wasArmed
    }

    private fun clear() {
        armed = false
        baselineSampleAt = 0L
        deadline = 0L
    }
}
