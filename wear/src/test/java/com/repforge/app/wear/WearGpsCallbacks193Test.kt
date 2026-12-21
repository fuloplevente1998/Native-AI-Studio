package com.repforge.app.wear

import android.location.Location
import android.location.LocationManager
import com.repforge.shared.GpsRouteSampler193
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WearGpsCallbacks193Test {
    private val gate = Any()
    private val callbacks = WearGpsCallbacks193(gate)

    @After fun close() = callbacks.close()

    private fun drain() {
        val done = CountDownLatch(1)
        callbacks.execute { done.countDown() }
        assertTrue(done.await(5, TimeUnit.SECONDS))
    }

    @Test fun pollingAndDurableWriterUseTheSameNonCallerThread() {
        val caller = Thread.currentThread()
        val poll = AtomicReference<Thread>()
        val write = AtomicReference<Thread>()
        val ready = CountDownLatch(1)
        val sampler = GpsRouteSampler193 { write.set(Thread.currentThread()) }
        val listener = callbacks.bind({ sampler.add(0.0, 0.0, 4.0, 1000L, 2000L, 1.0) }, {})
        callbacks.startPolling {
            poll.set(Thread.currentThread())
            callbacks.stopPolling()
            ready.countDown()
        }
        assertTrue(ready.await(5, TimeUnit.SECONDS))
        callbacks.execute { listener.onLocationChanged(Location(LocationManager.GPS_PROVIDER)) }
        drain()
        assertEquals(1, sampler.pointCount())
        assertNotSame(caller, write.get())
        assertSame(poll.get(), write.get())
    }

    @Test fun queuedFixAndProviderChangeCannotCrossIntoResumedSet() {
        val fixes = AtomicInteger()
        val stops = AtomicInteger()
        val fix = Location(LocationManager.GPS_PROVIDER)
        synchronized(gate) {
            val old = callbacks.bind({ fixes.incrementAndGet() }, { stops.incrementAndGet() })
            callbacks.execute {
                old.onLocationChanged(fix)
                old.onProviderDisabled(LocationManager.GPS_PROVIDER)
            }
            assertSame(old, callbacks.detach())
            val resumed = callbacks.bind({ fixes.incrementAndGet() }, { stops.incrementAndGet() })
            callbacks.execute {
                resumed.onLocationChanged(fix)
                resumed.onProviderDisabled(LocationManager.NETWORK_PROVIDER)
            }
        }
        drain()
        assertEquals(1, fixes.get())
        assertEquals(0, stops.get())
    }

    @Test fun freezeWaitsForAdmittedWriteAndPreventsFurtherAppends() {
        val writing = CountDownLatch(1)
        val release = CountDownLatch(1)
        val attempting = CountDownLatch(1)
        val finished = CountDownLatch(1)
        val committed = AtomicInteger()
        val sealedCount = AtomicInteger(-1)
        val fix = Location(LocationManager.GPS_PROVIDER)
        val listener = callbacks.bind({
            writing.countDown()
            if (release.await(5, TimeUnit.SECONDS)) committed.incrementAndGet()
        }, {})
        callbacks.execute { listener.onLocationChanged(fix) }
        assertTrue(writing.await(5, TimeUnit.SECONDS))
        val freeze = Thread {
            attempting.countDown()
            callbacks.detach()
            sealedCount.set(committed.get())
            finished.countDown()
        }
        freeze.start()
        try {
            assertTrue(attempting.await(5, TimeUnit.SECONDS))
            assertEquals(1L, finished.count)
        } finally {
            release.countDown()
        }
        assertTrue(finished.await(5, TimeUnit.SECONDS))
        callbacks.execute { listener.onLocationChanged(fix) }
        drain()
        assertEquals(1, sealedCount.get())
        assertEquals(1, committed.get())
    }

    @Test fun replacingPollCannotRunAnEarlierSessionAfterRestart() {
        val oldCalled = AtomicBoolean()
        val restarted = CountDownLatch(1)
        synchronized(gate) {
            callbacks.startPolling { oldCalled.set(true) }
            callbacks.startPolling {
                callbacks.stopPolling()
                restarted.countDown()
            }
        }
        assertTrue(restarted.await(5, TimeUnit.SECONDS))
        drain()
        assertFalse(oldCalled.get())
    }

    @Test fun shutdownInvalidatesQueuedPollAndOldListener() {
        val called = AtomicBoolean()
        val fix = Location(LocationManager.GPS_PROVIDER)
        synchronized(gate) {
            val listener = callbacks.bind({ called.set(true) }, { called.set(true) })
            callbacks.startPolling { called.set(true) }
            callbacks.close()
            listener.onLocationChanged(fix)
            listener.onProviderDisabled(LocationManager.GPS_PROVIDER)
        }
        assertFalse(called.get())
    }

    @Test fun motionPauseKeepsWatchListeningButNeverBridgesTheStop() {
        val sampler = GpsRouteSampler193 { }
        val motion = com.repforge.shared.MotionPause()
        fun fix(ms: Long, speed: Double, longitude: Double): Boolean {
            if (motion.pauseRoute(sampler, ms, 4.0, speed)) return false
            return sampler.add(0.0, longitude, 4.0, ms, ms + 100000L, speed)
        }
        assertTrue(fix(0, 1.4, 0.0))
        assertTrue(fix(4000, 1.4, 0.00005))
        val before = sampler.distanceMeters()
        for (ms in 8000L..20000L step 4000L) assertFalse(fix(ms, 0.0, 0.00005))
        assertTrue(motion.stopped)
        assertFalse(fix(24000, 1.5, 0.00010))
        assertTrue(fix(28000, 1.5, 0.00015))
        assertEquals(2, sampler.segmentCount())
        assertEquals(before, sampler.distanceMeters(), 0.001)
        assertTrue(fix(32000, 1.5, 0.00020))
        assertTrue(sampler.distanceMeters() > before)
    }
}
