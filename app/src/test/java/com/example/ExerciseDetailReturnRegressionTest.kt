package com.example

import com.example.model.MainTab
import com.example.model.SubScreen
import com.example.ui.viewmodel.TrainPilotViewModel
import com.example.ui.viewmodel.dismissSheetRoute
import com.example.ui.viewmodel.navigateBack
import com.example.ui.viewmodel.navigateToSubScreen
import com.example.ui.viewmodel.openExerciseDetail
import com.example.ui.viewmodel.openQuickWorkoutSheet
import com.example.ui.viewmodel.selectTab
import com.example.ui.viewmodel.toggleQuickWorkoutSheet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Closing an exercise detail returns to the place it was opened from, never to Home. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExerciseDetailReturnRegressionTest {
    /** Same order as the Quick workout sheet host in MainActivity: detail first, then hide the sheet. */
    private fun openFromQuickSheet(vm: TrainPilotViewModel, exerciseId: String) {
        vm.openExerciseDetail(exerciseId)
        vm.toggleQuickWorkoutSheet(false)
    }

    @Test fun closingDetailOpenedFromTheQuickWorkoutSheetReopensThatSheetOnItsTab() {
        val vm = TrainPilotViewModel()
        vm.selectTab(MainTab.PROGRESS)
        vm.openQuickWorkoutSheet(1)
        openFromQuickSheet(vm, "x")
        assertEquals(SubScreen.EXERCISE_DETAIL, vm.uiState.value.currentSubScreen)
        assertFalse(vm.uiState.value.showQuickWorkoutSheet)
        val depth = vm.uiState.value.backStack.size
        vm.dismissSheetRoute(SubScreen.EXERCISE_DETAIL, depth)
        assertEquals(SubScreen.NONE, vm.uiState.value.currentSubScreen)
        assertEquals(MainTab.PROGRESS, vm.uiState.value.currentTab)
        assertTrue(vm.uiState.value.showQuickWorkoutSheet)
        assertEquals(1, vm.uiState.value.quickWorkoutTab)
    }

    @Test fun aDuplicateDismissOfTheDetailDoesNotPopFurtherToHome() {
        val vm = TrainPilotViewModel()
        vm.selectTab(MainTab.PROGRESS)
        vm.openQuickWorkoutSheet(0)
        openFromQuickSheet(vm, "x")
        val depth = vm.uiState.value.backStack.size
        repeat(2) { vm.dismissSheetRoute(SubScreen.EXERCISE_DETAIL, depth) }
        assertEquals(MainTab.PROGRESS, vm.uiState.value.currentTab)
        assertTrue(vm.uiState.value.showQuickWorkoutSheet)
    }

    @Test fun closingDetailOpenedFromTheLibraryRouteReturnsToTheLibrary() {
        val vm = TrainPilotViewModel()
        vm.selectTab(MainTab.PROGRESS)
        vm.navigateToSubScreen(SubScreen.EXERCISE_LIBRARY)
        vm.openExerciseDetail("x")
        assertTrue(vm.navigateBack())
        assertEquals(SubScreen.EXERCISE_LIBRARY, vm.uiState.value.currentSubScreen)
        assertEquals(MainTab.PROGRESS, vm.uiState.value.currentTab)
        assertFalse(vm.uiState.value.showQuickWorkoutSheet)
    }

    @Test fun anAlternativeOpenedInsideTheDetailClosesBackToTheDetailThenTheSheet() {
        val vm = TrainPilotViewModel()
        vm.openQuickWorkoutSheet(2)
        openFromQuickSheet(vm, "a")
        vm.openExerciseDetail("b")
        vm.navigateBack()
        assertEquals(SubScreen.EXERCISE_DETAIL, vm.uiState.value.currentSubScreen)
        assertEquals("a", vm.uiState.value.selectedExerciseId)
        vm.navigateBack()
        assertEquals(SubScreen.NONE, vm.uiState.value.currentSubScreen)
        assertTrue(vm.uiState.value.showQuickWorkoutSheet)
        assertEquals(2, vm.uiState.value.quickWorkoutTab)
    }
}
