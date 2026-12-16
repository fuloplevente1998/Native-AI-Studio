package com.example

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.example.localization.TrainPilotStrings
import com.example.model.AppLanguage
import com.example.model.ExerciseItem
import com.example.model.ProgramDayModel
import com.example.model.TrainingProgramModel
import com.example.ui.screens.EditorCancelButton
import com.example.ui.screens.EditorFieldTile
import com.example.ui.screens.EditorNumberBadge
import com.example.ui.screens.EditorSaveButton
import com.example.ui.screens.EditorSaveFillBottom
import com.example.ui.screens.EditorSaveFillTop
import com.example.ui.screens.EditorSaveRim
import com.example.ui.screens.EditorStepperBox
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProgramEditorScreen
import com.example.ui.screens.ProgramsListScreen
import com.example.ui.screens.editorTileEdge
import com.example.ui.theme.GlassMaterialRole
import com.example.ui.theme.TrainPilotPalettes
import com.example.ui.theme.TrainPilotTheme
import com.example.ui.theme.glassTile
import com.example.ui.theme.liquidDropUsesLens
import com.example.ui.theme.markedSelectionPaint
import com.example.ui.viewmodel.INLINE_EDITOR_HOST_HOME
import com.example.ui.viewmodel.TrainPilotUiState
import com.repforge.app.ui.theme.NativeThemeTokens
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
 * FIXES 192: the expanded program (Home card and Programs list) opens smoothly and its editor has a clear design.
 * Home: while the inline editor is open the hero card keeps the bounded Panel paint (no live lens over the whole,
 * resizing card) and one disclosure animates the editor in. Editor: unchosen value tiles have a visible edge, the open
 * exercise / chosen tile are the approved marked selection, the stepper panel is a dark inset (the oval -/+ buttons are
 * unchanged), Mégse is neutral glass and Mentés a solid green with a white label. Every other theme keeps its old paint.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h900dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class Fixes192RegressionTest {
    @get:Rule val compose = createComposeRule()

    private val liquidPalettes = TrainPilotPalettes.selectablePalettes.filter { it.isLiquidGlass }
    private val strings = TrainPilotStrings.forLanguage(AppLanguage.HU)

    private fun src(path: String) = File("src/main/java/com/example/$path").readText()

    // ---------------------------------------------------------------- contrast / material contracts

    @Test fun saveButtonKeepsAReadableWhiteLabelOnBothEndsOfItsGreenFill() {
        for ((name, fill) in listOf("top" to EditorSaveFillTop, "bottom" to EditorSaveFillBottom)) {
            val label = NativeThemeTokens.contrast(Color.White, fill)
            assertTrue("save label on the $name end: $label", label >= 4.5f)
            val rim = NativeThemeTokens.contrast(EditorSaveRim, fill)
            assertTrue("save rim vs the $name end: $rim", rim >= 2.5f)
        }
    }

    @Test fun everyLiquidThemeShowsAnEdgeOnUnchosenTilesAndClearlyMarksTheChosenOne() {
        assertTrue("expected the eight built-in Liquid palettes", liquidPalettes.size >= 8)
        for (p in liquidPalettes) {
            // The exercise card on the page, an unchosen value tile on the card, and the tile's edge.
            val card = p.glassTile(p.surface).compositeOver(p.background)
            val tile = p.textPrimary.copy(alpha = .07f).compositeOver(card)
            val edge = editorTileEdge(p.textPrimary).compositeOver(tile)
            val edgeOnTile = NativeThemeTokens.contrast(edge, tile)
            assertTrue("${p.key} unchosen tile edge vs tile $edgeOnTile", edgeOnTile >= 2.0f)
            val edgeOnCard = NativeThemeTokens.contrast(edge, card)
            assertTrue("${p.key} unchosen tile edge vs card $edgeOnCard", edgeOnCard >= 2.0f)
            // The chosen tile: the marked selection (glass in the theme colour, glossy rim, white label).
            val paint = p.markedSelectionPaint()
            val chosen = paint.glassBottom.compositeOver(Color.White.copy(alpha = .06f).compositeOver(card))
            val fill = NativeThemeTokens.contrast(chosen, tile)
            assertTrue("${p.key} chosen glass fill vs unchosen tile $fill", fill >= 1.35f)
            val rim = NativeThemeTokens.contrast(paint.rim, tile)
            assertTrue("${p.key} chosen rim vs unchosen tile $rim", rim >= 3f)
            val label = NativeThemeTokens.contrast(paint.onFill, chosen)
            assertTrue("${p.key} label on the chosen tile $label", label >= 4.5f)
        }
    }

    @Test fun aPanelNeverBuildsALiveLensWhenTheCallerAsksForPaintOnly() {
        for (role in GlassMaterialRole.values()) {
            val notLive = liquidDropUsesLens(
                glass = true, supported = true, powerSave = false, overlay = false, fullOptics = true,
                measurementChrome = true, allowMeasurement = true, live = false, role = role
            )
            assertFalse("$role must not use a lens when live = false", notLive)
        }
        // A panel is never a lens, whatever the caller asks for (only Button / Selection / Input can be).
        assertFalse(
            liquidDropUsesLens(
                glass = true, supported = true, powerSave = false, overlay = false, fullOptics = true,
                measurementChrome = true, allowMeasurement = true, live = true, role = GlassMaterialRole.Panel
            )
        )
    }

    // ---------------------------------------------------------------- source contracts

    @Test fun homeHeroCardKeepsBoundedPaintWhileTheEditorIsOpenAndOneDisclosureAnimatesIt() {
        val home = src("ui/screens/HomeScreen.kt")
        // Open editor: bounded Panel paint (no live lens over the resizing card); closed: the usual glass material.
        assertTrue(home.contains("Modifier.liquidDropMaterial(palette, SoftShape(20.dp), GlassMaterialRole.Panel, live = false)"))
        assertTrue(home.contains("Modifier.trainPilotGlassMaterial(palette, SoftShape(20.dp))"))
        assertTrue(home.contains("val homeEditorOpen = inlineProgramEditor != null && !state.isWorkoutSessionActive"))
        // One animator (the shared disclosure), started after the first frame, like the Programs list.
        assertTrue(home.contains("TrainPilotAnimatedDisclosure(visible = editorRevealed)"))
        assertTrue(home.contains("LaunchedEffect(Unit) { editorRevealed = true }"))
        assertTrue(home.contains("home_inline_program_editor"))
    }

    @Test fun programEditorUsesTheSharedControlsAndKeepsTheOvalStepperButtons() {
        val editor = src("ui/screens/workout/ProgramEditorScreen.kt")
        for (control in listOf("EditorNumberBadge(", "EditorSummaryChips(", "EditorFieldTile(", "EditorCancelButton(",
            "EditorSaveButton(")) assertTrue(control, editor.contains(control))
        assertEquals("the editor's four steppers are the prominent ones", 4, Regex("prominent = true").findAll(editor).count())
        // The oval -/+ capsules are the approved ones: the stepper still builds exactly those two buttons.
        val controls = src("ui/screens/workout/ProgramEditorControls.kt")
        assertTrue(controls.contains("CapsuleStepperButton(onMinus, Icons.Default.Remove"))
        assertTrue(controls.contains("CapsuleStepperButton(onPlus, Icons.Default.Add"))
        // The calendar move dialog shares the stepper but keeps its previous look.
        val calendar = src("ui/screens/workout/CalendarPlannerScreen.kt")
        assertTrue(calendar.contains("EditorStepperBox("))
        assertFalse(calendar.contains("prominent"))
    }

    @Test fun programRowsAndCardsShowTheirOpenStateInTheirOwnThemeColour() {
        val list = src("ui/screens/workout/ProgramsListScreen.kt")
        assertTrue(list.contains("palette.markedSelectionPaint()"))
        // FIXES 196 (B, approved): the open program is marked by a lighter band, not by an outline. A frame
        // around a 1273 dp card can never close inside a 674 dp window, so the rim was dropped here.
        assertFalse(list.contains("openRowPaint"))
        assertTrue(list.contains("isExpanded -> palette.glassStateTile(palette.primary, palette.primary.copy(alpha = .16f), strong = true)"))
        val card = src("ui/screens/workout/ProgramCard.kt")
        assertTrue(card.contains("program_chevron_"))
        assertTrue(card.contains("val badgeShape = RoundedCornerShape(percent = 50)"))
        assertTrue(card.contains(".markedSelectionSurface(markedPaint, badgeShape, 1.5.dp)"))
        // The delete tile keeps its tag and negative colour.
        val remove = src("ui/components/StudioProgramManagementControls.kt")
        assertTrue(remove.contains("studio_program_remove_exercise_\$id"))
        assertTrue(remove.contains("DARK_NEGATIVE_OUTLINE"))
    }

    // ---------------------------------------------------------------- isolated controls on a Liquid theme

    @Test fun liquidFieldTilesAreOneSelectionGroupAndTheChosenOneIsSelected() {
        var chosen by mutableStateOf("sets")
        compose.setContent {
            TrainPilotTheme(palette = TrainPilotPalettes.getById(35)) {
                Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (key in listOf("sets", "reps")) {
                        EditorFieldTile(key.uppercase(), "3", chosen == key, Modifier.weight(1f).testTag("tile_$key")) { chosen = key }
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("tile_sets").assertIsSelected()
        compose.onNodeWithTag("tile_reps").assertIsNotSelected()
        compose.onNodeWithTag("tile_reps").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("tile_reps").assertIsSelected()
        compose.onNodeWithTag("tile_sets").assertIsNotSelected()
    }

    @Test fun liquidStepperKeepsItsOvalButtonsAndStepsTheValue() {
        var value by mutableIntStateOf(3)
        compose.setContent {
            TrainPilotTheme(palette = TrainPilotPalettes.getById(35)) {
                Box(Modifier.width(320.dp)) {
                    EditorStepperBox(Modifier.testTag("stepper"), "Sorozat", "$value", { value-- }, { value++ }, prominent = true)
                }
            }
        }
        compose.waitForIdle()
        val plus = hasTestTag("editor_stepper_plus") and hasAnyAncestor(hasTestTag("stepper"))
        val minus = hasTestTag("editor_stepper_minus") and hasAnyAncestor(hasTestTag("stepper"))
        compose.onNode(plus).performClick()
        compose.onNode(plus).performClick()
        compose.onNode(minus).performClick()
        compose.runOnIdle { assertEquals(4, value) }
        compose.onNodeWithText("4").assertExists()
    }

    @Test fun liquidNumberBadgeShowsItsNumberOpenOrQuiet() {
        compose.setContent {
            TrainPilotTheme(palette = TrainPilotPalettes.getById(35)) {
                Row {
                    EditorNumberBadge(1, selected = true)
                    EditorNumberBadge(2, selected = false)
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("editor_exercise_badge_1", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("editor_exercise_badge_2").assertExists()
        compose.onNodeWithText("1").assertExists()
        compose.onNodeWithText("2").assertExists()
    }

    @Test fun liquidCancelAndSaveButtonsCallTheirOwnHandler() {
        var cancelled = 0
        var saved = 0
        compose.setContent {
            TrainPilotTheme(palette = TrainPilotPalettes.getById(35)) {
                Column {
                    EditorCancelButton({ cancelled++ }, strings.cancelBtn, Modifier.testTag("cancel"))
                    EditorSaveButton({ saved++ }, strings.saveBtn, Modifier.testTag("save"))
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("save").performClick()
        compose.runOnIdle { assertEquals(0, cancelled); assertEquals(1, saved) }
        compose.onNodeWithTag("cancel").performClick()
        compose.runOnIdle { assertEquals(1, cancelled); assertEquals(1, saved) }
        compose.onNodeWithText(strings.saveBtn).assertExists()
        compose.onNodeWithText(strings.cancelBtn).assertExists()
    }

    // ---------------------------------------------------------------- the same controls on a flat theme

    @Test fun flatThemesKeepTheirOwnEditorControlsWorking() {
        var chosen by mutableStateOf("sets")
        var value by mutableIntStateOf(3)
        var cancelled = 0
        var saved = 0
        compose.setContent {
            TrainPilotTheme(palette = TrainPilotPalettes.getById(1)) {
                Column(Modifier.width(320.dp)) {
                    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (key in listOf("sets", "reps")) {
                            EditorFieldTile(key.uppercase(), "3", chosen == key, Modifier.weight(1f).testTag("flat_$key")) { chosen = key }
                        }
                    }
                    EditorStepperBox(Modifier.testTag("flat_stepper"), "Sorozat", "$value", { value-- }, { value++ })
                    EditorCancelButton({ cancelled++ }, strings.cancelBtn, Modifier.testTag("flat_cancel"))
                    EditorSaveButton({ saved++ }, strings.saveBtn, Modifier.testTag("flat_save"))
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("flat_sets").assertIsSelected()
        compose.onNodeWithTag("flat_reps").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("flat_reps").assertIsSelected()
        compose.onNodeWithTag("flat_sets").assertIsNotSelected()
        val plus = hasTestTag("editor_stepper_plus") and hasAnyAncestor(hasTestTag("flat_stepper"))
        compose.onNode(plus).performClick()
        compose.runOnIdle { assertEquals(4, value) }
        compose.onNodeWithTag("flat_save").performClick()
        compose.onNodeWithTag("flat_cancel").performClick()
        compose.runOnIdle { assertEquals(1, saved); assertEquals(1, cancelled) }
    }

    // ---------------------------------------------------------------- screens (flat theme: page-level Liquid shaders are not drawable on the JVM)

    private val exercise = ExerciseItem("press", "Nyomás", defaultSets = 3)
    private val day = ProgramDayModel("own:a", "A", "Alap A", "Base A", 45, listOf(exercise))
    private val ownProgram = TrainingProgramModel("own", "Eredeti", "Original", "", "", emptyList(), true, false, listOf(day))

    @Test fun editorShowsTheNumberBadgeAndSummaryChipsAndSavesTheEditedValuesOnlyFromMentes() {
        val state = TrainPilotUiState(programs = listOf(ownProgram), exercises = listOf(exercise),
            editingProgramId = "own", expandedEditorExerciseId = "press")
        val toggled = mutableListOf<String>()
        var saved: List<Any>? = null
        compose.setContent {
            TrainPilotTheme(palette = TrainPilotPalettes.getById(1)) {
                ProgramEditorScreen(state, {}, {}, {}, { toggled += it }, { id, sets, reps, weight, rest ->
                    saved = listOf(id, sets, reps, weight, rest)
                }, {}, {})
            }
        }
        compose.waitForIdle()
        // The "1." prefix moved into the number badge; the summary is chips ("3 × ...", load, rest).
        compose.onNodeWithTag("editor_exercise_badge_1", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("3 ×", substring = true, useUnmergedTree = true).assertExists()
        val plus = hasTestTag("editor_stepper_plus") and hasAnyAncestor(hasTestTag("editor_sets_press"))
        compose.onNode(plus).performScrollTo().performClick()
        compose.onNode(plus).performClick()
        compose.runOnIdle { assertTrue("nothing is saved by the steppers alone", saved == null) }
        compose.onNodeWithTag("editor_field_reps_press").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("editor_field_reps_press").assertIsSelected()
        compose.onNodeWithTag("editor_save_press").performScrollTo().performClick()
        compose.runOnIdle {
            val result = requireNotNull(saved) { "Mentés must call the save handler" }
            assertEquals("press", result[0])
            assertEquals(5, result[1])
        }
        compose.onNodeWithTag("editor_cancel_press").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(listOf("press"), toggled) }
    }

    @Test fun programRowsShowAnOpenStateChevronAndTheActiveBadge() {
        val active = TrainingProgramModel("home-basic", "Otthoni A/B", "Home A/B", "Otthon • Kezdő", "Home • Beginner",
            emptyList(), false, true, listOf(ProgramDayModel("d1", "A", "A nap", "Day A", 60, emptyList())))
        val other = TrainingProgramModel("home-level2", "Otthoni A/B – 2. szint", "Home A/B – Level 2", "Otthon • Közép",
            "Home • Intermediate", emptyList(), false, false, listOf(ProgramDayModel("d1", "A", "A nap", "Day A", 60, emptyList())))
        val state = TrainPilotUiState(language = AppLanguage.HU, programs = listOf(active, other))
        compose.setContent {
            TrainPilotTheme(palette = TrainPilotPalettes.getById(1)) {
                Box(Modifier.width(354.dp)) {
                    ProgramsListScreen(state = state, onBack = {}, onOpenSettings = {}, onToggleCustomTab = {},
                        onActivateProgram = {}, onOpenProgramEditor = {}, onOpenExerciseLibrary = {})
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("program_chevron_home-basic", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("program_chevron_home-level2", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("program_active_badge_home-basic", useUnmergedTree = true).assertExists()
    }

    @Test fun homeEditorOpensInsideTheHeroCardAndLeavesItWhenTheStateIsCleared() {
        val homeProgram = TrainingProgramModel("home-basic", "Otthoni A/B – Alap", "Home A/B", "", "", emptyList(), false, true,
            listOf(ProgramDayModel("home-basic:a", "A nap", "A", "A", 60, listOf(exercise))))
        var state by mutableStateOf(TrainPilotUiState(programs = listOf(homeProgram), exercises = listOf(exercise),
            selectedExerciseId = exercise.id, editingProgramId = homeProgram.id))
        compose.setContent {
            TrainPilotTheme(palette = TrainPilotPalettes.getById(1)) {
                HomeScreen(state, strings, {}, {}, {}, {}, {}, {}, {},
                    inlineProgramEditor = { Text("editor", Modifier.testTag("fake_inline_editor")) })
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("home_hero_workout_card").assertExists()
        compose.onNodeWithTag("home_inline_program_editor").assertDoesNotExist()
        compose.runOnIdle {
            state = state.copy(inlineEditorProgramId = homeProgram.id, inlineEditorHost = INLINE_EDITOR_HOST_HOME)
        }
        compose.waitForIdle()
        compose.onNodeWithTag("home_inline_program_editor").assertExists()
        compose.onNodeWithTag("fake_inline_editor", useUnmergedTree = true).assertExists()
        // Another host (the Programs list) must not open the editor on the Home card.
        compose.runOnIdle { state = state.copy(inlineEditorProgramId = null, inlineEditorHost = "") }
        compose.waitForIdle()
        compose.onNodeWithTag("home_inline_program_editor").assertDoesNotExist()
    }
}
