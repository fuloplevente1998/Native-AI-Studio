package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.example.localization.TrainPilotStrings
import com.example.model.AppLanguage
import com.example.model.MainTab
import com.example.model.SubScreen
import com.example.ui.components.LocalPageLayoutRequest
import com.example.ui.components.NavBarPosition
import com.example.ui.components.PageLayoutRequest
import com.example.ui.components.TrainPilotBottomTabBar
import com.example.ui.components.TrainPilotGlobalTopHeaderAndNav
import com.example.ui.components.customizablePage
import com.example.ui.screens.WorkoutTabScreen
import com.example.ui.theme.TrainPilotTheme
import com.example.ui.viewmodel.TrainPilotUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

/** Fő navigáció helye (fent/lent) és a fejléc testreszabás-gombja. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h900dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class NavBarPositionTest {
    @get:Rule val compose = createComposeRule()

    @Test fun parseDefaultsToTopAndOnlyKnowsBottom() {
        assertEquals(NavBarPosition.TOP, NavBarPosition.parse(null))
        assertEquals(NavBarPosition.TOP, NavBarPosition.parse("bogus"))
        assertEquals(NavBarPosition.BOTTOM, NavBarPosition.parse("BOTTOM"))
    }

    @Test fun onlyPagesWithAPageLayoutAreCustomisable() {
        assertEquals("workout", customizablePage(MainTab.WORKOUT, SubScreen.NONE))
        assertEquals("home", customizablePage(MainTab.HOME, SubScreen.NONE))
        assertNull(customizablePage(MainTab.LOG, SubScreen.NONE))
        assertNull(customizablePage(MainTab.WORKOUT, SubScreen.EXERCISE_DETAIL))
    }

    @Test fun bottomPositionMovesTheFiveTabsOutOfTheHeaderAndKeepsTheirTags() {
        var selected by mutableStateOf(MainTab.HOME)
        val strings = TrainPilotStrings.forLanguage(AppLanguage.HU)
        compose.setContent { TrainPilotTheme {
            Box(Modifier.width(400.dp)) {
                TrainPilotGlobalTopHeaderAndNav(selected, SubScreen.NONE, AppLanguage.HU, 1, strings,
                    { selected = it }, { _, _ -> }, {}, {}, {}, navAtBottom = true)
                TrainPilotBottomTabBar(selected, SubScreen.NONE, strings) { selected = it }
            }
        } }
        compose.onNodeWithTag("bottom_tab_bar").assertExists()
        // One row only (the bottom bar's); the header no longer renders its own five-tab row.
        compose.onAllNodesWithTag("top_nav_row").assertCountEquals(1)
        compose.onNodeWithTag("top_nav_workout").performClick()
        compose.runOnIdle { assertEquals(MainTab.WORKOUT, selected) }
    }

    @Test fun headerCustomiseButtonIsOptionalAndCallsBack() {
        var calls = 0
        var withButton by mutableStateOf(false)
        val strings = TrainPilotStrings.forLanguage(AppLanguage.HU)
        compose.setContent { TrainPilotTheme {
            TrainPilotGlobalTopHeaderAndNav(MainTab.WORKOUT, SubScreen.NONE, AppLanguage.HU, 1, strings,
                {}, { _, _ -> }, {}, {}, {}, onCustomize = if (withButton) ({ calls++ }) else null)
        } }
        compose.onNodeWithTag("top_bar_customize_button").assertDoesNotExist()
        compose.runOnIdle { withButton = true }
        compose.onNodeWithTag("top_bar_customize_button").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp).performClick()
        compose.runOnIdle { assertEquals(1, calls) }
    }

    @Test fun headerRequestOpensTheVisiblePageEditorAndHidesItsFooterLink() {
        val request = PageLayoutRequest()
        compose.setContent { TrainPilotTheme {
            CompositionLocalProvider(LocalPageLayoutRequest provides request) {
                WorkoutTabScreen(TrainPilotUiState(), onOpenSettings = {}, onOpenQuickWorkout = {},
                    onOpenExerciseLibrary = {}, onOpenOutdoorWorkout = {}, onOpenProgramsList = {},
                    onOpenProgramEditor = { _, _ -> }, onStartWorkoutDay = {}, onOpenCalendar = {},
                    onOpenCoach = {}, onOpenProgressionModal = {})
            }
        } }
        compose.onNodeWithTag("page_customize_workout").assertDoesNotExist()
        compose.onNodeWithTag("page_layout_editor_workout").assertDoesNotExist()
        // A request for another page is ignored; the matching one starts editing.
        compose.runOnIdle { request.request("home") }
        compose.onNodeWithTag("page_layout_editor_workout").assertDoesNotExist()
        compose.runOnIdle { request.request("workout") }
        compose.onNodeWithTag("page_layout_editor_workout").assertExists()
    }

    @Test fun flatHeaderCapsulesAreShorterThanTheirTouchTargets() {
        assertEquals(46.dp, com.example.ui.components.HeaderCapsuleHeight)
        val strings = TrainPilotStrings.forLanguage(AppLanguage.HU)
        compose.setContent { TrainPilotTheme {
            TrainPilotGlobalTopHeaderAndNav(MainTab.CALENDAR, SubScreen.NONE, AppLanguage.HU, 1, strings,
                {}, { _, _ -> }, {}, {}, {}, onCustomize = {})
        } }
        listOf("top_bar_customize_button", "top_bar_calendar_button", "top_bar_settings_button").forEach {
            compose.onNodeWithTag(it).assertWidthIsEqualTo(48.dp).assertHeightIsEqualTo(48.dp)
        }
        listOf("top_bar_coach_button", "top_bar_journal_button", "top_nav_home", "top_nav_workout", "top_nav_health").forEach {
            compose.onNodeWithTag(it).assertHeightIsAtLeast(48.dp)
        }
    }
}
