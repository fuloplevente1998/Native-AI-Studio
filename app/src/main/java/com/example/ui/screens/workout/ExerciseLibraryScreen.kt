package com.example.ui.screens

import com.example.ui.components.TrainPilotMenuItem

import com.example.ui.theme.GlassMaterialRole
import com.example.ui.theme.glassControlFill
import com.example.ui.theme.trainPilotGlassRim

import com.example.ui.components.TrainPilotListDivider
import com.example.ui.components.trainPilotListPanel

import com.example.ui.theme.glassStateTile
import com.repforge.app.ui.theme.trainPilotClickable
import com.repforge.app.ui.theme.trainPilotCombinedClickable

import com.repforge.app.ui.theme.TrainPilotCardSpacing
import com.repforge.app.ui.theme.TrainPilotNegativeButton

import com.repforge.app.ui.theme.trainPilotBorder

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import com.example.model.AlternativeFilter
import com.example.model.EquipmentFit
import com.example.model.MyEquipment
import com.example.ui.components.ExerciseThumb
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.PaddingValues
import com.example.ui.theme.paletteGradientChrome
import com.example.ui.theme.pinnedListGlassMaterial
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import com.example.ui.components.TrainPilotIconToggleButton as IconToggleButton
import com.repforge.app.ui.theme.TrainPilotButton as Button
import androidx.compose.material3.ButtonDefaults
import com.example.ui.components.TrainPilotDropdownMenu as DropdownMenu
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ExerciseCategory
import com.example.model.ExerciseItem
import com.example.model.ExerciseMuscleRegion
import com.example.model.ExerciseEquipmentFilter
import com.example.ui.components.LocalOpenExerciseVideo
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.TrainPilotFilterChip
import com.example.ui.components.TrainPilotAlertDialog
import com.example.localization.LocalTrainPilotStrings
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.liquidDropMaterial
import com.example.ui.theme.readablePrimaryLabel
import com.example.ui.viewmodel.TrainPilotUiState

@Composable
fun ExerciseLibraryScreen(
    state: TrainPilotUiState,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (ExerciseCategory) -> Unit,
    onSelectExercise: (String) -> Unit,
    onOpenAddCustomExercise: () -> Unit = {},
    onStartExerciseNow: (ExerciseItem) -> Unit = {},
    onAddExerciseToQueue: (ExerciseItem) -> Unit = {},
    onStartQueuedWorkout: () -> Unit = {},
    onToggleFavoritesOnly: () -> Unit = {},
    onToggleFavorite: (String) -> Unit = {},
    onRemoveExerciseFromQueue: (String) -> Unit = {},
    /** Inside the Quick workout sheet (2772): no own title bar, the sheet has the header and tabs. */
    embedded: Boolean = false,
    /** Timed tab of the Quick workout sheet: only time-based exercises. */
    timedOnly: Boolean = false,
    onDeleteCustomExercise: ((String) -> Unit)? = null,
    onRemoveActiveExercise: (() -> Unit)? = null,
    /** Saves "Az eszközeim" (location + gear) into the training profile; null hides the entry. */
    onSaveMyEquipment: ((String, List<String>) -> Unit)? = null
) {
    val palette = LocalTrainPilotPalette.current
    val strings = LocalTrainPilotStrings.current
    val startLabel = if (state.exerciseSwapMode) trW(state.language, "Csere", "Swap", "Tauschen", "Schimbă") else strings.startAction
    val canRemove = state.exerciseSwapMode && state.activeWorkoutExercises.size > 1 && onRemoveActiveExercise != null
    val removeLabel = trW(state.language, "Eltávolítás az edzésből", "Remove from workout", "Aus dem Training entfernen", "Elimină din antrenament")
    val selectedActive = state.activeWorkoutExercises.getOrNull(state.activeExerciseIndex)
    var confirmRemove by remember(state.activeWorkoutId, selectedActive?.id) { mutableStateOf(false) }
    var pendingSwap by remember(state.activeWorkoutId, selectedActive?.id) { mutableStateOf<ExerciseItem?>(null) }
    var altFilter by rememberSaveable { mutableStateOf(AlternativeFilter.SAME_MUSCLE) }
    // Csere módban a gyakorlat cseréje előbb megerősítést kér; más módban (gyors edzés) azonnal indul.
    val requestStart: (ExerciseItem) -> Unit = { ex ->
        if (state.exerciseSwapMode && selectedActive != null) pendingSwap = ex else onStartExerciseNow(ex)
    }
    pendingSwap?.let { target ->
        val oldName = selectedActive?.localizedName(state.language).orEmpty()
        val newName = target.localizedName(state.language)
        TrainPilotAlertDialog(
            onDismissRequest = { pendingSwap = null },
            title = { Text(trW(state.language, "Csere erre: $newName?", "Swap to $newName?",
                "Tauschen gegen $newName?", "Schimbi cu $newName?")) },
            text = { Text(trW(state.language,
                "„$oldName” helyére csak ebben az edzésben kerül. A program és a mentett edzések nem változnak. A már rögzített sorozatok az eredeti gyakorlatnál maradnak a naplóban, a súlyai nem másolódnak át.",
                "It replaces “$oldName” in this workout only. The program and saved workouts stay unchanged. Already recorded sets stay with the original exercise in the journal; its weights are not copied over.",
                "Ersetzt „$oldName“ nur in diesem Training. Programm und gespeicherte Trainings bleiben unverändert. Bereits erfasste Sätze bleiben bei der ursprünglichen Übung im Protokoll; ihre Gewichte werden nicht übernommen.",
                "Înlocuiește „$oldName” doar în acest antrenament. Programul și antrenamentele salvate rămân neschimbate. Seriile deja înregistrate rămân la exercițiul inițial în jurnal; greutățile lor nu se copiază.")) },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { pendingSwap = null; onStartExerciseNow(target) },
                    modifier = Modifier.testTag("exercise_library_confirm_swap")) {
                    Text(trW(state.language, "Csere", "Swap", "Tauschen", "Schimbă"))
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { pendingSwap = null }) {
                    Text(trW(state.language, "Mégse", "Cancel", "Abbrechen", "Anulează"))
                }
            }
        )
    }
    if (confirmRemove && canRemove && selectedActive != null) {
        val name = selectedActive.localizedName(state.language)
        TrainPilotAlertDialog(
            onDismissRequest = { confirmRemove = false },
            title = { Text(removeLabel) },
            text = { Text(trW(state.language,
                "„$name” kikerül a futó edzésből. A rögzített sorozatai bekerülnek a naplóba.",
                "“$name” will be removed from the current workout. Recorded sets will be saved in the journal.",
                "„$name“ wird aus dem laufenden Training entfernt. Erfasste Sätze werden im Protokoll gespeichert.",
                "„$name” va fi eliminat din antrenamentul curent. Seriile înregistrate vor fi salvate în jurnal.")) },
            confirmButton = {
                TrainPilotNegativeButton(onClick = { confirmRemove = false; onRemoveActiveExercise?.invoke() },
                    modifier = Modifier.testTag("exercise_library_confirm_remove_active")) { Text(removeLabel) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { confirmRemove = false }) {
                    Text(trW(state.language, "Mégse", "Cancel", "Abbrechen", "Anulează"))
                }
            }
        )
    }
    val pool = remember(state.exercises, timedOnly) { quickWorkoutExercisePool(state.exercises, timedOnly) }
    val queueIds = remember(state.quickWorkoutQueue) { state.quickWorkoutQueue.mapTo(hashSetOf()) { it.id } }
    var ownOnly by rememberSaveable { mutableStateOf(false) }
    var musclePickerOpen by rememberSaveable(timedOnly) { mutableStateOf(false) }
    var region by rememberSaveable(timedOnly) { mutableStateOf<ExerciseMuscleRegion?>(null) }
    var equipment by rememberSaveable(timedOnly) { mutableStateOf<ExerciseEquipmentFilter?>(null) }
    val availableEquipment = remember(pool) {
        ExerciseEquipmentFilter.entries.filter { option -> pool.any { option.matches(it.equipmentHu) } }
    }
    val selectedEquipment = equipment?.takeIf { it in availableEquipment }
    var mineOnly by rememberSaveable(timedOnly) { mutableStateOf(false) }
    var myEquipmentSheet by rememberSaveable { mutableStateOf(false) }
    var applyMineAfterSave by remember { mutableStateOf(false) }
    val mineActive = mineOnly && state.userGearConfigured
    if (myEquipmentSheet && onSaveMyEquipment != null) {
        MyEquipmentSheet(state.language, state.userWorkoutLocationHu,
            state.userSelectedEquipmentHu.takeIf { state.userGearConfigured }.orEmpty(),
            state.userGearConfigured,
            onDismiss = { myEquipmentSheet = false },
            onSave = { place, items -> onSaveMyEquipment(place, items); applyMineAfterSave = true; myEquipmentSheet = false })
    }
    // Applied only once the profile really holds the gear (a failed save never narrows the list).
    androidx.compose.runtime.LaunchedEffect(state.userSelectedEquipmentHu, state.userGearConfigured) {
        if (applyMineAfterSave && state.userGearConfigured) { mineOnly = true; equipment = null; applyMineAfterSave = false }
    }
    val activeRegion = region ?: ExerciseMuscleRegion.forCategory(state.selectedExerciseCategory)
    if (musclePickerOpen) {
        ExerciseMusclePicker(state.language, activeRegion,
            onSelect = { muscle ->
                region = muscle
                onSelectCategory(ExerciseCategory.ALL)
            },
            onDismiss = { musclePickerOpen = false }
        )
    }
    var pendingDelete by remember { mutableStateOf<ExerciseItem?>(null) }
    pendingDelete?.let { exercise ->
        com.repforge.app.ui.programs.CustomExerciseDeleteConfirmation(
            language = state.language.code, name = exercise.localizedName(state.language),
            saving = state.libraryMutationBusy, error = null,
            onConfirm = { pendingDelete = null; onDeleteCustomExercise?.invoke(exercise.id) },
            onCancel = { pendingDelete = null }
        )
    }
    val filtered = remember(pool, state.selectedExerciseCategory, state.exerciseSearchQuery, state.language, ownOnly,
        state.favoriteExercisesOnly, state.favoriteExerciseIds, region, selectedEquipment, mineActive,
        state.userSelectedEquipmentHu) { pool.filter { ex ->
        val matchesCategory = state.selectedExerciseCategory == ExerciseCategory.ALL || ex.category == state.selectedExerciseCategory
        val matchesSearch = state.exerciseSearchQuery.isBlank() ||
            ex.nameHu.contains(state.exerciseSearchQuery, ignoreCase = true) ||
            ex.nameEn.contains(state.exerciseSearchQuery, ignoreCase = true) ||
            ex.nameDe.contains(state.exerciseSearchQuery, ignoreCase = true) ||
            ex.nameRo.contains(state.exerciseSearchQuery, ignoreCase = true) ||
            ex.localizedPrimaryMuscles(state.language).contains(state.exerciseSearchQuery, ignoreCase = true) ||
            ex.localizedSecondaryMuscles(state.language).contains(state.exerciseSearchQuery, ignoreCase = true) ||
            ex.catalogMuscleKeys.any { ExerciseMuscleRegion.catalogLabel(it, state.language)
                .contains(state.exerciseSearchQuery, ignoreCase = true) } ||
            ex.localizedEquipment(state.language).contains(state.exerciseSearchQuery, ignoreCase = true) ||
            ex.primaryMusclesHu.contains(state.exerciseSearchQuery, ignoreCase = true) ||
            ex.equipmentHu.contains(state.exerciseSearchQuery, ignoreCase = true)
        matchesCategory && matchesSearch && (region?.matches(ex) != false) &&
            (selectedEquipment?.matches(ex.equipmentHu) != false) && (!ownOnly || ex.isCustom) &&
            // "Az eszközeim": only a known mismatch is hidden, unknown equipment stays visible.
            (!mineActive || MyEquipment.fit(ex.id, ex.isCustom, state.userSelectedEquipmentHu) != EquipmentFit.NO) &&
            (!state.favoriteExercisesOnly || ex.id in state.favoriteExerciseIds)
    } }

    Column(
        modifier = Modifier.fillMaxSize().padding(
            start = TrainPilotCardSpacing.ScreenGutter,
            end = TrainPilotCardSpacing.ScreenGutter,
            top = 4.dp,
            bottom = 8.dp
        )
    ) {
        com.example.ui.theme.GlassScrollChrome(
            modifier = Modifier.weight(1f).fillMaxWidth().clipToBounds(),
            rootInset = 0.dp,
            localWindow = true,
            top = {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (palette.isLiquidGlass) Color.Transparent else palette.surface,
                    modifier = Modifier.fillMaxWidth()
                        .pinnedListGlassMaterial(palette, RoundedCornerShape(18.dp))
                        .trainPilotBorder(1.dp, palette.cardBorder, RoundedCornerShape(18.dp))
                ) {
                    Column(Modifier.padding(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val addLabel = trW(state.language, "Új gyakorlat", "New exercise", "Neue Übung", "Exercițiu nou")
                        if (!embedded) {
                            SubScreenTopBar(
                                title = if (state.exerciseSwapMode) strings.exercisePickerTitle else strings.exerciseLibraryTitle,
                                onBack = onBack,
                                onOpenSettings = onOpenSettings,
                                rightExtraContent = {
                                    if (state.exerciseSwapMode) {
                                        if (canRemove) {
                                            Box(Modifier.size(48.dp)
                                                .trainPilotClickable(RoundedCornerShape(12.dp)) { confirmRemove = true }
                                                .testTag("exercise_library_remove_active"), contentAlignment = Alignment.Center) {
                                                Icon(Icons.Default.DeleteOutline, removeLabel, tint = palette.danger)
                                            }
                                        }
                                    } else AddLibraryExerciseButton(addLabel, onOpenAddCustomExercise)
                                }
                            )
                        }

                        val favoriteCount = state.favoriteExerciseIds.size
                        val filterActions: @Composable () -> Unit = {
                            TrainPilotFilterChip(
                                selected = state.favoriteExercisesOnly, onClick = onToggleFavoritesOnly,
                                label = {
                                    Icon(if (state.favoriteExercisesOnly) Icons.Default.Star else Icons.Default.StarBorder,
                                        trW(state.language, "Kedvencek ($favoriteCount)", "Favorites ($favoriteCount)",
                                            "Favoriten ($favoriteCount)", "Favorite ($favoriteCount)"),
                                        modifier = Modifier.size(20.dp))
                                },
                                modifier = Modifier.size(48.dp).testTag("studio_library_favorites_only"),
                                liveGlass = false, prominentSelection = true
                            )
                            TrainPilotFilterChip(
                                selected = ownOnly, onClick = { ownOnly = !ownOnly },
                                label = {
                                    Icon(Icons.Default.PersonOutline,
                                        trW(state.language, "Saját", "Custom", "Eigene", "Proprii"),
                                        modifier = Modifier.size(20.dp))
                                },
                                modifier = Modifier.size(48.dp).testTag("exercise_library_custom_only"),
                                liveGlass = false, prominentSelection = true
                            )
                            if (embedded) AddLibraryExerciseButton(addLabel, onOpenAddCustomExercise)
                        }
                        val search: @Composable (Modifier) -> Unit = { modifier ->
                            CompactJournalSearchField(state.exerciseSearchQuery, onSearchQueryChange,
                                trW(state.language, "Gyakorlat keresése…", "Search exercises…",
                                    "Übungen suchen…", "Caută exerciții…"), modifier)
                        }
                        BoxWithConstraints(Modifier.fillMaxWidth()) {
                            if (maxWidth < 280.dp) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    search(Modifier)
                                    Row(Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        filterActions()
                                    }
                                }
                            } else Row(horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                search(Modifier.weight(1f))
                                filterActions()
                            }
                        }

                        val muscleLabel = trW(state.language, "Izomtérkép", "Muscle map", "Muskelkarte", "Hartă musculară")
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            TrainPilotFilterChip(
                                selected = activeRegion != null, onClick = { musclePickerOpen = true },
                                label = {
                                    Text(activeRegion?.let { "$muscleLabel · ${it.label(state.language)}" } ?: muscleLabel,
                                        fontSize = MaterialTheme.typography.labelMedium.fontSize)
                                },
                                leadingIcon = { Icon(Icons.Default.AccessibilityNew, null, modifier = Modifier.size(18.dp)) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("exercise_muscle_toggle"),
                                liveGlass = false, prominentSelection = true
                            )
                            if (availableEquipment.isNotEmpty()) {
                                ExerciseEquipmentPicker(state.language, availableEquipment, selectedEquipment,
                                    modifier = Modifier.weight(1f),
                                    myEquipment = onSaveMyEquipment?.let {
                                        MyEquipmentPickerState(state.userGearConfigured, mineActive,
                                            myEquipmentSummary(state.language, state.userWorkoutLocationHu,
                                                state.userSelectedEquipmentHu, state.userGearConfigured),
                                            onSelect = { mineOnly = true; equipment = null },
                                            onEdit = { myEquipmentSheet = true })
                                    }) { mineOnly = false; equipment = it }
                            }
                        }

                        val resultCount = if (filtered.size == pool.size) "${pool.size}" else "${filtered.size} / ${pool.size}"
                        Text(
                            text = trW(state.language, "$resultCount gyakorlat", "$resultCount exercises",
                                "$resultCount Übungen", "$resultCount exerciții"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textSecondary
                        )
                    }
                }
            },
            bottom = {
        if (!state.exerciseSwapMode && state.quickWorkoutQueue.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (palette.isLiquidGlass) Color.Transparent else palette.glassStateTile(palette.primary, palette.primary.copy(alpha = 0.14f)),
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                    .pinnedListGlassMaterial(palette, RoundedCornerShape(14.dp))
                    .testTag("exercise_library_fixed_queue")
                    .trainPilotBorder(1.5.dp, palette.primary, RoundedCornerShape(14.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        val count = state.quickWorkoutQueue.size
                        Text(
                            text = trW(state.language, "$count gyakorlat", if (count == 1) "1 exercise" else "$count exercises", if (count == 1) "1 Übung" else "$count Übungen", if (count == 1) "1 exercițiu" else "$count exerciții"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.primary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onStartQueuedWorkout,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.glassControlFill(palette.primary, GlassMaterialRole.Selection),
                            contentColor = if (palette.isLiquidGlass) palette.textPrimary else palette.onPrimary
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("exercise_library_start_queued_workout_button")
                    ) {
                        Text(trW(state.language, "▶ Edzés indítása", "▶ Start workout", "▶ Training starten", "▶ Începe antrenamentul"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
            }
        ) { scrollModifier, topInset, bottomInset ->
        LazyColumn(
            modifier = scrollModifier.padding(top = 4.dp)
                .then(if (palette.isLiquidGlass) Modifier.paletteGradientChrome(palette, RoundedCornerShape(24.dp))
                    else Modifier.trainPilotListPanel())
                .testTag("exercise_library_scroll"),
            contentPadding = PaddingValues(top = topInset, bottom = bottomInset)
        ) {
            if (state.exerciseSwapMode && selectedActive != null && state.exerciseSearchQuery.isBlank()) {
                item(key = "alternatives", contentType = "alternatives") {
                    ExerciseAlternativesSection(state, selectedActive, pool, altFilter, { altFilter = it }, requestStart)
                    TrainPilotListDivider()
                }
            }
            if (filtered.isEmpty() && (region != null || selectedEquipment != null || mineActive)) {
                item(key = "filtered_empty") {
                    Text(trW(state.language, "Nincs találat ezekkel a szűrőkkel.", "No exercises match these filters.",
                        "Keine Übungen entsprechen diesen Filtern.", "Niciun exercițiu nu corespunde filtrelor."),
                        color = palette.textSecondary, modifier = Modifier.padding(12.dp))
                }
            }
            itemsIndexed(filtered, key = { _, ex -> ex.id }, contentType = { _, _ -> "exercise" }) { index, ex ->
                Column(Modifier.fillMaxWidth()) {
                if (index > 0) {
                    TrainPilotListDivider()
                }
                val inQueue = ex.id in queueIds
                val favorite = ex.id in state.favoriteExerciseIds
                val name = ex.localizedName(state.language)
                val metadata = remember(ex, state.language) {
                    val category = ex.category.takeUnless { it == ExerciseCategory.CORE }?.localized(state.language).orEmpty()
                    val primary = ex.catalogMuscleKeys.firstOrNull()?.takeUnless { ex.category == ExerciseCategory.CORE }
                        ?.let { ExerciseMuscleRegion.catalogLabel(it, state.language) } ?: ex.localizedPrimaryMuscles(state.language)
                    listOf(category, primary, ex.localizedEquipment(state.language))
                        .map(String::trim).filter(String::isNotBlank).distinctBy { it.lowercase(java.util.Locale.ROOT) }
                        .joinToString(" • ")
                }
                val secondary = remember(ex, state.language) {
                    if (ex.catalogMuscleKeys.isEmpty()) {
                        ex.localizedSecondaryMuscles(state.language).takeUnless {
                            ex.secondaryMusclesHu in setOf("Törzs", "Stabilizáló izmok")
                        }.orEmpty()
                    } else {
                        val muscles = ex.catalogMuscleKeys.map { ExerciseMuscleRegion.catalogLabel(it, state.language) }
                        muscles.distinct().drop(1).joinToString(", ")
                    }
                }
                val openVideo = LocalOpenExerciseVideo.current
                var rowMenuOpen by remember(ex.id) { mutableStateOf(false) }
                val nameStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold)
                val measurer = rememberTextMeasurer()
                val density = LocalDensity.current
                val longestWord = remember(name, nameStyle, density) {
                    name.split(Regex("\\s+")).maxOfOrNull { measurer.measure(it, style = nameStyle).size.width } ?: 0
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (inQueue) palette.glassStateTile(palette.primary, palette.primary.copy(alpha = .10f)) else Color.Transparent,
                    modifier = Modifier.fillMaxWidth()
                        .then(if (inQueue) Modifier.trainPilotBorder(1.5.dp, palette.primary, RoundedCornerShape(14.dp)) else Modifier)
                        .trainPilotCombinedClickable(
                            shape = RoundedCornerShape(14.dp),
                            stretchOnDrag = true,
                            onLongClickLabel = trW(state.language, "Műveletek: $name", "Actions: $name", "Aktionen: $name", "Acțiuni: $name"),
                            onLongClick = { rowMenuOpen = true },
                            onClick = { onSelectExercise(ex.id) }
                        )
                        .testTag("exercise_library_row_${ex.id}")
                ) {
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        // A kép csak akkor jelenik meg, ha nem rontja el a kompakt sort: nagy betűméretnél, vagy ha a kép miatt
                        // a rövid cím és a gombok már nem férnének egy sorba, a kép elmarad (a hosszú, úgyis több soros címeknél marad).
                        val inlineBare = with(density) { (maxWidth - 48.dp - 144.dp - 8.dp).toPx() >= longestWord }
                        val inlineWithThumb = with(density) { (maxWidth - 48.dp - 56.dp - 144.dp - 8.dp).toPx() >= longestWord }
                        val showThumb = density.fontScale < 1.3f && (inlineWithThumb || !inlineBare)
                        val inline = if (showThumb) inlineWithThumb else inlineBare
                        val favoriteControl: @Composable () -> Unit = {
                            IconToggleButton(checked = favorite, onCheckedChange = { onToggleFavorite(ex.id) },
                                enabled = !state.libraryMutationBusy,
                                modifier = Modifier.size(48.dp).testTag("exercise_library_favorite_${ex.id}")) {
                                Icon(if (favorite) Icons.Default.Star else Icons.Default.StarBorder,
                                    contentDescription = if (favorite) trW(state.language, "Eltávolítás a kedvencekből", "Remove from favorites", "Aus Favoriten entfernen", "Elimină din favorite")
                                    else trW(state.language, "Hozzáadás a kedvencekhez", "Add to favorites", "Zu Favoriten hinzufügen", "Adaugă la favorite"),
                                    tint = if (favorite) palette.primary else palette.textSecondary, modifier = Modifier.size(20.dp))
                            }
                        }
                        val textContent: @Composable () -> Unit = {
                            Column(Modifier.padding(vertical = 6.dp)) {
                                Text(name, style = nameStyle, color = palette.textPrimary,
                                    modifier = Modifier.fillMaxWidth().testTag("exercise_library_name_${ex.id}"))
                                Text(metadata,
                                    style = MaterialTheme.typography.labelSmall.copy(lineHeight = 14.sp),
                                    color = palette.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth().testTag("exercise_library_meta_${ex.id}"))
                                if (secondary.isNotBlank()) {
                                    Text(trW(state.language, "Segédizmok: $secondary", "Secondary: $secondary",
                                        "Sekundär: $secondary", "Secundari: $secondary"),
                                        style = MaterialTheme.typography.labelSmall.copy(lineHeight = 14.sp),
                                        color = palette.textSecondary,
                                        modifier = Modifier.fillMaxWidth().testTag("exercise_library_secondary_${ex.id}"))
                                }
                            }
                        }
                        // Approved option B: one primary "Start" action + a more button; video and
                        // add/remove live in the menu (also on long press). Row tap = details.
                        val actions: @Composable () -> Unit = {
                            Row(Modifier.padding(end = 2.dp).testTag("exercise_library_actions_${ex.id}"),
                                verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.heightIn(min = 48.dp).widthIn(min = 48.dp)
                                        .trainPilotClickable(RoundedCornerShape(10.dp), stretchOnDrag = true) { requestStart(ex) }
                                        .semantics { contentDescription = "$startLabel: $name" }
                                        .testTag("exercise_library_start_now_${ex.id}")
                                ) {
                                    Row(
                                        Modifier.clip(RoundedCornerShape(10.dp))
                                            .background(palette.glassControlFill(palette.primary, GlassMaterialRole.Selection))
                                            .then(if (palette.isLiquidGlass) Modifier.trainPilotGlassRim(palette, RoundedCornerShape(10.dp), GlassMaterialRole.Selection) else Modifier)
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(if (state.exerciseSwapMode) Icons.Default.SwapHoriz else Icons.Default.PlayArrow, contentDescription = null, tint = if (palette.isLiquidGlass) palette.textPrimary else palette.onPrimary, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(2.dp))
                                        Text(startLabel, style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold, color = if (palette.isLiquidGlass) palette.textPrimary else palette.onPrimary, maxLines = 1)
                                    }
                                }
                                Box {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.size(48.dp)
                                            .trainPilotClickable(RoundedCornerShape(10.dp), stretchOnDrag = true) { rowMenuOpen = true }
                                            .semantics { contentDescription = trW(state.language, "További műveletek: $name", "More actions: $name", "Weitere Aktionen: $name", "Mai multe acțiuni: $name") }
                                            .testTag("exercise_library_more_${ex.id}")
                                    ) {
                                        Icon(Icons.Default.MoreVert, contentDescription = null, tint = palette.textSecondary)
                                    }
                                    DropdownMenu(
                                        expanded = rowMenuOpen,
                                        onDismissRequest = { rowMenuOpen = false },
                                        containerColor = palette.surfaceCard,
                                        shape = RoundedCornerShape(14.dp),
                                        border = com.repforge.app.ui.theme.trainPilotFrameStroke(androidx.compose.foundation.BorderStroke(1.dp, palette.cardBorder))
                                    ) {
                                        val videoLabel = "${strings.videoLabel}: $name"
                                        TrainPilotMenuItem(
                                            text = { Text(strings.videoLabel, color = palette.textPrimary) },
                                            leadingIcon = { Icon(Icons.Default.OndemandVideo, contentDescription = null, tint = Color(0xFFE53935)) },
                                            onClick = { rowMenuOpen = false; openVideo(name, ex.id) },
                                            modifier = Modifier.semantics { contentDescription = videoLabel }
                                                .testTag("exercise_video_btn_${name.hashCode()}")
                                        )
                                        val queueLabel = if (inQueue) trW(state.language, "Visszavonás az összeállításból", "Remove from workout selection", "Aus Trainingsauswahl entfernen", "Elimină din selecția antrenamentului")
                                            else trW(state.language, "Hozzáadás az edzéshez", "Add to workout", "Zum Training hinzufügen", "Adaugă la antrenament")
                                        if (!state.exerciseSwapMode) TrainPilotMenuItem(
                                            text = { Text(queueLabel, color = palette.textPrimary) },
                                            leadingIcon = { Icon(if (inQueue) Icons.Default.Check else Icons.Default.Add, contentDescription = null,
                                                tint = if (inQueue) Color(0xFFE53935) else palette.primary) },
                                            enabled = !state.libraryMutationBusy,
                                            onClick = {
                                                rowMenuOpen = false
                                                if (inQueue) onRemoveExerciseFromQueue(ex.id) else onAddExerciseToQueue(ex)
                                            },
                                            modifier = Modifier.semantics { contentDescription = queueLabel }
                                                .testTag("exercise_library_add_to_queue_${ex.id}")
                                        )
                                        if (ex.isCustom && onDeleteCustomExercise != null) TrainPilotMenuItem(
                                            text = { Text(strings.deleteAction, color = palette.danger) },
                                            leadingIcon = { Icon(Icons.Default.DeleteOutline, null, tint = palette.danger) },
                                            enabled = !state.libraryMutationBusy,
                                            onClick = { rowMenuOpen = false; pendingDelete = ex },
                                            modifier = Modifier.testTag("exercise_library_delete_${ex.id}")
                                        )
                                    }
                                }
                            }
                        }
                        if (inline) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                favoriteControl()
                                if (showThumb) {
                                    ExerciseThumb(ex, 48.dp, Modifier.testTag("exercise_library_thumb_${ex.id}"))
                                    Spacer(Modifier.width(8.dp))
                                }
                                Box(Modifier.weight(1f).padding(end = 4.dp)) { textContent() }
                                actions()
                            }
                        } else {
                            Column(Modifier.fillMaxWidth()) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    favoriteControl()
                                    if (showThumb) {
                                        ExerciseThumb(ex, 48.dp, Modifier.testTag("exercise_library_thumb_${ex.id}"))
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    Box(Modifier.weight(1f).padding(end = 8.dp)) { textContent() }
                                }
                                Box(Modifier.fillMaxWidth().padding(bottom = 4.dp), contentAlignment = Alignment.CenterEnd) { actions() }
                            }
                        }
                    }
                }
            } }
        }

        }

    }
}

@Composable
internal fun ExerciseLibraryAction(
    tag: String,
    description: String,
    color: Color,
    iconColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier.size(48.dp).background(color)
            .trainPilotClickable(androidx.compose.ui.graphics.RectangleShape, onClick = onClick)
            .semantics { contentDescription = description }.testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(20.dp))
    }
}


@Composable
private fun AddLibraryExerciseButton(label: String, onClick: () -> Unit) {
    val palette = LocalTrainPilotPalette.current
    val glass = palette.isLiquidGlass
    val shape = if (glass) RoundedCornerShape(50) else RoundedCornerShape(11.dp)
    Box(Modifier.size(48.dp).trainPilotClickable(shape, onClick = onClick)
        .testTag("exercise_library_add_custom_button"), contentAlignment = Alignment.Center) {
        Surface(
            shape = shape,
            color = if (glass) Color.Transparent else palette.primary,
            modifier = Modifier.width(if (glass) 48.dp else 38.dp).height(if (glass) 28.dp else 38.dp)
                .liquidDropMaterial(palette, shape, GlassMaterialRole.Button, live = false)
                .testTag("exercise_library_add_custom_button_visual")
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Add, label, tint = if (glass) palette.textPrimary else palette.readablePrimaryLabel(),
                    modifier = Modifier.size(18.dp))
            }
        }
    }
}
