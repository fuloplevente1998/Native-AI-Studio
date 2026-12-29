package com.example.ui.components

import com.repforge.shared.WeightUnit
import com.repforge.app.localization.I18nOverlay
import com.example.ui.theme.liquidDropMaterial
import com.example.ui.theme.GlassMaterialRole
import com.example.ui.theme.trainPilotGlassMaterial
import com.example.ui.theme.glassCardFill
import com.example.ui.theme.glassTile
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import com.repforge.app.ui.theme.contentSafeShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppLanguage
import com.example.model.ExerciseItem
import com.example.model.ExerciseSetItem
import com.example.model.LoggedWorkoutEntry
import com.example.ui.theme.LocalTrainPilotPalette
import com.repforge.app.ui.theme.trainPilotBorder
import com.repforge.app.ui.theme.trainPilotClickable
import com.example.ui.viewmodel.TrainPilotUiState
import java.text.NumberFormat
import java.util.Locale

private fun topTr(lang: AppLanguage, hu: String, en: String, de: String, ro: String) = when (lang) {
    AppLanguage.HU -> hu; AppLanguage.EN -> I18nOverlay.en(en); AppLanguage.DE -> de; AppLanguage.RO -> ro
}

/**
 * 2775: one header for every active measurement screen (strength, timed, bilateral):
 * "Workout • n / N exercises", day badge + compact Coach chip, horizontal exercise strip.
 */
@Composable
internal fun StudioActiveWorkoutTop(
    uiState: TrainPilotUiState,
    exercises: List<ExerciseItem>,
    currentIndex: Int,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onSwitchExercise: (ExerciseItem) -> Unit
) {
    val lang = uiState.language
    val title = LoggedWorkoutEntry(id = "", titleHu = uiState.activeWorkoutTitleHu)
        .localizedTitle(lang, uiState.programs, uiState.exercises)
    val total = exercises.size.coerceAtLeast(1)
    val position = currentIndex.coerceIn(0, total - 1) + 1
    StudioActiveWorkoutHeaderSequence(
        state = uiState,
        header = {
            SubScreenTopBar(
                title = topTr(lang, "$title • $position / $total gyakorlat", "$title • $position / $total exercises",
                    "$title • $position / $total Übungen", "$title • $position / $total exerciții"),
                onBack = onBack,
                onOpenSettings = onOpenSettings
                // 2775: no health heart here; it stays on the summary and the outdoor screen.
            )
        },
        exerciseSequence = {
            StudioExerciseSequenceStrip(state = uiState, exercises = exercises,
                currentIndex = currentIndex.coerceIn(0, total - 1), onSelect = onSwitchExercise)
        }
    )
}

/** m30: one soft frame holds the workout title, exercise strip, exercise name and tools together. */
@Composable
internal fun Modifier.activeWorkoutFrame(): Modifier {
    val palette = LocalTrainPilotPalette.current
    val shape = SoftShape(26.dp)
    return this.fillMaxWidth()
        .background(palette.glassTile(palette.surface), shape)
        .trainPilotGlassMaterial(palette, shape, GlassMaterialRole.Tile) // Liquid: visible rim like other cards
        .trainPilotBorder(1.dp, palette.cardBorder, shape)
        .padding(horizontal = 12.dp, vertical = 8.dp)
}

/**
 * 2775: shared exercise title: name ⌄ (opens the library in swap mode) + one subtitle line, then one tidy
 * tool row: the red Video button, Coach (opens the Coach sheet) and Details (exercise-kind icon).
 */
@Composable
internal fun StudioActiveExerciseTitleRow(
    language: AppLanguage,
    name: String,
    subtitle: String,
    exercise: ExerciseItem?,
    exerciseId: String?,
    onOpenLibrary: () -> Unit,
    onOpenDetail: (String) -> Unit,
    coachExerciseId: String? = null,
    coachOwner: androidx.lifecycle.ViewModelStoreOwner? = null
) {
    val palette = LocalTrainPilotPalette.current
    Column(Modifier.fillMaxWidth().testTag("active_exercise_title_row"), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Column(Modifier.fillMaxWidth().trainPilotClickable(SoftShape(12.dp)) { onOpenLibrary() }
            .padding(vertical = 2.dp).testTag("active_exercise_title")) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(name, modifier = Modifier.weight(1f, fill = false), style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold, color = palette.textPrimary)
                Icon(Icons.Default.KeyboardArrowDown,
                    contentDescription = topTr(language, "Gyakorlat váltása", "Switch exercise", "Übung wechseln", "Schimbă exercițiul"),
                    tint = palette.primary, modifier = Modifier.size(22.dp))
            }
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(subtitle, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall, color = palette.textSecondary,
                    modifier = Modifier.testTag("active_exercise_subtitle"))
            }
        }
        Row(Modifier.fillMaxWidth().testTag("active_exercise_tools"), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallExerciseVideoButton(
                exerciseName = name,
                exerciseId = exerciseId,
                reservedWidth = if (coachOwner != null && !coachExerciseId.isNullOrBlank()) 212.dp else 112.dp,
            )
            if (coachOwner != null && !coachExerciseId.isNullOrBlank()) StudioWorkoutCoachChip(coachExerciseId, coachOwner)
            val shape = SoftShape(12.dp)
            Box(Modifier.heightIn(min = 48.dp).clip(shape.contentSafeShape())
                .trainPilotClickable(shape) { exerciseId?.let(onOpenDetail) }
                .testTag("active_exercise_kind_icon"), contentAlignment = Alignment.Center) {
                Surface(shape = shape, color = if (palette.isLiquidGlass) androidx.compose.ui.graphics.Color.Transparent else palette.surfaceElevated,
                    modifier = Modifier.liquidDropMaterial(palette, shape, GlassMaterialRole.Button, live = false)
                        .trainPilotBorder(1.dp, palette.cardBorder, shape)) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(exerciseKindIcon(exercise), contentDescription = null, tint = palette.primary, modifier = Modifier.size(15.dp))
                        Text(topTr(language, "Részletek", "Details", "Details", "Detalii"), color = palette.textPrimary,
                            fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

/**
 * 2775: sets of the most recent *saved* workout that contains this exercise (never the active one).
 * Empty when there is no saved history: the UI then shows nothing (no fabricated values).
 */
internal fun lastLoggedSets(logged: List<LoggedWorkoutEntry>, exercise: ExerciseItem?, activeWorkoutId: String): List<ExerciseSetItem> {
    if (exercise == null) return emptyList()
    val names = listOf(exercise.nameHu, exercise.nameEn).map { it.trim() }.filter { it.isNotEmpty() }
    if (names.isEmpty()) return emptyList()
    return logged.asSequence()
        .filter { it.id != activeWorkoutId && !it.isOutdoorRun }
        .sortedByDescending { it.savedStartIso.ifBlank { it.dateLabelHu } }
        .mapNotNull { entry -> entry.exerciseDetails.firstOrNull { d -> names.any { it.equals(d.nameHu.trim(), ignoreCase = true) } } }
        .map { detail -> detail.sets.filter { it.completed } }
        .firstOrNull { it.isNotEmpty() }
        .orEmpty()
}

/**
 * #348: the "last time" line only helps when it says something new: hidden when the last saved weight
 * and reps equal what the set fields already show (compared at the shown precision: 2 decimals).
 */
internal fun lastSetDiffers(last: ExerciseSetItem, current: ExerciseSetItem): Boolean =
    Math.round(last.weightKg * 100.0) != Math.round(current.weightKg * 100.0) || last.reps != current.reps

/** "legutóbb: 5,5 × 12" (weight omitted when none was logged). */
internal fun lastSetLabel(set: ExerciseSetItem, language: AppLanguage, unit: WeightUnit = WeightUnit.KG): String {
    val number = NumberFormat.getNumberInstance(Locale.forLanguageTag(language.name.lowercase())).apply {
        maximumFractionDigits = 2; isGroupingUsed = false
    }
    val prefix = topTr(language, "legutóbb", "last time", "letztes Mal", "ultima dată")
    val value = if (set.weightKg > 0f) "${number.format(unit.fromKilograms(set.weightKg.toDouble()))} × ${set.reps}" else "× ${set.reps}"
    return "$prefix: $value"
}
