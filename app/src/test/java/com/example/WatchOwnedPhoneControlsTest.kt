package com.example

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.example.model.AppLanguage
import com.example.ui.components.ActiveWorkoutBottomBar
import com.example.ui.components.ActiveWorkoutLiveBar
import com.example.ui.components.workoutNeedsPhoneTakeBack
import com.example.ui.theme.TrainPilotTheme
import com.example.ui.viewmodel.TrainPilotUiState
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Watch handover device test (FIXES_watch_handover_buttons #6): after "Átadás telefonra" the watch still owns the
 * workout. The phone must not show an active-looking but silent Continue/Finish: Finish is disabled and the
 * explicit take-back (the existing toggleWatchControlMode entry point) is the only offered action.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h800dp-mdpi")
class WatchOwnedPhoneControlsTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val watchOwned = TrainPilotUiState(isWorkoutSessionActive = true, phoneControlsWorkout = false,
        workoutStartedEpochMs = System.currentTimeMillis() - 65_000L)

    @Test fun takeBackIsOfferedOnlyWhileTheWatchOwnsAndNothingIsPending() {
        assertTrue(workoutNeedsPhoneTakeBack(watchOwned))
        assertFalse("phone owner", workoutNeedsPhoneTakeBack(watchOwned.copy(phoneControlsWorkout = true)))
        assertFalse("transfer pending", workoutNeedsPhoneTakeBack(watchOwned.copy(watchControlPending = true)))
        assertFalse("saving", workoutNeedsPhoneTakeBack(watchOwned.copy(isSavingWorkout = true)))
        assertFalse("no workout", workoutNeedsPhoneTakeBack(watchOwned.copy(isWorkoutSessionActive = false)))
    }

    @Test fun liveBarOnWatchOwnedWorkoutDisablesFinishAndContinueBecomesTakeBack() {
        var cont = 0; var finish = 0; var discard = 0; var takeBack = 0
        compose.setContent { TrainPilotTheme {
            ActiveWorkoutLiveBar(watchOwned, onContinue = { cont++ }, onFinish = { finish++ }, onDiscard = { discard++ },
                onTakeBack = { takeBack++ })
        } }
        compose.onNodeWithTag("live_bar_finish").assertIsNotEnabled().performClick()
        compose.onNodeWithTag("live_bar_finish_sheet").assertDoesNotExist()
        compose.onNodeWithTag("live_bar_continue").assertDoesNotExist()
        compose.onNodeWithTag("live_bar_take_back").assertIsEnabled().assertTextContains("Visszavétel", substring = true)
            .performClick()
        compose.runOnIdle {
            assertEquals(1, takeBack)
            assertEquals(0, cont); assertEquals(0, finish); assertEquals(0, discard)
        }
    }

    @Test fun liveBarOnPhoneOwnedWorkoutKeepsContinueAndFinish() {
        var cont = 0; var takeBack = 0
        compose.setContent { TrainPilotTheme {
            ActiveWorkoutLiveBar(watchOwned.copy(phoneControlsWorkout = true), onContinue = { cont++ }, onFinish = {},
                onDiscard = {}, onTakeBack = { takeBack++ })
        } }
        compose.onNodeWithTag("live_bar_take_back").assertDoesNotExist()
        compose.onNodeWithTag("live_bar_finish").assertIsEnabled()
        compose.onNodeWithTag("live_bar_continue").performClick()
        compose.runOnIdle { assertEquals(1, cont); assertEquals(0, takeBack) }
    }

    @Test fun bottomBarShowsExplicitTakeBackNextToDisabledControls() {
        var takeBack = 0; var finish = 0; var next = 0
        // The real screens stack the bar in a Column; the test root would overlay its siblings.
        compose.setContent { TrainPilotTheme { androidx.compose.foundation.layout.Column {
            ActiveWorkoutBottomBar(AppLanguage.HU, enabled = false, hasNext = true, completedSets = 1, totalSets = 3,
                elapsedLabel = "", tagPrefix = "active", onPrevious = {}, onNext = { next++ },
                onFinish = { finish++ }, onDiscard = {}, onTakeBack = { takeBack++ })
        } } }
        compose.onNodeWithTag("active_finish_menu_btn").assertIsNotEnabled()
        compose.onNodeWithTag("active_next_exercise_btn").assertIsNotEnabled()
        compose.onNodeWithTag("active_take_back_btn").assertTextEquals("Edzés visszavétele").performClick()
        compose.runOnIdle { assertEquals(1, takeBack); assertEquals(0, finish); assertEquals(0, next) }
    }

    @Test fun bottomBarWithoutTakeBackHasNoExtraButton() {
        compose.setContent { TrainPilotTheme {
            ActiveWorkoutBottomBar(AppLanguage.HU, enabled = true, hasNext = true, completedSets = 0, totalSets = 3,
                elapsedLabel = "", tagPrefix = "active", onPrevious = {}, onNext = {}, onFinish = {}, onDiscard = {})
        } }
        compose.onNodeWithTag("active_take_back_btn").assertDoesNotExist()
    }

    /** The take-back buttons reuse the handover bar's entry point; no second ownership path. */
    @Test fun everyTakeBackIsWiredToTheExistingToggleEntryPoint() {
        val root = File("src/main/java/com/example/MainActivity.kt").takeIf { it.isFile }
            ?: File("app/src/main/java/com/example/MainActivity.kt")
        val source = root.readText()
        val wired = Regex("""onTakeBack(Workout)? = \{ viewModel\.toggleWatchControlMode\(context as\? android\.app\.Activity\) \}""")
            .findAll(source).count()
        assertEquals("3 measurement screens + live bar", 4, wired)
        val screens = listOf("ActiveStrengthWorkoutScreen.kt", "ActiveTimedWorkoutScreen.kt", "ActiveBilateralWorkoutScreen.kt")
        screens.forEach { name ->
            val file = File(root.parentFile, "ui/screens/measure/$name").readText()
            assertTrue(name, file.contains("onTakeBack = onTakeBackWorkout.takeIf { com.example.ui.components.workoutNeedsPhoneTakeBack(uiState) }"))
        }
    }
}
