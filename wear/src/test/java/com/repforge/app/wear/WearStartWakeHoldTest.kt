package com.repforge.app.wear

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** FIXES 184/A: the phone-requested start keeps the CPU awake only briefly and always lets go. */
class WearStartWakeHoldTest {
    /** Models a non-reference-counted PARTIAL_WAKE_LOCK: a repeated acquire re-arms, one release ends it. */
    private class FakeLock : WearStartWakeLock {
        var held = false
        val acquires = mutableListOf<Long>()
        var releases = 0
        var acquireError: Exception? = null
        var releaseError: Exception? = null
        override val isHeld: Boolean get() = held
        override fun acquire(timeoutMs: Long) {
            acquireError?.let { throw it }
            acquires += timeoutMs
            held = true
        }
        override fun release() {
            releaseError?.let { throw it }
            releases++
            held = false
        }
    }

    private var now = 1_000_000L
    private val lock = FakeLock()
    private val logs = mutableListOf<String>()
    private var created = 0

    private fun hold(timeoutMs: Long = WEAR_START_WAKE_MAX_MS, create: () -> WearStartWakeLock? = { created++; lock }) =
        WearStartWakeHold(timeoutMs, clock = { now }, log = { logs += it }, createLock = create)

    @Test fun timeoutIsBoundedToTwentyFiveSeconds() {
        assertTrue(WEAR_START_WAKE_MAX_MS <= 25_000L)
        val wake = hold(timeoutMs = 10 * 60_000L)
        assertEquals(WEAR_START_WAKE_MAX_MS, wake.timeoutMs)
        assertTrue(wake.holdForRequest())
        assertEquals(listOf(WEAR_START_WAKE_MAX_MS), lock.acquires)
    }

    @Test fun idleWorkNeverCreatesOrAcquiresTheLock() {
        val wake = hold()
        assertFalse(wake.isHeld())
        assertFalse(wake.sample(1_700_000_000_000L))
        assertFalse(wake.releaseRequest("disabled"))
        assertFalse(wake.releaseService(1L, "finish"))
        assertEquals(0, created)
        assertTrue(lock.acquires.isEmpty())
    }

    @Test fun repeatedRequestReArmsTheSameTimeoutInsteadOfStacking() {
        val wake = hold()
        assertTrue(wake.holdForRequest())
        now += 10_000L
        assertTrue(wake.holdForRequest())
        assertEquals(1, created)
        assertEquals(listOf(WEAR_START_WAKE_MAX_MS, WEAR_START_WAKE_MAX_MS), lock.acquires)
        // Re-armed from the second request: still held 20 s later, gone at its own 25 s bound.
        now += 20_000L
        assertTrue(wake.isHeld())
        now += 5_000L
        assertFalse(wake.isHeld())
        // Single non-counted lock: one release (here at the expiry) leaves nothing held.
        assertFalse(lock.held)
        assertEquals(1, lock.releases)
    }

    @Test fun firstHeartRateSampleAfterTheServiceStartReleases() {
        val wake = hold()
        assertTrue(wake.holdForRequest())
        val token = wake.holdForService(sampleAtStart = 1_700_000_000_000L)
        assertTrue(token > 0L)
        // A stored sample from before the start (recovered recording) is not the first new sample.
        assertFalse(wake.sample(1_700_000_000_000L))
        assertFalse(wake.sample(0L))
        assertTrue(wake.isHeld())
        assertTrue(wake.sample(1_700_000_000_900L))
        assertFalse(wake.isHeld())
        assertFalse(lock.held)
        assertEquals(1, lock.releases)
        assertFalse(wake.sample(1_700_000_001_900L))
        assertEquals(1, lock.releases)
    }

    @Test fun freshRecordingWithoutStoredSampleReleasesOnItsFirstSample() {
        val wake = hold()
        wake.holdForService(sampleAtStart = 0L)
        assertFalse(wake.sample(0L))
        assertTrue(wake.sample(1_700_000_000_000L))
        assertFalse(lock.held)
    }

    @Test fun requestThatWillNotStartReleasesItsHold() {
        val wake = hold()
        assertTrue(wake.holdForRequest())
        assertTrue(wake.releaseRequest("disabled"))
        assertFalse(wake.isHeld())
        assertFalse(lock.held)
    }

    @Test fun repeatedRequestDuringServiceStartReArmsButCannotReleaseIt() {
        val wake = hold()
        val token = wake.holdForService(sampleAtStart = 0L)
        assertTrue(wake.holdForRequest())
        assertEquals(2, lock.acquires.size)
        // drain's no-start exits (refresh/duplicate) must not cut the running start window.
        assertFalse(wake.releaseRequest("refresh"))
        assertTrue(lock.held)
        assertTrue(wake.releaseService(token, "finish"))
        assertFalse(lock.held)
    }

    @Test fun terminalServicePathsReleaseOnlyTheirOwnWindow() {
        val wake = hold()
        val first = wake.holdForService(sampleAtStart = 0L)
        assertFalse(wake.releaseService(0L, "destroy"))
        assertFalse(wake.releaseService(first + 1L, "destroy"))
        assertTrue(lock.held)
        assertTrue(wake.releaseService(first, "fail"))
        assertFalse(lock.held)
        // A newer request after that service: the old instance's late onDestroy leaves it alone.
        assertTrue(wake.holdForRequest())
        assertFalse(wake.releaseService(first, "destroy"))
        assertTrue(lock.held)
        // A newer service start supersedes the older token as well.
        val second = wake.holdForService(sampleAtStart = 0L)
        assertFalse(wake.releaseService(first, "end"))
        assertTrue(wake.releaseService(second, "end"))
        assertFalse(lock.held)
    }

    @Test fun doubleReleaseIsHarmless() {
        val wake = hold()
        val token = wake.holdForService(sampleAtStart = 0L)
        assertTrue(wake.releaseService(token, "finish"))
        assertFalse(wake.releaseService(token, "destroy"))
        assertFalse(wake.releaseRequest("disabled"))
        assertFalse(wake.sample(1_700_000_000_000L))
        assertEquals(1, lock.releases)
        assertFalse(lock.held)
    }

    @Test fun expiredServiceWindowDoesNotOutliveItsTimeout() {
        val wake = hold()
        wake.holdForService(sampleAtStart = 0L)
        now += WEAR_START_WAKE_MAX_MS
        assertFalse(wake.isHeld())
        assertTrue(logs.contains("release timeout"))
        // A later request is its own window again, releasable by its no-start exit.
        assertTrue(wake.holdForRequest())
        assertTrue(wake.releaseRequest("notStartable"))
        assertFalse(lock.held)
    }

    @Test fun acquireAndReleaseFailuresAreSwallowedAndLogged() {
        lock.acquireError = SecurityException("no wake lock")
        val wake = hold()
        assertFalse(wake.holdForRequest())
        assertEquals(0L, wake.holdForService(sampleAtStart = 0L))
        assertFalse(wake.isHeld())
        assertTrue(logs.contains("acquireFailed SecurityException"))

        lock.acquireError = null
        assertTrue(wake.holdForRequest())
        lock.releaseError = RuntimeException("binder")
        assertTrue(wake.releaseRequest("disabled"))
        assertFalse(wake.isHeld())
        assertTrue(logs.contains("releaseFailed RuntimeException"))
    }

    @Test fun missingOrFailingLockFactoryNeverThrows() {
        val throwing = hold(create = { throw IllegalStateException("no power service") })
        assertFalse(throwing.holdForRequest())
        assertEquals(0L, throwing.holdForService(sampleAtStart = 0L))
        assertTrue(logs.contains("createFailed IllegalStateException"))

        val missing = hold(create = { null })
        assertFalse(missing.holdForRequest())
        assertFalse(missing.isHeld())
        assertTrue(logs.contains("unavailable"))
    }
}
