package com.example.ui.screens

import com.example.ui.components.viewportFade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.localization.LocalTrainPilotStrings
import com.example.model.ExerciseCategory
import com.example.ui.components.TrainPilotCheckbox
import com.example.ui.components.TrainPilotDropdownMenu
import com.example.ui.components.TrainPilotFullHeightFormSheet
import com.example.ui.components.TrainPilotMenuItem
import com.example.ui.components.TrainPilotTextField
import com.example.ui.components.trainPilotMenuSelection
import com.example.ui.theme.GlassMaterialRole
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.liquidDropMaterial
import com.example.ui.theme.selectionColors
import com.repforge.app.ui.theme.TrainPilotSaveButton
import com.repforge.app.ui.theme.trainPilotBorder
import com.repforge.app.ui.theme.trainPilotClickable

@Composable
fun AddCustomExerciseModalDialog(
    onDismiss: () -> Unit,
    programDayLabel: String? = null,
    onSaveCustomExercise: (
        nameHu: String,
        category: ExerciseCategory,
        equipmentHu: String,
        descriptionHu: String,
        videoUrl: String,
        isTimed: Boolean,
        addToCurrentProgramDay: Boolean
    ) -> Unit
) {
    val palette = LocalTrainPilotPalette.current
    val strings = LocalTrainPilotStrings.current
    val lang = strings.language
    var nameHu by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(ExerciseCategory.LEGS) }

    val equipmentOptions = listOf(
        "Saját testsúly / Kültéri (pl. Kör futás)" to trW(lang, "Saját testsúly / Kültéri (pl. Kör futás)", "Bodyweight / Outdoor (e.g. Track run)", "Eigengewicht / Outdoor (z. B. Bahnlauf)", "Greutate corporală / Exterior (ex. Alergare pe pistă)"),
        "Kézi súlyzó (Dumbbell)" to trW(lang, "Kézi súlyzó (Dumbbell)", "Dumbbell", "Kurzhantel (Dumbbell)", "Ganteră (Dumbbell)"),
        "Rúd és tárcsa (Barbell)" to trW(lang, "Rúd és tárcsa (Barbell)", "Barbell & plates", "Langhantel & Scheiben (Barbell)", "Haltere și discuri (Barbell)"),
        "Kondigép / Kábel" to trW(lang, "Kondigép / Kábel", "Gym machine / Cable", "Fitnessgerät / Kabelzug", "Aparat sală / Cablu"),
        "Gumiszalag / Kettlebell" to trW(lang, "Gumiszalag / Kettlebell", "Resistance band / Kettlebell", "Widerstandsband / Kettlebell", "Bandă elastică / Kettlebell")
    )
    var selectedEquipment by remember { mutableStateOf(equipmentOptions.first().first) }

    var descriptionHu by remember { mutableStateOf("") }
    var videoUrl by remember { mutableStateOf("") }
    var isTimed by remember { mutableStateOf(false) }
    var addToCurrentProgramDay by remember(programDayLabel) { mutableStateOf(false) }

    TrainPilotFullHeightFormSheet(
        onDismiss = onDismiss,
        title = trW(lang, "Új gyakorlat", "New exercise", "Neue Übung", "Exercițiu nou"),
        content = {
            val panelShape = SoftShape(14.dp)
            val scroll = rememberScrollState()
            Column(Modifier.fillMaxWidth().viewportFade(scroll, !palette.isLiquidGlass).verticalScroll(scroll)) {
                Surface(
                    shape = panelShape,
                    color = if (palette.isLiquidGlass) Color.Transparent else palette.surfaceElevated,
                    modifier = Modifier.fillMaxWidth()
                        .liquidDropMaterial(palette, panelShape, GlassMaterialRole.Panel, live = false)
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        TrainPilotTextField(
                            value = nameHu,
                            onValueChange = { nameHu = it },
                            label = { Text(trW(lang, "Gyakorlat neve (pl. Kör futás)", "Exercise name (e.g. Track run)", "Übungsname (z. B. Bahnlauf)", "Numele exercițiului (ex. Alergare pe pistă)")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("custom_exercise_name_input")
                        )
                        CustomExerciseDropdown(
                            label = trW(lang, "Izomcsoport / Kategória", "Muscle group / Category", "Muskelgruppe / Kategorie", "Grupă musculară / Categorie"),
                            options = ExerciseCategory.entries
                                .filter { it != ExerciseCategory.ALL }.map { it to it.localized(lang) },
                            selected = selectedCategory,
                            onSelect = { selectedCategory = it },
                            tag = "custom_exercise_category"
                        )
                        CustomExerciseDropdown(
                            label = trW(lang, "Eszköz / Mérés jellege", "Equipment / Measurement type", "Gerät / Messart", "Echipament / Tip măsurare"),
                            options = equipmentOptions,
                            selected = selectedEquipment,
                            onSelect = { selectedEquipment = it },
                            tag = "custom_exercise_equipment"
                        )
                        TrainPilotTextField(
                            value = descriptionHu,
                            onValueChange = { descriptionHu = it },
                            label = { Text(trW(lang, "Leírás / Végrehajtási lépések", "Description / Execution steps", "Beschreibung / Ausführungsschritte", "Descriere / Pași de execuție")) },
                            placeholder = { Text(trW(lang, "Pl. 400m egyenletes tempójú kör futás, majd 60 mp séta pihenő...", "E.g. 400m steady pace run, then 60 s walking rest...", "Z. B. 400 m gleichmäßiger Lauf, dann 60 Sek. Gehpause...", "Ex. alergare 400 m ritm constant, apoi 60 sec pauză de mers...")) },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("custom_exercise_description_input")
                        )
                        TrainPilotTextField(
                            value = videoUrl,
                            onValueChange = { videoUrl = it },
                            label = { Text(trW(lang, "Videó link vagy YouTube azonosító (opcionális)", "Video URL or YouTube ID (optional)", "Video-Link oder YouTube-ID (optional)", "Link video sau ID YouTube (opțional)")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        val controlShape = SoftShape(12.dp)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .liquidDropMaterial(palette, controlShape, GlassMaterialRole.Input, live = false)
                                .trainPilotClickable(controlShape) { isTimed = !isTimed }
                        ) {
                            TrainPilotCheckbox(checked = isTimed, onCheckedChange = { isTimed = it },
                                modifier = Modifier.testTag("custom_exercise_timed"))
                            Text(trW(lang, "Időalapú gyakorlat (másodperc / perc mérés)", "Timed exercise (seconds / minutes measurement)", "Zeitbasierte Übung (Sekunden-/Minutenmessung)", "Exercițiu cronometrat (măsurare în secunde / minute)"),
                                style = MaterialTheme.typography.bodySmall, color = palette.textPrimary,
                                modifier = Modifier.padding(end = 8.dp))
                        }
                        if (programDayLabel != null) Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .liquidDropMaterial(palette, controlShape, GlassMaterialRole.Input, live = false)
                                .trainPilotClickable(controlShape) { addToCurrentProgramDay = !addToCurrentProgramDay }
                        ) {
                            TrainPilotCheckbox(checked = addToCurrentProgramDay, onCheckedChange = { addToCurrentProgramDay = it },
                                modifier = Modifier.testTag("custom_exercise_add_to_program"))
                            Text(trW(lang, "Hozzáadás ehhez: $programDayLabel", "Add to: $programDayLabel",
                                "Hinzufügen zu: $programDayLabel", "Adaugă la: $programDayLabel"),
                                style = MaterialTheme.typography.bodySmall, color = palette.textPrimary,
                                modifier = Modifier.padding(end = 8.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TrainPilotSaveButton(
                shape = if (palette.isLiquidGlass) RoundedCornerShape(50) else SoftShape(12.dp),
                onClick = {
                    onSaveCustomExercise(
                        nameHu,
                        selectedCategory,
                        selectedEquipment,
                        descriptionHu,
                        videoUrl,
                        isTimed,
                        programDayLabel != null && addToCurrentProgramDay
                    )
                },
                modifier = Modifier.fillMaxWidth().testTag("custom_exercise_save_button")
            ) {
                Text(strings.saveBtn, fontWeight = FontWeight.Bold)
            }
        }
    )
}


@Composable
private fun <T> CustomExerciseDropdown(
    label: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    tag: String
) {
    val palette = LocalTrainPilotPalette.current
    val selection = palette.selectionColors()
    val shape = SoftShape(12.dp)
    var expanded by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth()) {
        Surface(
            shape = shape,
            color = if (palette.isLiquidGlass) Color.Transparent else palette.surface,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .liquidDropMaterial(palette, shape, GlassMaterialRole.Input, live = false)
                .trainPilotBorder(1.dp, if (expanded) selection.border else palette.cardBorder, shape)
                .trainPilotClickable(shape) { expanded = true }.testTag(tag)
        ) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    Text(options.first { it.first == selected }.second, style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold, color = palette.textPrimary)
                }
                Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, null, tint = palette.primary)
            }
        }
        TrainPilotDropdownMenu(expanded, onDismissRequest = { expanded = false }, shape = shape,
            containerColor = palette.surfaceElevated) {
            options.forEachIndexed { index, (value, text) ->
                val isSelected = value == selected
                val tint = if (isSelected) selection.foreground else palette.textPrimary
                TrainPilotMenuItem(
                    text = { Text(text, color = tint) },
                    onClick = { onSelect(value); expanded = false },
                    modifier = Modifier.trainPilotMenuSelection(isSelected, selection.surface).testTag("${tag}_$index"),
                    trailingIcon = if (isSelected) {{ Icon(Icons.Default.Check, null, tint = tint) }} else null
                )
            }
        }
    }
}
