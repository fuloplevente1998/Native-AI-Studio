package com.repforge.app.wear

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** #510 kiegészítés: the first heart-rate sample reaches the phone without waiting for the 5 s throttle. */
class WearLivePublishGateTest {
    private val start = 100_000L

    /** Gate after the "starting" -> "active" publishes of a fresh recording without samples. */
    private fun activeGate(workoutId: String = "w"): WearLivePublishGate = WearLivePublishGate().apply {
        assertTrue(shouldPublish(workoutId, "starting", 0L, start))
        assertTrue(shouldPublish(workoutId, "active", 0L, start + 200L))
    }

    @Test fun pureDecisionKeepsThrottleForOrdinaryUpdates() {
        assertFalse(wearLivePublishDue(stateChanged = false, firstSampleNow = false, elapsedSinceLastMs = 4999L))
        assertTrue(wearLivePublishDue(stateChanged = false, firstSampleNow = false, elapsedSinceLastMs = WEAR_LIVE_PUBLISH_INTERVAL_MS))
        assertTrue(wearLivePublishDue(stateChanged = true, firstSampleNow = false, elapsedSinceLastMs = 0L))
        assertTrue(wearLivePublishDue(stateChanged = false, firstSampleNow = true, elapsedSinceLastMs = 0L))
    }

    @Test fun ordinarySameStateUpdatesInsideFiveSecondsAreThrottled() {
        val gate = activeGate()
        // Availability callbacks and ownership renewals persist with an unchanged state and no sample.
        assertFalse(gate.shouldPublish("w", "active", 0L, start + 1_000L))
        assertFalse(gate.shouldPublish("w", "active", 0L, start + 5_100L))
    }

    @Test fun firstHeartRateSamplePublishesImmediatelyInsideTheWindow() {
        val gate = activeGate()
        assertFalse(gate.shouldPublish("w", "active", 0L, start + 600L))
        assertTrue(gate.shouldPublish("w", "active", 1_700_000_000_000L, start + 900L))
    }

    @Test fun secondSampleWaitsForTheThrottle() {
        val gate = activeGate()
        assertTrue(gate.shouldPublish("w", "active", 1_700_000_000_000L, start + 900L))
        assertFalse(gate.shouldPublish("w", "active", 1_700_000_001_000L, start + 1_900L))
        assertFalse(gate.shouldPublish("w", "active", 1_700_000_004_000L, start + 5_800L))
        assertTrue(gate.shouldPublish("w", "active", 1_700_000_005_000L, start + 5_900L))
        assertFalse(gate.shouldPublish("w", "active", 1_700_000_006_000L, start + 6_900L))
    }

    @Test fun newWorkoutReArmsTheImmediatePublish() {
        val gate = activeGate("w1")
        assertTrue(gate.shouldPublish("w1", "active", 1_700_000_000_000L, start + 900L))
        // Same service instance, next recording: the id change publishes and re-arms from its own baseline.
        assertTrue(gate.shouldPublish("w2", "active", 0L, start + 1_500L))
        assertFalse(gate.shouldPublish("w2", "active", 0L, start + 2_000L))
        assertTrue(gate.shouldPublish("w2", "active", 1_700_000_010_000L, start + 2_500L))
        assertFalse(gate.shouldPublish("w2", "active", 1_700_000_011_000L, start + 3_500L))
    }

    @Test fun reconnectOrRecreatedServiceReArmsFromTheStoredSample() {
        val old = 1_700_000_000_000L
        val gate = activeGate()
        assertTrue(gate.shouldPublish("w", "active", old, start + 900L))
        assertTrue(gate.shouldPublish("w", "reconnecting", old, start + 1_200L))
        assertTrue(gate.shouldPublish("w", "active", old, start + 3_000L))
        // The restored old sample is not new evidence; the first sample after reconnect is.
        assertFalse(gate.shouldPublish("w", "active", old, start + 3_500L))
        assertTrue(gate.shouldPublish("w", "active", old + 9_000L, start + 4_000L))

        // A recreated service keeps the stored summary (old lastSampleAt) but gets a fresh gate.
        val recreated = WearLivePublishGate()
        assertTrue(recreated.shouldPublish("w", "active", old, start))
        assertFalse(recreated.shouldPublish("w", "active", old, start + 500L))
        assertTrue(recreated.shouldPublish("w", "active", old + 1_000L, start + 1_000L))
        assertFalse(recreated.shouldPublish("w", "active", old + 2_000L, start + 2_000L))
    }

    @Test fun stateChangeStillPublishesImmediately() {
        val gate = activeGate()
        assertTrue(gate.shouldPublish("w", "paused", 0L, start + 300L))
        assertTrue(gate.shouldPublish("w", "active", 0L, start + 400L))
        assertTrue(gate.shouldPublish("w", "ending", 0L, start + 500L))
    }

    @Test fun fiveSecondsElapsedStillPublishes() {
        val gate = activeGate()
        assertFalse(gate.shouldPublish("w", "active", 0L, start + 5_199L))
        assertTrue(gate.shouldPublish("w", "active", 0L, start + 5_200L))
        assertFalse(gate.shouldPublish("w", "active", 0L, start + 6_000L))
        assertTrue(gate.shouldPublish("w", "active", 0L, start + 10_200L))
    }
}
