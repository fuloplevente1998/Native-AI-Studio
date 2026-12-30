package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.localization.LocalTrainPilotStrings
import com.example.model.AppLanguage
import com.example.ui.screens.SettingsActionRowCard
import com.example.ui.theme.LocalTrainPilotPalette
import com.repforge.app.data.store.MeasurementUnitPreferences
import com.repforge.app.localization.I18nOverlay
import com.repforge.app.ui.theme.SoftShape
import com.repforge.app.ui.theme.trainPilotClickable
import com.repforge.shared.DistanceUnit
import com.repforge.shared.HeightUnit
import com.repforge.shared.MeasurementUnits
import com.repforge.shared.WeightUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

internal val LocalMeasurementUnits = staticCompositionLocalOf { MeasurementUnits.METRIC }

@Composable
internal fun rememberMeasurementUnits(): MeasurementUnits {
    val context = LocalContext.current.applicationContext
    val flow = remember(context) { MeasurementUnitPreferences.observe(context) }
    return flow.collectAsStateWithLifecycle(initialValue = MeasurementUnits.METRIC).value
}

@Composable
internal fun MeasurementUnitsRow(testTag: String) {
    val units = LocalMeasurementUnits.current
    val strings = LocalTrainPilotStrings.current
    val palette = LocalTrainPilotPalette.current
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var draft by remember { mutableStateOf<MeasurementUnits?>(null) }
    var saving by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    val labels = unitLabels()
    SettingsActionRowCard(labels.title, "${units.weight.symbol} · ${units.height.symbol} · ${units.distance.symbol}",
        badgeText = "", onClick = { failed = false; draft = units }, testTag = testTag)

    val editing = draft ?: return
    TrainPilotFormSheet(
        onDismissRequest = { if (!saving) draft = null },
        containerColor = palette.surfaceCard,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textSecondary,
        title = { Text(labels.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                UnitOptions(labels, editing, enabled = !saving, inline = false) { draft = it }
                if (failed) Text(labels.error)
            }
        },
        confirmButton = {
            TrainPilotPrimaryButton(strings.saveAction, enabled = !saving,
                modifier = Modifier.fillMaxWidth().testTag("measurement_units_save"), onClick = {
                    saving = true
                    failed = false
                    scope.launch {
                        try {
                            saveMeasurementUnits(context, editing)
                            draft = null
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            failed = true
                        } finally {
                            saving = false
                        }
                    }
                })
        }
    )
}

private suspend fun saveMeasurementUnits(context: android.content.Context, units: MeasurementUnits) {
    MeasurementUnitPreferences.save(context, units)
    com.repforge.app.WearSyncRepository.refreshWatchHomeAsync(context)
}

// A single first-run form owns its draft. Read the persisted choice before enabling
// edits, then keep the last acknowledged value for rollback, even on fast changes.
internal class ProfileUnitEditor(private val context: android.content.Context, private val scope: CoroutineScope) {
    var units by mutableStateOf<MeasurementUnits?>(null)
        private set
    var saving by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)
        private set

    fun load() {
        if (units != null || saving) return
        failed = false
        saving = true
        scope.launch {
            try {
                units = MeasurementUnitPreferences.observe(context).first()
            } catch (_: java.io.IOException) {
                failed = true
            } finally {
                saving = false
            }
        }
    }

    fun select(next: MeasurementUnits) {
        val previous = units ?: return
        if (saving || previous == next) return
        units = next
        saving = true
        failed = false
        scope.launch {
            try {
                saveMeasurementUnits(context, next)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                units = previous
                failed = true
            } finally {
                saving = false
            }
        }
    }
}

@Composable
internal fun rememberProfileUnitEditor(): ProfileUnitEditor {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val editor = remember(context, scope) { ProfileUnitEditor(context, scope) }
    LaunchedEffect(editor) { editor.load() }
    return editor
}

private data class UnitLabels(val title: String, val weight: String, val height: String, val distance: String,
    val error: String, val loadError: String)

@Composable
private fun unitLabels(): UnitLabels {
    val language = LocalTrainPilotStrings.current.language
    fun tr(hu: String, en: String, de: String, ro: String) = when (language) {
        AppLanguage.HU -> hu
        AppLanguage.EN -> I18nOverlay.en(en)
        AppLanguage.DE -> de
        AppLanguage.RO -> ro
    }
    return UnitLabels(
        tr("Mértékegységek", "Measurement units", "Maßeinheiten", "Unități de măsură"),
        tr("Súly", "Weight", "Gewicht", "Greutate"),
        tr("Magasság", "Height", "Größe", "Înălțime"),
        tr("Távolság", "Distance", "Entfernung", "Distanță"),
        tr("A beállítást nem sikerült menteni.", "Couldn’t save the setting.",
            "Die Einstellung konnte nicht gespeichert werden.", "Setarea nu a putut fi salvată."),
        tr("Az adatok nem tölthetők be. Próbáld újra.", "Could not load data. Try again.",
            "Daten konnten nicht geladen werden. Bitte erneut versuchen.", "Datele nu au putut fi încărcate. Încearcă din nou.")
    )
}

@Composable
internal fun ProfileUnitPicker(editor: ProfileUnitEditor, enabled: Boolean) {
    val labels = unitLabels()
    val palette = LocalTrainPilotPalette.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    val shape = SoftShape(14.dp)
    val units = editor.units
    if (units == null) {
        Text(if (editor.failed) labels.loadError else labels.title,
            Modifier.fillMaxWidth().heightIn(min = 56.dp)
                .trainPilotClickable(shape, enabled = editor.failed && enabled) { editor.load() }.padding(12.dp),
            color = palette.textPrimary)
        return
    }
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("onboarding_measurement_units")
        .trainPilotClickable(shape) { expanded = !expanded }.padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        BoxWithConstraints(Modifier.weight(1f)) {
            val summary = "${units.weight.symbol} · ${units.height.symbol} · ${units.distance.symbol}"
            if (maxWidth < 248.dp * LocalDensity.current.fontScale) {
                Column {
                    Text(labels.title, color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold)
                    Text(summary, color = palette.primary, style = MaterialTheme.typography.labelMedium)
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(labels.title, Modifier.weight(1f), color = palette.textPrimary,
                        style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Text(summary, color = palette.primary, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, null, tint = palette.primary)
    }
    if (expanded) {
        Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            UnitOptions(labels, units, enabled, inline = true, onChange = editor::select)
        }
    }
    if (editor.failed) Text(labels.error, Modifier.padding(12.dp), color = palette.textPrimary)
}

@Composable
private fun UnitOptions(labels: UnitLabels, units: MeasurementUnits, enabled: Boolean,
    inline: Boolean, onChange: (MeasurementUnits) -> Unit) {
    UnitChoices(labels.weight, "weight", WeightUnit.entries, units.weight, WeightUnit::symbol, enabled, inline) {
        onChange(units.copy(weight = it))
    }
    UnitChoices(labels.height, "height", HeightUnit.entries, units.height, HeightUnit::symbol, enabled, inline) {
        onChange(units.copy(height = it))
    }
    UnitChoices(labels.distance, "distance", DistanceUnit.entries, units.distance, DistanceUnit::symbol, enabled, inline) {
        onChange(units.copy(distance = it))
    }
}

@Composable
private fun <T> UnitChoices(
    title: String, key: String, options: List<T>, selected: T, symbol: (T) -> String, enabled: Boolean,
    inline: Boolean, onSelect: (T) -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val compact = inline && maxWidth >= 280.dp * LocalDensity.current.fontScale
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (!compact) Text(title, color = LocalTrainPilotPalette.current.textPrimary)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                if (compact) Text(title, Modifier.weight(1.2f), color = LocalTrainPilotPalette.current.textPrimary,
                    style = MaterialTheme.typography.bodyMedium)
                options.forEach { option ->
                    val marked = selected == option
                    TrainPilotFilterChip(selected = marked, enabled = enabled, onClick = { onSelect(option) },
                        horizontalPadding = if (inline) 6.dp else 12.dp,
                        label = { Text(if (inline && marked) "✓ ${symbol(option)}" else symbol(option)) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("measurement_units_${key}_$option"))
                }
            }
        }
    }
}
