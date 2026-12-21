package com.example.ui.screens

import com.example.ui.components.chipEdgeFade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import com.repforge.app.ui.theme.contentSafeShape
import com.example.model.AlternativeFilter
import com.example.model.ExerciseItem
import com.example.ui.viewmodel.TrainPilotUiState
import com.example.model.exerciseAlternatives
import com.example.ui.components.ExerciseThumb
import com.example.ui.components.TrainPilotFilterChip
import com.example.ui.theme.LocalTrainPilotPalette
import com.repforge.app.ui.theme.trainPilotClickable

/** A csere módú gyakorlatválasztó tetején: a jelenlegi gyakorlat katalógus-alapú alternatívái. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun ExerciseAlternativesSection(
    state: TrainPilotUiState,
    selectedActive: ExerciseItem,
    pool: List<ExerciseItem>,
    altFilter: AlternativeFilter,
    onFilter: (AlternativeFilter) -> Unit,
    onPick: (ExerciseItem) -> Unit,
    /** Csere módban nyitva indul; a részletek oldalon alapból zárt, hogy a Végrehajtást ne tolja le. */
    startExpanded: Boolean = true,
    /** Részletek oldal: rövid cím ("Alternatívák"), a gyakorlat neve már a fejlécben van. */
    compactTitle: Boolean = false
) {
    val palette = LocalTrainPilotPalette.current
    val excluded = remember(state.activeWorkoutExercises) { state.activeWorkoutExercises.mapTo(hashSetOf()) { it.id } }
    // A stale "my equipment" choice without saved gear falls back instead of using a placeholder list.
    val altFilter = if (altFilter == AlternativeFilter.MY_EQUIPMENT && !state.userGearConfigured)
        AlternativeFilter.SAME_MUSCLE else altFilter
    val alternatives = remember(selectedActive, pool, excluded, altFilter, state.userSelectedEquipmentHu) {
        exerciseAlternatives(selectedActive, pool, excluded, altFilter,
            myGearText = state.userSelectedEquipmentHu)
    }
    var expanded by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(startExpanded) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).testTag("exercise_alternatives")) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .trainPilotClickable(SoftShape(12.dp)) { expanded = !expanded }
            .testTag("exercise_alternatives_toggle"), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text(if (compactTitle) trW(state.language, "Alternatívák", "Alternatives", "Alternativen", "Alternative") else trW(state.language, "Alternatívák ehhez: ${selectedActive.localizedName(state.language)}",
                "Alternatives to ${selectedActive.localizedName(state.language)}",
                "Alternativen zu ${selectedActive.localizedName(state.language)}",
                "Alternative la ${selectedActive.localizedName(state.language)}"),
                style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = palette.primary,
                modifier = Modifier.weight(1f))
            androidx.compose.material3.Icon(
                if (expanded) androidx.compose.material.icons.Icons.Default.ExpandLess else androidx.compose.material.icons.Icons.Default.ExpandMore,
                contentDescription = trW(state.language, if (expanded) "Összecsukás" else "Kinyitás",
                    if (expanded) "Collapse" else "Expand", if (expanded) "Einklappen" else "Ausklappen",
                    if (expanded) "Restrânge" else "Extinde"), tint = palette.primary)
        }
        if (expanded) {
            val filters = androidx.compose.foundation.lazy.rememberLazyListState()
            LazyRow(Modifier.padding(bottom = 4.dp).chipEdgeFade(filters, !palette.isLiquidGlass),
                state = filters, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf(
                    AlternativeFilter.SAME_MUSCLE to trW(state.language, "Ugyanaz az izom", "Same muscle", "Gleicher Muskel", "Același mușchi"),
                    AlternativeFilter.NO_EQUIPMENT to trW(state.language, "Eszköz nélkül", "No equipment", "Ohne Gerät", "Fără echipament"),
                    AlternativeFilter.SAME_EQUIPMENT to trW(state.language, "Azonos eszköz", "Same equipment", "Gleiches Gerät", "Același echipament"),
                    AlternativeFilter.MY_EQUIPMENT to trW(state.language, "Az eszközeim", "My equipment", "Meine Geräte", "Echipamentul meu")
                ).filter { (option, _) -> option != AlternativeFilter.MY_EQUIPMENT || state.userGearConfigured }, key = { it.first.name }) { (option, label) ->
                    TrainPilotFilterChip(selected = altFilter == option, onClick = { onFilter(option) },
                        label = { Text(label, style = MaterialTheme.typography.labelLarge) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("exercise_alternatives_filter_${option.name}"),
                        liveGlass = false, prominentSelection = true)
                }
            }
            if (alternatives.isEmpty()) {
                Text(trW(state.language, "Nincs találat ezzel a szűrővel.", "No match for this filter.",
                    "Keine Treffer für diesen Filter.", "Niciun rezultat pentru acest filtru."),
                    style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            } else androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
                val scale = androidx.compose.ui.platform.LocalDensity.current.fontScale
                val cardWidth = (224.dp * scale.coerceAtLeast(1f)).coerceAtMost(maxWidth)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(alternatives, key = { it.id }) { alt ->
                        Row(Modifier.width(cardWidth).clip(SoftShape(12.dp).contentSafeShape())
                            .trainPilotClickable(SoftShape(12.dp)) { onPick(alt) }
                            .padding(vertical = 4.dp)
                            .testTag("exercise_alternative_${alt.id}"),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ExerciseThumb(alt, 56.dp)
                            Column(Modifier.weight(1f)) {
                                Text(alt.localizedName(state.language), style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold, color = palette.textPrimary, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                Text(alt.localizedEquipment(state.language), style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            // Video without leaving the swap list; the rest of the card still asks for the swap.
                            com.example.ui.components.SmallExerciseVideoButton(exerciseName = alt.localizedName(state.language),
                                exerciseId = alt.id, compactIconOnly = true)
                        }
                    }
                }
            }
        }
    }
}
