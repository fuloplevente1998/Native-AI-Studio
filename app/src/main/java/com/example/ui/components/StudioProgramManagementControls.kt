package com.example.ui.components

import com.repforge.app.localization.I18nOverlay
import com.example.ui.components.TrainPilotAlertDialog as AlertDialog

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import com.repforge.app.ui.theme.TrainPilotTextButton as TextButton
import androidx.compose.runtime.*
import androidx.compose.material.icons.filled.Delete
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.TrainingProgramModel
import com.repforge.app.ui.theme.TrainPilotOutlinedButton
import com.repforge.app.ui.theme.trainPilotClickable

/** Same native editor, explicit actions; only confirm invokes a destructive command. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StudioProgramManagementControls(
    program: TrainingProgramModel, busy: Boolean, hasDay: Boolean,
    onCopy: () -> Unit, onDelete: () -> Unit, onAddDay: (String) -> Unit, onDeleteDay: () -> Unit,
    onSave: () -> Unit = {}
) {
    val lang = com.example.localization.LocalTrainPilotStrings.current.language
    fun word(hu: String, en: String, de: String, ro: String) = when (lang) {
        com.example.model.AppLanguage.HU -> hu
        com.example.model.AppLanguage.EN -> I18nOverlay.en(en)
        com.example.model.AppLanguage.DE -> de
        com.example.model.AppLanguage.RO -> ro
    }
    var pending by remember(program.id) { mutableStateOf<String?>(null) }
    var dayName by remember(program.id) { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        TrainPilotOutlinedButton(onClick = onCopy, enabled = !busy,
            modifier = Modifier.fillMaxWidth().testTag("studio_program_copy")) {
            Text(word("Program másolása saját tervként", "Copy program as custom plan", "Programm als eigenen Plan kopieren", "Copiază programul ca plan propriu"))
        }
        StudioAdaptiveControlRow {
            TrainPilotOutlinedButton(onClick = { pending = "add-day" }, enabled = !busy && program.days.size < 31,
                modifier = Modifier.weight(1f).testTag("studio_program_add_day")) {
                Text(word("+ Edzésnap", "+ Workout day", "+ Trainingstag", "+ Zi de antrenament"))
            }
            if (hasDay) TrainPilotDeleteButton(onClick = { pending = "delete-day" },
                enabled = !busy && program.days.size > 1, modifier = Modifier.weight(1f).testTag("studio_program_delete_day"),
                label = word("Nap törlése", "Delete day", "Tag löschen", "Șterge ziua"))
        }
        StudioAdaptiveControlRow {
            com.repforge.app.ui.theme.TrainPilotSaveButton(onClick = onSave, enabled = !busy,
                modifier = Modifier.weight(1f).testTag("studio_program_save")) {
                Text(word("Mentés", "Save", "Speichern", "Salvează"))
            }
            if (program.isCustom) TrainPilotDeleteButton(onClick = { pending = "delete-program" }, enabled = !busy,
                modifier = Modifier.weight(1f).testTag("studio_program_delete"),
                label = word("Program törlése", "Delete program", "Programm löschen", "Șterge programul"))
        }
        if (!program.isCustom) Text(word(
            "A beépített sablon változtatása saját másolatot hoz létre.",
            "Editing a built-in template creates a custom copy.",
            "Das Ändern einer Vorlage erstellt eine eigene Kopie.",
            "Modificarea unui șablon predefinit creează o copie proprie."
        ), style = MaterialTheme.typography.labelSmall, color = com.example.ui.theme.LocalTrainPilotPalette.current.textPrimary)
    }
    pending?.let { operation ->
        com.example.ui.components.TrainPilotFormSheet(asSheet = operation == "add-day", onDismissRequest = { if (!busy) pending = null }, title = { Text(when (operation) {
            "add-day" -> word("Új edzésnap", "New workout day", "Neuer Trainingstag", "Zi nouă de antrenament")
            "delete-day" -> word("Edzésnap törlése?", "Delete workout day?", "Trainingstag löschen?", "Ștergi ziua de antrenament?")
            else -> word("Program törlése?", "Delete program?", "Programm löschen?", "Ștergi programul?")
        }) }, text = {
            if (operation == "add-day") com.example.ui.components.TrainPilotTextField(dayName, { dayName = it.take(120) },
                label = { Text(word("Edzésnap neve", "Workout day name", "Name des Trainingstags", "Numele zilei de antrenament")) }, singleLine = true,
                modifier = Modifier.testTag("studio_program_day_name"))
            else Text(if (operation == "delete-day")
                word(
                    "Az edzésnap törlődik a programból. A korábbi edzések megmaradnak. Tervezett alkalmait előbb töröld a naptárból.",
                    "The workout day will be removed. Past workouts are kept. Clear its planned calendar entries first.",
                    "Der Trainingstag wird entfernt. Frühere Trainings bleiben erhalten. Entferne zuerst seine geplanten Kalendereinträge.",
                    "Ziua de antrenament va fi eliminată. Antrenamentele anterioare se păstrează. Șterge mai întâi planurile sale din calendar."
                )
                else word(
                    "A saját program törlődik a tárból. A korábbi edzések megmaradnak. Törlés előtt válassz másik aktív programot, és ürítsd a program terveit a naptárból.",
                    "The custom program will be deleted. Your workout history is kept. Select another active program and clear this program’s calendar plans first.",
                    "Das eigene Programm wird gelöscht. Das Trainingsprotokoll bleibt erhalten. Wähle zuerst ein anderes aktives Programm und entferne die Kalenderpläne.",
                    "Programul personalizat va fi șters. Jurnalul se păstrează. Selectează alt program activ și șterge mai întâi planurile sale din calendar."
                ))
        }, confirmButton = { com.repforge.app.ui.theme.TrainPilotActionButton(positive = operation == "add-day",
            enabled = !busy && (operation != "add-day" || dayName.isNotBlank()),
            modifier = Modifier.testTag("studio_program_confirm"), onClick = {
                pending = null
                when (operation) { "add-day" -> { onAddDay(dayName); dayName = "" }; "delete-day" -> onDeleteDay(); else -> onDelete() }
            }) { Text(if (operation == "add-day") word("Hozzáadás", "Add", "Hinzufügen", "Adaugă") else word("Törlés", "Delete", "Löschen", "Șterge")) }
        }, dismissButton = { TextButton(onClick = { pending = null }, enabled = !busy) { Text(word("Mégse", "Cancel", "Abbrechen", "Anulează")) } })
    }
}

@Composable
internal fun StudioRemoveProgramExerciseButton(id: String, name: String, busy: Boolean, onRemove: (String) -> Unit, compact: Boolean = false) {
    val lang = com.example.localization.LocalTrainPilotStrings.current.language
    fun word(hu: String, en: String, de: String, ro: String) = when (lang) {
        com.example.model.AppLanguage.HU -> hu
        com.example.model.AppLanguage.EN -> I18nOverlay.en(en)
        com.example.model.AppLanguage.DE -> de
        com.example.model.AppLanguage.RO -> ro
    }
    var confirm by remember(id) { mutableStateOf(false) }
    val removeLabel = word("Eltávolítás az edzésnapból", "Remove from workout day", "Aus dem Trainingstag entfernen", "Elimină din ziua de antrenament")
    if (compact) {
        val palette = com.example.ui.theme.LocalTrainPilotPalette.current
        // FIXES 196 (D): the same pill height and shape as the Cancel/Save buttons beside it, only narrower and
        // red. It must not sit inside Material's IconButton, which clips its content to a 40 dp circle.
        val tile = com.repforge.app.ui.theme.SoftShape(18.dp)
        val tileFill = if (palette.isLiquidGlass)
            com.repforge.app.ui.theme.TrainPilotActionAppearance.negativeBackground.copy(alpha = .55f)
        else palette.danger.copy(alpha = .12f)
        val tileRim = if (palette.isLiquidGlass)
            com.repforge.app.ui.theme.TrainPilotActionAppearance.DARK_NEGATIVE_OUTLINE
        else palette.danger.copy(alpha = .55f)
        val tileMark = if (palette.isLiquidGlass)
            com.repforge.app.ui.theme.TrainPilotActionAppearance.negativeForeground else palette.danger
        androidx.compose.foundation.layout.Box(
            androidx.compose.ui.Modifier.width(56.dp).heightIn(min = 48.dp)
                .testTag("studio_program_remove_exercise_$id")
                .clip(tile)
                .background(tileFill, tile)
                .border(1.5.dp, tileRim, tile)
                .trainPilotClickable(tile, enabled = !busy) { confirm = true },
            contentAlignment = androidx.compose.ui.Alignment.Center
        ) {
            Icon(androidx.compose.material.icons.Icons.Default.Delete, removeLabel,
                tint = tileMark.copy(alpha = if (busy) .38f else 1f))
        }
    } else TrainPilotDeleteButton(onClick = { confirm = true }, enabled = !busy,
        modifier = Modifier.fillMaxWidth().testTag("studio_program_remove_exercise_$id"),
        label = removeLabel)
    if (confirm) AlertDialog(onDismissRequest = { confirm = false },
        title = { Text(word("Gyakorlat eltávolítása?", "Remove exercise?", "Übung entfernen?", "Elimini exercițiul?")) },
        text = { Text(word(
            "$name kikerül ebből az edzésnapból. A gyakorlatkönyvtár és a korábbi napló változatlan.",
            "$name will be removed from this workout day. The exercise library and previous workout logs remain unchanged.",
            "$name wird aus diesem Trainingstag entfernt. Übungsbibliothek und bisherige Protokolle bleiben unverändert.",
            "$name va fi eliminat din această zi de antrenament. Biblioteca de exerciții și jurnalul anterior rămân neschimbate."
        )) },
        confirmButton = { com.repforge.app.ui.theme.TrainPilotNegativeButton(onClick = { confirm = false; onRemove(id) },
            modifier = Modifier.testTag("studio_program_confirm_remove_exercise")) { Text(word("Eltávolítás", "Remove", "Entfernen", "Elimină")) } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text(word("Mégse", "Cancel", "Abbrechen", "Anulează")) } })
}
