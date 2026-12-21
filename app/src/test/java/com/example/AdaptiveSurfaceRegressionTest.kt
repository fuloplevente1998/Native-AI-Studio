package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import com.example.ui.components.TrainPilotPrimaryButton
import com.example.ui.components.TrainPilotSecondaryButton
import com.example.ui.screens.ExerciseMetaRow
import com.example.ui.screens.WorkoutStatGroup
import com.example.ui.theme.TrainPilotTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class AdaptiveSurfaceRegressionTest {
    @get:Rule val compose = createComposeRule()

    private fun complete(text: String): TextLayoutResult {
        val layouts = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText(text, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        return layouts.single().also { layout ->
            assertFalse(text, layout.didOverflowHeight)
            assertEquals(text, text.length, layout.getLineEnd(layout.lineCount - 1, visibleEnd = true))
            for (i in 0 until layout.lineCount) {
                assertFalse(text, layout.isLineEllipsized(i))
                assertTrue(text, layout.getLineRight(i) - layout.getLineLeft(i) <= layout.size.width + 1f)
            }
        }
    }

    @Test fun largeMuscleNamesAndExplanationStayComplete() {
        val loads = listOf(com.example.ui.components.MuscleLoadItem(
            "shoulders", "Schultern", "3", 100, 1f, "", emptyList(), ""))
        compose.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                com.example.localization.LocalTrainPilotStrings provides
                    com.example.localization.TrainPilotStrings.forLanguage(com.example.model.AppLanguage.DE)
            ) {
                TrainPilotTheme(fontScaleMultiplier = 1.6f) {
                    Box(Modifier.width(320.dp)) {
                        com.example.ui.components.AnatomicalMuscleHeatmapCard(realMuscleLoads = loads, periodDays = null)
                    }
                }
            }
        }
        assertEquals(1, complete("Schultern").lineCount)
        assertEquals(1, complete("100%").lineCount)
        complete("Satzlast, keine Ermüdung · Details")
    }

    @Test fun germanMetadataUsesFullWidthWhenTheLabelWouldBreak() {
        compose.setContent { TrainPilotTheme(fontScaleMultiplier = 1.6f) {
            Box(Modifier.width(288.dp)) { ExerciseMetaRow("Sekundärmuskeln", "Trizeps") }
        } }
        assertEquals(1, complete("Sekundärmuskeln").lineCount)
        assertTrue(compose.onNodeWithText("Trizeps").getUnclippedBoundsInRoot().top >=
            compose.onNodeWithText("Sekundärmuskeln").getUnclippedBoundsInRoot().bottom)
    }

    @Test fun longSummaryKeepsNumbersWithUnitsAndInsets() {
        val stats = listOf("Időtartam" to "01:23:45", "Távolság" to "123,45 km", "Energia" to "1750 kcal")
        compose.setContent { TrainPilotTheme(fontScaleMultiplier = 1.6f) {
            Box(Modifier.width(296.dp).testTag("panel")) { WorkoutStatGroup(stats) }
        } }
        val panel = compose.onNodeWithTag("panel").getUnclippedBoundsInRoot()
        var bottom = panel.top
        for ((label, value) in stats) {
            assertEquals(1, complete(value).lineCount)
            val bounds = compose.onNodeWithText(label).getUnclippedBoundsInRoot()
            assertTrue(bounds.top >= bottom && bounds.left - panel.left >= 12.dp && panel.right - bounds.right >= 12.dp)
            bottom = compose.onNodeWithText(value).getUnclippedBoundsInRoot().bottom
        }
    }

    @Test fun shortSummaryStillSharesOneRow() {
        compose.setContent { TrainPilotTheme {
            WorkoutStatGroup(listOf("Idő" to "12:30", "Táv" to "2 km", "Energia" to "80 kcal"))
        } }
        assertEquals(1, listOf("Idő", "Táv", "Energia").map {
            compose.onNodeWithText(it).getUnclippedBoundsInRoot().top
        }.distinct().size)
    }

    @Test fun largeFormLabelsWrapAndBothActionsWork() {
        var count = 0
        compose.setContent { TrainPilotTheme(fontScaleMultiplier = 1.6f) {
            Column(Modifier.width(204.dp)) {
                TrainPilotPrimaryButton("Edzés indítása most", { count++ })
                TrainPilotSecondaryButton("Adatok mentése", { count += 2 })
            }
        } }
        for (text in listOf("Edzés indítása most", "Adatok mentése")) {
            assertTrue(complete(text).lineCount > 1)
            compose.onNodeWithText(text).assertHeightIsAtLeast(48.dp).performClick()
        }
        compose.runOnIdle { assertEquals(3, count) }
    }
}
