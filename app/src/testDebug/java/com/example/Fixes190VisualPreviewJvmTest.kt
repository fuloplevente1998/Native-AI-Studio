package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.model.AppLanguage
import com.example.model.MyEquipment
import com.example.ui.components.WorkoutFinishSheet
import com.example.ui.screens.MyEquipmentSheet
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.TrainPilotPalettes
import com.example.ui.theme.TrainPilotTheme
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
 * FIXES 190 preview (trainpilot-phone-visual-preview.yml): the equipment sheet and the finish sheet on every Liquid
 * palette and one flat palette, drawn with the real composables through Robolectric native graphics.
 * Separate windows (sheets) use the static Liquid paint, which the JVM can draw; the page-level lens/scene
 * (Kyant shader) cannot be drawn here, so the page behind is the flat palette background. Not emulator pixels.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class Fixes190VisualPreviewJvmTest {
    @get:Rule val compose = createComposeRule()
    private val outDir = File("build/phone-visual-preview-jvm").apply { mkdirs() }

    private fun capture(name: String, paletteId: Int, content: @Composable () -> Unit) {
        val palette = TrainPilotPalettes.getById(paletteId)
        compose.setContent {
            TrainPilotTheme(palette = palette) {
                Box(Modifier.fillMaxSize().background(LocalTrainPilotPalette.current.background)) { content() }
            }
        }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1_500)
        compose.waitForIdle()
        val nodes = compose.onAllNodes(isRoot()).fetchSemanticsNodes()
        val views = nodes.mapNotNull { (it.root as? ViewRootForTest)?.view }.distinct().filter { it.width > 0 && it.height > 0 }
        assertTrue("$name: no laid-out window", views.isNotEmpty())
        compose.runOnIdle {
            val base = views.maxByOrNull { it.width * it.height }!!
            val merged = Bitmap.createBitmap(base.width, base.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(merged)
            views.forEachIndexed { index, view ->
                val single = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                view.draw(Canvas(single))
                File(outDir, "$name-window$index.png").outputStream().use { single.compress(Bitmap.CompressFormat.PNG, 100, it) }
                // A sheet window is bottom-aligned when it is shorter than the screen.
                canvas.drawBitmap(single, 0f, (base.height - view.height).toFloat(), null)
                single.recycle()
            }
            File(outDir, "$name.png").outputStream().use { check(merged.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            merged.recycle()
        }
        assertTrue("$name.png missing", File(outDir, "$name.png").length() > 0)
    }

    private val gear get() = MyEquipment.presetHome.joinToString(", ")

    private fun equipment(id: Int) = capture("equipment-${TrainPilotPalettes.getById(id).key}", id) {
        MyEquipmentSheet(AppLanguage.HU, "Otthon", gear, true, {}, { _, _ -> })
    }

    @Test fun equipmentGlass33() = equipment(33)
    @Test fun equipmentGlass34() = equipment(34)
    @Test fun equipmentGlass35() = equipment(35)
    @Test fun equipmentGlass36() = equipment(36)
    @Test fun equipmentGlass37() = equipment(37)
    @Test fun equipmentGlass38() = equipment(38)
    @Test fun equipmentGlass39() = equipment(39)
    @Test fun equipmentGlass40() = equipment(40)

    /** A flat theme: unchanged by FIXES 190, kept as the reference picture. */
    @Test fun equipmentFlat1() = equipment(1)

    @Test fun finishSheetGlass35() = capture("finish-sheet-${TrainPilotPalettes.getById(35).key}", 35) {
        WorkoutFinishSheet(AppLanguage.HU, true, 7, 12, "23:41", "preview", {}, {}, {})
    }

    @Test fun finishSheetFlat1() = capture("finish-sheet-flat-${TrainPilotPalettes.getById(1).key}", 1) {
        WorkoutFinishSheet(AppLanguage.HU, true, 7, 12, "23:41", "preview", {}, {}, {})
    }
}
