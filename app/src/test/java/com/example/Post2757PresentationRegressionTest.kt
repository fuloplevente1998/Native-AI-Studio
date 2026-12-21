package com.example

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.localization.TrainPilotStrings
import com.example.model.AppLanguage
import com.example.model.ExerciseItem
import com.example.ui.components.HomeCoachAdviceCard
import com.example.ui.components.QuickWorkoutHubSheet
import com.example.ui.screens.ExerciseLibraryScreen
import com.example.ui.screens.BackupRestoreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.TrainPilotTheme
import com.example.ui.viewmodel.TrainPilotUiState
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h900dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class Post2757PresentationRegressionTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun quickSheetHostsThePickerInTabsStartsAnExerciseAndHandsOutdoorToTheLiveScreen() {
        // 2772: one sheet with Strength / Timed / Outdoor tabs; no separate picker or GPS page.
        val strength = ExerciseItem("one", "Első gyakorlat")
        val timed = ExerciseItem("two", "Plank", isTimed = true)
        val moreTimed = (1..16).map { ExerciseItem("timed_$it", "Időzített $it", isTimed = true) }
        var tab by mutableIntStateOf(0)
        var started: ExerciseItem? = null
        var outdoor: String? = null
        var dismissed = 0
        var addRequests = 0
        val state = TrainPilotUiState(exercises = listOf(strength, timed) + moreTimed)
        compose.setContent { TrainPilotTheme {
            QuickWorkoutHubSheet(AppLanguage.HU, tab, { tab = it }, { dismissed++ }, { outdoor = it },
                strengthContent = { ExerciseLibraryScreen(state, {}, {}, {}, {}, {}, onStartExerciseNow = { started = it },
                    embedded = true, onOpenAddCustomExercise = { addRequests++ }) },
                timedContent = { ExerciseLibraryScreen(state, {}, {}, {}, {}, {}, onStartExerciseNow = { started = it },
                    embedded = true, timedOnly = true, onOpenAddCustomExercise = { addRequests++ }) })
        } }
        fun assertBodyReachesSheetBottom() {
            val sheet = compose.onNodeWithTag("quick_workout_sheet_host_body").getUnclippedBoundsInRoot()
            val body = compose.onNodeWithTag("quick_workout_body").getUnclippedBoundsInRoot()
            assertEquals("Scrollable body must use the entire space below the tabs", sheet.bottom, body.bottom)
        }

        compose.onNodeWithTag("quick_workout_sheet").assertExists()
        compose.onNodeWithText("Gyors edzés", substring = false).assertDoesNotExist()
        val header = compose.onNodeWithTag("quick_workout_header").getUnclippedBoundsInRoot()
        val close = compose.onNodeWithTag("quick_workout_close").getUnclippedBoundsInRoot()
        assertTrue(close.top >= header.top && close.bottom <= header.bottom)
        for (index in 0..2) {
            val tabBounds = compose.onNodeWithTag("quick_tab_$index").getUnclippedBoundsInRoot()
            assertTrue(tabBounds.right <= close.left && tabBounds.top >= header.top && tabBounds.bottom <= header.bottom)
        }
        assertTrue(header.bottom - header.top < 100.dp)
        assertBodyReachesSheetBottom()
        compose.onNodeWithText("Első gyakorlat").assertExists()
        compose.onNodeWithText("Plank").assertExists()
        compose.onNodeWithTag("exercise_library_add_custom_button").assertIsDisplayed().performClick()
        compose.onNodeWithTag("quick_tab_1").performClick()
        compose.onNodeWithTag("exercise_library_add_custom_button").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(1, tab); assertEquals(2, addRequests) }
        assertBodyReachesSheetBottom()
        // Timed tab lists only time-based exercises.
        compose.onNodeWithText("Első gyakorlat").assertDoesNotExist()
        compose.onNodeWithText("Plank").assertExists()
        val last = moreTimed.last()
        compose.onNodeWithTag("exercise_library_scroll").performScrollToKey(last.id)
        compose.onNodeWithTag("exercise_library_start_now_${last.id}")
            .performScrollTo().assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(last, started) }
        compose.onNodeWithTag("quick_tab_2").performClick()
        assertBodyReachesSheetBottom()
        compose.onNodeWithTag("quick_outdoor_kerékpározás").performClick()
        compose.onNodeWithTag("quick_outdoor_start").performScrollTo().performClick()
        compose.runOnIdle { assertEquals("Kerékpározás", outdoor) }
        compose.onNodeWithTag("quick_workout_close").performClick()
        compose.runOnIdle { assertEquals(1, dismissed); assertEquals(last, started) }
    }

    @Test fun liquidQuickHeaderKeepsModesAndCloseInOneRow() {
        var tab by mutableIntStateOf(0)
        var closed = false
        compose.setContent {
            TrainPilotTheme(palette = com.example.ui.theme.TrainPilotPalettes.getById(35)) {
                QuickWorkoutHubSheet(AppLanguage.HU, tab, { tab = it }, { closed = true }, {},
                    strengthContent = { androidx.compose.material3.Text("Strength") },
                    timedContent = { androidx.compose.material3.Text("Timed") })
            }
        }
        compose.onNodeWithText("Gyors edzés", substring = false).assertDoesNotExist()
        val header = compose.onNodeWithTag("quick_workout_header").getUnclippedBoundsInRoot()
        val close = compose.onNodeWithTag("quick_workout_close").getUnclippedBoundsInRoot()
        for (i in 0..2) {
            val item = compose.onNodeWithTag("quick_tab_$i")
            val bounds = item.getUnclippedBoundsInRoot()
            assertTrue(bounds.top >= header.top && bounds.bottom <= header.bottom && bounds.right <= close.left)
            item.performClick()
            compose.runOnIdle { assertEquals(i, tab) }
        }
        assertTrue(header.bottom - header.top < 100.dp)
        compose.onNodeWithTag("quick_workout_close").performClick()
        compose.runOnIdle { assertTrue(closed) }
    }

    @Test fun quickSheetKeepsFullViewportForShortLongAndOutdoorContent() {
        var tab by mutableIntStateOf(0)
        compose.setContent { TrainPilotTheme {
            QuickWorkoutHubSheet(AppLanguage.HU, tab, { tab = it }, {}, {},
                strengthContent = { androidx.compose.material3.Text("Short content") },
                timedContent = {
                    androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxHeight())
                })
        } }
        val content = compose.onNodeWithTag("quick_workout_sheet_host_body")
        // Device feedback after #439 explicitly supersedes the old wrap-content policy
        // for this sheet only: keep its expanded viewport stable across all three tabs.
        val initial = content.getUnclippedBoundsInRoot()
        assertTrue("Even short content must reserve the full safe-area viewport",
            initial.bottom - initial.top > 500.dp)
        for (index in listOf(1, 2, 0)) {
            compose.onNodeWithTag("quick_tab_$index").performClick()
            compose.runOnIdle { assertEquals(index, tab) }
            val bounds = content.getUnclippedBoundsInRoot()
            assertEquals("Tab switching must not move the sheet top", initial.top, bounds.top)
            assertEquals("Tab switching must not move the sheet bottom", initial.bottom, bounds.bottom)
        }
    }

    @Test fun allSixHomeTodayTilesOpenTheMatchingHealthDetailAndCloseOnHome() {
        var journalFocus: Pair<String, String>? = null
        var openedCoach = false
        var state by mutableStateOf(TrainPilotUiState())
        compose.setContent { TrainPilotTheme {
            HomeScreen(state, TrainPilotStrings.forLanguage(AppLanguage.HU),
                onStartOrContinueWorkout = {}, onOpenProgramDayDetails = {}, onOpenQuickWorkout = {},
                onOpenWatchAndSync = {}, onOpenCoachReadiness = {}, onOpenGoalsDialog = {},
                onOpenPersonalPlanner = {}, onOpenHealthJournal = { journalFocus = it },
                onNavigateFromToday = { openedCoach = it == com.example.model.SubScreen.COACH_DETAIL })
        } }
        val titles = mapOf(
            "sleep" to "Alvás részletek",
            "calories" to "Aktív kalória részletek",
            "pulse" to "Mai pulzus",
            "steps" to "Lépések részletek",
            "workout" to "Mai edzések",
            "recovery" to "Végső Coach készenlét"
        )
        titles.forEach { (tile, title) ->
            val node = compose.onNode(hasTestTag("home_today_$tile") and
                hasAnyAncestor(hasTestTag("home_today_status_group")))
            if (tile != "workout") node.assertTextContains("—")
            node.performScrollTo().performClick()
            val sheet = compose.onNodeWithTag("health_today_tile_sheet")
            sheet.assertExists()
            compose.onNodeWithText(title, substring = true).assertExists()
            if (tile == "pulse") {
                val details = compose.onNodeWithTag("health_pulse_today_details")
                details.assertDoesNotExist()
                compose.onNodeWithTag("health_pulse_trend_header").performClick()
                details.assertExists()
            }
            compose.onNodeWithTag("health_today_tile_close").performClick()
            sheet.assertDoesNotExist()
            node.assertIsDisplayed()
        }
        compose.onNodeWithTag("home_today_sleep").performScrollTo().performClick()
        compose.onNodeWithTag("health_expanded_action_button").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(java.time.LocalDate.now().toString() to "SleepSessionRecord", journalFocus)
        }
        compose.onNodeWithTag("home_today_recovery").performScrollTo().performClick()
        compose.onNodeWithText("Végső Coach készenlét").assertExists()
        compose.onNodeWithTag("recovery_score_breakdown").assertDoesNotExist()
        compose.onNodeWithText("Samsung Energy").assertDoesNotExist()
        compose.runOnIdle {
            state = state.copy(permissionAccess = state.permissionAccess.copy(samsungHealthEnabled = true))
        }
        compose.onNodeWithText("Samsung Energy").assertExists()
        compose.onNodeWithTag("recovery_score_breakdown").assertExists()
        compose.runOnIdle {
            state = state.copy(permissionAccess = state.permissionAccess.copy(samsungHealthEnabled = false))
        }
        compose.onNodeWithText("Samsung Energy").assertDoesNotExist()
        compose.onNodeWithTag("recovery_score_breakdown").assertDoesNotExist()
        compose.onNodeWithTag("health_expanded_action_button").performScrollTo().performClick()
        compose.runOnIdle { assertTrue(openedCoach) }
    }

    @Test fun longCoachAdviceExpandsWithoutOpeningCoach() {
        var opened = 0
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1.6f)) {
                TrainPilotTheme { Box(Modifier.width(260.dp)) {
                    HomeCoachAdviceCard(TrainPilotUiState(coachReadinessScore = 30),
                        TrainPilotStrings.forLanguage(AppLanguage.HU)) { opened++ }
                } }
            }
        }
        val summary = compose.onNodeWithTag("home_coach_summary", useUnmergedTree = true)
        val collapsedBounds = summary.getUnclippedBoundsInRoot()
        val collapsedHeight = collapsedBounds.bottom - collapsedBounds.top
        compose.onNodeWithTag("home_coach_expand_summary", useUnmergedTree = true).performClick()
        compose.runOnIdle { assertEquals(0, opened) }
        val expandedBounds = summary.getUnclippedBoundsInRoot()
        assertTrue(expandedBounds.bottom - expandedBounds.top > collapsedHeight)
        compose.onNodeWithTag("home_coach_advice_card").performClick()
        compose.runOnIdle { assertEquals(1, opened) }
    }

    @Test fun backupLabelsFitAtLargeFontInHungarianAndGerman() {
        var language by mutableStateOf(AppLanguage.HU)
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1.6f)) {
                TrainPilotTheme { Box(Modifier.width(320.dp)) {
                    BackupRestoreScreen(TrainPilotUiState(language = language), TrainPilotStrings.forLanguage(language),
                        onBack = {}, onOpenSettings = {}, onSelectFormat = {}, onToggleIncludeHealth = {}, onShowBanner = {})
                } }
            }
        }
        val labels = mapOf(
            AppLanguage.HU to listOf("Mentés (JSON)", "Helyi JSON/ZIP importálása"),
            AppLanguage.DE to listOf("Sichern (JSON)", "Lokale JSON-/ZIP-Datei importieren")
        )
        labels.forEach { (lang, texts) ->
            compose.runOnIdle { language = lang }
            texts.forEach { label ->
                compose.onNodeWithTag("backup_restore_screen").performScrollToNode(hasText(label))
                val text = compose.onNodeWithText(label, useUnmergedTree = true)
                text.performScrollTo().assertIsDisplayed()
                val layouts = mutableListOf<TextLayoutResult>()
                val action = text.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult]
                assertTrue("No text layout for $label", action.action!!.invoke(layouts))
                assertTrue("No text layout for $label", layouts.isNotEmpty())
                assertFalse("Label overflows: $label", layouts.single().hasVisualOverflow)
                val button = compose.onNode(hasClickAction() and hasAnyDescendant(hasText(label)), useUnmergedTree = true)
                val textBounds = text.getUnclippedBoundsInRoot()
                val buttonBounds = button.getUnclippedBoundsInRoot()
                assertTrue("Label exceeds button: $label", textBounds.left >= buttonBounds.left &&
                    textBounds.right <= buttonBounds.right && textBounds.top >= buttonBounds.top && textBounds.bottom <= buttonBounds.bottom)
            }
        }
    }
}
