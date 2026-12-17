package com.example.ui.components

import com.repforge.app.localization.I18nOverlay
import com.example.ui.components.TrainPilotAlertDialog as AlertDialog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import com.repforge.app.ui.theme.TrainPilotTextButton as TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalTrainPilotPalette
import com.repforge.app.ui.theme.TrainPilotActionAppearance
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.repforge.app.ui.journal.JournalViewModel

@Composable
internal fun StudioLoggedWorkoutDeleteActions(workoutId: String, onDeleted: (String) -> Unit,
    model: JournalViewModel = viewModel(key = "studio-workout-health"), compactMenu: Boolean = false) {
    val state by model.uiState.collectAsStateWithLifecycle()
    val enabled = !state.deleting && state.detail?.workout?.id == workoutId && state.selectedWorkoutId == workoutId
    if (compactMenu) JournalDeleteMenu(model::requestDeleteWorkout, enabled, "journal_delete_workout")
    else TrainPilotDeleteButton(onClick = model::requestDeleteWorkout, enabled = enabled,
        modifier = Modifier.fillMaxWidth().testTag("journal_delete_workout"))
    StudioWorkoutDeleteConfirmation(workoutId, onDeleted, model)
}

/** One confirmation and the same durable native operation for both list and details. */
@Composable
internal fun StudioWorkoutDeleteConfirmation(workoutId: String?, onDeleted: (String) -> Unit,
    model: JournalViewModel) {
    val state by model.uiState.collectAsStateWithLifecycle()
    val lang = com.example.localization.LocalTrainPilotStrings.current.language
    fun word(hu: String, en: String, de: String, ro: String) = when (lang) {
        com.example.model.AppLanguage.HU -> hu
        com.example.model.AppLanguage.EN -> I18nOverlay.en(en)
        com.example.model.AppLanguage.DE -> de
        com.example.model.AppLanguage.RO -> ro
    }
    val pending = state.workoutToDelete?.takeIf { workoutId == null || it.workout.id == workoutId }
    if (pending != null) AlertDialog(
        onDismissRequest = model::cancelDeleteWorkout,
        title = { Text(word("Edzés törlése?", "Delete workout?", "Training löschen?", "Ștergi antrenamentul?")) },
        text = { Column {
            Text(word(
                "A mentett edzés és a kizárólag hozzá tartozó helyi fotók és útvonalak végleg törlődnek.",
                "The saved workout and its local photos and routes will be permanently deleted.",
                "Das gespeicherte Training sowie zugehörige lokale Fotos und Routen werden dauerhaft gelöscht.",
                "Antrenamentul salvat și fotografiile și traseele locale aferente vor fi șterse definitiv."
            ))
            if (state.operationFailed) OperationFeedbackLine(OperationFeedbackKind.FAILED, word(
                "A törlés nem fejeződött be. Próbáld újra; ha az edzés közben változott, nyisd meg újra.",
                "Deletion did not complete. Try again; if the workout changed in the meantime, reopen it.",
                "Das Löschen wurde nicht abgeschlossen. Versuche es erneut; falls das Training geändert wurde, öffne es neu.",
                "Ștergerea nu s-a finalizat. Încearcă din nou; dacă antrenamentul s-a modificat între timp, redeschide-l."
            ))
        } },
        confirmButton = { com.repforge.app.ui.theme.TrainPilotNegativeButton(enabled = !state.deleting,
            onClick = { model.confirmDeleteWorkout(onDeleted) }, modifier = Modifier.testTag("journal_confirm_delete")) {
            if (state.deleting) {
                OperationFeedbackMark(OperationFeedbackKind.RUNNING)
                Spacer(Modifier.width(8.dp))
            }
            Text(if (state.deleting) word("Törlés…", "Deleting…", "Löschen…", "Se șterge…") else word("Törlés", "Delete", "Löschen", "Șterge"), color = androidx.compose.material3.LocalContentColor.current)
        } },
        dismissButton = { TextButton(enabled = !state.deleting, onClick = model::cancelDeleteWorkout,
            modifier = Modifier.testTag("journal_cancel_delete")) { Text(word("Mégse", "Cancel", "Abbrechen", "Anulează")) } }
    )
}


@Composable
internal fun JournalDeleteMenu(onDelete: () -> Unit, enabled: Boolean, tag: String) {
    val strings = com.example.localization.LocalTrainPilotStrings.current
    val delete = when (strings.language) {
        com.example.model.AppLanguage.HU -> "Edzés törlése"
        com.example.model.AppLanguage.EN -> I18nOverlay.en("Delete workout")
        com.example.model.AppLanguage.DE -> "Training löschen"
        com.example.model.AppLanguage.RO -> "Șterge antrenamentul"
    }
    val more = when (strings.language) {
        com.example.model.AppLanguage.HU -> "További műveletek"
        com.example.model.AppLanguage.EN -> I18nOverlay.en("More actions")
        com.example.model.AppLanguage.DE -> "Weitere Aktionen"
        com.example.model.AppLanguage.RO -> "Mai multe acțiuni"
    }
    val palette = LocalTrainPilotPalette.current
    val negative = TrainPilotActionAppearance.negativeForeground.copy(alpha = if (enabled) 1f else .38f)
    var expanded by remember { mutableStateOf(false) }
    Box {
        TrainPilotIconButton(
            onClick = { expanded = true },
            modifier = Modifier.size(48.dp).testTag("${tag}_menu"),
            enabled = enabled
        ) {
            Icon(Icons.Default.MoreVert, more, tint = palette.textPrimary.copy(alpha = if (enabled) 1f else .38f),
                modifier = Modifier.size(22.dp))
        }
        TrainPilotDropdownMenu(expanded, onDismissRequest = { expanded = false },
            border = if (palette.isLiquidGlass) BorderStroke(1.dp, palette.cardBorder.copy(alpha = .30f)) else null) {
            TrainPilotMenuItem(text = { Text(delete, color = negative) }, onClick = { expanded = false; onDelete() },
                modifier = Modifier.testTag(tag), enabled = enabled,
                leadingIcon = { Icon(Icons.Default.Delete, null, Modifier.size(18.dp), tint = negative) })
        }
    }
}
