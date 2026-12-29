package com.repforge.app.ui.journal

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.model.measurementNumber
import java.util.Locale

/** The editor draft stores metric values. Keep the local text while the user is still typing. */
@Composable
internal fun JournalMeasurementDropdown(
    value: String,
    label: String,
    tag: String,
    enabled: Boolean,
    metricPerUnit: Double,
    choices: List<String>,
    customLabel: String,
    onChange: (String) -> Unit
) {
    var lastWritten by remember(tag, metricPerUnit) { mutableStateOf<String?>(null) }
    var fieldText by remember(tag, metricPerUnit) { mutableStateOf("") }
    val shown = if (lastWritten == value) fieldText else value.toDoubleOrNull()?.let {
        measurementNumber(it / metricPerUnit, Locale.ROOT, decimals = 5)
    } ?: value
    JournalSetValueDropdown(shown, label, tag, enabled, choices, customLabel) { entry ->
        val metric = if (entry == shown) value else entry.trim().replace(',', '.').toDoubleOrNull()?.let {
            (it * metricPerUnit).toString()
        } ?: entry
        fieldText = entry
        lastWritten = metric
        onChange(metric)
    }
}
