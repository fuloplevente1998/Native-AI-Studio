package com.example

import android.os.Looper
import com.repforge.app.WearSyncRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.job
import org.robolectric.Shadows.shadowOf
import java.util.concurrent.TimeUnit

/**
 * Saving a workout starts a watch home refresh in WearSyncRepository's process-wide scope. Without a Data Layer it
 * retries for seconds, so it outlives the test that started it. Its read then publishes that finished test's workout
 * through the shared ActiveWorkoutStore.snapshotFlow, in the middle of whichever test runs next in the same JVM.
 */
internal object BackgroundWatchRefresh {
    private val work get() = WearSyncRepository::class.java.getDeclaredField("syncScope")
        .apply { isAccessible = true }.let { (it.get(WearSyncRepository) as CoroutineScope).coroutineContext.job }

    fun stop() {
        val pending = work.children.count()
        if (pending == 0) return
        work.cancelChildren()
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(30)
        while (work.children.any()) {
            shadowOf(Looper.getMainLooper()).idle()
            check(System.nanoTime() < deadline) { "Background watch refresh did not stop" }
            Thread.sleep(5)
        }
        println("Stopped $pending background watch refresh(es) left by a test")
    }
}
