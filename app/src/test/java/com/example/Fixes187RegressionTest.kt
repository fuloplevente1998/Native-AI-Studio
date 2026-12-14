package com.example

import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.localization.TrainPilotStrings
import com.example.model.AppLanguage
import com.example.model.MainTab
import com.example.model.SubScreen
import com.example.ui.components.TrainPilotGlobalTopHeaderAndNav
import com.example.ui.components.TrainPilotRouteContent
import com.example.ui.theme.TrainPilotPalettes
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
import org.robolectric.annotation.LooperMode

/** FIXES 187: the Liquid Fotók tab gets the same drop as the other tabs; no stale nav-row frame with the tabs at the bottom. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w393dp-h900dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class Fixes187RegressionTest {
    @get:Rule val compose = createComposeRule()

    private var opened = 0
    private var openSheet by mutableStateOf<SubScreen?>(null)
    private var galleryOpens = true

    private fun progress() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        compose.setContent {
            TrainPilotTheme(palette = TrainPilotPalettes.getById(35)) {
                val state = TrainPilotUiState(currentTab = MainTab.PROGRESS, progressMainSection = 0, openSheetRoute = openSheet)
                TrainPilotRouteContent(state) {
                    com.example.ui.screens.ProgressTabScreen(
                        uiState = state, strings = TrainPilotStrings.forLanguage(AppLanguage.HU),
                        onSelectMainSection = {}, onSelectExercise = {}, onSelectRange = {}, onSelectVolumeBar = {},
                        onSelectExpandedStatsCard = {}, onSelectStatsSubTab = {}, onToggleCardioFilterStepsMode = {},
                        onOpenWorkoutDetail = {}, onOpenSettings = {}, onOpenPalettePicker = {},
                        onOpenPhotos = { opened++; if (galleryOpens) openSheet = SubScreen.PRIVATE_PHOTOS }
                    )
                }
            }
        }
        compose.waitForIdle()
    }

    private val outerPill = hasTestTag("glass_selection_pill") and hasAnyAncestor(hasTestTag("progress_section_track"))
    private fun pill() = compose.onNode(outerPill, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
    private fun tabBounds(id: Int) = compose.onNodeWithTag("progress_section_tab_$id").fetchSemanticsNode().boundsInRoot

    @Test fun liquidPhotosTabStretchesTheDropLikeTheOtherTabsRestsWhileTheGalleryIsOpenAndReturnsWhenItCloses() {
        progress()
        val start = pill()
        val target = tabBounds(1)
        compose.mainClock.autoAdvance = false
        try {
            compose.onNodeWithTag("progress_section_tab_1").performClick()
            var widest = start.width
            var intermediate = false
            repeat(24) {
                compose.mainClock.advanceTimeByFrame()
                val b = pill()
                widest = maxOf(widest, b.width)
                if (b.center.x > minOf(start.center.x, target.center.x) + 1f &&
                    b.center.x < maxOf(start.center.x, target.center.x) - 1f) intermediate = true
            }
            assertTrue("The drop must travel to Fotók", intermediate)
            assertTrue("The drop must stretch towards Fotók", widest > maxOf(start.width, target.width) + 2f)
        } finally { compose.mainClock.autoAdvance = true }
        compose.waitForIdle()
        assertEquals(1, opened)
        compose.onNodeWithTag("progress_section_tab_1").assertIsSelected()
        assertEquals(target.center.x, pill().center.x, 2f)
        // The gallery sheet closes: the drop travels back to the page that is really active.
        compose.runOnIdle { openSheet = null }
        compose.waitForIdle()
        compose.onNodeWithTag("progress_section_tab_0").assertIsSelected()
        assertEquals(tabBounds(0).center.x, pill().center.x, 2f)
    }

    @Test fun aFotokPressThatNeverOpensTheGalleryReleasesTheDropBackToTheActiveTab() {
        galleryOpens = false
        progress()
        compose.mainClock.autoAdvance = false
        try {
            compose.onNodeWithTag("progress_section_tab_1").performClick()
            compose.mainClock.advanceTimeBy(600)
            assertEquals(tabBounds(1).center.x, pill().center.x, 2f)
            // Past the grace the drop goes back: it is never parked on a tab whose page is not shown.
            compose.mainClock.advanceTimeBy(1200)
            compose.mainClock.advanceTimeBy(800)
        } finally { compose.mainClock.autoAdvance = true }
        compose.waitForIdle()
        assertEquals(1, opened)
        compose.onNodeWithTag("progress_section_tab_0").assertIsSelected()
        assertEquals(tabBounds(0).center.x, pill().center.x, 2f)
    }

    @Test fun movingTheNavigationToTheBottomRemovesTheEmptyLiquidFrameOfTheHeaderNavRow() {
        var atBottom by mutableStateOf(false)
        val strings = TrainPilotStrings.forLanguage(AppLanguage.HU)
        compose.setContent {
            TrainPilotTheme(palette = TrainPilotPalettes.getById(35)) {
                Box(Modifier.width(400.dp)) {
                    TrainPilotGlobalTopHeaderAndNav(MainTab.HOME, SubScreen.NONE, AppLanguage.HU, 35, strings,
                        {}, { _, _ -> }, {}, {}, {}, navAtBottom = atBottom)
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("top_nav_row").assertExists()
        compose.onNodeWithTag("glass_pill_row_background_1", useUnmergedTree = true).assertExists()
        // The setting changes while the header stays composed: the row and its frame must both go.
        compose.runOnIdle { atBottom = true }
        compose.waitForIdle()
        compose.onNodeWithTag("top_nav_row").assertDoesNotExist()
        compose.onNodeWithTag("glass_pill_row_background_1", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("glass_pill_row_background_0", useUnmergedTree = true).assertExists()
        // Back to the top: the frame returns with the row.
        compose.runOnIdle { atBottom = false }
        compose.waitForIdle()
        compose.onNodeWithTag("top_nav_row").assertExists()
        compose.onNodeWithTag("glass_pill_row_background_1", useUnmergedTree = true).assertExists()
    }
}
