package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.localization.StudioProfileOptionLabels
import com.example.model.AppLanguage
import com.example.model.MyEquipment
import com.example.ui.components.TrainPilotFilterChip
import com.example.ui.components.TrainPilotRouteSheet
import com.example.ui.theme.LocalTrainPilotPalette
import com.repforge.app.ui.theme.TrainPilotOutlinedButton

/** "Felszerelésem": where the user trains and which equipment they own (writes the training profile). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MyEquipmentSheet(
    language: AppLanguage,
    initialLocation: String,
    initialGearText: String,
    locationKnown: Boolean,
    onDismiss: () -> Unit,
    onSave: (location: String, gear: List<String>) -> Unit
) {
    val palette = LocalTrainPilotPalette.current
    var location by remember { mutableStateOf(if (locationKnown) initialLocation else "") }
    var gear by remember { mutableStateOf(MyEquipment.selectedLabels(initialGearText)) }
    TrainPilotRouteSheet(routeKey = "my_equipment", onDismiss = onDismiss, testTag = "my_equipment_sheet") {
        Column(Modifier.fillMaxWidth().heightIn(max = 560.dp).verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(trW(language, "Felszerelésem", "My equipment", "Meine Ausrüstung", "Echipamentul meu"),
                style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            Text(trW(language, "Hol edzel?", "Where do you train?", "Wo trainierst du?", "Unde te antrenezi?"),
                style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                MyEquipment.locations.forEach { option ->
                    TrainPilotFilterChip(selected = location == option, onClick = { location = option },
                        label = { Text(StudioProfileOptionLabels.label(option, language)) },
                        modifier = Modifier.testTag("my_equipment_location_$option"))
                }
            }
            Text(trW(language, "Gyors választás", "Quick presets", "Schnellauswahl", "Presetări rapide"),
                style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    Triple("bodyweight", MyEquipment.presetBodyweight,
                        trW(language, "Csak testsúly", "Bodyweight only", "Nur Körpergewicht", "Doar greutate corporală")),
                    Triple("home", MyEquipment.presetHome,
                        trW(language, "Otthoni alap", "Home basics", "Heim-Basis", "Bază acasă")),
                    Triple("gym", MyEquipment.presetGym,
                        trW(language, "Teljes edzőterem", "Full gym", "Komplettes Studio", "Sală completă"))
                ).forEach { (key, items, text) ->
                    TrainPilotFilterChip(selected = gear.toSet() == items.toSet(), onClick = { gear = items },
                        label = { Text(text) }, modifier = Modifier.testTag("my_equipment_preset_$key"))
                }
            }
            Text(trW(language, "Eszközök (koppintással)", "Equipment (tap to toggle)", "Geräte (antippen)", "Echipament (atinge)"),
                style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                MyEquipment.labels.forEach { label ->
                    TrainPilotFilterChip(selected = label in gear, onClick = { gear = MyEquipment.toggled(gear, label) },
                        label = { Text(StudioProfileOptionLabels.label(label, language)) },
                        modifier = Modifier.testTag("my_equipment_item_$label"))
                }
            }
            Text(trW(language,
                "Csak szűr és ajánl: kézzel bármelyik gyakorlatot kiválaszthatod.",
                "Only filters and recommends: you can still pick any exercise by hand.",
                "Filtert und empfiehlt nur: du kannst jede Übung weiterhin von Hand wählen.",
                "Doar filtrează și recomandă: poți alege oricând manual orice exercițiu."),
                style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            TrainPilotOutlinedButton(onClick = { onSave(location, gear) },
                enabled = gear.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("my_equipment_save")) {
                Text(trW(language, "Mentés", "Save", "Speichern", "Salvează"))
            }
        }
    }
}

/** One-line summary used by the Settings row and the library picker, e.g. "Otthon • 6 eszköz". */
internal fun myEquipmentSummary(language: AppLanguage, location: String, gearText: String, configured: Boolean): String {
    if (!configured) return trW(language, "Még nincs beállítva", "Not set yet", "Noch nicht eingerichtet", "Încă nesetat")
    val count = MyEquipment.selectedLabels(gearText).size
    val place = StudioProfileOptionLabels.label(location, language)
    return place + " • " + trW(language, "$count eszköz", "$count items", "$count Geräte", "$count articole")
}
