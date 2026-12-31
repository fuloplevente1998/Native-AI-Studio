package com.example

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import com.example.ui.components.StudioProgramManagementControls
import com.example.ui.theme.TrainPilotTheme
import com.example.model.TrainingProgramModel
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h960dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class StudioProgramManagementControlsTest {
    @get:Rule val compose = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    @Test fun deleteRequiresExplicitConfirmationAndCopyHasItsOwnAction() {
        var deleted = 0; var copies = 0; var saved = 0
        val program = TrainingProgramModel("own", "Saját terv", "Own", "", "", emptyList(), true, false, emptyList())
        compose.setContent { TrainPilotTheme {
            StudioProgramManagementControls(program, false, false, { copies++ }, { deleted++ }, {}, {}, { saved++ })
        } }
        val saveBounds = compose.onNodeWithTag("studio_program_save").getUnclippedBoundsInRoot()
        val deleteBounds = compose.onNodeWithTag("studio_program_delete").getUnclippedBoundsInRoot()
        assertTrue(saveBounds.left < deleteBounds.left)
        compose.onNodeWithTag("studio_program_save").performClick()
        assertEquals(1, saved); assertEquals(0, deleted)
        compose.onNodeWithTag("studio_program_copy").performClick()
        assertEquals(1, copies); assertEquals(0, deleted)
        compose.onNodeWithTag("studio_program_delete").performClick()
        assertEquals(0, deleted)
        compose.onNodeWithTag("studio_program_confirm").performClick()
        assertEquals(1, deleted)
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-mdpi")
    fun compactExerciseKeepsStatsTogetherAndVideoPickerSeparateFromDetails() {
        val name = "Goblet guggolás"
        val exercise = com.example.model.ExerciseItem("press", name, targetRepsText = "8–12", defaultRestSec = 90)
        val day = com.example.model.ProgramDayModel("own:a", "A", "Alap A", "Base A", 45, listOf(exercise))
        val program = TrainingProgramModel("own", "Eredeti", "Original", "", "", emptyList(), true, false, listOf(day))
        val state = com.example.ui.viewmodel.TrainPilotUiState(programs = listOf(program), exercises = listOf(exercise),
            editingProgramId = "own", language = com.example.model.AppLanguage.HU)
        var details = ""
        var youtube = false
        compose.setContent { TrainPilotTheme {
            androidx.compose.runtime.CompositionLocalProvider(
                com.example.ui.components.LocalExerciseYouTubeAction provides { _, _ -> { youtube = true } }
            ) {
                com.example.ui.screens.ProgramEditorScreen(state, {}, {}, {}, {},
                    { _, _, _, _, _ -> }, { details = it }, {})
            }
        } }
        fun bounds(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true).getUnclippedBoundsInRoot()
        val video = "exercise_video_btn_${name.hashCode()}"
        val info = "editor_exercise_details_press"
        assertTrue(bounds("editor_name_press").bottom - bounds("editor_name_press").top < 30.dp)
        assertTrue(bounds("editor_stats_press").bottom - bounds("editor_stats_press").top < 32.dp)
        assertTrue(bounds(video).right - bounds(video).left == 48.dp && bounds(video).right <= bounds(info).left)
        val face = bounds("${video}_visual")
        assertEquals(46.dp, face.right - face.left)
        assertEquals(32.dp, face.bottom - face.top)
        compose.onNodeWithTag(info).performClick()
        assertEquals("press", details)
        compose.onNodeWithTag(video).performClick()
        compose.onNodeWithTag("exercise_source_youtube").performClick()
        assertTrue(youtube)
    }

    @Test fun programSaveCapturesNameAndUnsavedExerciseFieldsWithoutTheIndividualSaveButton() {
        val exercise = com.example.model.ExerciseItem("press", "Nyomás", defaultSets = 3)
        val day = com.example.model.ProgramDayModel("own:a", "A", "Alap A", "Base A", 45, listOf(exercise))
        val program = TrainingProgramModel("own", "Eredeti", "Original", "", "", emptyList(), true, false, listOf(day))
        val state = com.example.ui.viewmodel.TrainPilotUiState(programs = listOf(program), exercises = listOf(exercise),
            editingProgramId = "own", expandedEditorExerciseId = "press")
        var captured: Pair<String, List<com.example.model.StudioProgramPrescriptionDraft>>? = null
        var individualSaves = 0
        compose.setContent { TrainPilotTheme {
            com.example.ui.screens.ProgramEditorScreen(state, {}, {}, {}, {},
                { _, _, _, _, _ -> individualSaves++ }, {}, {},
                onSaveProgram = { name, fields -> captured = name to fields })
        } }
        compose.onNodeWithTag("editor_add_custom_exercise_button").assertDoesNotExist()
        compose.onNodeWithTag("studio_program_name").performTextReplacement("Mentett terv")
        val plus = hasTestTag("editor_stepper_plus") and hasAnyAncestor(hasTestTag("editor_sets_press"))
        compose.onNode(plus).performScrollTo().performClick()
        compose.onNode(plus).performClick()
        compose.onNodeWithTag("studio_program_save").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(0, individualSaves)
            assertEquals("Mentett terv", captured?.first)
            assertEquals(5, captured?.second?.single()?.sets)
            assertEquals("own:a", captured?.second?.single()?.dayKey)
        }
    }
}
