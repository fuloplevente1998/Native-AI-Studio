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
        // FIXES 200: the action sits inside the list's own panel (one background, one frame) with no bar shape
        // or material of its own, so the panel - not a separate bar - closes the window.
        assertTrue(list.contains("bottomInPanel = true"))
        assertFalse(list.contains("actionBarShape"))
        // FIXES 197: the closing bar is no longer Liquid-only, so the flag lost its "glass" name.
        assertTrue(list.contains("padding(top = if (singleAction) 0.dp"))
        // The header keeps the same 26 dp outer radius, so the window reads as one closed frame.
        assertTrue(list.contains("val listTopShape = RoundedCornerShape(26.dp)"))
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
        // FIXES 200: the viewport still ends above the action; its last 24 dp fade into the shared panel.
        assertTrue(list.contains("scrollModifier.padding(bottom = bottomBarInset)\n                    .scrollEdgeFade(bottom = if (programScroll.canScrollForward) 24.dp else 0.dp)\n                    .verticalScroll(programScroll)"))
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
