package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.PageLayoutBlock
import com.example.ui.components.PageLayoutFrame
import com.example.ui.components.PageLayoutGrid
import com.example.ui.components.PageLayoutTile
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.example.localization.TrainPilotStrings
import com.example.model.AppLanguage
import com.example.ui.components.PageLayoutState
import com.example.ui.components.measuredReorderTarget
import com.example.ui.components.reconcilePageLayout
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.WorkoutTabScreen
import com.example.ui.theme.TrainPilotTheme
import com.example.ui.viewmodel.TrainPilotUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w393dp-h900dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TrainPilotPageLayoutRegressionTest {
    @get:Rule val compose = createComposeRule()

    @Test @Config(sdk = [34], qualifiers = "w852dp-h360dp-land-mdpi")
    fun landscapeEditorSeparatesBlockOrderFromInteractivePreview() {
        val ids = listOf("first", "second", "third")
        val layout = PageLayoutState("land_test", ids, ids)
        layout.open()
        compose.setContent {
            TrainPilotTheme {
                PageLayoutFrame(layout, AppLanguage.HU, ids.map { PageLayoutBlock(it, it) }, rememberScrollState(), 6.dp) {
                    androidx.compose.foundation.layout.Column {
                        layout.order.forEach { id ->
                            PageLayoutTile(layout, id) { Box(Modifier.height(48.dp).width(160.dp).testTag("preview_$id")) }
                        }
                    }
                }
            }
        }
        fun bounds(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true)
            .assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue(bounds("page_layout_order").right <= bounds("page_layout_preview").left)
        val first = compose.onNodeWithTag("page_layout_handle_first")
        val distance = bounds("page_layout_handle_second").top - bounds("page_layout_handle_first").top
        first.performTouchInput { swipe(center, center + Offset(0f, distance.toPx()), 350) }
        compose.runOnIdle { assertEquals(listOf("second", "first", "third"), layout.order) }
        assertTrue(bounds("preview_second").top < bounds("preview_first").top)
        compose.onNodeWithTag("page_layout_reset").performClick()
        compose.runOnIdle { assertEquals(ids, layout.order) }
        compose.onNodeWithTag("page_layout_cancel").performClick()
        compose.runOnIdle { assertEquals(null, layout.draft) }
    }

    @Test fun customizeFooterUsesFreeViewportSpaceAndKeepsNormalOverflowSpacing() {
        val density = androidx.compose.ui.unit.Density(1f)
        val arrange = com.example.ui.components.pageFooterArrangement(5.dp, true)
        val sizes = intArrayOf(70, 90, 48)
        val positions = IntArray(3)
        with(arrange) { with(density) { arrange(400, sizes, positions) } }
        assertEquals(listOf(0, 75, 352), positions.toList())
        with(arrange) { with(density) { arrange(218, sizes, positions) } }
        assertEquals(listOf(0, 75, 170), positions.toList())
        val editor = com.example.ui.components.pageFooterArrangement(5.dp, false)
        with(editor) { with(density) { arrange(400, sizes, positions) } }
        assertEquals(listOf(0, 75, 170), positions.toList())
    }

    @Test fun savedOrderRejectsUnknownAndDuplicateBlocksAndIncludesNewBlocks() {
        assertEquals(listOf("health", "profile", "weekly"),
            reconcilePageLayout(listOf("obsolete", "health", "health"), listOf("profile", "health", "weekly")))
        val merge = mapOf("quick" to "modes")
        assertEquals(listOf("library", "modes", "program"), com.example.ui.components.mergeSavedPageBlocks(
            listOf("quick", "library", "modes", "program"), merge))
        assertEquals(listOf("library", "modes", "program"), com.example.ui.components.mergeSavedPageBlocks(
            listOf("library", "quick", "program"), merge))
        assertEquals(listOf("modes", "library"), com.example.ui.components.mergeSavedPageBlocks(
            listOf("modes", "library"), merge))
        val state = PageLayoutState("test", listOf("one", "two"), listOf("two", "one"))
        state.open()
        state.reset()
        assertEquals(listOf("one", "two"), state.draft)
        state.cancel()
        assertEquals(listOf("two", "one"), state.saved)
    }

    @Test fun dailyTilesDragBetweenRowsAndSaveTheMigratedOrder() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("trainpilot-page-layout", Context.MODE_PRIVATE)
        val page = "grid_test"
        val ids = listOf("sleep", "calories", "pulse", "steps", "workout", "recovery")
        val legacy = linkedMapOf("daily_0" to ids.take(3), "daily_1" to ids.drop(3))
        val layout = PageLayoutState(page, listOf("today"), listOf("today"),
            mapOf("daily_1" to listOf("recovery", "steps", "workout")))
        val migrated = listOf("sleep", "calories", "pulse", "recovery", "steps", "workout")
        assertEquals(migrated, layout.childOrder("daily", ids, legacy))
        layout.open()
        compose.setContent {
            TrainPilotTheme {
                PageLayoutFrame(layout, AppLanguage.HU, listOf(PageLayoutBlock("today", "Mai állapot")),
                    rememberScrollState(), 8.dp) {
                    PageLayoutGrid(layout, "daily", ids.map { PageLayoutBlock(it, it) }, 8.dp, legacy) { _, modifier ->
                        Box(modifier.height(52.dp))
                    }
                }
            }
        }
        val sleep = compose.onNodeWithTag("page_layout_grid_daily_sleep")
        val steps = compose.onNodeWithTag("page_layout_grid_daily_steps")
        val start = sleep.getUnclippedBoundsInRoot()
        val end = steps.getUnclippedBoundsInRoot()
        sleep.performTouchInput {
            swipe(center, center + Offset((end.left - start.left).toPx(), (end.top - start.top).toPx()), 350)
        }
        val expected = listOf("calories", "pulse", "recovery", "steps", "sleep", "workout")
        compose.runOnIdle { assertEquals(expected, layout.childOrder("daily", ids, legacy)) }
        compose.onNodeWithTag("page_layout_save").performClick()
        val children = org.json.JSONObject(prefs.getString("${page}_children", "{}")!!)
        val stored = children.getJSONArray("daily")
        assertEquals(expected, List(stored.length()) { stored.getString(it) })
    }

    @Test fun healthEditorKeepsTheThreeColumnGridWhenTheOuterHandleWouldNarrowIt() {
        val ids = listOf("sleep", "calories", "steps")
        val blocks = ids.map { PageLayoutBlock(it, it) }
        val layout = PageLayoutState("health_test", listOf("today"), listOf("today"))
        layout.open()
        compose.setContent {
            TrainPilotTheme {
                Box(Modifier.width(344.dp)) {
                    PageLayoutFrame(layout, AppLanguage.HU, listOf(PageLayoutBlock("today", "Mai állapot")),
                        rememberScrollState(), 8.dp) {
                        PageLayoutTile(layout, "today", hasHorizontalTiles = true, overlayHandle = true) {
                            Box(Modifier.padding(horizontal = 14.dp)) {
                                PageLayoutGrid(layout, "daily", blocks, 8.dp, compactEditor = true) { _, modifier ->
                                    Box(modifier.height(52.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
        val handles = ids.map { compose.onNodeWithTag("page_layout_grid_daily_$it").getUnclippedBoundsInRoot() }
        assertEquals(1, handles.map { it.top }.distinct().size)
        assertTrue(handles.zipWithNext().all { (left, right) -> left.left < right.left })
    }

    @Test fun dragUsesTheMeasuredSpacingOfUnequalCards() {
        val heights = listOf(60f, 240f, 100f)
        assertEquals(0, measuredReorderTarget(heights, 10f, 0, 100f))
        assertEquals(1, measuredReorderTarget(heights, 10f, 0, 140f))
        assertEquals(2, measuredReorderTarget(heights, 10f, 0, 320f))
        assertEquals(0, measuredReorderTarget(heights, 10f, 1, -45f))
    }

    @Test fun workoutEditShowsTheRealModeTilesAndSavesTheirDraggedPosition() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("trainpilot-page-layout", Context.MODE_PRIVATE)
        // Legacy customized layout had two independent blocks. Keep the saved modes
        // position and its existing internal ordering; the retired shortcut disappears.
        prefs.edit().putString("workout", "quick,library,modes,program")
            .putString("workout_children", """{"workout_modes":["reps","timed","outdoor"]}""").commit()
        var opened = 0
        compose.setContent {
            TrainPilotTheme {
                WorkoutTabScreen(TrainPilotUiState(), onOpenSettings = {}, onOpenQuickWorkout = {},
                    onOpenExerciseLibrary = { opened++ }, onOpenOutdoorWorkout = {}, onOpenProgramsList = {},
                    onOpenProgramEditor = { _, _ -> }, onStartWorkoutDay = {}, onOpenCalendar = {},
                    onOpenCoach = {}, onOpenProgressionModal = {})
            }
        }
        compose.onNodeWithTag("page_customize_workout").performScrollTo().performClick()
        compose.onNodeWithTag("page_layout_editor_workout").assertExists()
        val modesHandle = compose.onNodeWithTag("page_layout_handle_modes")
        modesHandle.assertExists()
        compose.onNodeWithTag("workout_tab_timed_card", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("workout_tab_outdoor_card", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("workout_tab_exercise_picker", useUnmergedTree = true)
            .performScrollTo().performTouchInput { click() }
        compose.runOnIdle { assertEquals(0, opened) }
        compose.onNodeWithTag("page_layout_handle_quick").assertDoesNotExist()
        val libraryHandle = compose.onNodeWithTag("page_layout_handle_library")
        libraryHandle.performScrollTo()
        val distance = modesHandle.getUnclippedBoundsInRoot().top - libraryHandle.getUnclippedBoundsInRoot().top
        modesHandle.performTouchInput { swipe(center, center + Offset(0f, -distance.toPx()), 350) }
        val timedHandle = compose.onNodeWithTag("page_layout_horizontal_workout_modes_timed")
        val repsHandle = compose.onNodeWithTag("page_layout_horizontal_workout_modes_reps")
        timedHandle.performScrollTo()
        val sideDistance = timedHandle.getUnclippedBoundsInRoot().left - repsHandle.getUnclippedBoundsInRoot().left
        timedHandle.performTouchInput { swipe(center, center + Offset(-sideDistance.toPx(), 0f), 350) }
        val save = compose.onNodeWithTag("page_layout_save")
        save.assertIsDisplayed().performClick()
        compose.runOnIdle {
            assertEquals(listOf("modes", "library", "program"), prefs.getString("workout", "")!!.split(','))
            val children = org.json.JSONObject(prefs.getString("workout_children", "{}")!!)
                .getJSONArray("workout_modes")
            assertEquals("timed", children.getString(0))
            assertEquals("reps", children.getString(1))
            assertEquals(0, opened)
        }
        assertTrue(compose.onNodeWithTag("page_workout_block_modes", useUnmergedTree = true).getUnclippedBoundsInRoot().top <
            compose.onNodeWithTag("page_workout_block_library", useUnmergedTree = true).getUnclippedBoundsInRoot().top)
        assertTrue(compose.onNodeWithTag("workout_tab_timed_card", useUnmergedTree = true).getUnclippedBoundsInRoot().left <
            compose.onNodeWithTag("workout_tab_exercise_picker", useUnmergedTree = true).getUnclippedBoundsInRoot().left)
    }

    @Test fun homeSupportsLongPressAndFooterAndSavesNewOrderWithoutOpeningTheTile() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("trainpilot-page-layout", Context.MODE_PRIVATE)
        prefs.edit().remove("home").putString("health", "sources,today").apply()
        var profileOpened = 0
        compose.setContent {
            TrainPilotTheme {
                HomeScreen(TrainPilotUiState(), TrainPilotStrings.forLanguage(AppLanguage.HU),
                    onStartOrContinueWorkout = {}, onOpenProgramDayDetails = {},
                    onOpenQuickWorkout = {}, onOpenWatchAndSync = {},
                    onOpenCoachReadiness = {},
                    onOpenGoalsDialog = {}, onOpenPersonalPlanner = { profileOpened++ })
            }
        }
        compose.onNodeWithText("Normál hipertrófia • Dupla progresszió").assertDoesNotExist()
        val pageBlock = compose.onNodeWithTag("page_home_block_profile", useUnmergedTree = true)
        pageBlock.performTouchInput { longClick(Offset(center.x, 8f)) }
        compose.onNodeWithTag("page_layout_editor_home").assertExists()
        compose.runOnIdle { assertEquals(0, profileOpened) }
        compose.onNodeWithTag("page_layout_cancel").performClick()

        compose.onNodeWithTag("page_customize_home").performScrollTo().performClick()
        val moveUp = compose.onNodeWithTag("page_layout_handle_program").fetchSemanticsNode()
            .config[SemanticsActions.CustomActions].first { it.label == "Mozgatás fel" }
        compose.runOnIdle { assertTrue(moveUp.action()) }
        compose.onNodeWithTag("page_layout_save").performClick()
        compose.runOnIdle {
            assertEquals(listOf("program", "profile"), prefs.getString("home", "")!!.split(',').take(2))
            assertEquals("sources,today", prefs.getString("health", ""))
        }
    }

    @Test fun headerCustomizeLetsHomeTilesFlowFromTheTopInsteadOfPinningTheLastTileToTheBottom() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("trainpilot-page-layout", Context.MODE_PRIVATE).edit().remove("home").apply()
        var withHeaderButton by androidx.compose.runtime.mutableStateOf(true)
        compose.setContent {
            TrainPilotTheme {
                androidx.compose.runtime.CompositionLocalProvider(
                    com.example.ui.components.LocalPageLayoutRequest provides
                        (if (withHeaderButton) com.example.ui.components.PageLayoutRequest() else null)
                ) {
                    // requiredHeight + unclipped bounds: the window is only 900 dp; a plain height is clamped to it and
                    // clipped bounds can never exceed it, so the test would pass or fail vacuously.
                    Box(Modifier.requiredHeight(2400.dp).testTag("home_host")) {
                        HomeScreen(TrainPilotUiState(), TrainPilotStrings.forLanguage(AppLanguage.HU),
                            onStartOrContinueWorkout = {}, onOpenProgramDayDetails = {},
                            onOpenQuickWorkout = {}, onOpenWatchAndSync = {},
                            onOpenCoachReadiness = {}, onOpenGoalsDialog = {}, onOpenPersonalPlanner = {})
                    }
                }
            }
        }
        // The 2400 dp host is wider than the 900 dp window and is centred, so measure inside the host.
        val hostTop = { compose.onNodeWithTag("home_host").getUnclippedBoundsInRoot().top }
        val lastBottom = { compose.onNodeWithTag("page_home_block_weekly").getUnclippedBoundsInRoot().bottom - hostTop() }
        assertTrue("with the header ✎ the last tile must follow the others, not sit at the screen bottom",
            lastBottom() < 1800.dp)
        compose.runOnIdle { withHeaderButton = false }
        compose.waitForIdle()
        val footerBottom = compose.onNodeWithTag("page_customize_home").getUnclippedBoundsInRoot().bottom - hostTop()
        val weeklyBottom = lastBottom()
        assertTrue("without the header button the in-page footer is pinned to the bottom (footer=$footerBottom, last tile=$weeklyBottom)",
            footerBottom > 2300.dp)
        assertTrue("the last tile keeps following the other tiles above the footer (footer=$footerBottom, last tile=$weeklyBottom)",
            weeklyBottom < 1800.dp)
    }
}
