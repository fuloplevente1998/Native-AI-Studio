package com.example.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.example.ui.screens.ExerciseStartCapsule
import com.example.localization.LocalTrainPilotStrings

val LocalOpenExerciseVideo = androidx.compose.runtime.compositionLocalOf<(String, String?) -> Unit> { { _, _ -> } }
internal val LocalExerciseYouTubeAction =
    androidx.compose.runtime.compositionLocalOf<(String, String?) -> (() -> Unit)?> { { _, _ -> null } }

/** Use the library's exact play shape, with video semantics and no workout-start callback. */
@Composable
fun SmallExerciseVideoButton(
    exerciseName: String,
    modifier: Modifier = Modifier,
    exerciseId: String? = null,
    offlineOnly: Boolean = false,
) {
    val openVideo = LocalOpenExerciseVideo.current
    val label = LocalTrainPilotStrings.current.videoLabel
    val openYouTube = if (offlineOnly) null else LocalExerciseYouTubeAction.current(exerciseName, exerciseId)
    @Composable
    fun Trigger(buttonModifier: Modifier, action: () -> Unit) {
        ExerciseStartCapsule(swap = false, description = "$label: $exerciseName",
            tag = "exercise_video_btn_${exerciseName.hashCode()}", onClick = action, modifier = buttonModifier)
    }
    if (openYouTube == null) {
        Trigger(modifier) { openVideo(exerciseName, exerciseId) }
    } else {
        var expanded by remember(exerciseName, exerciseId) { mutableStateOf(false) }
        val offlineLabel = when (LocalTrainPilotStrings.current.language) {
            com.example.model.AppLanguage.HU -> "Offline klip"
            com.example.model.AppLanguage.DE -> "Offline-Clip"
            com.example.model.AppLanguage.RO -> "Clip offline"
            else -> "Offline clip"
        }
        Box(modifier) {
            Trigger(Modifier) { expanded = true }
            TrainPilotDropdownMenu(expanded, onDismissRequest = { expanded = false }) {
                TrainPilotMenuItem(text = { Text(offlineLabel) }, onClick = {
                    expanded = false
                    openVideo(exerciseName, exerciseId)
                }, modifier = Modifier.testTag("exercise_source_offline"))
                TrainPilotMenuItem(text = { Text("YouTube") }, onClick = {
                    expanded = false
                    openYouTube()
                }, modifier = Modifier.testTag("exercise_source_youtube"))
            }
        }
    }
}
