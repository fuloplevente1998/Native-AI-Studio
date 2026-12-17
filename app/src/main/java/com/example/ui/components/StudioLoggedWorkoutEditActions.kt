package com.example.ui.components

import com.repforge.app.localization.I18nOverlay
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.repforge.app.ui.journal.JournalEditorDialog
import com.repforge.app.ui.journal.JournalViewModel
import com.repforge.app.ui.theme.TrainPilotOutlinedButton

@Composable
internal fun StudioLoggedWorkoutEditActions(workoutId: String, language: String, onSaved: () -> Unit,
    model: JournalViewModel = viewModel(key = "studio-workout-health"), modifier: Modifier = Modifier) {
    val state by model.uiState.collectAsStateWithLifecycle()
    val editor by model.editor.collectAsStateWithLifecycle()
    val label = when (language.lowercase()) {
        "en" -> I18nOverlay.en("Edit")
        "de" -> "Bearbeiten"
        "ro" -> "Editează"
        else -> "Szerkesztés"
    }
    TrainPilotOutlinedButton(onClick = model::openEditor,
        enabled = !state.deleting && state.detail?.workout?.id == workoutId && editor == null,
        modifier = modifier.fillMaxWidth().testTag("studio_journal_edit")) { Text(label) }
    editor?.takeIf { it.opened.detail.workout.id == workoutId }?.let {
        StudioNativeEditorTheme { JournalEditorDialog(it, language, model::editDraft, { draft -> model.saveEditor(draft, onSaved) }, model::cancelEditor) }
    }
}
