package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.ExerciseEquipmentFilter
import com.example.model.ExerciseMuscleRegion
import com.example.ui.components.TrainPilotAlertDialog
import com.example.ui.components.drawAnatomicalFigure
import com.example.ui.components.TrainPilotDropdownMenu
import com.example.ui.components.trainPilotMenuSelection
import com.example.ui.components.TrainPilotFilterChip
import com.example.ui.components.TrainPilotMenuItem
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.selectionColors
import com.repforge.app.ui.theme.TrainPilotOutlinedButton
import com.repforge.app.R

@Composable
internal fun ExerciseEquipmentPicker(
    language: AppLanguage,
    options: List<ExerciseEquipmentFilter>,
    selected: ExerciseEquipmentFilter?,
    onSelect: (ExerciseEquipmentFilter?) -> Unit
) {
    val palette = LocalTrainPilotPalette.current
    val selection = palette.selectionColors()
    var expanded by remember { mutableStateOf(false) }
    Box {
        TrainPilotFilterChip(
            selected = selected != null, onClick = { expanded = true },
            label = { Text(selected?.label(language) ?: trW(language, "Felszerelés", "Equipment", "Ausrüstung", "Echipament")) },
            modifier = Modifier.testTag("exercise_equipment_filter"), liveGlass = false
        )
        TrainPilotDropdownMenu(
            expanded, onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(if (palette.isLiquidGlass) 18.dp else 14.dp),
            containerColor = palette.surfaceCard,
            border = BorderStroke(1.dp, palette.cardBorder)
        ) {
            (listOf(null) + options).forEach { option ->
                val isSelected = option == selected
                val tint = if (isSelected) selection.foreground else palette.textPrimary
                TrainPilotMenuItem(
                    text = { Text(option?.label(language) ?: trW(language, "Mindegy", "Any equipment",
                        "Alle Geräte", "Orice echipament"), color = tint) },
                    onClick = { onSelect(option); expanded = false },
                    modifier = Modifier.trainPilotMenuSelection(isSelected, selection.surface)
                        .testTag("exercise_equipment_${option?.name ?: "ALL"}"),
                    trailingIcon = if (isSelected) {{ Icon(Icons.Default.Check, null, tint = tint) }} else null
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ExerciseMusclePicker(
    language: AppLanguage,
    selected: ExerciseMuscleRegion?,
    onSelect: (ExerciseMuscleRegion?) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalTrainPilotPalette.current
    val grayscale = remember { ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) }
    TrainPilotAlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("exercise_muscle_picker"),
        title = { Text(trW(language, "Izomtérkép", "Muscle map", "Muskelkarte", "Hartă musculară")) },
        confirmButton = {
            TrainPilotOutlinedButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(trW(language, "Bezárás", "Close", "Schließen", "Închide"))
            }
        },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (selected == ExerciseMuscleRegion.CALVES) {
                    // The photo ends at the knees. Use the existing full-body schematic for the calf.
                    Canvas(Modifier.fillMaxWidth().aspectRatio(1.5f)) {
                        drawAnatomicalFigure(size.width / 2f, size.height, isFront = false,
                            baseColor = palette.surfaceElevated, outlineColor = palette.cardBorder,
                            chestColor = palette.surfaceElevated, shoulderColor = palette.surfaceElevated,
                            armColor = palette.surfaceElevated, coreColor = palette.surfaceElevated,
                            legColor = palette.surfaceElevated, backColor = palette.surfaceElevated,
                            calfColor = palette.primary)
                    }
                } else {
                    Box(Modifier.fillMaxWidth().aspectRatio(1.5f)) {
                        Image(painterResource(R.drawable.progress_anatomy_main), contentDescription = null,
                            modifier = Modifier.matchParentSize(), colorFilter = grayscale)
                        selected?.layer?.let { layer ->
                            Image(painterResource(layer), contentDescription = null,
                                modifier = Modifier.matchParentSize(),
                                colorFilter = ColorFilter.tint(palette.primary.copy(alpha = .8f)))
                        }
                    }
                }
                TrainPilotFilterChip(
                    selected = selected == null, onClick = { onSelect(null) },
                    label = { Text(trW(language, "Összes izom", "All muscles", "Alle Muskeln", "Toți mușchii")) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("exercise_muscle_all"), liveGlass = false
                )
                muscleSections.forEach { (category, muscles) ->
                    Text(category.localized(language), style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        muscles.forEach { muscle ->
                            TrainPilotFilterChip(
                                selected = selected == muscle, onClick = { onSelect(muscle) },
                                label = { Text(muscle.label(language)) },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("exercise_muscle_${muscle.name}"),
                                liveGlass = false
                            )
                        }
                    }
                }
            }
        }
    )
}

private val muscleSections = ExerciseMuscleRegion.entries.groupBy { it.category }

private val ExerciseMuscleRegion.layer: Int?
    get() = when (this) {
        ExerciseMuscleRegion.CHEST -> R.drawable.progress_muscle_chest_main
        ExerciseMuscleRegion.BACK -> R.drawable.progress_muscle_back_main
        ExerciseMuscleRegion.SHOULDERS -> R.drawable.progress_muscle_shoulders_main
        ExerciseMuscleRegion.LEGS -> R.drawable.progress_muscle_legs_main
        ExerciseMuscleRegion.CORE -> R.drawable.progress_muscle_core_main
        ExerciseMuscleRegion.BICEPS -> R.drawable.exercise_region_biceps
        ExerciseMuscleRegion.TRICEPS -> R.drawable.exercise_region_triceps
        ExerciseMuscleRegion.FOREARMS -> R.drawable.exercise_region_forearms
        ExerciseMuscleRegion.CALVES -> null
        ExerciseMuscleRegion.UPPER_CHEST -> R.drawable.exercise_region_upper_chest
        ExerciseMuscleRegion.LOWER_CHEST -> R.drawable.exercise_region_lower_chest
        ExerciseMuscleRegion.FRONT_DELTOID -> R.drawable.exercise_region_front_deltoid
        ExerciseMuscleRegion.SIDE_DELTOID -> R.drawable.exercise_region_side_deltoid
        ExerciseMuscleRegion.REAR_DELTOID -> R.drawable.exercise_region_rear_deltoid
        ExerciseMuscleRegion.LATS -> R.drawable.exercise_region_lats
        ExerciseMuscleRegion.UPPER_BACK -> R.drawable.exercise_region_upper_back
        ExerciseMuscleRegion.QUADS -> R.drawable.exercise_region_quads
        ExerciseMuscleRegion.HAMSTRINGS -> R.drawable.exercise_region_hamstrings
        ExerciseMuscleRegion.GLUTES -> R.drawable.exercise_region_glutes
    }
