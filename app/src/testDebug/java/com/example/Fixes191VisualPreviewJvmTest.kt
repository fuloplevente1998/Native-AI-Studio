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
import com.example.ui.theme.MarkedSelectionStyle
import com.example.ui.theme.markedSelectionStyle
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
class Fixes191VisualPreviewJvmTest {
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

    private fun styled(style: MarkedSelectionStyle, name: String, paletteId: Int, scene: Boolean) {
        markedSelectionStyle = style
        try { capture(name, paletteId, overlay = true) { ChipGallery(scene) } } finally { markedSelectionStyle = MarkedSelectionStyle.Deep }
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun ChipGallery(scene: Boolean) {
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
                    TrainPilotFilterChip(false, {}, { Text("Húzódzkodó rúd") }, selectionCheck = true)
                    TrainPilotFilterChip(true, {}, { Text("Gumiszalag / Ellenállás-szalag") }, selectionCheck = true)
                }
                ExerciseViewModeToggle(ExerciseLibraryViewMode.LIST, AppLanguage.HU) {}
            }
        }
    }

    @Test fun plainB33() = styled(MarkedSelectionStyle.Glass, "chips-b-33", 33, false)
    @Test fun plainB34() = styled(MarkedSelectionStyle.Glass, "chips-b-34", 34, false)
    @Test fun plainB35() = styled(MarkedSelectionStyle.Glass, "chips-b-35", 35, false)
    @Test fun plainB36() = styled(MarkedSelectionStyle.Glass, "chips-b-36", 36, false)
    @Test fun plainB37() = styled(MarkedSelectionStyle.Glass, "chips-b-37", 37, false)
    @Test fun plainB38() = styled(MarkedSelectionStyle.Glass, "chips-b-38", 38, false)
    @Test fun plainB39() = styled(MarkedSelectionStyle.Glass, "chips-b-39", 39, false)
    @Test fun plainB40() = styled(MarkedSelectionStyle.Glass, "chips-b-40", 40, false)
    @Test fun plainC33() = styled(MarkedSelectionStyle.Glossy, "chips-c-33", 33, false)
    @Test fun plainC34() = styled(MarkedSelectionStyle.Glossy, "chips-c-34", 34, false)
    @Test fun plainC35() = styled(MarkedSelectionStyle.Glossy, "chips-c-35", 35, false)
    @Test fun plainC36() = styled(MarkedSelectionStyle.Glossy, "chips-c-36", 36, false)
    @Test fun plainC37() = styled(MarkedSelectionStyle.Glossy, "chips-c-37", 37, false)
    @Test fun plainC38() = styled(MarkedSelectionStyle.Glossy, "chips-c-38", 38, false)
    @Test fun plainC39() = styled(MarkedSelectionStyle.Glossy, "chips-c-39", 39, false)
    @Test fun plainC40() = styled(MarkedSelectionStyle.Glossy, "chips-c-40", 40, false)
    @Test fun sceneA33() = styled(MarkedSelectionStyle.Deep, "scene-a-33", 33, true)
    @Test fun sceneA36() = styled(MarkedSelectionStyle.Deep, "scene-a-36", 36, true)
    @Test fun sceneA38() = styled(MarkedSelectionStyle.Deep, "scene-a-38", 38, true)
    @Test fun sceneA40() = styled(MarkedSelectionStyle.Deep, "scene-a-40", 40, true)
    @Test fun sceneB33() = styled(MarkedSelectionStyle.Glass, "scene-b-33", 33, true)
    @Test fun sceneB36() = styled(MarkedSelectionStyle.Glass, "scene-b-36", 36, true)
    @Test fun sceneB38() = styled(MarkedSelectionStyle.Glass, "scene-b-38", 38, true)
    @Test fun sceneB40() = styled(MarkedSelectionStyle.Glass, "scene-b-40", 40, true)
    @Test fun sceneC33() = styled(MarkedSelectionStyle.Glossy, "scene-c-33", 33, true)
    @Test fun sceneC36() = styled(MarkedSelectionStyle.Glossy, "scene-c-36", 36, true)
    @Test fun sceneC38() = styled(MarkedSelectionStyle.Glossy, "scene-c-38", 38, true)
    @Test fun sceneC40() = styled(MarkedSelectionStyle.Glossy, "scene-c-40", 40, true)
}
