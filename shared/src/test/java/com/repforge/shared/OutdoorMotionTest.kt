package com.repforge.shared

import org.junit.Assert.*
import org.junit.Test

class OutdoorMotionTest {
    @Test fun consecutiveSlowSamplesStopThenTwoMovingSamplesResume() {
        val pause = MotionPause()
        for (t in 0L..9000L step 3000L) assertFalse(pause.sample(t, 6.0, 0.1))
        assertTrue(pause.sample(12000, 6.0, 0.2))
        assertTrue(pause.sample(15000, 6.0, 0.6))
        assertTrue(pause.sample(18000, 6.0, 1.3))
        assertFalse(pause.sample(21000, 6.0, 1.3))
    }

    @Test fun poorAccuracyMissingSpeedAndGapsResetEvidence() {
        val pause = MotionPause()
        for (t in listOf(0L, 6000L, 17000L, 23000L)) assertFalse(pause.sample(t, 5.0, 0.1))
        assertFalse(pause.sample(29000, 40.0, 0.1))
        assertFalse(pause.sample(35000, 6.0, 0.1))
        assertFalse(pause.sample(41000, 6.0, Double.NaN))
        assertFalse(pause.sample(47000, 6.0, 0.1))
    }

    @Test fun boundaryIsInterpolatedOnceAndNextLapIsNotCumulative() {
        val laps = KilometerLaps()
        assertFalse(laps.update(990.0, 297000))
        assertTrue(laps.update(1010.0, 303000))
        assertEquals("1 km · 5:00 /km", laps.latest)
        assertFalse(laps.update(1010.0, 303000))
        assertFalse(laps.update(100.0, 100000))
        assertTrue(laps.update(2000.0, 660000))
        assertEquals("2 km · 6:00 /km", laps.latest)
    }

    @Test fun handoffDoesNotReplayAnAlreadyCompletedKilometre() {
        val laps = KilometerLaps(1980.0, 920000)
        assertFalse(laps.update(0.0, 0))
        assertTrue(laps.update(21.0, 10000))
        assertEquals("2 km", laps.latest)
    }
}
