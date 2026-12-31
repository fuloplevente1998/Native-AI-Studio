package com.example.ui.screens

import com.example.model.label
import com.example.model.localWorkoutDateTimeLabel
import com.example.model.savedPaceLabel
import com.example.ui.components.LocalMeasurementUnits
import com.repforge.app.ui.theme.TrainPilotCardSpacing

import com.repforge.app.ui.theme.trainPilotBorder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.example.ui.components.TrainPilotAlertDialog as AlertDialog
import androidx.compose.material3.TextButton
import com.repforge.app.ui.journal.RecordedKilometers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.localization.LocalizedStrings
import com.example.ui.components.NativeWorkoutRouteMapBox
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.trainPilotScreenBackdrop
import com.example.ui.theme.glassTile
import com.example.ui.theme.trainPilotGlassRim
import com.example.ui.viewmodel.TrainPilotUiState

/**
 * 3. EDZÉSÚTVONAL (Mockup 3/4 #3 - Margitsziget 1,62 km)
 */
@Composable
fun LogRouteMapScreen(
    uiState: TrainPilotUiState,
    strings: LocalizedStrings,
    onBack: () -> Unit
) {
    val palette = LocalTrainPilotPalette.current
    val unit = LocalMeasurementUnits.current.distance
    val workout = uiState.loggedWorkouts.firstOrNull { it.id == uiState.selectedLogWorkoutId }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .trainPilotScreenBackdrop(palette)
            .padding(horizontal = TrainPilotCardSpacing.ScreenGutter, vertical = 16.dp)
            .testTag("log_route_map_screen"),
        verticalArrangement = Arrangement.spacedBy(TrainPilotCardSpacing.CardGap)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.routeMapTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary,
                maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
            )
            com.example.ui.components.TrainPilotRedCloseButton(onClick = onBack, testTag = "close_route_map_button")
        }

        val map: @Composable (Modifier) -> Unit = { modifier ->
            NativeWorkoutRouteMapBox(
                modifier = modifier,
                interactiveControls = true, routeKeys = workout?.routeKeys.orEmpty(), fitRecordedRoute = true
            )
        }
        val details: @Composable () -> Unit = {
        Surface(
            shape = SoftShape(22.dp),
            color = palette.glassTile(palette.surfaceCard),
            modifier = Modifier
                .fillMaxWidth()
                .trainPilotGlassRim(palette, SoftShape(22.dp))
                .trainPilotBorder(1.25.dp, palette.sectionBorder, SoftShape(22.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.DirectionsRun,
                            contentDescription = null,
                            tint = palette.success,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = workout?.distanceKm?.takeIf { it > 0 }?.let { unit.label(it * 1000.0, uiState.language) } ?: "— ${unit.symbol}",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                    }
                    Surface(
                        shape = SoftShape(10.dp),
                        color = palette.success.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = workout?.paceLabel?.takeIf(String::isNotBlank)?.let(unit::savedPaceLabel) ?: "— /${unit.symbol}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.success,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
                Text(
                    text = if (workout?.routeKeys.isNullOrEmpty()) trL(uiState.language, "Ehhez az edzéshez nincs rögzített útvonal.", "No recorded route for this workout.", "Für dieses Training gibt es keine aufgezeichnete Route.", "Nu există traseu înregistrat pentru acest antrenament.") else trL(uiState.language, "Privát, rögzített GPS-útvonal", "Private recorded GPS route", "Private aufgezeichnete GPS-Route", "Traseu GPS privat înregistrat"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary
                )
                Text(
                    text = workout?.localWorkoutDateTimeLabel(uiState.language) ?: trL(uiState.language, "Nincs dátum", "No date", "Kein Datum", "Fără dată"),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                HorizontalDivider(color = palette.cardBorder)
                val keys = workout?.routeKeys.orEmpty()
                if (keys.isNotEmpty()) {
                    val title = trL(uiState.language, "Kilométerenkénti részidők", "Kilometre splits", "Kilometerzeiten", "Timpi pe kilometru")
                    var show by remember(workout?.id, keys) { mutableStateOf(false) }
                    TextButton(onClick = { show = true }, modifier = Modifier.testTag("recorded_kilometers")) {
                        Text(title)
                    }
                    if (show) {
                        val context = androidx.compose.ui.platform.LocalContext.current.applicationContext
                        var loading by remember { mutableStateOf(true) }
                        var rows by remember { mutableStateOf<List<String>?>(null) }
                        androidx.compose.runtime.LaunchedEffect(keys) {
                            rows = withContext(Dispatchers.IO) {
                                runCatching { RecordedKilometers.read(context.noBackupFilesDir, keys) }.getOrNull()
                            }
                            loading = false
                        }
                        AlertDialog(onDismissRequest = { show = false }, title = { Text(title) },
                            text = {
                                val result = rows
                                when {
                                    loading -> Text("…")
                                    result == null -> Text(trL(uiState.language, "Hiányos vagy nem elérhető GPS-útvonal.",
                                        "GPS route incomplete or unavailable.", "GPS-Route unvollständig oder nicht verfügbar.",
                                        "Traseu GPS incomplet sau indisponibil."))
                                    result.isEmpty() -> Text(trL(uiState.language, "A GPS-útvonal rövidebb egy kilométernél.",
                                        "The GPS route is shorter than one kilometre.", "Die GPS-Route ist kürzer als ein Kilometer.",
                                        "Traseul GPS este mai scurt de un kilometru."))
                                    else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        items(result) { row -> Text(row, style = MaterialTheme.typography.titleMedium) }
                                    }
                                }
                            },
                            confirmButton = { TextButton(onClick = { show = false }) { Text("OK") } })
                    }
                }
            }
        }
        }
        if (com.example.ui.components.landscapeWindow()) {
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                map(Modifier.weight(1.2f).fillMaxSize())
                Column(Modifier.weight(1f).verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                    details()
                }
            }
        } else {
            map(Modifier.fillMaxWidth().weight(1f))
            details()
        }
    }
}
