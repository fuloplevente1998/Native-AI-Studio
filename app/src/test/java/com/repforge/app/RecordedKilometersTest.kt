package com.repforge.app

import com.repforge.app.ui.journal.RecordedKilometers
import com.repforge.app.ui.journal.RecordedKilometers.Fix
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class RecordedKilometersTest {
    @get:Rule val folder = TemporaryFolder()

    // At the equator 0.0009 degrees is just over 100 m.
    private fun section(start: Long, elapsed: Long, count: Int, longitude: Double, step: Long) =
        (0..count).map { i -> Fix(0.0, longitude + i * 0.0009, elapsed + i * step, start + i * step) }

    @Test fun clockResetGapAndReversedRouteKeysNeverConnectDifferentDevices() {
        val watch = section(1000, 900000, 6, 0.0, 20000)
        val phone = section(400000, 100, 14, 2.0, 10000)
        val result = RecordedKilometers.calculate(listOf(phone, watch))
        assertEquals(listOf("1 km · 2:39 /km", "2 km · 1:39 /km"), result)
    }

    @Test fun incompleteAndOverlappingDataCannotProduceFalseSplits() {
        val first = section(1000, 10, 10, 0.0, 10000)
        assertNull(RecordedKilometers.calculate(listOf(first, first)))
        assertNull(RecordedKilometers.calculate(listOf(section(1000, 10, 10, 0.0, 31000))))
        assertNull(RecordedKilometers.calculate(listOf(section(1000, 10, 10, 0.0, 1000))))
        assertEquals(emptyList<String>(), RecordedKilometers.calculate(listOf(first.take(10))))
    }

    @Test fun reloadDeduplicatesKeysAndDeletionRemovesTheDerivedList() {
        val dir = folder.newFolder()
        val store = GpsRouteStore(dir)
        val key = "phone|test"
        section(1000, 1000, 11, 0.0, 10000).forEach {
            store.append(key, 1, GpsRouteTrace.Point(it.lat, it.lon, 4.0, it.elapsed, it.epoch))
        }
        val expected = listOf("1 km · 1:39 /km")
        assertEquals(expected, RecordedKilometers.read(dir, listOf(key, key)))
        assertEquals(expected, RecordedKilometers.read(dir, listOf(key)))
        assertNull(RecordedKilometers.read(dir, listOf("missing", key)))
        assertTrue(store.delete(key))
        assertNull(RecordedKilometers.read(dir, listOf(key)))
    }
}
