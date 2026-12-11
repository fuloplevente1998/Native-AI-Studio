package com.example.ui.components
import com.repforge.app.ui.theme.trainPilotFrame

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import com.repforge.app.ui.theme.TrainPilotNegativeButton
import com.repforge.app.ui.theme.TrainPilotTextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.ui.theme.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

internal class CustomThemeAccess(
    val themes: List<CustomThemeDefinition>,
    val activeKey: String,
    val save: suspend (CustomThemeDefinition) -> Unit,
    val apply: suspend (String) -> Unit,
    val delete: suspend (String) -> Unit
)

internal val LocalCustomThemeAccess = staticCompositionLocalOf<CustomThemeAccess?> { null }

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CustomThemeSection(language: AppLanguage) {
    val access = LocalCustomThemeAccess.current ?: return
    val palette = LocalTrainPilotPalette.current
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf<CustomThemeDefinition?>(null) }
    var deleting by remember { mutableStateOf<CustomThemeDefinition?>(null) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var saveCompleted by remember { mutableStateOf(false) }
    val newThemeFocus = remember { FocusRequester() }
    var restoreFocus by remember { mutableStateOf(false) }
    LaunchedEffect(editing, restoreFocus) {
        if (editing == null && restoreFocus) {
            newThemeFocus.requestFocus()
            restoreFocus = false
        }
    }
    fun word(hu: String, en: String, de: String, ro: String) = customThemeText(language, hu, en, de, ro)
    fun runOperation(action: suspend () -> Unit, success: () -> Unit = {}) {
        if (busy) return
        busy = true
        failed = false
        scope.launch {
            try {
                action()
                success()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                failed = true
            } finally { busy = false }
        }
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp).testTag("custom_theme_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(word("Saját témák", "Custom themes", "Eigene Designs", "Teme personalizate"),
            fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        TrainPilotPrimaryButton(word("+ Új téma", "+ New theme", "+ Neues Design", "+ Temă nouă"), {
            failed = false
            editing = CustomThemeDefinition(newCustomThemeKey(), CustomThemeDraft.fromStyle(CustomThemeStyle.MATTE))
        }, Modifier.fillMaxWidth().focusRequester(newThemeFocus).testTag("custom_theme_new"), enabled = !busy)
        access.themes.forEach { theme ->
            key(theme.key) {
                val active = theme.key == access.activeKey
                val shape = SoftShape(12.dp)
                Column(Modifier.fillMaxWidth().trainPilotFrame(1.dp,
                    if (active) palette.selectionColors().border else palette.cardBorder, shape).padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(theme.draft.name, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                    Text(theme.draft.style.title(language) + if (active) " · " +
                        word("Aktív", "Active", "Aktiv", "Activă") else "", color = palette.textSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TrainPilotSecondaryButton(word("Alkalmaz", "Apply", "Anwenden", "Aplică"), {
                            runOperation({ access.apply(theme.key) })
                        }, enabled = !busy && !active)
                        TrainPilotSecondaryButton(word("Szerkesztés", "Edit", "Bearbeiten", "Editează"), {
                            failed = false
                            editing = theme
                        }, enabled = !busy)
                        TrainPilotSecondaryButton(word("Törlés", "Delete", "Löschen", "Șterge"), {
                            failed = false
                            deleting = theme
                        }, enabled = !busy)
                    }
                }
            }
        }
        if (failed) Text(word("A témaművelet nem sikerült.", "Theme operation failed.",
            "Designaktion fehlgeschlagen.", "Operația asupra temei a eșuat."), color = palette.danger)
    }
    editing?.let { theme ->
        CustomThemeEditorSheet(theme.draft, theme.key, language,
            onSave = { saved -> runOperation({ access.save(saved) }) { saveCompleted = true } },
            onDismiss = { if (!busy) { editing = null; saveCompleted = false; restoreFocus = true } }, saving = busy,
            saveFailed = failed, saveCompleted = saveCompleted)
    }
    deleting?.let { theme ->
        TrainPilotAlertDialog(onDismissRequest = { if (!busy) deleting = null },
            modifier = Modifier.testTag("custom_theme_delete_dialog"),
            title = { Text(word("Téma törlése?", "Delete theme?", "Design löschen?", "Ștergi tema?")) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(theme.draft.name, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                Text(word("A saját téma végleg törlődik.", "This custom theme will be permanently deleted.",
                    "Dieses Design wird dauerhaft gelöscht.", "Tema personalizată va fi ștearsă definitiv."))
                if (theme.key == access.activeKey) Text(word("Az alapértelmezett téma lesz aktív.",
                    "The default theme will become active.", "Das Standarddesign wird aktiv.", "Tema implicită va deveni activă."))
                if (failed) Text(word("A törlés nem sikerült.", "Could not delete theme.",
                    "Löschen fehlgeschlagen.", "Ștergerea a eșuat."), color = palette.danger)
            } },
            confirmButton = { TrainPilotNegativeButton(onClick = {
                runOperation({ access.delete(theme.key) }) { deleting = null }
            }, enabled = !busy, modifier = Modifier.testTag("custom_theme_confirm_delete")) {
                Text(word("Törlés", "Delete", "Löschen", "Șterge"))
            } },
            dismissButton = { TrainPilotTextButton(onClick = { deleting = null }, enabled = !busy,
                modifier = Modifier.testTag("custom_theme_cancel_delete")) {
                Text(word("Mégse", "Cancel", "Abbrechen", "Anulează"))
            } })
    }
}
