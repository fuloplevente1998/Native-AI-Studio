package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.TextLayoutResult
import com.example.localization.LocalTrainPilotStrings
import com.example.localization.TrainPilotStrings
import com.example.model.AppLanguage
import com.example.model.ExerciseItem
import com.example.model.ExerciseSetItem
import com.example.ui.screens.ActiveStrengthWorkoutScreen
import com.example.ui.screens.ExerciseDetailScreen
import com.example.ui.screens.ExerciseLibraryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.LiquidGlassPalettes
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.TrainPilotPalettes
import com.example.ui.theme.TrainPilotTheme
import com.example.ui.viewmodel.TrainPilotUiState
import com.example.ui.viewmodel.TrainPilotViewModel
import com.example.ui.viewmodel.mapExerciseEntity
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode
import java.io.File

/**
 * Screen catalog (trainpilot-phone-visual-preview.yml): key phone screens x 4 languages x font scales x flat/liquid theme,
 * rendered with the real composables (Robolectric native graphics, DEMO fixtures, no user data, no measurements).
 * Each PNG gets a flags JSON from the semantics tree: a short word broken over lines, text cut off, touch targets below
 * 48 dp. Flags are evidence for review, never a gate; a liquid render that the JVM cannot draw is recorded, not failed.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class PhoneScreenCatalogJvmTest(
    private val screen: String, private val language: AppLanguage, private val fontScale: Float, private val liquid: Boolean
) {
    companion object {
        private val outDir = File("build/phone-screen-catalog-jvm").apply { mkdirs() }

        @JvmStatic @ParameterizedRobolectricTestRunner.Parameters(name = "{0}-{1}-{2}-{3}")
        fun cases(): List<Array<Any>> = buildList {
            val screens = listOf("home", "library", "library-swap", "exercise-detail", "active-workout")
            for (screen in screens) for (language in AppLanguage.values()) {
                for (scale in listOf(1.0f, 1.3f, 1.6f)) add(arrayOf(screen, language, scale, false))
                add(arrayOf(screen, language, 1.0f, true))
            }
        }
    }

    @get:Rule val compose = createComposeRule()

    private fun exercises(): List<ExerciseItem> {
        val model = TrainPilotViewModel()
        return com.repforge.app.data.db.TrainPilotDatabase.defaultExercises().take(14).map { model.mapExerciseEntity(it) }
    }

    private fun state(): TrainPilotUiState {
        val items = exercises()
        return TrainPilotUiState(language = language, exercises = items, selectedExerciseId = items.first().id)
    }

    private fun workout(): TrainPilotUiState {
        val base = state()
        return base.copy(activeWorkoutExercises = base.exercises.take(3), activeWorkoutId = "catalog-demo",
            activeWorkoutGeneration = 1L, isWorkoutSessionActive = true, phoneControlsWorkout = true,
            workoutStartedEpochMs = System.currentTimeMillis() - 14 * 60_000L,
            activeSets = listOf(ExerciseSetItem(1, 12.5f, 12, 2, true, id = "demo-1"),
                ExerciseSetItem(2, 12.5f, 12, 2, false, id = "demo-2"),
                ExerciseSetItem(3, 12.5f, 12, 2, false, id = "demo-3")))
    }

    @Composable
    private fun Screen(name: String, strings: com.example.localization.LocalizedStrings) {
        when (name) {
            "home" -> HomeScreen(state(), strings, {}, {}, {}, {}, {}, {}, {})
            "library" -> ExerciseLibraryScreen(state(), {}, {}, {}, {}, {})
            "library-swap" -> ExerciseLibraryScreen(
                workout().copy(exerciseSwapMode = true, activeExerciseIndex = 0), {}, {}, {}, {}, {})
            "exercise-detail" -> ExerciseDetailScreen(state(), onBack = {}, onOpenSettings = {},
                onAddExerciseToWorkout = {}, onStartDemoWithExercise = {})
            else -> ActiveStrengthWorkoutScreen(workout(), strings, onBack = {}, onOpenSettings = {}, onSelectMeasurementMode = {},
                onToggleSetCompleted = {}, onAdjustSetValues = { _, _, _, _ -> }, onUndoLastSet = {}, onAdjustRestTimer = {},
                onToggleRestRunning = {}, onSkipRest = {}, onOpenExerciseDetail = {}, onTakeBackWorkout = {})
        }
    }

    private fun flags(): JSONArray {
        val out = JSONArray()
        val density = compose.density.density
        val texts = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text)).fetchSemanticsNodes()
        for (node in texts) {
            val layouts = mutableListOf<TextLayoutResult>()
            node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(layouts)
            val label = node.config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text }.orEmpty()
            val layout = layouts.firstOrNull() ?: continue
            if (layout.lineCount > 1 && label.length <= 16 && label.none { it.isWhitespace() || it == '-' })
                out.put(JSONObject().put("kind", "word-broken").put("text", label).put("lines", layout.lineCount))
            else if (layout.hasVisualOverflow && label.isNotBlank())
                out.put(JSONObject().put("kind", "cut-off").put("text", label.take(60)))
        }
        val clickable = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)).fetchSemanticsNodes()
        for (node in clickable) {
            val b = node.touchBoundsInRoot
            val w = b.width / density; val h = b.height / density
            if (w > 0 && h > 0 && (w < 47.5f || h < 47.5f)) {
                val label = node.config.getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull()
                    ?: node.config.getOrNull(SemanticsProperties.Text)?.firstOrNull()?.text.orEmpty()
                out.put(JSONObject().put("kind", "small-target").put("label", label.take(40))
                    .put("dp", "%.0fx%.0f".format(w, h)))
            }
        }
        return out
    }

    @Test fun render() {
        val name = "$screen-${language.name.lowercase()}-x${(fontScale * 10).toInt()}-${if (liquid) "liquid" else "flat"}"
        val palette = if (liquid) LiquidGlassPalettes.all.first() else TrainPilotPalettes.allPalettes.first()
        val strings = TrainPilotStrings.forLanguage(language)
        val result = JSONObject().put("name", name).put("screen", screen).put("language", language.name)
            .put("fontScale", fontScale.toDouble()).put("theme", if (liquid) "liquid" else "flat")
        try {
            compose.setContent {
                TrainPilotTheme(palette = palette, fontScaleMultiplier = fontScale) {
                    CompositionLocalProvider(LocalTrainPilotStrings provides strings) {
                        Box(Modifier.fillMaxSize().background(LocalTrainPilotPalette.current.background)) { Screen(screen, strings) }
                    }
                }
            }
            compose.waitForIdle()
            val node = compose.onRoot().fetchSemanticsNode()
            val file = File(outDir, "$name.png")
            compose.runOnIdle {
                val view = (node.root as ViewRootForTest).view
                assertTrue("$name not laid out", view.width > 0 && view.height > 0)
                val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                try {
                    view.draw(Canvas(bitmap))
                    file.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
                } finally { bitmap.recycle() }
            }
            result.put("flags", flags())
            assertTrue("$name.png missing", file.length() > 0)
        } catch (error: Throwable) {
            if (!liquid) throw error
            result.put("error", "${error.javaClass.simpleName}: ${error.message?.take(200)}")
        } finally {
            File(outDir, "$name.json").writeText(result.toString(2))
        }
    }
}
