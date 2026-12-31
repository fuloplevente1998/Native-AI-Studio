package com.example.ui.screens

import com.repforge.app.ui.theme.TrainPilotInsets
import com.repforge.app.localization.I18nOverlay
import com.example.ui.screens.settings.SettingsCategory
import androidx.compose.foundation.lazy.LazyColumn
import com.example.ui.screens.settings.SettingsThemePanelState
import com.example.ui.screens.settings.rememberSettingsThemePanelState

import com.example.ui.theme.liquidDropMaterial

import androidx.compose.ui.semantics.semantics

import androidx.compose.foundation.BorderStroke

import com.example.ui.theme.trainPilotGlassRim

import com.example.ui.theme.GlassMaterialRole

import com.example.ui.theme.glassControlFill

import com.example.ui.theme.glassStateTile
import com.example.ui.theme.trainPilotGlassMaterial
import com.example.ui.theme.expandableGlassMaterial
import com.example.ui.theme.glassCardFill
import com.example.ui.theme.glassTile
import com.example.ui.theme.trainPilotPageBackdrop
import com.example.ui.theme.LocalGlassTopInset
import com.example.ui.components.customThemeText
import com.example.ui.components.trainPilotAnimatedExpansion
import com.example.ui.components.scrollEdgeFade

import com.example.ui.components.TrainPilotAlertDialog as AlertDialog

import com.repforge.app.ui.theme.TrainPilotCardSpacing
import com.repforge.app.ui.theme.TrainPilotFrames

import com.example.ui.components.trainPilotAnimatedExpansion
import com.repforge.app.ui.theme.trainPilotClickable
import com.repforge.app.ui.theme.trainPilotBorder

import androidx.compose.foundation.background
import com.example.ui.theme.GlassScene
import com.example.ui.theme.goldGlassEdge
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import com.repforge.app.ui.theme.contentSafeShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Info
import androidx.compose.foundation.layout.size
import androidx.compose.material3.VerticalDivider
import com.example.ui.theme.markedSelectionPaint
import com.example.ui.theme.markedSelectionSurface
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import com.repforge.app.ui.theme.TrainPilotButton as Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.localization.LocalizedStrings
import com.example.model.AppLanguage
import com.example.model.SubScreen
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.viewmodel.TrainPilotUiState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * 4/4 #1 BEÁLLÍTÁSOK (Mockup 4/4 #1 + main Beállítások + 4 lenyíló téma-kategória oszlopokban)
 */
@Composable
fun SettingsMainScreen(
    uiState: TrainPilotUiState,
    strings: LocalizedStrings,
    onBack: () -> Unit,
    onOpenPalettePicker: () -> Unit,
    onSelectPalette: (Int) -> Unit = {},
    onSelectLanguage: (AppLanguage) -> Unit,
    languageAuto: Boolean = false,
    onSelectLanguageAuto: (Boolean) -> Unit = {},
    onSelectLanguageCode: ((String) -> Unit)? = null, // FIXES 205: extra languages
    onSaveMyEquipment: (String, List<String>) -> Unit = { _, _ -> },
    onCycleRestTimer: () -> Unit,
    onToggleSoundAlert: (Boolean) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onToggleProgressionModal: (Boolean) -> Unit,
    onNavigateToSubScreen: (SubScreen) -> Unit,
    onShowBanner: (String) -> Unit,
    onCloudSyncCompleted: () -> Unit = {},
    onPreviewProgression: (String, String, Boolean) -> Unit = { _, _, _ -> },
    onApproveProgression: () -> Unit = {},
    onEditProgressionPreview: () -> Unit = {},
    onUndoProgression: () -> Unit = {},
    themePanelState: SettingsThemePanelState = rememberSettingsThemePanelState()
) {
    val palette = LocalTrainPilotPalette.current

    val expandedMainThemesSection = themePanelState.expanded
    val expandedThemeFamily = themePanelState.familyName
    val revealThemeId = themePanelState.revealId
    var showPrivacyPolicyDialog by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val secUnit = tr(uiState.language, "mp", "sec", "Sek.", "sec")

    if (showPrivacyPolicyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyPolicyDialog = false },
            containerColor = palette.surfaceCard,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = {
                Text(
                    text = tr(uiState.language, "Adatvédelmi tájékoztató", "Privacy Policy", "Datenschutzhinweise", "Informare privind confidențialitatea"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                val privacyScroll = rememberScrollState()
                Column(
                    modifier = Modifier
                        .heightIn(max = 420.dp)
                        // FIXES 198: the text fades out before the close button instead of ending in a cut line.
                        .scrollEdgeFade(top = if (privacyScroll.canScrollBackward) 16.dp else 0.dp,
                            bottom = if (privacyScroll.canScrollForward) 16.dp else 0.dp)
                        .verticalScroll(privacyScroll)
                        .testTag("settings_privacy_dialog"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = com.repforge.app.PrivacyPolicy.text(uiState.language.code.lowercase()),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textPrimary
                    )
                }
            },
            confirmButton = {
                com.repforge.app.ui.theme.TrainPilotGlassPrimaryButton(
                    onClick = { showPrivacyPolicyDialog = false },
                    shape = SoftShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary)
                ) {
                    Text(strings.closeAction, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    val split = com.example.ui.components.landscapeWindow() && !com.example.ui.components.LocalTrainPilotInSheet.current
    val category = themePanelState.category.takeIf { split }
    val settingsListState = if (split) themePanelState.detailList else themePanelState.listState
    val themeIndex = if (split) 0 else 2
    val topInset = LocalGlassTopInset.current
    var revealReadyId by androidx.compose.runtime.remember { mutableStateOf<Int?>(null) }
    var previousPaletteId by rememberSaveable { mutableStateOf(palette.id) }
    androidx.compose.runtime.LaunchedEffect(palette.id, uiState.selectedPaletteId, expandedMainThemesSection, expandedThemeFamily) {
        // Also handle a new selection arriving from the quick palette sheet or a newer
        // settings-flow write while this family is open. Do not reopen a collapsed group.
        if (previousPaletteId != palette.id && palette.id == uiState.selectedPaletteId) {
            previousPaletteId = palette.id
            if (expandedMainThemesSection && expandedThemeFamily == palette.subGroup.name)
                themePanelState.revealId = palette.id
        }
    }
    androidx.compose.runtime.LaunchedEffect(revealThemeId, uiState.selectedPaletteId, palette.id, expandedMainThemesSection, topInset, category) {
        revealReadyId = null
        val requested = revealThemeId
        if ((category == null || category == SettingsCategory.THEMES) && expandedMainThemesSection && requested != null &&
            requested == uiState.selectedPaletteId && requested == palette.id) {
            snapshotFlow { settingsListState.layoutInfo.totalItemsCount }.first { it > themeIndex }
            androidx.compose.runtime.withFrameNanos { }
            // Re-anchor the group after the new root has a viewport. A child requester
            // must not finish and clear the request before the parent is measured.
            val layout = settingsListState.layoutInfo
            val group = layout.visibleItemsInfo.firstOrNull { it.key == "settings_themes" }
            if (group == null || group.offset < layout.viewportStartOffset ||
                group.offset + group.size > layout.viewportEndOffset) {
                settingsListState.scrollToItem(themeIndex)
            }
            androidx.compose.runtime.withFrameNanos { }
            revealReadyId = requested
        }
    }

    val bottomInset = com.example.ui.theme.LocalGlassBottomInset.current
    val gutter = if (split) 12.dp else TrainPilotCardSpacing.ScreenGutter
    val divider = if (palette.isLiquidGlass) palette.textPrimary.copy(alpha = .32f) else palette.cardBorder
    Row(Modifier.fillMaxSize().trainPilotPageBackdrop(palette)) {
        if (split) {
            val panelShape = SoftShape(24.dp)
            val satin = GlassScene.satin(palette)
            Column(Modifier.weight(0.36f).padding(horizontal = gutter).padding(top = 6.dp + topInset)
                .then(if (satin) Modifier.padding(bottom = 6.dp).trainPilotGlassMaterial(palette, panelShape)
                    .clip(panelShape).padding(horizontal = 6.dp, vertical = 4.dp) else Modifier)) {
                SubScreenTopBar(title = strings.settingsTitle, onBack = onBack, onOpenSettings = {},
                    headerInset = if (satin) 10.dp else 0.dp)
                SettingsCategories(uiState.language, strings, themePanelState, bottomInset)
            }
            VerticalDivider(Modifier.padding(top = 8.dp + topInset, bottom = 8.dp + bottomInset)
                .testTag("settings_pane_divider"), color = divider)
        }
        // Each scroll helper remembers its own list. Rotation must not leave the
        // landscape detail indicator observing the full portrait list.
        androidx.compose.runtime.CompositionLocalProvider(com.example.ui.theme.LocalBoundedGlassPanels provides true) {
        androidx.compose.runtime.key(split) {
            com.example.ui.components.TrainPilotScrollableListBox(
                lazyListState = settingsListState, modifier = Modifier.weight(0.64f).fillMaxSize()
            ) {
                LazyColumn(
                    state = settingsListState,
                    modifier = Modifier.fillMaxSize().testTag("settings_main_screen"),
                    contentPadding = PaddingValues(start = gutter, end = gutter,
                        top = 6.dp + topInset, bottom = 6.dp + bottomInset),
                    verticalArrangement = Arrangement.spacedBy(TrainPilotCardSpacing.CardGap)
                ) {
        if (!split) item(key = "settings_header", contentType = "section") {
            SubScreenTopBar(
                title = strings.settingsTitle,
                onBack = onBack,
                onOpenSettings = {},
                headerInset = 12.dp
            )
        }

        // Google Cloud Szinkron (Drive appDataFolder + Managed Naptár)
        if (category == null || category == SettingsCategory.CLOUD) item(key = "settings_cloud", contentType = "section") {
            StudioGoogleCloudSyncCard(
                onShowBanner = onShowBanner,
                onCloudSyncCompleted = onCloudSyncCompleted,
                initiallyExpanded = split
            )
        }

        // One shared frame owns the compact header and the expanded category panels.
        if (category == null || category == SettingsCategory.THEMES) item(key = "settings_themes", contentType = "section") {
            val navPosition by com.example.ui.components.rememberNavBarPosition()
            val navContext = androidx.compose.ui.platform.LocalContext.current.applicationContext
            val navScope = androidx.compose.runtime.rememberCoroutineScope()
            val themeName = when (uiState.language) {
                com.example.model.AppLanguage.HU -> palette.nameHu; com.example.model.AppLanguage.EN -> I18nOverlay.en(palette.nameEn)
                com.example.model.AppLanguage.DE -> palette.nameDe; com.example.model.AppLanguage.RO -> palette.nameRo
            }
            val navSummary = if (navPosition == com.example.ui.components.NavBarPosition.BOTTOM)
                tr(uiState.language, "navigáció alul", "navigation at the bottom", "Navigation unten", "navigație jos")
            else tr(uiState.language, "navigáció felül", "navigation at the top", "Navigation oben", "navigație sus")
            val toggleThemesHint = "$themeName • $navSummary"
            Surface(
                shape = SoftShape(18.dp),
                color = if (palette.isLiquidGlass) androidx.compose.ui.graphics.Color.Transparent else palette.cardPaint,
                modifier = Modifier.fillMaxWidth().expandableGlassMaterial(palette, SoftShape(18.dp), expandedMainThemesSection)
                    .trainPilotBorder(TrainPilotFrames.page(palette.sectionBorder, palette.primary), SoftShape(18.dp))
                    .trainPilotAnimatedExpansion()
                    .testTag("settings_themes_group")
            ) {
                Column(modifier = Modifier.padding(TrainPilotInsets.compact), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        shape = SoftShape(14.dp),
                        color = Color.Transparent,
                        modifier = Modifier.fillMaxWidth().trainPilotClickable(SoftShape(14.dp)) {
                            themePanelState.expanded = !expandedMainThemesSection
                            if (!themePanelState.expanded) themePanelState.revealId = null
                        }.testTag("settings_open_palettes_row")
                    ) {
                        Row(
                            modifier = Modifier.padding(TrainPilotInsets.compact),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(customThemeText(uiState.language, "Téma és testreszabás", "Theme and layout", "Design und Anpassung", "Temă și personalizare"), style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                Text(toggleThemesHint, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                            Icon(imageVector = if (expandedMainThemesSection) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null, tint = palette.textSecondary)
                        }
                    }

                    if (expandedMainThemesSection) {
                        com.example.ui.components.StudioPaletteCategories(
                            language = uiState.language,
                            selectedId = if (palette.id == -1) -1 else uiState.selectedPaletteId,
                            expanded = com.example.ui.theme.PaletteCategory.entries.firstOrNull { it.name == expandedThemeFamily },
                            onExpand = { themePanelState.familyName = it?.name.orEmpty(); themePanelState.revealId = null },
                            onSelect = { id ->
                                themePanelState.expanded = true
                                themePanelState.familyName = com.example.ui.theme.TrainPilotPalettes.getById(id).subGroup.name
                                themePanelState.revealId = id
                                onSelectPalette(id)
                            },
                            revealSelectedId = revealReadyId?.takeIf { it == revealThemeId },
                            onSelectionRevealed = { id -> if (themePanelState.revealId == id) themePanelState.revealId = null }
                        )
                        com.example.ui.components.CustomThemeSection(uiState.language)
                    }
                    if (expandedMainThemesSection) {
                        Column(Modifier.padding(TrainPilotInsets.compact).testTag("settings_nav_position"),
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(tr(uiState.language, "Fő navigáció helye", "Main navigation position", "Position der Hauptnavigation", "Poziția navigației principale"),
                                style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                            com.example.ui.components.NavBarPositionSelector(uiState.language, navPosition) { position ->
                                navScope.launch { com.example.ui.components.setNavBarPosition(navContext, position) }
                            }
                            Text(tr(uiState.language,
                                "Oldal elrendezése: koppints a fejléc ✎ gombjára a megnyitott oldalon.",
                                "Page layout: tap the ✎ button in the header on the open page.",
                                "Seitenlayout: tippe auf der geöffneten Seite auf ✎ in der Kopfzeile.",
                                "Aspectul paginii: atinge ✎ din antet pe pagina deschisă."),
                                style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        }
                    }
                }
            }
        }

        if (category == null || category == SettingsCategory.LANGUAGE) item(key = "settings_language", contentType = "section") {
            Surface(
                shape = SoftShape(18.dp),
                color = if (palette.isLiquidGlass) androidx.compose.ui.graphics.Color.Transparent else palette.cardPaint,
                modifier = Modifier
                    .fillMaxWidth().trainPilotGlassMaterial(palette, SoftShape(18.dp))
                    .trainPilotBorder(1.25.dp, palette.sectionBorder, SoftShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(strings.languageTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    com.example.ui.components.StudioLanguageSelector(uiState.language, onSelectLanguage,
                        auto = languageAuto, onSelectAuto = onSelectLanguageAuto, onSelectCode = onSelectLanguageCode)
                }
            }
        }

        if (category == null || category == SettingsCategory.UNITS) item(key = "settings_measurement_units", contentType = "action") {
            com.example.ui.components.MeasurementUnitsRow("settings_measurement_units")
        }

        if (category == null || category == SettingsCategory.WORKOUT) item(key = "settings_workout", contentType = "section") {
            Surface(
                shape = SoftShape(22.dp), color = if (palette.isLiquidGlass) androidx.compose.ui.graphics.Color.Transparent else palette.cardPaint,
                modifier = Modifier.fillMaxWidth().trainPilotGlassMaterial(palette, SoftShape(22.dp)).testTag("settings_workout_group")
                    .trainPilotBorder(1.25.dp, palette.sectionBorder, SoftShape(22.dp))
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        Modifier.fillMaxWidth().trainPilotClickable(SoftShape(12.dp), enabled = !uiState.progressionModeBusy) {
                                onToggleProgressionModal(!uiState.showProgressionModal)
                            }.testTag("settings_workout_toggle").padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(tr(uiState.language, "Edzés beállításai", "Workout settings", "Trainingseinstellungen", "Setări antrenament"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold, color = palette.textPrimary)
                            Text("${localizeTrainingStyle(uiState.trainingStyleHu, uiState.language)} • ${localizeProgressionRule(uiState.progressionRuleHu, uiState.language)} • ${strings.restLabel}: ${uiState.defaultRestSec} $secUnit",
                                style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null, tint = palette.primary)
                    }
                    // Same full-height editor window as Workout tab → Workout settings (global scope here).
                    if (uiState.showProgressionModal) {
                        StudioWorkoutModesDialog(
                            state = uiState, scope = "global", embedded = false,
                            onDismiss = { onToggleProgressionModal(false) },
                            onCycleRest = onCycleRestTimer,
                            onToggleSound = onToggleSoundAlert,
                            onToggleVibration = onToggleVibration,
                            onPreview = onPreviewProgression,
                            onApprove = onApproveProgression,
                            onEditPreview = onEditProgressionPreview,
                            onUndo = onUndoProgression
                        )
                    }
                    HorizontalDivider(color = divider)
                    var showMyEquipment by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
                    Row(
                        Modifier.fillMaxWidth().trainPilotClickable(SoftShape(12.dp)) { showMyEquipment = true }
                            .testTag("settings_my_equipment").padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(tr(uiState.language, "Felszerelésem", "My equipment", "Meine Ausrüstung", "Echipamentul meu"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold, color = palette.textPrimary)
                            Text(com.example.ui.screens.myEquipmentSummary(uiState.language, uiState.userWorkoutLocationHu,
                                uiState.userSelectedEquipmentHu, uiState.userGearConfigured),
                                style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = palette.primary)
                    }
                    if (showMyEquipment) {
                        com.example.ui.screens.MyEquipmentSheet(uiState.language, uiState.userWorkoutLocationHu,
                            uiState.userSelectedEquipmentHu.takeIf { uiState.userGearConfigured }.orEmpty(),
                            uiState.userGearConfigured,
                            onDismiss = { showMyEquipment = false },
                            onSave = { place, items -> onSaveMyEquipment(place, items); showMyEquipment = false })
                    }
                }
            }
        }

        // Eszközök és adatok (Óra, Mentés, Engedélyek, Privát fotók, Adatvédelem)
        if (category == null || category == SettingsCategory.DEVICES) item(key = "settings_devices_heading", contentType = "section") {
            Text(tr(uiState.language, "Eszközök és adatok", "Devices & Data", "Geräte & Daten", "Dispozitive și date"), style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
        }

        if (category == null || category == SettingsCategory.DEVICES) item(key = "settings_devices_actions", contentType = "action_group") {
            val shape = SoftShape(18.dp)
            Surface(
                shape = shape,
                color = palette.glassCardFill(palette.surfaceCard),
                modifier = Modifier.fillMaxWidth().trainPilotGlassMaterial(palette, shape)
                    .trainPilotBorder(1.dp, palette.sectionBorder, shape).testTag("settings_devices_actions")
            ) {
                Column {
                    SettingsActionRowCard(
                        title = strings.watchAndSyncTitle,
                        subtitle = when {
                            !uiState.trainPilotWearEnabled -> "TrainPilot Wear OS"
                            uiState.watchAppAvailable -> "${uiState.watchName} • ${tr(uiState.language, "Wear OS adatkapcsolat", "Wear OS data link", "Wear OS-Datenverbindung", "Conexiune date Wear OS")}"
                            uiState.watchConnected -> tr(uiState.language, "Wear OS rendszerkapcsolat • TrainPilot óraapp nincs telepítve", "Wear OS system connection • TrainPilot watch app not installed", "Wear OS-Systemverbindung • TrainPilot-Uhren-App nicht installiert", "Conexiune sistem Wear OS • Aplicația de ceas TrainPilot nu este instalată")
                            else -> tr(uiState.language, "Nincs csatlakoztatott óra", "No watch connected", "Keine Uhr verbunden", "Niciun ceas conectat")
                        },
                        badgeText = if (!uiState.trainPilotWearEnabled) "" else if (uiState.watchAppAvailable) tr(uiState.language, "Adatkapcsolat", "Data link", "Datenlink", "Conexiune") else tr(uiState.language, "Nincs kapcsolat", "Disconnected", "Getrennt", "Deconectat"),
                        onClick = { onNavigateToSubScreen(SubScreen.WATCH_AND_SYNC) },
                        testTag = "settings_open_watch_row", inGroup = true
                    )
                    HorizontalDivider(color = divider, modifier = Modifier.padding(horizontal = 12.dp))
                    SettingsActionRowCard(
                        title = strings.backupRestoreTitle,
                        subtitle = tr(uiState.language, "Helyi JSON / ZIP és Google Drive biztonsági mentés", "Local JSON / ZIP and Google Drive backup", "Lokales JSON / ZIP und Google Drive-Backup", "Backup local JSON / ZIP și Google Drive"),
                        badgeText = uiState.selectedBackupFormat,
                        onClick = { onNavigateToSubScreen(SubScreen.BACKUP_RESTORE) },
                        testTag = "settings_open_backup_row", inGroup = true
                    )
                    HorizontalDivider(color = divider, modifier = Modifier.padding(horizontal = 12.dp))
                    SettingsActionRowCard(
                        title = strings.permissionsTitle,
                        subtitle = tr(uiState.language, "GPS, Értesítések, Health Connect, Samsung Health", "GPS, Notifications, Health Connect, Samsung Health", "GPS, Benachrichtigungen, Health Connect, Samsung Health", "GPS, Notificări, Health Connect, Samsung Health"),
                        badgeText = tr(uiState.language, "Kezelés", "Manage", "Verwalten", "Gestionează"),
                        onClick = { onNavigateToSubScreen(SubScreen.PERMISSIONS_SCREEN) },
                        testTag = "settings_open_permissions_row", inGroup = true
                    )
                    HorizontalDivider(color = divider, modifier = Modifier.padding(horizontal = 12.dp))
                    SettingsActionRowCard(
                        title = strings.privatePhotosTitle,
                        subtitle = tr(uiState.language, "Privát galéria • Drive-szinkronnal felhőbe kerül", "Private gallery • included in Drive sync", "Private Galerie • wird mit Drive synchronisiert", "Galerie privată • inclusă în sincronizarea Drive"),
                        badgeText = "${uiState.privatePhotoCount} ${tr(uiState.language, "fotó", "photos", "Fotos", "foto")}",
                        onClick = { onNavigateToSubScreen(SubScreen.PRIVATE_PHOTOS) },
                        testTag = "settings_open_photos_row", inGroup = true
                    )
                    HorizontalDivider(color = divider, modifier = Modifier.padding(horizontal = 12.dp))
                    SettingsActionRowCard(
                        title = tr(uiState.language, "Adatvédelmi tájékoztató", "Privacy Policy", "Datenschutzhinweise", "Informare privind confidențialitatea"),
                        subtitle = tr(
                            uiState.language,
                            "Helyi adattárolás, Health Connect, Samsung Health, Wear OS és felhőmentés",
                            "Local storage, Health Connect, Samsung Health, Wear OS & cloud backup",
                            "Lokale Speicherung, Health Connect, Samsung Health, Wear OS & Cloud-Backup",
                            "Stocare locală, Health Connect, Samsung Health, Wear OS și backup în cloud"
                        ),
                        badgeText = tr(uiState.language, "Megnyitás", "View", "Ansehen", "Vezi"),
                        onClick = { showPrivacyPolicyDialog = true },
                        testTag = "settings_open_privacy_row", inGroup = true
                    )
                }
            }
        }

        // 2781: About / version – the installed build, developer and contact; opens the website.
        if (category == null || category == SettingsCategory.ABOUT) item(key = "settings_about", contentType = "action") {
            val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
            SettingsActionRowCard(
                title = tr(uiState.language, "Névjegy", "About", "Über", "Despre"),
                subtitle = settingsAboutLine(uiState.language),
                badgeText = tr(uiState.language, "Weboldal", "Website", "Webseite", "Site"),
                onClick = { runCatching { uriHandler.openUri(settingsWebsiteUrl()) } },
                testTag = "settings_about_row"
            )
        }
                }
            }
        }
        }
    }
}

@Composable
private fun SettingsCategories(
    language: AppLanguage,
    strings: LocalizedStrings,
    panel: SettingsThemePanelState,
    bottomInset: androidx.compose.ui.unit.Dp
) {
    val palette = LocalTrainPilotPalette.current
    val paint = androidx.compose.runtime.remember(palette) { palette.markedSelectionPaint() }
    val satin = GlassScene.satin(palette)
    val peach = androidx.compose.runtime.remember {
        Brush.verticalGradient(0f to Color(0xFFFFAB91), .22f to Color(0xFFFFD1AF),
            .62f to Color(0xFFFFE3C9), 1f to Color(0xFFFFB990))
    }
    LazyColumn(
        state = panel.categoryList,
        modifier = Modifier.fillMaxSize().testTag("settings_categories"),
        contentPadding = PaddingValues(top = 6.dp, bottom = 6.dp + bottomInset),
        verticalArrangement = Arrangement.spacedBy(if (satin) 0.dp else 6.dp)
    ) {
        SettingsCategory.entries.forEach { category ->
            item(key = category.name) {
                if (palette.isLiquidGlass && category != SettingsCategory.entries.first()) {
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                        color = palette.textPrimary.copy(alpha = 0.26f))
                }
                val active = category == panel.category
                val shape = SoftShape(if (satin) 26.dp else 16.dp)
                val label = when (category) {
                    SettingsCategory.CLOUD -> tr(language, "Google Cloud szinkron", "Google Cloud Sync", "Google Cloud-Sync", "Sincronizare Google Cloud")
                    SettingsCategory.THEMES -> customThemeText(language, "Téma és testreszabás", "Theme and layout", "Design und Anpassung", "Temă și personalizare")
                    SettingsCategory.LANGUAGE -> strings.languageTitle
                    SettingsCategory.UNITS -> tr(language, "Mértékegységek", "Measurement units", "Maßeinheiten", "Unități de măsură")
                    SettingsCategory.WORKOUT -> tr(language, "Edzés beállításai", "Workout settings", "Trainingseinstellungen", "Setări antrenament")
                    SettingsCategory.DEVICES -> tr(language, "Eszközök és adatok", "Devices & Data", "Geräte & Daten", "Dispozitive și date")
                    SettingsCategory.ABOUT -> tr(language, "Névjegy", "About", "Über", "Despre")
                }
                val icon = when (category) {
                    SettingsCategory.CLOUD -> Icons.Default.CloudSync
                    SettingsCategory.THEMES -> Icons.Default.Palette
                    SettingsCategory.LANGUAGE -> Icons.Default.Language
                    SettingsCategory.UNITS -> Icons.Default.Straighten
                    SettingsCategory.WORKOUT -> Icons.Default.FitnessCenter
                    SettingsCategory.DEVICES -> Icons.Default.Devices
                    SettingsCategory.ABOUT -> Icons.Default.Info
                }
                val marked = active && palette.isLiquidGlass
                val frame = when {
                    satin && active -> Modifier.goldGlassEdge(palette, shape, shadow = true).background(peach, shape).border(1.dp, Color(0xFFFFF1D9), shape)
                    satin -> Modifier
                    marked -> Modifier.markedSelectionSurface(paint, shape)
                    active -> Modifier
                    palette.isLiquidGlass -> Modifier.trainPilotGlassRim(palette, shape, GlassMaterialRole.Button)
                    else -> Modifier.trainPilotBorder(1.dp, palette.sectionBorder, shape)
                }
                Surface(
                    shape = shape,
                    color = when {
                        satin || marked -> Color.Transparent
                        active -> palette.primary
                        else -> palette.glassTile(palette.surfaceCard, elevated = true)
                    },
                    modifier = Modifier.fillMaxWidth().then(frame).semantics { selected = active }
                        .testTag("settings_category_${category.name}")
                        .trainPilotClickable(shape) {
                            if (panel.category != category) {
                                panel.detailList.requestScrollToItem(0)
                                panel.category = category
                            }
                            if (category == SettingsCategory.THEMES) panel.expanded = true
                        }
                ) {
                    Row(Modifier.heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        val tint = when {
                            satin && active -> Color(0xFF36101D)
                            marked -> paint.onFill
                            active -> palette.onPrimary
                            else -> palette.textPrimary
                        }
                        Icon(icon, contentDescription = null, tint = if (active) tint else palette.primary,
                            modifier = Modifier.size(22.dp).testTag("settings_category_icon_${category.name}"))
                        Spacer(Modifier.width(10.dp))
                        Text(label, Modifier.weight(1f), color = tint, style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
                        if (active || satin) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = tint)
                    }
                }
            }
        }
    }
}

/** 2781: "TrainPilot 1.4.0 (278000) · FulTechStudios · e-mail" from the build itself, never typed by hand. */
internal fun settingsAboutLine(language: com.example.model.AppLanguage): String {
    val version = when (language) {
        com.example.model.AppLanguage.HU -> "Verzió"
        com.example.model.AppLanguage.EN -> I18nOverlay.en("Version")
        com.example.model.AppLanguage.DE -> "Version"
        com.example.model.AppLanguage.RO -> "Versiune"
    }
    return "$version: TrainPilot ${com.repforge.app.BuildConfig.VERSION_NAME} (${com.repforge.app.BuildConfig.VERSION_CODE})" +
        " · ${com.repforge.app.BuildConfig.DEVELOPER_NAME} · ${com.repforge.app.BuildConfig.SUPPORT_EMAIL}"
}

internal fun settingsWebsiteUrl(): String =
    com.repforge.app.BuildConfig.PRIVACY_POLICY_URL.substringBeforeLast('/') + "/"

@Composable
internal fun SettingsActionRowCard(
    title: String,
    subtitle: String,
    badgeText: String,
    onClick: () -> Unit,
    testTag: String = "",
    isExpanded: Boolean? = null,
    subtleBorder: Boolean = false,
    inGroup: Boolean = false
) {
    val palette = LocalTrainPilotPalette.current
    val shape = SoftShape(if (inGroup) 8.dp else 18.dp)
    val panel = if (inGroup) Modifier else Modifier
        .trainPilotGlassMaterial(palette, shape)
        .trainPilotBorder(if (subtleBorder) 0.75.dp else 1.25.dp,
            if (subtleBorder) palette.cardBorder.copy(alpha = 0.45f) else palette.sectionBorder, shape)
        .clip(shape.contentSafeShape())
    Surface(
        shape = shape,
        color = if (inGroup) Color.Transparent else palette.glassCardFill(palette.surfaceCard),
        modifier = Modifier.fillMaxWidth().then(panel)
            .trainPilotClickable(shape, onClick = onClick)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (badgeText.isNotEmpty()) {
                Surface(
                    shape = SoftShape(12.dp),
                    color = palette.glassStateTile(palette.primary, palette.primary.copy(alpha = 0.18f))
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
            }
            val trailingVector = when (isExpanded) {
                true -> Icons.Default.ExpandLess
                false -> Icons.Default.ExpandMore
                null -> Icons.AutoMirrored.Filled.KeyboardArrowRight
            }
            Icon(imageVector = trailingVector, contentDescription = null, tint = palette.textSecondary)
        }
    }
}
