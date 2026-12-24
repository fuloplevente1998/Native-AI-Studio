package com.example

import android.content.Context
import android.os.Looper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ui.viewmodel.TrainPilotViewModel
import com.example.ui.viewmodel.clearBannerMessage
import com.example.ui.viewmodel.deleteSet
import com.example.ui.viewmodel.startQuickStrengthWithExercise
import com.example.ui.viewmodel.toggleSetCompleted
import com.repforge.app.*
import com.repforge.app.data.db.TrainPilotDatabase
import com.repforge.app.data.store.TrainPilotSettingsStore
import kotlinx.coroutines.*
import org.json.JSONArray
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/** A recorded set and the last remaining set cannot be removed from a running strength workout. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@LooperMode(LooperMode.Mode.PAUSED)
class SetDeletionGuardRegressionTest {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var db: TrainPilotDatabase
    private val parent = SupervisorJob()
    private val scope = CoroutineScope(parent + Dispatchers.Main.immediate)

    @Before fun prepare() {
        val field = PhoneWorkoutExecution::class.java.getDeclaredField("store").apply { isAccessible = true }
        (field.get(null) as? PhoneWorkoutExecutionStore)?.close(); field.set(null, null)
        val roomField = TrainPilotDatabase::class.java.getDeclaredField("INSTANCE").apply { isAccessible = true }
        (roomField.get(null) as? TrainPilotDatabase)?.close()
        db = Room.inMemoryDatabaseBuilder(context, TrainPilotDatabase::class.java).build()
        roomField.set(null, db)
        native { db.exerciseLibraryDao().upsertExercises(TrainPilotDatabase.defaultExercises()) }
    }

    @After fun close() {
        parent.cancel()
        await { parent.isCompleted }
        db.close()
        TrainPilotDatabase::class.java.getDeclaredField("INSTANCE").apply { isAccessible = true }.set(null, null)
    }

    @Test fun completedAndLastSetsStayOnScreenAndInTheSavedWorkout() {
        val model = TrainPilotViewModel()
        model.bindNativeEnvironment(context, TrainPilotSettingsStore(context), db, scope)
        await { !model.uiState.value.savedRecordsLoading }
        model.startQuickStrengthWithExercise(model.uiState.value.exercises.first { !it.isTimed && !it.isBilateral })
        await { ActiveWorkoutStore.current(context)?.let { it.optBoolean("active") &&
            model.uiState.value.activeWorkoutId == it.optString("workoutId") && model.uiState.value.isWorkoutSessionActive } == true }
        val initial = model.uiState.value.activeSets.size
        assertTrue(initial > 1)

        model.toggleSetCompleted(1)
        await { savedSets().getJSONObject(0).getBoolean("done") }
        assertRefused(model, 1, initial)
        assertTrue(model.uiState.value.activeSets.first().completed)
        assertTrue(savedSets().getJSONObject(0).getBoolean("done"))

        // Unfinished sets are still removable, down to the last remaining one.
        repeat(initial - 1) { model.deleteSet(model.uiState.value.activeSets.last().setNumber) }
        await { savedSets().length() == 1 && model.uiState.value.activeSets.size == 1 }
        model.toggleSetCompleted(1)
        await { !savedSets().getJSONObject(0).getBoolean("done") }
        assertRefused(model, 1, 1)
    }

    private fun assertRefused(model: TrainPilotViewModel, setNumber: Int, expected: Int) {
        model.clearBannerMessage()
        model.deleteSet(setNumber)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(expected, model.uiState.value.activeSets.size)
        assertEquals(expected, savedSets().length())
        assertNotNull(model.uiState.value.statusBannerMessage)
    }

    private fun savedSets(): JSONArray {
        val frame = ActiveWorkoutStore.current(context)!!
        return frame.getJSONArray("exercises").getJSONObject(frame.optInt("currentExercise")).getJSONArray("sets")
    }

    private fun await(condition: () -> Boolean) {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(30)
        while (true) {
            shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return
            check(System.nanoTime() < deadline) { "Set deletion regression timed out" }
            Thread.sleep(5)
        }
    }

    private fun <T> native(block: suspend () -> T): T {
        val worker = Executors.newSingleThreadExecutor()
        val future = worker.submit<T> { runBlocking { block() } }
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(30)
        try {
            while (true) {
                shadowOf(Looper.getMainLooper()).idle()
                try { return future.get(10, TimeUnit.MILLISECONDS) }
                catch (_: TimeoutException) { check(System.nanoTime() < deadline) { "Native operation timed out" } }
            }
        } finally { future.cancel(true); worker.shutdownNow() }
    }
}
