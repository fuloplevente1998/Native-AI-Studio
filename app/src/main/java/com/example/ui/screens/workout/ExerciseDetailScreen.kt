package com.example.ui.screens

import com.repforge.app.ui.theme.TrainPilotIconButtonShape
import com.example.ui.theme.trainPilotGlassRim

import com.example.ui.theme.trainPilotGlassMaterial
import com.example.ui.theme.glassCardFill
import com.example.ui.theme.glassTile
import com.example.ui.theme.glassStateTile
import com.repforge.app.ui.theme.trainPilotClickable

import com.repforge.app.ui.theme.TrainPilotCardSpacing

import com.repforge.app.ui.theme.TrainPilotOutlinedButton

import com.repforge.app.ui.theme.trainPilotBorder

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Remove
import com.repforge.app.ui.theme.TrainPilotButton as Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ExerciseCategory
import com.example.model.AlternativeFilter
import com.example.model.ExerciseItem
import com.example.model.ExerciseMuscleRegion
import com.example.ui.components.AnatomicalMuscleHeatmapCard
import com.example.ui.components.LocalOpenExerciseVideo
import com.example.ui.components.SmallExerciseVideoButton
import com.example.ui.components.SubScreenTopBar
import com.example.localization.LocalTrainPilotStrings
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.viewmodel.TrainPilotUiState

@Composable
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
fun ExerciseDetailScreen(
    state: TrainPilotUiState,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onAddExerciseToWorkout: (ExerciseItem) -> Unit,
    onStartDemoWithExercise: () -> Unit,
    onToggleFavorite: (String) -> Unit = {},
    onOpenAlternative: (ExerciseItem) -> Unit = {},
    customExerciseActions: @Composable () -> Unit = {}
) {
    val palette = LocalTrainPilotPalette.current
    val strings = LocalTrainPilotStrings.current
    val openVideoModal = LocalOpenExerciseVideo.current
    val exercise = state.exercises.firstOrNull { it.id == state.selectedExerciseId }
        ?: state.exercises.firstOrNull()
        ?: ExerciseItem(
            id = "default_ex",
            nameHu = "Gyakorlat",
            nameEn = "Exercise",
            nameDe = "Übung",
            nameRo = "Exercițiu",
            category = ExerciseCategory.CHEST,
            equipmentHu = "Súlyzó",
            primaryMusclesHu = "Mellkas",
            secondaryMusclesHu = "Tricepsz",
            defaultSets = 3,
            defaultReps = 10,
            defaultWeightKg = 20f,
            defaultRestSec = 90
        )

    Column(
        modifier = Modifier
            .then(com.example.ui.components.sheetAwareFillMaxSize())
    ) {
        // Matches Mockup 1/4 #6 "Gyakorlat részletei"
        Box(Modifier.padding(horizontal = TrainPilotCardSpacing.ScreenGutter, vertical = 4.dp)) {
            SubScreenTopBar(
                title = exercise.localizedName(state.language),
                onBack = onBack,
                onOpenSettings = onOpenSettings
            )
        }

        Column(
            modifier = Modifier.weight(1f, fill = !com.example.ui.components.LocalTrainPilotInSheet.current).testTag("exercise_detail_body").verticalScroll(rememberScrollState())
                .padding(horizontal = TrainPilotCardSpacing.ScreenGutter)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(TrainPilotCardSpacing.CardGap)
        ) {
            val overview: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SmallExerciseVideoButton(
                        exerciseName = exercise.localizedName(state.language),
                        exerciseId = exercise.id,
                        reservedWidth = 184.dp,
                    )
                    Surface(
                        shape = SoftShape(12.dp),
                        color = palette.glassStateTile(palette.primary, palette.primary.copy(alpha = 0.18f)),
                        modifier = Modifier.trainPilotBorder(1.dp, palette.primary, SoftShape(12.dp))
                    ) {
                        Text(
                            text = exercise.category.localized(state.language),
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    val isFavorite = exercise.id in state.favoriteExerciseIds
                    val favoriteLabel = if (isFavorite)
                        trW(state.language, "Eltávolítás a kedvencekből", "Remove from favorites", "Aus Favoriten entfernen", "Elimină din favorite")
                    else
                        trW(state.language, "Hozzáadás a kedvencekhez", "Add to favorites", "Zu Favoriten hinzufügen", "Adaugă la favorite")
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .trainPilotClickable(TrainPilotIconButtonShape, enabled = !state.libraryMutationBusy) { onToggleFavorite(exercise.id) }
                            .semantics { contentDescription = favoriteLabel }
                            .testTag("studio_exercise_favorite")
                    ) {
                        Text(
                            text = if (isFavorite) "★" else "☆",
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.primary
                        )
                    }
                }
            }

            customExerciseActions()

            // Metadata table: Eszköz, Fő izmok, Másodlagos izmok
            Surface(
                shape = SoftShape(16.dp),
                color = palette.glassTile(palette.surface),
                modifier = Modifier.trainPilotGlassRim(palette, SoftShape(16.dp))
                    .fillMaxWidth()
                    .trainPilotBorder(1.dp, palette.cardBorder, SoftShape(16.dp))
                    .testTag("exercise_detail_metadata_card")
            ) {
                ExerciseDetailMetadata(exercise, state.language)
            }

            // Alternatívák (B2): ugyanaz a szakasz, mint csere módban; alapból zárt, koppintás az adott gyakorlat részleteit nyitja.
            var detailAltFilter by androidx.compose.runtime.saveable.rememberSaveable {
                androidx.compose.runtime.mutableStateOf(AlternativeFilter.SAME_MUSCLE) }
            val altPool = remember(state.exercises) { quickWorkoutExercisePool(state.exercises, false) }
            Surface(
                shape = SoftShape(16.dp),
                color = palette.glassTile(palette.surface),
                modifier = Modifier.fillMaxWidth()
                    .trainPilotBorder(1.dp, palette.cardBorder, SoftShape(16.dp))
                    .testTag("exercise_detail_alternatives_card")
            ) {
                ExerciseAlternativesSection(state, exercise, altPool, detailAltFilter, { detailAltFilter = it },
                    onOpenAlternative, startExpanded = false, compactTitle = true)
            }

            }
            val instructions: @Composable () -> Unit = {
            // Dual Front & Back Anatomical Muscle Map highlighting the target & secondary muscles of this exercise
            val mappedMuscleId = when (exercise.category) {
                ExerciseCategory.LEGS -> "legs"
                ExerciseCategory.CHEST -> "chest"
                ExerciseCategory.BACK -> "back"
                ExerciseCategory.SHOULDERS -> "shoulders"
                ExerciseCategory.ARMS -> "arms"
                ExerciseCategory.CORE -> if (ExerciseMuscleRegion.ABS.matches(exercise)) "abs" else "core"
                ExerciseCategory.ALL -> "legs"
            }
            val secondaryLower = exercise.secondaryMusclesHu.lowercase()
            val secondaryMuscleIds = buildSet {
                if (secondaryLower.contains("mell")) add("chest")
                if (secondaryLower.contains("hát") || secondaryLower.contains("trapéz") || secondaryLower.contains("rombusz")) add("back")
                if (secondaryLower.contains("váll") || secondaryLower.contains("delta")) add("shoulders")
                if (secondaryLower.contains("láb") || secondaryLower.contains("comb") || secondaryLower.contains("far") || secondaryLower.contains("vádli") || secondaryLower.contains("hajlító")) add("legs")
                if (secondaryLower.contains("tricepsz") || secondaryLower.contains("bicepsz") || secondaryLower.contains("alkar") || secondaryLower.contains("kar")) add("arms")
                if (secondaryLower.contains("törzs") || secondaryLower.contains("has") || secondaryLower.contains("core") || secondaryLower.contains("gerinc")) add("core")
                remove(mappedMuscleId)
            }
            val defaultSets = exercise.defaultSets.coerceAtLeast(1)
            val secondarySets = (defaultSets / 2).coerceAtLeast(1)
            val exerciseMuscleLoads = remember(exercise.id, mappedMuscleId, secondaryMuscleIds, defaultSets) {
                listOf(
                    "chest" to "Mell",
                    "back" to "Hát",
                    "shoulders" to "Váll",
                    "legs" to "Láb",
                    "arms" to "Kar",
                    "core" to "Törzs",
                    "abs" to "Has"
                ).map { (id, labelHu) ->
                    when {
                        id == mappedMuscleId -> com.example.ui.components.MuscleLoadItem(
                            id = id,
                            nameHu = labelHu,
                            setsText = "$defaultSets sorozat",
                            percentage = 100,
                            ratio = 1f,
                            levelLabelHu = "Fő célizom",
                            topExercisesHu = listOf(exercise.nameHu to "$defaultSets sorozat"),
                            exerciseIdToOpen = exercise.id,
                            setsCount = defaultSets
                        )
                        id in secondaryMuscleIds -> com.example.ui.components.MuscleLoadItem(
                            id = id,
                            nameHu = labelHu,
                            setsText = "$secondarySets sorozat",
                            percentage = 50,
                            ratio = 0.5f,
                            levelLabelHu = "Másodlagos izom",
                            topExercisesHu = listOf(exercise.nameHu to "$secondarySets sorozat"),
                            exerciseIdToOpen = exercise.id,
                            setsCount = secondarySets
                        )
                        else -> com.example.ui.components.MuscleLoadItem(
                            id = id,
                            nameHu = labelHu,
                            setsText = "0 sorozat",
                            percentage = 0,
                            ratio = 0f,
                            levelLabelHu = "Nincs terhelés",
                            topExercisesHu = emptyList(),
                            exerciseIdToOpen = "",
                            setsCount = 0
                        )
                    }
                }
            }
            AnatomicalMuscleHeatmapCard(
                title = strings.muscleLoadTitle,
                compactSummary = true,
                subtitle = "${exercise.localizedPrimaryMuscles(state.language)} • ${exercise.localizedSecondaryMuscles(state.language)}",
                highlightedMuscleId = mappedMuscleId,
                realMuscleLoads = exerciseMuscleLoads,
                periodDays = null
            )

            Text(
                text = strings.executionTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )

            val steps = exercise.localizedSteps(state.language)
            steps.forEachIndexed { idx, stepText ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = palette.glassTile(palette.surfaceElevated, elevated = true),
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${idx + 1}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.primary
                            )
                        }
                    }
                    Text(
                        text = stepText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            com.example.ui.components.StudioAdaptiveControlRow(minimumWidth = 172.dp) {
                if (!state.exerciseSwapMode) TrainPilotOutlinedButton(
                    onClick = { onAddExerciseToWorkout(exercise) },
                    shape = SoftShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = palette.primary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.addToWorkoutAction, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                }
                com.repforge.app.ui.theme.TrainPilotGlassPrimaryButton(
                    onClick = { onStartDemoWithExercise() },
                    shape = SoftShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primary,
                        contentColor = palette.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("exercise_detail_start_now_button")
                ) {
                    Icon(imageVector = if (state.exerciseSwapMode) Icons.Default.SwapHoriz else Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (state.exerciseSwapMode) trW(state.language, "Csere", "Swap", "Tauschen", "Schimbă")
                        else trW(state.language, "Edzés indítása ezzel", "Start workout with this", "Training damit starten", "Începe antrenamentul cu acesta"), fontWeight = FontWeight.Bold)
                }
            }
            }
            if (com.example.ui.components.landscapeWindow() && !com.example.ui.components.LocalTrainPilotInSheet.current) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(TrainPilotCardSpacing.CardGap)) { overview() }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(TrainPilotCardSpacing.CardGap)) { instructions() }
                }
            } else {
                overview()
                instructions()
            }
        }
    }
}

@Composable
internal fun ExerciseMetaRow(label: String, value: String) {
    val palette = LocalTrainPilotPalette.current
    val labelStyle = MaterialTheme.typography.bodySmall
    val valueStyle = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
    val measure = androidx.compose.ui.text.rememberTextMeasurer()
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
        val labelWidth = measure.measure(label, style = labelStyle, softWrap = false).size.width
        val available = constraints.maxWidth - with(androidx.compose.ui.platform.LocalDensity.current) { 12.dp.roundToPx() }
        if (labelWidth > available * 0.42f) {
            Column {
                Text(label, style = labelStyle, color = palette.textSecondary)
                Text(value, style = valueStyle, color = palette.textPrimary)
            }
        } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = labelStyle, color = palette.textSecondary, modifier = Modifier.weight(0.42f))
            Text(value, style = valueStyle, color = palette.textPrimary, modifier = Modifier.weight(0.58f))
        }
    }
}
