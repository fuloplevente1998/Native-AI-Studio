package com.repforge.app.wear

import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import java.util.concurrent.Executor
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.ScheduledThreadPoolExecutor
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

/**
 * One worker for provider callbacks and route reconciliation. The service uses the same
 * monitor for start, freeze and destruction. Never wait for the worker queue under that
 * monitor: a freeze only waits for an already admitted write, not a queued callback.
 */
internal class WearGpsCallbacks193(private val monitor: Any) : Executor, AutoCloseable {
    private val worker = ScheduledThreadPoolExecutor(1, { work -> Thread(work, "TrainPilot-GPS") },
        ThreadPoolExecutor.DiscardPolicy()).apply {
        removeOnCancelPolicy = true
        setExecuteExistingDelayedTasksAfterShutdownPolicy(false)
    }
    private var poll: ScheduledFuture<*>? = null
    private var current: LocationListener? = null

    override fun execute(command: Runnable) = worker.execute(command)

    fun startPolling(reconcile: () -> Unit) = synchronized(monitor) {
        poll?.cancel(false)
        lateinit var task: ScheduledFuture<*>
        task = worker.scheduleWithFixedDelay({
            synchronized(monitor) {
                if (poll === task) reconcile()
            }
        }, 0, 1, TimeUnit.SECONDS)
        poll = task
    }

    fun stopPolling() = synchronized(monitor) {
        poll?.cancel(false)
        poll = null
    }

    // Allocate a different listener even when the same set resumes after a pause.
    fun bind(fix: (Location) -> Unit, disabled: () -> Unit): LocationListener = synchronized(monitor) {
        check(current == null && !worker.isShutdown)
        object : LocationListener {
            override fun onLocationChanged(location: Location) {
                synchronized(monitor) { if (current === this) fix(location) }
            }
            override fun onProviderDisabled(provider: String) {
                synchronized(monitor) {
                    if (current === this && provider == LocationManager.GPS_PROVIDER) disabled()
                }
            }
        }.also { current = it }
    }

    fun detach(): LocationListener? = synchronized(monitor) {
        current.also { current = null }
    }

    override fun close() {
        synchronized(monitor) {
            stopPolling()
            detach()
            worker.shutdown()
        }
    }
}
