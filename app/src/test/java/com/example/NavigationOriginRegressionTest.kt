package com.example

import com.example.model.ExerciseCategory
import com.example.model.MainTab
import com.example.model.SubScreen
import com.example.ui.viewmodel.TrainPilotViewModel
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import com.example.ui.viewmodel.navigateBack
import com.example.ui.viewmodel.navigateToSubScreen
import com.example.ui.viewmodel.openExerciseDetail
import com.example.ui.viewmodel.openHealthAndExpand
import com.example.ui.viewmodel.openLogWorkoutDetail
import com.example.ui.viewmodel.openLogWorkoutPhotos
import com.example.ui.viewmodel.openLoggedWorkoutRouteMap
import com.example.ui.viewmodel.selectExerciseCategory
import com.example.ui.viewmodel.selectExpandedStatsCard
import com.example.ui.viewmodel.selectLogDetailTab
import com.example.ui.viewmodel.selectProgressMainSection
import com.example.ui.viewmodel.selectStatsSubTab
import com.example.ui.viewmodel.selectTab
import com.example.ui.viewmodel.toggleHealthSection
import com.example.ui.viewmodel.updateExerciseSearch
import com.example.ui.viewmodel.updateLogSearch

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NavigationOriginRegressionTest {
    @Test fun privatePhotosReturnToProgressWithoutAnExtraDestination() {
        val model = TrainPilotViewModel()
        model.selectTab(MainTab.PROGRESS)
        val before = model.uiState.value
        model.navigateToSubScreen(SubScreen.PRIVATE_PHOTOS)
        assertEquals(SubScreen.PRIVATE_PHOTOS, model.uiState.value.currentSubScreen)
        model.navigateBack()
        val after = model.uiState.value
        assertEquals(MainTab.PROGRESS, after.currentTab)
        assertEquals(before.currentSubScreen, after.currentSubScreen)
        assertEquals(before.backStack, after.backStack)
    }

    @Test fun mainTabSwitchResetsOnlyDestinationAndChildReturnKeepsItsKey() {
        val tabs = com.example.model.MainTab.entries
        val none = com.example.model.SubScreen.NONE
        val detail = com.example.model.SubScreen.LOG_WORKOUT_DETAIL
        val start = IntArray(tabs.size)
        for (from in tabs) for (to in tabs) {
            val next = com.example.ui.components.advanceMainTabScrollEpochs(from, none, to, none, start)
            if (from == to) assertSame(start, next)
            else {
                assertEquals(1, next[to.ordinal])
                assertEquals(1, next.sum())
            }
            assertSame(next, com.example.ui.components.advanceMainTabScrollEpochs(to, none, to, detail, next))
            assertSame(next, com.example.ui.components.advanceMainTabScrollEpochs(to, detail, to, none, next))
            assertEquals(0, start.sum())
        }
    }

    @Test fun healthPanelsAreExclusiveAndGoalsOpenOnlyOnAnExplicitEntry() {
        val model = TrainPilotViewModel()
        model.openHealthAndExpand(weeklyGoals = true)
        assertTrue(model.uiState.value.expandedHealthWeeklyGoals)
        model.toggleHealthSection("journal")
        assertTrue(model.uiState.value.expandedHealthJournal)
        model.openHealthAndExpand(connect = true)
        assertTrue(model.uiState.value.expandedHealthConnect)
        assertFalse(model.uiState.value.expandedHealthJournal)
        model.toggleHealthSection("journal")
        assertTrue(model.uiState.value.expandedHealthJournal)
        assertFalse(model.uiState.value.expandedHealthConnect)
        model.selectTab(MainTab.HOME)
        model.selectTab(MainTab.HEALTH)
        assertFalse(model.uiState.value.expandedHealthWeeklyGoals)
        assertFalse(model.uiState.value.expandedHealthJournal)
        assertFalse(model.uiState.value.expandedHealthConnect)
    }

    @Test fun logDetailsRestoreTheOriginSectionAndNestedWorkoutPhotoAndMapFocus() {
        for (section in 0..2) {
            val model = TrainPilotViewModel()
            val originTab = if (section == 1) MainTab.LOG else MainTab.PROGRESS
            model.selectTab(originTab)
            if (section != 1) model.selectProgressMainSection(section)
            model.selectStatsSubTab(1)
            model.selectExpandedStatsCard(2)
            model.updateLogSearch("preserved search")
            val origin = model.uiState.value
            model.openLogWorkoutDetail("workout-a")
            val openedHistory = model.uiState.value.backStack
            model.openLogWorkoutDetail("workout-a")
            assertEquals("Double opening the same detail must not add another back step", openedHistory, model.uiState.value.backStack)
            model.selectLogDetailTab(2)
            model.openLogWorkoutPhotos()
            model.navigateToSubScreen(SubScreen.WATCH_AND_SYNC)
            assertTrue(model.navigateBack())
            assertEquals(SubScreen.PRIVATE_PHOTOS, model.uiState.value.currentSubScreen)
            assertEquals("workout-a", model.uiState.value.privatePhotoWorkoutId)
            model.navigateBack()
            assertEquals(SubScreen.LOG_WORKOUT_DETAIL, model.uiState.value.currentSubScreen)
            assertNull(model.uiState.value.privatePhotoWorkoutId)
            assertEquals(2, model.uiState.value.logDetailTabIndex)
            model.navigateToSubScreen(SubScreen.LOG_ROUTE_MAP)
            model.openLogWorkoutDetail("workout-b")
            model.selectLogDetailTab(0)
            model.navigateBack()
            assertEquals(SubScreen.LOG_ROUTE_MAP, model.uiState.value.currentSubScreen)
            assertEquals("workout-a", model.uiState.value.selectedLogWorkoutId)
            model.navigateBack()
            assertEquals(SubScreen.LOG_WORKOUT_DETAIL, model.uiState.value.currentSubScreen)
            assertEquals(2, model.uiState.value.logDetailTabIndex)
            model.navigateBack()
            val returned = model.uiState.value
            assertEquals(originTab, returned.currentTab)
            assertEquals(SubScreen.NONE, returned.currentSubScreen)
            assertEquals(origin.progressMainSection, returned.progressMainSection)
            assertEquals(origin.statsSubTab, returned.statsSubTab)
            assertEquals(origin.expandedStatsCardIndex, returned.expandedStatsCardIndex)
            assertEquals(origin.logSearchQuery, returned.logSearchQuery)
            assertEquals(origin.backStack, returned.backStack)
            assertEquals(origin.activeSetsByExerciseId, returned.activeSetsByExerciseId)
        }
    }

    @Test fun journalMapUsesTheSelectedWorkoutAndReturnsToTheLog() {
        val model = TrainPilotViewModel()
        model.selectTab(MainTab.LOG)
        model.updateLogSearch("walking")
        model.openLoggedWorkoutRouteMap("gps-workout")
        assertEquals("gps-workout", model.uiState.value.selectedLogWorkoutId)
        assertEquals(SubScreen.LOG_ROUTE_MAP, model.uiState.value.currentSubScreen)
        assertTrue(model.navigateBack())
        assertEquals(MainTab.LOG, model.uiState.value.currentTab)
        assertEquals(SubScreen.NONE, model.uiState.value.currentSubScreen)
        assertEquals("walking", model.uiState.value.logSearchQuery)
    }

    @Test fun exerciseDetailsAndSettingsPopOneRealOriginWithoutAddingHistory() {
        val model = TrainPilotViewModel()
        model.selectTab(MainTab.WORKOUT)
        model.navigateToSubScreen(SubScreen.EXERCISE_LIBRARY)
        model.updateExerciseSearch("guggolás")
        model.selectExerciseCategory(ExerciseCategory.LEGS)
        val library = model.uiState.value
        val exercises = library.exercises.take(2)
        model.openExerciseDetail(exercises[0].id)
        val openedHistory = model.uiState.value.backStack
        model.openExerciseDetail(exercises[0].id)
        assertEquals(openedHistory, model.uiState.value.backStack)
        model.openExerciseDetail(exercises[1].id)
        model.navigateBack()
        assertEquals(exercises[0].id, model.uiState.value.selectedExerciseId)
        assertEquals(SubScreen.EXERCISE_DETAIL, model.uiState.value.currentSubScreen)
        model.navigateBack()
        assertEquals(SubScreen.EXERCISE_LIBRARY, model.uiState.value.currentSubScreen)
        assertEquals(library.exerciseSearchQuery, model.uiState.value.exerciseSearchQuery)
        assertEquals(library.selectedExerciseCategory, model.uiState.value.selectedExerciseCategory)
        assertEquals(library.backStack, model.uiState.value.backStack)
        model.navigateToSubScreen(SubScreen.SETTINGS_MAIN)
        val settingsHistory = model.uiState.value.backStack
        model.navigateToSubScreen(SubScreen.SETTINGS_MAIN)
        assertEquals(settingsHistory, model.uiState.value.backStack)
        model.navigateToSubScreen(SubScreen.BACKUP_RESTORE)
        model.navigateToSubScreen(SubScreen.PERMISSIONS_SCREEN)
        listOf(SubScreen.BACKUP_RESTORE, SubScreen.SETTINGS_MAIN, SubScreen.EXERCISE_LIBRARY).forEach { expected ->
            val size = model.uiState.value.backStack.size
            model.navigateBack()
            assertEquals(expected, model.uiState.value.currentSubScreen)
            assertEquals(size - 1, model.uiState.value.backStack.size)
            assertEquals(MainTab.WORKOUT, model.uiState.value.currentTab)
        }
    }
}
