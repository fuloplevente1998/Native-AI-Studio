package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.ui.components.TrainPilotAlertDialog
import com.example.ui.components.TrainPilotTextField
import com.example.ui.theme.GlassMaterialRole
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.liquidDropMaterial
import com.repforge.app.ui.theme.TrainPilotNegativeButton
import com.repforge.app.ui.theme.TrainPilotOutlinedButton
import com.repforge.app.ui.theme.TrainPilotSaveButton
import com.repforge.app.ui.theme.TrainPilotTextButton
import com.repforge.app.ui.theme.trainPilotBorder
import com.repforge.app.ui.workout.ActiveSetUiModel

@Composable
internal fun TimedWorkoutSetsPanel(
    language: AppLanguage, sets: List<ActiveSetUiModel>, currentId: String?, currentSeconds: Int,
    editable: Boolean, onAdd: () -> Unit, onEdit: (String) -> Unit, onDelete: (String) -> Unit
) {
    val palette = LocalTrainPilotPalette.current
    val shape = SoftShape(18.dp)
    val editLabel = tr(language, "Idő módosítása", "Edit duration", "Zeit ändern", "Modifică durata")
    val deleteLabel = tr(language, "Sorozat törlése", "Delete set", "Satz löschen", "Șterge seria")

    Surface(shape = shape, color = if (palette.isLiquidGlass) Color.Transparent else palette.surfaceCard,
        modifier = Modifier.fillMaxWidth().liquidDropMaterial(palette, shape, GlassMaterialRole.Panel, live = false)
            .trainPilotBorder(1.25.dp, palette.sectionBorder, shape).testTag("timed_sets")) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(tr(language, "Sorozatok", "Sets", "Sätze", "Serii"),
                style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            sets.forEach { row ->
                val current = row.setId == currentId
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("timed_set_${row.setNumber}"),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(tr(language, "${row.setNumber}. sorozat", "Set #${row.setNumber}", "${row.setNumber}. Satz", "Seria #${row.setNumber}"),
                        modifier = Modifier.weight(1f), color = if (current) palette.primary else palette.textPrimary)
                    val seconds = if (current) currentSeconds else row.reps.toIntOrNull()?.takeIf { row.isCompleted }
                    if (seconds == null) Text("—", color = palette.textSecondary)
                    else StudioTimerReadout(seconds, style = MaterialTheme.typography.bodyMedium,
                        color = if (row.isCompleted) palette.success else palette.primary,
                        modifier = Modifier.widthIn(max = 86.dp))
                    if (row.isCompleted) IconButton(onClick = { onEdit(row.setId) }, enabled = editable,
                        modifier = Modifier.testTag("timed_set_edit_${row.setNumber}")) {
                        Icon(Icons.Default.Edit, editLabel)
                    }
                    if (sets.size > 1) IconButton(onClick = { onDelete(row.setId) }, enabled = editable,
                        modifier = Modifier.testTag("timed_set_delete_${row.setNumber}")) {
                        Icon(Icons.Default.DeleteOutline, deleteLabel, tint = palette.danger)
                    }
                }
            }
            if (sets.isNotEmpty()) TrainPilotOutlinedButton(onClick = onAdd, enabled = editable && sets.size < 10,
                modifier = Modifier.fillMaxWidth().testTag("timed_set_add")) {
                Text(tr(language, "+ Új sorozat", "+ Add set", "+ Neuer Satz", "+ Serie nouă"))
            }
        }
    }
}

@Composable
internal fun TimedSetDurationEditor(language: AppLanguage, row: ActiveSetUiModel, enabled: Boolean,
    onDismiss: () -> Unit, onSave: (Int) -> Unit) {
    var duration by remember(row.setId) { mutableStateOf(row.reps) }
    val seconds = duration.toIntOrNull()?.takeIf { it in 1..86_400 }
    TrainPilotAlertDialog(onDismissRequest = onDismiss, workoutEditor = true,
        title = { Text(tr(language, "Idő módosítása", "Edit duration", "Zeit ändern", "Modifică durata")) },
        text = {
            TrainPilotTextField(value = duration, onValueChange = { duration = it.filter(Char::isDigit).take(5) },
                label = { Text(tr(language, "Idő (mp)", "Duration (s)", "Zeit (Sek.)", "Durată (sec)")) },
                singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth().testTag("timed_set_duration"))
        },
        confirmButton = {
            TrainPilotSaveButton(onClick = { seconds?.let(onSave) },
                enabled = enabled && seconds != null, modifier = Modifier.testTag("timed_set_save")) {
                Text(tr(language, "Mentés", "Save", "Speichern", "Salvează"))
            }
        },
        dismissButton = { TrainPilotTextButton(onClick = onDismiss) { Text(tr(language, "Mégse", "Cancel", "Abbrechen", "Anulează")) } })
}

@Composable
internal fun ConfirmTimedSetDeletion(language: AppLanguage, number: Int, enabled: Boolean,
    onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val title = tr(language, "Sorozat törlése", "Delete set", "Satz löschen", "Șterge seria")
    TrainPilotAlertDialog(onDismissRequest = onDismiss, workoutEditor = true, title = { Text(title) },
        text = { Text(tr(language, "Törlöd a(z) $number. sorozatot?", "Delete set #$number?",
            "$number. Satz löschen?", "Ștergi seria #$number?")) },
        confirmButton = {
            TrainPilotNegativeButton(onClick = onConfirm, enabled = enabled, modifier = Modifier.testTag("timed_set_confirm_delete")) {
                Text(title)
            }
        },
        dismissButton = { TrainPilotTextButton(onClick = onDismiss) { Text(tr(language, "Mégse", "Cancel", "Abbrechen", "Anulează")) } })
}
