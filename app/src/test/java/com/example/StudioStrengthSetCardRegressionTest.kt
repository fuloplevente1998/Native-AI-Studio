package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.ExerciseSetItem
import com.example.ui.components.StudioStrengthSetCard
import com.example.ui.theme.TrainPilotTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w480dp-h960dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class StudioStrengthSetCardRegressionTest {
    @get:Rule val compose = createComposeRule()

    @Test fun stackedFieldsKeepLabelsAndValuesAwayFromTheOutline() {
        compose.setContent { TrainPilotTheme(fontScaleMultiplier = 1.6f) { Box(Modifier.width(360.dp)) {
            StudioStrengthSetCard(ExerciseSetItem(1, 19.7f, 15, 2, false, id = "set-a"),
                "workout/1/exercise/set-a", AppLanguage.HU, "kg/kar", "ism.", true, true,
                onValues = { _, _, _ -> }, onToggle = {}, onDelete = {})
        } } }
        for ((key, label) in listOf("weight" to "kg/kar", "reps" to "ism.", "rir" to "RIR")) {
            val field = compose.onNodeWithTag("active_set_${key}_1").getUnclippedBoundsInRoot()
            val title = compose.onNodeWithText(label, useUnmergedTree = true).getUnclippedBoundsInRoot()
            assertTrue(label, title.left - field.left >= 12.dp && title.top - field.top >= 6.dp)
        }
        val value = compose.onNodeWithText("19,7", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val weight = compose.onNodeWithTag("active_set_weight_1").getUnclippedBoundsInRoot()
        assertTrue(value.left - weight.left >= 12.dp && weight.bottom - value.bottom >= 6.dp)
    }

    @Test fun dropdownsPreserveOtherValuesAndDoNotCompleteTheSet() {
        var item by mutableStateOf(ExerciseSetItem(1, 5.5f, 15, 2, false, id = "set-a"))
        var completions = 0
        compose.setContent {
            TrainPilotTheme {
                StudioStrengthSetCard(item, "workout/1/exercise/set-a", AppLanguage.HU, "kg", "ism.", true, true,
                    onValues = { kg, reps, rir -> item = item.copy(weightKg = kg, reps = reps,
                        rir = rir ?: item.rir, actualRirProvided = rir != null) },
                    onToggle = { completions++ }, onDelete = {})
            }
        }
        compose.onNodeWithTag("active_set_reps_1").performClick()
        compose.onNodeWithTag("active_set_reps_1_option_20").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(20, item.reps)
            assertEquals(5.5f, item.weightKg)
            assertFalse(item.actualRirProvided)
            assertFalse(item.completed)
            assertEquals(0, completions)
        }
        compose.onNodeWithTag("active_set_rir_1").performClick()
        compose.onNodeWithTag("active_set_rir_1_option_3").performScrollTo().performClick()
        compose.onNodeWithTag("active_set_weight_1").performClick()
        compose.onNodeWithTag("active_set_weight_1_custom").performClick()
        compose.onNodeWithTag("active_set_weight_1_custom_input").performTextReplacement("6,25")
        compose.onNodeWithTag("active_set_weight_1_custom_apply").performClick()
        compose.runOnIdle {
            assertEquals(6.25f, item.weightKg)
            assertEquals(20, item.reps)
            assertEquals(3, item.rir)
            assertTrue(item.actualRirProvided)
            assertFalse(item.completed)
            assertEquals(0, completions)
        }
        compose.onNodeWithTag("toggle_set_1").performClick()
        compose.runOnIdle { assertEquals(1, completions) }
    }

    @Test fun decimalWeightUsesItsCanonicalTextWithoutFloatPrecisionNoise() {
        compose.setContent { TrainPilotTheme {
            StudioStrengthSetCard(ExerciseSetItem(1, 19.7f, 15, 2, false, id = "set-a"),
                "workout/1/exercise/set-a", AppLanguage.HU, "kg", "ism.", true, true,
                onValues = { _, _, _ -> }, onToggle = {}, onDelete = {})
        } }
        compose.onNodeWithTag("active_set_weight_1").assertTextContains("19,7")
    }

    @Test fun completionToggleExposesCheckedStateAndCanBeReversed() {
        var item by mutableStateOf(ExerciseSetItem(1, 5.5f, 15, 2, false, id = "set-a"))
        compose.setContent { TrainPilotTheme {
            StudioStrengthSetCard(item, "workout/1/exercise/set-a", AppLanguage.HU, "kg", "ism.", true, true,
                onValues = { _, _, _ -> }, onToggle = { item = item.copy(completed = !item.completed) }, onDelete = {})
        } }
        val toggle = compose.onNodeWithTag("toggle_set_1")
        toggle.assertContentDescriptionEquals("Sorozat teljesítve").assertIsOff().performClick()
        toggle.assertIsOn().performClick()
        toggle.assertIsOff()
    }

    @Test fun valueControlsShareOneCompactRowAndKeepTouchTargets() {
        compose.setContent { TrainPilotTheme { Box(Modifier.width(355.dp)) {
            StudioStrengthSetCard(ExerciseSetItem(1, 19.7f, 15, 2, false, id = "set-a"),
                "workout/1/exercise/set-a", AppLanguage.HU, "kg", "ism.", true, true,
                onValues = { _, _, _ -> }, onToggle = {}, onDelete = {})
        } } }
        val weight = compose.onNodeWithTag("active_set_weight_1").getUnclippedBoundsInRoot()
        val reps = compose.onNodeWithTag("active_set_reps_1").getUnclippedBoundsInRoot()
        val rir = compose.onNodeWithTag("active_set_rir_1").getUnclippedBoundsInRoot()
        assertEquals(weight.top, reps.top)
        assertEquals(weight.top, rir.top)
        assertTrue(weight.right <= reps.left && reps.right <= rir.left)
        assertTrue(weight.bottom - weight.top >= 48.dp && reps.bottom - reps.top >= 48.dp && rir.bottom - rir.top >= 48.dp)
        val toggleBounds = compose.onNodeWithTag("toggle_set_1").getUnclippedBoundsInRoot()
        val cardBounds = compose.onNodeWithTag("active_strength_set_1").getUnclippedBoundsInRoot()
        assertTrue(toggleBounds.bottom - toggleBounds.top >= 48.dp)
        assertEquals(weight.top, toggleBounds.top)
        compose.onNodeWithTag("set_menu_1").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        assertTrue(cardBounds.bottom - cardBounds.top <= 64.dp)
    }

    @Test fun ownershipLockDisablesValuesCompletionAndDeletionAndClosesAnOpenMenu() {
        var enabled by mutableStateOf(true)
        var changes = 0
        compose.setContent { TrainPilotTheme {
            StudioStrengthSetCard(ExerciseSetItem(1, 5.5f, 15, 2, false, id = "set-a"),
                "workout/1/exercise/set-a", AppLanguage.HU, "kg", "ism.", enabled, true,
                onValues = { _, _, _ -> changes++ }, onToggle = { changes++ }, onDelete = { changes++ })
        } }
        compose.onNodeWithTag("active_set_reps_1").performClick()
        compose.onNodeWithTag("active_set_reps_1_menu").assertExists()
        compose.runOnIdle { enabled = false }
        compose.onNodeWithTag("active_set_reps_1_menu").assertDoesNotExist()
        for (tag in listOf("active_set_weight_1", "active_set_reps_1", "active_set_rir_1", "toggle_set_1", "set_menu_1")) {
            compose.onNodeWithTag(tag).assertIsNotEnabled()
        }
        compose.runOnIdle { assertEquals(0, changes) }
    }

    @Test fun deleteLivesInTheRowMenuAndCallsTheCanonicalCallbackOnce() {
        var deletes = 0
        compose.setContent { TrainPilotTheme {
            StudioStrengthSetCard(ExerciseSetItem(1, 5.5f, 15, 2, false, id = "set-a"),
                "workout/1/exercise/set-a", AppLanguage.HU, "kg", "ism.", true, true,
                onValues = { _, _, _ -> }, onToggle = {}, onDelete = { deletes++ })
        } }
        compose.onNodeWithTag("delete_set_1").assertDoesNotExist()
        compose.onNodeWithTag("set_menu_1").performClick()
        compose.onNodeWithTag("delete_set_1").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(1, deletes) }
        compose.onNodeWithTag("delete_set_1").assertDoesNotExist()
    }

    @Test fun lastTimeLineOnlyAppearsWithSavedHistory() {
        var label by mutableStateOf<String?>(null)
        compose.setContent { TrainPilotTheme {
            StudioStrengthSetCard(ExerciseSetItem(1, 5.5f, 15, 2, false, id = "set-a"),
                "workout/1/exercise/set-a", AppLanguage.HU, "kg", "ism.", true, true,
                onValues = { _, _, _ -> }, onToggle = {}, onDelete = {}, lastLabel = label)
        } }
        compose.onNodeWithTag("active_set_last_1").assertDoesNotExist()
        compose.runOnIdle { label = "legutóbb: 5,5 × 12" }
        compose.onNodeWithTag("active_set_last_1").assertTextEquals("legutóbb: 5,5 × 12")
    }

    @Test fun columnarRowsDropFieldLabelsOnWideCardsButNarrowCardsKeepThem() {
        var width by mutableStateOf(400.dp)
        compose.setContent {
            TrainPilotTheme {
                Box(Modifier.width(width)) {
                    StudioStrengthSetCard(ExerciseSetItem(1, 5.5f, 15, 2, false, id = "set-a"),
                        "workout/1/exercise/set-a", AppLanguage.HU, "kg/kar", "ism.", true, true,
                        onValues = { _, _, _ -> }, onToggle = {}, onDelete = {}, columnarLabels = true)
                }
            }
        }
        // Wide: heads live in the header above the first row, so the field shows only the value.
        compose.onNodeWithTag("active_set_weight_1").assertTextEquals("5,5")
        compose.runOnIdle { width = 280.dp }
        // Narrow: stacked layout, each field keeps its own label.
        compose.onNodeWithTag("active_set_weight_1").assertTextContains("kg/kar")
    }

    @Test fun headerShowsTheThreeColumnHeadsOnce() {
        compose.setContent { TrainPilotTheme { com.example.ui.components.StudioStrengthSetHeader("kg/kar", "ism.") } }
        compose.onNodeWithTag("active_set_header").assertExists()
        for (head in listOf("kg/kar", "ism.", "RIR")) compose.onNodeWithText(head).assertExists()
    }
}
