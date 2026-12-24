package com.example

import android.content.Context
import android.os.Looper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ui.viewmodel.TrainPilotUiState
import com.example.ui.viewmodel.TrainPilotViewModel
import com.repforge.app.data.db.KeyValueDocumentEntity
import com.repforge.app.data.db.TrainPilotDatabase
import com.repforge.app.data.store.TrainPilotSettingsStore
import kotlinx.coroutines.*
import org.json.JSONObject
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

/** Without a saved goal the profile's weekly training days are the target; a saved goal always wins. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@LooperMode(LooperMode.Mode.PAUSED)
class WeeklyGoalDefaultRegressionTest {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var db: TrainPilotDatabase
    private val parent = SupervisorJob()
    private val scope = CoroutineScope(parent + Dispatchers.Main.immediate)
    private val settings get() = TrainPilotSettingsStore(context)

    @Before fun prepare() {
        val roomField = TrainPilotDatabase::class.java.getDeclaredField("INSTANCE").apply { isAccessible = true }
        (roomField.get(null) as? TrainPilotDatabase)?.close()
        db = Room.inMemoryDatabaseBuilder(context, TrainPilotDatabase::class.java).build()
        roomField.set(null, db)
        native {
            settings.resetAllSettingsForEraseLocal()
            settings.saveTrainingProfile(JSONObject().put("daysPerWeek", 4))
        }
    }

    @After fun close() {
        parent.cancel()
        await { parent.isCompleted }
        db.close()
        TrainPilotDatabase::class.java.getDeclaredField("INSTANCE").apply { isAccessible = true }.set(null, null)
    }

    @Test fun profileDaysFillInUntilAGoalIsSaved() {
        assertEquals(3, TrainPilotUiState().workoutGoalTarget)
        val model = load()
        await { model.uiState.value.workoutGoalTarget == 4 && model.uiState.value.weeklyGoalTarget == 4 }
        assertFalse(model.uiState.value.workoutGoalSaved)
    }

    @Test fun savedGoalWinsOverTheProfile() {
        native { db.keyValueDocumentDao().putDocument(KeyValueDocumentEntity("native:userGoals",
            JSONObject().put("workoutGoalTarget", 6).toString(), 1L)) }
        val model = load()
        await { model.uiState.value.workoutGoalTarget == 6 }
        assertTrue(model.uiState.value.workoutGoalSaved)
    }

    private fun load() = TrainPilotViewModel().also {
        it.bindNativeEnvironment(context, settings, db, scope)
        await { !it.uiState.value.savedRecordsLoading }
    }

    private fun await(condition: () -> Boolean) {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(30)
        while (true) {
            shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return
            check(System.nanoTime() < deadline) { "Weekly goal regression timed out" }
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
