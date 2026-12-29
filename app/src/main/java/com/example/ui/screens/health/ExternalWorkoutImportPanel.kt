package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.example.ui.components.OperationFeedbackKind
import com.example.ui.components.OperationFeedbackLine
import com.example.ui.components.TrainPilotAlertDialog
import com.example.ui.components.TrainPilotFilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.text.font.FontWeight
import com.example.ui.theme.LocalTrainPilotPalette
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import com.repforge.app.ui.theme.TrainPilotTextButton as TextButton
import com.example.ui.components.TrainPilotSwitch as Switch
import androidx.compose.ui.Alignment
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.repforge.app.*
import com.repforge.app.ui.theme.TrainPilotOutlinedButton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Reads only candidates already published by the existing health sync. No separate provider worker. */
@Composable
internal fun ExternalWorkoutImportPanel(language: AppLanguage, enabled: Boolean,
    samsungEnabled: Boolean = NativePrivacyControls.enabled(LocalContext.current, NativePrivacyControls.SAMSUNG_HEALTH)) {
    val context = LocalContext.current.applicationContext
    var open by remember { mutableStateOf(false) }
    var auto by remember { mutableStateOf(ExternalWorkoutAutoImport.enabled(context)) }
    var saveError by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(tr(language, "Automatikus edzésimport", "Automatic workout import", "Automatischer Trainingsimport", "Import automat de antrenamente"))
            Text(tr(language,
                "Legfeljebb 30 napos edzések az egészségszinkronból; engedélyezett Health Connect háttérszinkronban is. Átfedésnél nincs mentés.",
                "Workouts up to 30 days old from health sync, including permitted Health Connect background sync. Overlaps are not saved.",
                "Bis zu 30 Tage alte Trainings aus der Gesundheitssynchronisierung, auch bei erlaubtem Health-Connect-Hintergrundsync. Überschneidungen werden nicht gespeichert.",
                "Antrenamente de cel mult 30 de zile din sincronizare, inclusiv Health Connect în fundal dacă este permis. Suprapunerile nu sunt salvate."))
        }
        Switch(checked = auto, onCheckedChange = { value ->
            saveError = !ExternalWorkoutAutoImport.setEnabled(context, value)
            auto = ExternalWorkoutAutoImport.enabled(context)
        }, modifier = Modifier.testTag("external_workout_auto_import"))
    }
    if (saveError) Text(tr(language, "A beállítás nem menthető.", "Setting could not be saved.", "Einstellung konnte nicht gespeichert werden.", "Setarea nu a putut fi salvată."))
    TrainPilotOutlinedButton(onClick = { open = true }, enabled = enabled,
        modifier = Modifier.fillMaxWidth().testTag("external_workout_import")) {
        Text(tr(language, "Külső edzések importálása", "Import external workouts", "Externe Trainings importieren", "Importă antrenamente externe"))
    }
    if (open) key(samsungEnabled) { ExternalWorkoutImportDialog(language, context, samsungEnabled) { open = false } }
}

/** Keep selected filters readable, and disable interaction only while a query/import is busy. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ExternalWorkoutFilters(
    language: AppLanguage, provider: String, days: Long, samsungEnabled: Boolean, busy: Boolean,
    onProvider: (String) -> Unit, onDays: (Long) -> Unit
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            TrainPilotFilterChip(selected = provider == HealthJournalStore.HC, enabled = !busy,
                onClick = { if (!busy && provider != HealthJournalStore.HC) onProvider(HealthJournalStore.HC) },
                label = { Text("Health Connect") }, liveGlass = false,
                modifier = Modifier.testTag("external_provider_hc"))
            if (samsungEnabled) TrainPilotFilterChip(selected = provider == HealthJournalStore.SAMSUNG, enabled = !busy,
                onClick = { if (!busy && provider != HealthJournalStore.SAMSUNG) onProvider(HealthJournalStore.SAMSUNG) },
                label = { Text("Samsung Health") }, liveGlass = false,
                modifier = Modifier.testTag("external_provider_samsung"))
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (n in listOf(7L, 30L)) TrainPilotFilterChip(selected = days == n, enabled = !busy,
                onClick = { if (!busy && days != n) onDays(n) },
                label = { Text(tr(language, "$n nap", "$n days", "$n Tage", "$n zile")) },
                liveGlass = false, modifier = Modifier.testTag("external_days_$n"))
        }
    }
}

@Composable
private fun ExternalWorkoutImportDialog(language: AppLanguage, context: android.content.Context, samsungEnabled: Boolean, close: () -> Unit) {
    val scope = rememberCoroutineScope()
    val palette = LocalTrainPilotPalette.current
    val listState = rememberLazyListState()
    var provider by remember { mutableStateOf(HealthJournalStore.HC) }
    var days by remember { mutableStateOf(7L) }
    var before by remember { mutableStateOf(0L) }
    var beforeTime by remember { mutableStateOf(0L) }
    var page by remember { mutableStateOf<ExternalWorkoutPage?>(null) }
    var sourceLabels by remember { mutableStateOf(emptyMap<String, String>()) }
    var busy by remember { mutableStateOf(true) }
    var readFailed by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf(emptyMap<ExternalWorkoutIdentity, ExternalWorkoutImport.Outcome>()) }
    var review by remember { mutableStateOf<ExternalWorkout?>(null) }
    var targets by remember { mutableStateOf(emptyList<com.repforge.app.data.db.WorkoutHistoryEntity>()) }
    val error = tr(language, "Nem olvasható. Ellenőrizd az engedélyeket, majd szinkronizálj.", "Cannot read. Check permissions, then sync.", "Nicht lesbar. Berechtigungen prüfen und synchronisieren.", "Nu se poate citi. Verifică permisiunile, apoi sincronizează.")
    val processing = tr(language, "Feldolgozás…", "Processing…", "Verarbeitung…", "Se procesează…")

    fun showReadError() {
        readFailed = true
        // The error is the first item. Override key-based position retention in the next layout.
        listState.requestScrollToItem(0)
    }

    LaunchedEffect(provider, days, before, beforeTime) {
        busy = true
        page = null
        readFailed = false
        try {
            listState.scrollToItem(0)
            val selectedProvider = provider
            val requestedDays = days
            val (loadedPage, labels) = withContext(Dispatchers.IO) {
                val ticket = NativeDataReplacement.continuationForCurrentData(context)
                check(ExternalWorkoutImport.hasReadGrant(context, selectedProvider) { ticket.requireCurrent(context) })
                val journal = HealthJournalStore.get(context)
                val generation = journal.generation()
                val today = LocalDate.now()
                val result = journal.externalWorkoutPage(today.minusDays(requestedDays - 1).toString(),
                    today.toString(), context.packageName, before, beforeTime, provider = selectedProvider)
                ticket.requireCurrent(context)
                check(journal.generation() == generation && journal.pendingRestore().isEmpty())
                val labels = result.workouts.map { it.identity.source }.distinct().associateWith { source ->
                    healthSourceAppLabel(context.packageManager, source)
                }
                result to labels
            }
            sourceLabels = labels
            page = loadedPage
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { showReadError() }
        finally { busy = false }
    }
    TrainPilotAlertDialog(onDismissRequest = { if (!busy) close() },
        modifier = Modifier.testTag("external_workout_dialog"),
        title = { Text(tr(language, "Külső edzések", "External workouts", "Externe Trainings", "Antrenamente externe"), fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(state = listState, modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp)
                .testTag("external_workout_list"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (readFailed) item(key = "message") {
                    OperationFeedbackLine(OperationFeedbackKind.FAILED, error, color = palette.textPrimary)
                }
                item(key = "intro") {
                    Text(tr(language, "A korábban szinkronizált edzések. Frissítéshez használd az Egészség szinkronizálását.",
                        "Previously synced workouts. Use Health sync to refresh.", "Bereits synchronisierte Trainings. Zum Aktualisieren Gesundheit synchronisieren.",
                        "Antrenamente sincronizate anterior. Actualizează prin sincronizarea Sănătate."))
                }
                item(key = "filters") {
                    ExternalWorkoutFilters(language, provider, days, samsungEnabled, busy,
                        onProvider = { provider = it; before = 0; beforeTime = 0 },
                        onDays = { days = it; before = 0; beforeTime = 0 })
                }
                if (!busy && page?.workouts?.isEmpty() == true) item(key = "empty") {
                    Text(tr(language, "Nincs edzés ezen az oldalon.", "No workouts on this page.", "Keine Trainings auf dieser Seite.", "Nu există antrenamente pe această pagină."))
                }
                items(page?.workouts.orEmpty(), key = { "workout_" + ExternalWorkoutImport.localId(it.identity) }) { workout ->
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            HorizontalDivider(color = palette.cardBorder.copy(alpha = .55f))
                            val date = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault())
                                .format(Instant.ofEpochMilli(workout.startMs))
                            Text(workout.title ?: tr(language, "Külső edzés", "External workout", "Externes Training", "Antrenament extern"),
                                style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                            val source = sourceLabels[workout.identity.source] ?: workout.identity.source
                            Text("$date · ${workout.elapsedMs / 60_000} min · $source", color = palette.textSecondary)
                            val outcome = results[workout.identity]
                            if (outcome != null) Text(importOutcome(language, outcome))
                            if (outcome == ExternalWorkoutImport.Outcome.REVIEW_OVERLAP) {
                                TextButton(enabled = !busy, onClick = {
                                    readFailed = false
                                    busy = true
                                    scope.launch {
                                        try {
                                            targets = withContext(Dispatchers.IO) {
                                                com.repforge.app.data.db.TrainPilotDatabase.getInstance(context).workoutHistoryDao()
                                                    .externalOverlapCandidates(ExternalWorkoutImport.localId(workout.identity), workout.startMs, workout.endMs)
                                            }
                                            review = workout
                                        } catch (cancelled: CancellationException) { throw cancelled }
                                        catch (_: Exception) { showReadError() }
                                        finally { busy = false }
                                    }
                                }) { Text(tr(language, "Átfedés feloldása", "Resolve overlap", "Überschneidung klären", "Rezolvă suprapunerea")) }
                            }
                            TrainPilotOutlinedButton(enabled = !busy && outcome !in setOf(
                                ExternalWorkoutImport.Outcome.IMPORTED, ExternalWorkoutImport.Outcome.UPDATED, ExternalWorkoutImport.Outcome.ALREADY_IMPORTED,
                                ExternalWorkoutImport.Outcome.LOCALLY_DELETED, ExternalWorkoutImport.Outcome.REVIEW_OVERLAP),
                                onClick = {
                                    readFailed = false
                                    busy = true
                                    scope.launch {
                                        try {
                                            val result = ExternalWorkoutImport.importSelected(context, workout.identity, workout.modifiedMs)
                                            results = results + (workout.identity to result)
                                        } catch (cancelled: CancellationException) { throw cancelled }
                                        catch (_: Exception) { showReadError() }
                                        finally { busy = false }
                                    }
                                }) { Text(tr(language, "Importálás", "Import", "Importieren", "Importă")) }
                        }
                    }
                val next = page
                if (next != null && next.next != 0L) item(key = "next") {
                    TrainPilotOutlinedButton(enabled = !busy, onClick = {
                        before = next.next; beforeTime = next.nextTime
                    }, modifier = Modifier.fillMaxWidth()) { Text(tr(language, "Következő oldal", "Next page", "Nächste Seite", "Pagina următoare")) }
                }
            }
        },
        confirmButton = {
            if (busy && review == null) {
                OperationFeedbackLine(OperationFeedbackKind.RUNNING, processing, color = palette.textPrimary)
            }
            TextButton(enabled = !busy, onClick = close, modifier = Modifier.testTag("external_workout_close")) {
                Text(tr(language, "Bezárás", "Close", "Schließen", "Închide"), color = palette.primary)
            }
        })
    review?.let { workout ->
        fun resolve(target: String?, separate: Boolean) {
            busy = true
            scope.launch {
                try {
                    results = results + (workout.identity to ExternalWorkoutImport.importSelected(
                        context, workout.identity, workout.modifiedMs, target, separate))
                    review = null
                } catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) {
                    review = null
                    showReadError()
                }
                finally { busy = false }
            }
        }
        TrainPilotAlertDialog(onDismissRequest = { if (!busy) review = null },
            modifier = Modifier.testTag("external_workout_overlap_dialog"),
            title = { Text(tr(language, "Ugyanaz az edzés?", "Same workout?", "Dasselbe Training?", "Același antrenament?")) },
            text = {
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    item(key = "intro") {
                        Text(tr(language, "Csak akkor társítsd, ha biztosan ugyanaz az edzés. Külön edzésként is menthető.",
                            "Link only if you know this is the same workout. You can also keep it separate.",
                            "Nur bei sicherer Übereinstimmung verknüpfen. Separates Training ist möglich.",
                            "Asociază doar dacă ești sigur că este același antrenament. Poți salva separat."))
                    }
                    items(targets, key = { "target_" + it.id }) { target ->
                        TrainPilotOutlinedButton(enabled = !busy, onClick = { resolve(target.id, false) },
                            modifier = Modifier.fillMaxWidth()) {
                            Text("${target.programName.ifBlank { target.dayName }} · ${com.example.model.displayWorkoutStart(target.started, language) ?: target.started}")
                        }
                    }
                    item(key = "separate") {
                        TrainPilotOutlinedButton(enabled = !busy, onClick = { resolve(null, true) },
                            modifier = Modifier.fillMaxWidth()) {
                            Text(tr(language, "Külön edzésként mentés", "Save separately", "Separat speichern", "Salvează separat"))
                        }
                    }
                }
            },
            confirmButton = {
                if (busy) OperationFeedbackLine(OperationFeedbackKind.RUNNING, processing, color = palette.textPrimary)
                TextButton(enabled = !busy, onClick = { review = null }) {
                    Text(tr(language, "Mégse", "Cancel", "Abbrechen", "Anulează"), color = palette.primary)
                }
            })
    }
}

private fun importOutcome(language: AppLanguage, outcome: ExternalWorkoutImport.Outcome): String = when (outcome) {
    ExternalWorkoutImport.Outcome.IMPORTED -> tr(language, "Naplóba mentve", "Saved to journal", "Im Protokoll gespeichert", "Salvat în jurnal")
    ExternalWorkoutImport.Outcome.UPDATED -> tr(language, "Forrásadat frissítve", "Source data updated", "Quelldaten aktualisiert", "Datele sursei actualizate")
    ExternalWorkoutImport.Outcome.ALREADY_IMPORTED -> tr(language, "Már importálva", "Already imported", "Bereits importiert", "Deja importat")
    ExternalWorkoutImport.Outcome.LOCALLY_DELETED -> tr(language, "Korábban törölve", "Previously deleted", "Zuvor gelöscht", "Șters anterior")
    ExternalWorkoutImport.Outcome.REVIEW_OVERLAP -> tr(language, "Átfedő edzés – nincs összevonás", "Overlapping workout – not merged", "Überlappendes Training – nicht zusammengeführt", "Antrenament suprapus – necombinat")
    ExternalWorkoutImport.Outcome.UNAVAILABLE -> tr(language, "Nem elérhető", "Unavailable", "Nicht verfügbar", "Indisponibil")
    ExternalWorkoutImport.Outcome.CHANGED -> tr(language, "Megváltozott – frissíts", "Changed – refresh", "Geändert – aktualisieren", "Modificat – actualizează")
}
