package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.localization.LocalTrainPilotStrings
import com.example.localization.TrainPilotStrings
import com.example.model.AppLanguage
import com.example.model.ExerciseItem
import com.example.model.ProgramDayModel
import com.example.model.TrainingProgramModel
import com.example.ui.components.CompactCalendarDialog
import com.example.ui.components.CustomThemeEditorSheet
import com.example.ui.components.PalettePickerBottomSheet
import com.example.ui.components.StudioExerciseFeedbackReview
import com.example.ui.components.TrainPilotFilterChip
import com.example.ui.screens.ExerciseLibraryViewMode
import com.example.ui.screens.ExerciseViewModeToggle
import com.example.ui.screens.ProgramsListScreen
import com.example.ui.screens.StudioWorkoutModesDialog
import com.example.ui.theme.CustomThemeDraft
import com.example.ui.theme.CustomThemeStyle
import com.example.ui.theme.LocalGlassOverlay
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.TrainPilotPalettes
import com.example.ui.theme.TrainPilotTheme
import com.example.ui.viewmodel.TrainPilotUiState
import com.example.ui.viewmodel.TrainPilotViewModel
import com.example.ui.viewmodel.mapExerciseEntity
import com.repforge.app.ui.journal.JournalDateTimeSheet
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode
import java.io.File
import java.time.ZoneId

/**
 * FIXES 190 preview, part 2: the other changed surfaces (program tabs and action sheet, view toggle, chip gallery,
 * workout-modes dialog, calendar / theme / journal / feedback sheets). Real composables, Robolectric native graphics,
 * DEMO fixtures only. A render the JVM cannot draw is recorded as <name>-error.txt, not failed. Not emulator pixels.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class Fixes190VisualPreview2JvmTest {
    @get:Rule val compose = createComposeRule()
    private val outDir = File("build/phone-visual-preview-jvm").apply { mkdirs() }
    private val strings = TrainPilotStrings.forLanguage(AppLanguage.HU)

    private fun capture(name: String, paletteId: Int, overlay: Boolean = false, act: () -> Unit = {}, content: @Composable () -> Unit) {
        try {
            val palette = TrainPilotPalettes.getById(paletteId)
            compose.setContent {
                TrainPilotTheme(palette = palette) {
                    CompositionLocalProvider(LocalTrainPilotStrings provides strings, LocalGlassOverlay provides overlay) {
                        Box(Modifier.fillMaxSize().background(LocalTrainPilotPalette.current.background)) { content() }
                    }
                }
            }
            compose.waitForIdle()
            act()
            compose.waitForIdle()
            compose.mainClock.advanceTimeBy(1_500)
            compose.waitForIdle()
            val views = compose.onAllNodes(isRoot()).fetchSemanticsNodes()
                .mapNotNull { (it.root as? ViewRootForTest)?.view }.distinct().filter { it.width > 0 && it.height > 0 }
            assertTrue("$name: no laid-out window", views.isNotEmpty())
            compose.runOnIdle {
                val base = views.maxByOrNull { it.width * it.height }!!
                val merged = Bitmap.createBitmap(base.width, base.height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(merged)
                views.forEach { view ->
                    val single = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                    view.draw(Canvas(single))
                    canvas.drawBitmap(single, 0f, (base.height - view.height).toFloat(), null)
                    single.recycle()
                }
                File(outDir, "$name.png").outputStream().use { check(merged.compress(Bitmap.CompressFormat.PNG, 100, it)) }
                merged.recycle()
            }
        } catch (t: Throwable) {
            File(outDir, "$name-error.txt").writeText(t.stackTraceToString().take(3000))
        }
    }

    private fun exercises(): List<ExerciseItem> {
        val model = TrainPilotViewModel()
        val ids = listOf("goblet-squat", "db-floor-press", "one-arm-row")
        val byId = com.repforge.app.data.db.TrainPilotDatabase.defaultExercises()
            .filter { it.id in ids }.associate { it.id to model.mapExerciseEntity(it) }
        return ids.map { id -> byId[id] ?: ExerciseItem(id, id) }
    }

    private fun state(customTab: Boolean = false): TrainPilotUiState {
        val list = exercises()
        fun days(prefix: String) = listOf(ProgramDayModel("$prefix:a", "A nap", "A", "A", 45, list),
            ProgramDayModel("$prefix:b", "B nap", "B", "B", 45, list.reversed()))
        val programs = listOf(
            TrainingProgramModel("demo-ab", "Demó A/B", "Demo A/B", "Teljes test", "Full body", emptyList(), false, true, days("demo-ab")),
            TrainingProgramModel("demo-ppl", "Demó Push/Pull", "Demo Push/Pull", "Felosztott", "Split", emptyList(), false, false, days("demo-ppl")),
            TrainingProgramModel("demo-own", "Saját program", "Own program", "", "", emptyList(), true, false, days("demo-own")))
        return TrainPilotUiState(language = AppLanguage.HU, programs = programs, exercises = list,
            selectedExerciseId = list.first().id, programsTabCustomOnly = customTab)
    }

    @Composable
    private fun Programs(customTab: Boolean) = ProgramsListScreen(state(customTab), {}, {}, {}, {}, {}, {})

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun ChipGallery() {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Kijelölt chip ✓-vel, ✓ nélkül, nem kijelölt:", color = LocalTrainPilotPalette.current.textPrimary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TrainPilotFilterChip(true, {}, { Text("Otthon") }, selectionCheck = true)
                TrainPilotFilterChip(true, {}, { Text("Szabadtér") })
                TrainPilotFilterChip(false, {}, { Text("Edzőterem") }, selectionCheck = true)
                TrainPilotFilterChip(true, {}, { Text("Kettlebell") }, selectionCheck = true)
                TrainPilotFilterChip(false, {}, { Text("Húzódzkodó rúd") }, selectionCheck = true)
                TrainPilotFilterChip(true, {}, { Text("Gumiszalag / Ellenállás-szalag") }, selectionCheck = true)
            }
            Text("Nézet-váltó (lista / rács):", color = LocalTrainPilotPalette.current.textPrimary)
            ExerciseViewModeToggle(ExerciseLibraryViewMode.LIST, AppLanguage.HU) {}
            ExerciseViewModeToggle(ExerciseLibraryViewMode.GRID, AppLanguage.HU) {}
        }
    }

    // Chip gallery with the sheet paint (separate-window path, where the selection used to vanish) on all 8 Liquid themes.
    @Test fun chips33() = capture("chips-33", 33, overlay = true) { ChipGallery() }
    @Test fun chips34() = capture("chips-34", 34, overlay = true) { ChipGallery() }
    @Test fun chips35() = capture("chips-35", 35, overlay = true) { ChipGallery() }
    @Test fun chips36() = capture("chips-36", 36, overlay = true) { ChipGallery() }
    @Test fun chips37() = capture("chips-37", 37, overlay = true) { ChipGallery() }
    @Test fun chips38() = capture("chips-38", 38, overlay = true) { ChipGallery() }
    @Test fun chips39() = capture("chips-39", 39, overlay = true) { ChipGallery() }
    @Test fun chips40() = capture("chips-40-arany", 40, overlay = true) { ChipGallery() }

    @Test fun programsBuiltin35() = capture("programs-builtin-35", 35, overlay = true) { Programs(false) }
    @Test fun programsCustom35() = capture("programs-custom-35", 35, overlay = true) { Programs(true) }
    @Test fun programsBuiltin40() = capture("programs-builtin-40-arany", 40, overlay = true) { Programs(false) }
    @Test fun programsActionSheet35() = capture("programs-action-sheet-35", 35, act = {
        compose.onAllNodes(hasContentDescription("További műveletek", substring = true))[0].performClick()
    }) { Programs(false) }

    @Test fun modesDialog35() = capture("modes-dialog-35", 35, overlay = true) {
        StudioWorkoutModesDialog(state(), "global", {}, {}, {}, {}, { _, _, _ -> }, {}, {}, {}, embedded = true)
    }
    @Test fun modesDialog40() = capture("modes-dialog-40-arany", 40, overlay = true) {
        StudioWorkoutModesDialog(state(), "global", {}, {}, {}, {}, { _, _, _ -> }, {}, {}, {}, embedded = true)
    }

    @Test fun compactCalendarSheet35() = capture("compact-calendar-sheet-35", 35) {
        CompactCalendarDialog("2026. december 14.", "preview_calendar", {}, asSheet = true) {
            Text("Edzés: Demó A/B · A nap", color = LocalTrainPilotPalette.current.textPrimary)
        }
    }
    @Test fun palettePicker35() = capture("palette-picker-35", 35) {
        PalettePickerBottomSheet(35, null, AppLanguage.HU, 1f, false, {}, {}, {}, {}, {}, {})
    }
    @Test fun customThemeEditor35() = capture("custom-theme-editor-35", 35) {
        CustomThemeEditorSheet(CustomThemeDraft.fromStyle(CustomThemeStyle.entries.first(), "Saját"), "custom:preview",
            AppLanguage.HU, {}, {})
    }
    @Test fun journalDate35() = capture("journal-date-35", 35) {
        JournalDateTimeSheet("2026-12-14T09:30:00Z", ZoneId.of("Europe/Budapest"), "hu", true, {}, {})
    }
    @Test fun feedbackSheet35() = capture("feedback-sheet-35", 35, act = {
        compose.onNodeWithTag("preview_feedback_edit", useUnmergedTree = true).performClick()
    }) {
        StudioExerciseFeedbackReview("right", "", "hu", "Goblet guggolás", true, {}, {}, "preview_feedback")
    }
}
