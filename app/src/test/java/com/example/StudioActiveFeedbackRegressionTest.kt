package com.example

import android.content.Context
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.example.model.ExerciseItem
import com.example.model.SubScreen
import com.example.ui.components.StudioActiveExerciseFeedback
import com.example.ui.components.rememberActiveFeedback
import com.example.ui.components.matchesPainPrompt
import com.example.ui.components.StudioActiveWorkoutSessionInfo
import com.example.ui.components.rememberStudioWorkoutCoachOwner
import com.example.ui.components.StudioExerciseFeedbackReview
import com.example.ui.components.StudioWorkoutOverallFeedback
import com.example.ui.components.StudioActiveWorkoutHeaderSequence
import com.example.ui.theme.TrainPilotTheme
import com.example.ui.viewmodel.TrainPilotUiState
import com.repforge.app.ActiveWorkoutStore
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w480dp-h960dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StudioActiveFeedbackRegressionTest {
    @get:Rule val compose = createComposeRule()
    private fun initial() = TrainPilotUiState(isWorkoutSessionActive = true,
        activeWorkoutId = "session", activeWorkoutGeneration = 7,
        currentSubScreen = SubScreen.ACTIVE_STRENGTH,
        activeWorkoutExercises = listOf(ExerciseItem("press", "Nyomás"), ExerciseItem("row", "Evezés")))

    @Test fun activeDayBadgeHasNoDuplicateProgramLabel() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("trainpilot_wear_sync", Context.MODE_PRIVATE).edit().clear().commit()
        ActiveWorkoutStore.saveOwned(context, JSONObject()
            .put("workoutId", "session")
            .put("generation", 7L)
            .put("programName", "Otthoni A/B – Alap")
            .put("dayName", "A"))

        compose.setContent {
            TrainPilotTheme {
                StudioActiveWorkoutSessionInfo(initial().copy(activeWorkoutTitleHu = "Otthoni A/B – Alap • A"))
            }
        }
        compose.waitForIdle()

        compose.onNodeWithTag("active_workout_program_label").assertDoesNotExist()
        compose.onNodeWithTag("active_workout_day").assertIsDisplayed()
        compose.onNodeWithText("A nap").assertIsDisplayed()
    }

    @Test fun activeDayBadgeIsBetweenLargeHeaderAndExerciseSequence() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("trainpilot_wear_sync", Context.MODE_PRIVATE).edit().clear().commit()
        ActiveWorkoutStore.saveOwned(context, JSONObject()
            .put("workoutId", "session")
            .put("generation", 7L)
            .put("programName", "Otthoni A/B – Alap")
            .put("dayName", "A"))
        val state = initial().copy(activeWorkoutTitleHu = "Otthoni A/B – Alap")

        compose.setContent { TrainPilotTheme {
            StudioActiveWorkoutHeaderSequence(
                state = state,
                header = { Text("Otthoni A/B – Alap • 1 / 2 gyakorlat") },
                exerciseSequence = { Text("1. Nyomás    2. Evezés") }
            )
        } }
        compose.waitForIdle()

        val header = compose.onNodeWithTag("active_workout_large_header").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val day = compose.onNodeWithTag("active_workout_day_between_header_and_exercises").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val exercises = compose.onNodeWithTag("active_workout_exercise_sequence_slot").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        compose.onNodeWithText("A nap").assertIsDisplayed()
        assertTrue("Day badge must be below the large workout header", day.top >= header.bottom)
        assertTrue("Day badge must be above the horizontal exercise sequence", day.bottom <= exercises.top)
        compose.onAllNodesWithText("Otthoni A/B – Alap", substring = true).assertCountEquals(1)
    }

    @Test fun summaryReviewsExistingExerciseAnswerAndOnlyExplicitEditOpensTheChoices() {
        val effort = mutableStateOf<String?>("hard")
        var edits = 0
        compose.setContent { TrainPilotTheme {
            StudioExerciseFeedbackReview(effort.value, "Már megadott jegyzet", "hu", "Nyomás", true,
                { effort.value = it; edits++ }, {}, "review_press")
        } }
        compose.onNodeWithTag("review_press_answer").assertTextContains("Túl nehéz", substring = true)
        compose.onNodeWithTag("review_press_editor_hard").assertDoesNotExist()
        compose.runOnIdle { assertEquals(0, edits) }
        compose.onNodeWithTag("review_press_edit").performClick()
        compose.onNodeWithTag("review_press_editor_hard").assertIsSelected()
        compose.onNodeWithTag("review_press_editor_pain").performClick()
        compose.onNodeWithTag("review_press_editor_pain").assertIsSelected()
        compose.runOnIdle { assertEquals(0, edits); assertEquals("hard", effort.value) }
        compose.onNodeWithTag("review_press_cancel").performScrollTo().performClick()
        compose.onNodeWithTag("review_press_answer").assertTextContains("Túl nehéz", substring = true)
        compose.onNodeWithTag("review_press_edit").performClick()
        compose.onNodeWithTag("review_press_editor_hard").assertIsSelected()
        compose.onNodeWithTag("review_press_editor_pain").performClick()
        compose.onNodeWithTag("review_press_save").performScrollTo().performClick()
        compose.onNodeWithTag("review_press_answer").assertTextContains("Fájdalom", substring = true)
        compose.runOnIdle { assertEquals(1, edits); assertEquals("pain", effort.value) }
    }

    @Test fun overallRatingStartsCollapsedAndItsAnswerLeavesTheExerciseReviewUntouched() {
        val overall = mutableStateOf<String?>(null)
        var exerciseEdits = 0
        compose.setContent { TrainPilotTheme { androidx.compose.foundation.layout.Column {
            StudioWorkoutOverallFeedback(overall.value, "", "hu", true, { overall.value = it }, {}, "overall")
            StudioExerciseFeedbackReview("hard", "", "hu", "Nyomás", true,
                { exerciseEdits++ }, {}, "review_press")
        } } }
        compose.onNodeWithText("Edzés összesített visszajelzése").assertIsDisplayed()
        compose.onNodeWithTag("overall_choices_pain").assertDoesNotExist()
        compose.onNodeWithTag("overall_toggle").performClick()
        compose.onNodeWithTag("overall_choices_pain").performClick()
        compose.onNodeWithTag("review_press_answer").assertTextContains("Túl nehéz", substring = true)
        compose.runOnIdle { assertEquals("pain", overall.value); assertEquals(0, exerciseEdits) }
    }

    @Test fun alreadyAnsweredExerciseContinuesWithoutAskingForTheSameFeedbackAgain() {
        var next = 0
        var answers = 0
        compose.setContent { TrainPilotTheme {
            val state = initial().copy(exerciseFeedbackWorkoutId = "session", exerciseFeedbackChoices = mapOf("press" to 2))
            val action = rememberActiveFeedback(state, { next++ }, { _, _ -> answers++ }, { _, _ -> answers++ }) { error("Unexpected finish") }
            Button(action.onNext, Modifier.testTag("next_trigger")) { Text("Next") }
        } }
        compose.onNodeWithTag("next_trigger").performClick()
        compose.onNodeWithTag("active_feedback_prompt").assertDoesNotExist()
        compose.runOnIdle { assertEquals(1, next); assertEquals(0, answers) }
    }

    @Test fun coachViewModelsSurviveItemRemovalAndClearOnlyWhenExerciseScreenCloses() {
        val screen = mutableStateOf(true)
        val item = mutableStateOf(true)
        var cleared = 0
        var created = 0
        var first: androidx.lifecycle.ViewModel? = null
        var observed: androidx.lifecycle.ViewModel? = null
        compose.setContent {
            if (screen.value) {
                val owner = rememberStudioWorkoutCoachOwner()
                if (item.value) {
                    val model = remember(owner) {
                        androidx.lifecycle.ViewModelProvider(owner, object : androidx.lifecycle.ViewModelProvider.Factory {
                            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                                created++
                                @Suppress("UNCHECKED_CAST")
                                return object : androidx.lifecycle.ViewModel() {
                                    override fun onCleared() { cleared++ }
                                } as T
                            }
                        })["advice", androidx.lifecycle.ViewModel::class.java]
                    }
                    SideEffect { observed = model }
                }
            }
        }
        compose.runOnIdle { first = observed; item.value = false }
        compose.runOnIdle { assertEquals(0, cleared); item.value = true }
        compose.runOnIdle { assertSame(first, observed); assertEquals(1, created); screen.value = false }
        compose.runOnIdle { assertEquals(1, cleared) }
    }

    @Test fun inlineFeedbackUsesThePromptEditorInsideTheWorkoutList() {
        var state by mutableStateOf(initial())
        val tag = "active_feedback_session_press"
        compose.setContent { TrainPilotTheme {
            androidx.compose.foundation.lazy.LazyColumn {
                item {
                    StudioActiveExerciseFeedback(state,
                        onEffort = { id, index -> state = state.copy(exerciseFeedbackWorkoutId = "session",
                            exerciseFeedbackChoices = mapOf(id to index)) },
                        onNote = { id, note -> state = state.copy(exerciseFeedbackWorkoutId = "session",
                            exerciseFeedbackNotes = mapOf(id to note)) })
                }
            }
        } }
        compose.onNodeWithText("Milyen volt a gyakorlat?").assertExists()
        compose.onNodeWithTag("${tag}_hard").performClick().assertIsSelected()
        compose.onNodeWithTag("${tag}_note").performTextInput("Stabil")
        compose.runOnIdle {
            assertEquals(4, state.exerciseFeedbackChoices["press"])
            assertEquals("Stabil", state.exerciseFeedbackNotes["press"])
            assertEquals(0, state.activeExerciseIndex)
        }
        compose.onNodeWithTag("${tag}_clear").performClick()
        compose.onNodeWithTag("${tag}_hard").assertIsNotSelected()
    }

    @Test fun nextOffersOptionalFeedbackAndSkipDoesNotInventAnAnswer() {
        var next = 0
        var answers = 0
        compose.setContent { TrainPilotTheme {
            val action = rememberActiveFeedback(initial(), { next++ }, { _, _ -> answers++ }, { _, _ -> answers++ }) { error("Unexpected finish") }
            Button(action.onNext, Modifier.testTag("next_trigger")) { Text("Next") }
        } }
        compose.onNodeWithTag("next_trigger").performClick()
        compose.onNodeWithTag("active_feedback_prompt").assertExists()
        compose.runOnIdle { assertEquals(0, next); assertEquals(0, answers) }
        compose.onNodeWithTag("active_feedback_skip").performClick()
        compose.runOnIdle { assertEquals(1, next); assertEquals(0, answers) }
        compose.onNodeWithTag("active_feedback_prompt").assertDoesNotExist()
    }

    @Test fun answerBelongsToTheDepartingExerciseAndRemoteSelectionDismissesOldPrompt() {
        val state = mutableStateOf(initial())
        var answer: Pair<String, Int>? = null
        var next = 0
        compose.setContent { TrainPilotTheme {
            val action = rememberActiveFeedback(state.value, { next++ }, { id, effort -> answer = id to effort }, { _, _ -> }) { error("Unexpected finish") }
            Button(action.onNext, Modifier.testTag("next_trigger")) { Text("Next") }
        } }
        compose.onNodeWithTag("next_trigger").performClick()
        compose.onNodeWithTag("active_feedback_session_press_hard").performClick()
        compose.runOnIdle { assertEquals("press", answer?.first); assertEquals(4, answer?.second); assertEquals(0, next) }
        compose.onNodeWithTag("active_feedback_next").performClick()
        compose.runOnIdle { assertEquals(1, next) }
        compose.onNodeWithTag("next_trigger").performClick()
        compose.runOnIdle { state.value = state.value.copy(activeExerciseIndex = 1) }
        compose.onNodeWithTag("active_feedback_prompt").assertDoesNotExist()
        compose.runOnIdle { assertEquals(1, next); assertEquals("press", answer?.first) }
    }

    private fun withGraceHarness(onFinish: () -> Unit = { error("Unexpected finish") }, onNext: () -> Unit): MutableState<TrainPilotUiState> {
        val state = mutableStateOf(initial())
        compose.setContent { TrainPilotTheme {
            val action = rememberActiveFeedback(state.value, onNext,
                { id, effort -> state.value = state.value.copy(exerciseFeedbackWorkoutId = "session",
                    exerciseFeedbackChoices = mapOf(id to effort)) },
                { id, note -> state.value = state.value.copy(exerciseFeedbackWorkoutId = "session",
                    exerciseFeedbackNotes = mapOf(id to note)) }) { shown ->
                if (state.value.matchesPainPrompt(shown)) onFinish()
            }
            Button(action.onNext, Modifier.testTag("next_trigger")) { Text("Next") }
        } }
        compose.mainClock.autoAdvance = false // manual clock: the grace countdown is driven by advanceTimeBy
        return state
    }

    private fun tap(tag: String) {
        compose.onNodeWithTag(tag).performClick()
        compose.mainClock.advanceTimeBy(100) // a few frames: the dialog window composes after the click
    }

    @Test fun choosingALevelMovesOnAfterTheGraceAndAnotherTapRestartsIt() {
        var next = 0
        withGraceHarness { next++ }
        tap("next_trigger")
        tap("active_feedback_session_press_hard")
        compose.mainClock.advanceTimeBy(1500)
        compose.runOnIdle { assertEquals(0, next) }
        // Without a restart the first countdown would end ~3 s after "hard" (≈1.5 s from here); with a
        // restart the new one ends ~3 s after "light". The wide gaps absorb the click gestures' clock use.
        tap("active_feedback_session_press_light")
        compose.mainClock.advanceTimeBy(2000)
        compose.runOnIdle { assertEquals("a váltás újraindítja a várakozást", 0, next) }
        compose.mainClock.advanceTimeBy(2000)
        compose.runOnIdle { assertEquals(1, next) }
        compose.onNodeWithTag("active_feedback_prompt").assertDoesNotExist()
    }

    @Test fun noteOrClearCancelsTheGraceAndTheButtonStillMovesOnOnce() {
        var next = 0
        val state = withGraceHarness { next++ }
        tap("next_trigger")
        tap("active_feedback_session_press_hard")
        compose.mainClock.advanceTimeBy(500)
        compose.runOnIdle { state.value = state.value.copy(exerciseFeedbackNotes = mapOf("press" to "Stabil")) }
        compose.mainClock.advanceTimeBy(6000)
        compose.runOnIdle { assertEquals(0, next) }
        compose.onNodeWithTag("active_feedback_prompt").assertExists()
        tap("active_feedback_next")
        compose.mainClock.advanceTimeBy(6000)
        compose.runOnIdle { assertEquals(1, next) }
    }

    @Test fun nextButtonDuringTheGraceMovesOnAtOnceWithoutADoubleAdvance() {
        var next = 0
        withGraceHarness { next++ }
        tap("next_trigger")
        tap("active_feedback_session_press_right")
        compose.mainClock.advanceTimeBy(300)
        tap("active_feedback_next")
        compose.mainClock.advanceTimeBy(6000)
        compose.runOnIdle { assertEquals(1, next) }
        compose.onNodeWithTag("active_feedback_prompt").assertDoesNotExist()
    }

    @Test fun painReplacesCountdownAndReturningKeepsTheAnswerUntilExplicitNext() {
        var next = 0
        val state = withGraceHarness { next++ }
        tap("next_trigger")
        tap("active_feedback_session_press_hard")
        compose.mainClock.advanceTimeBy(1800)
        tap("active_feedback_session_press_pain")
        compose.mainClock.advanceTimeBy(6000)
        compose.onNodeWithTag("active_feedback_prompt").assertDoesNotExist()
        compose.onNodeWithTag("active_pain_prompt").assertExists()
        tap("active_pain_return")
        compose.mainClock.advanceTimeBy(6000)
        compose.runOnIdle {
            assertEquals(0, next)
            assertEquals(5, state.value.exerciseFeedbackChoices["press"])
        }
        tap("next_trigger")
        compose.runOnIdle { assertEquals(1, next) }
    }

    @Test fun inlinePainKeepsNoteAndOnlyExplicitConfirmationRequestsSummary() {
        var state by mutableStateOf(initial().copy(exerciseFeedbackWorkoutId = "session",
            exerciseFeedbackNotes = mapOf("press" to "Bal váll")))
        var finishes = 0
        compose.setContent { TrainPilotTheme {
            val actions = rememberActiveFeedback(state, { error("Unexpected next") },
                { id, index -> state = state.copy(exerciseFeedbackChoices = mapOf(id to index)) },
                { _, _ -> }) { shown ->
                assertTrue(state.matchesPainPrompt(shown))
                finishes++
            }
            actions.editor()
        } }
        compose.onNodeWithTag("active_feedback_session_press_pain").performClick()
        compose.runOnIdle { assertEquals(0, finishes) }
        compose.onNodeWithTag("active_pain_finish").performClick()
        compose.onNodeWithTag("active_pain_prompt").assertDoesNotExist()
        compose.runOnIdle {
            assertEquals(1, finishes)
            assertEquals(5, state.exerciseFeedbackChoices["press"])
            assertEquals("Bal váll", state.exerciseFeedbackNotes["press"])
        }
    }

    @Test fun painFromNextOffersSummaryOnAllThreeExerciseScreensWithoutAdvancing() {
        var finishes = 0
        val state = withGraceHarness(onFinish = { finishes++ }) { error("Unexpected next") }
        val screens = listOf(SubScreen.ACTIVE_STRENGTH, SubScreen.ACTIVE_BILATERAL, SubScreen.ACTIVE_TIMED)
        screens.forEachIndexed { index, screen ->
            compose.runOnIdle { state.value = initial().copy(currentSubScreen = screen) }
            compose.mainClock.advanceTimeBy(100)
            tap("next_trigger")
            tap("active_feedback_session_press_pain")
            compose.runOnIdle { assertEquals(index, finishes) }
            tap("active_pain_finish")
            compose.mainClock.advanceTimeBy(6000)
            compose.runOnIdle { assertEquals(index + 1, finishes) }
            compose.onNodeWithTag("active_pain_prompt").assertDoesNotExist()
        }
    }

    @Test fun painPromptCannotFinishAfterHandoffOrSelectionChange() {
        var finishes = 0
        val state = withGraceHarness(onFinish = { finishes++ }) { error("Unexpected next") }
        tap("next_trigger")
        tap("active_feedback_session_press_pain")
        compose.onNodeWithTag("active_pain_prompt").assertExists()
        compose.runOnIdle {
            val shown = state.value
            assertTrue(shown.matchesPainPrompt(shown))
            for (changed in listOf(shown.copy(activeExerciseIndex = 1), shown.copy(activeWorkoutId = "another"),
                shown.copy(activeWorkoutGeneration = 8), shown.copy(isSavingWorkout = true),
                shown.copy(isWorkoutSessionActive = false), shown.copy(phoneControlsWorkout = false),
                shown.copy(currentSubScreen = SubScreen.WORKOUT_SUMMARY), shown.copy(watchControlPending = true),
                shown.copy(exerciseFeedbackChoices = emptyMap()))) {
                assertFalse(changed.matchesPainPrompt(shown))
            }
            state.value = shown.copy(watchControlPending = true)
        }
        compose.mainClock.advanceTimeBy(6000)
        compose.onNodeWithTag("active_pain_prompt").assertDoesNotExist()
        compose.runOnIdle { assertEquals(0, finishes) }
    }
}
