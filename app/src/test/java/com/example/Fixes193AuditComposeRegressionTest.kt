package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.localization.LocalTrainPilotStrings
import com.example.localization.TrainPilotStrings
import com.example.model.AppLanguage
import com.example.model.BodyWeightInput
import com.example.ui.components.LocalToday
import com.example.ui.components.rememberToday
import com.example.ui.components.rememberTrackedToday
import com.example.ui.components.trainPilotChartTap
import com.example.ui.screens.HealthWeightEntrySheet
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
import java.time.LocalDate

/**
 * FIXES 193: the behaviour that needs a composition. The weight entry sheet keeps Save off for text that is not a
 * number in range, the shared "today" follows the clock when the app returns to the foreground, and a line chart
 * offers previous/next point to assistive technology. A legacy palette is used: the page-level Liquid AGSL cannot be
 * drawn in Robolectric.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h900dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class Fixes193AuditComposeRegressionTest {
    @get:Rule val compose = createComposeRule()
    private val hu = TrainPilotStrings.forLanguage(AppLanguage.HU)
    private val today = LocalDate.of(2026, 12, 15)

    private fun errorTextCount(problem: BodyWeightInput.Problem): Int {
        val text = BodyWeightInput.errorText(problem, AppLanguage.HU) ?: return -1
        return compose.onAllNodesWithText(text).fetchSemanticsNodes().size
    }

    @Test fun weightSheetKeepsSaveOffForTextThatIsNotAWeight() {
        val submitted = ArrayList<Float>()
        compose.setContent {
            TrainPilotTheme(palette = TrainPilotPalettes.getById(1)) {
                HealthWeightEntrySheet(TrainPilotUiState(showAddWeightDialog = true, currentBodyWeightKg = 80f, language = AppLanguage.HU),
                    hu, null, today, {}, { _, kg, _ -> submitted.add(kg) })
            }
        }
        // Prefilled with the current weight: valid, no error.
        compose.onNodeWithTag("health_weight_save").assertIsEnabled()
        assertEquals(0, errorTextCount(BodyWeightInput.Problem.FORMAT))

        compose.onNodeWithTag("health_weight_input").performTextReplacement("abc")
        compose.onNodeWithTag("health_weight_save").assertIsNotEnabled()
        assertTrue("an unreadable text shows the field error", errorTextCount(BodyWeightInput.Problem.FORMAT) > 0)
        compose.onNodeWithTag("health_weight_save").performClick()

        compose.onNodeWithTag("health_weight_input").performTextReplacement("350")
        compose.onNodeWithTag("health_weight_save").assertIsNotEnabled()
        assertTrue("an out-of-range value shows the range error", errorTextCount(BodyWeightInput.Problem.RANGE) > 0)
        assertEquals(0, errorTextCount(BodyWeightInput.Problem.FORMAT))
        compose.onNodeWithTag("health_weight_save").performClick()

        compose.onNodeWithTag("health_weight_input").performTextReplacement("")
        compose.onNodeWithTag("health_weight_save").assertIsNotEnabled()
        assertEquals("an empty field only disables Save", 0, errorTextCount(BodyWeightInput.Problem.RANGE))

        compose.onNodeWithTag("health_weight_input").performTextReplacement("72,5")
        compose.onNodeWithTag("health_weight_save").assertIsEnabled()
        assertEquals(0, errorTextCount(BodyWeightInput.Problem.FORMAT))
        assertEquals(0, errorTextCount(BodyWeightInput.Problem.RANGE))
        compose.runOnIdle { assertTrue("nothing was submitted for the unusable texts", submitted.isEmpty()) }
        compose.onNodeWithTag("health_weight_save").performClick()
        compose.runOnIdle { assertEquals(listOf(72.5f), submitted) }
    }

    @Test fun weightSheetDateOverlayAnnouncesItsLabelAndValue() {
        compose.setContent {
            TrainPilotTheme(palette = TrainPilotPalettes.getById(1)) {
                HealthWeightEntrySheet(TrainPilotUiState(showAddWeightDialog = true, currentBodyWeightKg = 80f, language = AppLanguage.HU),
                    hu, null, today, {}, { _, _, _ -> })
            }
        }
        compose.onNodeWithTag("health_weight_date_field").assertContentDescriptionEquals("Mérés dátuma: 2026. 12. 15.")
    }

    @Test fun trackedTodayMovesOnWhenTheAppReturnsToTheForeground() {
        var clock = LocalDate.of(2026, 12, 14)
        val owner = object : LifecycleOwner {
            val registry: LifecycleRegistry = LifecycleRegistry.createUnsafe(this)
            override val lifecycle: Lifecycle get() = registry
        }
        owner.registry.currentState = Lifecycle.State.STARTED
        compose.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                val tracked = rememberTrackedToday { clock }
                Text(tracked.toString(), Modifier.testTag("tracked_today"))
            }
        }
        compose.onNodeWithTag("tracked_today").assertTextEquals("2026-12-14")
        // The clock moved on while the app was in the background; coming back must show the new day.
        clock = LocalDate.of(2026, 12, 15)
        compose.runOnIdle { owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME) }
        compose.waitForIdle()
        compose.onNodeWithTag("tracked_today").assertTextEquals("2026-12-15")
    }

    @Test fun theDayProvidedByTheRootWinsOverTheLocalTracker() {
        compose.setContent {
            CompositionLocalProvider(LocalToday provides LocalDate.of(2026, 12, 14)) {
                Text(rememberToday().toString(), Modifier.testTag("provided_today"))
            }
        }
        compose.onNodeWithTag("provided_today").assertTextEquals("2026-12-14")
    }

    @Test fun lineChartOffersPreviousAndNextPointToAssistiveTechnology() {
        val selection = mutableIntStateOf(1)
        compose.setContent {
            CompositionLocalProvider(LocalTrainPilotStrings provides TrainPilotStrings.forLanguage(AppLanguage.EN)) {
                TrainPilotTheme(palette = TrainPilotPalettes.getById(1)) {
                    Box(Modifier.size(120.dp).testTag("chart")
                        .trainPilotChartTap("points", { _, _ -> 0 }, "label", 3, selection.intValue) { selection.intValue = it })
                }
            }
        }
        val middle = compose.onNodeWithTag("chart").fetchSemanticsNode().config[SemanticsActions.CustomActions]
        assertEquals(listOf("Previous point", "Next point"), middle.map { it.label })
        compose.runOnIdle { assertTrue(middle.first { it.label == "Next point" }.action()) }
        compose.runOnIdle { assertEquals(2, selection.intValue) }
        // On the last point there is no next point any more.
        val last = compose.onNodeWithTag("chart").fetchSemanticsNode().config[SemanticsActions.CustomActions]
        assertEquals(listOf("Previous point"), last.map { it.label })
        compose.runOnIdle { assertTrue(last.first { it.label == "Previous point" }.action()) }
        compose.runOnIdle { assertEquals(1, selection.intValue) }
    }
}
