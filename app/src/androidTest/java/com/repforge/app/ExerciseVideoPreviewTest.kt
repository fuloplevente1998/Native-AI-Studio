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
            capture("exercise-video-$theme")
            compose.onNodeWithTag("exercise_video_expand").performClick()
            compose.onNodeWithTag("exercise_video_fullscreen").assertIsDisplayed()
            compose.onNodeWithTag("exercise_video_rendered").assertIsDisplayed()
            capture("exercise-video-$theme-fullscreen")
            compose.onNodeWithTag("exercise_video_expand").performClick()
            compose.onNodeWithTag("exercise_video_rounded").assertIsDisplayed()
            compose.onNodeWithTag("exercise_video_close").performClick()
            compose.onNodeWithTag("exercise_video_dialog").assertDoesNotExist()
        }
    }

    @Test fun youtubeOpensInTheSameDialogAndRemainsReachableFromANarrowRow() {
        val exercise = ExerciseItem(id = "arnold-press", nameHu = "Arnold-nyomás")
        val palette = TrainPilotPalettes.allPalettes.single { it.id == 9 }
        var narrow by mutableStateOf(false)
        compose.setContent {
            TrainPilotTheme(palette) {
                var youtubeFirst by remember { mutableStateOf<Boolean?>(null) }
                CompositionLocalProvider(
                    LocalTrainPilotStrings provides TrainPilotStrings.forLanguage(AppLanguage.HU),
                    LocalOpenExerciseVideo provides { _, _ -> youtubeFirst = false },
                    LocalExerciseYouTubeAction provides { _, id ->
                        if (id == exercise.id) ({ youtubeFirst = true }) else null
                    },
                ) {
                    Box(Modifier.width(if (narrow) 160.dp else 320.dp)) {
                        SmallExerciseVideoButton(exercise.nameHu, exerciseId = exercise.id)
                    }
                    youtubeFirst?.let {
                        ExerciseVideoModal(exercise.nameHu, exercise.id, listOf(exercise), youtube = it) {
                            youtubeFirst = null
                        }
                    }
                }
            }
        }
        val youtubeButton = compose.onNodeWithTag("exercise_youtube_btn_${exercise.nameHu.hashCode()}")
        val offline = compose.onNodeWithTag("exercise_video_rounded")
        val embed = compose.onNodeWithTag("exercise_video_youtube_embedded")
        val close = compose.onNodeWithTag("exercise_video_close")
        youtubeButton.performClick()
        embed.assertIsDisplayed()
        offline.assertDoesNotExist()
        val settings = InstrumentationRegistry.getInstrumentation().targetContext.contentResolver
        if (Settings.Global.getInt(settings, Settings.Global.AIRPLANE_MODE_ON, 0) == 1) {
            compose.waitUntil(22_000) {
                compose.onAllNodesWithTag("exercise_video_youtube_error").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithTag("exercise_video_youtube_retry").assertIsEnabled()
            compose.onNodeWithTag("exercise_video_youtube_external").assertIsEnabled()
            compose.onNodeWithTag("exercise_video_youtube_browser").performScrollTo().performClick()
            compose.onNodeWithTag("exercise_video_youtube_browser_page").assertIsDisplayed()
            embed.assertDoesNotExist()
            compose.waitUntil(22_000) {
                compose.onAllNodesWithTag("exercise_video_youtube_error").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithTag("exercise_video_youtube_browser").assertDoesNotExist()
            compose.onNodeWithTag("exercise_video_source_youtube").assertIsNotEnabled()
        }
        compose.onNodeWithTag("exercise_video_source_offline").performClick()
        offline.assertIsDisplayed()
        embed.assertDoesNotExist()
        close.performClick()

        compose.runOnIdle { narrow = true }
        youtubeButton.assertDoesNotExist()
        compose.onNodeWithTag("exercise_video_btn_${exercise.nameHu.hashCode()}").performClick()
        offline.assertIsDisplayed()
        compose.onNodeWithTag("exercise_video_source_youtube").performClick()
        embed.assertIsDisplayed()
        close.performClick()
        embed.assertDoesNotExist()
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
