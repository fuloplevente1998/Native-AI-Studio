package com.example

import android.content.Intent
import com.example.ui.viewmodel.TrainPilotUiState
import com.example.ui.viewmodel.TrainPilotViewModel
import com.example.ui.viewmodel.consumeFinishWorkoutRequest
import com.example.ui.viewmodel.requestFinishWorkout
import com.repforge.app.WorkoutNotificationActions
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WorkoutNotificationActionsTest {
    @Test fun pauseButtonOnlyWhileRunningAndStopAlwaysAsksInTheApp() {
        assertTrue(WorkoutNotificationActions.showPause(paused = false))
        assertFalse(WorkoutNotificationActions.showPause(paused = true))
        assertTrue(WorkoutNotificationActions.isFinishRequest(Intent(WorkoutNotificationActions.FINISH_WORKOUT)))
        assertFalse(WorkoutNotificationActions.isFinishRequest(Intent("other")))
        assertFalse(WorkoutNotificationActions.isFinishRequest(null))
        assertNotEquals(WorkoutNotificationActions.PAUSE_WORKOUT, WorkoutNotificationActions.FINISH_WORKOUT)
    }

    @Test fun finishRequestNeedsAnActiveWorkoutAndIsConsumedOnce() {
        val model = TrainPilotViewModel()
        model.requestFinishWorkout()
        assertFalse("no workout, no confirmation sheet", model.uiState.value.finishWorkoutRequest)
        model._uiState.value = model._uiState.value.copy(isWorkoutSessionActive = true)
        model.requestFinishWorkout()
        assertTrue(model.uiState.value.finishWorkoutRequest)
        model.consumeFinishWorkoutRequest()
        assertFalse(model.uiState.value.finishWorkoutRequest)
        assertTrue("the request must not save or discard anything", model.uiState.value.isWorkoutSessionActive)
        assertFalse(TrainPilotUiState().finishWorkoutRequest)
    }
}
