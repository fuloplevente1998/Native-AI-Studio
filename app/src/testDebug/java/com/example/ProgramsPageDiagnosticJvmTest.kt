package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.localization.LocalTrainPilotStrings
import com.example.localization.TrainPilotStrings
import com.example.model.AppLanguage
import com.example.ui.screens.ProgramsListScreen
import com.example.ui.theme.LiquidGlassPalettes
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.TrainPilotPalettes
import com.example.ui.theme.TrainPilotTheme
import com.example.ui.viewmodel.INLINE_EDITOR_HOST_PROGRAMS
import com.example.ui.viewmodel.TrainPilotUiState
import com.example.ui.viewmodel.TrainPilotViewModel
import com.example.ui.viewmodel.mapExerciseEntity
import com.example.ui.viewmodel.mapProgramRows
import org.json.JSONObject
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode
import java.io.File

/**
 * Evidence for the Programs page report (#578 follow-up): renders the page with one program opened and
 * records the measured bounds of the list panel, the opened card, the closing action bar and the delete tile.
 * DEMO fixtures only (bundled catalog), no user data. Review evidence, never a gate.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class ProgramsPageDiagnosticJvmTest(private val theme: String) {
    companion object {
        private val outDir = File("build/phone-screen-catalog-jvm").apply { mkdirs() }

        // "light" is the user's own theme (palette 25): the Programs page is reviewed there too.
        @JvmStatic @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun cases(): List<Array<Any>> = listOf(arrayOf("flat"), arrayOf("light"), arrayOf("liquid"))
    }

    @get:Rule val compose = createComposeRule()

    private fun state(): TrainPilotUiState {
        val model = TrainPilotViewModel()
        val exercises = com.repforge.app.data.db.TrainPilotDatabase.defaultExercises().map { model.mapExerciseEntity(it) }
        val (progRows, dayRows) = com.repforge.app.data.db.TrainPilotDatabase.defaultPrograms()
        val programs = model.mapProgramRows(progRows, dayRows, exercises.associateBy { it.id }, progRows.firstOrNull()?.id)
        val opened = programs.firstOrNull { !it.isCustom && !it.isActive } ?: programs.last()
        return TrainPilotUiState(
            language = AppLanguage.HU, exercises = exercises, programs = programs,
            inlineEditorProgramId = opened.id, inlineEditorHost = INLINE_EDITOR_HOST_PROGRAMS,
            expandedEditorExerciseId = opened.days.firstOrNull()?.exercises?.firstOrNull()?.id
        )
    }

    private fun box(tag: String, unmerged: Boolean = false): JSONObject? = runCatching {
        val b = compose.onNodeWithTag(tag, useUnmergedTree = unmerged).getUnclippedBoundsInRoot()
        val c = compose.onNodeWithTag(tag, useUnmergedTree = unmerged).getBoundsInRoot()
        JSONObject().put("unclipped", "%.0f,%.0f %.0fx%.0f".format(b.left.value, b.top.value, (b.right - b.left).value, (b.bottom - b.top).value))
            .put("clipped", "%.0f,%.0f %.0fx%.0f".format(c.left.value, c.top.value, (c.right - c.left).value, (c.bottom - c.top).value))
    }.getOrNull()

    @Test fun renderProgramsPageWithOneOpenProgram() {
        val liquid = theme == "liquid"
        val name = "programs-open-$theme"
        val palette = when (theme) {
            "liquid" -> LiquidGlassPalettes.all.first()
            "light" -> TrainPilotPalettes.allPalettes.first { !it.isDark && !it.isLiquidGlass }
            else -> TrainPilotPalettes.allPalettes.first()
        }
        val strings = TrainPilotStrings.forLanguage(AppLanguage.HU)
        val uiState = state()
        val result = JSONObject().put("name", name).put("theme", theme).put("paletteId", palette.id)
            .put("openProgramId", uiState.inlineEditorProgramId)
        try {
            compose.setContent {
                TrainPilotTheme(palette = palette) {
                    CompositionLocalProvider(LocalTrainPilotStrings provides strings) {
                        Box(Modifier.fillMaxSize().background(LocalTrainPilotPalette.current.background)) {
                            ProgramsListScreen(
                                state = uiState, onBack = {}, onOpenSettings = {}, onToggleCustomTab = {},
                                onActivateProgram = {}, onOpenProgramEditor = {}, onOpenExerciseLibrary = {},
                                inlineEditor = { program, pending ->
                                    com.example.ui.screens.ProgramEditorContent(
                                        state = uiState, program = program, pendingPrescriptions = pending,
                                        showNameField = false, onSelectDayIndex = {}, onToggleExpandExercise = {},
                                        onSaveExercisePrescription = { _, _, _, _, _ -> }, onOpenExerciseDetail = {},
                                        onOpenExerciseLibrary = {}, onMoveExercise = { _, _ -> }, onCopyProgram = {},
                                        onDeleteProgram = {}, onAddDay = {}, onDeleteDay = {}, onRemoveExercise = {},
                                        onRenameProgram = {}, onSaveProgram = { _, _ -> }
                                    )
                                }
                            )
                        }
                    }
                }
            }
            compose.waitForIdle()
            val openId = uiState.inlineEditorProgramId.orEmpty()
            val exId = uiState.expandedEditorExerciseId.orEmpty()
            val measured = JSONObject()
                .put("openCard", box("program_card_$openId"))
                .put("listHeader", box("programs_fixed_list_header"))
                .put("closingBar", box("programs_fixed_actions"))
                .put("newProgramButton", box("programs_create_custom_program_button"))
                .put("scroll", box("programs_list_scroll"))
                .put("deleteTile", box("studio_program_remove_exercise_$exId", unmerged = true))
            result.put("bounds", measured)
            val node = compose.onRoot().fetchSemanticsNode()
            val file = File(outDir, "$name.png")
            compose.waitForIdle()
            if (liquid) {
                // The Liquid theme draws through AGSL shaders the JVM cannot compile. That draw throws out of
                // band, so even a catch here leaves the task failed. The measured bounds above are the evidence;
                // the Liquid picture can only be checked on a device.
                result.put("error", "liquid theme is not drawable on the JVM (AGSL shader); bounds only")
            } else {
                val view = (node.root as ViewRootForTest).view
                val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                try {
                    view.draw(Canvas(bitmap))
                    file.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
                } finally { bitmap.recycle() }
            }
        } catch (error: Throwable) {
            result.put("error", "${error.javaClass.simpleName}: ${error.message?.take(400)}")
        } finally {
            File(outDir, "$name.json").writeText(result.toString(2))
        }
    }
}
