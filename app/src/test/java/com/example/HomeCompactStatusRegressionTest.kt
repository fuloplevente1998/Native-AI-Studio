package com.example

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.example.localization.TrainPilotStrings
import com.example.model.*
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.TrainPilotTheme
import com.example.ui.viewmodel.TrainPilotUiState
import com.repforge.app.healthreadings.PulseDayReading
import com.repforge.app.healthreadings.ReadingState
import com.repforge.app.HealthJournalStore
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w480dp-h960dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class HomeCompactStatusRegressionTest {
    @get:Rule val compose = createComposeRule()
    @Test fun sixTodayCellsAndCompactCoachFitTheDefaultHomeViewport() {
        val program = TrainingProgramModel("p", "Alap A/B", "A/B", "", "", emptyList(), true, true,
            listOf(ProgramDayModel("a", "A", "Alap A", "A", 60, emptyList())))
        val state = TrainPilotUiState(profileComplete = true, programs = listOf(program),
            watchName = "Real Watch", watchConnected = true, watchAppAvailable = true,
            permissionAccess = com.example.ui.viewmodel.StudioPermissionAccess(trainPilotWearEnabled = true),
            dailySteps = 100, activeCaloriesKcal = 37, currentHrBpm = 61, restingHrBpm = 55,
            dailyHealthAvailableFields = setOf("steps", "activeCalories"),
            todayPulseReading = PulseDayReading(
                day = java.time.LocalDate.now(),
                provider = HealthJournalStore.HC,
                state = ReadingState.AVAILABLE,
                averageBpm = 61.0,
                averageDescriptionHu = "HC napi aggregált átlag",
                explanationHu = "Valós forrás szerinti napi aggregáció"
            ))
        var coach = 0
        var planner = 0
        var sync = 0
        compose.setContent { TrainPilotTheme {
            Box(Modifier.size(393.dp, 680.dp).clipToBounds().testTag("home_viewport")) {
                HomeScreen(state, TrainPilotStrings.forLanguage(AppLanguage.HU),
                    onStartOrContinueWorkout = {}, onOpenProgramDayDetails = {}, onOpenQuickWorkout = {},
                    onOpenWatchAndSync = {},
                    onOpenCoachReadiness = { coach++ }, onOpenGoalsDialog = {}, onOpenPersonalPlanner = { planner++ }, onTriggerHealthSync = { sync++ })
            }
        } }
        compose.onNodeWithTag("home_personal_planner_mini_card").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(1, planner) }
        for (key in listOf("sleep", "calories", "pulse", "steps", "workout", "recovery"))
            compose.onNodeWithTag("home_today_$key").assertIsDisplayed()
        compose.onNodeWithTag("home_today_pulse").assertTextContains("61 bpm")
        compose.onNodeWithTag("home_today_date").assertIsDisplayed()
        compose.onNodeWithTag("home_today_header_sync").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(1, sync) }
        val viewport = compose.onNodeWithTag("home_viewport").getUnclippedBoundsInRoot()
        val card = compose.onNodeWithTag("home_coach_advice_card").assertIsDisplayed()
        assertTrue("Coach should fit without scrolling at default size", card.getUnclippedBoundsInRoot().bottom <= viewport.bottom)
        compose.onNodeWithTag("home_coach_summary", useUnmergedTree = true).assertTextContains("friss adat", substring = true)
        card.performClick(); assertEquals(1, coach)
    }
    @Test fun syncFeedbackUsesActualOutcomeAndRetry() {
        var state by androidx.compose.runtime.mutableStateOf(TrainPilotUiState(language = AppLanguage.HU))
        var retries = 0
        // Let Compose settle the snapshot/recomposition/layout for each state;
        // a single manually advanced frame can precede the snapshot apply.
        compose.setContent { TrainPilotTheme {
            com.example.ui.screens.StudioTodaySyncFeedback(state, "home") { retries++ }
        } }
        compose.onNodeWithTag("home_today_sync_result").assertDoesNotExist()
        fun awaitText(label: String) {
            compose.waitUntil(5_000) {
                androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                compose.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText(label).assertIsDisplayed()
        }
        compose.runOnIdle { state = state.copy(healthSyncBusy = true) }
        awaitText("Frissítés…")
        compose.onNodeWithTag("operation_feedback_running", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("operation_feedback_success", useUnmergedTree = true).assertDoesNotExist()
        compose.runOnIdle { state = state.copy(healthSyncBusy = false, healthSyncFailed = true, healthSyncOutcome = "FAILED") }
        awaitText("Szinkron sikertelen")
        compose.onNodeWithTag("operation_feedback_failed", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("operation_feedback_success", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("home_today_sync_retry").performClick()
        compose.runOnIdle { assertEquals(1, retries); state = state.copy(healthSyncFailed = false, healthSyncPartial = true, healthSyncOutcome = "PARTIAL") }
        awaitText("Részleges szinkron")
        compose.onNodeWithTag("operation_feedback_partial", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("operation_feedback_success", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("home_today_sync_retry").assertExists()
        compose.runOnIdle { state = state.copy(healthSyncPartial = false, healthSyncOutcome = "CANCELLED") }
        awaitText("Frissítés megszakítva")
        compose.onNodeWithTag("operation_feedback_cancelled", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("operation_feedback_success", useUnmergedTree = true).assertDoesNotExist()
        compose.runOnIdle { state = state.copy(healthSyncOutcome = "SUCCESS") }
        awaitText("Mai állapot frissítve")
        compose.onNodeWithTag("operation_feedback_success", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("home_today_sync_retry").assertDoesNotExist()
    }
    @Test fun dailyPulseTrendOpensFromTodayTileWithoutRepeatedSummaryRows() {
        val state = TrainPilotUiState(todayPulseReading = PulseDayReading(
            java.time.LocalDate.now(), HealthJournalStore.HC, ReadingState.AVAILABLE,
            averageBpm = 70.0, explanationHu = "DIAGNOSTIC_NOT_IN_COLLAPSED_SUMMARY"))
        compose.setContent { TrainPilotTheme {
            com.example.ui.screens.HealthTabScreen(
                uiState = state, strings = TrainPilotStrings.forLanguage(AppLanguage.HU),
                onToggleHealthSection = {}, onSelectWeightRange = {},
                onToggleAddWeightDialog = {}, onSaveNewWeight = { _, _ -> },
                onTogglePrimaryHealthSource = {}, onTriggerHealthSync = {},
                onNavigateToSubScreen = {}, onOpenPalettePicker = {})
        } }
        compose.onNodeWithText("DIAGNOSTIC_NOT_IN_COLLAPSED_SUMMARY").assertDoesNotExist()
        compose.onNodeWithTag("health_pulse_trend_header").assertDoesNotExist()
        compose.onNodeWithTag("health_today_pulse").performClick()
        compose.onNodeWithTag("health_today_tile_expanded_card").assertExists()
        val header = compose.onNodeWithTag("health_pulse_trend_header")
        val details = compose.onNodeWithTag("health_pulse_today_details")
        header.assertExists()
        details.assertDoesNotExist()
        header.performClick()
        details.assertExists()
        header.performClick()
        details.assertDoesNotExist()
        header.performClick()
        details.assertExists()
        compose.onNodeWithTag("health_today_tile_close").performClick()
        compose.onNodeWithTag("health_today_pulse").performClick()
        header.assertExists()
        details.assertDoesNotExist()
        compose.onNodeWithTag("health_today_pulse").performClick()
        compose.onNodeWithTag("health_pulse_trend_header").assertDoesNotExist()
    }
}
