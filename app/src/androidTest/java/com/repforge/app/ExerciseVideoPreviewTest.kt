package com.repforge.app

import android.graphics.Bitmap
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.localization.LocalTrainPilotStrings
import com.example.localization.TrainPilotStrings
import com.example.model.AppLanguage
import com.example.model.ExerciseItem
import com.example.ui.components.ExerciseVideoModal
import com.example.ui.components.LocalExerciseYouTubeAction
import com.example.ui.components.LocalOpenExerciseVideo
import com.example.ui.components.SmallExerciseVideoButton
import com.example.ui.theme.TrainPilotPalettes
import com.example.ui.theme.TrainPilotTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ExerciseVideoPreviewTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun exerciseButtonPlaysBundledVideoAndTogglesFullScreenInBothThemes() {
        val exercise = ExerciseItem(id = "db-curl", nameHu = "Bicepszezés",
            videoUrl = "https://www.youtube.com/watch?v=v_c67Omje48")
        val graphite = TrainPilotPalettes.allPalettes.single { it.id == 9 }
        val glass = TrainPilotPalettes.selectablePalettes.single { it.id == 40 && it.isLiquidGlass }
        var palette by mutableStateOf(graphite)
        compose.setContent {
            TrainPilotTheme(palette) {
                var selection by remember { mutableStateOf<Pair<String, String?>?>(null) }
                CompositionLocalProvider(
                    LocalTrainPilotStrings provides TrainPilotStrings.forLanguage(AppLanguage.HU),
                    LocalOpenExerciseVideo provides { title, id -> selection = title to id },
                ) {
                    Box(Modifier.fillMaxSize().background(palette.background), contentAlignment = Alignment.Center) {
                        SmallExerciseVideoButton(exercise.nameHu, exerciseId = exercise.id)
                    }
                    selection?.let { (title, id) ->
                        ExerciseVideoModal(title, id, listOf(exercise)) { selection = null }
                    }
                }
            }
        }

        for ((theme, selectedPalette) in listOf("normal" to graphite, "liquid" to glass)) {
            compose.runOnIdle { palette = selectedPalette }
            compose.onNodeWithTag("exercise_video_btn_${exercise.nameHu.hashCode()}").performClick()
            compose.onNodeWithTag("exercise_video_rounded").assertIsDisplayed()
            // With animations disabled the dialog waits for an explicit Play action.
            val playPause = compose.onNodeWithTag("exercise_video_play_pause")
            compose.waitUntil(15_000) {
                runCatching { playPause.assertIsEnabled() }.isSuccess
            }
            if (playPause.fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentDescription)
                    ?.contains("Lejátszás") == true) playPause.performClick()
            compose.waitUntil(15_000) {
                compose.onAllNodesWithTag("exercise_video_rendered").fetchSemanticsNodes().isNotEmpty()
            }
            compose.waitUntil(5_000) {
                val range = compose.onNodeWithTag("exercise_video_seek").fetchSemanticsNode()
                    .config[SemanticsProperties.ProgressBarRangeInfo]
                range.current > 0f
            }
            val normal = compose.onNodeWithTag("exercise_video_speed_NORMAL")
            val slower = compose.onNodeWithTag("exercise_video_speed_THREE_QUARTERS")
            val half = compose.onNodeWithTag("exercise_video_speed_HALF")
            normal.assertIsSelected()
            playPause.performClick()
            slower.performClick().assertIsSelected()
            playPause.assertContentDescriptionEquals("Lejátszás").performClick()
            capture("exercise-video-$theme")
            compose.onNodeWithTag("exercise_video_expand").performClick()
            compose.onNodeWithTag("exercise_video_fullscreen").assertIsDisplayed()
            compose.onNodeWithTag("exercise_video_rendered").assertIsDisplayed()
            slower.assertIsSelected()
            half.performClick().assertIsSelected()
            playPause.assertContentDescriptionEquals("Szünet")
            capture("exercise-video-$theme-fullscreen")
            normal.performClick().assertIsSelected()
            compose.onNodeWithTag("exercise_video_expand").performClick()
            compose.onNodeWithTag("exercise_video_rounded").assertIsDisplayed()
            compose.onNodeWithTag("exercise_video_close").performClick()
            compose.onNodeWithTag("exercise_video_dialog").assertDoesNotExist()
        }
    }

    @Test fun playerOffersOnlyTheBundledVideoAndOneExternalYouTubeButton() {
        val exercise = ExerciseItem(id = "arnold-press", nameHu = "Arnold-nyomás")
        val palette = TrainPilotPalettes.allPalettes.single { it.id == 9 }
        compose.setContent {
            TrainPilotTheme(palette) {
                var open by remember { mutableStateOf(true) }
                CompositionLocalProvider(LocalTrainPilotStrings provides TrainPilotStrings.forLanguage(AppLanguage.HU)) {
                    if (open) ExerciseVideoModal(exercise.nameHu, exercise.id, listOf(exercise)) { open = false }
                }
            }
        }
        compose.onNodeWithTag("exercise_video_rounded").assertIsDisplayed()
        compose.onNodeWithTag("exercise_video_open_youtube").assertIsDisplayed().assertIsEnabled()
        compose.onNodeWithTag("exercise_video_source_youtube").assertDoesNotExist()
        compose.onNodeWithTag("exercise_video_youtube_embedded").assertDoesNotExist()
        compose.onNodeWithTag("exercise_video_close").performClick()
        compose.onNodeWithTag("exercise_video_dialog").assertDoesNotExist()
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val bitmap = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
        try {
            val output = File(instrumentation.targetContext.filesDir, "visual-preview").apply { mkdirs() }
            File(output, "$name.png").outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        } finally {
            bitmap.recycle()
        }
    }
}
