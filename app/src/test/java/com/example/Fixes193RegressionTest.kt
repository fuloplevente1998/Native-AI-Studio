package com.example

import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.ui.components.CapsuleStepperButton
import com.example.ui.theme.TrainPilotPalettes
import com.example.ui.theme.TrainPilotTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
 * FIXES 193: wider Programs page with one rounded frame, a larger delete tile, glowing oval -/+ steppers in the
 * program editor and the marked owner selection in the workout [phone | watch] tile. Appearance only.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h900dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class Fixes193RegressionTest {
    @get:Rule val compose = createComposeRule()

    private fun src(path: String) = File("src/main/java/com/example/$path").readText()

    @Test fun theGlowingOvalStepperStillStepsInALiquidTheme() {
        var value by mutableIntStateOf(3)
        compose.setContent {
            TrainPilotTheme(palette = TrainPilotPalettes.getById(35)) {
                Row {
                    CapsuleStepperButton({ value-- }, Icons.Default.Remove, "less", "g_minus", filled = false, glow = true)
                    CapsuleStepperButton({ value++ }, Icons.Default.Add, "more", "g_plus", filled = true, glow = true)
                }
            }
        }
        compose.onNodeWithTag("g_plus").performClick()
        compose.onNodeWithTag("g_plus").performClick()
        compose.onNodeWithTag("g_minus").performClick()
        compose.runOnIdle { assertEquals(4, value) }
    }

    @Test fun editorSteppersAskForTheGlowAndOtherCallersDoNot() {
        val controls = src("ui/screens/workout/ProgramEditorControls.kt")
        assertTrue(controls.contains("\"editor_stepper_minus\", filled = false, glow = prominent)"))
        assertTrue(controls.contains("\"editor_stepper_plus\", filled = true, glow = prominent)"))
        val capsule = src("ui/components/common/HeaderCapsule.kt")
        assertTrue(capsule.contains("glow: Boolean = false"))
        assertTrue(capsule.contains("markedSelectionSurface(marked, HeaderCapsuleShape, 1.5.dp)"))
        // The header buttons keep their old paint unless they opt in.
        assertFalse(src("ui/screens/workout/CalendarPlannerScreen.kt").contains("glow ="))
    }

    @Test fun programsPageIsAsWideAsTheHeaderAndHasOneRoundedFrame() {
        val list = src("ui/screens/workout/ProgramsListScreen.kt")
        assertTrue(list.contains("private val ProgramsPageGutter = TrainPilotCardSpacing.ScreenGutter"))
        // The portrait hero now has its own gutter. The landscape hero shares
        // the end inset of the detail pane instead of adding a second gutter.
        assertEquals(4, Regex("horizontal = ProgramsPageGutter").findAll(list).count())
        assertTrue(list.contains("Box(Modifier.padding(horizontal = ProgramsPageGutter)) { activeCard() }"))
        assertTrue(list.contains(".padding(end = ProgramsPageGutter)"))
        assertTrue(list.contains("val listTopShape = RoundedCornerShape(26.dp)"))
        assertFalse(list.contains("topStart = 26.dp, topEnd = 26.dp"))
    }

    @Test fun deleteTileIsWiderAndKeepsItsTagAndNegativeColours() {
        val remove = src("ui/components/StudioProgramManagementControls.kt")
        assertTrue(remove.contains("Modifier.width(56.dp).heightIn(min = 48.dp)"))
        assertTrue(remove.contains("studio_program_remove_exercise_\$id"))
        assertTrue(remove.contains("TrainPilotActionAppearance.DARK_NEGATIVE_OUTLINE"))
    }

    @Test fun workoutOwnerTileMarksTheChosenSideInLiquid() {
        val bar = src("ui/components/StudioWorkoutHandoverBar.kt")
        assertTrue(bar.contains("Modifier.markedSelectionSurface(markedOwner, half, 1.5.dp)"))
        assertTrue(bar.contains("markedOwner.onFill"))
        // Ownership, ACK and command guards are untouched by this change.
        assertTrue(bar.contains("Compact presentation only. The native ownership, ACK and command guards remain unchanged."))
    }

    @Test fun allMainPagesShareOneScreenGutter() {
        val theme = File("src/main/java/com/repforge/app/ui/theme/TrainPilotVisualSystem.kt").readText()
        assertTrue(theme.contains("val ScreenGutter = 4.dp"))
        val progress = File("src/main/java/com/example/ui/screens/progress/ProgressTabScreen.kt").readText()
        assertFalse(progress.contains("start = 12.dp, end = 12.dp, top = com.example.ui.theme.MainTabContentGap"))
        val health = File("src/main/java/com/example/ui/screens/health/HealthTabScreen.kt").readText()
        assertFalse(health.contains("padding(start = 16.dp, end = 16.dp, bottom = 12.dp)"))
    }
}
