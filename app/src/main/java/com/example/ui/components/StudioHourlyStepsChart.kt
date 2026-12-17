package com.example.ui.components

import com.repforge.app.localization.I18nOverlay
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.AppLanguage
import com.example.ui.theme.LocalTrainPilotPalette
import com.repforge.app.HealthJournalStore
import com.repforge.app.HealthConnectRepository
import com.repforge.app.NativeDataReplacement
import com.repforge.app.NativePrivacyControls
import com.repforge.app.SamsungHealthRepository
import com.repforge.app.ui.health.hourlySteps
import com.repforge.app.ui.health.HourlySteps
import com.repforge.app.ui.health.NativeHealthRecords
import com.repforge.app.ui.health.readHourlySteps
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.ensureActive
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

@Composable
internal fun StudioHourlyStepsChart(day: LocalDate, provider: String, origin: String, revision: Long, language: AppLanguage) {
    val context = LocalContext.current.applicationContext
    val palette = LocalTrainPilotPalette.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val lifecycleState by lifecycle.currentStateFlow.collectAsState()
    val visible = lifecycleState.isAtLeast(Lifecycle.State.STARTED)
    val snapshot = key(day, provider, origin, revision, visible) {
        produceState<List<HourlySteps>?>(null) {
            if (!visible) return@produceState
            try {
                val ticket = NativeDataReplacement.continuationForCurrentData(context)
                val result = withContext(Dispatchers.IO) {
                    val zone = ZoneId.systemDefault()
                    val now = Instant.now()
                    val store = HealthJournalStore.get(context)
                    val privacy = if (provider == HealthJournalStore.SAMSUNG) NativePrivacyControls.SAMSUNG_HEALTH
                        else NativePrivacyControls.HEALTH_CONNECT
                    val guard = {
                        coroutineContext.ensureActive()
                        ticket.requireCurrent(context)
                        check(lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
                        NativePrivacyControls.requireEnabled(context, privacy)
                    }
                    val rows = try {
                        guard()
                        when {
                            provider == HealthJournalStore.SAMSUNG && now.atZone(zone).toLocalDate() == day -> {
                                val measured = SamsungHealthRepository.readHourlySteps(
                                    context, day, now.atZone(zone).toLocalDateTime(), guard)
                                hourlySteps(day, zone, now, emptyList()).map { it.copy(count = measured[it.hour]) }
                            }
                            provider == HealthJournalStore.HC -> {
                                if ("READ_STEPS" !in HealthConnectRepository.currentlyGrantedReadKeys(context))
                                    emptyList()
                                else readHourlySteps(NativeHealthRecords(store), day, provider, origin, zone, now)
                            }
                            else -> readHourlySteps(NativeHealthRecords(store), day, provider,
                                origin, zone, now)
                        }.also { guard() }
                    } catch (cancelled: CancellationException) { throw cancelled }
                    catch (_: Exception) { emptyList() }
                    rows.takeIf { list -> list.any { it.count != null } }
                }
                ticket.requireCurrent(context)
                value = result.orEmpty()
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { value = emptyList() }
        }.value
    }
    fun word(hu: String, en: String, de: String, ro: String) = when (language) {
        AppLanguage.HU -> hu
        AppLanguage.EN -> I18nOverlay.en(en)
        AppLanguage.DE -> de
        AppLanguage.RO -> ro
    }
    Text(word("Lépések óránként", "Steps by hour", "Schritte pro Stunde", "Pași pe oră"),
        color = palette.textPrimary, style = MaterialTheme.typography.titleSmall)
    val values = snapshot
    if (values.isNullOrEmpty()) {
        Text(if (values == null) word("Betöltés…", "Loading…", "Wird geladen…", "Se încarcă…")
            else word("Nincs óránkénti adat.", "No hourly data.", "Keine Stundendaten.", "Fără date orare."),
            color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
        return
    }
    Text(if (provider == HealthJournalStore.SAMSUNG) "Samsung Health" else word("Health Connect · mért szakaszok", "Health Connect · measured intervals",
            "Health Connect · gemessene Intervalle", "Health Connect · intervale măsurate"),
        color = palette.textSecondary, style = MaterialTheme.typography.labelSmall)
    var selection by remember(day, provider, origin) { mutableIntStateOf(-1) }
    val active = selection.takeIf { it in 0..23 } ?: (values.indexOfLast { it.count != null }.takeIf { it >= 0 }
        ?: values.indexOfLast { !it.future }.coerceAtLeast(0))
    val fractions = hourlyStepBarFractions(values)
    val entry = values[active]
    val hourLabel = "%02d:00–%02d:00".format(Locale.ROOT, active, active + 1)
    val valueText = when {
        entry.future -> word("Később", "Upcoming", "Später", "Mai târziu")
        entry.count == null -> word("Nincs adat", "No data", "Keine Daten", "Fără date")
        else -> "${entry.count} " + word("lépés", "steps", "Schritte", "pași")
    }
    Canvas(Modifier.fillMaxWidth().height(72.dp).testTag("health_hourly_steps_chart")
        .trainPilotChartTap(day, { x, width -> (x / width * 24f).toInt().coerceIn(0, 23) },
            "$hourLabel · $valueText") { selection = it }
        .semantics {
            customActions = listOf(
                CustomAccessibilityAction(word("Előző óra", "Previous hour", "Vorherige Stunde", "Ora anterioară")) {
                    selection = (active - 1).coerceAtLeast(0); true
                },
                CustomAccessibilityAction(word("Következő óra", "Next hour", "Nächste Stunde", "Ora următoare")) {
                    selection = (active + 1).coerceAtMost(23); true
                }
            )
        }) {
        val pitch = size.width / values.size
        for ((index, row) in values.withIndex()) {
            val fraction = fractions[index]
            val h = when {
                fraction == null -> (if (row.future) 1.dp else 2.dp).toPx()
                fraction == 0f -> 1.dp.toPx()
                else -> size.height * fraction
            }
            val color = when {
                row.hour == active -> palette.primary
                row.count != null -> trainPilotChartMarkColor(false, palette.primary, palette.textSecondary)
                row.future -> palette.cardBorder
                else -> palette.textSecondary.copy(alpha = 0.38f)
            }
            drawRect(color, Offset(pitch * row.hour + pitch * 0.16f, size.height - h),
                Size(pitch * 0.68f, h))
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        listOf("00", "06", "12", "18", "24").forEach {
            Text(it, color = palette.textSecondary, style = MaterialTheme.typography.labelSmall)
        }
    }
    TrainPilotChartInfoLine("$hourLabel · $valueText")
}

/** Unknown and future slots never participate in scaling the measured bars. */
internal fun hourlyStepBarFractions(values: List<HourlySteps>): List<Float?> {
    val maximum = values.mapNotNull { row -> row.count?.takeIf { !row.future && it >= 0L } }
        .maxOrNull()?.coerceAtLeast(1L) ?: 1L
    return values.map { row ->
        row.count?.takeIf { !row.future && it >= 0L }?.let { (it.toDouble() / maximum).toFloat() }
    }
}
