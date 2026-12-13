package com.example

import com.example.model.SubScreen
import com.example.ui.viewmodel.TrainPilotViewModel
import com.example.ui.viewmodel.navigateToSubScreen
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Opening the exercise library/details from an active workout (swap, video) must not pause at once;
 * any other destination still requires the pause to succeed first (without a native store it cannot, so navigation stays).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LookAroundPauseRegressionTest {
    private fun activeStrength(): TrainPilotViewModel = TrainPilotViewModel().also {
        it._uiState.value = it._uiState.value.copy(isWorkoutSessionActive = true,
            currentSubScreen = SubScreen.ACTIVE_STRENGTH, activeWorkoutSubScreen = SubScreen.ACTIVE_STRENGTH)
    }

    @Test fun libraryAndDetailOpenWithoutAnImmediatePause() {
        for (target in listOf(SubScreen.EXERCISE_LIBRARY, SubScreen.EXERCISE_DETAIL)) {
            val vm = activeStrength()
            vm.navigateToSubScreen(target)
            assertEquals(target, vm._uiState.value.currentSubScreen)
        }
    }

    @Test fun otherDestinationsStillPauseFirst() {
        val vm = activeStrength()
        vm.navigateToSubScreen(SubScreen.BACKUP_RESTORE)
        assertEquals("the pause could not be saved, so the workout screen stays", SubScreen.ACTIVE_STRENGTH,
            vm._uiState.value.currentSubScreen)
    }
}
