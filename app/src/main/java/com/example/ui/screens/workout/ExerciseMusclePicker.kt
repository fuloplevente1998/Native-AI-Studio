package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import com.example.ui.components.TrainPilotDropdownMenu
import com.example.ui.components.TrainPilotFilterChip
import com.example.ui.components.TrainPilotMenuItem
import com.example.ui.theme.LocalTrainPilotPalette
import com.repforge.app.R

@Composable
internal fun ExerciseEquipmentPicker(
    language: AppLanguage,
    options: List<ExerciseEquipmentFilter>,
    selected: ExerciseEquipmentFilter?,
    onSelect: (ExerciseEquipmentFilter?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TrainPilotFilterChip(
            selected = selected != null, onClick = { expanded = true },
            label = { Text(selected?.label(language) ?: trW(language, "Felszerelés", "Equipment", "Ausrüstung", "Echipament")) },
            modifier = Modifier.testTag("exercise_equipment_filter"), liveGlass = false
        )
        TrainPilotDropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            TrainPilotMenuItem(
                text = { Text(trW(language, "Mindegy", "Any equipment", "Alle Geräte", "Orice echipament")) },
                onClick = { onSelect(null); expanded = false }
            )
            options.forEach { option ->
                TrainPilotMenuItem(
                    text = { Text(option.label(language)) },
                    onClick = { onSelect(option); expanded = false },
                    modifier = Modifier.testTag("exercise_equipment_${option.name}")
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ExerciseMusclePicker(
    language: AppLanguage,
    regions: List<ExerciseMuscleRegion>,
    selected: ExerciseMuscleRegion?,
    onSelect: (ExerciseMuscleRegion?) -> Unit
) {
    val palette = LocalTrainPilotPalette.current
    val grayscale = remember { ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) }
    Column(
        Modifier.fillMaxWidth().padding(10.dp).testTag("exercise_muscle_picker"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(1.5f)) {
            Image(painterResource(R.drawable.progress_anatomy_main), contentDescription = null,
                modifier = Modifier.matchParentSize(), colorFilter = grayscale)
            selected?.let { region ->
                Image(painterResource(region.layer), contentDescription = null,
                    modifier = Modifier.matchParentSize(),
                    colorFilter = ColorFilter.tint(palette.primary.copy(alpha = .8f)))
            }
        }
        Text(trW(language, "Izomrész", "Muscle region", "Muskelbereich", "Regiune musculară"),
            style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TrainPilotFilterChip(
                selected = selected == null, onClick = { onSelect(null) },
                label = { Text(trW(language, "Összes izomrész", "All regions", "Alle Bereiche", "Toate regiunile")) },
                modifier = Modifier.heightIn(min = 48.dp).testTag("exercise_muscle_all"), liveGlass = false
            )
            regions.forEach { region ->
                TrainPilotFilterChip(
                    selected = selected == region, onClick = { onSelect(region) },
                    label = { Text(region.label(language)) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("exercise_muscle_${region.name}"), liveGlass = false
                )
            }
        }
    }
}

private val ExerciseMuscleRegion.layer: Int
    get() = when (this) {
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
