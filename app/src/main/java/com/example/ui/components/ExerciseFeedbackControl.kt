package com.example.ui.components

import com.example.ui.components.trainPilotAnimatedExpansion

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material3.*
import com.repforge.app.ui.theme.TrainPilotTextButton as TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.glassTile
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.repforge.app.ui.theme.LocalTrainPilotColors
import com.repforge.app.ui.theme.TrainPilotFrames
import com.repforge.app.R
import com.repforge.app.StudioWorkoutFeedback
import com.repforge.app.ui.text.nativeResources

/** Optional, compact feedback; expand only the exercise being answered. */
@Composable
internal fun ExerciseFeedbackControl(effort: String?, note: String, language: String,
    onEffort: (String?) -> Unit, onNote: (String) -> Unit, title: String = "",
    enabled: Boolean = true, effortLocked: Boolean = false, initiallyExpanded: Boolean = false, tag: String, useGlassTile: Boolean = false) {
    val text = nativeResources(LocalContext.current, language)
    val labels = listOf(R.string.journal_effort_easy, R.string.journal_effort_light,
        R.string.journal_effort_good, R.string.journal_effort_challenging,
        R.string.journal_effort_hard, R.string.journal_effort_pain)
    var expanded by rememberSaveable(tag) { mutableStateOf(initiallyExpanded) }
    val selected = StudioWorkoutFeedback.efforts.indexOf(if (effort == "good") "right" else effort)
    val colors = LocalTrainPilotColors.current
    val palette = LocalTrainPilotPalette.current
    Surface(Modifier.fillMaxWidth().trainPilotAnimatedExpansion().testTag(tag),
        color = if (useGlassTile) palette.glassTile(colors.card) else colors.card,
        shape = SoftShape(12.dp), border = com.repforge.app.ui.theme.trainPilotFrameStroke(TrainPilotFrames.control(colors.line))) {
        Column(Modifier.padding(horizontal = 8.dp, vertical = 2.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp)) {
                val heading = title.ifBlank { text.getString(R.string.journal_feedback) }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                    Text(heading, style = MaterialTheme.typography.labelMedium, color = colors.muted)
                    Text(if (selected >= 0) text.getString(labels[selected]) else "—",
                        style = MaterialTheme.typography.bodyMedium, color = colors.accentText)
                }
                Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, null,
                    tint = colors.accentText, modifier = Modifier.size(20.dp))
            }
            if (expanded) {
                if (effortLocked) Text(text.getString(R.string.journal_feedback_locked), style = MaterialTheme.typography.bodySmall)
                com.repforge.app.ui.journal.JournalEffortDropdown(
                    selected = effort, choices = labels.mapIndexed { index, label ->
                        StudioWorkoutFeedback.efforts[index] to text.getString(label) },
                    prompt = text.getString(R.string.journal_feedback), enabled = enabled && !effortLocked,
                    onSelect = { onEffort(it) }, tag = "${tag}_selector", optionTagPrefix = tag)
                com.repforge.app.ui.theme.TrainPilotNegativeButton(onClick = { onEffort(null) }, enabled = enabled && !effortLocked && effort != null,
                    modifier = Modifier.testTag("${tag}_clear")) {
                    Text(when (language) { "en" -> "Clear answer"; "de" -> "Antwort löschen"; "ro" -> "Șterge răspunsul"; else -> "Válasz törlése" })
                }
                com.example.ui.components.TrainPilotTextField(note, { onNote(it.take(3000)) }, enabled = enabled,
                    label = { Text(when (language) { "en" -> "Exercise note"; "de" -> "Übungsnotiz"; "ro" -> "Notiță exercițiu"; else -> "Gyakorlatjegyzet" }) },
                    shape = SoftShape(12.dp), textStyle = MaterialTheme.typography.bodyMedium,
                    colors = com.repforge.app.ui.journal.journalEditorFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("${tag}_note"), maxLines = 4)
            }
        }
    }
}
