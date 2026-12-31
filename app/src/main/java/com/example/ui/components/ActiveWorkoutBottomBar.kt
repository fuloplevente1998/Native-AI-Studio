package com.example.ui.components

import com.repforge.app.localization.I18nOverlay
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.GlassMaterialRole
import com.example.ui.theme.liquidWindowMaterial
import com.example.ui.viewmodel.TrainPilotUiState
import com.repforge.app.ui.theme.TrainPilotActionAppearance
import com.repforge.app.ui.theme.TrainPilotGlassPrimaryButton
import com.repforge.app.ui.theme.TrainPilotOutlinedButton

private fun bb(lang: AppLanguage, hu: String, en: String, de: String, ro: String) = when (lang) {
    AppLanguage.HU -> hu; AppLanguage.EN -> I18nOverlay.en(en); AppLanguage.DE -> de; AppLanguage.RO -> ro
}

/**
 * Watch handover flow (FIXES_watch_handover_buttons #6): the watch owns the workout (or a phone return still awaits
 * installation) and no transfer is pending. Phone Continue/Finish/Pause stay visibly disabled and the only offered
 * action is the existing take-back entry point (`toggleWatchControlMode`, the same as the handover bar). No chaining:
 * after the ACK the workout is paused and needs an explicit Continue (#193 rule), so nothing runs automatically.
 */
internal fun workoutNeedsPhoneTakeBack(state: TrainPilotUiState): Boolean =
    state.isWorkoutSessionActive && !state.phoneControlsWorkout && !state.watchControlPending && !state.isSavingWorkout

internal fun workoutTakeBackLabel(lang: AppLanguage): String =
    bb(lang, "Edzés visszavétele", "Take back workout", "Training zurückholen", "Preia antrenamentul")

/**
 * Active workout bottom bar (2772, option B): ‹ Previous · ⏹ Finish · Next ›.
 * Finish opens a small sheet: save & finish (summary) / discard (confirmed) / keep training.
 * Next carries no exercise name (the strip above shows it); on the last exercise it reads "Save ›".
 */
@Composable
fun ActiveWorkoutBottomBar(
    language: AppLanguage,
    enabled: Boolean,
    hasNext: Boolean,
    completedSets: Int,
    totalSets: Int,
    elapsedLabel: String,
    tagPrefix: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onFinish: () -> Unit,
    onDiscard: () -> Unit,
    /** Non-null only while [workoutNeedsPhoneTakeBack]: shows the explicit take-back above the disabled row. */
    onTakeBack: (() -> Unit)? = null,
    /** Non-null only while [workoutNeedsPhoneResume]: the explicit Continue above the row; it disappears once resumed. */
    onResume: (() -> Unit)? = null,
    /** Értesítés „Leállítás”: egyszer megnyitja a befejezés megerősítő lapot. */
    openFinishRequest: Boolean = false,
    onFinishRequestConsumed: () -> Unit = {},
    handover: (@Composable () -> Unit)? = null
) {
    val palette = LocalTrainPilotPalette.current
    var showFinish by rememberSaveable { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(openFinishRequest) {
        if (openFinishRequest) { showFinish = true; onFinishRequestConsumed() }
    }
    if (onResume != null) com.repforge.app.ui.theme.TrainPilotGlassPrimaryButton(
        onClick = onResume, shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("${tagPrefix}_resume_btn")
    ) { Text(bb(language, "Folytatás ▶", "Continue ▶", "Weiter ▶", "Continuă ▶"), fontWeight = FontWeight.Bold, maxLines = 1) }
    if (onTakeBack != null) com.repforge.app.ui.theme.TrainPilotGlassPrimaryButton(
        onClick = onTakeBack, shape = SoftShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("${tagPrefix}_take_back_btn")
    ) { Text(workoutTakeBackLabel(language), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) }
    val previousLabel = bb(language, "‹ Előző", "‹ Previous", "‹ Zurück", "‹ Anterior")
    val finishLabel = bb(language, "Befejezés", "Finish", "Beenden", "Finalizare")
    val nextLabel = bb(language, "Következő ›", "Next ›", "Weiter ›", "Următorul ›")
    val saveLabel = bb(language, "Mentés ›", "Save ›", "Speichern ›", "Salvează ›")
    val style = MaterialTheme.typography.labelLarge
    val previous: @Composable (Modifier) -> Unit = { slot ->
        TrainPilotOutlinedButton(
            onClick = onPrevious, enabled = enabled,
            colors = WorkoutControlAppearance.secondaryColors(), border = WorkoutControlAppearance.secondaryBorder(),
            shape = SoftShape(16.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = slot.heightIn(min = 48.dp).testTag("${tagPrefix}_prev_exercise_btn")
        ) { Text(previousLabel, style = style, fontWeight = FontWeight.SemiBold) }
    }
    val finish: @Composable (Modifier) -> Unit = { slot ->
        TrainPilotOutlinedButton(
            onClick = { showFinish = true }, enabled = enabled,
            colors = WorkoutControlAppearance.secondaryColors(), border = WorkoutControlAppearance.secondaryBorder(),
            shape = SoftShape(16.dp), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
            modifier = slot.heightIn(min = 48.dp).testTag("${tagPrefix}_finish_menu_btn")
        ) {
            androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.Stop, contentDescription = null,
                tint = palette.primary, modifier = Modifier.size(18.dp).testTag("${tagPrefix}_finish_icon"))
            androidx.compose.foundation.layout.Spacer(Modifier.width(4.dp))
            Text(finishLabel, style = style, fontWeight = FontWeight.SemiBold)
        }
    }
    val next: @Composable (Modifier) -> Unit = { slot ->
        TrainPilotGlassPrimaryButton(
            onClick = onNext, enabled = enabled, shape = SoftShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = slot.heightIn(min = 48.dp).testTag("${tagPrefix}_next_exercise_btn")
        ) { Text(if (hasNext) nextLabel else saveLabel, style = style, fontWeight = FontWeight.Bold) }
    }
    // Reserve both next and save so navigating to the last exercise never shifts the controls.
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val density = androidx.compose.ui.platform.LocalDensity.current
        fun labelWidth(text: String, weight: FontWeight) = with(density) {
            measurer.measure(text, style = style.copy(fontWeight = weight), softWrap = false).size.width.toDp()
        }
        val left = labelWidth(previousLabel, FontWeight.SemiBold) + 24.dp
        val middle = labelWidth(finishLabel, FontWeight.SemiBold) + 42.dp
        val right = maxOf(labelWidth(nextLabel, FontWeight.Bold), labelWidth(saveLabel, FontWeight.Bold)) + 24.dp
        val inline = left + middle + right + 16.dp <= maxWidth
        val stackNavigation = left + right + 8.dp > maxWidth
        // Fit all controls in one row when both the measured labels and the device
        // controls fit. Large text can wrap within the same bottom surface.
        val handoverWidth = (maxWidth - left - middle - right - 28.dp).coerceIn(0.dp, 278.dp)
        val combinedRow = handover != null && handoverWidth >= 224.dp
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (handover != null && !combinedRow) handover()
            if (!inline) finish(Modifier.fillMaxWidth())
            if (stackNavigation) {
                previous(Modifier.fillMaxWidth())
                next(Modifier.fillMaxWidth())
            } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                if (combinedRow && handover != null) {
                    Box(Modifier.width(handoverWidth)) { handover() }
                    androidx.compose.material3.VerticalDivider(Modifier.size(1.dp, 36.dp), color = palette.cardBorder)
                }
                previous(Modifier.weight(left.value))
                if (inline) finish(Modifier.weight(middle.value))
                next(Modifier.weight(right.value))
            }
        }
    }
    if (showFinish) WorkoutFinishSheet(language, enabled, completedSets, totalSets, elapsedLabel, tagPrefix,
        onFinish = onFinish, onDiscard = onDiscard, onDismiss = { showFinish = false })
}


/** Shared finish sheet: save & finish (summary) / discard after confirmation / keep training. */
@Composable
fun WorkoutFinishSheet(
    language: AppLanguage,
    enabled: Boolean,
    completedSets: Int,
    totalSets: Int,
    elapsedLabel: String,
    tagPrefix: String,
    onFinish: () -> Unit,
    onDiscard: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalTrainPilotPalette.current
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    TrainPilotScreenSheet(onDismiss = onDismiss, testTag = "${tagPrefix}_finish_sheet") {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            com.example.ui.components.TrainPilotSheetTitleFrame {
                Text(bb(language, "Edzés befejezése", "Finish workout", "Training beenden", "Finalizare antrenament"),
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.textPrimary)
            }
            Text((if (elapsedLabel.isBlank()) "" else "$elapsedLabel · ") + bb(language, "$completedSets / $totalSets sorozat kész", "$completedSets / $totalSets sets done",
                "$completedSets / $totalSets Sätze erledigt", "$completedSets / $totalSets serii gata"),
                style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
            com.repforge.app.ui.theme.TrainPilotSaveButton(
                onClick = { onDismiss(); onFinish() }, enabled = enabled,
                modifier = Modifier.fillMaxWidth().testTag("${tagPrefix}_finish_save")
            ) { Text(bb(language, "✓ Mentés és befejezés", "✓ Save and finish", "✓ Speichern und beenden", "✓ Salvează și încheie"), fontWeight = FontWeight.Bold) }
            com.repforge.app.ui.theme.TrainPilotActionButton(positive = false,
                onClick = { confirmDiscard = true }, enabled = enabled,
                modifier = Modifier.fillMaxWidth().testTag("${tagPrefix}_finish_discard")
            ) { Text(bb(language, "✕ Elvetés", "✕ Discard", "✕ Verwerfen", "✕ Renunță"), fontWeight = FontWeight.Bold) }
            // Cover the dock behind the sheet using the opaque Liquid control material.
            val continueShape = SoftShape(20.dp)
            TrainPilotOutlinedButton(onClick = onDismiss, shape = if (palette.isLiquidGlass) continueShape else ButtonDefaults.outlinedShape,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("${tagPrefix}_finish_continue")
                    .liquidWindowMaterial(palette, continueShape, GlassMaterialRole.Button),
                colors = if (palette.isLiquidGlass) ButtonDefaults.outlinedButtonColors(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent, contentColor = palette.textPrimary)
                else ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            ) { Text(bb(language, "Folytatom az edzést", "Keep training", "Weiter trainieren", "Continui antrenamentul")) }
        }
    }
    if (confirmDiscard) TrainPilotAlertDialog(
        onDismissRequest = { confirmDiscard = false },
        title = { Text(bb(language, "Edzés elvetése?", "Discard workout?", "Training verwerfen?", "Renunți la antrenament?")) },
        text = { Text(bb(language, "A mostani edzés nem kerül mentésre. Nem visszavonható.", "This workout will not be saved. This cannot be undone.",
            "Dieses Training wird nicht gespeichert. Das kann nicht rückgängig gemacht werden.", "Antrenamentul nu va fi salvat. Nu se poate anula.")) },
        confirmButton = {
            com.repforge.app.ui.theme.TrainPilotActionButton(positive = false,
                onClick = { confirmDiscard = false; onDismiss(); onDiscard() },
                modifier = Modifier.testTag("${tagPrefix}_discard_confirm")
            ) { Text(bb(language, "Elvetés", "Discard", "Verwerfen", "Renunță"), fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TrainPilotOutlinedButton(onClick = { confirmDiscard = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(bb(language, "Mégse", "Cancel", "Abbrechen", "Anulează"))
            }
        }
    )
}

/**
 * 2776 (A): the sticky workout dock stands apart from the set cards: theme background (darker than
 * the cards), a thin theme-coloured top line, a shadow, and the list fading out just above it.
 */
internal fun Modifier.activeWorkoutDockFrame(
    background: androidx.compose.ui.graphics.Color,
    accent: androidx.compose.ui.graphics.Color,
    corner: androidx.compose.ui.unit.Dp = 20.dp,
    /** 2810/3: Liquid Glass dock = glass bar (own soft shadow and rim); no opaque fade band or elevation. */
    glass: Boolean = false
): Modifier {
    val shape = RoundedCornerShape(corner)
    return this
        .then(if (glass) Modifier else Modifier.drawBehind {
            val fade = 18.dp.toPx()
            drawRect(
                brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(background.copy(alpha = 0f), background), startY = -fade, endY = 0f),
                topLeft = androidx.compose.ui.geometry.Offset(0f, -fade),
                size = androidx.compose.ui.geometry.Size(size.width, fade))
        }.shadow(10.dp, shape, clip = false))
        .drawWithContent {
            drawContent()
            // FIXES 198: Liquid lifts the accent to near-white, so the line cut the dock as a hard white bar.
            // The glass dock keeps its own soft rim; flat themes keep the theme-coloured top line.
            if (!glass) {
                val r = corner.toPx()
                drawLine(accent, androidx.compose.ui.geometry.Offset(r, 1.dp.toPx()),
                    androidx.compose.ui.geometry.Offset(size.width - r, 1.dp.toPx()), strokeWidth = 2.dp.toPx())
            }
        }
        .testTag("active_workout_dock")
}
