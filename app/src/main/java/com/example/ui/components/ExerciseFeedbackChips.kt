package com.example.ui.components

import com.example.ui.theme.glassStateTile
import com.example.ui.theme.glassTile
import com.example.ui.components.trainPilotAnimatedExpansion

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import com.repforge.app.ui.theme.TrainPilotTextButton as TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalTrainPilotPalette
import com.repforge.app.StudioWorkoutFeedback
import com.repforge.app.ui.theme.trainPilotBorder

internal fun feedbackText(language: String, hu: String, en: String, de: String, ro: String): String =
    when (language.lowercase().take(2)) { "en" -> en; "de" -> de; "ro" -> ro; else -> hu }

/** Five difficulty levels and a separate pain warning, using the existing six persisted values. */
internal fun feedbackChoiceLabel(effort: String?, language: String): String = when (effort) {
    "easy" -> "😄 " + feedbackText(language, "Túl könnyű", "Too easy", "Zu leicht", "Prea ușor")
    "light" -> "🙂 " + feedbackText(language, "Könnyű", "Easy", "Leicht", "Ușor")
    "right", "good" -> "💪 " + feedbackText(language, "Pont jó", "Just right", "Genau richtig", "Tocmai bun")
    "challenging" -> "😤 " + feedbackText(language, "Nehéz", "Hard", "Schwer", "Greu")
    "hard" -> "🥵 " + feedbackText(language, "Túl nehéz", "Too hard", "Zu schwer", "Prea greu")
    "pain" -> "⚠️ " + feedbackText(language, "Fájdalom", "Pain", "Schmerz", "Durere")
    else -> feedbackText(language, "Nincs megadva", "Not provided", "Nicht angegeben", "Nespecificat")
}

/** Direct choices wrap with available width/font size; no dropdown or preselected answer. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ExerciseFeedbackChips(effort: String?, note: String, language: String,
    onEffort: (String?) -> Unit, onNote: (String) -> Unit, title: String = "",
    enabled: Boolean = true, tag: String, noteTitle: String? = null) {
    val palette = LocalTrainPilotPalette.current
    var showNote by rememberSaveable(tag) { mutableStateOf(note.isNotBlank()) }
    val selected = if (effort == "good") "right" else effort
    Column(Modifier.fillMaxWidth().testTag(tag), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (title.isNotBlank()) Text(title, style = MaterialTheme.typography.labelLarge,
            color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
        FlowRow(Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            StudioWorkoutFeedback.efforts.forEach { key ->
                val chosen = selected == key
                val accent = if (key == "pain") com.repforge.app.ui.theme.TrainPilotActionAppearance.negativeOutline else palette.primary
                Surface(shape = RoundedCornerShape(12.dp),
                    // 2811/4: glass = accent state tint / tile (legacy unchanged); the chosen label stays the accent.
                    color = if (chosen) palette.glassStateTile(accent, accent.copy(alpha = 0.2f), strong = true)
                        else if (key == "pain") palette.glassStateTile(accent, accent.copy(alpha = 0.04f))
                        else palette.glassTile(palette.surfaceElevated, elevated = true),
                    modifier = Modifier.heightIn(min = 48.dp)
                        .trainPilotBorder(1.dp, if (chosen) accent else if (key == "pain") accent.copy(alpha = 0.45f) else palette.cardBorder, RoundedCornerShape(12.dp))
                        .trainPilotSelectable(chosen, RoundedCornerShape(12.dp), enabled = enabled, role = Role.RadioButton, onClick = { onEffort(key) })
                        .testTag("${tag}_$key")) {
                    Box(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
                        Text(feedbackChoiceLabel(key, language), color = if (chosen) accent else palette.textPrimary,
                            style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TextButton(onClick = { showNote = !showNote }, enabled = enabled,
                modifier = Modifier.testTag("${tag}_toggle_note")) {
                Text(feedbackText(language, "Megjegyzés", "Note", "Notiz", "Notiță"))
            }
            if (effort != null) com.repforge.app.ui.theme.TrainPilotNegativeButton(onClick = { onEffort(null) }, enabled = enabled,
                modifier = Modifier.testTag("${tag}_clear")) {
                Text(feedbackText(language, "Válasz törlése", "Clear answer", "Antwort löschen", "Șterge răspunsul"))
            }
        }
        if (showNote) com.example.ui.components.TrainPilotTextField(note, { onNote(it.take(3000)) }, enabled = enabled,
            label = { Text(noteTitle ?: feedbackText(language, "Gyakorlatjegyzet", "Exercise note", "Übungsnotiz", "Notiță exercițiu")) },
            modifier = Modifier.fillMaxWidth().testTag("${tag}_note"), maxLines = 3,
            shape = RoundedCornerShape(12.dp), textStyle = MaterialTheme.typography.bodyMedium,
            colors = com.repforge.app.ui.journal.journalEditorFieldColors())
    }
}

/** Summary reviews the existing answer. Editing is explicit and keeps its current selection. */
@Composable
internal fun StudioExerciseFeedbackReview(effort: String?, note: String, language: String,
    title: String, enabled: Boolean, onEffort: (String?) -> Unit, onNote: (String) -> Unit, tag: String) {
    var editing by rememberSaveable(tag) { mutableStateOf(false) }
    val palette = LocalTrainPilotPalette.current
    val empty = effort == null && note.isBlank()
    val paint = effort?.let { workoutFeedbackPaint(palette, if (it == "good") "right" else it, true) }
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 4.dp).testTag(tag),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, modifier = Modifier.weight(1f), color = palette.textPrimary, style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold)
        Surface(shape = RoundedCornerShape(8.dp), color = paint?.fill ?: palette.surfaceElevated) {
            Text(feedbackSummaryLabel(effort, language), color = paint?.text ?: palette.textSecondary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp).testTag("${tag}_answer"),
                style = MaterialTheme.typography.labelSmall)
        }
        TrainPilotIconButton(onClick = { editing = true }, enabled = enabled, modifier = Modifier.testTag("${tag}_edit")) {
            Icon(if (empty) Icons.Default.Add else Icons.Default.Edit,
                if (empty) feedbackText(language, "Visszajelzés pótlása", "Add feedback", "Feedback ergänzen", "Adaugă feedback")
                else feedbackText(language, "Visszajelzés módosítása", "Edit feedback", "Feedback bearbeiten", "Modifică feedbackul"),
                tint = palette.textPrimary, modifier = Modifier.size(19.dp))
        }
    }
    if (editing) {
        var draftEffort by rememberSaveable(tag, effort) { mutableStateOf(effort) }
        var draftNote by rememberSaveable(tag, note) { mutableStateOf(note) }
        val cancel = feedbackText(language, "Mégse", "Cancel", "Abbrechen", "Anulează")
        val save = feedbackText(language, "Mentés", "Save", "Speichern", "Salvează")
        TrainPilotScreenSheet(onDismiss = { editing = false }, testTag = "${tag}_sheet") {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 14.dp, end = 14.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(feedbackText(language, "Gyakorlat visszajelzése", "Exercise feedback", "Übungsfeedback", "Feedback exercițiu"),
                            color = palette.textPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(title, color = palette.textSecondary, style = MaterialTheme.typography.bodyMedium)
                    }
                    TrainPilotRedCloseButton(onClick = { editing = false }, testTag = "${tag}_close",
                        closeDescription = feedbackText(language, "Bezárás", "Close", "Schließen", "Închide"))
                }
                WorkoutFeedbackPopup("", draftEffort, draftNote, language, enabled, { draftEffort = it }, { draftNote = it },
                    tag = "${tag}_editor", summaryEditor = true)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WorkoutFeedbackAction(cancel, primary = false, enabled = true, modifier = Modifier.weight(1f).testTag("${tag}_cancel")) {
                        editing = false
                    }
                    WorkoutFeedbackAction(save, primary = true, enabled = enabled, modifier = Modifier.weight(1f).testTag("${tag}_save")) {
                        if (draftEffort != effort) onEffort(draftEffort)
                        if (draftNote != note) onNote(draftNote)
                        editing = false
                    }
                }
            }
        }
    }
}

/** Overall feeling is optional and separate from the exercise answers. */
@Composable
internal fun StudioWorkoutOverallFeedback(effort: String?, note: String, language: String,
    enabled: Boolean, onEffort: (String?) -> Unit, onNote: (String) -> Unit, tag: String = "workout_overall_feedback") {
    var expanded by rememberSaveable(tag) { mutableStateOf(false) }
    val palette = LocalTrainPilotPalette.current
    val optionalWord = feedbackText(language, "Opcionális", "Optional", "Optional", "Opțional")
    val secondaryText = if (effort != null) "$optionalWord • ${feedbackChoiceLabel(effort, language)}" else optionalWord
    Surface(Modifier.fillMaxWidth().testTag(tag), color = palette.glassTile(palette.surfaceCard), shape = RoundedCornerShape(14.dp),
        border = com.repforge.app.ui.theme.trainPilotFrameStroke(com.repforge.app.ui.theme.TrainPilotFrames.control(
            if (effort == "pain") com.repforge.app.ui.theme.TrainPilotActionAppearance.negativeOutline.copy(alpha = 0.45f) else palette.cardBorder))) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(
                onClick = { expanded = !expanded },
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp).testTag("${tag}_toggle")
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Text(
                        text = feedbackText(
                            language,
                            "Edzés összesített visszajelzése",
                            "Overall workout feedback",
                            "Gesamtfeedback zum Training",
                            "Feedback general antrenament"
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = secondaryText,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
                Icon(if (expanded) androidx.compose.material.icons.Icons.Default.ExpandLess else androidx.compose.material.icons.Icons.Default.ExpandMore,
                    contentDescription = null, tint = palette.primary)
            }
            if (expanded) {
                ExerciseFeedbackChips(effort, note, language, onEffort, onNote, enabled = enabled,
                    tag = "${tag}_choices", noteTitle = feedbackText(language, "Edzésjegyzet", "Workout note", "Trainingsnotiz", "Notiță antrenament"))
            } else if (note.isNotBlank()) Text(note, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
    }
}
