package com.example

import android.os.Looper
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.example.localization.TrainPilotStrings
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.screens.MainProgressVolumeAndMuscleSection
import com.example.ui.theme.TrainPilotTheme
import com.example.ui.viewmodel.TrainPilotUiState
import com.repforge.app.HealthJournalStore
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w480dp-h1200dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class StudioProgressUiRegressionTest {
    @get:Rule val compose = createComposeRule()
    private fun row(days: Long, kg: Int) = LoggedWorkoutEntry("$days", "", "Workout", 20, "", "", 1, kg, "",
        savedStartIso = LocalDate.now().minusDays(days).atTime(0, 10).atZone(ZoneId.systemDefault()).toInstant().toString())

    @Test fun fullMusclePercentageFitsOneLineAtLargeFont() {
        val loads = listOf(MuscleLoadItem("legs", "Láb", "3 sorozat", 100, 1f, "Nagyobb", emptyList(), ""))
        compose.setContent { TrainPilotTheme(fontScaleMultiplier = 1.6f) {
            Box(Modifier.width(360.dp)) { AnatomicalMuscleHeatmapCard(realMuscleLoads = loads, periodDays = null) }
        } }
        val layouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        compose.onNodeWithText("100%", useUnmergedTree = true)
            .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val layout = layouts.single()
        assertEquals(1, layout.lineCount)
        assertFalse("size=${layout.size}, constraints=${layout.layoutInput.constraints}, " +
            "width=${layout.didOverflowWidth}, height=${layout.didOverflowHeight}", layout.hasVisualOverflow)
        assertEquals("100%".length, layout.getLineEnd(0, visibleEnd = true))
        assertFalse(layout.isLineEllipsized(0))
    }

    @Test fun periodButtonsChangeTheActualTotalAndDailyVersusWeeklyGraph() {
        var state by mutableStateOf(TrainPilotUiState(loggedWorkouts = listOf(row(0, 100), row(3, 200), row(20, 400), row(60, 800))))
        compose.setContent {
            TrainPilotTheme {
                Column(Modifier.width(360.dp).verticalScroll(rememberScrollState())) {
                    MainProgressVolumeAndMuscleSection(state,
                        onSelectRange = { state = state.copy(selectedProgressRangeIndex = it) },
                        onSelectVolumeBar = { state = state.copy(selectedVolumeBarIndex = it) },
                        onSelectExpandedStatsCard = {}, onOpenWorkoutDetail = {})
                }
            }
        }
        compose.onNodeWithTag("progress_range_0").performClick()
        val bar = compose.onNodeWithTag("progress_compact_bar_0", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val card = compose.onNodeWithTag("progress_total_volume_card").getUnclippedBoundsInRoot()
        assertTrue((bar.right - bar.left) < (card.right - card.left) / 4)
        for ((index, total) in listOf(100, 300, 700, 1500).withIndex()) {
            compose.onNodeWithTag("progress_range_$index").performClick()
            compose.onNodeWithTag("progress_volume_total", useUnmergedTree = true).assertTextEquals("${if (total == 1500) "1 500" else total} kg")
        }
        compose.onNodeWithTag("progress_volume_expand").performClick()
        compose.onNodeWithTag("progress_volume_bucket_unit").assertTextEquals("Heti bontás")
        compose.onNodeWithTag("progress_range_0").performClick()
        compose.onNodeWithTag("progress_volume_bucket_unit").assertTextEquals("Napi bontás")
        compose.onNodeWithTag("progress_volume_total", useUnmergedTree = true).assertTextEquals("100 kg")
        compose.onNodeWithTag("progress_range_1").performClick()
        val earlier = compose.onNodeWithTag("progress_expanded_column_3", useUnmergedTree = true)
        val today = compose.onNodeWithTag("progress_expanded_column_6", useUnmergedTree = true)
        earlier.performScrollTo().performTouchInput { click() }.assertIsSelected()
        compose.onNodeWithText("200 kg összvolumen", substring = true).assertIsDisplayed()
        today.performTouchInput { click() }.assertIsSelected()
        earlier.assertIsNotSelected()
        compose.onNodeWithText("100 kg összvolumen", substring = true).assertIsDisplayed()
        compose.onNodeWithTag("progress_range_2").performClick()
        compose.onNodeWithTag("progress_volume_bucket_unit").assertTextEquals("Heti bontás")
    }
    @Test fun compactVolumeCardUsesOnePeriodRowAndKeepsSelectedBarWhenExpanded() {
        var state by mutableStateOf(TrainPilotUiState(selectedProgressRangeIndex = 1,
            loggedWorkouts = listOf(row(0, 100), row(3, 200))))
        compose.setContent { TrainPilotTheme {
            Column(Modifier.width(360.dp).verticalScroll(rememberScrollState())) {
                MainProgressVolumeAndMuscleSection(state,
                    onSelectRange = { state = state.copy(selectedProgressRangeIndex = it) },
                    onSelectVolumeBar = { state = state.copy(selectedVolumeBarIndex = it) },
                    onSelectExpandedStatsCard = {}, onOpenWorkoutDetail = {})
            }
        } }
        val card = compose.onNodeWithTag("progress_total_volume_card").getUnclippedBoundsInRoot()
        assertTrue("Compact volume card must shrink", card.bottom - card.top < 155.dp)
        val bounds = (0..3).map { compose.onNodeWithTag("progress_range_$it")
            .assertHeightIsAtLeast(48.dp).getUnclippedBoundsInRoot() }
        bounds.drop(1).forEach { assertEquals(bounds.first().top, it.top) }
        compose.onNodeWithTag("progress_range_visual_3", useUnmergedTree = true).assertHeightIsEqualTo(32.dp)
        compose.onNodeWithTag("progress_compact_column_6", useUnmergedTree = true)
            .performTouchInput { click() }
        compose.onNodeWithTag("progress_expanded_column_6", useUnmergedTree = true).assertIsSelected()
    }

    @Test fun volumeTitleArrowAndCompactChartAllOpenTheDetailedGraph() {
        var state by mutableStateOf(TrainPilotUiState(selectedProgressRangeIndex = 1,
            loggedWorkouts = listOf(row(0, 100))))
        compose.setContent { TrainPilotTheme {
            Column(Modifier.width(360.dp).verticalScroll(rememberScrollState())) {
                MainProgressVolumeAndMuscleSection(state, {},
                    onSelectVolumeBar = { state = state.copy(selectedVolumeBarIndex = it) },
                    onSelectExpandedStatsCard = {}, onOpenWorkoutDetail = {})
            }
        } }
        compose.onNodeWithTag("progress_volume_total", useUnmergedTree = true)
            .performTouchInput { click() }
        compose.onNodeWithTag("progress_volume_bucket_unit").assertExists()
        compose.onNodeWithTag("progress_volume_expand").performClick()
        compose.onNodeWithTag("progress_volume_arrow", useUnmergedTree = true)
            .performTouchInput { click() }
        compose.onNodeWithTag("progress_volume_bucket_unit").assertExists()
        compose.onNodeWithTag("progress_volume_expand").performClick()
        compose.onNodeWithTag("progress_compact_column_6", useUnmergedTree = true)
            .performTouchInput { click() }
        compose.onNodeWithTag("progress_expanded_column_6", useUnmergedTree = true).assertIsSelected()
    }

    @Test fun ninetyDayCompactBarSelectionIsVisibleInExpandedChart() {
        var state by mutableStateOf(TrainPilotUiState(selectedProgressRangeIndex = 3,
            loggedWorkouts = listOf(row(60, 600), row(0, 100))))
        compose.setContent { TrainPilotTheme {
            Column(Modifier.width(360.dp).verticalScroll(rememberScrollState())) {
                MainProgressVolumeAndMuscleSection(state, {},
                    onSelectVolumeBar = { state = state.copy(selectedVolumeBarIndex = it) },
                    onSelectExpandedStatsCard = {}, onOpenWorkoutDetail = {})
            }
        } }
        compose.onNodeWithTag("progress_compact_column_0", useUnmergedTree = true)
            .performScrollTo().performTouchInput { click() }
        compose.onNodeWithTag("progress_expanded_column_0", useUnmergedTree = true)
            .assertIsSelected().assertIsDisplayed()
    }

    @Test fun compactPrSheetKeepsPeriodFiltersAndLongListsScrollable() {
        val many = (1..30).joinToString(",", "[", "]") { n ->
            """{"exerciseName":"Gyakorlat $n","kind":"reps","previous":"1","value":"2"}"""
        }
        val latest = row(0, 100).copy(prRecordsJson = many)
        val old = row(60, 200).copy(prRecordsJson =
            """[{"exerciseName":"Régi rekord","kind":"reps","previous":"1","value":"2"}]""")
        var state by mutableStateOf(TrainPilotUiState(selectedProgressRangeIndex = 1,
            expandedStatsCardIndex = 0, loggedWorkouts = listOf(latest, old)))
        compose.setContent { TrainPilotTheme {
            Column(Modifier.width(360.dp).verticalScroll(rememberScrollState())) {
                MainProgressVolumeAndMuscleSection(state,
                    onSelectRange = { state = state.copy(selectedProgressRangeIndex = it) },
                    onSelectVolumeBar = {},
                    onSelectExpandedStatsCard = { index ->
                        state = state.copy(expandedStatsCardIndex = if (state.expandedStatsCardIndex == index) -1 else index)
                    }, onOpenWorkoutDetail = {})
            }
        } }
        compose.onNodeWithText("Régi rekord", useUnmergedTree = true).assertDoesNotExist()
        val scroll = compose.onNodeWithTag("stats_details_sheet_content").fetchSemanticsNode()
            .config[androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange]
        compose.runOnIdle { assertTrue("Long PR list must scroll inside the sheet", scroll.maxValue() > 0f) }
        compose.onNodeWithTag("stats_pr_close").assertHeightIsAtLeast(48.dp).performClick()
        compose.runOnIdle { assertEquals(1, state.selectedProgressRangeIndex) }
        compose.onNodeWithTag("stats_details_sheet").assertDoesNotExist()
        compose.onNodeWithTag("progress_range_3").performClick()
        compose.onNodeWithText("PR rekordok", substring = true).performClick()
        compose.onNodeWithText("Régi rekord", useUnmergedTree = true).assertExists()
    }

    @Test fun threeMonthChartOpensAtLatestAndManualScrollIsPreservedOnSelection() {
        var selected by mutableStateOf(-1)
        val period = StudioProgressWindow(90, LocalDate.of(2026, 11, 2))
        val bars = period.volumes(listOf(row(0, 100))).mapIndexed { index, pair -> pair.first to (100 + index) }
        compose.setContent { TrainPilotTheme {
            Box(Modifier.width(300.dp)) {
                com.example.ui.screens.StudioVolumeChart(bars, period, selected, false) { selected = it }
            }
        } }
        fun scrollRange() = compose.onNodeWithTag("progress_volume_scroll_compact").fetchSemanticsNode()
            .config[androidx.compose.ui.semantics.SemanticsProperties.HorizontalScrollAxisRange]
        val range = scrollRange()
        compose.runOnIdle {
            assertTrue(range.maxValue() > 0f)
            assertEquals(range.maxValue(), range.value(), 1f)
        }
        compose.onNodeWithTag("progress_compact_bar_0", useUnmergedTree = true).performScrollTo()
        compose.onNodeWithTag("progress_compact_bar_0", useUnmergedTree = true).performTouchInput { click() }
        val afterSelection = scrollRange()
        compose.runOnIdle { assertEquals(0, selected); assertTrue(afterSelection.value() < afterSelection.maxValue()) }
    }
    @Test fun bodyLayersFollowWorkoutLoadsAndSmallMeasuredLoadsAreNotRoundedAway() {
        var loads by mutableStateOf(listOf(MuscleLoadItem("chest", "Mell", "1 sorozat", 0, 0.005f, "Kisebb", emptyList(), "", setsCount = 1)))
        compose.setContent { TrainPilotTheme { AnatomicalMuscleHeatmapCard(realMuscleLoads = loads, periodDays = null) } }
        compose.waitUntil(30_000) {
            shadowOf(Looper.getMainLooper()).idle()
            compose.onAllNodesWithTag("progress_anatomy_layer_chest", useUnmergedTree = true).fetchSemanticsNodes().size == 1
        }
        compose.onNodeWithTag("muscle_heatmap_period_pill").assertDoesNotExist()
        val base = compose.onNodeWithTag("progress_anatomy_loaded", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val chest = compose.onNodeWithTag("progress_anatomy_layer_chest", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals(1536f / 1440f, (base.right - base.left).value / (base.bottom - base.top).value, 0.02f)
        assertEquals(base.top, chest.top)
        assertEquals((base.bottom - base.top).value * 1024f / 1440f, (chest.bottom - chest.top).value, 1f)
        compose.runOnIdle { loads = listOf(MuscleLoadItem("calves", "Vádli", "3 sorozat", 100, 1f, "Nagyobb",
            listOf("Vádliemelés" to "3 sorozat"), "", setsCount = 3)) }
        compose.onNodeWithTag("progress_anatomy_layer_chest", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("progress_anatomy_layer_legs", useUnmergedTree = true).assertDoesNotExist()
        val calves = compose.onNodeWithTag("progress_anatomy_layer_calves", useUnmergedTree = true)
        assertEquals(base, calves.getUnclippedBoundsInRoot())
        compose.onNodeWithTag("muscle_chip_calves").performClick().assertIsSelected()
        compose.onNodeWithText("• Vádliemelés", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("progress_anatomy").performClick()
        compose.waitUntil(30_000) {
            shadowOf(Looper.getMainLooper()).idle()
            compose.onAllNodes(hasTestTag("progress_anatomy_layer_calves") and
                hasAnyAncestor(hasTestTag("progress_anatomy_dialog")), useUnmergedTree = true).fetchSemanticsNodes().size == 1
        }
        compose.onNodeWithTag("progress_anatomy_close").performClick()
        compose.onNodeWithTag("muscle_chip_calves").assertIsSelected()
    }
    @Test fun tappingMuscleBarsReplacesTheSelectionAndItsExerciseBreakdown() {
        val loads = listOf(
            MuscleLoadItem("chest", "Mell", "3 sorozat", 70, 0.7f, "Nagyobb", listOf("Fekvőtámasz" to "3 sorozat"), "", setsCount = 3),
            MuscleLoadItem("legs", "Láb", "1 sorozat", 30, 0.3f, "Kisebb", listOf("Guggolás" to "1 sorozat"), "", setsCount = 1)
        )
        compose.setContent {
            TrainPilotTheme { AnatomicalMuscleHeatmapCard(realMuscleLoads = loads, periodDays = null) }
        }
        val chest = compose.onNodeWithTag("muscle_chip_chest")
        val legs = compose.onNodeWithTag("muscle_chip_legs")
        chest.performTouchInput { click() }.assertIsSelected()
        compose.onNodeWithText("• Fekvőtámasz", useUnmergedTree = true).assertIsDisplayed()
        legs.performTouchInput { click() }.assertIsSelected()
        chest.assertIsNotSelected()
        compose.onNodeWithText("• Fekvőtámasz", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithText("• Guggolás", useUnmergedTree = true).assertIsDisplayed()
        legs.performTouchInput { click() }.assertIsNotSelected()
        compose.onNodeWithText("• Guggolás", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test fun muscleBreakdownOpensOnlyTheExplicitSavedWorkoutWithMatchingSets() {
        val first = com.repforge.app.data.db.ProgressMuscleWorkoutRow("biceps", "workout-a", 1795000000000, "Biceps curl", 2)
        val second = first.copy(workoutId = "workout-b", exerciseName = "Hammer curl", setsCount = 3)
        val loads = listOf(
            MuscleLoadItem("arms", "Kar", "5 sorozat", 100, 1f, "Nagyobb", emptyList(), "", 5, listOf(first, second)),
            MuscleLoadItem("legs", "Láb", "0 sorozat", 0, 0f, "", emptyList(), "")
        )
        val opened = mutableListOf<String>()
        compose.setContent { TrainPilotTheme { AnatomicalMuscleHeatmapCard(realMuscleLoads = loads, onOpenWorkout = { opened += it }) } }
        compose.onNodeWithTag("muscle_chip_legs").performClick()
        compose.onNodeWithTag("muscle_open_workouts").assertDoesNotExist()
        compose.onNodeWithTag("muscle_chip_arms").performClick()
        compose.onNodeWithTag("muscle_selected_summary").assertHeightIsEqualTo(48.dp)
        compose.onNodeWithTag("muscle_open_workouts").performClick()
        compose.onNodeWithTag("muscle_workouts_sheet").assertExists()
        compose.onNodeWithTag("muscle_workout_workout-a").assertIsDisplayed()
        compose.onNodeWithTag("muscle_workout_workout-b").performClick()
        compose.runOnIdle { assertEquals(listOf("workout-b"), opened) }
        compose.onNodeWithTag("muscle_chip_arms").assertIsSelected()
    }

    @Test fun sixMuscleLabelsRemainOneLineAndAdviceHasCompactRoom() {
        val labels = listOf(
            "chest" to "Mellizom", "back" to "Hátizom", "shoulders" to "Vállizom",
            "arms" to "Karizmok", "core" to "Törzs/Has", "legs" to "Lábizmok"
        )
        val loads = labels.map { (id, label) ->
            MuscleLoadItem(id, label, "3 sorozat", 60, 0.6f, "Közepes", emptyList(), "")
        }
        compose.setContent { TrainPilotTheme {
            Box(Modifier.width(360.dp)) { AnatomicalMuscleHeatmapCard(realMuscleLoads = loads) }
        } }
        val card = compose.onNodeWithTag("anatomical_muscle_heatmap_card").getUnclippedBoundsInRoot()
        assertTrue("Six labels must not inflate the progress card", card.bottom - card.top < 290.dp)
        val back = compose.onNodeWithText("Hátizom", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue("Hátizom should fit without wrapping", back.bottom - back.top < 24.dp)
        compose.onNodeWithTag("muscle_explanation_text").assertDoesNotExist()
        compose.onNodeWithTag("muscle_explanation_toggle").performClick()
        compose.onNodeWithTag("muscle_explanation_text").assertExists()
    }

    @Test fun musclePeriodVisualShrinks15PercentButKeeps48dpTouchTarget() {
        var selected = 90
        compose.setContent { TrainPilotTheme {
            Box(Modifier.width(360.dp)) {
                AnatomicalMuscleHeatmapCard(periodDays = selected, onPeriodSelected = { selected = it })
            }
        } }
        val hit = compose.onNodeWithTag("muscle_heatmap_period_pill").getUnclippedBoundsInRoot()
        val visual = compose.onNodeWithTag("muscle_heatmap_period_visual", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals(48.dp, hit.bottom - hit.top)
        assertEquals(48.dp, hit.right - hit.left)
        assertEquals(41.dp, visual.bottom - visual.top)
        assertEquals(41.dp, visual.right - visual.left)
        compose.onNodeWithTag("muscle_heatmap_period_pill").performClick()
        compose.runOnIdle { assertEquals(30, selected) }
    }

    @Test fun dailyStatusUsesActualProviderAndDistinguishesUnknownFromZeroAndFailure() {
        var requested = ""
        var state by mutableStateOf(TrainPilotUiState(primaryHealthSourceSamsung = true, dailyHealthDate = LocalDate.now().toString(),
            dailyHealthSourceLabel = "Samsung Health", dailyHealthAvailableFields = setOf("steps", "activeCalories", "totalCalories"),
            dailySteps = 7000, activeCaloriesKcal = 1000, totalCaloriesKcal = 1500))
        compose.setContent {
            CompositionLocalProvider(LocalSyncDailyHealth provides { requested = it }) {
                TrainPilotTheme { StudioDailyHealthStatus(state) }
            }
        }
        compose.onNodeWithTag("daily_health_values").assertTextEquals("Napi lépés: 7000 • Aktív energia: 1000 kcal")
        compose.onNodeWithText("Összes energia (nyugalmival): 1500 kcal").assertExists()
        compose.onNodeWithTag("daily_health_sync").performClick()
        assertEquals(HealthJournalStore.SAMSUNG, requested)
        compose.runOnIdle { state = state.copy(dailyHealthAvailableFields = emptySet(), healthSyncFailed = true, healthSyncMessage = "Engedély visszavonva") }
        compose.onNodeWithTag("daily_health_values").assertTextContains("még nincs lekérve", substring = true)
        compose.onNodeWithTag("daily_health_sync_status").assertTextEquals("Engedély visszavonva")
        compose.runOnIdle { state = state.copy(dailyHealthDate = LocalDate.now().minusDays(1).toString(),
            dailyHealthAvailableFields = setOf("steps"), dailySteps = 7000) }
        compose.onNodeWithTag("daily_health_values").assertTextContains("még nincs lekérve", substring = true)
    }
    @Test fun healthTabCanMoveRefreshAndTotalEnergyWithoutBreakingSharedHomeStatus() {
        val state = TrainPilotUiState(primaryHealthSourceSamsung = true,
            dailyHealthDate = LocalDate.now().toString(), dailyHealthSourceLabel = "Samsung Health",
            dailyHealthAvailableFields = setOf("steps", "activeCalories", "totalCalories"),
            dailySteps = 5000, activeCaloriesKcal = 220, totalCaloriesKcal = 1460)
        compose.setContent { TrainPilotTheme { StudioDailyHealthStatus(state,
            showRefreshButton = false, showTotalEnergy = false) } }
        compose.onNodeWithTag("daily_health_values").assertTextContains("Aktív energia: 220 kcal", substring = true)
        compose.onNodeWithTag("daily_health_sync").assertDoesNotExist()
        compose.onNodeWithText("Összes energia (nyugalmival): 1460 kcal").assertDoesNotExist()
    }

    @Test fun stickyHandoverUsesRealDirectionAndDisablesPendingCommands() {
        var calls = 0
        var state by mutableStateOf(TrainPilotUiState(isWorkoutSessionActive = true, watchAppAvailable = true, watchConnected = true,
            permissionAccess = com.example.ui.viewmodel.StudioPermissionAccess(trainPilotWearEnabled = true)))
        compose.setContent { TrainPilotTheme { StudioWorkoutHandoverBar(state, TrainPilotStrings.forLanguage(AppLanguage.HU)) { calls++ } } }
        val strings = TrainPilotStrings.forLanguage(AppLanguage.HU)
        compose.onNodeWithTag("workout_control_owner", useUnmergedTree = true).assertContentDescriptionEquals("Telefon")
        val action = compose.onNodeWithTag("workout_handover_action")
        action.assertContentDescriptionEquals(strings.handoverToWatchAction).assertHeightIsAtLeast(48.dp)
        val time = compose.onNodeWithTag("active_workout_elapsed").getUnclippedBoundsInRoot()
        val frame = compose.onNodeWithTag("workout_handover_frame", useUnmergedTree = true).getUnclippedBoundsInRoot()
        // 1.7.8 (m29): the handover capsule is 136x52 dp, the elapsed time sits to its right, and both share one vertical centre.
        assertEquals(136.dp, frame.right - frame.left)
        assertEquals(52.dp, frame.bottom - frame.top)
        assertTrue(time.left >= frame.right)
        assertTrue(kotlin.math.abs(((time.top + time.bottom) / 2 - (frame.top + frame.bottom) / 2).value) < 1f)
        action.performClick()
        assertEquals(1, calls)
        compose.runOnIdle { state = state.copy(watchControlPending = true) }
        compose.onNodeWithTag("workout_handover_action").assertIsNotEnabled()
        compose.runOnIdle { state = state.copy(watchControlPending = false, phoneControlsWorkout = false, watchAppAvailable = false) }
        compose.onNodeWithTag("workout_control_owner", useUnmergedTree = true).assertContentDescriptionEquals("Óra")
        compose.onNodeWithTag("workout_handover_action").assertContentDescriptionEquals(strings.reclaimToPhoneAction).assertIsEnabled().performClick()
        assertEquals(2, calls)
        // 1.7.8 design change (approved mockup): with the watch feature on, an unreachable watch no longer removes the
        // [phone | watch] tile; the phone stays the owner and the watch half is greyed out and cannot be tapped.
        compose.runOnIdle { state = state.copy(phoneControlsWorkout = true, watchAppAvailable = false) }
        compose.onNodeWithTag("workout_handover_action").assertExists().assertIsNotEnabled()
            .assertContentDescriptionEquals("Óra nem elérhető").performClick()
        assertEquals(2, calls)
        compose.onNodeWithTag("workout_control_owner", useUnmergedTree = true).assertContentDescriptionEquals("Telefon")
        compose.onNodeWithTag("watch_unavailable_label").assertTextEquals("Óra nem elérhető")
        compose.onNodeWithTag("active_workout_elapsed").assertExists()
        compose.runOnIdle { state = state.copy(watchAppAvailable = true, isSavingWorkout = true) }
        compose.onNodeWithTag("workout_handover_action").assertIsNotEnabled()
        compose.runOnIdle { state = state.copy(isWorkoutSessionActive = false, statusBannerMessage = "Mentési hiba") }
        compose.onNodeWithTag("workout_handover_action").assertDoesNotExist()
        compose.onNodeWithTag("workout_inline_status").assertTextEquals("Mentési hiba")
        compose.runOnIdle { state = state.copy(statusBannerMessage = null) }
        compose.onNodeWithTag("workout_sticky_handover").assertDoesNotExist()
    }
    @Test fun unreachableWatchKeepsTheHandoverTileInOneRowAndWithoutTheWatchFeatureOnlyTheShortLabelStays() {
        var calls = 0
        var state by mutableStateOf(TrainPilotUiState(isWorkoutSessionActive = true, watchAppAvailable = true, watchConnected = false,
            permissionAccess = com.example.ui.viewmodel.StudioPermissionAccess(trainPilotWearEnabled = true)))
        compose.setContent { TrainPilotTheme { StudioWorkoutHandoverBar(state, TrainPilotStrings.forLanguage(AppLanguage.HU)) { calls++ } } }
        // Watch feature on, watch unreachable (dead battery / out of range): the tile stays, the phone owns, one row.
        compose.onNodeWithTag("workout_handover_action").assertIsNotEnabled().assertContentDescriptionEquals("Óra nem elérhető")
        compose.onNodeWithTag("workout_control_owner", useUnmergedTree = true).assertContentDescriptionEquals("Telefon")
        compose.onNodeWithTag("watch_unavailable_label").assertExists()
        compose.onNodeWithTag("watch_measurement_dot").assertDoesNotExist()
        val time = compose.onNodeWithTag("active_workout_elapsed").getUnclippedBoundsInRoot()
        val frame = compose.onNodeWithTag("workout_handover_frame", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals(136.dp, frame.right - frame.left)
        assertEquals(52.dp, frame.bottom - frame.top)
        assertTrue(time.left >= frame.right)
        assertTrue(kotlin.math.abs(((time.top + time.bottom) / 2 - (frame.top + frame.bottom) / 2).value) < 1f)
        compose.onNodeWithTag("workout_handover_action").performClick()
        assertEquals(0, calls)
        // The watch comes back: the same tile becomes tappable and the unavailable label is gone.
        compose.runOnIdle { state = state.copy(watchConnected = true) }
        compose.onNodeWithTag("workout_handover_action").assertIsEnabled()
        compose.onNodeWithTag("watch_unavailable_label").assertDoesNotExist()
        // Watch feature off: no tile and no grey watch, the short "Vezérlés" label with the phone stays.
        compose.runOnIdle { state = state.copy(watchConnected = false,
            permissionAccess = com.example.ui.viewmodel.StudioPermissionAccess(trainPilotWearEnabled = false)) }
        compose.onNodeWithTag("workout_handover_action").assertDoesNotExist()
        compose.onNodeWithTag("watch_unavailable_label").assertDoesNotExist()
        compose.onNodeWithText("Vezérlés:").assertExists()
        val owner = compose.onNodeWithTag("workout_control_owner", useUnmergedTree = true)
            .assertContentDescriptionEquals("Telefon").getUnclippedBoundsInRoot()
        val phoneOnlyClock = compose.onNodeWithTag("active_workout_elapsed").getUnclippedBoundsInRoot()
        assertTrue(owner.right <= phoneOnlyClock.left)
        assertTrue(owner.top >= phoneOnlyClock.top && owner.bottom <= phoneOnlyClock.bottom)
    }
    @Test fun handoverAtLargeFontSizeKeepsItsActionInsideTheFrame() {
        var calls = 0
        compose.setContent { TrainPilotTheme(fontScaleMultiplier = 1.8f) {
            Box(Modifier.width(280.dp)) {
                StudioWorkoutHandoverBar(TrainPilotUiState(isWorkoutSessionActive = true, watchAppAvailable = true,
                    watchConnected = true, permissionAccess = com.example.ui.viewmodel.StudioPermissionAccess(trainPilotWearEnabled = true)),
                    TrainPilotStrings.forLanguage(AppLanguage.HU)) { calls++ }
            }
        } }
        val action = compose.onNodeWithTag("workout_handover_action")
        action.assertHeightIsAtLeast(48.dp).assertIsEnabled().performClick()
        assertEquals(1, calls)
        val button = action.getUnclippedBoundsInRoot()
        val panel = compose.onNodeWithTag("workout_sticky_handover").getUnclippedBoundsInRoot()
        assertTrue(button.left >= panel.left && button.right <= panel.right)
        assertTrue(button.top >= panel.top && button.bottom <= panel.bottom)
    }

    @Test fun statisticsReplaceStrengthAndAreNotAppendedToTheProgressPage() {
        var state by mutableStateOf(TrainPilotUiState(savedRecordsLoading = false,
            savedExerciseBests = listOf(com.repforge.app.SavedExerciseBest("row", "Evezés", "Row", "ism.", "reps", 12.5, null, null, null))))
        compose.setContent {
            TrainPilotTheme {
                com.example.ui.screens.ProgressTabScreen(state, TrainPilotStrings.forLanguage(AppLanguage.HU),
                    onSelectMainSection = { state = state.copy(progressMainSection = it) }, onSelectExercise = {},
                    onSelectRange = {}, onSelectVolumeBar = {}, onSelectExpandedStatsCard = {},
                    onSelectStatsSubTab = { state = state.copy(statsSubTab = it) },
                    onToggleCardioFilterStepsMode = { state = state.copy(cardioFilterStepsMode = it) },
                    onOpenWorkoutDetail = {}, onOpenSettings = {}, onOpenPalettePicker = {})
            }
        }
        compose.onNodeWithTag("statistics_subtab_0").assertDoesNotExist()
        compose.onNodeWithTag("progress_section_tab_2").performClick()
        compose.onNodeWithTag("statistics_records_title").assertDoesNotExist()
        compose.onNodeWithTag("statistics_subtab_0").assertExists()
        compose.onNodeWithTag("statistics_record_row").assertExists()
        compose.onNodeWithTag("statistics_subtab_1").performClick()
        compose.onNodeWithTag("progress_cardio").assertExists()
        compose.onNodeWithTag("statistics_daily_activity").assertDoesNotExist()
        compose.onNodeWithTag("statistics_subtab_2").performClick()
        compose.onNodeWithTag("statistics_daily_activity").assertExists()
        compose.onAllNodes(hasText(TrainPilotStrings.forLanguage(AppLanguage.HU).strength1RmTab, substring = true)).assertCountEquals(0)
    }
    @Test fun calendarDayActionsOpenAsAnOverlayAndKeepUndoAndPlanningAccessible() {
        val adds = mutableListOf<String>()
        var undos = 0
        compose.setContent {
            TrainPilotTheme {
                Box(Modifier.width(320.dp)) {
                    com.example.ui.screens.CalendarPlannerScreen(
                        state = TrainPilotUiState(selectedCalendarDay = 2, calendarEvents = emptyList(), calendarUndoStack = listOf(emptyList())),
                        onBack = {}, onOpenSettings = {}, onSelectDay = {}, onOpenReplanModal = {},
                        onApplyReplan = { _, _, _ -> }, onOpenWorkoutDetail = {},
                        onAddPlannedWorkoutOnDay = { day, split, _, _ -> assertEquals(5, day); adds += split },
                        onUndoCalendarAction = { undos++ })
                }
            }
        }
        compose.onNodeWithTag("calendar_day_dialog").assertDoesNotExist()
        compose.onNodeWithTag("calendar_day_actions").assertDoesNotExist()
        compose.onNodeWithTag("calendar_undo_action").performClick()
        assertEquals(1, undos)
        compose.onNodeWithTag("calendar_day_5").performClick()
        compose.onNodeWithTag("calendar_day_dialog").assertExists()
        compose.onNodeWithTag("calendar_empty_day").assertExists()
        val bounds = compose.onNodeWithTag("calendar_day_actions").getUnclippedBoundsInRoot()
        assertTrue((bounds.bottom - bounds.top) < 260.dp)
        compose.onAllNodesWithTag("calendar_undo_action").assertCountEquals(1)
        compose.onNodeWithTag("calendar_add_A").performClick()
        compose.onNodeWithTag("calendar_add_B").performClick()
        compose.onNodeWithTag("calendar_day_dialog_close").performClick()
        compose.onNodeWithTag("calendar_day_dialog").assertDoesNotExist()
        compose.onNodeWithTag("calendar_planning_block").assertExists()
        compose.onNodeWithTag("calendar_planning_open").assertDoesNotExist()
        compose.onNodeWithTag("calendar_planning_dialog").assertDoesNotExist()
        assertEquals(listOf("A", "B"), adds); assertEquals(1, undos)
    }

    @Test fun volumePercentageActuallyUpdatesForIncreaseAndDecrease() {
        var state by mutableStateOf(TrainPilotUiState(selectedProgressRangeIndex = 1,
            loggedWorkouts = listOf(row(0, 1500), row(7, 1000))))
        compose.setContent { TrainPilotTheme {
            Column(Modifier.width(360.dp).verticalScroll(rememberScrollState())) {
                MainProgressVolumeAndMuscleSection(state, {}, {}, {}, {})
            }
        } }
        compose.onNodeWithTag("progress_volume_change", useUnmergedTree = true).assertTextEquals("▲ +50%")
        compose.runOnIdle { state = state.copy(loggedWorkouts = listOf(row(0, 500), row(7, 1000))) }
        compose.onNodeWithTag("progress_volume_change", useUnmergedTree = true).assertTextEquals("▼ -50%")
    }

}
