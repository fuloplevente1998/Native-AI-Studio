package com.example

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.SubScreen
import com.example.ui.components.WorkoutLiveHost
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.example.ui.components.ActiveWorkoutLiveBar
import com.example.ui.theme.TrainPilotTheme
import com.example.ui.viewmodel.TrainPilotUiState
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 2774: the bar over every page shows the time and wires Continue / Finish like the workout screen. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h800dp-mdpi")
class ActiveWorkoutLiveBarRegressionTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test @Config(sdk = [34], qualifiers = "w852dp-h360dp-land-mdpi")
    fun landscapeRailStaysBesideContentAndRetainsWatchOwnershipGuards() {
        val state = mutableStateOf(TrainPilotUiState(isWorkoutSessionActive = true, phoneControlsWorkout = false))
        var taken = 0
        var continued = 0
        compose.setContent { TrainPilotTheme {
            WorkoutLiveHost(state.value, onContinue = { continued++ }, onFinish = {}, onDiscard = {},
                onTakeBack = { taken++ }, modifier = Modifier.testTag("workout_host"),
                glassTopInset = 64.dp, glassBottomInset = 48.dp) {
                Box(Modifier.fillMaxSize().testTag("page"))
            }
        } }
        fun bounds(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true)
            .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val page = bounds("page")
        val host = bounds("workout_host")
        val rail = bounds("floating_return_to_active_workout_bar")
        assertEquals(host.height, page.height, 1f)
        assertEquals(76f, rail.width, 1f)
        assertTrue(bounds("live_bar_finish").width >= 48f)
        assertTrue(bounds("live_bar_take_back").width >= 48f)
        assertTrue(page.right <= rail.left && rail.right <= host.right)
        assertTrue(rail.top >= host.top + 64 && rail.bottom <= host.bottom - 48)
        assertTrue(bounds("live_bar_elapsed").bottom <= bounds("live_bar_finish").top)
        assertTrue(bounds("live_bar_finish").bottom <= bounds("live_bar_take_back").top)
        compose.onNodeWithTag("live_bar_finish").assertIsNotEnabled()
        compose.onNodeWithTag("live_bar_take_back").performClick()
        compose.runOnIdle {
            assertEquals(1, taken)
            assertEquals(0, continued)
            state.value = state.value.copy(phoneControlsWorkout = true)
        }
        compose.onNodeWithTag("live_bar_continue").assertIsDisplayed().performClick()
        compose.runOnIdle {
            assertEquals(1, continued)
            state.value = state.value.copy(currentSubScreen = SubScreen.ACTIVE_STRENGTH)
        }
        compose.onNodeWithTag("floating_return_to_active_workout_bar").assertDoesNotExist()
        assertEquals(host.width, bounds("page").width, 1f)
    }

    @Test fun barShowsElapsedTimeAndWiresContinueFinishAndConfirmedDiscard() {
        var cont = 0; var finish = 0; var discard = 0
        val state = TrainPilotUiState(isWorkoutSessionActive = true,
            workoutStartedEpochMs = System.currentTimeMillis() - 65_000L)
        compose.setContent { TrainPilotTheme {
            ActiveWorkoutLiveBar(state, onContinue = { cont++ }, onFinish = { finish++ }, onDiscard = { discard++ })
        } }
        compose.onNodeWithTag("live_bar_elapsed", useUnmergedTree = true).assertTextContains("01:0", substring = true)
        compose.onNodeWithTag("live_bar_continue").performClick()
        compose.runOnIdle { assertEquals(1, cont) }
        compose.onNodeWithTag("live_bar_finish").performClick()
        compose.onNodeWithTag("live_bar_finish_sheet").assertExists()
        compose.onNodeWithTag("live_bar_finish_discard").performClick()
        compose.runOnIdle { assertEquals(0, discard) }
        compose.onNodeWithTag("live_bar_discard_confirm").performClick()
        compose.runOnIdle { assertEquals(1, discard) }
        compose.onNodeWithTag("live_bar_finish").performClick()
        compose.onNodeWithTag("live_bar_finish_save").performClick()
        compose.runOnIdle { assertEquals(1, finish) }
    }
}
