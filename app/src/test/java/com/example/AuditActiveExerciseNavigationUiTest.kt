package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.localization.TrainPilotStrings
import com.example.model.AppLanguage
import com.example.model.ExerciseItem
import com.example.model.ExerciseSetItem
import com.example.ui.screens.ActiveBilateralWorkoutScreen
import com.example.ui.screens.ActiveStrengthWorkoutScreen
import com.example.ui.screens.ActiveTimedWorkoutScreen
import com.example.ui.theme.TrainPilotTheme
import com.example.ui.viewmodel.TrainPilotUiState
import com.repforge.app.StudioRestTimer
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w800dp-h1000dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class AuditActiveExerciseNavigationUiTest {
    @get:Rule val compose = createComposeRule()
    private val strings = TrainPilotStrings.forLanguage(AppLanguage.HU)
    private val exercises = listOf(ExerciseItem("first", "Első gyakorlat"), ExerciseItem("second", "Második gyakorlat"))

    @Test fun strengthNavigationRespectsOwnershipPendingAndSaving() = checkNavigation("strength")
    @Test fun timedNavigationRespectsOwnershipPendingAndSaving() = checkNavigation("timed")
    @Test fun bilateralNavigationRespectsOwnershipPendingAndSaving() = checkNavigation("bilateral")

    @Test fun completingASetOpensTheNextRestCompactFromItsFirstFrame() {
        val exercise = exercises.first()
        var state by mutableStateOf(TrainPilotUiState(
            exercises = listOf(exercise), activeWorkoutExercises = listOf(exercise), selectedExerciseId = exercise.id,
            activeWorkoutId = "rest-dock", activeWorkoutGeneration = 1L, isWorkoutSessionActive = true,
            activeSets = listOf(ExerciseSetItem(1, 10f, 8, 2, false, id = "next-set")),
            restTimerRemainingSec = 30, restTimerRunning = true
        ))
        compose.setContent { TrainPilotTheme {
            ActiveStrengthWorkoutScreen(state, strings, onBack = {}, onOpenSettings = {}, onSelectMeasurementMode = {},
                onToggleSetCompleted = { number ->
                    state = StudioRestTimer.start(state.copy(activeSets = state.activeSets.map {
                        if (it.setNumber == number) it.copy(completed = true) else it
                    }))
                },
                onAdjustSetValues = { _, _, _, _ -> }, onUndoLastSet = {}, onAdjustRestTimer = {}, onToggleRestRunning = {},
                onSkipRest = { state = StudioRestTimer.skipped(state) }, onOpenExerciseDetail = {})
        } }
        val large = compose.onNodeWithTag("sticky_rest_timer_large")
        val compact = compose.onNodeWithTag("sticky_rest_timer_compact")
        val checkbox = compose.onNodeWithTag("toggle_set_1")
        compose.onNodeWithContentDescription("Pihenő kibontása").performClick()
        large.assertExists()
        compose.onNodeWithText(strings.skipAction).performClick()
        compact.assertDoesNotExist()
        large.assertDoesNotExist()
        checkbox.performScrollTo().assertIsOff()

        compose.mainClock.autoAdvance = false
        try {
            checkbox.performClick()
            repeat(8) {
                compose.mainClock.advanceTimeByFrame()
                large.assertDoesNotExist()
            }
            compact.assertIsDisplayed()
            checkbox.assertIsOn()
        } finally { compose.mainClock.autoAdvance = true }
    }

    private fun checkNavigation(mode: String) {
        var state by mutableStateOf(TrainPilotUiState(exercises = exercises, activeWorkoutExercises = exercises,
            activeWorkoutId = "workout", isWorkoutSessionActive = true, selectedExerciseId = exercises[0].id))
        var previous = 0
        var next = 0
        compose.setContent { TrainPilotTheme {
            when (mode) {
                "strength" -> ActiveStrengthWorkoutScreen(state, strings, {}, {}, {}, {}, { _, _, _, _ -> }, {},
                    {}, {}, {}, {}, onPreviousExercise = { previous++ }, onNextExercise = { next++ })
                "timed" -> ActiveTimedWorkoutScreen(state, strings, {}, {}, {},
                    onPreviousExercise = { previous++ }, onNextExercise = { next++ })
                else -> ActiveBilateralWorkoutScreen(state, strings, {}, {}, {},
                    onPreviousExercise = { previous++ }, onNextExercise = { next++ })
            }
        } }
        fun previousNode(): SemanticsNodeInteraction = when (mode) {
            "strength" -> compose.onNodeWithTag("active_prev_exercise_btn")
            "bilateral" -> compose.onNodeWithTag("bilateral_prev_exercise_btn")
            else -> compose.onNodeWithTag("timed_prev_exercise_btn")
        }
        fun nextNode(): SemanticsNodeInteraction = when (mode) {
            "strength" -> compose.onNodeWithTag("active_next_exercise_btn")
            "bilateral" -> compose.onNodeWithTag("bilateral_next_exercise_btn")
            else -> compose.onNodeWithTag("timed_next_exercise_btn")
        }
        val blocked = listOf(
            state.copy(phoneControlsWorkout = false),
            state.copy(watchControlPending = true),
            state.copy(isSavingWorkout = true)
        )
        blocked.forEach { blockedState ->
            compose.runOnIdle { state = blockedState }
            previousNode().assertIsNotEnabled().performTouchInput { click() }
            nextNode().assertIsNotEnabled().performTouchInput { click() }
            compose.runOnIdle { assertEquals(0, previous); assertEquals(0, next) }
        }
        compose.runOnIdle { state = state.copy(phoneControlsWorkout = true, watchControlPending = false, isSavingWorkout = false) }
        previousNode().assertIsEnabled().performClick()
        nextNode().assertIsEnabled().performClick()
        compose.runOnIdle { assertEquals(1, previous); assertEquals(1, next) }
    }
}
