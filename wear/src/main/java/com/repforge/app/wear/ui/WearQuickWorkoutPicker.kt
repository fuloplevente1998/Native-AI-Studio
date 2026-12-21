package com.repforge.app.wear

import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.Text

internal enum class QuickKind {
    OUTDOOR, TIMED, REPS;

    fun title() = WearMenu216.text(name.lowercase())
}

internal fun WatchHomeExercise.quickKind(): QuickKind = when {
    WearMenu216.eligible(this) -> QuickKind.OUTDOOR
    normalizeUnit(repUnit).startsWith("mp") || measurementType in setOf("time", "distance", "gps") -> QuickKind.TIMED
    else -> QuickKind.REPS
}

@Composable
internal fun QuickWorkoutPicker(
    home: WatchHomeSnapshot?,
    active: WearWorkout?,
    canStart: Boolean,
    onBack: () -> Unit,
    onSelect: (WatchHomeExercise) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var page by rememberSaveable { mutableIntStateOf(0) }
    val adding = active?.quickWorkout == true
    val catalog = home?.quickExercises.orEmpty()
    val alreadyInWorkout = active?.queuedOrRecordedExerciseIds.orEmpty()
    var kind by rememberSaveable { mutableStateOf<QuickKind?>(null) }
    val selected = kind
    fun back() {
        if (selected == null) onBack() else {
            kind = null
            page = 0
            query = ""
        }
    }
    BackHandler(enabled = selected != null) { back() }
    val matches =
        remember(catalog, query, adding, alreadyInWorkout, selected) {
            val needle = query.trim()
            catalog.filter { item ->
                item.quickKind() == selected && (needle.isBlank() ||
                    item.name.contains(needle, ignoreCase = true) ||
                    item.id.contains(needle, ignoreCase = true)) &&
                    (!adding || item.id !in alreadyInWorkout)
            }
        }.let { rows ->
            if (selected == QuickKind.OUTDOOR) rows.sortedBy { com.repforge.shared.OutdoorActivities.ids.indexOf(it.id) }
            else rows
        }
    val pageCount = ((matches.size + 11) / 12).coerceAtLeast(1)
    val selectedPage = page.coerceIn(0, pageCount - 1)
    key(selected, selectedPage) {
        RoundList(selected?.title() ?: WearMenu216.text(if (adding) "add" else "quick"),
            quickModes = selected == null && (adding || (active == null && canStart)) && catalog.isNotEmpty()) {
            if (active != null && !adding) {
                centerItem {
                    Text(
                        wearText("Előbb zárd le a jelenlegi edzést."),
                        color = Muted,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            } else if (!adding && !canStart) {
                centerItem {
                    Text(
                        wearText("A telefonos edzésvázlat vagy a függő szinkron lezárása után indítható."),
                        color = Muted,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            } else if (catalog.isEmpty()) {
                centerItem {
                    Text(
                        wearText("A gyakorlatok szinkronizálásához nyisd meg a TrainPilotot a telefonon."),
                        color = Muted,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            } else if (selected == null) {
                QuickKind.entries.forEach { option ->
                    centerItem {
                        val outdoor = option == QuickKind.OUTDOOR
                        Pill(option.title() + if (outdoor) "  ·  GPS" else "",
                            Modifier.padding(horizontal = if (option == QuickKind.TIMED) 0.dp else 8.dp).testTag("wear-quick-${option.name}"), tone = if (outdoor) Gold else Card,
                            size = 13) { kind = option }
                    }
                }
            } else {
                if (selected != QuickKind.OUTDOOR) centerItem {
                    BasicTextField(
                        value = query,
                        onValueChange = {
                            query = it.take(60)
                            page = 0
                        },
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(color = White, fontSize = 13.sp),
                        modifier =
                            Modifier.fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .background(Secondary, RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        decorationBox = { content ->
                            Box(contentAlignment = androidx.compose.ui.Alignment.CenterStart) {
                                if (query.isEmpty())
                                    Text(wearText("Gyakorlat keresése…"), color = Muted, fontSize = 13.sp)
                                content()
                            }
                        },
                    )
                }

                if (matches.isEmpty())
                    centerItem {
                        Text(
                            wearText("Nincs további választható gyakorlat."),
                            color = Muted,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                matches.drop(selectedPage * 12).take(12).forEach { exercise ->
                    centerItem {
                        Pill(exercise.name, Modifier.testTag("wear-quick-item-${exercise.id}"),
                            tone = if (exercise.id == "walking") Gold else Card, height = 48, size = 12, lines = 3) { onSelect(exercise) }
                    }
                }
                if (pageCount > 1) {
                    centerItem { Label("${selectedPage + 1} / $pageCount") }
                    if (selectedPage > 0)
                        centerItem { Pill(wearText("‹ Előző"), tone = Secondary) { page = selectedPage - 1 } }
                    if (selectedPage + 1 < pageCount)
                        centerItem {
                            Pill(wearText("További gyakorlatok ›"), tone = Secondary) { page = selectedPage + 1 }
                        }
                }
            }

            centerItem { Pill(wearText("‹ Vissza"), tone = Secondary, onClick = ::back) }
        }
    }
}
