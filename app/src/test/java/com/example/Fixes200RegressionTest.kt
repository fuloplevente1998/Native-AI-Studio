package com.example

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * FIXES 200 (device screenshot of 1.7.14, approved mockup): "További programok" and the "Új program" action are
 * one panel with one palette background and one frame; no separate bottom bar, corners or hard colour edge.
 */
class Fixes200RegressionTest {
    private fun src(path: String) = File("src/main/java/com/example/$path").readText()

    @Test fun programsActionSitsInsideTheListPanel() {
        val list = src("ui/screens/workout/ProgramsListScreen.kt")
        assertTrue(list.contains("bottomInPanel = true"))
        val bar = list.substringAfter("            bottom = {").substringBefore(".testTag(\"programs_fixed_actions\")")
        assertFalse("no own material on the action bar", bar.contains("pinnedListGlassMaterial"))
        assertFalse(bar.contains("background("))
        assertFalse(bar.contains("trainPilotBorder"))
        assertFalse(list.substringAfter("            bottom = {").substringBefore("TrainPilotGlassPrimaryButton(")
            .contains("HorizontalDivider"))
    }

    @Test fun thePanelRunsUnderTheBottomActionInBothChromePaths() {
        val measured = src("ui/theme/MeasuredScrollChrome.kt")
        assertTrue(measured.contains("val barOutsidePanel = if (bottomInPanel) 0 else lower.height"))
        assertTrue(measured.contains("height - inset - barOutsidePanel"))
        val chrome = src("ui/theme/GlassScrollChrome.kt")
        assertTrue(chrome.contains("if (bottomInPanel) bottom?.invoke()"))
        assertTrue(chrome.contains("if (panel == null || !bottomInPanel) bottom?.invoke()"))
        assertTrue(chrome.contains("bottomInPanel = bottomInPanel"))
    }

    @Test fun theListFadesIntoThePanelAboveTheAction() {
        val list = src("ui/screens/workout/ProgramsListScreen.kt")
        assertTrue(list.contains(".scrollEdgeFade(bottom = if (programScroll.canScrollForward) 24.dp else 0.dp)"))
    }
}
