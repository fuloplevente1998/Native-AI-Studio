package com.example.ui.screens
import com.example.ui.theme.liquidViewport
import com.repforge.app.ui.theme.TrainPilotInsets
import com.example.ui.components.TrainPilotListDivider
import com.example.ui.components.landscapeWindow
import com.example.ui.components.trainPilotListPanel
import com.example.ui.components.scrollEdgeFade
import com.example.ui.theme.glassHeaderMaterial
import com.example.ui.theme.pinnedListGlassMaterial
import com.example.ui.theme.glassStateTile
import androidx.compose.foundation.background
import com.example.ui.theme.glassCardFill
import com.example.ui.theme.glassControlFill
import com.example.ui.theme.GlassMaterialRole
import com.example.ui.theme.trainPilotGlassMaterial
import com.example.ui.theme.trainPilotGlassRim
import com.example.ui.theme.glassTile
import com.example.ui.theme.markedSelectionPaint
import com.example.ui.theme.markedSelectionSurface
import androidx.compose.runtime.key
import androidx.compose.runtime.LaunchedEffect
import com.example.ui.components.TrainPilotModalBottomSheet
import com.example.ui.components.trainPilotAnimatedExpansion
import com.repforge.app.ui.theme.trainPilotClickable
import com.repforge.app.ui.theme.trainPilotCombinedClickable
import com.example.ui.components.TrainPilotAlertDialog as AlertDialog
import com.example.ui.components.trainPilotReorderItem
import com.example.ui.components.TrainPilotDeleteButton
import com.example.ui.components.TrainPilotRedCloseButton
import com.example.ui.components.trainPilotSheetTopSafeArea
import com.repforge.app.ui.theme.TrainPilotCardSpacing

import com.repforge.app.ui.theme.TrainPilotOutlinedButton

import com.repforge.app.ui.theme.trainPilotBorder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import com.repforge.app.ui.theme.TrainPilotButton as Button
import com.repforge.app.ui.theme.TrainPilotGlassPrimaryButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.SubScreen
import com.example.ui.components.SubScreenTopBar
import com.example.localization.LocalTrainPilotStrings
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.viewmodel.TrainPilotUiState
import com.example.ui.viewmodel.INLINE_EDITOR_HOST_PROGRAMS

/** FIXES 193: the Programs page content is as wide as the header navigation (was the 12 dp screen gutter plus inner padding). */
private val ProgramsPageGutter = TrainPilotCardSpacing.ScreenGutter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgramsListScreen(
    state: TrainPilotUiState,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleCustomTab: (Boolean) -> Unit,
    onActivateProgram: (String) -> Unit,
    onOpenProgramEditor: (String) -> Unit,
    onOpenExerciseLibrary: () -> Unit,
    onOpenPersonalPlanner: () -> Unit = {},
    onMoveProgramOrder: (Int, Int) -> Unit = { _, _ -> },
    onCreateCustomProgram: (String, String) -> Unit = { _, _ -> },
    onOpenAddCustomExercise: () -> Unit = {},
    onCopyProgram: (String) -> Unit = {},
    onDeleteProgram: (String) -> Unit = {},
    onToggleInlineEditor: (String, String) -> Unit = { id, _ -> onOpenProgramEditor(id) },
    onSaveInlineDrafts: (String, List<com.example.model.StudioProgramPrescriptionDraft>) -> Unit = { _, _ -> },
    onRenameProgram: (String, String) -> Unit = { _, _ -> },
    inlineEditor: @Composable (
        com.example.model.TrainingProgramModel,
        androidx.compose.runtime.snapshots.SnapshotStateMap<Pair<String, String>, com.example.model.StudioProgramPrescriptionDraft>
    ) -> Unit = { _, _ -> }
) {
    val palette = LocalTrainPilotPalette.current
    val strings = LocalTrainPilotStrings.current
    val programById = remember(state.programs) { state.programs.associateBy { it.id } }
    val tabIndexById = remember(state.programs, state.programsTabCustomOnly) {
        state.programs.filter { it.isCustom == state.programsTabCustomOnly }.mapIndexed { index, program -> program.id to index }.toMap()
    }
    val activeProgram = remember(state.programs) { state.programs.firstOrNull { it.isActive } ?: state.programs.firstOrNull() }
    val filteredPrograms = remember(state.programs, state.programsTabCustomOnly, activeProgram?.id) {
        if (state.programsTabCustomOnly) {
            state.programs.filter { it.isCustom }
        } else {
            state.programs.filter { !it.isCustom && it.id != activeProgram?.id }
        }
    }
    val activeAlsoInList = state.programsTabCustomOnly && activeProgram?.isCustom == true
    val activeTagPrefix = if (activeAlsoInList) "active_hero_" else ""
    val activeHost = if (activeAlsoInList) "${INLINE_EDITOR_HOST_PROGRAMS}_hero" else INLINE_EDITOR_HOST_PROGRAMS
    val landscape = landscapeWindow()
    var landscapeProgramId by rememberSaveable { mutableStateOf<String?>(null) }
    val openProgram = programById[state.inlineEditorProgramId]
    val openInPrograms = state.inlineEditorHost == INLINE_EDITOR_HOST_PROGRAMS ||
        state.inlineEditorHost == "${INLINE_EDITOR_HOST_PROGRAMS}_hero"
    val detailProgram = openProgram?.takeIf { openInPrograms } ?: programById[landscapeProgramId] ?: activeProgram
    val programScroll = rememberScrollState()
    var showCreateCustomProgramDialog by remember { mutableStateOf(false) }
    var actionSheetProgramId by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }
    var actionSheetSnapshot by remember { mutableStateOf<com.example.model.TrainingProgramModel?>(null) }
    var deleteConfirmProgram by remember { mutableStateOf<Pair<String, String>?>(null) }
    // Inline editor: one open card at a time; unsaved exercise drafts are guarded before switching.
    val inlinePending = remember(state.inlineEditorProgramId, state.inlineEditorHost) {
        mutableStateMapOf<Pair<String, String>, com.example.model.StudioProgramPrescriptionDraft>()
    }
    var pendingInlineSwitch by remember { mutableStateOf<(() -> Unit)?>(null) }
    val programReorder = com.example.ui.components.rememberTrainPilotReorderState()
    var renameTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    fun isInlineOpen(programId: String, host: String) =
        state.inlineEditorProgramId == programId && state.inlineEditorHost == host
    fun withPrescriptionGuard(switch: () -> Unit) {
        if (openProgram != null && hasUnsavedPrescriptionDrafts(openProgram, inlinePending)) pendingInlineSwitch = switch
        else switch()
    }
    // toggle = card tap; otherwise (menu "Edit") only opens the requested card.
    fun requestInlineEditor(programId: String, host: String, toggle: Boolean = true) {
        if (!toggle && isInlineOpen(programId, host)) return
        withPrescriptionGuard { onToggleInlineEditor(programId, host) }
    }
    fun selectLandscapeProgram(programId: String) {
        if (detailProgram?.id == programId) return
        withPrescriptionGuard {
            if (openInPrograms && openProgram != null) onToggleInlineEditor(openProgram.id, state.inlineEditorHost)
            landscapeProgramId = programId
        }
    }

    pendingInlineSwitch?.let { switch ->
        AlertDialog(
            onDismissRequest = { pendingInlineSwitch = null },
            containerColor = palette.surface,
            title = { Text(trW(state.language, "Mentetlen módosítások", "Unsaved changes", "Ungespeicherte Änderungen", "Modificări nesalvate"), color = palette.textPrimary) },
            text = {
                Text(
                    trW(state.language,
                        "A nyitott program gyakorlatértékei még nincsenek mentve.",
                        "Exercise values in the open program are not saved yet.",
                        "Die Übungswerte des geöffneten Programms sind noch nicht gespeichert.",
                        "Valorile exercițiilor din programul deschis nu sunt încă salvate."),
                    color = palette.textSecondary
                )
            },
            confirmButton = {
                com.repforge.app.ui.theme.TrainPilotSaveButton(
                    onClick = {
                        // Save stays on the open card; switching is a separate tap once the write committed.
                        if (openProgram != null) onSaveInlineDrafts(openProgram.localizedName(state.language), inlinePending.values.toList())
                        pendingInlineSwitch = null
                    },
                    enabled = openProgram != null && !state.libraryMutationBusy,
                    modifier = Modifier.testTag("program_inline_unsaved_save")
                ) { Text(strings.saveBtn, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TrainPilotOutlinedButton(
                        onClick = { pendingInlineSwitch = null },
                        modifier = Modifier.testTag("program_inline_unsaved_cancel")
                    ) { Text(strings.cancelBtn, color = palette.textPrimary) }
                    TrainPilotOutlinedButton(
                        onClick = {
                            inlinePending.clear()
                            pendingInlineSwitch = null
                            switch()
                        },
                        modifier = Modifier.testTag("program_inline_unsaved_discard")
                    ) { Text(trW(state.language, "Elvetés", "Discard", "Verwerfen", "Renunță"), color = palette.textPrimary) }
                }
            }
        )
    }

    renameTarget?.let { (targetId, currentName) ->
        var newName by remember(targetId) { mutableStateOf(currentName) }
        com.example.ui.components.TrainPilotFormSheet(
            onDismissRequest = { renameTarget = null },
            containerColor = palette.surface,
            title = { Text(trW(state.language, "Program átnevezése", "Rename program", "Programm umbenennen", "Redenumește programul"), color = palette.textPrimary) },
            text = {
                com.example.ui.components.TrainPilotTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    shape = SoftShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("program_rename_field")
                )
            },
            confirmButton = {
                com.repforge.app.ui.theme.TrainPilotSaveButton(
                    onClick = {
                        onRenameProgram(targetId, newName.trim())
                        renameTarget = null
                    },
                    enabled = newName.isNotBlank() && newName.trim() != currentName && !state.libraryMutationBusy,
                    modifier = Modifier.testTag("program_rename_save")
                ) { Text(strings.saveBtn, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TrainPilotOutlinedButton(onClick = { renameTarget = null }) { Text(strings.cancelBtn, color = palette.textPrimary) }
            }
        )
    }

    actionSheetProgramId?.let { targetId ->
        val liveProgram = programById[targetId]
        val targetProgram = liveProgram ?: actionSheetSnapshot?.takeIf { it.id == targetId }
        val targetName = targetProgram?.localizedName(state.language) ?: targetId
        val sheetState = rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
            confirmValueChange = { it != SheetValue.Hidden || !state.libraryMutationBusy }
        )
        TrainPilotModalBottomSheet(
            onDismissRequest = { if (!state.libraryMutationBusy) actionSheetProgramId = null },
            sheetState = sheetState,
            containerColor = palette.surface,
            contentColor = palette.textPrimary,
            dragHandle = null,
            modifier = Modifier
                .trainPilotSheetTopSafeArea()
                .testTag("program_action_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                com.example.ui.components.TrainPilotSheetTitleFrame {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = targetName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary,
                                modifier = Modifier.testTag("program_action_sheet_title")
                            )
                            val typeLabel = when {
                                targetProgram == null -> trW(state.language, "A kiválasztott program már nem található", "Selected program was not found", "Ausgewähltes Programm nicht gefunden", "Programul selectat nu a mai fost găsit")
                                targetProgram.isActive && targetProgram.isCustom -> trW(state.language, "Jelenleg aktív • Saját program", "Currently active • Custom program", "Aktuell aktiv • Eigenes Programm", "Activ acum • Program propriu")
                                targetProgram.isActive -> trW(state.language, "Jelenleg aktív • Alap program", "Currently active • Built-in program", "Aktuell aktiv • Standardprogramm", "Activ acum • Program de bază")
                                targetProgram.isCustom -> trW(state.language, "Saját program", "Custom program", "Eigenes Programm", "Program propriu")
                                else -> trW(state.language, "Alap program", "Built-in program", "Standardprogramm", "Program de bază")
                            }
                            Text(
                                text = typeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                        TrainPilotRedCloseButton(
                            onClick = { if (!state.libraryMutationBusy) actionSheetProgramId = null },
                            testTag = "program_action_sheet_close",
                            enabled = !state.libraryMutationBusy
                        )
                    }
                }

                HorizontalDivider(color = palette.cardBorder)

                if (liveProgram != null && targetId == activeProgram?.id) {
                    TrainPilotOutlinedButton(
                        onClick = {
                            actionSheetProgramId = null
                            requestInlineEditor(targetId, activeHost, toggle = false)
                        },
                        enabled = !state.libraryMutationBusy,
                        shape = SoftShape(12.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("program_action_edit")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(trW(state.language, "Szerkesztés", "Edit", "Bearbeiten", "Editează"))
                    }
                }
                TrainPilotOutlinedButton(
                    onClick = {
                        actionSheetProgramId = null
                        renameTarget = targetId to targetName
                    },
                    enabled = !state.libraryMutationBusy && liveProgram != null,
                    shape = SoftShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("program_action_rename")
                ) {
                    Icon(imageVector = Icons.Default.Edit, contentDescription = null, tint = palette.primary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = trW(state.language, "Átnevezés", "Rename", "Umbenennen", "Redenumește"),
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                TrainPilotOutlinedButton(
                    onClick = {
                        actionSheetProgramId = null
                        onCopyProgram(targetId)
                    },
                    enabled = !state.libraryMutationBusy,
                    shape = SoftShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("program_action_copy")
                ) {
                    Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, tint = palette.primary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = trW(state.language, "Másolás saját tervként", "Copy as custom plan", "Als eigenen Plan kopieren", "Copiază ca plan propriu"),
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (liveProgram?.isCustom == true) {
                    TrainPilotDeleteButton(
                        onClick = {
                            actionSheetProgramId = null
                            deleteConfirmProgram = targetId to targetName
                        },
                        enabled = !state.libraryMutationBusy && !liveProgram.isActive,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("program_action_delete"),
                        label = trW(state.language, "Törlés", "Delete", "Löschen", "Șterge")
                    )
                    if (liveProgram.isActive) Text(
                        text = trW(state.language, "Törlés előtt válassz másik aktív programot.",
                            "Select another active program before deleting.",
                            "Wähle vor dem Löschen ein anderes aktives Programm.",
                            "Selectează alt program activ înainte de ștergere."),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        modifier = Modifier.fillMaxWidth().testTag("program_action_delete_unavailable_hint")
                    )
                }
            }
        }
    }

    deleteConfirmProgram?.let { (confirmId, confirmName) ->
        AlertDialog(
            onDismissRequest = { if (!state.libraryMutationBusy) deleteConfirmProgram = null },
            modifier = Modifier.testTag("program_delete_confirm_dialog"),
            containerColor = palette.surfaceCard,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = {
                Text(
                    text = trW(
                        state.language,
                        "Program törlése: $confirmName?",
                        "Delete program: $confirmName?",
                        "Programm löschen: $confirmName?",
                        "Ștergi programul: $confirmName?"
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("program_delete_confirm_title")
                )
            },
            text = {
                Text(
                    text = trW(
                        state.language,
                        "A(z) „$confirmName” saját program végleg törlődik a tárból. A korábbi naplózott edzések megmaradnak. Ha a programhoz tartoznak tervezett naptári alkalmak, előbb ürítsd őket a naptárból.",
                        "The custom program “$confirmName” will be permanently deleted. Your logged workout history is kept. Clear any planned calendar entries for this program first.",
                        "Das eigene Programm „$confirmName“ wird dauerhaft gelöscht. Das Trainingsprotokoll bleibt erhalten. Entferne zuerst geplante Kalendereinträge dieses Programms.",
                        "Programul personalizat „$confirmName” va fi șters definitiv. Jurnalul antrenamentelor anterioare se păstrează. Șterge mai întâi planurile din calendar ale acestui program."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            },
            confirmButton = {
                com.repforge.app.ui.theme.TrainPilotNegativeButton(
                    onClick = {
                        deleteConfirmProgram = null
                        onDeleteProgram(confirmId)
                    },
                    enabled = !state.libraryMutationBusy,
                    modifier = Modifier.testTag("program_delete_confirm_button")
                ) {
                    Text(trW(state.language, "Törlés", "Delete", "Löschen", "Șterge"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TrainPilotOutlinedButton(
                    onClick = { deleteConfirmProgram = null },
                    enabled = !state.libraryMutationBusy,
                    modifier = Modifier.testTag("program_delete_cancel_button")
                ) {
                    Text(strings.cancelBtn, color = palette.textPrimary)
                }
            }
        )
    }

    if (showCreateCustomProgramDialog) {
        var customProgName by remember { mutableStateOf("") }
        var customProgSub by remember { mutableStateOf(trW(state.language, "Saját egyedi összeállítású edzésterv", "Custom workout plan", "Eigener Trainingsplan", "Plan de antrenament personalizat")) }
        com.example.ui.components.TrainPilotFormSheet(
            onDismissRequest = { showCreateCustomProgramDialog = false },
            containerColor = palette.surfaceCard,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = {
                Text(trW(state.language, "Új egyedi program létrehozása", "Create new custom program", "Neues eigenes Programm erstellen", "Creează program personalizat nou"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    com.example.ui.components.TrainPilotTextField(
                        value = customProgName,
                        onValueChange = { customProgName = it },
                        label = { Text(trW(state.language, "Program neve (pl. Kör futás & Erő)", "Program name", "Programmname", "Numele programului")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    com.example.ui.components.TrainPilotTextField(
                        value = customProgSub,
                        onValueChange = { customProgSub = it },
                        label = { Text(trW(state.language, "Rövid leírás / megjegyzés", "Short description / note", "Kurzbeschreibung / Notiz", "Descriere scurtă / notiță")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TrainPilotGlassPrimaryButton(
                    onClick = {
                        showCreateCustomProgramDialog = false
                        onCreateCustomProgram(customProgName, customProgSub)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primary,
                        contentColor = palette.onPrimary
                    )
                ) {
                    Text(trW(state.language, "Létrehozás és szerkesztés", "Create and edit", "Erstellen und bearbeiten", "Creează și editează"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TrainPilotOutlinedButton(onClick = { showCreateCustomProgramDialog = false }) {
                    Text(strings.cancelBtn, color = palette.textPrimary)
                }
            }
        )
    }

    val bottomLiveBar = state.isWorkoutSessionActive && com.example.ui.components.LocalWorkoutRailInset.current == 0.dp
    val bottomInset = when {
        bottomLiveBar && state.statusBannerMessage != null -> 140.dp
        bottomLiveBar -> 84.dp
        state.statusBannerMessage != null -> 68.dp
        else -> 4.dp
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 0.dp)
            .padding(bottom = bottomInset)
    ) {
        if (state.currentSubScreen == SubScreen.PROGRAMS_LIST) {
            SubScreenTopBar(
                title = strings.programsShortcutTitle,
                onBack = onBack,
                onOpenSettings = onOpenSettings,
                modifier = Modifier.padding(horizontal = ProgramsPageGutter)
            )
        } else {
            Spacer(Modifier.height(com.example.ui.theme.LocalGlassTopInset.current + com.example.ui.theme.MainTabContentGap))
        }
        val selector: @Composable () -> Unit = {
        Column(
            modifier = Modifier.padding(horizontal = ProgramsPageGutter),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Segmented Pill: Alap programok (Left) | Saját programok (Right)
            if (palette.isLiquidGlass) {
                val builtinCount = remember(state.programs) { state.programs.count { !it.isCustom } }
                val customCount = state.programs.size - builtinCount
                val labels = listOf(
                    trW(state.language, "Alap programok ($builtinCount)", "Built-in programs ($builtinCount)", "Standardprogramme ($builtinCount)", "Programe de bază ($builtinCount)"),
                    trW(state.language, "Saját programok ($customCount)", "Custom programs ($customCount)", "Eigene Programme ($customCount)", "Programe proprii ($customCount)")
                )
                com.example.ui.components.LiquidSegmentedTabs(labels, if (state.programsTabCustomOnly) 1 else 0,
                    { onToggleCustomTab(it == 1) }, "programs_tab_track",
                    itemTag = { if (it == 1) "programs_tab_custom" else "programs_tab_builtin" }) { _, label, _ ->
                    com.example.ui.components.TrainPilotFitText(label)
                }
            } else Surface(
                shape = SoftShape(24.dp),
                color = palette.glassTile(palette.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .trainPilotGlassRim(palette, SoftShape(24.dp), GlassMaterialRole.Panel)
                    .trainPilotBorder(1.25.dp, palette.sectionBorder, SoftShape(24.dp))
            ) {
                Row(modifier = Modifier.padding(2.dp)) {
                    val builtinCount = remember(state.programs) { state.programs.count { !it.isCustom } }
                    val customCount = state.programs.size - builtinCount
                    val tabs = remember(state.language, builtinCount, customCount) { listOf(
                        false to trW(state.language, "Alap programok ($builtinCount)", "Built-in programs ($builtinCount)", "Standardprogramme ($builtinCount)", "Programe de bază ($builtinCount)"),
                        true to trW(state.language, "Saját programok ($customCount)", "Custom programs ($customCount)", "Eigene Programme ($customCount)", "Programe proprii ($customCount)")
                    ) }
                    val markedPaint = remember(palette) { palette.markedSelectionPaint() }
                    tabs.forEach { (isCustom, label) ->
                        val selected = state.programsTabCustomOnly == isCustom
                        val marked = selected && palette.isLiquidGlass
                        Surface(
                            shape = SoftShape(20.dp),
                            color = if (selected && !marked) palette.glassControlFill(palette.primary, GlassMaterialRole.Selection) else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .then(if (marked) Modifier.markedSelectionSurface(markedPaint, SoftShape(20.dp))
                                    else if (selected) Modifier.trainPilotGlassRim(palette, SoftShape(20.dp), GlassMaterialRole.Selection) else Modifier)
                                .trainPilotClickable(SoftShape(20.dp)) { onToggleCustomTab(isCustom) }
                                .testTag(if (isCustom) "programs_tab_custom" else "programs_tab_builtin")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 6.dp, horizontal = 6.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (marked) markedPaint.onFill else if (selected) palette.onPrimary else palette.textSecondary,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

        }
        }
        val activeCard: @Composable () -> Unit = {
            if (activeProgram != null) {
                val activeName = activeProgram.localizedName(state.language)
                val activeExpanded = if (landscape) detailProgram?.id == activeProgram.id else isInlineOpen(activeProgram.id, activeHost)
                Surface(
                    shape = SoftShape(16.dp),
                    color = palette.glassTile(palette.surface, elevated = activeExpanded),
                    modifier = Modifier
                        .fillMaxWidth()
                        .trainPilotGlassRim(palette, SoftShape(16.dp), GlassMaterialRole.Panel)
                        .trainPilotBorder(1.5.dp, palette.primary, SoftShape(16.dp))
                        .testTag("programs_active_program_card")
                ) {
                    ProgramCardContent(
                        program = activeProgram,
                        language = state.language,
                        isExpanded = activeExpanded,
                        tagPrefix = activeTagPrefix,
                        emblemSize = 40.dp,
                        emphasizeActiveBadge = true,
                        detailSelection = landscape,
                        onActivateProgram = { onActivateProgram(activeProgram.id) },
                        onOpenMoreActions = {
                            actionSheetSnapshot = activeProgram
                            actionSheetProgramId = activeProgram.id
                        },
                        headerModifier = Modifier.trainPilotCombinedClickable(
                            shape = SoftShape(16.dp),
                            onLongClickLabel = trW(state.language, "Program műveletek: $activeName", "Program actions: $activeName", "Programmaktionen: $activeName", "Acțiuni program: $activeName"),
                            onLongClick = {
                                actionSheetSnapshot = activeProgram
                                actionSheetProgramId = activeProgram.id
                            },
                            onClick = {
                                if (landscape) selectLandscapeProgram(activeProgram.id)
                                else requestInlineEditor(activeProgram.id, activeHost)
                            }
                        )
                    )
                }
            }

        }
        val programs: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {
        Spacer(Modifier.height(4.dp))
        // FIXES 193: one fully rounded frame (the square bottom corners read as a white rectangle) and a gutter as narrow as the header.
        val listTopShape = RoundedCornerShape(26.dp)
        com.example.ui.theme.GlassScrollChrome(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = ProgramsPageGutter).clip(listTopShape)
                .testTag("programs_list_frame"),
            rootInset = 0.dp,
            localWindow = true,
            bottomInPanel = true,
            panel = if (palette.isLiquidGlass) Modifier.liquidViewport(palette, SoftShape(24.dp)) else Modifier.trainPilotListPanel(),
            top = {
                Column(
                    Modifier.fillMaxWidth().pinnedListGlassMaterial(palette, listTopShape)
                ) {
                    Text(
                        text = if (state.programsTabCustomOnly) trW(state.language, "Saját készítésű és generált tervek", "Custom and generated plans", "Eigene und generierte Pläne", "Planuri proprii și generate") else strings.moreProgramsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                        modifier = Modifier.fillMaxWidth()
                            .padding(TrainPilotInsets.compact)
                            .testTag("programs_fixed_list_header")
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        thickness = 1.dp,
                        color = palette.cardBorder.copy(alpha = .85f)
                    )
                }
            },
            bottom = {
                if (!landscape) {
                    // FIXES 200: the action sits on the shared panel background (no own material, divider or corners);
                    // the list fades out just above it instead of running under a separate bar.
                    val singleAction = !state.programsTabCustomOnly
                    Column(Modifier.fillMaxWidth().padding(top = if (singleAction) 0.dp else if (palette.isLiquidGlass) 2.dp else 4.dp)
                        .testTag("programs_fixed_actions"),
                        verticalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                    Column(Modifier.fillMaxWidth()
                        .padding(horizontal = if (singleAction) 6.dp else 8.dp,
                            vertical = if (singleAction) 6.dp else if (palette.isLiquidGlass) 2.dp else 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TrainPilotGlassPrimaryButton(
                                onClick = { showCreateCustomProgramDialog = true },
                                // The bar owns the material; the action is a filled button inside it (FIXES 197, B2).
                                liveMaterial = false,
                                pinnedChrome = false,
                                shape = SoftShape(18.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.primary,
                                    contentColor = palette.onPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 50.dp)
                                    .testTag("programs_create_custom_program_button")
                            ) {
                                Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(trW(state.language, "Új program", "New program", "Neues Programm", "Program nou"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            }

                            if (state.programsTabCustomOnly) TrainPilotOutlinedButton(
                                onClick = onOpenAddCustomExercise,
                                shape = SoftShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 50.dp)
                                    .testTag("programs_create_custom_exercise_button")
                            ) {
                                Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = palette.primary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(trW(state.language, "Új gyakorlat", "New exercise", "Neue Übung", "Exercițiu nou"), style = MaterialTheme.typography.labelLarge, color = palette.primary, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (state.programsTabCustomOnly) TrainPilotOutlinedButton(
                            onClick = onOpenExerciseLibrary,
                            shape = SoftShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("programs_exercise_picker")
                        ) {
                            Text(
                                text = "${strings.exercisePickerTitle} (${state.exercises.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary
                            )
                        }
                    }
                    }
                }
            }
        ) { scrollModifier, topInset, bottomBarInset ->
            Column(
                // FIXES 195/200: the viewport ends above the "Új program" action, and the last 24 dp fade into the
                // shared panel background while more rows follow, so there is no hard edge above the action.
                scrollModifier.padding(bottom = bottomBarInset)
                    .scrollEdgeFade(bottom = if (programScroll.canScrollForward) 24.dp else 0.dp)
                    .verticalScroll(programScroll).testTag("programs_list_scroll")
                    .padding(horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Spacer(Modifier.height(topInset))
                if (!landscape && activeProgram != null && isInlineOpen(activeProgram.id, activeHost)) {
                    LaunchedEffect(activeProgram.id, activeHost) { programScroll.scrollTo(0) }
                    ProgramCardEditorContent(activeProgram, state.language, activeTagPrefix) {
                        inlineEditor(activeProgram, inlinePending)
                    }
                }

                if (filteredPrograms.isEmpty() && state.programsTabCustomOnly) {
                    Surface(
                        shape = SoftShape(16.dp),
                        color = palette.glassCardFill(palette.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .trainPilotGlassMaterial(palette, SoftShape(16.dp), GlassMaterialRole.Performance)
                            .trainPilotBorder(1.dp, palette.cardBorder, SoftShape(16.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = trW(state.language, "Még nincs saját generált programod", "No custom generated programs yet", "Noch keine eigenen Programme", "Nu ai încă programe personalizate"),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                            Text(
                                text = trW(
                                    state.language,
                                    "Készíts személyre szabott edzéstervet a Kezdőprofil (A01) varázslóval vagy hozz létre saját programot!",
                                    "Build a personalized workout plan with the Starter Profile (A01) wizard or create a custom program!",
                                    "Erstelle einen personalisierten Trainingsplan mit dem Startprofil (A01) oder lege ein eigenes Programm an!",
                                    "Creează un plan personalizat cu profilul de bază (A01) sau adaugă un program propriu!"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            TrainPilotGlassPrimaryButton(
                                onClick = onOpenPersonalPlanner,
                                colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                                shape = SoftShape(12.dp)
                            ) {
                                Text(trW(state.language, "Kezdőprofil és egyéni terv (A01)", "Starter profile & custom plan (A01)", "Startprofil & eigener Plan (A01)", "Profil de bază și plan propriu (A01)"), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Reorder requires measured neighbours, including offscreen cards. Keep its existing
                // scroll container and stable composition identity; repeated cards use paint, not a lens.
                Column(Modifier.fillMaxWidth()) {
                    filteredPrograms.forEachIndexed { index, program -> key(program.id) {
                        val progName = program.localizedName(state.language)
                        val isExpanded = if (landscape) detailProgram?.id == program.id else isInlineOpen(program.id, INLINE_EDITOR_HOST_PROGRAMS)
                        if (index > 0) TrainPilotListDivider()
                        // FIXES 196 (B): no outline around the open program. Measured on 1.7.13 at 393x852 dp the
                        // open card is 1273 dp tall inside a 674 dp window, so a frame around it can never close on
                        // screen; it always left two cut edges. The open state is a lighter background band instead.
                        Surface(
                            shape = SoftShape(14.dp),
                            color = when {
                                isExpanded -> palette.glassStateTile(palette.primary, palette.primary.copy(alpha = .16f), strong = true)
                                program.isActive -> palette.glassStateTile(palette.primary, palette.primary.copy(alpha = .09f))
                                else -> Color.Transparent
                            },
                            modifier = Modifier.fillMaxWidth()
                                .trainPilotReorderItem(programReorder, program.id, index, layerWhenIdle = false)
                                .testTag("program_card_${program.id}")
                        ) {
                            ProgramCardContent(
                                program = program,
                                language = state.language,
                                isExpanded = isExpanded,
                                tagPrefix = "",
                                emblemSize = 36.dp,
                                detailSelection = landscape,
                                onActivateProgram = { onActivateProgram(program.id) },
                                onOpenMoreActions = {
                                    actionSheetSnapshot = program
                                    actionSheetProgramId = program.id
                                },
                                headerModifier = Modifier.trainPilotCombinedClickable(
                                    shape = SoftShape(14.dp),
                                    onLongClickLabel = trW(state.language, "Program műveletek: $progName", "Program actions: $progName", "Programmaktionen: $progName", "Acțiuni program: $progName"),
                                    onLongClick = {
                                        actionSheetSnapshot = program
                                        actionSheetProgramId = program.id
                                    },
                                    onClick = {
                                        if (landscape) selectLandscapeProgram(program.id)
                                        else requestInlineEditor(program.id, INLINE_EDITOR_HOST_PROGRAMS)
                                    }
                                ),
                                expandedContent = if (landscape) null else ({ inlineEditor(program, inlinePending) }),
                                reorderSlot = {
                                    com.example.ui.components.TrainPilotReorderHandle(
                                        state = programReorder,
                                        key = program.id,
                                        index = index,
                                        lastIndex = filteredPrograms.lastIndex,
                                        gap = 1.dp,
                                        label = trW(state.language, "Sorrend: tartsd nyomva és húzd", "Order: press and hold, then drag", "Reihenfolge: gedrückt halten und ziehen", "Ordine: ține apăsat și trage"),
                                        moveUpLabel = trW(state.language, "Feljebb mozgatás", "Move up", "Nach oben", "Mută mai sus"),
                                        moveDownLabel = trW(state.language, "Lejjebb mozgatás", "Move down", "Nach unten", "Mută mai jos"),
                                        testTag = "program_drag_handle_${program.id}",
                                        onMove = { from, to ->
                                            val fromId = filteredPrograms.getOrNull(from)?.id
                                            val toId = filteredPrograms.getOrNull(to)?.id
                                                                                        onMoveProgramOrder(
                                                (tabIndexById[fromId] ?: -1),
                                                (tabIndexById[toId] ?: -1)
                                            )
                                        },
                                        modifier = Modifier.padding(end = 2.dp)
                                    )
                                }
                            )
                        }
                    } }
                }
                Spacer(Modifier.height(4.dp))
            }
        }
        }
        if (landscape) {
            Row(Modifier.fillMaxSize().testTag("programs_landscape"), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ProgramSideActions(state.language, state.programsTabCustomOnly, strings.exercisePickerTitle,
                    { showCreateCustomProgramDialog = true }, onOpenAddCustomExercise, onOpenExerciseLibrary)
                Column(Modifier.weight(0.9f)) {
                    selector()
                    programs()
                }
                Column(Modifier.weight(1.1f).padding(end = ProgramsPageGutter), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    activeCard()
                    if (detailProgram != null) key(detailProgram.id) {
                        val editing = openInPrograms && openProgram?.id == detailProgram.id
                        ProgramLandscapeDetails(detailProgram, state.language, editing, onToggleEdit = {
                            if (editing) withPrescriptionGuard {
                                landscapeProgramId = detailProgram.id
                                onToggleInlineEditor(detailProgram.id, state.inlineEditorHost)
                            } else requestInlineEditor(detailProgram.id,
                                if (detailProgram.id == activeProgram?.id) activeHost else INLINE_EDITOR_HOST_PROGRAMS,
                                toggle = false)
                        }) { inlineEditor(detailProgram, inlinePending) }
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                selector()
                if (activeProgram != null) Box(Modifier.padding(horizontal = ProgramsPageGutter)) { activeCard() }
            }
            programs()
        }
    }
}
