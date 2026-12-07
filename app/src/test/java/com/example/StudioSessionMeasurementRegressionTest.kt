package com.example

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.toArgb
import android.os.Looper
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.model.SubScreen
import com.example.model.MainTab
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
import org.robolectric.annotation.LooperMode
import org.robolectric.shadows.ShadowSystemClock
import java.time.Duration
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import com.example.ui.viewmodel.addSet
import com.example.ui.viewmodel.adjustRestTimer
import com.example.ui.viewmodel.adjustSetValues
import com.example.ui.viewmodel.clearBannerMessage
import com.example.ui.viewmodel.deleteSet
import com.example.ui.viewmodel.navigateToSubScreen
import com.example.ui.viewmodel.nextActiveExercise
import com.example.ui.viewmodel.openActiveExerciseLibrary
import com.example.ui.viewmodel.openExerciseDetail
import com.example.ui.viewmodel.openProgramEditor
import com.example.ui.viewmodel.recordBilateralSideStop
import com.example.ui.viewmodel.returnToActiveWorkout
import com.example.ui.viewmodel.removeCurrentExerciseFromWorkout
import com.example.ui.viewmodel.saveEditorProgram
import com.example.ui.viewmodel.selectLibraryExercise
import com.example.ui.viewmodel.selectPalette
import com.example.ui.viewmodel.selectTab
import com.example.ui.viewmodel.skipRestTimer
import com.example.ui.viewmodel.startQuickStrengthWithExercise
import com.example.ui.viewmodel.startQuickTimedWithExercise
import com.example.ui.viewmodel.startWorkoutWithExercises
import com.example.ui.viewmodel.stopActiveWorkoutSession
import com.example.ui.viewmodel.switchCurrentActiveExercise
import com.example.ui.viewmodel.toggleRestTimerRunning
import com.example.ui.viewmodel.toggleSetCompleted
import com.example.ui.viewmodel.undoLastCompletedSet
import com.example.ui.viewmodel.updateBilateralSetExact
import com.example.ui.viewmodel.updateGoals
import com.example.ui.viewmodel.updateSetValuesExact

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@LooperMode(LooperMode.Mode.PAUSED)
class StudioSessionMeasurementRegressionTest {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var db: TrainPilotDatabase
    private val parent = SupervisorJob()
    private val scope = CoroutineScope(parent + Dispatchers.Main.immediate)
    private val models = ViewModelStore()

    @Test fun undoSetCompletionDoesNotStartOrResetRest() {
        val vm = model()
        vm.startQuickStrengthWithExercise(strength(vm))
        await { vm.uiState.value.isWorkoutSessionActive }
        vm.toggleSetCompleted(1)
        val running = vm.uiState.value
        vm.toggleSetCompleted(1)
        val undone = vm.uiState.value
        assertFalse(undone.activeSets.first().completed)
        assertEquals(running.restTimerRunning, undone.restTimerRunning)
        assertEquals(running.restTimerRemainingSec, undone.restTimerRemainingSec)
        vm.skipRestTimer()
        vm.toggleSetCompleted(1)
        vm.skipRestTimer()
        vm.toggleSetCompleted(1)
        assertFalse(vm.uiState.value.restTimerRunning)
    }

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
        models.clear()
        parent.cancel()
        await { parent.isCompleted }
        db.close()
        TrainPilotDatabase::class.java.getDeclaredField("INSTANCE").apply { isAccessible = true }.set(null, null)
    }

    private fun model() = TrainPilotViewModel().also {
        it.bindNativeEnvironment(context, TrainPilotSettingsStore(context), db, scope)
        await { !it.uiState.value.savedRecordsLoading }
    }

    private fun nativeModel() = ActiveWorkoutViewModel(ApplicationProvider.getApplicationContext<Application>()).also {
        models.put("measurement", it)
        await { it.uiState.value.exercises.isNotEmpty() }
    }

    private fun timed(model: TrainPilotViewModel) = model.uiState.value.exercises.first { it.isBilateral }
    private fun strength(model: TrainPilotViewModel) = model.uiState.value.exercises.first { !it.isTimed && !it.isBilateral }
    private fun target(frame: JSONObject): NativeWorkoutTarget {
        val exercise = frame.getJSONArray("exercises").getJSONObject(frame.optInt("currentExercise"))
        return NativeWorkoutTarget(frame.getString("workoutId"), frame.getLong("generation"),
            exercise.getString("id"), exercise.getJSONArray("sets").getJSONObject(0).getString("setId"))
    }

    private fun watchSelect(index: Int, sequence: Long = 1): JSONObject {
        val frame = ActiveWorkoutStore.current(context)!!
        val exercise = frame.getJSONArray("exercises").getJSONObject(index)
        return WearSyncRepository.commitWatchEditorMutation(context, frame, JSONObject()
            .put("action", "selectExercise").put("workoutId", frame.getString("workoutId"))
            .put("ownerEpoch193", frame.optLong("ownerEpoch193")).put("pauseRevision", frame.optLong("pauseRevision"))
            .put("sequence", sequence).put("exerciseIndex", index).put("exerciseId", exercise.getString("id")))
    }

    @Test fun explicitProgramSaveCommitsVisibleFieldsAndNameWithoutChangingOtherDaysOrLosingExtensions() {
        val exerciseId = TrainPilotDatabase.defaultExercises().first { it.loadType == "total" }.id
        val entry = JSONObject().put("id", exerciseId).put("sets", 3).put("reps", "10")
            .put("weight", 12).put("rest", 90).put("futureExtension", "retain").toString()
        val id = native { NativeProgramEditor.save(context, db, null,
            NativeProgramEditor.Draft("Eredeti terv", "Leírás", listOf(
                NativeProgramEditor.DayDraft("a", "Alap A", listOf(entry)),
                NativeProgramEditor.DayDraft("b", "Alap B", listOf(entry)))), "hu") }
        // Native edits reload through their mutation callback; an external fixture write
        // must exist before the Studio model reads its initial program snapshot.
        val model = model()
        await { model.uiState.value.programs.any { it.id == id } }
        model.openProgramEditor(id, 0)
        val before = native { db.programDao().getProgramWithDaysById(id)!! }
        val untouched = before.days.single { it.dayId == "b" }.exercisesJson
        val edit = com.example.model.StudioProgramPrescriptionDraft("$id:a", exerciseId, 5, 12, 17.5f, 120)
        model.saveEditorProgram("Mentett terv", listOf(edit))
        await { !model.uiState.value.libraryMutationBusy && model.uiState.value.statusBannerMessage == "Program elmentve." }
        val stored = native { db.programDao().getProgramWithDaysById(id)!! }
        assertEquals("Mentett terv", stored.program.nameHu)
        val row = org.json.JSONArray(stored.days.single { it.dayId == "a" }.exercisesJson).getJSONObject(0)
        assertEquals(5, row.getInt("sets")); assertEquals("12", row.getString("reps"))
        assertEquals(17.5, row.getDouble("weight"), 0.0); assertEquals(120, row.getInt("rest"))
        assertEquals("retain", row.getString("futureExtension"))
        assertEquals(untouched, stored.days.single { it.dayId == "b" }.exercisesJson)
        // Reopening reads Room truth. Invalid edits must neither overwrite it nor report success.
        model.openProgramEditor(id, 0)
        model.saveEditorProgram("Hibás terv", listOf(edit.copy(weightKg = Float.NaN)))
        await { !model.uiState.value.libraryMutationBusy && model.uiState.value.statusBannerMessage != "Program elmentve." }
        val rejected = native { db.programDao().getProgramWithDaysById(id)!! }
        assertEquals(stored, rejected)
    }

    @Test fun watchOwnedStartAppearsWithoutRebindingAndItsSelectionFollowsWithoutNavigation() {
        val model = model()
        val first = strength(model)
        val second = timed(model)
        val before = model.uiState.value
        fun exercise(id: String, unit: String, type: String, setId: String) = JSONObject()
            .put("id", id).put("repUnit", unit).put("measurementType", type).put("loadType", "per_hand")
            .put("sets", org.json.JSONArray().put(JSONObject().put("setId", setId).put("weight", 12)
                .put("reps", "10").put("done", false)))
        val frame = JSONObject().put("workoutId", "watch-live-start").put("active", true)
            .put("timerOwner", "watch").put("ownershipProtocol193", 1).put("ownerEpoch193", 0)
            .put("currentExercise", 0).put("started", java.time.Instant.now().toString())
            .put("exercises", org.json.JSONArray().put(exercise(first.id, first.repUnit, first.measurementType, "w1"))
                .put(exercise(second.id, "mp/oldal", "time", "w2")))
        ActiveWorkoutStore.saveOwned(context, frame)
        await { model.uiState.value.activeWorkoutId == "watch-live-start" }
        assertTrue(model.uiState.value.isWorkoutSessionActive)
        assertFalse(model.uiState.value.phoneControlsWorkout)
        assertEquals(before.currentSubScreen, model.uiState.value.currentSubScreen)
        assertEquals(before.backStack, model.uiState.value.backStack)
        val current = ActiveWorkoutStore.current(context)!!
        WearSyncRepository.commitWatchEditorMutation(context, current, JSONObject().put("action", "selectExercise")
            .put("workoutId", "watch-live-start").put("ownerEpoch193", 0).put("sequence", 2)
            .put("exerciseIndex", 1).put("exerciseId", second.id))
        await { model.uiState.value.activeExerciseIndex == 1 }
        assertEquals(second.id, model.uiState.value.selectedExerciseId)
        assertEquals("w2", model.uiState.value.activeSets.single().id)
        assertEquals(before.currentSubScreen, model.uiState.value.currentSubScreen)
        assertEquals(before.backStack, model.uiState.value.backStack)
        assertEquals("watch", ActiveWorkoutStore.current(context)!!.getString("timerOwner"))
        assertTrue(PhoneWorkoutExecution.store(context).snapshot()?.optBoolean("active") != true)
    }

    @Test fun exerciseStripNavigationPreservesEverySetAndNeverMarksVisitedExercisesDone() {
        val model = model()
        val first = strength(model)
        val second = timed(model)
        model.startWorkoutWithExercises(listOf(first, second))
        awaitStarted(model)
        val before = ActiveWorkoutStore.current(context)!!
        val original = before.getJSONArray("exercises").toString()
        model.switchCurrentActiveExercise(second)
        await { model.uiState.value.selectedExerciseId == second.id }
        assertEquals(original, ActiveWorkoutStore.current(context)!!.getJSONArray("exercises").toString())
        assertTrue(model.uiState.value.activeSetsByExerciseId.values.flatten().none { it.completed })
        model.switchCurrentActiveExercise(first)
        await { model.uiState.value.selectedExerciseId == first.id }
        val after = ActiveWorkoutStore.current(context)!!
        assertEquals(original, after.getJSONArray("exercises").toString())
        assertEquals(before.getString("workoutId"), after.getString("workoutId"))
        assertEquals(before.getLong("generation"), after.getLong("generation"))
        assertTrue(model.uiState.value.activeSets.none { it.completed })
        // Accept a second tap before the asynchronous display observer has caught up.
        model.switchCurrentActiveExercise(second)
        model.switchCurrentActiveExercise(first)
        assertEquals(first.id, target(ActiveWorkoutStore.current(context)!!).exerciseId)
        await { model.uiState.value.selectedExerciseId == first.id }
        assertEquals(original, ActiveWorkoutStore.current(context)!!.getJSONArray("exercises").toString())
    }

    @Test fun watchSelectionUpdatesTheStudioTargetAndRepeatedStartKeepsOneNativeStopwatch() {
        val model = model()
        val timed = timed(model)
        model.startWorkoutWithExercises(listOf(strength(model), timed))
        awaitStarted(model)
        val before = ActiveWorkoutStore.current(context)!!
        val backStack = model.uiState.value.backStack
        val measurement = nativeModel()
        watchSelect(1)
        await { model.uiState.value.selectedExerciseId == timed.id }
        val state = model.uiState.value
        val durable = PhoneWorkoutExecution.store(context).snapshot()!!
        assertEquals(1, durable.getInt("currentExercise"))
        assertEquals(1, state.activeExerciseIndex)
        assertEquals(SubScreen.ACTIVE_BILATERAL, state.activeWorkoutSubScreen)
        assertEquals(SubScreen.ACTIVE_BILATERAL, state.currentSubScreen)
        assertEquals(backStack, state.backStack)
        assertEquals(before.getString("workoutId"), durable.getString("workoutId"))
        assertEquals(before.getLong("generation"), durable.getLong("generation"))
        val selectedSet = state.activeSets.first { !it.completed }
        assertEquals(selectedSet.id, target(durable).setId)
        val selectedTarget = NativeWorkoutTarget(state.activeWorkoutId, state.activeWorkoutGeneration,
            state.selectedExerciseId, selectedSet.id)
        val service = Robolectric.buildService(IntervalTimerService::class.java).create()
        try {
            arm(service.get(), durable)
            measurement.startSetStopwatch(selectedTarget, "left")
            measurement.startSetStopwatch(selectedTarget, "left")
            await { measurement.uiState.value.stopwatchRunning }
            val firstClock = PhoneWorkoutExecution.store(context).snapshot()!!.getJSONObject(NativeSetStopwatch.FIELD).getString("id")
            measurement.startSetStopwatch(selectedTarget, "left")
            shadowOf(Looper.getMainLooper()).idle()
            val after = PhoneWorkoutExecution.store(context).snapshot()!!
            assertEquals(firstClock, after.getJSONObject(NativeSetStopwatch.FIELD).getString("id"))
            assertEquals(selectedSet.id, measurement.uiState.value.stopwatchSetId)
            assertFalse(selectedTarget.resolve(after).set.optBoolean("done"))
            assertEquals(backStack, model.uiState.value.backStack)
        } finally { service.destroy() }
    }

    @Test fun unchangedSelectionPreservesModeAndRemoteSelectionPreservesHomeAndExerciseBrowsing() {
        val model = model()
        val timed = timed(model)
        model.startWorkoutWithExercises(listOf(strength(model), timed))
        awaitStarted(model)
        model.navigateToSubScreen(SubScreen.ACTIVE_TIMED)
        assertTrue(model.pauseActiveWorkout(false))
        val modeStack = model.uiState.value.backStack
        watchSelect(0)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(SubScreen.ACTIVE_TIMED, model.uiState.value.currentSubScreen)
        assertEquals(SubScreen.ACTIVE_TIMED, model.uiState.value.activeWorkoutSubScreen)
        assertEquals(modeStack, model.uiState.value.backStack)
        model.selectTab(MainTab.HOME)
        assertTrue(model.pauseActiveWorkout(false))
        val homeStack = model.uiState.value.backStack
        watchSelect(1, 2)
        await { model.uiState.value.selectedExerciseId == timed.id }
        assertEquals(MainTab.HOME, model.uiState.value.currentTab)
        assertEquals(SubScreen.NONE, model.uiState.value.currentSubScreen)
        assertEquals(SubScreen.ACTIVE_BILATERAL, model.uiState.value.activeWorkoutSubScreen)
        assertEquals(homeStack, model.uiState.value.backStack)
        NativeWorkoutEditing.project(context)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(SubScreen.NONE, model.uiState.value.currentSubScreen)
        assertEquals(homeStack, model.uiState.value.backStack)
        val browsing = model.uiState.value.exercises.first { it.id != timed.id && it.id != strength(model).id }
        model.openExerciseDetail(browsing.id)
        val detailStack = model.uiState.value.backStack
        watchSelect(0, 3)
        await { model.uiState.value.activeExerciseIndex == 0 }
        assertEquals(browsing.id, model.uiState.value.selectedExerciseId)
        assertEquals(SubScreen.EXERCISE_DETAIL, model.uiState.value.currentSubScreen)
        assertEquals(detailStack, model.uiState.value.backStack)
        NativeWorkoutEditing.project(context)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(browsing.id, model.uiState.value.selectedExerciseId)
        model.navigateToSubScreen(SubScreen.EXERCISE_LIBRARY)
        val libraryStack = model.uiState.value.backStack
        watchSelect(1, 4)
        await { model.uiState.value.activeExerciseIndex == 1 }
        assertEquals(browsing.id, model.uiState.value.selectedExerciseId)
        assertEquals(SubScreen.EXERCISE_LIBRARY, model.uiState.value.currentSubScreen)
        assertEquals(libraryStack, model.uiState.value.backStack)
        model.returnToActiveWorkout()
        assertEquals(timed.id, model.uiState.value.selectedExerciseId)
        assertEquals(SubScreen.ACTIVE_BILATERAL, model.uiState.value.currentSubScreen)
    }

    @Test fun reorderedSnapshotMapsSelectionByIdAndUnknownIdWarnsOnlyOnceWithoutGuessing() {
        val model = model()
        val timed = timed(model)
        model.startWorkoutWithExercises(listOf(strength(model), timed))
        awaitStarted(model)
        val frame = ActiveWorkoutStore.current(context)!!
        val rows = frame.getJSONArray("exercises")
        val reordered = JSONObject(frame.toString()).put("currentExercise", 0)
            .put("exercises", org.json.JSONArray().put(rows.getJSONObject(1)).put(rows.getJSONObject(0)))
        ActiveWorkoutStore.saveOwned(context, reordered)
        await { model.uiState.value.selectedExerciseId == timed.id }
        assertEquals(1, model.uiState.value.activeExerciseIndex)
        val before = model.uiState.value
        val unknown = JSONObject(reordered.toString()).apply {
            getJSONArray("exercises").getJSONObject(0).put("id", "unknown-watch-exercise")
        }
        ActiveWorkoutStore.saveOwned(context, unknown)
        await { model.uiState.value.statusBannerMessage?.contains("nem található") == true }
        assertEquals(before.activeExerciseIndex, model.uiState.value.activeExerciseIndex)
        assertEquals(before.selectedExerciseId, model.uiState.value.selectedExerciseId)
        assertEquals(before.activeSets, model.uiState.value.activeSets)
        assertEquals(before.currentSubScreen, model.uiState.value.currentSubScreen)
        assertEquals(before.backStack, model.uiState.value.backStack)
        model.clearBannerMessage()
        ActiveWorkoutStore.saveOwned(context, unknown)
        shadowOf(Looper.getMainLooper()).idle()
        assertNull(model.uiState.value.statusBannerMessage)
    }

    @Test fun watchSetEditSurvivesTheNextCanonicalPhoneProjection() {
        val model = model()
        model.startQuickStrengthWithExercise(strength(model))
        await { model.uiState.value.isWorkoutSessionActive }
        val frame = ActiveWorkoutStore.current(context)!!
        val target = target(frame)
        val command = JSONObject().put("action", "updateSet").put("workoutId", target.workoutId)
            .put("ownerEpoch193", frame.optLong("ownerEpoch193")).put("pauseRevision", frame.optLong("pauseRevision"))
            .put("sequence", 1).put("exerciseIndex", 0).put("exerciseId", target.exerciseId)
            .put("setIndex", 0).put("setId", target.setId).put("field", "weight").put("value", "17.5")
        WearSyncRepository.commitWatchEditorMutation(context, frame, command)
        val durable = PhoneWorkoutExecution.store(context).snapshot()!!
        assertEquals(17.5, target.resolve(durable).set.getDouble("weight"), 0.0)
        val projected = NativeWorkoutEditing.project(context)
        assertEquals(17.5, target.resolve(projected).set.getDouble("weight"), 0.0)
        assertEquals(1L, projected.getLong("localSequence"))
        assertEquals(frame.getLong("generation"), projected.getLong("generation"))
    }

    @Test fun staleWatchTargetCannotEditAnotherCanonicalSet() {
        val model = model()
        model.startQuickStrengthWithExercise(strength(model))
        await { model.uiState.value.isWorkoutSessionActive }
        val frame = ActiveWorkoutStore.current(context)!!
        val target = target(frame)
        val before = target.resolve(PhoneWorkoutExecution.store(context).snapshot()!!).set.toString()
        val command = JSONObject().put("action", "updateSet").put("workoutId", target.workoutId)
            .put("ownerEpoch193", frame.optLong("ownerEpoch193")).put("pauseRevision", frame.optLong("pauseRevision"))
            .put("exerciseIndex", 0).put("exerciseId", target.exerciseId).put("setIndex", 0)
            .put("setId", "old-set").put("field", "weight").put("value", "99")
        try {
            WearSyncRepository.commitWatchEditorMutation(context, frame, command)
            fail("A stale watch target was accepted")
        } catch (_: IllegalStateException) { }
        assertEquals(before, target.resolve(PhoneWorkoutExecution.store(context).snapshot()!!).set.toString())
    }

    @Test fun manualStrengthRecordingDoesNotRequireAutomaticWorkoutPlanning() {
        val model = model()
        model.startQuickStrengthWithExercise(strength(model))
        await { model.uiState.value.isWorkoutSessionActive }
        val frame = PhoneWorkoutExecution.store(context).snapshot()!!
        val target = target(frame)
        frame.put("automaticEnabled", false)
        target.resolve(frame).set.put("reps", "12").put("weight", 10)
        PhoneWorkoutExecution.store(context).prepare(frame, frame.getLong("executionRevision"))
        val service = Robolectric.buildService(IntervalTimerService::class.java).create()
        try {
            arm(service.get(), PhoneWorkoutExecution.store(context).snapshot()!!)
            NativeWorkoutEditing.completeStrengthSet(context, target.exerciseId, target.setId)
            val recorded = PhoneWorkoutExecution.store(context).snapshot()!!
            assertTrue(target.resolve(recorded).set.getBoolean("done"))
            assertFalse(recorded.getBoolean("automaticEnabled"))
            assertFalse(recorded.has("transition"))
        } finally { service.destroy() }
    }

    @Test fun screenOffPreservesTheArmedWorkoutAndExplicitPauseStillStopsIt() {
        val model = model()
        model.startQuickTimedWithExercise(timed(model))
        awaitStarted(model)
        val frame = ActiveWorkoutStore.current(context)!!
        val target = target(frame)
        val service = Robolectric.buildService(IntervalTimerService::class.java).create()
        try {
            arm(service.get(), frame)
            NativeWorkoutEditing.startStopwatch(context, target, "left")
            ShadowSystemClock.advanceBy(Duration.ofSeconds(2))
            model.onAppBackground()
            val background = PhoneWorkoutExecution.store(context).snapshot()!!
            assertFalse(background.optBoolean("workoutPaused"))
            assertEquals(frame.optLong("pauseRevision"), background.optLong("pauseRevision"))
            assertTrue(NativeSetStopwatch.running(background.getJSONObject(NativeSetStopwatch.FIELD)))
            ShadowSystemClock.advanceBy(Duration.ofSeconds(3))
            assertTrue(NativeSetStopwatch.elapsed(background.getJSONObject(NativeSetStopwatch.FIELD)) >= 5_000)
            assertTrue(model.pauseActiveWorkout())
            val paused = PhoneWorkoutExecution.store(context).snapshot()!!
            assertTrue(paused.optBoolean("workoutPaused"))
            assertFalse(NativeSetStopwatch.running(paused.getJSONObject(NativeSetStopwatch.FIELD)))
            assertTrue(paused.optLong("pauseRevision") > background.optLong("pauseRevision"))
        } finally { service.destroy() }
    }

    @Test fun repeatedQuickTimedStartKeepsTheCanonicalWorkoutAndStableSetIds() {
        val model = model()
        model.startQuickTimedWithExercise(timed(model))
        awaitStarted(model)
        val first = ActiveWorkoutStore.current(context)!!
        model.startQuickTimedWithExercise(timed(model))
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(first.getString("workoutId"), model.uiState.value.activeWorkoutId)
        val current = ActiveWorkoutStore.current(context)!!
        assertEquals(first.getLong("generation"), current.getLong("generation"))
        assertEquals(target(first), target(current))
        assertEquals(current.getString("workoutId"), PhoneWorkoutExecution.store(context).snapshot()!!.getString("workoutId"))
    }

    @Test fun timedStartWhileStrengthIsActiveReopensThatSessionWithoutPhantomUi() {
        val model = model()
        model.startQuickStrengthWithExercise(strength(model))
        await { model.uiState.value.isWorkoutSessionActive }
        val first = ActiveWorkoutStore.current(context)!!
        model.startQuickTimedWithExercise(timed(model))
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(first.getString("workoutId"), model.uiState.value.activeWorkoutId)
        assertEquals(SubScreen.ACTIVE_STRENGTH, model.uiState.value.currentSubScreen)
        assertEquals(target(first), target(ActiveWorkoutStore.current(context)!!))
    }

    @Test fun swappingBilateralExerciseKeepsTheNativeAndDisplayedMeasurementMetadataTogether() {
        val model = model()
        model.startQuickTimedWithExercise(timed(model))
        awaitStarted(model)
        val before = ActiveWorkoutStore.current(context)!!
        val replacement = strength(model)
        model.switchCurrentActiveExercise(replacement)
        await { model.uiState.value.activeWorkoutExercises.getOrNull(model.uiState.value.activeExerciseIndex)?.id == replacement.id }
        val after = ActiveWorkoutStore.current(context)!!
        assertEquals(before.getString("workoutId"), after.getString("workoutId"))
        assertEquals(before.getLong("generation"), after.getLong("generation"))
        assertEquals(replacement.id, target(after).exerciseId)
        assertEquals(replacement.measurementType, after.getJSONArray("exercises").getJSONObject(0).getString("measurementType"))
        assertEquals(SubScreen.ACTIVE_STRENGTH, model.uiState.value.activeWorkoutSubScreen)
    }

    @Test fun repeatedNativeStartCannotImplicitlyStopOrRecordTheRunningSide() {
        val model = model()
        model.startQuickTimedWithExercise(timed(model))
        awaitStarted(model)
        val frame = ActiveWorkoutStore.current(context)!!
        val service = Robolectric.buildService(IntervalTimerService::class.java).create()
        try {
            arm(service.get(), frame)
            val target = target(frame)
            val started = NativeWorkoutEditing.startStopwatch(context, target, "left")
            val clockId = started.getJSONObject(NativeSetStopwatch.FIELD).getString("id")
            ShadowSystemClock.advanceBy(Duration.ofSeconds(2))
            val repeated = NativeWorkoutEditing.startStopwatch(context, target, "left")
            assertEquals(clockId, repeated.getJSONObject(NativeSetStopwatch.FIELD).getString("id"))
            assertTrue(NativeSetStopwatch.running(repeated.getJSONObject(NativeSetStopwatch.FIELD)))
            assertTrue(NativeSetStopwatch.elapsed(repeated.getJSONObject(NativeSetStopwatch.FIELD)) >= 2_000)
            assertFalse(target.resolve(repeated).set.optBoolean("done"))
        } finally { service.destroy() }
    }

    @Test fun closingNativeWorkoutClearsBothStudioAndMeasurementProjections() {
        val model = model()
        model.startQuickTimedWithExercise(timed(model))
        awaitStarted(model)
        val measurement = nativeModel()
        val before = ActiveWorkoutStore.current(context)!!
        native { TrainPilotWorkoutFinalization(context, db).discardWorkout(before) }
        shadowOf(Looper.getMainLooper()).idle()
        assertFalse(model.uiState.value.isWorkoutSessionActive)
        assertEquals("", model.uiState.value.activeWorkoutId)
        assertEquals("", measurement.uiState.value.workoutId)
        assertTrue(measurement.uiState.value.exercises.isEmpty())
        assertFalse(PhoneWorkoutExecution.store(context).snapshot()!!.optBoolean("active"))
    }

    @Test fun librarySwitchUsesCanonicalMetadataInBothDirectionsAndCanBeReopened() {
        val model = model()
        model.startQuickTimedWithExercise(timed(model)); awaitStarted(model)
        val before = ActiveWorkoutStore.current(context)!!
        val weighted = strength(model)
        model.openActiveExerciseLibrary()
        assertEquals(SubScreen.EXERCISE_LIBRARY, model.uiState.value.currentSubScreen)
        model.selectLibraryExercise(weighted)
        await { model.uiState.value.currentSubScreen == SubScreen.ACTIVE_STRENGTH }
        assertEquals(weighted.id, target(ActiveWorkoutStore.current(context)!!).exerciseId)
        assertEquals(before.getString("workoutId"), model.uiState.value.activeWorkoutId)
        assertEquals(before.getLong("generation"), ActiveWorkoutStore.current(context)!!.getLong("generation"))
        model.openActiveExerciseLibrary(); model.selectLibraryExercise(timed(model))
        await { model.uiState.value.currentSubScreen == SubScreen.ACTIVE_BILATERAL }
        val reloaded = this.model()
        assertEquals(SubScreen.ACTIVE_BILATERAL, reloaded.uiState.value.activeWorkoutSubScreen)
        assertEquals(target(ActiveWorkoutStore.current(context)!!).exerciseId, reloaded.uiState.value.selectedExerciseId)
    }

    @Test fun replacingAndRemovingAnExerciseKeepTheQueueAndRecordedSetsConsistent() {
        val vm = model()
        val (original, retained, replacement) = vm.uiState.value.exercises.filter { !it.isTimed && !it.isBilateral }.take(3)
        vm.startWorkoutWithExercises(listOf(original, retained))
        await { vm.uiState.value.isWorkoutSessionActive }
        vm.toggleSetCompleted(1)
        await { vm.uiState.value.activeSets.first().completed }
        val initial = ActiveWorkoutStore.current(context)!!
        val setId = target(initial).setId

        vm.openActiveExerciseLibrary()
        vm.selectLibraryExercise(replacement)
        await { vm.uiState.value.currentSubScreen == SubScreen.ACTIVE_STRENGTH && !vm.uiState.value.exerciseSwapMode }
        assertEquals(listOf(replacement.id, retained.id), vm.uiState.value.activeWorkoutExercises.map { it.id })
        assertEquals(0, vm.uiState.value.activeExerciseIndex)
        val swapped = ActiveWorkoutStore.current(context)!!
        assertEquals(initial.getString("workoutId"), swapped.getString("workoutId"))
        assertEquals(initial.getLong("generation"), swapped.getLong("generation"))
        assertTrue(target(initial).resolve(swapped).set.getBoolean("done"))
        assertEquals(listOf(replacement.id, retained.id), model().uiState.value.activeWorkoutExercises.map { it.id })

        vm.openActiveExerciseLibrary()
        vm.removeCurrentExerciseFromWorkout()
        await { vm.uiState.value.currentSubScreen == SubScreen.ACTIVE_STRENGTH && !vm.uiState.value.exerciseSwapMode }
        assertEquals(listOf(retained.id), vm.uiState.value.activeWorkoutExercises.map { it.id })
        val current = ActiveWorkoutStore.current(context)!!
        val saved = native { TrainPilotWorkoutFinalization(context, db).finishWorkout(current) }
        val history = saved.history.getJSONArray("exercises")
        assertEquals(listOf(retained.id, original.id), (0 until history.length()).map { history.getJSONObject(it).getString("id") })
        val recorded = history.getJSONObject(1).getJSONArray("sets")
        assertEquals(1, recorded.length())
        assertEquals(setId, recorded.getJSONObject(0).getString("setId"))
        assertTrue(recorded.getJSONObject(0).getBoolean("done"))
    }

    @Test fun partiallyRecordedSideSurvivesSwapAndItsLateCallbacksCannotTargetTheNewExercise() {
        val model = model()
        model.startQuickTimedWithExercise(timed(model)); awaitStarted(model)
        val before = ActiveWorkoutStore.current(context)!!
        val service = Robolectric.buildService(IntervalTimerService::class.java).create()
        try {
            arm(service.get(), before)
            val previous = target(before)
            NativeWorkoutEditing.startStopwatch(context, previous, "left")
            ShadowSystemClock.advanceBy(Duration.ofSeconds(3))
            val recorded = NativeWorkoutEditing.stopStopwatch(context, previous)
            val originalSet = previous.resolve(recorded).set.toString()
            model.openActiveExerciseLibrary(); model.selectLibraryExercise(strength(model))
            await { model.uiState.value.currentSubScreen == SubScreen.ACTIVE_STRENGTH }
            val changed = ActiveWorkoutStore.current(context)!!
            assertEquals(originalSet, previous.resolve(changed).set.toString())
            assertNotEquals(previous.setId, target(changed).setId)
            assertFalse(target(changed).resolve(changed).set.optBoolean("done"))
            assertThrows(IllegalStateException::class.java) { NativeWorkoutEditing.startStopwatch(context, previous, "right") }
            assertThrows(IllegalStateException::class.java) { NativeWorkoutEditing.stopStopwatch(context, previous) }
            assertEquals(originalSet, previous.resolve(PhoneWorkoutExecution.store(context).snapshot()!!).set.toString())
        } finally { service.destroy() }
    }

    @Test fun completeCatalogReadDoesNotAcquireWriteLeaseAndStillWorksInsideReplacement() {
        val readerJob = SupervisorJob()
        val readers = CoroutineScope(readerJob + Dispatchers.IO)
        try {
            native {
                TrainPilotDatabase.ensureBuiltinCatalogSeeded(db, context)
                NativeDataReplacement.mutate(context) {
                    // This detached reader must finish while the write lease is held;
                    // queuing another no-op writer would time out and block restore admission.
                    withTimeout(10_000) {
                        readers.async { TrainPilotDatabase.ensureBuiltinCatalogSeeded(db, context) }.await()
                    }
                }
                // Real replacement access still follows the existing inherited lease path.
                NativeDataReplacement.exclusively(context) {
                    TrainPilotDatabase.ensureBuiltinCatalogSeeded(db, context)
                }
                assertTrue(db.exerciseLibraryDao().getExerciseIds().containsAll(TrainPilotDatabase.defaultExercises().map { it.id }))
                assertTrue(db.programDao().getProgramIds().containsAll(TrainPilotDatabase.defaultPrograms().first.map { it.id }))
            }
        } finally {
            readerJob.cancel()
            native { readerJob.join() }
        }
    }

    @Test fun staleLibrarySelectionAfterDiscardRestoreAndNewStartCannotEditTheNewSession() {
        val model = model()
        model.startQuickTimedWithExercise(timed(model)); awaitStarted(model)
        val first = ActiveWorkoutStore.current(context)!!
        model.openActiveExerciseLibrary()
        native { TrainPilotWorkoutFinalization(context, db).discardWorkout(first) }
        native { NativeDataReplacement.exclusively(context) { } }
        model.startQuickStrengthWithExercise(strength(model)); awaitStarted(model)
        val second = ActiveWorkoutStore.current(context)!!
        model.selectLibraryExercise(timed(model))
        await { model.uiState.value.statusBannerMessage != null }
        assertEquals(second.getString("workoutId"), model.uiState.value.activeWorkoutId)
        assertEquals(second.getJSONArray("exercises").toString(), PhoneWorkoutExecution.store(context).snapshot()!!.getJSONArray("exercises").toString())
        assertNotEquals(first.getString("workoutId"), second.getString("workoutId"))
    }

    @Test fun singleStopwatchPauseReopenResumeAndRecordUseOnlyMeasuredTimeOnce() {
        val model = model()
        val single = model.uiState.value.exercises.first { it.measurementType == "time" && it.isTimed && !it.isBilateral }
        model.startQuickTimedWithExercise(single); awaitStarted(model)
        val frame = ActiveWorkoutStore.current(context)!!
        val service = Robolectric.buildService(IntervalTimerService::class.java).create()
        try {
            arm(service.get(), frame)
            val measurement = nativeModel()
            val target = target(frame)
            measurement.startSetStopwatch(target, "single")
            await { measurement.uiState.value.stopwatchRunning }
            ShadowSystemClock.advanceBy(Duration.ofSeconds(2))
            measurement.pauseSetStopwatch(target)
            assertFalse(target.resolve(PhoneWorkoutExecution.store(context).snapshot()!!).set.optBoolean("done"))
            ShadowSystemClock.advanceBy(Duration.ofSeconds(30))
            val reopened = nativeModel()
            assertEquals(2L, reopened.uiState.value.stopwatchSeconds)
            reopened.startSetStopwatch(target, "single")
            await { reopened.uiState.value.stopwatchRunning }
            ShadowSystemClock.advanceBy(Duration.ofSeconds(3))
            reopened.pauseSetStopwatch(target)
            ShadowSystemClock.advanceBy(Duration.ofSeconds(10))
            reopened.recordSetStopwatch(target, "single")
            val recorded = PhoneWorkoutExecution.store(context).snapshot()!!
            assertEquals("5", target.resolve(recorded).set.getString("reps"))
            assertTrue(target.resolve(recorded).set.getBoolean("done"))
            reopened.recordSetStopwatch(target, "single")
            assertEquals(recorded.getLong("executionRevision"), PhoneWorkoutExecution.store(context).snapshot()!!.getLong("executionRevision"))
        } finally { service.destroy() }
    }

    @Test fun bilateralZeroStopAndFirstSideNeverCompleteAndDoubleRecordIsIdempotent() {
        val model = model()
        model.startQuickTimedWithExercise(timed(model)); awaitStarted(model)
        val frame = ActiveWorkoutStore.current(context)!!
        val service = Robolectric.buildService(IntervalTimerService::class.java).create()
        try {
            arm(service.get(), frame)
            val target = target(frame)
            NativeWorkoutEditing.startStopwatch(context, target, "left")
            val zero = NativeWorkoutEditing.stopStopwatch(context, target)
            assertFalse(target.resolve(zero).set.optBoolean("done"))
            assertEquals(0L, target.resolve(zero).set.optLong("leftSeconds"))
            NativeWorkoutEditing.startStopwatch(context, target, "left")
            ShadowSystemClock.advanceBy(Duration.ofSeconds(2))
            val left = NativeWorkoutEditing.stopStopwatch(context, target)
            assertFalse(target.resolve(left).set.optBoolean("done"))
            assertEquals(2L, target.resolve(left).set.optLong("leftSeconds"))
            assertEquals(left.getLong("executionRevision"), NativeWorkoutEditing.stopStopwatch(context, target).getLong("executionRevision"))
            NativeWorkoutEditing.startStopwatch(context, target, "right")
            ShadowSystemClock.advanceBy(Duration.ofSeconds(4))
            val both = NativeWorkoutEditing.stopStopwatch(context, target)
            assertTrue(target.resolve(both).set.optBoolean("done"))
            assertEquals(4L, target.resolve(both).set.optLong("rightSeconds"))
            assertEquals(both.getLong("executionRevision"), NativeWorkoutEditing.stopStopwatch(context, target).getLong("executionRevision"))
        } finally { service.destroy() }
    }

    @Test fun explicitStartWaitsForForegroundArmingWithoutRequiringASecondTap() {
        val model = model()
        model.startQuickTimedWithExercise(timed(model)); awaitStarted(model)
        val frame = ActiveWorkoutStore.current(context)!!
        val measurement = nativeModel()
        measurement.startSetStopwatch(target(frame), "left")
        shadowOf(Looper.getMainLooper()).idle()
        assertFalse(measurement.uiState.value.stopwatchRunning)
        val service = Robolectric.buildService(IntervalTimerService::class.java).create()
        try {
            arm(service.get(), frame)
            await {
                shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50))
                measurement.uiState.value.stopwatchRunning
            }
            assertTrue(measurement.uiState.value.stopwatchRunning)
            assertFalse(target(frame).resolve(PhoneWorkoutExecution.store(context).snapshot()!!).set.optBoolean("done"))
        } finally { service.destroy() }
    }

    @Test fun unavailableForegroundArmingReturnsAVisibleReasonAndNeverCreatesMeasuredTime() {
        val model = model()
        model.startQuickTimedWithExercise(timed(model)); awaitStarted(model)
        val frame = ActiveWorkoutStore.current(context)!!
        val measurement = nativeModel()
        measurement.startSetStopwatch(target(frame), "left")
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(3))
        assertFalse(measurement.uiState.value.stopwatchRunning)
        assertTrue(measurement.uiState.value.statusMessage.orEmpty().contains("háttéridőzítő"))
        assertFalse(PhoneWorkoutExecution.store(context).snapshot()!!.has(NativeSetStopwatch.FIELD))
        assertFalse(target(frame).resolve(PhoneWorkoutExecution.store(context).snapshot()!!).set.optBoolean("done"))
    }

    @Test fun duplicateAndLateDiscardCannotDeleteANewerSession() {
        val model = model()
        model.startQuickTimedWithExercise(timed(model)); awaitStarted(model)
        val first = ActiveWorkoutStore.current(context)!!
        val firstId = first.getString("workoutId")
        model.stopActiveWorkoutSession(firstId, first.getLong("generation"))
        model.stopActiveWorkoutSession(firstId, first.getLong("generation"))
        await { !model.uiState.value.isSavingWorkout && !model.uiState.value.isWorkoutSessionActive }
        val tombstone = native { db.workoutHistoryDao().getTombstones().single() }
        model.stopActiveWorkoutSession(firstId, first.getLong("generation"))
        await { !model.uiState.value.isSavingWorkout }
        assertEquals(tombstone, native { db.workoutHistoryDao().getTombstones().single() })
        model.startQuickStrengthWithExercise(strength(model)); awaitStarted(model)
        val second = ActiveWorkoutStore.current(context)!!
        model.stopActiveWorkoutSession(firstId, first.getLong("generation"))
        await { !model.uiState.value.isSavingWorkout }
        assertTrue(PhoneWorkoutExecution.store(context).snapshot()!!.getBoolean("active"))
        assertEquals(second.getString("workoutId"), ActiveWorkoutStore.current(context)!!.getString("workoutId"))
        assertEquals(tombstone, native { db.workoutHistoryDao().getTombstones().single() })
    }

    @Test fun explicitManualSecondsCanBeRecordedWithoutInventingMeasuredWork() {
        val model = model()
        val single = model.uiState.value.exercises.first { it.measurementType == "time" && it.isTimed && !it.isBilateral }
        model.startQuickTimedWithExercise(single); awaitStarted(model)
        val frame = ActiveWorkoutStore.current(context)!!
        // Explicit recording still requires the real editor's armed controller.
        // Manual seconds must not bypass this lifetime/ownership contract.
        val service = Robolectric.buildService(IntervalTimerService::class.java).create()
        try {
            arm(service.get(), frame)
            val measurement = nativeModel()
            val target = target(frame)
            measurement.adjustSetStopwatch(target, "single", 15)
            measurement.adjustSetStopwatch(target, "single", -5)
            val adjusted = PhoneWorkoutExecution.store(context).snapshot()!!
            assertFalse(NativeSetStopwatch.running(adjusted.getJSONObject(NativeSetStopwatch.FIELD)))
            assertEquals(10_000L, NativeSetStopwatch.elapsed(adjusted.getJSONObject(NativeSetStopwatch.FIELD)))
            assertEquals(0L, NativeMeasuredTime.summary(adjusted).workMs)
            measurement.recordSetStopwatch(target, "single")
            val recorded = PhoneWorkoutExecution.store(context).snapshot()!!
            assertEquals("10", target.resolve(recorded).set.getString("reps"))
            assertTrue(target.resolve(recorded).set.getBoolean("done"))
            assertEquals(0L, NativeMeasuredTime.summary(recorded).workMs)
        } finally { service.destroy() }
    }

    @Test fun watchFinishWhilePhoneOwnsSessionSavesCanonicalSetsAndRefreshesBoundJournal() {
        finishFromWatchRequest(watchOwns = false)
    }

    @Test fun watchOwnedFinishClosesSuspendedPhoneExecutionAndRefreshesBoundJournal() {
        finishFromWatchRequest(watchOwns = true)
    }

    private fun finishFromWatchRequest(watchOwns: Boolean) {
        val model = model()
        model.startQuickStrengthWithExercise(strength(model))
        awaitStarted(model)
        var frame = PhoneWorkoutExecution.store(context).snapshot()!!
        val target = target(frame)
        target.resolve(frame).set.put("reps", "12").put("weight", 10)
        PhoneWorkoutExecution.store(context).prepare(frame, frame.getLong("executionRevision"))
        val service = Robolectric.buildService(IntervalTimerService::class.java).create()
        try {
            arm(service.get(), PhoneWorkoutExecution.store(context).snapshot()!!)
            NativeWorkoutEditing.completeStrengthSet(context, target.exerciseId, target.setId)
            frame = NativeWorkoutEditing.project(context)
            if (watchOwns) {
                // Committed handoff leaves the phone's edit fence suspended.
                frame = JSONObject(frame.toString()).put("timerOwner", "watch").put("ownerEpoch193", 1)
                    .put("handoff193", JSONObject().put("state", "committed"))
                ActiveWorkoutStore.saveOwned(context, frame)
                PhoneWorkoutExecution.store(context).suspendCommands(true)
            }
            val watchSnapshot = JSONObject(frame.toString())
            if (!watchOwns) target.resolve(watchSnapshot).set.put("weight", 999).put("reps", "999")
            val request = JSONObject().put("schema", 1).put("action", "finishWorkout").put("confirmed", true)
                .put("workoutId", target.workoutId).put("ownerEpoch193", frame.optLong("ownerEpoch193"))
                .put("sequence", 1).put("finalSnapshot", watchSnapshot)
                .put("healthSummary", JSONObject().put("source", "wear-test").put("workoutId", target.workoutId))
            if (!watchOwns) assertTrue(NativeWatchFinishAdmission.isPhoneOwnedRequest(request, frame))
            val input = if (watchOwns) watchSnapshot else NativeWorkoutEditing.project(context)
            input.put("finished", java.time.Instant.now().toString())
            // A late owner epoch must fail before freezing or writing this active session.
            val staleInput = JSONObject(input.toString()).put("ownerEpoch193", frame.optLong("ownerEpoch193") - 1)
            val staleRequest = JSONObject(request.toString()).put("ownerEpoch193", frame.optLong("ownerEpoch193") - 1)
            assertTrue(runCatching { native { TrainPilotWorkoutFinalization(context, db).finishWorkout(
                staleInput, fromWatch = watchOwns, phoneOwnedWatchRequest = staleRequest.takeUnless { watchOwns }) } }.isFailure)
            assertTrue(ActiveWorkoutStore.current(context)!!.optBoolean("active"))
            assertNull(native { db.workoutHistoryDao().getWorkoutWithDetails(target.workoutId) })
            val saved = native { TrainPilotWorkoutFinalization(context, db).finishWorkout(input,
                fromWatch = watchOwns, phoneOwnedWatchRequest = request.takeUnless { watchOwns }) }
            assertFalse(ActiveWorkoutStore.current(context)!!.optBoolean("active"))
            assertFalse(PhoneWorkoutExecution.store(context).snapshot()!!.optBoolean("active"))
            assertFalse(PhoneWorkoutExecution.store(context).commandsSuspended())
            val persisted = native { db.workoutHistoryDao().getWorkoutWithDetails(target.workoutId)!! }
            val raw = JSONObject(persisted.workout.rawJson)
            val set = raw.getJSONArray("exercises").getJSONObject(0).getJSONArray("sets").getJSONObject(0)
            assertTrue(set.getBoolean("done"))
            assertEquals(10.0, set.getDouble("weight"), 0.0)
            assertEquals("12", set.getString("reps"))
            if (!watchOwns) assertEquals("wear-test", raw.getJSONObject("wear").getString("source"))
            assertTrue(NativeWatchFinishAdmission.isSavedRetry(request, saved.history,
                ActiveWorkoutStore.current(context), PhoneWorkoutExecution.store(context).snapshot()))
            await { !model.uiState.value.isWorkoutSessionActive && model.uiState.value.loggedWorkouts.isNotEmpty() }
            assertEquals(1, model.uiState.value.loggedWorkouts.size)
        } finally { service.destroy() }
    }

    @Test fun watchCompleteSetStartsPhoneRestTimerAndPhoneNextExerciseAdvancesCanonicalExerciseWithoutLag() {
        val model = model()
        val first = strength(model)
        val second = timed(model)
        model.startWorkoutWithExercises(listOf(first, second))
        awaitStarted(model)
        assertFalse(model.uiState.value.restTimerRunning)

        // 1. Watch completes set 1 of exercise 0 while phone owns the workout -> phone rest timer starts immediately!
        val frame = ActiveWorkoutStore.current(context)!!
        val target = target(frame)
        val completeCmd = JSONObject()
            .put("action", "completeSet")
            .put("commandId", "watch-complete-1")
            .put("workoutId", target.workoutId)
            .put("ownerEpoch193", frame.optLong("ownerEpoch193"))
            .put("pauseRevision", frame.optLong("pauseRevision"))
            .put("sequence", 10L)
            .put("exerciseIndex", 0)
            .put("exerciseId", target.exerciseId)
            .put("setIndex", 0)
            .put("setId", target.setId)
            .put("reps", "12")
            .put("weight", "20")
        WearSyncRepository.commitWatchEditorMutation(context, frame, completeCmd)
        await { model.uiState.value.restTimerRunning && model.uiState.value.activeSets.first().completed }
        assertTrue(model.uiState.value.restTimerRemainingSec in 1..model.uiState.value.defaultRestSec)
        assertTrue(model.uiState.value.restTimerEndEpochMs > System.currentTimeMillis())
        assertTrue(ActiveWorkoutStore.current(context)!!.optLong("restEndAt") > System.currentTimeMillis())
        assertEquals(10L, ActiveWorkoutStore.current(context)!!.optLong("localSequence"))

        // 2. Phone advances to next exercise via nextActiveExercise() -> canonical currentExercise and selectionRevision advance immediately, and localSequence is preserved!
        val revBefore = PhoneWorkoutExecution.store(context).snapshot()!!.optLong("selectionRevision")
        model.nextActiveExercise()
        await {
            model.uiState.value.activeExerciseIndex == 1 &&
                ActiveWorkoutStore.current(context)!!.optInt("currentExercise") == 1
        }
        val afterNext = ActiveWorkoutStore.current(context)!!
        val durableAfterNext = PhoneWorkoutExecution.store(context).snapshot()!!
        assertEquals(1, afterNext.getInt("currentExercise"))
        assertEquals(1, durableAfterNext.getInt("currentExercise"))
        assertTrue(durableAfterNext.optLong("selectionRevision") > revBefore)
        assertEquals(10L, afterNext.optLong("localSequence"))
    }

    @Test fun rapidPaletteSelectionsPersistTheLastPaletteWithCorrectArgbColors() {
        val model = model()
        for (id in listOf(1, 9, 17, 25, 32)) model.selectPalette(id)
        val palette = com.example.ui.theme.TrainPilotPalettes.getById(32)
        await { native { TrainPilotSettingsStore(context).current() }.themeKey == palette.key }
        val saved = native { TrainPilotSettingsStore(context).current() }
        assertEquals("#%06x".format(java.util.Locale.ROOT, palette.primary.toArgb() and 0xFFFFFF), saved.themeAccent)
        assertEquals("#%06x".format(java.util.Locale.ROOT, palette.secondary.toArgb() and 0xFFFFFF), saved.themeAccent2)
    }

    @Test fun staleAutomationRemainderCannotRestartAnExpiredAbsoluteRest() {
        val model = model()
        model.startQuickStrengthWithExercise(strength(model)); awaitStarted(model)
        val frame = JSONObject(ActiveWorkoutStore.current(context)!!.toString())
            .put("restEndAt", 0L).put("automation", JSONObject().put("phase", "rest")
                .put("paused", false).put("deadlineAt", System.currentTimeMillis() - 5_000L).put("remainingMs", 30_000L))
        ActiveWorkoutStore.saveOwned(context, frame)
        shadowOf(Looper.getMainLooper()).idle()
        assertFalse(model.uiState.value.restTimerRunning)
    }

    @Test fun goalsReportSuccessOnlyAfterRoomCommitAndReloadTheSelectedPeriod() {
        val model = model()
        model.updateGoals(25, com.example.model.WorkoutGoalPeriod.MONTHLY, 9_000)
        await { model.uiState.value.workoutGoalTarget == 25 }
        val persisted = JSONObject(native { db.keyValueDocumentDao().getDocument("native:userGoals")!! }.json)
        assertEquals(25, persisted.getInt("workoutGoalTarget"))
        assertEquals("monthly", persisted.getString("workoutGoalPeriod"))
        val reopened = model()
        await { reopened.uiState.value.workoutGoalTarget == 25 }
        assertEquals(com.example.model.WorkoutGoalPeriod.MONTHLY, reopened.uiState.value.workoutGoalPeriod)
    }

    @Test fun failedGoalWriteKeepsPreviousGoalsAndReportsAnError() {
        val model = model()
        val previous = model.uiState.value.workoutGoalTarget
        native { db.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER reject_goals BEFORE INSERT ON kv_documents WHEN NEW.doc_key = 'native:userGoals' BEGIN SELECT RAISE(ABORT, 'fixture write failure'); END") }
        model.updateGoals(7, com.example.model.WorkoutGoalPeriod.MONTHLY, 9_000)
        await { model.uiState.value.statusBannerMessage?.contains("célok mentése nem sikerült") == true }
        assertEquals(previous, model.uiState.value.workoutGoalTarget)
        assertNull(native { db.keyValueDocumentDao().getDocument("native:userGoals") })
    }

    @Test fun goalEditDuringReplacementCannotWriteIntoRestoredDataset() {
        val model = model()
        native { NativeDataReplacement.exclusively(context) {
            withContext(Dispatchers.Main.immediate) { model.updateGoals(7, com.example.model.WorkoutGoalPeriod.MONTHLY, 9_000) }
        } }
        assertNull(native { db.keyValueDocumentDao().getDocument("native:userGoals") })
        assertTrue(model.uiState.value.statusBannerMessage!!.contains("célok mentése nem sikerült"))
    }

    @Test fun watchOwnedRestControlsCannotMutateThePhoneDraftOrReportSaveErrors() {
        val model = model()
        model.startQuickStrengthWithExercise(strength(model)); awaitStarted(model)
        val frame = JSONObject(ActiveWorkoutStore.current(context)!!.toString())
            .put("timerOwner", "watch").put("restEndAt", System.currentTimeMillis() + 90_000L)
        ActiveWorkoutStore.saveOwned(context, frame)
        PhoneWorkoutExecution.store(context).suspendCommands(true)
        await { !model.uiState.value.phoneControlsWorkout && model.uiState.value.restTimerRunning }
        val before = ActiveWorkoutStore.current(context)!!.toString()
        val remaining = model.uiState.value.restTimerRemainingSec
        model.clearBannerMessage()
        model.adjustRestTimer(15); model.toggleRestTimerRunning(); model.skipRestTimer()
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(before, ActiveWorkoutStore.current(context)!!.toString())
        assertEquals(remaining, model.uiState.value.restTimerRemainingSec)
        assertTrue(model.uiState.value.restTimerRunning)
        assertNull(model.uiState.value.statusBannerMessage)
    }

    @Test fun watchOwnedSetEditsCannotChangeThePhoneDraftOrStartRest() {
        val model = model()
        model.startQuickStrengthWithExercise(strength(model)); awaitStarted(model)
        model.toggleSetCompleted(1)
        await { ActiveWorkoutStore.current(context)!!.getJSONArray("exercises").getJSONObject(0)
            .getJSONArray("sets").getJSONObject(0).optBoolean("done") }
        ActiveWorkoutStore.saveOwned(context, JSONObject(ActiveWorkoutStore.current(context)!!.toString())
            .put("timerOwner", "watch"))
        PhoneWorkoutExecution.store(context).suspendCommands(true)
        await { !model.uiState.value.phoneControlsWorkout }
        assertSetEditsRejected(model)
    }

    @Test fun suspendedNativeCommandsRejectSetEditsEvenBeforeTheUiMirrorsOwnership() {
        val model = model()
        model.startQuickStrengthWithExercise(strength(model)); awaitStarted(model)
        assertTrue(model.uiState.value.phoneControlsWorkout)
        PhoneWorkoutExecution.store(context).suspendCommands(true)
        assertSetEditsRejected(model)
    }

    private fun assertSetEditsRejected(model: TrainPilotViewModel) {
        model.clearBannerMessage()
        val before = model.uiState.value
        val durable = ActiveWorkoutStore.current(context)!!.toString()
        val edits = listOf<() -> Unit>(
            { model.toggleSetCompleted(1) },
            { model.adjustSetValues(1, 10f, 2, 1) },
            { model.updateSetValuesExact(1, 20f, 8, 1) },
            { model.updateBilateralSetExact(1, 20, 25, 1) },
            { model.recordBilateralSideStop(true, 20, 1) },
            { model.deleteSet(1) },
            { model.addSet() },
            { model.undoLastCompletedSet() }
        )
        edits.forEach { edit ->
            edit()
            shadowOf(Looper.getMainLooper()).idle()
            val after = model.uiState.value
            assertEquals(before.activeSets, after.activeSets)
            assertEquals(before.activeSetsByExerciseId, after.activeSetsByExerciseId)
            assertEquals(before.restTimerRunning, after.restTimerRunning)
            assertEquals(before.restTimerEndEpochMs, after.restTimerEndEpochMs)
            assertEquals(before.bilateralLeftSec, after.bilateralLeftSec)
            assertEquals(durable, ActiveWorkoutStore.current(context)!!.toString())
            assertNull(after.statusBannerMessage)
        }
    }

    private fun awaitStarted(model: TrainPilotViewModel) {
        await { ActiveWorkoutStore.current(context)?.let { it.optBoolean("active") &&
            model.uiState.value.activeWorkoutId == it.optString("workoutId") && model.uiState.value.isWorkoutSessionActive } == true }
    }

    private fun arm(service: IntervalTimerService, frame: JSONObject) {
        service.onStartCommand(Intent(context, IntervalTimerService::class.java).apply {
            action = IntervalTimerService.ARM
            putExtra("workoutId", frame.getString("workoutId")); putExtra("generation", frame.getLong("generation"))
        }, 0, 1)
        assertTrue(IntervalTimerService.armed(frame.getString("workoutId"), frame.getLong("generation")))
    }

    private fun await(condition: () -> Boolean) {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(30)
        while (true) {
            shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return
            check(System.nanoTime() < deadline) { "Studio session timed out" }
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
                catch (_: TimeoutException) { check(System.nanoTime() < deadline) { "Native session operation timed out" } }
            }
        } finally { future.cancel(true); worker.shutdownNow() }
    }
}
