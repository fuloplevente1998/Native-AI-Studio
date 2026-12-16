package com.example

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** FIXES 194 (#578 mockup 1): the Programs list window is closed by its bottom action; no doubled plus on "add exercise". */
class Fixes194RegressionTest {
    private fun src(path: String) = File("src/main/java/com/example/$path").readText()

    @Test fun lonelyNewProgramActionClosesTheListWindow() {
        val list = src("ui/screens/workout/ProgramsListScreen.kt")
        assertTrue(list.contains("RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 26.dp, bottomEnd = 26.dp)"))
        // FIXES 197: the closing bar is no longer Liquid-only, so the flag lost its "glass" name.
        assertTrue(list.contains("padding(top = if (singleAction) 0.dp"))
        // The header keeps the same 26 dp outer radius, so the window reads as one closed frame.
        assertTrue(list.contains("val listTopShape = RoundedCornerShape(26.dp)"))
        // Non-Liquid and grouped actions are unchanged.
        assertTrue(list.contains("else SoftShape(18.dp)"))
    }

    @Test fun addExerciseLabelHasNoDuplicatePlusNextToTheIcon() {
        val strings = src("localization/TrainPilotStrings.kt")
        val block = strings.substringAfter("val addExerciseAction: String").substringBefore("val deleteProgramDemoAction")
        assertFalse(block.contains("\"+ "))
        assertTrue(block.contains("\"Gyakorlat hozzáadása\""))
        assertTrue(block.contains("\"Add Exercise\""))
        assertTrue(block.contains("\"Übung hinzufügen\""))
        assertTrue(block.contains("\"Adaugă exercițiu\""))
    }

    @Test fun programsScrollViewportEndsAtTheClosingBarSoTheOpenFrameIsCutFlush() {
        val list = src("ui/screens/workout/ProgramsListScreen.kt")
        assertTrue(list.contains("scrollModifier.padding(bottom = bottomBarInset).verticalScroll(programScroll)"))
        assertFalse(list.contains("Spacer(Modifier.height(bottomBarInset))"))
    }

    @Test fun exerciseDeleteTileIsNotClippedToACircleByIconButton() {
        val remove = src("ui/components/StudioProgramManagementControls.kt")
        val compact = remove.substringAfter("if (compact) {").substringBefore("} else TrainPilotDeleteButton")
        assertFalse(compact.contains("TrainPilotIconButton"))
        assertTrue(compact.contains("Modifier.width(56.dp).heightIn(min = 48.dp)"))
        assertTrue(compact.contains(".trainPilotClickable(tile, enabled = !busy)"))
        assertFalse(compact.contains(".clickable"))
        assertTrue(compact.contains("studio_program_remove_exercise_\$id"))
    }
}
