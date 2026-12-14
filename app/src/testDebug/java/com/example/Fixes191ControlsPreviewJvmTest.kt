package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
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
import com.example.ui.components.TrainPilotCheckbox
import com.example.ui.components.TrainPilotSheetHeader
import com.example.ui.components.TrainPilotSheetPill
import com.example.ui.components.TrainPilotSwitch
import com.example.ui.screens.ExerciseLibraryViewMode
import com.example.ui.screens.ExerciseViewModeToggle
import com.example.ui.screens.ProgramsListScreen
import com.example.ui.screens.StudioWorkoutModesDialog
import com.example.ui.theme.CustomThemeDraft
import com.example.ui.theme.CustomThemeStyle
import com.example.ui.theme.LocalGlassOverlay
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
 * FIXES 191 preview: selected-chip look A (deep fill), B (glass + glossy colour rim) and C (deep + glossy gradient rim) on
 * the real chip composable, plain and over a vivid scene. Real composables, Robolectric native graphics. A render the JVM cannot draw is recorded as <name>-error.txt, not failed. Not emulator pixels.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class Fixes191ControlsPreviewJvmTest {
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

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun Gallery(scene: Boolean) {
        val shell = if (scene) Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF00A67E), Color(0xFF1E6FB0), Color(0xFF8A00E6))))
            else Modifier.fillMaxSize()
        Box(shell) {
            Column(Modifier.padding(16.dp).then(if (scene) Modifier.background(Color.Black.copy(alpha = .42f), androidx.compose.foundation.shape.RoundedCornerShape(22.dp)).padding(12.dp) else Modifier),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TrainPilotFilterChip(true, {}, { Text("Otthon") }, selectionCheck = true)
                    TrainPilotFilterChip(true, {}, { Text("Szabadtér") })
                    TrainPilotFilterChip(false, {}, { Text("Edzőterem") }, selectionCheck = true)
                    TrainPilotFilterChip(true, {}, { Text("Kettlebell") }, selectionCheck = true)
                }
                ExerciseViewModeToggle(ExerciseLibraryViewMode.LIST, AppLanguage.HU) {}
                val p = LocalTrainPilotPalette.current
                androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    TrainPilotSwitch(true, {})
                    TrainPilotSwitch(false, {})
                    TrainPilotCheckbox(true, {})
                    TrainPilotCheckbox(false, {})
                    TrainPilotSheetPill("4 / 20")
                }
                TrainPilotSheetHeader("Felszerelésem", subtitle = "Otthon • 4 eszköz", icon = Icons.Default.FitnessCenter)
                Text("Kapcsoló be / ki, jelölőnégyzet be / ki, állapot-pirula, fejléc", color = p.textSecondary)
            }
        }
    }

    @Test fun plain33() = capture("controls-33", 33, overlay = true) { Gallery(false) }
    @Test fun plain34() = capture("controls-34", 34, overlay = true) { Gallery(false) }
    @Test fun plain35() = capture("controls-35", 35, overlay = true) { Gallery(false) }
    @Test fun plain36() = capture("controls-36", 36, overlay = true) { Gallery(false) }
    @Test fun plain37() = capture("controls-37", 37, overlay = true) { Gallery(false) }
    @Test fun plain38() = capture("controls-38", 38, overlay = true) { Gallery(false) }
    @Test fun plain39() = capture("controls-39", 39, overlay = true) { Gallery(false) }
    @Test fun plain40() = capture("controls-40", 40, overlay = true) { Gallery(false) }
    @Test fun scene33() = capture("controls-scene-33", 33, overlay = true) { Gallery(true) }
    @Test fun scene36() = capture("controls-scene-36", 36, overlay = true) { Gallery(true) }
    @Test fun scene38() = capture("controls-scene-38", 38, overlay = true) { Gallery(true) }
    @Test fun scene40() = capture("controls-scene-40", 40, overlay = true) { Gallery(true) }
}
