package com.repforge.app.wear

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** FIXES 185/A: 5 s heart-rate batching only in a phone-requested start window, restored exactly once. */
class WearStartBatchingBoostTest {
    private var now = 5_000_000L
    private val started = 1_700_000_000_000L

    private fun boost(maxMs: Long = WEAR_START_BATCHING_MAX_MS) = WearStartBatchingBoost(maxMs, clock = { now })

    @Test fun onlyABackgroundStartWithASupportedModeAsksForTheOverride() {
        assertTrue(wearStartBatchingWanted(backgroundStart = true, modeSupported = true))
        assertFalse(wearStartBatchingWanted(backgroundStart = true, modeSupported = false))
        assertFalse(wearStartBatchingWanted(backgroundStart = false, modeSupported = true))
        assertFalse(wearStartBatchingWanted(backgroundStart = false, modeSupported = false))
    }

    @Test fun windowIsBoundedToNinetySeconds() {
        assertTrue(WEAR_START_BATCHING_MAX_MS <= 90_000L)
        assertEquals(WEAR_START_BATCHING_MAX_MS, boost(maxMs = 10 * 60_000L).maxMs)
        assertEquals(1L, boost(maxMs = 0L).maxMs)
    }

    @Test fun withoutArmNothingIsEverRestored() {
        val window = boost()
        assertFalse(window.isArmed())
        assertFalse(window.onPersist(started))
        assertFalse(window.onPersist(started + 1_000L))
        now += 10 * WEAR_START_BATCHING_MAX_MS
        assertFalse(window.onPersist(started + 2_000L))
        assertFalse(window.cancel())
    }

    @Test fun firstNewerSampleRestoresExactlyOnce() {
        val window = boost()
        window.arm(sampleAtStart = started)
        assertTrue(window.isArmed())
        assertTrue(window.onPersist(started + 900L))
        assertFalse(window.isArmed())
        // Later samples (and the expired bound) never ask for a second restore or a re-enable.
        assertFalse(window.onPersist(started + 1_900L))
        assertFalse(window.onPersist(started + 60_000L))
        now += 2 * WEAR_START_BATCHING_MAX_MS
        assertFalse(window.onPersist(started + 120_000L))
    }

    @Test fun sampleNotNewerThanTheStartKeepsTheWindow() {
        val window = boost()
        window.arm(sampleAtStart = started)
        // A stored sample from before the start (recovered recording) is not a fresh one.
        assertFalse(window.onPersist(started))
        assertFalse(window.onPersist(started - 5_000L))
        assertFalse(window.onPersist(0L))
        assertTrue(window.isArmed())
        assertTrue(window.onPersist(started + 1L))
    }

    @Test fun expiredBoundRestoresOnceEvenWithoutANewSample() {
        val window = boost()
        window.arm(sampleAtStart = started)
        now += WEAR_START_BATCHING_MAX_MS - 1L
        assertFalse(window.onPersist(started))
        now += 1L
        assertTrue(window.onPersist(started))
        assertFalse(window.onPersist(started))
        assertFalse(window.onPersist(started + 1_000L))
    }

    @Test fun cancelledWindowNeverRestores() {
        val window = boost()
        window.arm(sampleAtStart = started)
        assertTrue(window.cancel())
        assertFalse(window.isArmed())
        assertFalse(window.onPersist(started + 1_000L))
        now += 2 * WEAR_START_BATCHING_MAX_MS
        assertFalse(window.onPersist(started + 2_000L))
        assertFalse(window.cancel())
    }

    @Test fun reArmUsesTheNewBaselineAndWindowWithoutStacking() {
        val window = boost()
        window.arm(sampleAtStart = started)
        now += 60_000L
        window.arm(sampleAtStart = started + 10_000L)
        // The old baseline and the old deadline no longer apply.
        assertFalse(window.onPersist(started + 5_000L))
        now += 60_000L
        assertFalse(window.onPersist(started + 10_000L))
        assertTrue(window.onPersist(started + 10_001L))
        // One arm, one restore: no stacked second answer.
        assertFalse(window.onPersist(started + 20_000L))
        now += 2 * WEAR_START_BATCHING_MAX_MS
        assertFalse(window.onPersist(started + 30_000L))
    }

    @Test fun reArmAfterAFinishedWindowWorksAgain() {
        val window = boost()
        window.arm(sampleAtStart = started)
        assertTrue(window.onPersist(started + 1_000L))
        window.arm(sampleAtStart = started + 1_000L)
        assertFalse(window.onPersist(started + 1_000L))
        assertTrue(window.onPersist(started + 2_000L))
        assertFalse(window.onPersist(started + 3_000L))
    }

    @Test fun zeroOrNegativeBaselineWaitsForARealSample() {
        val fresh = boost()
        fresh.arm(sampleAtStart = 0L)
        assertFalse(fresh.onPersist(0L))
        assertFalse(fresh.onPersist(-1L))
        assertTrue(fresh.onPersist(started))

        val corrupt = boost()
        corrupt.arm(sampleAtStart = -50_000L)
        // A negative stored value is "no sample yet": 0 or a negative value is no fresh sample either.
        assertFalse(corrupt.onPersist(-10_000L))
        assertFalse(corrupt.onPersist(0L))
        assertTrue(corrupt.isArmed())
        assertTrue(corrupt.onPersist(started))
        assertFalse(corrupt.onPersist(started + 1_000L))
    }
}
