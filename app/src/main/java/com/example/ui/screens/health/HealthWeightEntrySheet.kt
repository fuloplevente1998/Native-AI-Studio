package com.example.ui.screens

import com.repforge.shared.WeightUnit
import com.example.ui.components.LocalMeasurementUnits
import com.example.ui.components.scrollableChipRow
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.localization.LocalizedStrings
import com.example.model.BodyWeightInput
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.viewmodel.TrainPilotUiState
import com.repforge.app.ui.theme.SoftShape
import com.repforge.app.ui.theme.trainPilotClickable

/**
 * Weight entry / edit sheet. The value is parsed by [BodyWeightInput] while typing: an unreadable or
 * out-of-range text shows a field error and keeps Save disabled, so nothing is ever saved as 0 or as
 * the previous weight. Saving only reports the entry; the list changes after the durable write
 * (it is derived from `bodyWeightLogs`), never before.
 */
@Composable
internal fun HealthWeightEntrySheet(
    uiState: TrainPilotUiState,
    strings: LocalizedStrings,
    editing: WeightMeasurementEntry?,
    today: java.time.LocalDate,
    onDismiss: () -> Unit,
    onSubmit: (editId: String?, kg: Float, dateLabel: String) -> Unit
) {
    val palette = LocalTrainPilotPalette.current
    val dotFormatter = remember { java.time.format.DateTimeFormatter.ofPattern("yyyy. MM. dd.") }
    val unit = LocalMeasurementUnits.current.weight
    val originalKg = editing?.weightValue ?: uiState.currentBodyWeightKg.takeIf { it > 0f }
    val initialVal = originalKg?.let { if (unit == WeightUnit.KG) it.toString() else
        com.example.model.measurementNumber(unit.fromKilograms(it.toDouble()), java.util.Locale.ROOT, decimals = 4) }.orEmpty()
    var weightText by remember(editing, uiState.showAddWeightDialog, unit) { mutableStateOf(initialVal) }
    var dateText by remember(editing, uiState.showAddWeightDialog) {
        mutableStateOf((editing?.parsedDate ?: today).format(dotFormatter))
    }
    val weight = if (originalKg != null && weightText == initialVal)
        BodyWeightInput.parse(originalKg.toString()) else BodyWeightInput.parse(weightText, unit)
    val dateLabel = tr(uiState.language, "Mérés dátuma", "Measurement date", "Messdatum", "Data măsurătorii")
    com.example.ui.components.TrainPilotFormSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceCard,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textSecondary,
        title = {
            Text(
                text = if (editing != null) {
                    tr(uiState.language, "Mérés szerkesztése", "Edit Measurement", "Messung bearbeiten", "Editează măsurătoarea")
                } else {
                    tr(uiState.language, "Új testsúlymérés", "New Weight Entry", "Neue Gewichtsmessung", "Măsurătoare nouă greutate")
                },
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    tr(
                        uiState.language,
                        "Testsúly (${unit.symbol}) és a mérés dátuma (a grafikon ezen dátum alapján rendezi):",
                        "Body weight (${unit.symbol}) and measurement date (sorted chronologically on chart):",
                        "Körpergewicht (${unit.symbol}) und Messdatum (im Diagramm chronologisch sortiert):",
                        "Greutate (${unit.symbol}) și data măsurătorii (ordonate cronologic pe grafic):"
                    )
                )
                val weightError = BodyWeightInput.errorText(weight.problem, uiState.language, unit)
                com.example.ui.components.TrainPilotTextField(
                    value = weightText,
                    onValueChange = { weightText = it },
                    singleLine = true,
                    isError = weightError != null,
                    supportingText = if (weightError != null) { { Text(weightError) } } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.testTag("health_weight_input"),
                    label = { Text(tr(uiState.language, "Testsúly (${unit.symbol})", "Weight (${unit.symbol})", "Gewicht (${unit.symbol})", "Greutate (${unit.symbol})")) }
                )
                // 2785: the date opens a calendar; quick chips for the usual days.
                var datePickerOpen by remember { mutableStateOf(false) }
                val pickedDate = parseWeightEntryLocalDate(dateText, today)
                Box(Modifier.fillMaxWidth()) {
                    com.example.ui.components.TrainPilotTextField(
                        value = pickedDate.format(dotFormatter),
                        onValueChange = {},
                        readOnly = true,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(dateLabel) },
                        trailingIcon = { Icon(Icons.Default.DateRange, contentDescription = null) }
                    )
                    // The transparent tap layer carries the label and value, so a screen reader announces it.
                    Box(Modifier.matchParentSize().padding(top = 8.dp)
                        .trainPilotClickable(SoftShape(14.dp)) { datePickerOpen = true }
                        .semantics { contentDescription = "$dateLabel: ${pickedDate.format(dotFormatter)}" }
                        .testTag("health_weight_date_field"))
                }
                if (datePickerOpen) com.example.ui.components.CompactDatePickerDialog(pickedDate, uiState.language.name.lowercase(),
                    onDismiss = { datePickerOpen = false },
                    onConfirm = { dateText = it.format(dotFormatter); datePickerOpen = false })
                val presets = listOf(
                    tr(uiState.language, "Ma", "Today", "Heute", "Azi") to today,
                    tr(uiState.language, "Tegnap", "Yesterday", "Gestern", "Ieri") to today.minusDays(1),
                    tr(uiState.language, "−3 nap", "−3 days", "−3 Tage", "−3 zile") to today.minusDays(3),
                    tr(uiState.language, "−7 nap", "−7 days", "−7 Tage", "−7 zile") to today.minusDays(7))
                if (palette.isLiquidGlass) {
                    com.example.ui.components.LiquidSegmentedTabs(presets.map { it.first }, presets.indexOfFirst { it.second == pickedDate },
                        { dateText = presets[it].second.format(dotFormatter) }, "health_weight_date_track",
                        itemTag = { "health_weight_date_preset_$it" }, scrollable = true) { _, label, _ -> Text(label, maxLines = 1) }
                } else Row(Modifier.fillMaxWidth().scrollableChipRow(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.forEachIndexed { idx, (presetTitle, presetDate) ->
                        com.example.ui.components.TrainPilotFilterChip(selected = pickedDate == presetDate,
                            onClick = { dateText = presetDate.format(dotFormatter) },
                            label = { Text(presetTitle, maxLines = 1) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("health_weight_date_preset_$idx"))
                    }
                }
            }
        },
        confirmButton = {
            // 2785: Mégse dark, Mentés in the theme accent (gold by default), both full-width halves.
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                com.example.ui.components.TrainPilotSecondaryButton(strings.cancelAction, onClick = onDismiss,
                    modifier = Modifier.weight(1f).testTag("health_weight_cancel"))
                com.example.ui.components.TrainPilotPrimaryButton(strings.saveAction,
                    modifier = Modifier.weight(1f).testTag("health_weight_save"), enabled = weight.valid,
                    onClick = {
                        weight.kg?.let { kg ->
                            onSubmit(editing?.id, kg, parseWeightEntryLocalDate(dateText, today).format(dotFormatter))
                        }
                    })
            }
        }
    )
}
