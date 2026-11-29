package com.example

import android.content.Context
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.example.ui.components.StudioRestTimerDock
import com.example.ui.screens.StudioRestCountdown
import com.example.ui.theme.TrainPilotTheme
import com.example.ui.viewmodel.TrainPilotUiState
import com.repforge.app.ActiveWorkoutStore
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class Collector2778RegressionTest {
    @get:Rule val compose = createComposeRule()

    @Test fun countdownContinuesWhenTicksLeaveTheDisplayedSecondUnchanged() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val workoutId = "countdown-unchanged-second"
        val frame = JSONObject().put("workoutId", workoutId).put("generation", 7L).put("timerOwner", "phone")
        ActiveWorkoutStore.saveOwned(context, frame)
        var state by mutableStateOf(TrainPilotUiState(isWorkoutSessionActive = true, activeWorkoutId = workoutId,
            activeWorkoutGeneration = 7L, phoneControlsWorkout = true, restTimerRunning = true,
            restTimerRemainingSec = 12, restTimerEndEpochMs = Long.MAX_VALUE))
        var ticks = 0
        compose.mainClock.autoAdvance = false
        try {
            compose.setContent { StudioRestCountdown(state) { ticks++ } }
            compose.mainClock.advanceTimeBy(3_200L)
            compose.runOnIdle {
                assertTrue("The next tick must not depend on a new displayed second", ticks >= 3)
                state = state.copy(restTimerRunning = false)
            }
            compose.mainClock.advanceTimeBy(1_100L)
            val pausedTicks = compose.runOnIdle { ticks }
            compose.mainClock.advanceTimeBy(2_100L)
            compose.runOnIdle { assertEquals(pausedTicks, ticks) }
        } finally {
            compose.mainClock.autoAdvance = true
            ActiveWorkoutStore.clear(context)
        }
    }

    @Test fun sharedRestDockExpandsToTheLargeCardAndKeepsItsActions() {
        // 2778: the bilateral/timed screens use the same dock as strength (not a hint line).
        val calls = mutableListOf<String>()
        var large by mutableStateOf(false)
        compose.setContent { TrainPilotTheme {
            StudioRestTimerDock(TrainPilotUiState(restTimerRemainingSec = 90, restTimerRunning = true,
                phoneControlsWorkout = true), large, onLarge = { large = it },
                onAdjust = { calls += "adjust$it" }, onToggle = { calls += "toggle" }, onSkip = { calls += "skip" },
                skipLabel = "Kihagyás")
        } }
        compose.onNodeWithTag("sticky_rest_timer_compact").assertExists()
        compose.onNodeWithTag("compact_rest_expand", useUnmergedTree = true).performClick()
        compose.onNodeWithTag("sticky_rest_timer_large").assertExists()
        compose.onNodeWithText("01:30").assertExists()
        compose.onNodeWithText("+15 mp").performClick()
        compose.onNodeWithText("Kihagyás").performClick()
        compose.runOnIdle { assertEquals(listOf("adjust15", "skip"), calls) }
        // #347: the caption is gone; the arrow (spoken "Pihenő összecsukása") collapses it.
        compose.onNodeWithContentDescription("Pihenő összecsukása").performClick()
        compose.onNodeWithTag("sticky_rest_timer_compact").assertExists()
    }

    @Test fun noRestNoDock() {
        compose.setContent { TrainPilotTheme {
            StudioRestTimerDock(TrainPilotUiState(restTimerRemainingSec = 0), false, {}, {}, {}, {}, "Kihagyás")
        } }
        compose.onNodeWithTag("sticky_rest_timer_compact").assertDoesNotExist()
        compose.onNodeWithTag("sticky_rest_timer_large").assertDoesNotExist()
    }

    @Test fun timedScreenHidesTheUntouchedIdleRestButShowsARunningOne() {
        var state by mutableStateOf(TrainPilotUiState(defaultRestSec = 90))
        compose.setContent { TrainPilotTheme {
            StudioRestTimerDock(state, false, {}, {}, {}, {}, "Kihagyás")
        } }
        compose.onNodeWithTag("sticky_rest_timer_compact").assertDoesNotExist()
        compose.runOnIdle { state = com.repforge.app.StudioRestTimer.start(state) }
        compose.onNodeWithTag("sticky_rest_timer_compact").assertExists()
        compose.runOnIdle { state = com.repforge.app.StudioRestTimer.toggled(state) }
        compose.onNodeWithTag("sticky_rest_timer_compact").assertExists()
        compose.runOnIdle { state = com.repforge.app.StudioRestTimer.skipped(state) }
        compose.onNodeWithTag("sticky_rest_timer_compact").assertDoesNotExist()
        compose.runOnIdle { state = com.repforge.app.StudioRestTimer.start(state) }
        compose.onNodeWithTag("sticky_rest_timer_compact").assertExists()
    }
}
