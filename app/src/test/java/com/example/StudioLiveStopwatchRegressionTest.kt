package com.example

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Looper
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.model.AppLanguage
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.localization.TrainPilotStrings
import com.example.ui.screens.ActiveBilateralWorkoutScreen
import com.example.ui.screens.ActiveTimedWorkoutScreen
import com.example.ui.theme.TrainPilotTheme
import com.example.ui.viewmodel.TrainPilotViewModel
import com.repforge.app.*
import com.repforge.app.data.db.TrainPilotDatabase
import com.repforge.app.data.store.TrainPilotSettingsStore
import com.repforge.app.ui.workout.ActiveWorkoutViewModel
import kotlinx.coroutines.*
import org.json.JSONObject
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode
import org.robolectric.shadows.ShadowSystemClock
import java.time.Duration
import java.time.Instant
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import com.example.ui.viewmodel.startQuickTimedWithExercise

/** Exercises the real elapsedRealtime -> native model -> Studio readout path before Stop. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class StudioLiveStopwatchRegressionTest {
    @get:Rule val compose = createComposeRule()
    private val app get() = ApplicationProvider.getApplicationContext<Application>()
    private val context: Context get() = app
    private lateinit var db: TrainPilotDatabase
    private lateinit var settings: TrainPilotSettingsStore
    private val parent = SupervisorJob()
    private val scope = CoroutineScope(parent + Dispatchers.Main.immediate)
    private val owner = object : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
    }

    @Before fun prepare() {
        val execution = PhoneWorkoutExecution::class.java.getDeclaredField("store").apply { isAccessible = true }
        (execution.get(null) as? PhoneWorkoutExecutionStore)?.close(); execution.set(null, null)
        val room = TrainPilotDatabase::class.java.getDeclaredField("INSTANCE").apply { isAccessible = true }
        (room.get(null) as? TrainPilotDatabase)?.close()
        db = Room.inMemoryDatabaseBuilder(context, TrainPilotDatabase::class.java).build()
        room.set(null, db)
        settings = TrainPilotSettingsStore(context, publishTheme = {})
        native {
            settings.resetAllSettingsForEraseLocal()
            db.exerciseLibraryDao().upsertExercises(TrainPilotDatabase.defaultExercises())
        }
    }

    @After fun close() {
        owner.viewModelStore.clear()
        parent.cancel(); await { parent.isCompleted }
        db.close()
        TrainPilotDatabase::class.java.getDeclaredField("INSTANCE").apply { isAccessible = true }.set(null, null)
    }

    @Test fun workoutNotificationRefreshesAfterTaskRemovalAndFreezesOnPause() {
        val startedAt = System.currentTimeMillis()
        val started = Instant.ofEpochMilli(startedAt).toString()
        val candidate = NativeWorkoutSession.quickCandidate(JSONObject("""
            {"id":"press","name":"Press","repUnit":"ism.","measurementType":"reps","loadType":"weight",
             "sets":[{"setId":"notification-set","set":1,"reps":10,"weight":15,"done":false}]}
        """), com.repforge.app.data.store.TrainPilotUserSettings())
            .put("started", started).put("activeIntervals", org.json.JSONArray().put(JSONObject().put("start", started)))
            .put("restEndAt", startedAt + 12_000L)
        val frame = NativeWorkoutSession.installPrepared(context, candidate)
        val projectedClock = WorkoutNotificationClock.read(frame, "en", startedAt + 3_000L, 0L)
        assertEquals("Workout · 00:03", projectedClock.title)
        assertEquals("Rest · 00:09", projectedClock.detail)
        val controller = Robolectric.buildService(IntervalTimerService::class.java).create()
        try {
            val service = controller.get()
            arm(service, frame)
            val manager = shadowOf(context.getSystemService(NotificationManager::class.java))
            val notificationId = shadowOf(service).lastForegroundNotificationId
            val initial = requireNotNull(shadowOf(service).lastForegroundNotification).extras
            assertTrue(initial.getCharSequence(Notification.EXTRA_TITLE).toString().startsWith("Workout · "))
            val initialRest = initial.getCharSequence(Notification.EXTRA_TEXT).toString()
            assertTrue(initialRest.startsWith("Rest · "))

            service.onTaskRemoved(null)
            assertTrue(IntervalTimerService.armed(frame.getString("workoutId"), frame.getLong("generation")))
            // The handler uses Android monotonic time; the persisted rest deadline uses wall time.
            val revised = NativeWorkoutEditing.commitEdit(context, PhoneWorkoutExecution.store(context).snapshot()!!
                .put("restEndAt", System.currentTimeMillis() + 6_000L))
            val beforeRefresh = WorkoutNotificationClock.read(revised, "en", System.currentTimeMillis(), 0L)
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(1_100L))
            val afterRefresh = WorkoutNotificationClock.read(revised, "en", System.currentTimeMillis(), 0L)
            val live = requireNotNull(manager.getNotification(notificationId)).extras
            val liveRest = live.getCharSequence(Notification.EXTRA_TEXT).toString()
            assertNotEquals(initialRest, liveRest)
            assertTrue(liveRest in setOf(beforeRefresh.detail, afterRefresh.detail))

            val pausedFrame = StudioWorkoutBridge.pause(context, true)
            val frozen = WorkoutNotificationClock.read(pausedFrame, "en", System.currentTimeMillis(), 0L)
            assertTrue(frozen.detail.orEmpty().startsWith("Paused · Rest · "))
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(2_100L))
            val paused = requireNotNull(manager.getNotification(notificationId)).extras
            assertEquals(frozen.title, paused.getCharSequence(Notification.EXTRA_TITLE).toString())
            assertEquals(frozen.detail, paused.getCharSequence(Notification.EXTRA_TEXT).toString())
        } finally { controller.destroy() }
    }

    @Test fun singleReadoutChangesWhileRunningThenPauseFreezesAndRecordStoresOnlyElapsedWork() {
        val studio = model()
        val exercise = studio.uiState.value.exercises.first {
            it.isTimed && !it.isBilateral && it.measurementType == "time"
        }
        studio.startQuickTimedWithExercise(exercise)
        awaitStarted(studio)
        val frame = ActiveWorkoutStore.current(context)!!
        val target = target(frame)
        val initialSet = target.resolve(frame).set.toString()
        val measurement = measurement()
        val controller = Robolectric.buildService(IntervalTimerService::class.java).create()
        try {
            arm(controller.get(), frame)
            render(studio, bilateral = false)
            readout("timed_live_readout").assertTextEquals("00:00").assertIsDisplayed()
            assertReadable("timed_live_readout", minimumFontSp = 32f)
            compose.onNodeWithTag("toggle_timed_stopper").performClick()
            await { measurement.uiState.value.stopwatchRunning }
            val clockId = clock().getString("id")

            advance(2)
            assertEquals(2L, measurement.uiState.value.stopwatchSeconds)
            assertTrue(measurement.uiState.value.stopwatchRunning)
            readout("timed_live_readout").assertTextEquals("00:02").assertIsDisplayed()
            assertEquals(initialSet, target.resolve(PhoneWorkoutExecution.store(context).snapshot()!!).set.toString())

            advance(2)
            assertEquals(4L, measurement.uiState.value.stopwatchSeconds)
            readout("timed_live_readout").assertTextEquals("00:04").assertIsDisplayed()
            assertEquals(clockId, clock().getString("id"))
            compose.onNodeWithTag("toggle_timed_stopper").performClick()
            await { !measurement.uiState.value.stopwatchRunning }
            advance(5)
            assertEquals(4L, measurement.uiState.value.stopwatchSeconds)
            readout("timed_live_readout").assertTextEquals("00:04")
            assertFalse(target.resolve(PhoneWorkoutExecution.store(context).snapshot()!!).set.optBoolean("done"))

            compose.onNodeWithTag("toggle_timed_stopper").performClick()
            await { measurement.uiState.value.stopwatchRunning }
            advance(2)
            readout("timed_live_readout").assertTextEquals("00:06")
            compose.onNodeWithTag("record_timed_stopper").performScrollTo().performClick()
            await { target.resolve(PhoneWorkoutExecution.store(context).snapshot()!!).set.optBoolean("done") }
            val recorded = PhoneWorkoutExecution.store(context).snapshot()!!
            assertEquals("6", target.resolve(recorded).set.getString("reps"))
            assertFalse(NativeSetStopwatch.running(recorded.getJSONObject(NativeSetStopwatch.FIELD)))
            assertEquals(6L, NativeMeasuredTime.summary(recorded).workMs / 1000L)

            val plannedCount = target.resolve(frame).exercise.getJSONArray("sets").length()
            assertEquals(plannedCount, target.resolve(recorded).exercise.getJSONArray("sets").length())
            compose.onNodeWithTag("active_timed_content").performScrollToKey("timed_sets")
            compose.onNodeWithTag("timed_set_add").performScrollTo().performClick()
            await { target.resolve(PhoneWorkoutExecution.store(context).snapshot()!!).exercise.getJSONArray("sets").length() == plannedCount + 1 }
            val afterAdd = PhoneWorkoutExecution.store(context).snapshot()!!
            val nextId = target.resolve(afterAdd).exercise.getJSONArray("sets").getJSONObject(1).getString("setId")
            compose.runOnIdle { measurement.resetSetStopwatch(target.copy(setId = nextId)) }
            assertNull(measurement.uiState.value.statusMessage)
            assertTrue(target.resolve(PhoneWorkoutExecution.store(context).snapshot()!!).set.getBoolean("done"))

            fun tapSetAction(tag: String) {
                compose.onNodeWithTag("active_timed_content").performScrollToNode(hasTestTag(tag))
                compose.onNodeWithTag(tag).performScrollTo().assertIsDisplayed().assertIsEnabled()
                    .performSemanticsAction(SemanticsActions.OnClick)
            }
            tapSetAction("timed_set_edit_1")
            compose.onNodeWithTag("timed_set_duration", useUnmergedTree = true).performTextReplacement("9")
            compose.onNodeWithTag("timed_set_save").performClick()
            val edited = PhoneWorkoutExecution.store(context).snapshot()!!
            assertEquals("9", target.resolve(edited).set.getString("reps"))
            assertEquals(6L, NativeMeasuredTime.summary(edited).workMs / 1000L)

            tapSetAction("timed_set_delete_1")
            assertTrue(target.resolve(PhoneWorkoutExecution.store(context).snapshot()!!).set.getBoolean("done"))
            compose.onNodeWithTag("timed_set_confirm_delete").performClick()
            val afterDelete = PhoneWorkoutExecution.store(context).snapshot()!!
            val remaining = target.copy(setId = nextId).resolve(afterDelete).exercise.getJSONArray("sets")
            assertEquals(plannedCount, remaining.length())
            assertEquals(nextId, remaining.getJSONObject(0).getString("setId"))
            assertEquals(1, remaining.getJSONObject(0).getInt("set"))
            assertTrue(runCatching { target.resolve(afterDelete) }.isFailure)
        } finally { controller.destroy() }
    }

    @Test fun bothSideReadoutsAdvanceBeforeRecordingWithoutTheHeaderConsumingTheirWidth() {
        val studio = model()
        studio.startQuickTimedWithExercise(studio.uiState.value.exercises.first { it.id == "side-plank" })
        awaitStarted(studio)
        val frame = ActiveWorkoutStore.current(context)!!
        val target = target(frame)
        val measurement = measurement()
        val controller = Robolectric.buildService(IntervalTimerService::class.java).create()
        try {
            arm(controller.get(), frame)
            render(studio, bilateral = true)
            for ((side, seconds) in listOf("left" to 2, "right" to 3)) {
                // One shared stopwatch: the user picks the side chip, then starts the single clock.
                compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("bilateral_side_$side"))
                compose.onNodeWithTag("bilateral_side_$side").performClick()
                compose.waitForIdle()
                compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("bilateral_${side}_start_pause_btn"))
                compose.onNodeWithTag("bilateral_${side}_start_pause_btn").performClick()
                await { measurement.uiState.value.stopwatchRunning && measurement.uiState.value.stopwatchSide == side ||
                    measurement.uiState.value.statusMessage != null }
                assertTrue("Start $side: ${measurement.uiState.value.statusMessage}, frame=${ActiveWorkoutStore.current(context)}, modelApplication=${measurement.getApplication<Application>() === app}", measurement.uiState.value.stopwatchRunning)
                val clockId = clock().getString("id")
                advance(1)
                assertEquals(1L, measurement.uiState.value.stopwatchSeconds)
                readout("bilateral_${side}_live_readout").assertTextEquals("00:01").assertIsDisplayed()
                assertReadable("bilateral_${side}_live_readout", minimumFontSp = 20f)
                advance(seconds - 1)
                assertEquals(seconds.toLong(), measurement.uiState.value.stopwatchSeconds)
                assertTrue(measurement.uiState.value.stopwatchRunning)
                readout("bilateral_${side}_live_readout").assertTextEquals("00:0$seconds")
                assertEquals(clockId, clock().getString("id"))
                assertEquals(0, target.resolve(PhoneWorkoutExecution.store(context).snapshot()!!).set.optInt("${side}Seconds"))
                compose.onNodeWithTag("bilateral_${side}_stop_record_btn").performClick()
                await { !measurement.uiState.value.stopwatchRunning }
                val recorded = target.resolve(PhoneWorkoutExecution.store(context).snapshot()!!).set
                assertEquals(seconds, recorded.getInt("${side}Seconds"))
                assertEquals(side == "right", recorded.optBoolean("done"))
            }
            val recorded = PhoneWorkoutExecution.store(context).snapshot()!!
            assertEquals("2", target.resolve(recorded).set.getString("reps"))
            assertEquals(5L, NativeMeasuredTime.summary(recorded).workMs / 1000L)
        } finally { controller.destroy() }
    }

    @Test fun realBilateralPageKeepsSwitchAndTimeFieldsReadableInAllLanguages() {
        val studio = model()
        studio.startQuickTimedWithExercise(studio.uiState.value.exercises.first { it.id == "side-plank" })
        awaitStarted(studio)
        measurement() // Explicit current-Application factory, same model the real screen consumes.
        var language by mutableStateOf(AppLanguage.HU)
        var fontScale by mutableStateOf(1f)
        compose.setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                val state by studio.uiState.collectAsState()
                TrainPilotTheme(fontScaleMultiplier = fontScale) {
                    ActiveBilateralWorkoutScreen(state.copy(language = language), TrainPilotStrings.forLanguage(language),
                        onBack = {}, onOpenSettings = {}, onSelectMeasurementMode = {})
                }
            }
        }
        fun inspect(tag: String) {
            compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag(tag))
            compose.onNodeWithTag(tag).assertIsDisplayed()
            val texts = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text) and
                hasAnyAncestor(hasTestTag(tag)), useUnmergedTree = true)
            for (i in 0 until texts.fetchSemanticsNodes().size) {
                val layouts = mutableListOf<TextLayoutResult>()
                texts[i].performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
                for (layout in layouts) {
                    assertEquals("$language/$fontScale $tag must stay on one line",1,layout.lineCount)
                    assertTrue("$language/$fontScale $tag clips its text",
                        layout.getLineRight(0)-layout.getLineLeft(0)<=layout.size.width+1f)
                    assertFalse(layout.didOverflowHeight)
                }
            }
        }
        for (scale in listOf(1f,1.5f,2f)) for (lang in AppLanguage.entries) {
            compose.runOnIdle { language=lang;fontScale=scale }
            // 2775: switching moved to the shared title row (name ⌄ opens the library in swap mode).
            compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("active_exercise_title"))
            compose.onNodeWithTag("active_exercise_title").assertIsDisplayed().assertHasClickAction()
            inspect("bilateral_left_start_pause_btn")
            inspect("bilateral_left_stop_record_btn")
            // One shared stopwatch: the right side only gets its own controls after the left side is recorded; auto switch is opt-in.
            compose.onNodeWithTag("bilateral_right_start_pause_btn").assertDoesNotExist()
            compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("bilateral_auto_switch"))
            compose.onNodeWithTag("bilateral_auto_switch").assertIsOff()
            inspect("bilateral_set_1_left_value")
            val left=compose.onNodeWithTag("bilateral_set_1_left_value").fetchSemanticsNode().boundsInRoot
            val right=compose.onNodeWithTag("bilateral_set_1_right_value").fetchSemanticsNode().boundsInRoot
            assertEquals(left.height,right.height,1f);assertEquals(left.width,right.width,1f)
        }
    }

    private fun render(studio: TrainPilotViewModel, bilateral: Boolean) {
        compose.setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                val state by studio.uiState.collectAsState()
                val strings = TrainPilotStrings.forLanguage(state.language)
                TrainPilotTheme {
                    if (bilateral) ActiveBilateralWorkoutScreen(state, strings,
                        onBack = {}, onOpenSettings = {}, onSelectMeasurementMode = {})
                    else ActiveTimedWorkoutScreen(state, strings,
                        onBack = {}, onOpenSettings = {}, onSelectMeasurementMode = {})
                }
            }
        }
    }

    private fun readout(tag: String) = compose.onNode(
        SemanticsMatcher.keyIsDefined(SemanticsProperties.Text) and hasAnyAncestor(hasTestTag(tag)), useUnmergedTree = true)

    private fun assertReadable(tag: String, minimumFontSp: Float) {
        val layouts = mutableListOf<TextLayoutResult>()
        readout(tag).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val layout = layouts.single()
        assertTrue("Counter must retain the existing large typography", layout.layoutInput.style.fontSize.value >= minimumFontSp)
        assertFalse("Counter digits must fit on one line: size=${layout.size}, input=${layout.layoutInput.constraints}, width=${layout.didOverflowWidth}, height=${layout.didOverflowHeight}", layout.hasVisualOverflow)
        assertEquals(1, layout.lineCount)
    }

    private fun model() = TrainPilotViewModel().also {
        it.bindNativeEnvironment(context, settings, db, scope)
        await { !it.uiState.value.savedRecordsLoading && it.uiState.value.exercises.isNotEmpty() }
    }

    private fun measurement() = ViewModelProvider(owner, ViewModelProvider.AndroidViewModelFactory(app))[ActiveWorkoutViewModel::class.java]
        .also { model -> await { model.uiState.value.exercises.isNotEmpty() } }

    private fun target(frame: JSONObject): NativeWorkoutTarget {
        val exercise = frame.getJSONArray("exercises").getJSONObject(frame.optInt("currentExercise"))
        return NativeWorkoutTarget(frame.getString("workoutId"), frame.getLong("generation"), exercise.getString("id"),
            exercise.getJSONArray("sets").getJSONObject(0).getString("setId"))
    }

    private fun clock() = PhoneWorkoutExecution.store(context).snapshot()!!.getJSONObject(NativeSetStopwatch.FIELD)

    private fun arm(service: IntervalTimerService, frame: JSONObject) {
        service.onStartCommand(Intent(context, IntervalTimerService::class.java).apply {
            action = IntervalTimerService.ARM
            putExtra("workoutId", frame.getString("workoutId")); putExtra("generation", frame.getLong("generation"))
        }, 0, 1)
        assertTrue(IntervalTimerService.armed(frame.getString("workoutId"), frame.getLong("generation")))
        assertEquals(com.repforge.app.R.drawable.ic_stat_trainpilot,
            requireNotNull(shadowOf(service).lastForegroundNotification).smallIcon.resId)
    }

    private fun advance(seconds: Int) {
        // Advance Android's actual monotonic source, then let both the controller's
        // checkpoint and the model's existing projection run; no fake uiState writes.
        ShadowSystemClock.advanceBy(Duration.ofSeconds(seconds.toLong()))
        shadowOf(Looper.getMainLooper()).idle()
        compose.waitForIdle()
    }

    private fun awaitStarted(model: TrainPilotViewModel) {
        await { ActiveWorkoutStore.current(context)?.let { it.optBoolean("active") &&
            model.uiState.value.activeWorkoutId == it.optString("workoutId") && model.uiState.value.isWorkoutSessionActive } == true }
    }

    private fun await(condition: () -> Boolean) {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(30)
        while (true) {
            shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return
            check(System.nanoTime() < deadline) { "Live stopwatch timed out" }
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
                catch (_: TimeoutException) { check(System.nanoTime() < deadline) { "Native stopwatch setup timed out" } }
            }
        } finally { future.cancel(true); worker.shutdownNow() }
    }
}
