package com.example.ui.components

import com.repforge.app.localization.I18nOverlay
import com.example.ui.components.trainPilotAnimatedExpansion

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import androidx.compose.material3.*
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
import com.repforge.app.ui.text.nativeResources

/** Optional, compact feedback; expand only the exercise being answered. */
@Composable
internal fun ExerciseFeedbackControl(effort: String?, note: String, language: String,
    onEffort: (String?) -> Unit, onNote: (String) -> Unit, title: String = "",
    enabled: Boolean = true, effortLocked: Boolean = false, initiallyExpanded: Boolean = false, tag: String, useGlassTile: Boolean = false) {
    val text = nativeResources(LocalContext.current, language)
    var expanded by rememberSaveable(tag) { mutableStateOf(initiallyExpanded) }
    val colors = LocalTrainPilotColors.current
    val palette = LocalTrainPilotPalette.current
    Surface(Modifier.fillMaxWidth().trainPilotAnimatedExpansion().testTag(tag),
        color = if (useGlassTile) palette.glassTile(colors.card) else colors.card,
        shape = SoftShape(12.dp), border = com.repforge.app.ui.theme.trainPilotFrameStroke(TrainPilotFrames.control(colors.line))) {
        Column(Modifier.padding(horizontal = 8.dp, vertical = 2.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FeedbackSummaryHeader(title.ifBlank { text.getString(R.string.journal_feedback) }, effort, language,
                expanded, { expanded = !expanded }, tag)
            if (expanded) {
                if (effortLocked) Text(text.getString(R.string.journal_feedback_locked), style = MaterialTheme.typography.bodySmall)
                // Same shared level strip as the active workout; tapping the chosen level again clears it.
                FeedbackLevelStrip(effort, language, enabled && !effortLocked, onEffort, "${tag}_selector", toggleClear = true)
                com.repforge.app.ui.theme.TrainPilotNegativeButton(onClick = { onEffort(null) }, enabled = enabled && !effortLocked && effort != null,
                    modifier = Modifier.testTag("${tag}_clear")) {
                    Text(when (language) { "en" -> I18nOverlay.en("Clear answer"); "de" -> "Antwort löschen"; "ro" -> "Șterge răspunsul"; else -> "Válasz törlése" })
                }
                com.example.ui.components.TrainPilotTextField(note, { onNote(it.take(3000)) }, enabled = enabled,
                    label = { Text(when (language) { "en" -> I18nOverlay.en("Exercise note"); "de" -> "Übungsnotiz"; "ro" -> "Notiță exercițiu"; else -> "Gyakorlatjegyzet" }) },
                    shape = SoftShape(12.dp), textStyle = MaterialTheme.typography.bodyMedium,
                    colors = com.repforge.app.ui.journal.journalEditorFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("${tag}_note"), maxLines = 4)
            }
        }
    }
}
