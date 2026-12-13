package com.repforge.app.wear

/** Ordinary live-receipt updates are throttled to protect the data layer and the battery. */
internal const val WEAR_LIVE_PUBLISH_INTERVAL_MS = 5000L

/** Pure publish decision for the urgent live receipt (`WearLiveHealth.publish`). */
internal fun wearLivePublishDue(stateChanged: Boolean, firstSampleNow: Boolean, elapsedSinceLastMs: Long): Boolean =
    stateChanged || firstSampleNow || elapsedSinceLastMs >= WEAR_LIVE_PUBLISH_INTERVAL_MS

/**
 * #510 kiegészítés: the phone shows "watch measurement active" only for a receipt that carries a
 * measured heart-rate sample. The first sample after a new recording, a recreated service or any
 * recorder state change (starting/active/reconnecting/paused) is published at once; later samples
 * keep the 5 s throttle. One gate per service instance, so a recreated service starts re-armed.
 */
internal class WearLivePublishGate {
    private var published = false
    private var lastAt = 0L
    private var lastWorkoutId = ""
    private var lastState = ""
    /** `lastSampleAt` when the gate was armed; null once a newer sample has been published. */
    private var armedSampleAt: Long? = null

    /** Returns true (and records the publish) when the receipt must be sent now. */
    fun shouldPublish(workoutId: String, state: String, lastSampleAt: Long, now: Long): Boolean {
        val sample = lastSampleAt.coerceAtLeast(0L)
        val stateChanged = !published || workoutId != lastWorkoutId || state != lastState
        val firstSampleNow = armedSampleAt?.let { sample > it } == true
        val elapsed = if (published) now - lastAt else Long.MAX_VALUE
        if (!wearLivePublishDue(stateChanged, firstSampleNow, elapsed)) return false
        published = true
        lastAt = now
        lastWorkoutId = workoutId
        lastState = state
        // A new recording/state re-arms from the current sample; a published newer sample disarms.
        armedSampleAt = when {
            stateChanged -> sample
            armedSampleAt?.let { sample > it } == true -> null
            else -> armedSampleAt
        }
        return true
    }
}
