package com.repforge.app.wear

import android.content.Context
import android.os.PowerManager
import android.os.SystemClock

/** Hard upper bound of the measurement-start CPU hold; the OS drops the lock by itself after it. */
internal const val WEAR_START_WAKE_MAX_MS = 25_000L

/** The only wake lock calls the start hold needs (a non-reference-counted PARTIAL_WAKE_LOCK in the app). */
internal interface WearStartWakeLock {
    val isHeld: Boolean
    fun acquire(timeoutMs: Long)
    fun release()
}

/**
 * FIXES 184/A: keeps the CPU (never the screen) awake only in the start window of a phone-requested
 * background measurement, from an accepted fresh request until the first heart-rate sample after the
 * service start, a terminal service path or a decision not to start. One shared hold that is re-armed
 * (never stacked) with a timeout, so it cannot outlive [WEAR_START_WAKE_MAX_MS].
 *
 * A request re-arms a running service start window but never releases it; the service releases only
 * the window it armed (token), so an older service cannot cut a newer request's hold. Thread-safe
 * (listener thread, main looper, service executor); acquire/release failures are logged, never thrown.
 */
internal class WearStartWakeHold(
    timeoutMs: Long = WEAR_START_WAKE_MAX_MS,
    private val clock: () -> Long,
    private val log: (String) -> Unit = {},
    private val createLock: () -> WearStartWakeLock?,
) {
    private enum class Owner { NONE, REQUEST, SERVICE }

    val timeoutMs: Long = timeoutMs.coerceIn(1L, WEAR_START_WAKE_MAX_MS)
    private var lock: WearStartWakeLock? = null
    private var owner = Owner.NONE
    private var token = 0L
    private var deadline = 0L
    private var baselineSampleAt = 0L

    @Synchronized fun isHeld(): Boolean { expire(); return owner != Owner.NONE }

    /** An accepted fresh phone request: arms, or re-arms a running service window without taking it over. */
    @Synchronized fun holdForRequest(): Boolean {
        expire()
        val service = owner == Owner.SERVICE
        if (!arm(if (service) "requestRearm" else "request")) return false
        if (!service) { owner = Owner.REQUEST; token++ }
        return true
    }

    /** A background service start takes the window over; returns its token (0 when no lock is held). */
    @Synchronized fun holdForService(sampleAtStart: Long): Long {
        expire()
        if (!arm("service")) return 0L
        owner = Owner.SERVICE
        token++
        baselineSampleAt = sampleAtStart
        return token
    }

    /** Ends the service window once a heart-rate sample newer than the one at its start is persisted. */
    @Synchronized fun sample(lastSampleAt: Long): Boolean {
        expire()
        if (owner != Owner.SERVICE || lastSampleAt <= baselineSampleAt) return false
        drop("firstSample")
        return true
    }

    /** A request that will not start a recording; a service start window stays untouched. */
    @Synchronized fun releaseRequest(reason: String): Boolean {
        expire()
        if (owner != Owner.REQUEST) return false
        drop(reason)
        return true
    }

    /** A terminal service path releases only the window it armed ([serviceToken]). */
    @Synchronized fun releaseService(serviceToken: Long, reason: String): Boolean {
        expire()
        if (serviceToken == 0L || owner != Owner.SERVICE || token != serviceToken) return false
        drop(reason)
        return true
    }

    private fun arm(reason: String): Boolean {
        val wake = lock ?: try {
            createLock()
        } catch (error: Exception) {
            log("createFailed ${error.javaClass.simpleName}")
            return false
        }
        if (wake == null) { log("unavailable"); return false }
        lock = wake
        try {
            // Non-reference-counted: a repeated acquire re-arms the single timeout instead of stacking.
            wake.acquire(timeoutMs)
        } catch (error: Exception) {
            log("acquireFailed ${error.javaClass.simpleName}")
            drop("acquireFailed")
            return false
        }
        deadline = clock() + timeoutMs
        log("hold $reason")
        return true
    }

    /** The OS timeout has already dropped the lock; forget the window so a stale owner cannot linger. */
    private fun expire() {
        if (owner != Owner.NONE && clock() - deadline >= 0L) drop("timeout")
    }

    private fun drop(reason: String) {
        owner = Owner.NONE
        baselineSampleAt = 0L
        val wake = lock
        try {
            if (wake != null && wake.isHeld) wake.release()
        } catch (error: Exception) {
            log("releaseFailed ${error.javaClass.simpleName}")
        }
        log("release $reason")
    }
}

/** Process-wide start hold for phone-requested measurements; PARTIAL_WAKE_LOCK only, no screen wake. */
internal object WearMeasurementStartWake {
    private const val TAG = "TrainPilot:wear-measurement-start"
    @Volatile private var appContext: Context? = null

    private val hold = WearStartWakeHold(
        clock = { SystemClock.elapsedRealtime() },
        log = { WearDiagnostics510.log("wake", it) },
    ) {
        appContext?.getSystemService(PowerManager::class.java)
            ?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, TAG)
            ?.let { native ->
                native.setReferenceCounted(false)
                object : WearStartWakeLock {
                    override val isHeld: Boolean get() = native.isHeld
                    override fun acquire(timeoutMs: Long) = native.acquire(timeoutMs)
                    override fun release() = native.release()
                }
            }
    }

    private fun remember(context: Context) {
        if (appContext == null) appContext = context.applicationContext ?: context
    }

    fun holdForRequest(context: Context) { remember(context); hold.holdForRequest() }
    fun holdForService(context: Context, sampleAtStart: Long): Long { remember(context); return hold.holdForService(sampleAtStart) }
    fun sample(lastSampleAt: Long) { hold.sample(lastSampleAt) }
    fun releaseRequest(reason: String) { hold.releaseRequest(reason) }
    fun releaseService(serviceToken: Long, reason: String) { hold.releaseService(serviceToken, reason) }
}
