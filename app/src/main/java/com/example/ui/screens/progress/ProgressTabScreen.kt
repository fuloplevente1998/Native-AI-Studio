package com.example.ui.screens


import com.example.ui.theme.trainPilotGlassMaterial
import com.example.ui.theme.glassTile
import com.example.ui.theme.glassControlFill
import com.example.ui.theme.GlassMaterialRole
import com.example.ui.theme.trainPilotGlassRim
import com.example.ui.theme.trainPilotPageBackdrop
import com.example.ui.theme.LocalGlassTopInset
import com.example.ui.theme.GlassScrollChrome
import com.example.ui.theme.glassHeaderMaterial
import com.example.ui.components.PageLayoutBlock
import com.example.ui.components.PageLayoutFrame
import com.example.ui.components.PageLayoutFooter
import com.example.ui.components.footerShown
import com.example.ui.components.pageFooterArrangement
import com.example.ui.components.rememberPageLayout
import androidx.compose.runtime.key
import androidx.compose.foundation.lazy.rememberLazyListState
import com.example.ui.components.trainPilotChartSelection
import com.example.ui.components.GlassPillTrack
import com.example.ui.components.GlassPillTrackMotion

import com.repforge.app.ui.theme.TrainPilotCardSpacing

import com.repforge.app.ui.theme.trainPilotClickable
import com.repforge.app.ui.theme.trainPilotBorder

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.BarChart
import com.example.localization.LocalizedStrings
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.selectionColors
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import com.example.ui.viewmodel.TrainPilotUiState

/** A Fotók press that does not open the gallery within this time releases the drop back to the active tab. */
private const val PHOTOS_DROP_GRACE_MS = 1000L

/**
 * 4. FEJLŐDÉS – natív fejlődés, napló és statisztikák
 * Minden fő kártya ráfér a képernyőre, és koppintásra lenyílik / becsukódik!
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgressTabScreen(
    uiState: TrainPilotUiState,
    strings: LocalizedStrings,
    onSelectMainSection: (Int) -> Unit,
    onSelectExercise: (String) -> Unit,
    onSelectRange: (Int) -> Unit,
    onSelectVolumeBar: (Int) -> Unit,
    onSelectExpandedStatsCard: (Int) -> Unit,
    onSelectStatsSubTab: (Int) -> Unit,
    onToggleCardioFilterStepsMode: (Boolean) -> Unit,
    onOpenWorkoutDetail: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPalettePicker: () -> Unit,
    onRefreshRecords: () -> Unit = {},
    onOpenPhotos: () -> Unit = {}
) {
    val palette = LocalTrainPilotPalette.current
    val statisticsLabel = com.repforge.app.ui.text.nativeResources(androidx.compose.ui.platform.LocalContext.current,
        uiState.language.name.lowercase()).getString(com.repforge.app.R.string.journal_statistics)
    // Short tab titles fit every language; Fotók (id 1) opens the gallery instead of switching the page.
    val sections = remember(strings.navProgress, uiState.language) { listOf(
        0 to strings.navProgress,
        1 to trL(uiState.language, "Fotók", "Photos", "Fotos", "Foto"),
        2 to trL(uiState.language, "Statisztika", "Stats", "Statistik", "Statistici")) }
    val activeSection = if (uiState.progressMainSection == 2) 2 else 0
    // FIXES 187: in Liquid, Fotók (opens the gallery sheet, no page switch) gets the same liquid drop as the real tabs:
    // the drop stretches over to it on the press, rests there while the gallery is open and travels back when it closes.
    var photosPressed by remember { mutableStateOf(false) }
    // The host screen under a sheet route keeps its own route; the open sheet is reported in openSheetRoute.
    val photosOpen = uiState.openSheetRoute == com.example.model.SubScreen.PRIVATE_PHOTOS
    val photosOpenNow by rememberUpdatedState(photosOpen)
    LaunchedEffect(photosOpen) { if (!photosOpen) photosPressed = false }
    // A press that never opens the gallery must not leave the drop parked on Fotók.
    LaunchedEffect(photosPressed) { if (photosPressed) { delay(PHOTOS_DROP_GRACE_MS); if (!photosOpenNow) photosPressed = false } }
    val shownIndex = if (palette.isLiquidGlass && (photosPressed || photosOpen)) 1
        else sections.indexOfFirst { it.first == activeSection }
    val selectSection: (Int) -> Unit = { id -> if (id == 1) { photosPressed = true; onOpenPhotos() } else onSelectMainSection(id) }
    val selection = remember(palette) { palette.selectionColors() }
    val exerciseStatistics = activeSection == 2 && uiState.statsSubTab == 0
    val selectorShape = SoftShape(if (palette.isLiquidGlass) 24.dp else 14.dp)
    val tabShape = SoftShape(if (palette.isLiquidGlass) 20.dp else 10.dp)

    val layoutBlocks = remember(uiState.language, strings, statisticsLabel) { listOf(
        PageLayoutBlock("volume", strings.totalVolumeTitle),
        PageLayoutBlock("metrics", statisticsLabel),
        PageLayoutBlock("muscles", strings.muscleLoadTitle),
        PageLayoutBlock("advice", strings.progressAdviceTitle)
    ) }
    val blockIds = remember(layoutBlocks) { layoutBlocks.map { it.id } }
    val layout = rememberPageLayout("progress", blockIds)
    val overviewListState = rememberLazyListState()
    // Keep the outer selector's spring above the disposable page/header content.
    val sectionTrack = if (palette.isLiquidGlass) remember { GlassPillTrack() } else null
    if (sectionTrack != null && layout.draft == null) {
        GlassPillTrackMotion(sectionTrack, shownIndex)
    }
    PageLayoutFrame(layout, uiState.language, layoutBlocks, overviewListState, 3.dp) {
    GlassScrollChrome(
        modifier = Modifier.fillMaxSize().trainPilotPageBackdrop(palette).testTag("progress_tab_screen"),
        // Keep the outer selector on the same padded track in every Liquid section.
        // Statistics owns its own local scrolling chrome below this track.
        enabled = layout.draft == null && !exerciseStatistics && !palette.isLiquidGlass,
        rootInset = LocalGlassTopInset.current,
        top = {
        if (layout.draft == null && palette.isLiquidGlass) {
            com.example.ui.components.LiquidSegmentedTabs(
                labels = sections.map { it.second },
                selectedIndex = shownIndex,
                onSelect = { selectSection(sections[it].first) },
                tag = "progress_section_track",
                sharedTrack = sectionTrack,
                domeLens = true,
                itemTag = { "progress_section_tab_${sections[it].first}" },
                modifier = Modifier.padding(start = TrainPilotCardSpacing.ScreenGutter, end = TrainPilotCardSpacing.ScreenGutter, top = com.example.ui.theme.MainTabContentGap, bottom = com.example.ui.theme.MainTabContentGap)
            ) { index, label, selected ->
                val idx = sections[index].first
                val tint = if (selected) selection.foreground else palette.textSecondary
                Icon(when (idx) { 0 -> Icons.AutoMirrored.Filled.TrendingUp; 1 -> Icons.Default.PhotoLibrary; else -> Icons.Default.BarChart },
                    contentDescription = null, tint = tint,
                    modifier = Modifier.size(18.dp).testTag("progress_section_icon_$idx"))
                com.example.ui.components.TrainPilotFitText(label, color = tint,
                    modifier = Modifier.weight(1f).testTag("progress_section_label_$idx"))
            }
        } else if (layout.draft == null) Surface(
            shape = selectorShape,
            color = if (palette.isLiquidGlass) {
                if (exerciseStatistics) palette.glassTile(palette.surface) else Color.Transparent
            } else palette.cardPaint,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = TrainPilotCardSpacing.ScreenGutter, end = TrainPilotCardSpacing.ScreenGutter, top = com.example.ui.theme.MainTabContentGap, bottom = com.example.ui.theme.MainTabContentGap)
                .then(if (exerciseStatistics && palette.isLiquidGlass)
                    Modifier.trainPilotGlassRim(palette, selectorShape, GlassMaterialRole.Panel)
                    else if (exerciseStatistics) Modifier.trainPilotGlassMaterial(palette, selectorShape)
                    else Modifier.glassHeaderMaterial(palette, selectorShape))
                .trainPilotBorder(1.dp, palette.cardBorder, selectorShape)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                sections.forEach { (idx, label) ->
                    val selected = activeSection == idx
                    // Shorter painted tab (42 dp), without making the tap target shorter than 48 dp.
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .trainPilotClickable(tabShape) { selectSection(idx) }
                            .then(Modifier.trainPilotChartSelection(selected, label))
                            .testTag("progress_section_tab_$idx"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = tabShape,
                            color = if (selected) {
                                if (palette.isLiquidGlass) palette.glassControlFill(palette.primary, GlassMaterialRole.Selection)
                                else selection.surface
                            } else Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .then(if (selected && palette.isLiquidGlass)
                                    Modifier.trainPilotGlassRim(palette, tabShape, GlassMaterialRole.Selection) else Modifier)
                                .trainPilotBorder(
                                    width = if (selected) 1.dp else 0.dp,
                                    color = if (selected) selection.border else Color.Transparent,
                                    shape = tabShape
                                )
                                .testTag("progress_section_visual_$idx")
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    imageVector = when (idx) { 0 -> Icons.AutoMirrored.Filled.TrendingUp; 1 -> Icons.Default.PhotoLibrary; else -> Icons.Default.BarChart },
                                    contentDescription = null,
                                    tint = if (selected) selection.foreground else palette.textSecondary,
                                    modifier = Modifier.size(18.dp).testTag("progress_section_icon_$idx")
                                )
                                com.example.ui.components.TrainPilotFitText(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) selection.foreground else palette.textSecondary,
                                    modifier = Modifier.weight(1f).testTag("progress_section_label_$idx")
                                )
                            }
                        }
                    }
                }
            }
        }

        }
    ) { scrollModifier, topInset, bottomInset ->
        when (activeSection) {
            // 1. AL-OLDAL (0): 📈 FEJLŐDÉS (Összes volumen, 4 lenyíló statisztika ablak, Izomcsoport-terhelés, Rekordok & Kardió)
            0 -> {
                LazyColumn(
                    state = overviewListState,
                    modifier = scrollModifier.testTag("progress_overview_list"),
                    contentPadding = PaddingValues(start = TrainPilotCardSpacing.ScreenGutter, end = TrainPilotCardSpacing.ScreenGutter, top = topInset, bottom = 10.dp + bottomInset),
                    verticalArrangement = layout.footerShown().let { shown -> remember(shown) { pageFooterArrangement(2.dp, shown) } }
                ) {
                    item(key = "progress_overview", contentType = "overview") {
                        MainProgressVolumeAndMuscleSection(
                            uiState = uiState,
                            onSelectRange = onSelectRange,
                            onSelectVolumeBar = onSelectVolumeBar,
                            onSelectExpandedStatsCard = onSelectExpandedStatsCard,
                            onOpenWorkoutDetail = onOpenWorkoutDetail,
                            layout = layout
                        )
                    }
                    if (layout.draft == null) item(key = "customize", contentType = "footer") {
                        PageLayoutFooter(layout, uiState.language)
                    }
                }
            }

            // Statistics replaces the old standalone Strength/1RM tab; estimates remain in record details.
            else -> if (layout.draft == null) StudioStatisticsScreen(uiState, onSelectStatsSubTab,
                onToggleCardioFilterStepsMode, onRefreshRecords, scrollModifier = scrollModifier, topInset = topInset)
        }
    }
    }
}
