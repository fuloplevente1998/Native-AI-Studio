package com.repforge.app.ui.workout

import com.example.ui.components.trainPilotAnimatedExpansion
import com.example.ui.components.TrainPilotCheckbox
import com.repforge.app.ui.theme.TrainPilotGlassPrimaryButton
import com.repforge.app.ui.theme.TrainPilotOutlinedButton
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import com.repforge.app.ui.theme.TrainPilotTextButton as TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repforge.app.R
import com.repforge.app.ui.text.nativeResources
import com.repforge.app.ui.theme.LocalTrainPilotColors

private fun measuredTime(seconds: Long?): String = seconds?.let {
    "${it / 60}:${(it % 60).toString().padStart(2, '0')}"
} ?: "—"

@Composable
internal fun IntervalOptions(
    state: ActiveWorkoutUiState,
    exercise: ActiveExerciseUiModel,
    active: Boolean,
    language: String,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onSave: (String, String, String, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onSkip: () -> Unit
) {
    val colors = LocalTrainPilotColors.current
    val context = LocalContext.current
    val text = remember(context, language) { com.repforge.app.ui.text.nativeResources(context, language) }
    val identity = "${state.workoutId}:${state.generation}:${exercise.sets.firstOrNull()?.setId}"
    var work by remember(identity, state.intervalWork) { mutableStateOf(state.intervalWork.toString()) }
    var rest by remember(identity, state.intervalRest) { mutableStateOf(state.intervalRest.toString()) }
    var rounds by remember(identity, state.intervalRounds) { mutableStateOf(state.intervalRounds.toString()) }
    var sound by remember(identity, state.intervalSound) { mutableStateOf(state.intervalSound) }
    var vibration by remember(identity, state.intervalVibration) { mutableStateOf(state.intervalVibration) }
    var advance by remember(identity, state.intervalAutoAdvance) { mutableStateOf(state.intervalAutoAdvance) }
    var global by remember(identity) { mutableStateOf(false) }
    val singleTimed = exercise.isTimed && !exercise.isBilateral
    val editable = state.timerOwner == "phone" && !state.isTransferPending && !state.isFinishing && !state.intervalSaving
    val saved = work == state.intervalWork.toString() && rest == state.intervalRest.toString() && rounds == state.intervalRounds.toString() &&
        sound == state.intervalSound && vibration == state.intervalVibration && advance == state.intervalAutoAdvance
    Column(Modifier.fillMaxWidth().trainPilotAnimatedExpansion().padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        TrainPilotOutlinedButton(onClick = onToggleExpanded, modifier = Modifier.fillMaxWidth().testTag("interval_options")) {
            Text(text.getString(com.repforge.app.R.string.interval_title) +
                (if (active) " · ${measuredTime(state.timerRemainingSec.toLong())}" else "") + (if (expanded) " ▴" else " ▾"), color = colors.accentText)
        }
        if (expanded) {
            Text(text.getString(com.repforge.app.R.string.interval_scope), color = colors.muted, fontSize = 12.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (singleTimed) com.example.ui.components.TrainPilotTextField(value = work, onValueChange = { work = it }, label = { Text(text.getString(com.repforge.app.R.string.interval_work)) },
                    modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), enabled = editable)
                com.example.ui.components.TrainPilotTextField(value = rest, onValueChange = { rest = it }, label = { Text(text.getString(com.repforge.app.R.string.interval_rest)) },
                    modifier = Modifier.weight(1f).testTag("interval_rest"), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), enabled = editable)
                if (singleTimed) com.example.ui.components.TrainPilotTextField(value = rounds, onValueChange = { rounds = it }, label = { Text(text.getString(com.repforge.app.R.string.interval_rounds)) },
                    modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), enabled = editable)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TrainPilotCheckbox(checked = sound, onCheckedChange = { sound = it }, enabled = editable)
                Text(text.getString(com.repforge.app.R.string.interval_sound), color = colors.text, modifier = Modifier.weight(1f))
                TrainPilotCheckbox(checked = vibration, onCheckedChange = { vibration = it }, enabled = editable)
                Text(text.getString(com.repforge.app.R.string.interval_vibration), color = colors.text, modifier = Modifier.weight(1f))
            }
            if (singleTimed) Row(verticalAlignment = Alignment.CenterVertically) {
                TrainPilotCheckbox(checked = advance, onCheckedChange = { advance = it }, enabled = editable,
                    modifier = Modifier.testTag("interval_auto_advance"))
                Text(text.getString(com.repforge.app.R.string.interval_auto_advance), color = colors.text)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TrainPilotCheckbox(checked = global, onCheckedChange = { global = it }, enabled = editable,
                    modifier = Modifier.testTag("interval_global"))
                Text(text.getString(com.repforge.app.R.string.interval_global), color = colors.text)
            }
            com.repforge.app.ui.theme.TrainPilotSaveButton(onClick = { onSave(work, rest, rounds, sound, vibration, advance, global) },
                enabled = editable && (!saved || global), modifier = Modifier.fillMaxWidth().testTag("interval_save")) {
                Text(text.getString(com.repforge.app.R.string.interval_save), color = androidx.compose.material3.LocalContentColor.current)
            }
            if (active) {
                Text(text.getString(com.repforge.app.R.string.interval_round_status, state.timerRound, state.timerRounds), color = colors.muted, fontSize = 12.sp)
                if (state.timerPhase == "rest") TextButton(onClick = onSkip, enabled = editable && state.timerRunning && !state.isPaused) {
                    Text(text.getString(com.repforge.app.R.string.interval_skip_rest), color = colors.accentText)
                }
                com.repforge.app.ui.theme.TrainPilotNegativeButton(onClick = onStop, enabled = editable, modifier = Modifier.fillMaxWidth()) {
                    Text(text.getString(com.repforge.app.R.string.interval_stop))
                }
            } else if (singleTimed && exercise.sets.any { !it.isCompleted }) {
                Text(text.getString(if (advance) com.repforge.app.R.string.interval_auto_note else com.repforge.app.R.string.interval_manual_note),
                    color = colors.muted, fontSize = 12.sp)
                TrainPilotGlassPrimaryButton(onClick = onStart, enabled = editable && saved && !state.isPaused && !state.stopwatchRunning && !state.isGpsActive,
                    modifier = Modifier.fillMaxWidth().testTag("interval_start")) {
                    Text(text.getString(com.repforge.app.R.string.interval_start))
                }
            }
        }
    }
}
