package com.repforge.app.wear

import org.junit.Assert.*
import org.junit.Test

class WearPulseZonesTest {
    @Test fun requiresFreshValueAndPersonalLimit() {
        assertNull(liveZone(WearWorkoutPulse(142, false), "180"))
        assertNull(liveZone(WearWorkoutPulse(142, true), ""))
        assertNull(liveZone(WearWorkoutPulse(null, true), "180"))
        assertNull(liveZone(WearWorkoutPulse(142, true), "79"))
        assertNull(liveZone(WearWorkoutPulse(142, true), "251"))
        assertEquals(listOf(0, 1, 2, 3, 4, 5), listOf(99, 100, 120, 140, 160, 180).map {
            liveZone(WearWorkoutPulse(it, true), "200")
        })
    }
}
