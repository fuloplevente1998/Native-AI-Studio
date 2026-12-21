package com.example.ui.screens

import com.repforge.app.ui.theme.TrainPilotIconButtonShape
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ExerciseItem
import com.example.localization.LocalTrainPilotStrings
import com.example.ui.components.ExercisePoster
import com.example.ui.components.ExerciseThumb
import com.example.ui.components.LocalOpenExerciseVideo
import com.example.ui.components.TrainPilotDropdownMenu as DropdownMenu
import com.example.ui.components.TrainPilotIconToggleButton as IconToggleButton
import com.example.ui.components.TrainPilotMenuItem
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.glassStateTile
import com.example.ui.viewmodel.TrainPilotUiState
import com.repforge.app.ui.theme.trainPilotBorder
import com.repforge.app.ui.theme.trainPilotClickable
import com.repforge.app.ui.theme.trainPilotCombinedClickable

/** A sor / kártya eseményei; a képernyő adja, a sor csak megjeleníti. */
internal class ExerciseRowActions(
    val onOpen: (String) -> Unit,
    val onToggleFavorite: (String) -> Unit,
    val onStart: (ExerciseItem) -> Unit,
    val onAddToQueue: (ExerciseItem) -> Unit,
    val onRemoveFromQueue: (String) -> Unit,
    val onDelete: ((ExerciseItem) -> Unit)?
)

private fun exerciseMetadata(ex: ExerciseItem, state: TrainPilotUiState): String {
    val category = ex.category.takeUnless { it == com.example.model.ExerciseCategory.CORE }?.localized(state.language).orEmpty()
    val primary = ex.catalogMuscleKeys.firstOrNull()?.takeUnless { ex.category == com.example.model.ExerciseCategory.CORE }
        ?.let { com.example.model.ExerciseMuscleRegion.catalogLabel(it, state.language) } ?: ex.localizedPrimaryMuscles(state.language)
    return listOf(category, primary, ex.localizedEquipment(state.language))
        .map(String::trim).filter(String::isNotBlank).distinctBy { it.lowercase(java.util.Locale.ROOT) }
        .joinToString(" • ")
}

@Composable
private fun FavoriteToggle(ex: ExerciseItem, favorite: Boolean, state: TrainPilotUiState, actions: ExerciseRowActions,
    modifier: Modifier = Modifier) {
    val palette = LocalTrainPilotPalette.current
    IconToggleButton(checked = favorite, onCheckedChange = { actions.onToggleFavorite(ex.id) },
        enabled = !state.libraryMutationBusy,
        modifier = modifier.size(48.dp).testTag("exercise_library_favorite_${ex.id}")) {
        Icon(if (favorite) Icons.Default.Star else Icons.Default.StarBorder,
            contentDescription = if (favorite) trW(state.language, "Eltávolítás a kedvencekből", "Remove from favorites", "Aus Favoriten entfernen", "Elimină din favorite")
            else trW(state.language, "Hozzáadás a kedvencekhez", "Add to favorites", "Zu Favoriten hinzufügen", "Adaugă la favorite"),
            tint = if (favorite) palette.primary else palette.textSecondary, modifier = Modifier.size(20.dp))
    }
}

/** ⋮ gomb és menü (videó, hozzáadás az edzéshez, saját gyakorlat törlése); hosszú nyomásra is ez nyílik. */
@Composable
private fun ExerciseMoreMenu(ex: ExerciseItem, name: String, inQueue: Boolean, state: TrainPilotUiState,
    actions: ExerciseRowActions, open: Boolean, onOpenChange: (Boolean) -> Unit) {
    val palette = LocalTrainPilotPalette.current
    val strings = LocalTrainPilotStrings.current
    val openVideo = LocalOpenExerciseVideo.current
    Box {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(48.dp)
                .trainPilotClickable(TrainPilotIconButtonShape, stretchOnDrag = true) { onOpenChange(true) }
                .semantics { contentDescription = trW(state.language, "További műveletek: $name", "More actions: $name", "Weitere Aktionen: $name", "Mai multe acțiuni: $name") }
                .testTag("exercise_library_more_${ex.id}")
        ) { Icon(Icons.Default.MoreVert, contentDescription = null, tint = palette.textSecondary) }
        DropdownMenu(
            expanded = open, onDismissRequest = { onOpenChange(false) },
            containerColor = palette.surfaceCard, shape = SoftShape(14.dp),
            border = com.repforge.app.ui.theme.trainPilotFrameStroke(androidx.compose.foundation.BorderStroke(1.dp, palette.cardBorder))
        ) {
            val videoLabel = "${strings.videoLabel}: $name"
            TrainPilotMenuItem(
                text = { Text(strings.videoLabel, color = palette.textPrimary) },
                leadingIcon = { Icon(Icons.Default.OndemandVideo, contentDescription = null, tint = Color(0xFFE53935)) },
                onClick = { onOpenChange(false); openVideo(name, ex.id) },
                modifier = Modifier.semantics { contentDescription = videoLabel }.testTag("exercise_video_btn_${name.hashCode()}")
            )
            val queueLabel = if (inQueue) trW(state.language, "Visszavonás az összeállításból", "Remove from workout selection", "Aus Trainingsauswahl entfernen", "Elimină din selecția antrenamentului")
                else trW(state.language, "Hozzáadás az edzéshez", "Add to workout", "Zum Training hinzufügen", "Adaugă la antrenament")
            if (!state.exerciseSwapMode) TrainPilotMenuItem(
                text = { Text(queueLabel, color = palette.textPrimary) },
                leadingIcon = { Icon(if (inQueue) Icons.Default.Check else Icons.Default.Add, contentDescription = null,
                    tint = if (inQueue) Color(0xFFE53935) else palette.primary) },
                enabled = !state.libraryMutationBusy,
                onClick = { onOpenChange(false); if (inQueue) actions.onRemoveFromQueue(ex.id) else actions.onAddToQueue(ex) },
                modifier = Modifier.semantics { contentDescription = queueLabel }.testTag("exercise_library_add_to_queue_${ex.id}")
            )
            if (ex.isCustom && actions.onDelete != null) TrainPilotMenuItem(
                text = { Text(strings.deleteAction, color = palette.danger) },
                leadingIcon = { Icon(Icons.Default.DeleteOutline, null, tint = palette.danger) },
                enabled = !state.libraryMutationBusy,
                onClick = { onOpenChange(false); actions.onDelete.invoke(ex) },
                modifier = Modifier.testTag("exercise_library_delete_${ex.id}")
            )
        }
    }
}

@Composable
private fun startDescription(state: TrainPilotUiState, name: String): String {
    val strings = LocalTrainPilotStrings.current
    val label = if (state.exerciseSwapMode) trW(state.language, "Csere", "Swap", "Tauschen", "Schimbă") else strings.startAction
    return "$label: $name"
}

/** Lista nézet: mindig 56 dp kép (saját gyakorlatnak ikon), 2 soros név, 1 sor adat, kapszula + ⋮. */
@Composable
internal fun ExerciseListRow(ex: ExerciseItem, state: TrainPilotUiState, inQueue: Boolean, favorite: Boolean, actions: ExerciseRowActions) {
    val palette = LocalTrainPilotPalette.current
    val name = ex.localizedName(state.language)
    val metadata = remember(ex, state.language) { exerciseMetadata(ex, state) }
    var menuOpen by remember(ex.id) { mutableStateOf(false) }
    // FIXES 198/199: flat themes show every exercise as its own rounded card (22 dp, the card token). Liquid keeps
    // the original transparent row between hairlines on one list panel: per-row glass made Liquid lists stutter
    // on the device, so no per-row tile, rim or frame there. The inner layout is the same in both.
    val cards = !palette.isLiquidGlass
    val shape = SoftShape(if (cards) 22.dp else 14.dp)
    Surface(
        shape = shape,
        color = if (inQueue) palette.glassStateTile(palette.primary, palette.primary.copy(alpha = .10f))
            else if (cards) palette.surfaceCard else Color.Transparent,
        modifier = Modifier.fillMaxWidth()
            .then(if (cards || inQueue) Modifier.trainPilotBorder(if (inQueue) 1.5.dp else 1.dp,
                if (inQueue) palette.primary else palette.cardBorder, shape) else Modifier)
            .trainPilotCombinedClickable(
                shape = shape, stretchOnDrag = true,
                onLongClickLabel = trW(state.language, "Műveletek: $name", "Actions: $name", "Aktionen: $name", "Acțiuni: $name"),
                onLongClick = { menuOpen = true }, onClick = { actions.onOpen(ex.id) })
            .testTag("exercise_library_row_${ex.id}")
    ) {
        val nameStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold)
        val measurer = androidx.compose.ui.text.rememberTextMeasurer()
        val density = androidx.compose.ui.platform.LocalDensity.current
        val longestWord = remember(name, nameStyle, density) {
            name.split(Regex("\\s+")).maxOfOrNull { measurer.measure(it, style = nameStyle).size.width } ?: 0
        }
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            // A gombok a név mellett vannak; ha a leghosszabb szó így nem fér ki (keskeny kijelző, nagy betű), a gombok
            // a sor alá kerülnek, és csak szélsőséges esetben marad el a kép, hogy a szó ne törjön.
            val inline = density.fontScale <= 1.3f && with(density) { (maxWidth - 48.dp - 56.dp - 10.dp - 96.dp - 4.dp).toPx() >= longestWord }
            // In a stacked row the title ends at the card outline instead of the action group.
            val titleEnd = if (inline) 2.dp else 12.dp
            val stackedFits = with(density) { (maxWidth - 48.dp - 56.dp - 10.dp - titleEnd).toPx() >= longestWord }
            val showThumb = inline || stackedFits
            val textBlock: @Composable (Int) -> Unit = { lines ->
                Column(Modifier.padding(end = titleEnd)) {
                    Text(name, style = nameStyle, color = palette.textPrimary, maxLines = lines, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth().testTag("exercise_library_name_${ex.id}"))
                    // FIXES 198: up to two lines, so "2 kézisúlyzó" is no longer cut to "2 kézisú…".
                    Text(metadata, style = MaterialTheme.typography.labelSmall.copy(lineHeight = 14.sp), color = palette.textSecondary,
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth().padding(start = 6.dp, end = if (inline) 6.dp else 0.dp, bottom = 4.dp).testTag("exercise_library_meta_${ex.id}"))
                }
            }
            val actionGroup: @Composable () -> Unit = {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.testTag("exercise_library_actions_${ex.id}")) {
                    ExerciseStartCapsule(state.exerciseSwapMode, startDescription(state, name), "exercise_library_start_now_${ex.id}",
                        onClick = { actions.onStart(ex) })
                    ExerciseMoreMenu(ex, name, inQueue, state, actions, menuOpen) { menuOpen = it }
                }
            }
            if (inline) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    FavoriteToggle(ex, favorite, state, actions)
                    ExerciseThumb(ex, 56.dp, Modifier.testTag("exercise_library_thumb_${ex.id}"))
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.weight(1f)) { textBlock(2) }
                    actionGroup()
                }
            } else Column(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    FavoriteToggle(ex, favorite, state, actions)
                    if (showThumb) {
                        ExerciseThumb(ex, 56.dp, Modifier.testTag("exercise_library_thumb_${ex.id}"))
                        Spacer(Modifier.width(10.dp))
                    }
                    Box(Modifier.weight(1f)) { textBlock(3) }
                }
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) { actionGroup() }
            }
        }
    }
}

/** Rács nézet: nagy kép, ☆ bal felül, ⋮ jobb felül, kapszula jobb alul, alatta név és adat. */
@Composable
internal fun ExerciseGridCard(ex: ExerciseItem, state: TrainPilotUiState, inQueue: Boolean, favorite: Boolean,
    actions: ExerciseRowActions, modifier: Modifier = Modifier) {
    val palette = LocalTrainPilotPalette.current
    val name = ex.localizedName(state.language)
    val metadata = remember(ex, state.language) { exerciseMetadata(ex, state) }
    var menuOpen by remember(ex.id) { mutableStateOf(false) }
    val shape = SoftShape(14.dp)
    val scrim = Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.45f))
    Surface(
        shape = shape,
        color = if (inQueue) palette.glassStateTile(palette.primary, palette.primary.copy(alpha = .10f)) else Color.Transparent,
        modifier = modifier
            .then(if (inQueue) Modifier.trainPilotBorder(1.5.dp, palette.primary, shape) else Modifier)
            .trainPilotCombinedClickable(
                shape = shape, stretchOnDrag = true,
                onLongClickLabel = trW(state.language, "Műveletek: $name", "Actions: $name", "Aktionen: $name", "Acțiuni: $name"),
                onLongClick = { menuOpen = true }, onClick = { actions.onOpen(ex.id) })
            .testTag("exercise_library_row_${ex.id}")
    ) {
        Column(Modifier.padding(6.dp)) {
            Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
                ExercisePoster(ex, Modifier.matchParentSize().testTag("exercise_library_thumb_${ex.id}"), 48.dp)
                Box(Modifier.align(Alignment.TopStart).padding(2.dp)) {
                    Box(scrim) { FavoriteToggle(ex, favorite, state, actions) }
                }
                Box(Modifier.align(Alignment.TopEnd).padding(2.dp)) {
                    Box(scrim) { ExerciseMoreMenu(ex, name, inQueue, state, actions, menuOpen) { menuOpen = it } }
                }
                Box(Modifier.align(Alignment.BottomEnd).testTag("exercise_library_actions_${ex.id}")) {
                    ExerciseStartCapsule(state.exerciseSwapMode, startDescription(state, name), "exercise_library_start_now_${ex.id}",
                        onClick = { actions.onStart(ex) }, width = 42.dp, height = 28.dp)
                }
            }
            Text(name, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold),
                color = palette.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 6.dp).testTag("exercise_library_name_${ex.id}"))
            Text(metadata, style = MaterialTheme.typography.labelSmall.copy(lineHeight = 14.sp), color = palette.textSecondary,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(start = 6.dp, end = if (inline) 6.dp else 0.dp, bottom = 4.dp).testTag("exercise_library_meta_${ex.id}"))
        }
    }
}
