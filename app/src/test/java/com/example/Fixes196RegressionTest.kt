package com.example

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * FIXES 196 (B + D), decided on measured evidence from the CI render of 1.7.13 at 393x852 dp:
 * the open program card is 1273 dp tall inside a 674 dp list window, so an outline around it can never
 * close on screen. B replaces that outline with a lighter background band; D gives the exercise delete
 * control the same pill height and shape as the Cancel/Save buttons next to it.
 */
class Fixes196RegressionTest {
    private fun src(path: String) = File("src/main/java/com/example/$path").readText()

    @Test fun openProgramIsMarkedByItsBackgroundNotByAFrameThatCannotClose() {
        val list = src("ui/screens/workout/ProgramsListScreen.kt")
        assertFalse("the open card must not carry an outline", list.contains("openRowPaint"))
        assertFalse(list.contains("Modifier.border(1.5.dp"))
        assertTrue(list.contains("isExpanded -> palette.glassStateTile(palette.primary, palette.primary.copy(alpha = .16f), strong = true)"))
        // The merely active program keeps its weaker tint, so open and active stay distinguishable.
        assertTrue(list.contains("program.isActive -> palette.glassStateTile(palette.primary, palette.primary.copy(alpha = .09f))"))
        assertTrue(list.contains("else -> Color.Transparent"))
    }

    @Test fun exerciseDeleteControlIsTheSamePillAsCancelAndSave() {
        val remove = src("ui/components/StudioProgramManagementControls.kt")
        val compact = remove.substringAfter("if (compact) {").substringBefore("} else TrainPilotDeleteButton")
        // Same minimum height as EditorCancelButton / EditorSaveButton, only narrower.
        assertTrue(compact.contains("Modifier.width(56.dp).heightIn(min = 48.dp)"))
        // FIXES 197 (D2): one rounder pill radius (18 dp) for the whole action row.
        assertTrue(compact.contains("SoftShape(18.dp)"))
        val controls = src("ui/screens/workout/ProgramEditorControls.kt")
        assertSharedPillMetrics(controls)
        // Both themes now use the pill: no Material IconButton circle on the flat theme either.
        assertFalse(compact.contains("TrainPilotIconButton"))
        assertTrue(compact.contains(".trainPilotClickable(tile, enabled = !busy)"))
        assertFalse(compact.contains(".clickable"))
        assertTrue(compact.contains("studio_program_remove_exercise_\$id"))
        // The confirm dialog and the removal callback are untouched.
        assertTrue(remove.contains("studio_program_confirm_remove_exercise"))
        assertTrue(remove.contains("onRemove(id)"))
    }

    private fun assertSharedPillMetrics(controls: String) {
        // FIXES 197 (D2): Cancel and Save carry the same 18 dp pill radius in both themes.
        assertTrue(controls.contains("val shape = SoftShape(18.dp)"))
        assertTrue(controls.contains("heightIn(min = 48.dp)"))
        assertTrue(controls.contains("modifier.heightIn(min = 48.dp), shape = SoftShape(18.dp)"))
    }
}
