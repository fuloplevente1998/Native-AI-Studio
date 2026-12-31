package com.example.ui.components

import com.repforge.app.ui.theme.trainPilotPressIndication

import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.ripple
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material3.Icon
import com.example.ui.theme.GlassMaterialRole
import com.example.ui.theme.liquidDropMaterial
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import com.repforge.app.ui.theme.contentSafeShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Dp
import com.example.ui.theme.LocalTrainPilotPalette

import androidx.compose.foundation.layout.sizeIn
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.localization.LocalTrainPilotStrings

val LocalOpenExerciseVideo = androidx.compose.runtime.compositionLocalOf<(String, String?) -> Unit> { { _, _ -> } }
internal val LocalExerciseYouTubeAction =
    androidx.compose.runtime.compositionLocalOf<(String, String?) -> (() -> Unit)?> { { _, _ -> null } }

/**
 * Compact reusable "▶ Videó" button placed on exercise rows in lists, workouts, quick workouts, program editor, and logs.
 * The offline clip remains the default. The separate YouTube action fits only
 * when there is enough room left for the rest of the exercise row.
 */
@Composable
fun SmallExerciseVideoButton(
    exerciseName: String,
    modifier: Modifier = Modifier,
    compactIconOnly: Boolean = false,
    exerciseId: String? = null,
    reservedWidth: Dp = 96.dp,
    chooseSource: Boolean = false,
) {
    val openVideo = LocalOpenExerciseVideo.current
    val label = LocalTrainPilotStrings.current.videoLabel
    val openYouTube = if (compactIconOnly && !chooseSource) null else LocalExerciseYouTubeAction.current(exerciseName, exerciseId)
    @Composable
    fun Trigger(buttonModifier: Modifier, action: () -> Unit) {
        if (compactIconOnly && chooseSource) {
            androidx.compose.material3.IconButton(onClick = action, modifier = buttonModifier.size(48.dp)
                .semantics { contentDescription = "$label: $exerciseName" }
                .testTag("exercise_video_btn_${exerciseName.hashCode()}")) {
                val palette = LocalTrainPilotPalette.current
                Box(Modifier.size(34.dp).liquidDropMaterial(palette, CircleShape, GlassMaterialRole.Button,
                    accent = Color(0xFFE53935), live = false), contentAlignment = Alignment.Center) {
                    ExerciseLibraryVideoIcon()
                }
            }
        } else ExerciseVideoPill(exerciseName, label, compactIconOnly, modifier = buttonModifier, onClick = action)
    }
    if (openYouTube == null) {
        Trigger(modifier) {
            openVideo(exerciseName, exerciseId)
        }
    } else if (chooseSource) {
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
    } else {
        val pairMinWidth = (152.dp + reservedWidth) * LocalDensity.current.fontScale.coerceAtLeast(1f)
        BoxWithConstraints(modifier) {
            val showYouTubeInline = maxWidth >= pairMinWidth
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                ExerciseVideoPill(exerciseName, label) { openVideo(exerciseName, exerciseId) }
                if (showYouTubeInline) {
                    ExerciseVideoPill(exerciseName, "YouTube", youtube = true, onClick = openYouTube)
                }
            }
        }
    }
}

@Composable
private fun ExerciseVideoPill(
    exerciseName: String,
    label: String,
    compactIconOnly: Boolean = false,
    youtube: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalTrainPilotPalette.current
    val interaction = remember { MutableInteractionSource() }
    val pressed = if (palette.isLiquidGlass) false else interaction.collectIsPressedAsState().value

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(SoftShape(12.dp).contentSafeShape())
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .semantics { contentDescription = "$label: $exerciseName" }
            .testTag("exercise_${if (youtube) "youtube" else "video"}_btn_${exerciseName.hashCode()}")
    ) {
        Surface(
            shape = SoftShape(12.dp),
            color = if (youtube) Color.Transparent else Color(0xFFE53935).copy(alpha = if (pressed) 0.85f else 1f),
            modifier = Modifier.clip(SoftShape(12.dp).contentSafeShape()).then(if (palette.isLiquidGlass) Modifier.trainPilotPressIndication(SoftShape(12.dp), interaction) else Modifier.indication(interaction, ripple())).border(1.dp, Color(0xFFE53935).copy(alpha = if (youtube) 0.45f else 0f), SoftShape(12.dp))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = if (compactIconOnly) 8.dp else 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(if (youtube) Color(0xFFE53935) else Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(7.dp)) {
                        val path = Path().apply {
                            moveTo(size.width * 0.22f, size.height * 0.15f)
                            lineTo(size.width * 0.88f, size.height * 0.50f)
                            lineTo(size.width * 0.22f, size.height * 0.85f)
                            close()
                        }
                        drawPath(path = path, color = if (youtube) Color.White else Color(0xFFE53935))
                    }
                }
                if (!compactIconOnly) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = if (youtube) 9.sp else 11.sp
                        ),
                        color = if (youtube) palette.textPrimary.copy(alpha = .75f) else Color.White
                    )
                }
            }
        }
    }
}

@Composable
internal fun ExerciseLibraryVideoIcon() {
    Icon(Icons.Default.OndemandVideo, contentDescription = null, tint = Color(0xFFE53935))
}
