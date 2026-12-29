package com.repforge.app.wear

import com.repforge.shared.DistanceUnit
import com.repforge.shared.WeightUnit
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.Text
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight

@Composable
internal fun MiniJournalScreen(
    home: WatchHomeSnapshot?,
    onRefresh: () -> Unit,
    onOpenPhone: () -> Unit,
    backLabel: String,
    onBack: () -> Unit,
    mainPage: Boolean = false,
    onSelect: (MiniJournalWorkout) -> Unit,
) {
    val items = home?.recentWorkouts.orEmpty()
    // 2808: the swipe page shows the pre-#368 journal again (user preference); only the back
    // label differs. The #368 duration stays on the date line when it is real (> 0).
    RoundList(wearText("Mini napló")) {
        centerItem { JournalText(wearText("Mentett telefonos edzések · offline másolat"), size = 10) }

        if (items.isEmpty()) {
            val message =
                when {
                    home == null -> wearText("Várakozás a telefonos napló szinkronizálására.")
                    !home.journalAvailable ->
                        wearText("A telefon legutóbbi adatcsomagja még nem tartalmaz Mini naplót. Frissítsd és nyisd meg a telefonos TrainPilotot.")
                    else -> wearText("A telefonos naplóban még nincs átadható, befejezett edzés.")
                }
            centerItem {
                JournalText(message, size = 12)
            }
        }
        if (home?.phoneVersion?.isNotBlank() == true) {
            centerItem { JournalText("Telefon: ${home.phoneVersion}", size = 10) }
        }
        items.forEach { item ->
            centerItem {
                Pill(
                    "${miniJournalDate(item.started)}${item.durationSeconds.takeIf { it > 0 }?.let { " · " + formatSeconds(it) } ?: ""}\n${item.dayName}",
                    modifier = Modifier.fillMaxWidth(.84f).testTag("wear-journal-entry"),
                    tone = Card,
                    size = 12,
                    height = 47,
                    lines = Int.MAX_VALUE,
                ) {
                    onSelect(item)
                }
            }
        }

        centerItem { Pill(wearText("Frissítés"), tone = Secondary, onClick = onRefresh) }

        centerItem { Pill(wearText("Telefon megnyitása"), tone = Secondary, onClick = onOpenPhone) }

        centerItem { Pill(backLabel, tone = Secondary, onClick = onBack) }
    }
}

internal fun LazyListScope.MiniJournalMetrics(
    title: String,
    metrics: MiniJournalMetric,
    watch: Boolean,
) {
    centerItem { JournalText(title, Gold, 12) }
    val avg = miniNumber(metrics.averageHeartRate, 1)
    val max = miniNumber(metrics.maxHeartRate)
    if (avg != null || max != null) {
        centerItem {
            JournalText(
                "Pulzus: ${avg ?: "—"} / ${max ?: "—"} bpm",
                color = White,
                size = 12,
            )
        }
    }
    if (watch) {
        miniNumber(metrics.totalCalories)?.let { value ->
            centerItem {
                JournalText(
                    wearFormat("Összes mért energia: %s kcal",value),
                    color = White,
                    size = 12,
                )
            }
        }
        miniNumber(metrics.activeDurationSeconds)?.let { value ->
            centerItem { JournalText(wearFormat("Órás mérési idő: %s s",value), size = 11) }
        }
    } else {
        miniNumber(metrics.workoutCalories)?.let { value ->
            centerItem {
                JournalText(
                    wearFormat("Edzéskalória: %s kcal",value),
                    color = White,
                    size = 12,
                )
            }
        }
        miniNumber(metrics.totalCalories)?.let { value ->
            centerItem { JournalText(wearFormat("Ablak összenergiája: %s kcal",value), size = 11) }
        }
        miniNumber(metrics.activeCalories)?.let { value ->
            centerItem { JournalText(wearFormat("Aktív energia: %s kcal",value), size = 11) }
        }
        miniNumber(metrics.exerciseMinutes)?.let { value ->
            centerItem { JournalText(wearFormat("Egészségapp edzésideje: %s perc",value), size = 11) }
        }
    }
    miniNumber(metrics.steps)?.let { centerItem { JournalText(wearFormat("Lépések: %s",it), size = 11) } }
    if (metrics.partial) centerItem { JournalText(wearText("Részleges órás mérés"), Gold, 10) }
}

@Composable
internal fun MiniJournalDetailScreen(
    item: MiniJournalWorkout?,
    backLabel: String,
    onBack: () -> Unit,
) {
    val units = LocalWearMeasurementUnits.current
    RoundList(wearText("Edzésnapló")) {
        if (item == null) {
            centerItem {
                JournalText(
                    wearText("Ez az edzés már nincs a szinkronizált listában."),
                    size = 12,
                )
            }
        } else {
            centerItem { JournalText(item.dayName, White, 16, FontWeight.SemiBold) }
            centerItem { JournalText(miniJournalDate(item.started), size = 11) }
            centerItem {
                JournalText(
                    wearFormat("%s · %s","${item.durationSeconds / 60} " + wearText("perc"),wearText("${item.exercises.size} gyakorlat")),
                    size = 11,
                )
            }

            if (item.wear != null) {
                MiniJournalMetrics(wearText("TrainPilot óra · Health Services"), item.wear, true)
            } else centerItem { JournalText(wearText("Nem érkezett órás mérési összesítés"), size = 11) }
            if (item.healthConnect != null) {
                MiniJournalMetrics(
                    if (item.healthConnect.source == "samsung_health") "Samsung Health"
                    else "Health Connect",
                    item.healthConnect,
                    false,
                )

                centerItem { JournalText(wearText("A két mérés nem adódik össze"), size = 10) }
            }

            centerItem { JournalText(wearText("Elvégzett gyakorlatok"), Gold, 12) }
            if (item.exercises.isEmpty()) {
                centerItem { JournalText(wearText("Nincs rögzített sorozat"), size = 11) }
            }
            item.exercises.forEach { exercise ->
                centerItem {
                    JournalText(
                        exercise.name,
                        color = White,
                        size = 13,
                        weight = FontWeight.SemiBold,
                    )
                }
                exercise.sets.forEach { set ->
                    val details = buildList {
                        if (set.reps.isNotBlank()) add("${set.reps} ${wearText("ism.")}")
                        if (set.weight != null && set.weight > 0.0)
                            add("${wearJournalWeight(set.weight, units.weight)} ${units.weight.symbol}")
                        if (
                            set.leftSeconds != null &&
                                set.rightSeconds != null &&
                                set.leftSeconds > 0.0 &&
                                set.rightSeconds > 0.0
                        )
                            add(
                                "${miniNumber(set.leftSeconds)} / ${miniNumber(set.rightSeconds)} s"
                            )
                        if (set.distanceMeters != null && set.distanceMeters > 0.0)
                            add(if (units.distance == DistanceUnit.KM) "${miniNumber(set.distanceMeters)} m"
                                else units.distance.wearDistanceLabel(set.distanceMeters))
                    }
                    centerItem {
                        JournalText(
                            wearFormat("%d. sorozat • %s", set.number, details.joinToString(" · ").ifBlank { wearText("Kész") }),
                            size = 11,
                        )
                    }
                }
            }
        }

        centerItem { Pill(backLabel, tone = Secondary, onClick = onBack) }
    }
}

/** One decimal as before, a second one only when the recorded weight has it (61.25 kg). */
internal fun wearJournalWeight(value: Double, unit: WeightUnit = WeightUnit.KG): String =
    java.text.NumberFormat.getNumberInstance(java.util.Locale.forLanguageTag("hu-HU"))
        .apply { isGroupingUsed = false; minimumFractionDigits = 1; maximumFractionDigits = 2 }.format(unit.fromKilograms(value))
