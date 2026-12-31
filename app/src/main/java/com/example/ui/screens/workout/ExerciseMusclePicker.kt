package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.ExerciseEquipmentFilter
import com.example.model.ExerciseMuscleRegion
import com.example.ui.components.TrainPilotAlertDialog
import com.example.ui.components.FullAnatomyAspectRatio
import com.example.ui.components.OriginalAnatomyHeightFraction
import com.example.ui.components.muscleMaskTint
import com.example.ui.components.TrainPilotDropdownMenu
import com.example.ui.components.trainPilotMenuSelection
import com.example.ui.components.TrainPilotFilterChip
import com.example.ui.components.TrainPilotMenuItem
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.selectionColors
import com.repforge.app.ui.theme.TrainPilotOutlinedButton
import com.repforge.app.ui.theme.trainPilotFrame
import com.repforge.app.ui.theme.trainPilotClickable
import com.repforge.app.R

/** "Az eszközeim" entry of the equipment picker; null hides it (e.g. screens without profile access). */
internal class MyEquipmentPickerState(
    val configured: Boolean, val selected: Boolean, val summary: String,
    val onSelect: () -> Unit, val onEdit: () -> Unit
)

@Composable
internal fun ExerciseEquipmentPicker(
    language: AppLanguage,
    options: List<ExerciseEquipmentFilter>,
    selected: ExerciseEquipmentFilter?,
    modifier: Modifier = Modifier,
    showIcon: Boolean = true,
    iconOnly: Boolean = false,
    myEquipment: MyEquipmentPickerState? = null,
    onSelect: (ExerciseEquipmentFilter?) -> Unit
) {
    val palette = LocalTrainPilotPalette.current
    val selection = palette.selectionColors()
    var expanded by remember { mutableStateOf(false) }
    val isSelected = selected != null || myEquipment?.selected == true
    val equipmentLabel = if (myEquipment?.selected == true)
        trW(language, "Felszerelés · Az enyém", "Equipment · Mine", "Ausrüstung · Meine", "Echipament · Al meu")
        else selected?.label(language) ?: trW(language, "Felszerelés", "Equipment", "Ausrüstung", "Echipament")
    Box(modifier) {
        if (iconOnly) com.example.ui.components.LandscapeIconAction(equipmentLabel, Icons.Default.FitnessCenter,
            "exercise_equipment_filter", selected = isSelected) { expanded = true }
        else TrainPilotFilterChip(
            onClick = { expanded = true },
            selected = isSelected,
            label = { Text(equipmentLabel, fontSize = MaterialTheme.typography.labelMedium.fontSize,
                maxLines = 3, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
            leadingIcon = { if (showIcon) Icon(Icons.Default.FitnessCenter, null, modifier = Modifier.size(18.dp)) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("exercise_equipment_filter"),
            liveGlass = false, prominentSelection = true, contentSpacing = 3.dp, horizontalPadding = 8.dp
        )
        TrainPilotDropdownMenu(
            expanded, onDismissRequest = { expanded = false },
            shape = SoftShape(if (palette.isLiquidGlass) 18.dp else 14.dp),
            containerColor = palette.surfaceCard,
            border = BorderStroke(1.dp, palette.cardBorder)
        ) {
            if (myEquipment != null) {
                val tint = if (myEquipment.selected) selection.foreground else palette.textPrimary
                TrainPilotMenuItem(
                    text = { Column {
                        Text(trW(language, "Az eszközeim", "My equipment", "Meine Geräte", "Echipamentul meu"), color = tint)
                        Text(if (myEquipment.configured) myEquipment.summary else trW(language,
                            "Felszerelés beállítása", "Set up equipment", "Ausrüstung einrichten", "Setează echipamentul"),
                            style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    } },
                    onClick = {
                        expanded = false
                        if (myEquipment.configured) myEquipment.onSelect() else myEquipment.onEdit()
                    },
                    modifier = Modifier.trainPilotMenuSelection(myEquipment.selected, selection.surface)
                        .testTag("exercise_equipment_MINE"),
                    trailingIcon = {
                        if (myEquipment.configured) Text(trW(language, "Szerkesztés", "Edit", "Bearbeiten", "Editează"),
                            color = palette.primary, style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.heightIn(min = 48.dp).trainPilotClickable(SoftShape(10.dp)) { expanded = false; myEquipment.onEdit() }
                                .padding(horizontal = 8.dp).wrapContentHeight().testTag("exercise_equipment_MINE_edit"))
                        else if (myEquipment.selected) Icon(Icons.Default.Check, null, tint = tint)
                    }
                )
            }
            (listOf(null) + options).forEach { option ->
                val isSelected = option == selected && myEquipment?.selected != true
                val tint = if (isSelected) selection.foreground else palette.textPrimary
                TrainPilotMenuItem(
                    text = { Text(option?.label(language) ?: trW(language, "Mindegy", "Any equipment",
                        "Alle Geräte", "Orice echipament"), color = tint) },
                    onClick = { onSelect(option); expanded = false },
                    modifier = Modifier.trainPilotMenuSelection(isSelected, selection.surface)
                        .then(if (isSelected && palette.isLiquidGlass)
                            Modifier.trainPilotFrame(1.5.dp, selection.border, SoftShape(10.dp)) else Modifier)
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
    TrainPilotAlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("exercise_muscle_picker"),
        title = { Text(trW(language, "Izomtérkép", "Muscle map", "Muskelkarte", "Hartă musculară")) },
        confirmButton = {
            TrainPilotOutlinedButton(onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp).testTag("exercise_muscle_close")) {
                Text(trW(language, "Bezárás", "Close", "Schließen", "Închide"))
            }
        },
        text = {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val density = LocalDensity.current
                val columns = if (maxWidth >= 280.dp && density.fontScale <= 1.25f) 3 else 2
                val gap = 4.dp
                val chipWidth = with(density) {
                    ((maxWidth.roundToPx() - gap.roundToPx() * (columns - 1)) / columns).toDp()
                }
                val previewHeight = minOf(176.dp, maxHeight * .36f, maxWidth / FullAnatomyAspectRatio)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MuscleSelectionPreview(language, selected,
                        Modifier.align(Alignment.CenterHorizontally)
                            .height(previewHeight).aspectRatio(FullAnatomyAspectRatio, matchHeightConstraintsFirst = true))
                    FlowRow(
                        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(gap),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        maxItemsInEachRow = columns
                    ) {
                        muscleOptions.forEach { muscle ->
                            val label = muscle?.label(language) ?: trW(language,
                                "Összes izom", "All muscles", "Alle Muskeln", "Toți mușchii")
                            TrainPilotFilterChip(
                                selected = selected == muscle, onClick = { onSelect(muscle) },
                                label = { Text(label, textAlign = TextAlign.Center,
                                    fontSize = MaterialTheme.typography.labelMedium.fontSize) },
                                modifier = Modifier.width(chipWidth).heightIn(min = 48.dp)
                                    .testTag("exercise_muscle_${muscle?.name ?: "all"}"),
                                liveGlass = false, prominentSelection = true
                            )
                        }
                    }
                }
            }
        }
    )
}

@Composable
private fun MuscleSelectionPreview(language: AppLanguage, selected: ExerciseMuscleRegion?, modifier: Modifier) {
    val palette = LocalTrainPilotPalette.current
    val grayscale = remember { ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) }
    Box(modifier.testTag("exercise_muscle_preview")) {
        Image(painterResource(R.drawable.exercise_anatomy_full), contentDescription = null,
            modifier = Modifier.matchParentSize().testTag("exercise_muscle_anatomy_full"),
            contentScale = ContentScale.FillBounds, colorFilter = grayscale)
        if (selected == null) return@Box
        val tint = remember(palette.primary) { ColorFilter.tint(palette.primary.copy(alpha = .75f)) }
        if (selected == ExerciseMuscleRegion.CALVES) {
            Image(painterResource(selected.layer), selected.label(language),
                modifier = Modifier.matchParentSize(), contentScale = ContentScale.FillBounds, colorFilter = tint)
        } else {
            // Existing masks use the original 1536 × 1024 atlas. Keep their origin at the top.
            val highlight = if (selected.grayscaleMask) remember(palette.primary) { muscleMaskTint(palette.primary) }
                else tint
            Image(painterResource(selected.layer), selected.label(language),
                modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().fillMaxHeight(OriginalAnatomyHeightFraction),
                contentScale = ContentScale.FillBounds, colorFilter = highlight)
            if (selected == ExerciseMuscleRegion.LEGS) {
                Image(painterResource(R.drawable.exercise_region_calves), contentDescription = null,
                    modifier = Modifier.matchParentSize(), contentScale = ContentScale.FillBounds,
                    colorFilter = remember(palette.primary) { ColorFilter.tint(palette.primary.copy(alpha = .60f)) })
            }
        }
    }
}

private val muscleOptions = listOf(null) + ExerciseMuscleRegion.entries.groupBy { it.category }.values.flatten()

private val ExerciseMuscleRegion.grayscaleMask: Boolean
    get() = when (this) {
        ExerciseMuscleRegion.CHEST, ExerciseMuscleRegion.BACK, ExerciseMuscleRegion.SHOULDERS,
        ExerciseMuscleRegion.LEGS, ExerciseMuscleRegion.CORE, ExerciseMuscleRegion.ARMS -> true
        else -> false
    }

private val ExerciseMuscleRegion.layer: Int
    get() = when (this) {
        ExerciseMuscleRegion.CHEST -> R.drawable.progress_muscle_chest_main
        ExerciseMuscleRegion.BACK -> R.drawable.progress_muscle_back_main
        ExerciseMuscleRegion.SHOULDERS -> R.drawable.progress_muscle_shoulders_main
        ExerciseMuscleRegion.ARMS -> R.drawable.progress_muscle_arms_main
        ExerciseMuscleRegion.LEGS -> R.drawable.progress_muscle_legs_main
        ExerciseMuscleRegion.CORE -> R.drawable.progress_muscle_core_main
        ExerciseMuscleRegion.ABS -> R.drawable.exercise_region_abs
        ExerciseMuscleRegion.BICEPS -> R.drawable.exercise_region_biceps
        ExerciseMuscleRegion.TRICEPS -> R.drawable.exercise_region_triceps
        ExerciseMuscleRegion.FOREARMS -> R.drawable.exercise_region_forearms
        ExerciseMuscleRegion.CALVES -> R.drawable.exercise_region_calves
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
