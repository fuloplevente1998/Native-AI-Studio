package com.example.ui.components

import com.repforge.app.localization.I18nOverlay
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight
import com.repforge.app.ui.theme.TrainPilotGlassPrimaryButton
import com.repforge.app.ui.theme.TrainPilotOutlinedButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.viewmodel.TrainPilotUiState
import com.repforge.app.ActiveWorkoutStore
import com.repforge.app.StudioWorkoutFeedback
import com.repforge.app.StudioWorkoutSessionPresentation
import kotlinx.coroutines.delay
import java.time.Instant

private fun feedbackWord(state: TrainPilotUiState, hu: String, en: String, de: String, ro: String) =
    when (state.language.name) { "EN" -> I18nOverlay.en(en); "DE" -> de; "RO" -> ro; else -> hu }

@Composable
internal fun StudioActiveWorkoutSessionInfo(state: TrainPilotUiState) {
    val frame by ActiveWorkoutStore.snapshotFlow.collectAsState()
    val current = frame?.takeIf { it.optBoolean("active") && it.optString("workoutId") == state.activeWorkoutId &&
        it.optLong("generation") == state.activeWorkoutGeneration }
    val snapshot = current ?: return
    val rawDay = StudioWorkoutSessionPresentation.dayLabel(snapshot)
        ?: state.activeWorkoutTitleHu.substringAfter("•", "").trim().takeIf { it.isNotBlank() }
        ?: return
    val formattedDay = if (rawDay.length == 1 && rawDay[0].isLetter()) {
        feedbackWord(state, "${rawDay.uppercase()} nap", "Day ${rawDay.uppercase()}", "Tag ${rawDay.uppercase()}", "Ziua ${rawDay.uppercase()}")
    } else rawDay
    val palette = LocalTrainPilotPalette.current
    // 2775: plain text (the badge had no function): "A nap · 2 / 4 sorozat kész".
    val total = state.activeSets.size
    val done = state.activeSets.count { it.completed }
    Row(modifier = Modifier.testTag("active_workout_day_between_header_and_exercises"),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Text(formattedDay, style = MaterialTheme.typography.labelLarge,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = palette.primary,
            modifier = Modifier.testTag("active_workout_day"))
        if (total > 0) Text(" · " + feedbackWord(state, "$done / $total sorozat kész", "$done / $total sets done",
            "$done / $total Sätze fertig", "$done / $total serii gata"),
            style = MaterialTheme.typography.labelLarge, color = palette.textSecondary,
            modifier = Modifier.testTag("active_workout_set_progress"))
    }
}


@Composable
internal fun StudioActiveWorkoutHeaderSequence(
    state: TrainPilotUiState,
    header: @Composable () -> Unit,
    exerciseSequence: @Composable () -> Unit,
    /** 2774: e.g. the compact Coach chip, placed in the free space right of the day badge. */
    sessionTrailing: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = Modifier.fillMaxWidth().testTag("active_workout_header_sequence"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(Modifier.testTag("active_workout_large_header")) { header() }
        if (sessionTrailing == null) StudioActiveWorkoutSessionInfo(state)
        else Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) { StudioActiveWorkoutSessionInfo(state) }
            sessionTrailing()
        }
        Box(Modifier.testTag("active_workout_exercise_sequence_slot")) { exerciseSequence() }
    }
}


@Composable
internal fun StudioActiveExerciseFeedback(state: TrainPilotUiState,
    onEffort: (String, Int) -> Unit, onNote: (String, String) -> Unit,
    modifier: Modifier = Modifier) {
    val exercise = state.activeWorkoutExercises.getOrNull(state.activeExerciseIndex) ?: return
    val same = state.exerciseFeedbackWorkoutId == state.activeWorkoutId
    WorkoutFeedbackPopup(
        exerciseName = exercise.localizedName(state.language),
        effort = if (same) StudioWorkoutFeedback.efforts.getOrNull(state.exerciseFeedbackChoices[exercise.id] ?: -1) else null,
        note = if (same) state.exerciseFeedbackNotes[exercise.id].orEmpty() else "",
        language = state.language.name.lowercase(),
        onEffort = { onEffort(exercise.id, StudioWorkoutFeedback.efforts.indexOf(it)) },
        onNote = { onNote(exercise.id, it) }, enabled = state.isWorkoutSessionActive && !state.isSavingWorkout,
        tag = "active_feedback_${state.activeWorkoutId}_${exercise.id}", modifier = modifier)
}

private const val FEEDBACK_AUTO_NEXT_SECONDS = 3

private enum class FeedbackPrompt { EDIT, PAIN }

internal class ActiveFeedbackActions(
    val onNext: () -> Unit = {},
    val editor: @Composable () -> Unit = {}
)

private fun TrainPilotUiState.canFinishForPain() =
    isWorkoutSessionActive && activeWorkoutId.isNotBlank() && phoneControlsWorkout &&
        !watchControlPending && !isSavingWorkout && !finishWorkoutRequest

/** Recheck the live VM before navigating. A handoff can arrive before Compose redraws. */
internal fun TrainPilotUiState.matchesPainPrompt(shown: TrainPilotUiState): Boolean {
    val id = activeWorkoutExercises.getOrNull(activeExerciseIndex)?.id ?: return false
    return canFinishForPain() && shown.canFinishForPain() && activeWorkoutId == shown.activeWorkoutId &&
        activeWorkoutGeneration == shown.activeWorkoutGeneration && currentSubScreen == shown.currentSubScreen &&
        activeExerciseIndex == shown.activeExerciseIndex && shown.activeWorkoutExercises.getOrNull(activeExerciseIndex)?.id == id &&
        exerciseFeedbackWorkoutId == activeWorkoutId &&
        StudioWorkoutFeedback.efforts.getOrNull(exerciseFeedbackChoices[id] ?: -1) == "pain"
}

/** The dialog belongs to this exact session/selection; a remote selection dismisses it. */
@Composable
internal fun rememberActiveFeedback(state: TrainPilotUiState, onNext: () -> Unit,
    onEffort: (String, Int) -> Unit, onNote: (String, String) -> Unit,
    onFinish: (TrainPilotUiState) -> Unit): ActiveFeedbackActions {
    val exerciseId = state.activeWorkoutExercises.getOrNull(state.activeExerciseIndex)?.id
    val canFinish = state.canFinishForPain()
    var prompt by remember(state.activeWorkoutId, state.activeWorkoutGeneration, state.activeExerciseIndex,
        exerciseId, state.currentSubScreen, canFinish) { mutableStateOf<FeedbackPrompt?>(null) }
    val pending = prompt == FeedbackPrompt.EDIT
    // Tapping a level stores it, then moves on after a short grace so the choice can still be changed;
    // typing a note or clearing the answer cancels the countdown (the button still moves on at once).
    var secondsLeft by remember { mutableIntStateOf(0) }
    val goNext by rememberUpdatedState {
        if (prompt == FeedbackPrompt.EDIT) { prompt = null; onNext() }
    }
    val storedChoice = if (state.exerciseFeedbackWorkoutId == state.activeWorkoutId && exerciseId != null)
        state.exerciseFeedbackChoices[exerciseId] else null
    val reportEffort: (String, Int) -> Unit = { id, index ->
        if (id == exerciseId && prompt != FeedbackPrompt.PAIN) {
            onEffort(id, index)
            if (StudioWorkoutFeedback.efforts.getOrNull(index) == "pain") {
                // Invalidate any countdown synchronously, including one on its last frame.
                prompt = if (canFinish && storedChoice != index) FeedbackPrompt.PAIN else null
            }
        }
    }
    val noteBlank = exerciseId == null || state.exerciseFeedbackNotes[exerciseId].orEmpty().isBlank()
    LaunchedEffect(pending, storedChoice, noteBlank, state.isSavingWorkout) {
        secondsLeft = 0
        val level = storedChoice?.let { StudioWorkoutFeedback.efforts.getOrNull(it) }
        if (pending && level != null && level != "pain" && noteBlank && !state.isSavingWorkout) {
            for (s in FEEDBACK_AUTO_NEXT_SECONDS downTo 1) { secondsLeft = s; delay(1000) }
            secondsLeft = 0
            goNext()
        }
    }
    val closeEditor: () -> Unit = { if (prompt == FeedbackPrompt.EDIT) prompt = null }
    if (pending) TrainPilotAlertDialog(onDismissRequest = closeEditor,
        modifier = Modifier.testTag("active_feedback_prompt"),
        workoutEditor = true,
        title = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text(feedbackWord(state, "Gyakorlat visszajelzés", "Exercise feedback", "Übungsfeedback", "Feedback exercițiu"),
                    modifier = Modifier.weight(1f), fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                if (LocalTrainPilotPalette.current.isLiquidGlass) {
                    TrainPilotRedCloseButton(onClick = closeEditor, testTag = "active_feedback_close")
                } else IconButton(onClick = closeEditor, modifier = Modifier.testTag("active_feedback_close")) {
                    Icon(Icons.Default.Close, feedbackWord(state, "Bezárás", "Close", "Schließen", "Închide"),
                        tint = LocalTrainPilotPalette.current.textSecondary)
                }
            }
        },
        text = {
            StudioActiveExerciseFeedback(state, reportEffort, onNote,
                modifier = Modifier.verticalScroll(rememberScrollState()))
        },
        confirmButton = { WorkoutFeedbackAction(
            text = feedbackWord(state, "Tovább", "Continue", "Weiter", "Continuă") +
                if (secondsLeft > 0) " · $secondsLeft" else "",
            primary = true, enabled = !state.isSavingWorkout,
            modifier = Modifier.testTag("active_feedback_next"),
            onClick = goNext) },
        dismissButton = { WorkoutFeedbackAction(
            text = feedbackWord(state, "Kihagyás", "Skip", "Überspringen", "Omite"),
            primary = false, enabled = !state.isSavingWorkout,
            modifier = Modifier.testTag("active_feedback_skip"),
            onClick = goNext) })
    if (prompt == FeedbackPrompt.PAIN) PainStopPrompt(state,
        onReturn = { prompt = null },
        onFinish = {
            if (prompt == FeedbackPrompt.PAIN) {
                prompt = null
                onFinish(state)
            }
        })
    return ActiveFeedbackActions(editor = {
        StudioActiveExerciseFeedback(state, reportEffort, onNote)
    }, onNext = {
        if (canFinish && prompt == null && exerciseId != null) {
            val answered = state.exerciseFeedbackWorkoutId == state.activeWorkoutId &&
                (StudioWorkoutFeedback.efforts.getOrNull(state.exerciseFeedbackChoices[exerciseId] ?: -1) != null ||
                    state.exerciseFeedbackNotes[exerciseId].orEmpty().isNotBlank())
            if (answered) onNext() else prompt = FeedbackPrompt.EDIT
        }
    })
}

@Composable
private fun PainStopPrompt(state: TrainPilotUiState, onReturn: () -> Unit, onFinish: () -> Unit) {
    val palette = LocalTrainPilotPalette.current
    val button = Modifier.fillMaxWidth().heightIn(min = 48.dp)
    TrainPilotAlertDialog(
        onDismissRequest = onReturn,
        modifier = Modifier.testTag("active_pain_prompt"),
        workoutEditor = true,
        confirmButton = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.WarningAmber, contentDescription = null,
                        tint = workoutFeedbackPaint(palette, "pain", true).border.copy(alpha = 1f))
                    Text(feedbackWord(state, "Fájdalmat jeleztél", "You reported pain", "Du hast Schmerzen gemeldet", "Ai semnalat durere"),
                        color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                }
                Text(feedbackWord(state, "Befejezed az edzést?", "End your workout?", "Training beenden?", "Închei antrenamentul?"),
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                Text(feedbackWord(state,
                    "Az összegzésben átnézheted és elmentheted az eddigieket. A fájdalomjelzésed megmarad.",
                    "You can review and save your progress in the summary. Your pain report will be kept.",
                    "In der Übersicht kannst du dein bisheriges Training prüfen und speichern. Deine Schmerzmeldung bleibt erhalten.",
                    "În rezumat poți verifica și salva ce ai făcut până acum. Semnalarea durerii se păstrează."),
                    style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                TrainPilotGlassPrimaryButton(onClick = onFinish, shape = RoundedCornerShape(50),
                    modifier = button.testTag("active_pain_finish")) {
                    Text(feedbackWord(state, "Befejezés és összegzés", "Finish and review", "Beenden und prüfen", "Încheie și verifică"),
                        fontWeight = FontWeight.Bold)
                }
                TrainPilotOutlinedButton(onClick = onReturn, shape = RoundedCornerShape(50),
                    modifier = button.testTag("active_pain_return")) {
                    Text(feedbackWord(state, "Vissza a gyakorlathoz", "Back to exercise", "Zurück zur Übung", "Înapoi la exercițiu"),
                        color = palette.textPrimary)
                }
            }
        })
}
