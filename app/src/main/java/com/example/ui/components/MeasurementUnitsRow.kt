package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.localization.LocalTrainPilotStrings
import com.example.model.AppLanguage
import com.example.ui.screens.settings.SettingsActionRowCard
import com.example.ui.theme.LocalTrainPilotPalette
import com.repforge.app.data.store.MeasurementUnitPreferences
import com.repforge.app.localization.I18nOverlay
import com.repforge.shared.DistanceUnit
import com.repforge.shared.HeightUnit
import com.repforge.shared.MeasurementUnits
import com.repforge.shared.WeightUnit
import kotlinx.coroutines.CancellationException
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

    fun tr(hu: String, en: String, de: String, ro: String) = when (strings.language) {
        AppLanguage.HU -> hu
        AppLanguage.EN -> I18nOverlay.en(en)
        AppLanguage.DE -> de
        AppLanguage.RO -> ro
    }

    val title = tr("Mértékegységek", "Measurement units", "Maßeinheiten", "Unități de măsură")
    SettingsActionRowCard(title, "${units.weight.symbol} · ${units.height.symbol} · ${units.distance.symbol}",
        badgeText = "", onClick = { failed = false; draft = units }, testTag = testTag)

    val editing = draft ?: return
    TrainPilotFormSheet(
        onDismissRequest = { if (!saving) draft = null },
        containerColor = palette.surfaceCard,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textSecondary,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                UnitChoices(tr("Súly", "Weight", "Gewicht", "Greutate"), "weight", WeightUnit.entries,
                    editing.weight, WeightUnit::symbol, !saving) { draft = editing.copy(weight = it) }
                UnitChoices(tr("Magasság", "Height", "Größe", "Înălțime"), "height", HeightUnit.entries,
                    editing.height, HeightUnit::symbol, !saving) { draft = editing.copy(height = it) }
                UnitChoices(tr("Távolság", "Distance", "Entfernung", "Distanță"), "distance", DistanceUnit.entries,
                    editing.distance, DistanceUnit::symbol, !saving) { draft = editing.copy(distance = it) }
                if (failed) Text(tr("A beállítást nem sikerült menteni.", "Couldn’t save the setting.",
                    "Die Einstellung konnte nicht gespeichert werden.", "Setarea nu a putut fi salvată."))
            }
        },
        confirmButton = {
            TrainPilotPrimaryButton(strings.saveAction, enabled = !saving,
                modifier = Modifier.fillMaxWidth().testTag("measurement_units_save"), onClick = {
                    saving = true
                    failed = false
                    scope.launch {
                        try {
                            MeasurementUnitPreferences.save(context, editing)
                            draft = null
                            com.repforge.app.WearSyncRepository.refreshWatchHomeAsync(context)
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

@Composable
private fun <T> UnitChoices(
    title: String, key: String, options: List<T>, selected: T, symbol: (T) -> String, enabled: Boolean, onSelect: (T) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { option ->
                TrainPilotFilterChip(selected = selected == option, enabled = enabled, onClick = { onSelect(option) },
                    label = { Text(symbol(option)) }, modifier = Modifier.weight(1f).testTag("measurement_units_${key}_$option"))
            }
        }
    }
}
