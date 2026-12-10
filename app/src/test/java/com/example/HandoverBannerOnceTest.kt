package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.localization.TrainPilotStrings
import com.example.model.AppLanguage
import com.example.model.ExerciseItem
import com.example.ui.components.OperationFeedbackKind
import com.example.ui.components.StudioWorkoutHandoverBar
import com.example.ui.components.workoutBannerIsError
import com.example.ui.screens.ActiveBilateralWorkoutScreen
import com.example.ui.screens.ActiveStrengthWorkoutScreen
import com.example.ui.screens.ActiveTimedWorkoutScreen
import com.example.ui.theme.TrainPilotTheme
import com.example.ui.viewmodel.HANDOVER_ACK_MESSAGE
import com.example.ui.viewmodel.TrainPilotUiState
import com.example.ui.viewmodel.withOperationBanner
import androidx.test.core.app.ApplicationProvider
import com.example.ui.components.workoutNeedsPhoneResume
import com.repforge.app.ActiveWorkoutStore
import com.repforge.app.NativeWorkoutSession
import com.repforge.app.PhoneWorkoutExecution
import com.repforge.app.PhoneWorkoutExecutionStore
import com.repforge.app.StudioWorkoutBridge
import com.repforge.app.data.store.TrainPilotUserSettings
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

/**
 * FIXES_handover_resume A: the acknowledged-handover confirmation appeared twice on the workout tab (handover bar +
 * a red line in the measurement screen). The root layout stacks the sticky bar above the screen, as MainActivity does;
 * the message must be shown exactly once and it is not an error, while unclassified/failed banners stay errors.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w800dp-h1000dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class HandoverBannerOnceTest {
    @get:Rule val compose = createComposeRule()
    private val strings = TrainPilotStrings.forLanguage(AppLanguage.HU)
    private val exercises = listOf(ExerciseItem("first", "Első gyakorlat"))
    private val acknowledged = TrainPilotUiState(exercises = exercises, activeWorkoutExercises = exercises,
        activeWorkoutId = "workout", isWorkoutSessionActive = true, selectedExerciseId = exercises[0].id,
        phoneControlsWorkout = true).withOperationBanner(HANDOVER_ACK_MESSAGE, OperationFeedbackKind.SUCCESS)

    @Before fun isolateNativeConnection() {
        val field = PhoneWorkoutExecution::class.java.getDeclaredField("store").apply { isAccessible = true }
        (field.get(null) as? PhoneWorkoutExecutionStore)?.close(); field.set(null, null)
    }

    @Test fun pausedPhoneWorkoutOffersContinueOnlyWhenThePhoneMayResume() {
        assertTrue(workoutNeedsPhoneResume(acknowledged, paused = true))
        assertFalse("running", workoutNeedsPhoneResume(acknowledged, paused = false))
        assertFalse("watch owns it", workoutNeedsPhoneResume(acknowledged.copy(phoneControlsWorkout = false), paused = true))
        assertFalse("transfer pending", workoutNeedsPhoneResume(acknowledged.copy(watchControlPending = true), paused = true))
        assertFalse("saving", workoutNeedsPhoneResume(acknowledged.copy(isSavingWorkout = true), paused = true))
        assertFalse("no workout", workoutNeedsPhoneResume(acknowledged.copy(isWorkoutSessionActive = false), paused = true))
        assertFalse("GPS screen has its own control", workoutNeedsPhoneResume(
            acknowledged.copy(currentSubScreen = com.example.model.SubScreen.ACTIVE_OUTDOOR_GPS), paused = true))
    }

    /** FIXES_handover_resume B: Continue in the bottom dock resumes the durable frame; the button then disappears. */
    @Test fun continueInTheBottomDockResumesTheCollectedWorkoutAtOnce() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        NativeWorkoutSession.installPrepared(context, NativeWorkoutSession.quickCandidate(JSONObject("""
            {"id":"press","name":"Press","repUnit":"ism.","measurementType":"reps","loadType":"weight",
             "sets":[{"setId":"one","set":1,"reps":10,"weight":15,"done":false}]}
        """), TrainPilotUserSettings()))
        val frame = StudioWorkoutBridge.pause(context, true)
        val state = acknowledged.copy(activeWorkoutId = frame.getString("workoutId"),
            activeWorkoutGeneration = frame.getLong("generation"))
        var resumes = 0
        compose.setContent { TrainPilotTheme { Column {
            StudioWorkoutHandoverBar(state, strings) {}
            com.example.ui.components.ActiveWorkoutBottomBar(
                language = AppLanguage.HU, enabled = true, hasNext = true, completedSets = 0, totalSets = 1,
                elapsedLabel = "", tagPrefix = "active", onPrevious = {}, onNext = {}, onFinish = {}, onDiscard = {},
                onResume = com.example.ui.components.workoutResumeAction(state) { resumes++; StudioWorkoutBridge.pause(context, false) })
        } } }
        // Felül nincs Folytatás és nincs "Szünet" felirat; alul van.
        compose.onNodeWithText("Szünet", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("workout_resume_action").assertDoesNotExist()
        compose.onNodeWithTag("active_resume_btn").assertIsEnabled().performClick()
        compose.waitForIdle()
        assertEquals(1, resumes)
        assertFalse(ActiveWorkoutStore.snapshotFlow.value!!.optBoolean("workoutPaused"))
        compose.onNodeWithTag("active_resume_btn").assertDoesNotExist()
    }

    @Test fun acknowledgedHandoverIsAConfirmationButFailuresStayErrors() {
        assertFalse(workoutBannerIsError(acknowledged))
        assertFalse(workoutBannerIsError(acknowledged.withOperationBanner("Folyamatban…", OperationFeedbackKind.RUNNING)))
        assertTrue("legacy unclassified banners keep the error colour",
            workoutBannerIsError(acknowledged.copy(statusBannerMessage = "A szünet nem menthető.", operationBanner = null)))
        assertTrue(workoutBannerIsError(acknowledged.withOperationBanner("Az edzés átadása nem sikerült.", OperationFeedbackKind.FAILED)))
        assertTrue("a stale kind for another message does not classify the new one",
            workoutBannerIsError(acknowledged.copy(statusBannerMessage = "Új hiba")))
        assertFalse(workoutBannerIsError(acknowledged.copy(statusBannerMessage = null, operationBanner = null)))
    }

    @Test fun strengthShowsTheConfirmationOnce() = checkOnce("strength")
    @Test fun timedShowsTheConfirmationOnce() = checkOnce("timed")
    @Test fun bilateralShowsTheConfirmationOnce() = checkOnce("bilateral")

    private fun checkOnce(mode: String) {
        compose.setContent { TrainPilotTheme {
            Column {
                StudioWorkoutHandoverBar(acknowledged, strings) {}
                when (mode) {
                    "strength" -> ActiveStrengthWorkoutScreen(acknowledged, strings, {}, {}, {}, {}, { _, _, _, _ -> }, {},
                        {}, {}, {}, {})
                    "timed" -> ActiveTimedWorkoutScreen(acknowledged, strings, {}, {}, {})
                    else -> ActiveBilateralWorkoutScreen(acknowledged, strings, {}, {}, {})
                }
            }
        } }
        compose.onAllNodesWithText(HANDOVER_ACK_MESSAGE, substring = true, useUnmergedTree = true).assertCountEquals(1)
        compose.onNodeWithTag("workout_inline_status", useUnmergedTree = true).assertTextEquals(HANDOVER_ACK_MESSAGE)
    }
}
