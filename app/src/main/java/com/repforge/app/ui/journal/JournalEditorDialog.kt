package com.repforge.app.ui.journal

import com.example.ui.components.LocalMeasurementUnits
import com.repforge.shared.WeightUnit
import com.repforge.shared.DistanceUnit
import com.repforge.app.localization.I18nOverlay
import com.example.ui.components.TrainPilotModalBottomSheet
import com.example.ui.components.OperationFeedbackKind
import com.example.ui.components.OperationFeedbackLine
import com.example.ui.components.OperationFeedbackMark
import com.repforge.app.ui.theme.TrainPilotOutlinedButton
import com.example.ui.components.trainPilotSheetTopPadding
import com.example.ui.components.trainPilotSheetTopSafeArea
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.foundation.border
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.glassStateTile
import androidx.compose.ui.graphics.Color

import androidx.compose.foundation.background
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import com.repforge.app.ui.theme.TrainPilotTextButton as TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.repforge.app.NativeJournalEditor
import com.repforge.app.R
import com.repforge.app.data.migration.LegacyWebViewMigrator
import com.repforge.app.ui.theme.LocalTrainPilotColors
import com.repforge.shared.SetEditorRules212
import java.time.Instant
import java.time.ZoneId

/** Functional editor over a ViewModel-owned isolated draft. Only Save touches Room. */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun JournalEditorDialog(state: JournalEditState, language: String,
    onChange: (NativeJournalEditor.Draft) -> Unit, onSave: (NativeJournalEditor.Draft) -> Unit, onCancel: () -> Unit) {
    val text = journalResources(LocalContext.current, language)
    val colors = LocalTrainPilotColors.current
    val draft = state.draft
    val feedbackLocked = remember(state.opened) {
        LegacyWebViewMigrator.workoutJson(state.opened.detail).optJSONObject("feedback")?.optBoolean("applied") == true
    }
    val original = remember(state.opened) { LegacyWebViewMigrator.workoutJson(state.opened.detail).getJSONArray("exercises") }
    // Keep the exact original Instant (including seconds/fraction/offset) unless the
    // user explicitly confirms a different local date or time.
    var started by rememberSaveable(state.opened.detail.workout.id) { mutableStateOf(draft.started) }
    var finished by rememberSaveable(state.opened.detail.workout.id) { mutableStateOf(draft.finished) }
    val zone = ZoneId.systemDefault()
    var picker by rememberSaveable(state.opened.detail.workout.id) { mutableStateOf<String?>(null) }
    var invalid by remember { mutableStateOf(false) }
    var choosing by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    val units = LocalMeasurementUnits.current
    fun replaceExercise(index: Int, value: NativeJournalEditor.Exercise) {
        onChange(draft.copy(exercises = draft.exercises.mapIndexed { i, ex -> if (i == index) value else ex }))
    }
    fun editSet(e: Int, s: Int, value: NativeJournalEditor.Set) {
        replaceExercise(e, draft.exercises[e].copy(sets = draft.exercises[e].sets.mapIndexed { i, set -> if (s == i) value else set }))
    }
    val topSafeArea = trainPilotSheetTopPadding()
    val topSafeAreaPx = with(LocalDensity.current) { topSafeArea.roundToPx() }
    val savingNow by rememberUpdatedState(state.saving)
    var confirmDiscard by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true,
        confirmValueChange = {
            if (it == SheetValue.Hidden) {
                if (!savingNow) confirmDiscard = true
                false // A drag/scrim must not silently discard the journal draft.
            } else true
        })
    TrainPilotModalBottomSheet(onDismissRequest = { if (!savingNow) confirmDiscard = true }, sheetState = sheetState,
        modifier = Modifier.trainPilotSheetTopSafeArea().fillMaxHeight().testTag("journal_editor_sheet"), dragHandle = null,
        containerColor = colors.card, contentColor = colors.text,
        // JournalEditorFrame already handles the visible window, IME and navigation insets.
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }) {
        JournalEditorFrame(text.getString(R.string.journal_edit_title), state.saving, onCancel, topSafeAreaPx = topSafeAreaPx) {
                if (choosing) {
                    com.example.ui.components.TrainPilotTextField(search, { search = it }, modifier = Modifier.fillMaxWidth().testTag("journal_editor_search"),
                        singleLine = true, label = { Text(text.getString(R.string.journal_search)) })
                    val available = state.catalog.filter { source -> draft.exercises.none { it.id == source.id } &&
                        (search.isBlank() || listOf(source.nameHu, source.nameEn, source.nameDe, source.nameRo, source.id)
                            .any { it.contains(search, ignoreCase = true) }) }.take(80)
                    LazyColumn(Modifier.weight(1f).testTag("journal_editor_picker")) {
                        items(available, key = { it.id }) { source ->
                            val name = when (language) { "en" -> I18nOverlay.en(source.nameEn); "de" -> source.nameDe; "ro" -> source.nameRo; else -> source.nameHu }
                            TextButton(onClick = { onChange(NativeJournalEditor.addExercise(draft, source)); choosing = false; search = "" },
                                enabled = !state.saving, modifier = Modifier.fillMaxWidth().testTag("journal_editor_add_${source.id}")) {
                                Text(name.ifBlank { source.nameHu })
                            }
                        }
                    }
                    TextButton(onClick = { choosing = false }, enabled = !state.saving) { Text(text.getString(R.string.journal_cancel)) }
                } else {
                    LazyColumn(Modifier.weight(1f).testTag("journal_editor_list"), verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 12.dp)) {
                        // #359: an imported workout's name uses the same draft/Save path as the note.
                        if (state.opened.detail.workout.originDevice == "external") item {
                            JournalEditorPanel {
                                com.example.ui.components.TrainPilotTextField(draft.title, { onChange(draft.copy(title = it.take(80))) },
                                    label = { Text(when (language) {
                                        "en" -> I18nOverlay.en("Workout name"); "de" -> "Trainingsname"; "ro" -> "Numele antrenamentului"; else -> "Edzés neve"
                                    }) }, enabled = !state.saving, singleLine = true,
                                    shape = SoftShape(12.dp), textStyle = MaterialTheme.typography.bodyMedium,
                                    colors = journalEditorFieldColors(),
                                    modifier = Modifier.fillMaxWidth().testTag("journal_editor_title"))
                            }
                        }
                        item {
                            JournalEditorPanel {
                                Text(text.getString(R.string.journal_edit_timing), style = MaterialTheme.typography.titleSmall)
                                JournalDateTimeField(started, zone, language, text.getString(R.string.journal_edit_started),
                                    "journal_editor_started", !state.saving, onDate = { picker = "started_date" },
                                    onTime = { picker = "started_time" })
                                JournalDateTimeField(finished, zone, language, text.getString(R.string.journal_edit_finished),
                                    "journal_editor_finished", !state.saving, onDate = { picker = "finished_date" },
                                    onTime = { picker = "finished_time" })
                            }
                        }
                        item {
                            JournalEditorPanel {
                                var feedbackOpen by rememberSaveable { mutableStateOf(false) }
                                com.example.ui.components.FeedbackSummaryHeader(text.getString(R.string.journal_edit_workout_feedback),
                                    draft.feedbackEffort, language, feedbackOpen, { feedbackOpen = !feedbackOpen }, "journal_editor_feedback_header")
                                if (feedbackOpen) {
                                    if (feedbackLocked) Text(text.getString(R.string.journal_feedback_locked), color = colors.muted)
                                    com.example.ui.components.FeedbackLevelStrip(draft.feedbackEffort, language, !state.saving && !feedbackLocked,
                                        { onChange(draft.copy(feedbackEffort = it)) }, "journal_editor_feedback", toggleClear = true)
                                }
                                com.example.ui.components.TrainPilotTextField(draft.note, { onChange(draft.copy(note = it)) },
                                    label = { Text(when (language) {
                                        "en" -> I18nOverlay.en("Workout note"); "de" -> "Trainingsnotiz"; "ro" -> "Notiță antrenament"; else -> "Edzésjegyzet"
                                    }) }, enabled = !state.saving, minLines = 1, maxLines = 3,
                                    shape = SoftShape(12.dp), textStyle = MaterialTheme.typography.bodyMedium,
                                    colors = journalEditorFieldColors(),
                                    modifier = Modifier.fillMaxWidth().testTag("journal_editor_note"))
                            }
                        }
                        draft.exercises.forEachIndexed { e, exercise ->
                            val source = exercise.originalIndex?.let { original.getJSONObject(it) }
                            val library = state.catalog.firstOrNull { it.id == exercise.id }
                            val name = source?.optString(language)?.takeIf { it.isNotBlank() }
                                ?: library?.let { when (language) { "en" -> I18nOverlay.en(it.nameEn); "de" -> it.nameDe; "ro" -> it.nameRo; else -> it.nameHu } }?.takeIf { it.isNotBlank() }
                                ?: source?.optString("hu")?.takeIf { it.isNotBlank() } ?: exercise.id
                            val unit = source?.optString("repUnit") ?: library?.repUnit.orEmpty()
                            val type = source?.optString("measurementType") ?: library?.measurementType.orEmpty()
                            val bilateral = SetEditorRules212.normalizeUnit(unit) == "mp/oldal" || exercise.id == "side-plank"
                            val distance = type == "distance" || unit in setOf("km", "m")
                            val bodyweight = (source?.optString("loadType") ?: library?.loadType) == "bodyweight"
                            item {
                                JournalEditorPanel {
                                    var open by androidx.compose.runtime.saveable.rememberSaveable(e) { mutableStateOf(true) }
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Row(Modifier.weight(1f).heightIn(min = 48.dp).toggleable(open, role = Role.Button,
                                            onValueChange = { open = it }).testTag("journal_editor_exercise_toggle_$e"),
                                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(name, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.titleMedium)
                                            if (!open) Text("· ${exercise.sets.size}", color = colors.muted, style = MaterialTheme.typography.labelLarge)
                                            Icon(if (open) Icons.Default.ExpandLess else Icons.Default.ExpandMore, null, tint = colors.accentText)
                                        }
                                        com.example.ui.components.TrainPilotDeleteIcon(
                                            onClick = { onChange(draft.copy(exercises = draft.exercises.filterIndexed { i, _ -> i != e })) },
                                            enabled = !state.saving && draft.exercises.size > 1,
                                            tag = "journal_editor_remove_exercise_$e",
                                            description = text.getString(R.string.journal_edit_remove_exercise))
                                }
                                if (open) com.example.ui.components.ExerciseFeedbackControl(
                                    effort = exercise.effort, note = exercise.note, language = language,
                                    onEffort = { replaceExercise(e, exercise.copy(effort = it)) },
                                    onNote = { replaceExercise(e, exercise.copy(note = it)) },
                                    enabled = !state.saving,
                                    effortLocked = feedbackLocked || source?.optJSONObject("feedback")?.optBoolean("applied") == true,
                                    title = text.getString(R.string.journal_edit_exercise_feedback),
                                    tag = "journal_exercise_feedback_$e", useGlassTile = true)
                                if (open) {
                                // One frame per exercise: its sets are rows inside it, separated by hairlines.
                            exercise.sets.forEachIndexed { s, set ->
                                    Column(Modifier.fillMaxWidth().padding(top = 4.dp).testTag("journal_editor_set_${e}_$s"),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        HorizontalDivider(color = colors.line)
                                        fun shortLabel(hu: String, en: String, de: String, ro: String) = when (language) { "en" -> I18nOverlay.en(en); "de" -> de; "ro" -> ro; else -> hu }
                                        val customLabel = when (language) { "en" -> I18nOverlay.en("Custom"); "de" -> "Eigener Wert"; "ro" -> "Personalizat"; else -> "Egyéni" }
                                        val values = mutableListOf<@Composable () -> Unit>()
                                        if (!bodyweight) values.add {
                                            val unit = units.weight.symbol
                                            val label = shortLabel("Súly ($unit)", "Weight ($unit)", "Gewicht ($unit)", "Greutate ($unit)")
                                            val tag = "journal_editor_weight_${e}_$s"
                                            if (units.weight == WeightUnit.KG) {
                                                JournalSetValueDropdown(set.weight, label, tag, !state.saving,
                                                    (0..40).map { (it * 2.5).let { n -> if (n % 1 == 0.0) n.toInt().toString() else n.toString() } },
                                                    customLabel) { editSet(e, s, set.copy(weight = it)) }
                                            } else {
                                                JournalMeasurementDropdown(set.weight, label, tag, !state.saving,
                                                    units.weight.toKilograms(1.0), (0..40).map { (it * 5).toString() }, customLabel) {
                                                    editSet(e, s, set.copy(weight = it))
                                                }
                                            }
                                        }
                                        if (bilateral) {
                                            values.add { JournalSetValueDropdown(set.left, shortLabel("Bal (mp)", "Left (s)", "Links (s)", "Stânga (s)"), "journal_editor_left_${e}_$s", !state.saving,
                                                (0..60).map(Int::toString), customLabel) { editSet(e, s, set.copy(left = it)) } }
                                            values.add { JournalSetValueDropdown(set.right, shortLabel("Jobb (mp)", "Right (s)", "Rechts (s)", "Dreapta (s)"), "journal_editor_right_${e}_$s", !state.saving,
                                                (0..60).map(Int::toString), customLabel) { editSet(e, s, set.copy(right = it)) } }
                                        } else values.add {
                                            JournalSetValueDropdown(set.reps, if (distance || type == "time" || SetEditorRules212.normalizeUnit(unit).startsWith("mp"))
                                                shortLabel("Idő (mp)", "Time (s)", "Zeit (s)", "Timp (s)") else shortLabel("Ism.", "Reps", "Wdh.", "Rep."), "journal_editor_reps_${e}_$s", !state.saving,
                                                (0..60).map(Int::toString), customLabel) { editSet(e, s, set.copy(reps = it)) }
                                        }
                                        if (distance) values.add {
                                            val unit = if (units.distance == DistanceUnit.KM) "m" else units.distance.symbol
                                            val label = shortLabel("Táv ($unit)", "Distance ($unit)", "Distanz ($unit)", "Distanță ($unit)")
                                            val tag = "journal_editor_distance_${e}_$s"
                                            if (units.distance == DistanceUnit.KM) {
                                                JournalSetValueDropdown(set.distance, label, tag, !state.saving,
                                                    (0..20).map(Int::toString), customLabel) { editSet(e, s, set.copy(distance = it)) }
                                            } else {
                                                JournalMeasurementDropdown(set.distance, label, tag, !state.saving,
                                                    units.distance.metersPerUnit, (0..20).map { (it / 2.0).toString() }, customLabel) {
                                                    editSet(e, s, set.copy(distance = it))
                                                }
                                            }
                                        }
                                        values.add { JournalSetValueDropdown(set.rir, "RIR", "journal_editor_rir_${e}_$s", !state.saving,
                                            listOf("") + (0..10).map(Int::toString), customLabel) { editSet(e, s, set.copy(rir = it)) } }
                                        val doneChip: @Composable () -> Unit = {
                                            JournalSetCompletionChip(
                                                completed = set.done, enabled = !state.saving,
                                                label = text.getString(R.string.journal_edit_done),
                                                tag = "journal_editor_done_${e}_$s",
                                                onChange = { editSet(e, s, set.copy(done = it)) }
                                            )
                                        }
                                        val removeSet: @Composable () -> Unit = {
                                            com.example.ui.components.TrainPilotDeleteIcon(
                                                onClick = { replaceExercise(e, exercise.copy(sets = exercise.sets.filterIndexed { i, _ -> i != s })) },
                                                enabled = !state.saving && exercise.sets.size > 1,
                                                tag = "journal_editor_remove_set_${e}_$s",
                                                description = text.getString(R.string.journal_edit_remove_set))
                                        }
                                        // The dense row gives the title a 34 dp column: the full
                                        // "1. sorozat" broke inside the word there, so the dense form
                                        // is the bare ordinal and never wraps.
                                        val setTitle: @Composable (Modifier, Boolean) -> Unit = { m, short ->
                                            Text(
                                                if (short) "${s + 1}."
                                                else text.getString(R.string.journal_edit_set_number, s + 1),
                                                modifier = m.testTag("journal_editor_set_title_${e}_$s"),
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 1,
                                                color = colors.accentText
                                            )
                                        }
                                        // Dense one-line set (title, values, done, remove) on normal phones;
                                        // narrow widths or large text keep the roomy two-part layout.
                                        BoxWithConstraints(Modifier.fillMaxWidth()) {
                                            val dense = maxWidth >= 320.dp && LocalDensity.current.fontScale <= 1.15f && values.size <= 3
                                            if (dense) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                setTitle(Modifier.width(34.dp), true)
                                                values.forEach { v -> Box(Modifier.weight(1f)) { v() } }
                                                doneChip(); removeSet()
                                            } else Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                                    setTitle(Modifier.weight(1f), false); doneChip(); removeSet()
                                                }
                                                JournalSetValueGrid(values)
                                            }
                                        }
                                    }
                            }
                                TrainPilotOutlinedButton(onClick = { replaceExercise(e, exercise.copy(sets = exercise.sets +
                                    NativeJournalEditor.Set(null, exercise.sets.lastOrNull()?.weight ?: "0", "", false))) },
                                    enabled = !state.saving && exercise.sets.size < 500,
                                    modifier = Modifier.fillMaxWidth().testTag("journal_editor_add_set_$e")) { Text(text.getString(R.string.journal_edit_add_set)) }
                                }
                                }
                            }
                        }
                        item {
                            TrainPilotOutlinedButton(onClick = { choosing = true }, enabled = !state.saving && draft.exercises.size < 200,
                                modifier = Modifier.fillMaxWidth().testTag("journal_editor_add_exercise")) { Text(text.getString(R.string.journal_edit_add_exercise)) }
                        }
                    }
                    if (!state.saving && (invalid || state.failed)) OperationFeedbackLine(
                        OperationFeedbackKind.FAILED,
                        text.getString(if (invalid) R.string.journal_edit_invalid else R.string.journal_edit_failed),
                        modifier = Modifier.testTag("journal_editor_error"), color = colors.dangerText
                    )
                    com.repforge.app.ui.theme.TrainPilotSaveButton(onClick = {
                        val start = Instant.parse(started)
                        val finish = Instant.parse(finished)
                        val duration = java.time.Duration.between(start, finish)
                        // Match the native editor's validation; the repository still revalidates.
                        if (duration.isNegative || duration.isZero || duration > java.time.Duration.ofHours(24) ||
                            finish.toEpochMilli() > System.currentTimeMillis() + 60_000L) invalid = true
                        else {
                            invalid = false
                            onSave(draft.copy(started = started, finished = finished))
                        }
                    }, enabled = !state.saving, shape = SoftShape(14.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("journal_editor_save")) {
                        if (state.saving) {
                            OperationFeedbackMark(OperationFeedbackKind.RUNNING)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(text.getString(if (state.saving) R.string.journal_edit_saving else R.string.journal_edit_save))
                    }
                    TextButton(onClick = { if (!savingNow) onCancel() }, enabled = !state.saving,
                        modifier = Modifier.fillMaxWidth().testTag("journal_editor_cancel_footer")) {
                        Text(text.getString(R.string.journal_cancel))
                    }
                }
        }
        // Child sheet is in the editor window's composition, preserving the original draft and
        // using the existing window-local frozen Liquid material rather than a new capture.
        picker?.let { target ->
            val start = target.startsWith("started")
            JournalDateTimeSheet(
                value = if (start) started else finished, zone = zone, language = language,
                chooseDate = target.endsWith("date"),
                onDismiss = { picker = null },
                onConfirm = { chosen ->
                    if (start) started = chosen else finished = chosen
                    invalid = false
                    picker = null
                })
        }
    }
    if (confirmDiscard && !savingNow) {
        fun tr(hu: String, en: String, de: String, ro: String) = when (language) {
            "en" -> I18nOverlay.en(en); "de" -> de; "ro" -> ro; else -> hu
        }
        AlertDialog(onDismissRequest = { confirmDiscard = false },
            modifier = Modifier.testTag("journal_editor_discard_confirmation"),
            containerColor = colors.card, titleContentColor = colors.text, textContentColor = colors.muted,
            title = { Text(tr("Elveted a módosításokat?", "Discard changes?", "Änderungen verwerfen?", "Renunți la modificări?")) },
            text = { Text(tr("A nem mentett módosítások elvesznek.", "Unsaved changes will be lost.",
                "Ungespeicherte Änderungen gehen verloren.", "Modificările nesalvate se vor pierde.")) },
            confirmButton = {
                com.repforge.app.ui.theme.TrainPilotNegativeButton(onClick = { confirmDiscard = false; onCancel() },
                    modifier = Modifier.testTag("journal_editor_discard_confirm")) {
                    Text(tr("Elvetés", "Discard", "Verwerfen", "Renunță"))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDiscard = false }, modifier = Modifier.testTag("journal_editor_discard_keep")) {
                    Text(tr("Szerkesztés folytatása", "Keep editing", "Weiter bearbeiten", "Continuă editarea"))
                }
            })
    }
}

/** Three compact controls fit normal phones; larger text and narrow widths wrap safely. */
@Composable
private fun JournalSetValueGrid(values: List<@Composable () -> Unit>) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = if (maxWidth >= 270.dp && fontScale <= 1.3f) 3 else if (maxWidth >= 190.dp && fontScale <= 1.5f) 2 else 1
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            values.chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    row.forEach { value -> Box(Modifier.weight(1f)) { value() } }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
internal fun journalEditorFieldColors(): TextFieldColors {
    val colors = LocalTrainPilotColors.current
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = colors.text, unfocusedTextColor = colors.text,
        focusedContainerColor = colors.card, unfocusedContainerColor = colors.card,
        focusedBorderColor = colors.selectedBorder, unfocusedBorderColor = colors.line.copy(alpha = 0.4f),
        focusedLabelColor = colors.accentText, unfocusedLabelColor = colors.muted,
        cursorColor = colors.accent)
}


@Composable
private fun JournalSetCompletionChip(
    completed: Boolean, enabled: Boolean, label: String, tag: String, onChange: (Boolean) -> Unit
) {
    val palette = LocalTrainPilotPalette.current
    val shape = SoftShape(12.dp)
    val color = (if (completed) palette.textPrimary else palette.textSecondary)
        .copy(alpha = if (enabled) 1f else .56f)
    Box(
        Modifier.heightIn(min = 48.dp).widthIn(min = 48.dp)
            .toggleable(completed, enabled = enabled, role = Role.Checkbox, onValueChange = onChange)
            .semantics { contentDescription = label }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            Modifier.background(
                if (completed) palette.glassStateTile(palette.primary, palette.primary.copy(alpha = .16f))
                else Color.Transparent, shape
            ).border(1.dp, if (completed) palette.primary.copy(alpha = .62f) else palette.cardBorder.copy(alpha = .5f), shape)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(if (completed) Icons.Default.Check else Icons.Default.CheckBoxOutlineBlank,
                contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        }
    }
}
