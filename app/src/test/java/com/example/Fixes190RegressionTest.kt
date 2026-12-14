package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.model.AppLanguage
import com.example.model.MyEquipment
import com.example.ui.components.CHIP_SELECTION_CHECK_TAG
import com.example.ui.components.TrainPilotFilterChip
import com.example.ui.screens.MyEquipmentSheet
import com.example.ui.theme.TrainPilotPalettes
import com.example.ui.theme.TrainPilotTheme
import com.example.ui.theme.glassTile
import com.example.ui.theme.markedSelectionPaint
import com.example.ui.theme.withGlassClarity
import com.repforge.app.ui.theme.NativeThemeTokens
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode
import java.io.File

/**
 * FIXES 190: a selected Liquid chip / tab / tile is the palette accent with a bright rim, not a slightly darker tint
 * that vanished on saturated scenes and inside sheets; the equipment sheet gets a framed header and one card per section.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h900dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class Fixes190RegressionTest {
    @get:Rule val compose = createComposeRule()

    private val liquidPalettes = TrainPilotPalettes.selectablePalettes.filter { it.isLiquidGlass }

    @Test fun markedSelectionIsReadableAndClearlyDistinctOnEveryLiquidPaletteAndClarity() {
        assertTrue("expected the eight built-in Liquid palettes", liquidPalettes.size >= 8)
        for (base in liquidPalettes) for (clarity in listOf(0, 50, 100)) {
            val p = base.withGlassClarity(clarity)
            val paint = p.markedSelectionPaint()
            val name = "${p.key}@$clarity"
            val onTop = NativeThemeTokens.contrast(paint.onFill, paint.top)
            val onBottom = NativeThemeTokens.contrast(paint.onFill, paint.bottom)
            assertTrue("$name label on top $onTop", onTop >= 4.5f)
            assertTrue("$name label on bottom $onBottom", onBottom >= 4.5f)
            // What an unselected chip looks like: the tile paint over the page.
            val unselected = p.glassTile(p.surfaceElevated, elevated = true).compositeOver(p.background)
            // FIXES 191: the selected fill is glass (translucent) over the page, so its distance to the unselected chip is
            // lower than the opaque fill's was (was >= 2:1); the glossy accent rim carries the rest (>= 3:1 to the chip).
            val fill = NativeThemeTokens.contrast(paint.glassBottom.compositeOver(p.background), unselected)
            assertTrue("$name selected glass fill vs unselected chip $fill", fill >= 1.5f)
            val rim = NativeThemeTokens.contrast(paint.rim, p.background)
            assertTrue("$name rim vs page $rim", rim >= 3f)
            val rimOnChip = NativeThemeTokens.contrast(paint.rim, unselected)
            assertTrue("$name rim vs unselected chip $rimOnChip", rimOnChip >= 3f)
        }
    }

    @Test fun selectedLiquidChipShowsTheCheckOnlyWhenAskedFor() {
        compose.setContent {
            TrainPilotTheme(palette = TrainPilotPalettes.getById(35)) {
                Column {
                    TrainPilotFilterChip(selected = true, onClick = {}, label = { Text("A") }, selectionCheck = true,
                        modifier = Modifier.testTag("chip_a"))
                    TrainPilotFilterChip(selected = false, onClick = {}, label = { Text("B") }, selectionCheck = true,
                        modifier = Modifier.testTag("chip_b"))
                    TrainPilotFilterChip(selected = true, onClick = {}, label = { Text("C") },
                        modifier = Modifier.testTag("chip_c"))
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("chip_a").assertIsSelected()
        compose.onNodeWithTag("chip_c").assertIsSelected()
        // Only the selected chip that asked for it carries the check.
        compose.onAllNodesWithTag(CHIP_SELECTION_CHECK_TAG, useUnmergedTree = true).assertCountEquals(1)
    }

    @Test fun flatThemesKeepTheirOwnSelectedChipWithoutTheLiquidCheck() {
        compose.setContent {
            TrainPilotTheme(palette = TrainPilotPalettes.getById(1)) {
                TrainPilotFilterChip(selected = true, onClick = {}, label = { Text("A") }, selectionCheck = true,
                    modifier = Modifier.testTag("chip_flat"))
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("chip_flat").assertIsSelected()
        compose.onAllNodesWithTag(CHIP_SELECTION_CHECK_TAG, useUnmergedTree = true).assertCountEquals(0)
    }

    @Test fun equipmentSheetHasAFramedHeaderOneCardPerSectionAndLiveCounts() {
        compose.setContent {
            TrainPilotTheme(palette = TrainPilotPalettes.getById(35)) {
                MyEquipmentSheet(AppLanguage.HU, "Otthon", "Saját testsúly", true, {}, { _, _ -> })
            }
        }
        compose.waitForIdle()
        for (tag in listOf("my_equipment_header", "my_equipment_section_location", "my_equipment_section_presets",
            "my_equipment_section_items"))
            compose.onNodeWithTag(tag, useUnmergedTree = true).assertExists()
        val total = MyEquipment.labels.size
        compose.onNodeWithText("Otthon • 1 eszköz").assertExists()
        compose.onNodeWithText("1 / $total").assertExists()
        // Selected place, the matching "Csak testsúly" preset and the one selected item carry the check.
        compose.onAllNodesWithTag(CHIP_SELECTION_CHECK_TAG, useUnmergedTree = true).assertCountEquals(3)
        compose.onNodeWithTag("my_equipment_item_Kettlebell").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Otthon • 2 eszköz").assertExists()
        compose.onNodeWithText("2 / $total").assertExists()
        compose.onAllNodesWithTag(CHIP_SELECTION_CHECK_TAG, useUnmergedTree = true).assertCountEquals(3)
    }

    @Test fun everyWeakSelectorUsesTheSharedMarkedPaint() {
        fun src(path: String) = File("src/main/java/com/example/$path").readText()
        for (file in listOf("ui/components/TrainPilotControls.kt", "ui/screens/workout/ProgramsListScreen.kt",
            "ui/screens/workout/ExerciseLibraryViewMode.kt", "ui/screens/StudioWorkoutModesDialog.kt",
            "ui/components/common/TrainPilotSheetSections.kt"))
            assertTrue(file, src(file).contains("markedSelectionPaint()"))
        // The chip no longer builds a live lens for the selected state, and the form sheet frames its title.
        assertTrue(!src("ui/components/TrainPilotControls.kt").contains("live = liveGlass && selected"))
        assertTrue(src("ui/components/TrainPilotScreenSheet.kt").contains("TrainPilotSheetTitleFrame { title() }"))
    }

    @Test fun sheetsWithTheirOwnTitleUseTheLiquidTitleFrame() {
        fun src(path: String) = File("src/main/java/com/$path").readText()
        for (file in listOf("example/ui/screens/progress/ProgressVolumeAndMuscle.kt", "example/ui/screens/health/HealthTabScreen.kt",
            "example/ui/screens/health/HealthWeightAndGoals.kt", "example/ui/screens/StudioStatisticsScreen.kt",
            "example/ui/screens/workout/ProgramsListScreen.kt", "example/ui/screens/settings/GoogleCloudSyncCard.kt",
            "example/ui/components/TrainPilotRangeCalendarSheet.kt", "example/ui/components/ActiveWorkoutBottomBar.kt",
            "example/ui/components/CompactCalendarDialog.kt", "example/ui/components/ExerciseFeedbackChips.kt",
            "example/ui/components/visual/MuscleHeatmapCard.kt", "example/ui/components/common/CustomThemeEditorSheet.kt",
            "example/ui/components/common/PalettePickerSheet.kt", "repforge/app/ui/journal/JournalDateTimePicker.kt",
            "repforge/app/ui/workout/ActiveWorkoutScreen.kt"))
            assertTrue(file, src(file).contains("TrainPilotSheetTitleFrame"))
        // The frame is Liquid-only: every other theme gets the content untouched.
        val frame = src("example/ui/components/common/TrainPilotSheetSections.kt").substringAfter("fun TrainPilotSheetTitleFrame(")
        assertTrue(frame.contains("if (!p.isLiquidGlass) { content(); return }"))
    }
}
