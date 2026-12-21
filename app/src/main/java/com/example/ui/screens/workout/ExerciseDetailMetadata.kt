package com.example.ui.screens

import com.repforge.app.ui.theme.TrainPilotInsets
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import com.repforge.app.ui.theme.contentSafeShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.ExerciseItem
import com.example.ui.components.ExerciseMediaAssets
import com.example.ui.theme.LocalTrainPilotPalette
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun ExerciseDetailMetadata(exercise: ExerciseItem, language: AppLanguage) {
    val assets = LocalContext.current.assets
    val still = ExerciseMediaAssets.forExercise(exercise.id, exercise.isCustom)?.still
    val photo = if (still == null) null else key(still, assets) {
        val image by produceState<ImageBitmap?>(null) {
            value = withContext(Dispatchers.IO) {
                try {
                    assets.open(still).use { stream ->
                        val options = BitmapFactory.Options().apply { inSampleSize = 2 }
                        BitmapFactory.decodeStream(stream, null, options)?.asImageBitmap()
                    }
                } catch (_: IOException) {
                    null
                }
            }
        }
        image
    }

    val metadata = listOf(
        trW(language, "Eszköz", "Equipment", "Gerät", "Echipament") to exercise.localizedEquipment(language),
        trW(language, "Fő izmok", "Primary muscles", "Hauptmuskeln", "Mușchi principali") to exercise.localizedPrimaryMuscles(language),
        trW(language, "Másodlagos izmok", "Secondary muscles", "Sekundärmuskeln", "Mușchi secundari") to exercise.localizedSecondaryMuscles(language)
    )
    if (photo == null) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            metadata.forEach { (label, value) -> ExerciseMetaRow(label, value) }
        }
        return
    }

    val caption = trW(language, "Mozdulatminta", "Movement reference", "Bewegungsbeispiel", "Exemplu de mișcare")
    val palette = LocalTrainPilotPalette.current
    val openVideo = com.example.ui.components.LocalOpenExerciseVideo.current
    val photoInteraction = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    BoxWithConstraints(Modifier.padding(TrainPilotInsets.panel)) {
        val stacked = maxWidth < 270.dp || LocalDensity.current.fontScale >= 1.4f
        val photoSize = if (maxWidth < 340.dp) 84.dp else 96.dp
        val picture: @Composable () -> Unit = {
            Image(
                bitmap = photo,
                contentDescription = exercise.localizedName(language),
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(photoSize).clip(SoftShape(10.dp).contentSafeShape())
                    .clickable(interactionSource = photoInteraction, indication = null, role = Role.Button) { openVideo(exercise.localizedName(language), exercise.id) }
                    .testTag("exercise_detail_movement_photo")
            )
        }
        val information: @Composable () -> Unit = {
            val field: @Composable (Pair<String, String>, Modifier) -> Unit = { (label, value), m ->
                Column(m) {
                    Text(label, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    Text(
                        value,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(caption, style = MaterialTheme.typography.labelLarge, color = palette.primary)
                field(metadata[0], Modifier)
                val labelStyle = MaterialTheme.typography.bodySmall
                val measurer = androidx.compose.ui.text.rememberTextMeasurer()
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val widths = metadata.drop(1).map { (label, _) ->
                        measurer.measure(label, style = labelStyle, softWrap = false).size.width
                    }
                    val available = constraints.maxWidth - with(LocalDensity.current) { 16.dp.roundToPx() }
                    if (widths.max() * 2 <= available) {
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            field(metadata[1], Modifier.weight(1f))
                            field(metadata[2], Modifier.weight(1f))
                        }
                    } else Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        field(metadata[1], Modifier)
                        field(metadata[2], Modifier)
                    }
                }
            }
        }
        if (stacked) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                picture()
                information()
            }
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                picture()
                Column(Modifier.weight(1f)) { information() }
            }
        }
    }
}
