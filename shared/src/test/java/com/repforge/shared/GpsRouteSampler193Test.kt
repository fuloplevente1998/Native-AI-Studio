package com.repforge.shared

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

class GpsRouteSampler193Test {
    private val saved = mutableListOf<JSONObject>()
    private var storageAvailable = true
    private val sampler = GpsRouteSampler193 { point ->
        if (!storageAvailable) throw IOException("storage unavailable")
        saved.add(point)
    }

    private fun add(time: Long, lon: Double, accuracy: Double = 4.0, epoch: Long = time + 1_000_000L) =
        sampler.add(0.0, lon, accuracy, time, epoch, Double.NaN)

    @Test fun outOfOrderOrDuplicateFixDoesNotMoveTheAnchor() {
        assertTrue(add(1_000, 0.0))
        assertFalse(add(1_000, 0.00005))
        assertFalse(add(900, 0.00005))
        assertFalse(add(2_000, 0.00005, epoch = 1_000_999))
        assertTrue(add(4_000, 0.0001))
        assertEquals(2, sampler.pointCount())
        assertEquals(listOf(1, 1), saved.map { it.getInt("segment") })
        assertEquals(11.12, sampler.distanceMeters(), 0.01)
    }

    @Test fun longSignalGapStartsNewSegmentWithoutInventingDistance() {
        assertTrue(add(0, 0.0))
        assertTrue(add(30_000, 0.0001))
        val before = sampler.distanceMeters()
        assertTrue(add(60_001, 0.2))
        assertEquals(listOf(1, 1, 2), saved.map { it.getInt("segment") })
        assertEquals(before, sampler.distanceMeters(), 0.0)
        assertFalse(sampler.partial())
    }

    @Test fun poorAccuracyAndImpossibleSpeedBreakTheLine() {
        assertTrue(add(0, 0.0))
        assertFalse(add(1_000, 0.0001, accuracy = 35.1))
        assertTrue(add(2_000, 0.0002))
        assertFalse(add(3_000, 0.1))
        assertTrue(add(4_000, 0.0003))
        assertEquals(listOf(1, 2, 3), saved.map { it.getInt("segment") })
        assertEquals(0.0, sampler.distanceMeters(), 0.0)
    }

    @Test fun failedWriteCannotAdvanceDistanceOrBridgeTheMissingFix() {
        assertTrue(add(0, 0.0))
        storageAvailable = false
        assertThrows(IOException::class.java) { add(4_000, 0.0001) }
        assertTrue(sampler.partial())
        assertEquals(1, sampler.pointCount())
        assertEquals(0.0, sampler.distanceMeters(), 0.0)
        storageAvailable = true
        assertTrue(add(8_000, 0.0002))
        assertEquals(listOf(1, 2), saved.map { it.getInt("segment") })
        assertEquals(0.0, sampler.distanceMeters(), 0.0)
        assertTrue(sampler.partial())
    }
}
