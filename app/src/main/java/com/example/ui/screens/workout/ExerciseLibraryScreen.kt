package com.example.ui.screens

import com.example.ui.theme.liquidViewport
import com.example.ui.components.viewportFade
import com.repforge.app.ui.theme.TrainPilotIconButtonShape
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
import androidx.compose.foundation.verticalScroll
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
import com.repforge.app.ui.theme.SoftShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import com.example.model.AlternativeFilter
import com.example.model.EquipmentFit
import com.example.model.MyEquipment
import com.example.ui.components.ExerciseThumb
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.launch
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
    onSaveMyEquipment: ((String, List<String>, (Boolean) -> Unit) -> Unit)? = null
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
    val context = androidx.compose.ui.platform.LocalContext.current
    val viewStore = remember(context) { context.exerciseLibraryViewStore() }
    val viewMode by remember(viewStore) { libraryViewModeFlow(viewStore) }
        .collectAsState(initial = ExerciseLibraryViewMode.LIST)
    val viewScope = androidx.compose.runtime.rememberCoroutineScope()
    val fontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
    var pendingGearSave by remember(timedOnly) { mutableStateOf<Any?>(null) }
    val mineActive = mineOnly && state.userGearConfigured
    if (myEquipmentSheet && onSaveMyEquipment != null) {
        MyEquipmentSheet(state.language, state.userWorkoutLocationHu,
            state.userSelectedEquipmentHu.takeIf { state.userGearConfigured }.orEmpty(),
            state.userGearConfigured,
            onDismiss = { myEquipmentSheet = false },
            onSave = { place, items ->
                val request = Any()
                pendingGearSave = request
                myEquipmentSheet = false
                // A location-only save need not change the gear text. Respect later filter choices.
                onSaveMyEquipment(place, items) { saved ->
                    if (pendingGearSave === request) {
                        pendingGearSave = null
                        if (saved) {
                            mineOnly = true
                            equipment = null
                        }
                    }
                }
            })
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
    val gear = remember(mineActive, state.userSelectedEquipmentHu) {
        if (mineActive) MyEquipment.gearKeys(state.userSelectedEquipmentHu) else emptySet()
    }
    val filtered = remember(pool, state.selectedExerciseCategory, state.exerciseSearchQuery, state.language, ownOnly,
        state.favoriteExercisesOnly, state.favoriteExerciseIds, region, selectedEquipment, mineActive,
        gear) { pool.filter { ex ->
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
            (!mineActive || MyEquipment.fit(ex.id, ex.isCustom, gear) != EquipmentFit.NO) &&
            (!state.favoriteExercisesOnly || ex.id in state.favoriteExerciseIds)
    } }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().padding(
            start = TrainPilotCardSpacing.ScreenGutter,
            end = TrainPilotCardSpacing.ScreenGutter,
            top = 4.dp,
            bottom = 8.dp
        )
    ) {
        // Use the sheet's measured width. Keep room for a search field and full-size touch targets.
        val wide = maxWidth >= 600.dp && com.example.ui.components.landscapeWindow()
        val filterWidth = (maxWidth * .36f).coerceIn(224.dp, 304.dp)
        val resultsWidth = if (wide) maxWidth - filterWidth - 10.dp else maxWidth
        val filters: @Composable () -> Unit = {
                Surface(
                    shape = SoftShape(18.dp),
                    color = if (palette.isLiquidGlass) Color.Transparent else palette.surface,
                    modifier = Modifier.fillMaxWidth()
                        .pinnedListGlassMaterial(palette, SoftShape(18.dp))
                        .trainPilotBorder(1.dp, palette.cardBorder, SoftShape(18.dp))
                ) {
                    Column(Modifier.padding(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val addLabel = trW(state.language, "Új gyakorlat", "New exercise", "Neue Übung", "Exercițiu nou")
                        if (!embedded) {
                            SubScreenTopBar(
                                title = if (state.exerciseSwapMode) strings.exercisePickerTitle else strings.exerciseLibraryTitle,
                                headerInset = if (wide) 4.dp else if (com.example.ui.components.LocalTrainPilotInSheet.current) 12.dp else 0.dp,
                                onBack = onBack,
                                onOpenSettings = onOpenSettings,
                                rightExtraContent = {
                                    if (state.exerciseSwapMode) {
                                        if (canRemove) {
                                            Box(Modifier.size(48.dp)
                                                .trainPilotClickable(TrainPilotIconButtonShape) { confirmRemove = true }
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
                            if (embedded && !wide) AddLibraryExerciseButton(addLabel, onOpenAddCustomExercise)
                        }
                        val search: @Composable (Modifier) -> Unit = { modifier ->
                            CompactJournalSearchField(state.exerciseSearchQuery, onSearchQueryChange,
                                trW(state.language, "Gyakorlat keresése…", "Search exercises…",
                                    "Übungen suchen…", "Caută exerciții…"), modifier)
                        }
                        val viewToggle: @Composable () -> Unit = {
                            ExerciseViewModeToggle(viewMode, state.language) { mode ->
                                viewScope.launch { saveLibraryViewMode(viewStore, mode) }
                            }
                        }
                        BoxWithConstraints(Modifier.fillMaxWidth()) {
                            val separateControls = wide || maxWidth < 196.dp + 160.dp * fontScale ||
                                activeRegion != null || selectedEquipment != null || mineActive
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (separateControls) {
                                    search(Modifier.fillMaxWidth())
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { filterActions() }
                                        viewToggle()
                                    }
                                } else Row(horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically) {
                                    search(Modifier.weight(1f))
                                    filterActions()
                                }
                                val muscleLabel = trW(state.language, "Izomtérkép", "Muscle map", "Muskelkarte", "Hartă musculară")
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                    verticalAlignment = Alignment.CenterVertically) {
                                    if (wide) {
                                        com.example.ui.components.LandscapeIconAction(
                                            activeRegion?.let { "$muscleLabel · ${it.label(state.language)}" } ?: muscleLabel,
                                            Icons.Default.AccessibilityNew, "exercise_muscle_toggle",
                                            selected = activeRegion != null) { musclePickerOpen = true }
                                    } else TrainPilotFilterChip(
                                        selected = activeRegion != null, onClick = { musclePickerOpen = true },
                                        label = {
                                            Text(activeRegion?.let { "$muscleLabel · ${it.label(state.language)}" } ?: muscleLabel,
                                                fontSize = MaterialTheme.typography.labelMedium.fontSize, maxLines = 3,
                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                        },
                                        leadingIcon = { if (!separateControls) Icon(Icons.Default.AccessibilityNew, null, modifier = Modifier.size(18.dp)) },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("exercise_muscle_toggle"),
                                        liveGlass = false, prominentSelection = true, contentSpacing = 3.dp, horizontalPadding = 8.dp
                                    )
                                    if (availableEquipment.isNotEmpty()) {
                                        ExerciseEquipmentPicker(state.language, availableEquipment, selectedEquipment,
                                            modifier = if (wide) Modifier.size(48.dp) else Modifier.weight(1f), showIcon = !separateControls, iconOnly = wide,
                                            myEquipment = onSaveMyEquipment?.let {
                                                MyEquipmentPickerState(state.userGearConfigured, mineActive,
                                                    myEquipmentSummary(state.language, state.userWorkoutLocationHu,
                                                        state.userSelectedEquipmentHu, state.userGearConfigured),
                                                    onSelect = { pendingGearSave = null; mineOnly = true; equipment = null },
                                                    onEdit = { pendingGearSave = null; myEquipmentSheet = true })
                                            }) { pendingGearSave = null; mineOnly = false; equipment = it }
                                    }
                                    if (embedded && wide) AddLibraryExerciseButton(addLabel, onOpenAddCustomExercise)
                                    if (!separateControls) viewToggle()
                                }
                            }
                        }
                    }
                }
        }
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (wide) {
                Column(Modifier.width(filterWidth).testTag("library_side_filters").verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                    filters()
                }
            }
        com.example.ui.theme.GlassScrollChrome(
            modifier = Modifier.weight(1.1f).fillMaxSize().clipToBounds(),
            rootInset = 0.dp,
            localWindow = true,
            top = if (wide) null else filters,
            bottom = {
        if (!state.exerciseSwapMode && state.quickWorkoutQueue.isNotEmpty()) {
            Surface(
                shape = SoftShape(14.dp),
                color = if (palette.isLiquidGlass) Color.Transparent else palette.glassStateTile(palette.primary, palette.primary.copy(alpha = 0.14f)),
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                    .pinnedListGlassMaterial(palette, SoftShape(14.dp))
                    .testTag("exercise_library_fixed_queue")
                    .trainPilotBorder(1.5.dp, palette.primary, SoftShape(14.dp))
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
                        shape = SoftShape(10.dp),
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
        val scroll = androidx.compose.foundation.lazy.rememberLazyListState()
        LazyColumn(
            state = scroll,
            modifier = scrollModifier.padding(top = 4.dp)
                .then(if (palette.isLiquidGlass) Modifier.liquidViewport(palette, SoftShape(24.dp))
                    else Modifier.trainPilotListPanel())
                .viewportFade(scroll, !palette.isLiquidGlass && !state.exerciseSwapMode &&
                    state.quickWorkoutQueue.isNotEmpty(), top = false)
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
            val rowActions = ExerciseRowActions(
                onOpen = onSelectExercise, onToggleFavorite = onToggleFavorite, onStart = requestStart,
                onAddToQueue = onAddExerciseToQueue, onRemoveFromQueue = onRemoveExerciseFromQueue,
                onDelete = if (onDeleteCustomExercise != null) { ex -> pendingDelete = ex } else null)
            val gridColumns = if (viewMode == ExerciseLibraryViewMode.GRID) ExerciseLibraryViewMode.gridColumns(fontScale, if (wide) resultsWidth.value else 0f) else 0
            if (gridColumns > 0) {
                val chunks = filtered.chunked(gridColumns)
                items(chunks, key = { chunk -> "grid_${chunk.first().id}" }, contentType = { "exercise_grid" }) { chunk ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        chunk.forEach { ex ->
                            ExerciseGridCard(ex, state, ex.id in queueIds, ex.id in state.favoriteExerciseIds, rowActions,
                                Modifier.weight(1f))
                        }
                        repeat(gridColumns - chunk.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            } else itemsIndexed(filtered, key = { _, ex -> ex.id }, contentType = { _, _ -> "exercise" }) { index, ex ->
                // FIXES 199: Liquid keeps the proven light list (transparent rows, hairline between them) because
                // per-row glass stuttered there; flat themes get separate cards with an 8 dp gap and a 4 dp side
                // margin, so long two-line names keep their width.
                if (palette.isLiquidGlass) Column(Modifier.fillMaxWidth()) {
                    if (index > 0) TrainPilotListDivider()
                    ExerciseListRow(ex, state, ex.id in queueIds, ex.id in state.favoriteExerciseIds, rowActions)
                } else Box(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp)) {
                    ExerciseListRow(ex, state, ex.id in queueIds, ex.id in state.favoriteExerciseIds, rowActions)
                }
            }
        }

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
    val shape = com.example.ui.components.HeaderCapsuleShape
    Box(Modifier.size(com.example.ui.components.iconCapsuleWidth(glass), 48.dp).trainPilotClickable(shape, onClick = onClick)
        .testTag("exercise_library_add_custom_button"), contentAlignment = Alignment.Center) {
        Surface(
            shape = shape,
            color = if (glass) Color.Transparent else palette.primary,
            modifier = Modifier.width(com.example.ui.components.iconCapsuleWidth(glass)).height(com.example.ui.components.iconCapsuleHeight(glass))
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
