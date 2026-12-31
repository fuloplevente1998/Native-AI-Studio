package com.example.ui.screens

import com.example.ui.components.LocalMeasurementUnits
import com.repforge.app.ui.theme.TrainPilotInsets
import com.repforge.app.localization.I18nOverlay
import com.example.ui.components.TrainPilotMenuItem

import com.example.ui.theme.liquidDropMaterial
import com.example.ui.theme.glassCardFill
import com.example.ui.theme.liquidWindowMaterial
import androidx.compose.ui.graphics.Shape

import com.example.ui.components.TrainPilotDropdownMenu as DropdownMenu

import com.example.ui.components.TrainPilotSwitch as Switch

import com.example.ui.theme.trainPilotGlassRim
import com.example.ui.theme.GlassMaterialRole
import com.example.ui.theme.glassOverlayFill
import com.example.ui.theme.trainPilotScreenBackdrop
import com.repforge.app.ui.theme.trainPilotFrame

import com.example.ui.components.WorkoutControlAppearance

import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

import com.repforge.app.ui.theme.TrainPilotOutlinedButton

import com.repforge.app.ui.theme.trainPilotBorder

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.*
import com.repforge.app.ui.theme.TrainPilotTextButton as TextButton
import com.repforge.app.ui.theme.TrainPilotButton as Button
import androidx.compose.runtime.*
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import android.graphics.Rect
import android.os.Build
import android.view.WindowInsets
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppLanguage
import com.example.localization.LocalizedStrings
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.TrainPilotPalette
import androidx.compose.ui.graphics.Color

// Native map surfaces cannot be sampled by the glass renderer. Keep its labels
// behind an opaque, palette-derived base before adding the usual glass coat.
internal fun outdoorMapOverlayBacking(palette: TrainPilotPalette): Color =
    palette.glassOverlayFill(Color.Transparent)

/** One graded surface under a group of live readings. Map overlays need an opaque,
 * bounded surface so that changing map labels cannot obscure the workout controls. */
@Composable
private fun Modifier.outdoorPanelMaterial(
    palette: TrainPilotPalette, shape: Shape, overMap: Boolean = false
): Modifier {
    if (!palette.isLiquidGlass) return this
    if (overMap) return liquidWindowMaterial(palette, shape)
    return background(palette.background.copy(alpha = .48f), shape)
        .liquidDropMaterial(palette, shape, GlassMaterialRole.Panel, live = false)
}

internal val LocalOutdoorMapContentPadding = staticCompositionLocalOf { PaddingValues(0.dp) }

/**
 * The Android 16 device can report a fullscreen Dialog Compose root taller than the
 * physically visible display. Constrain the *content*, rather than assuming that
 * decorFitsSystemWindows protects the bottom action buttons.
 */
internal data class OutdoorVisibleViewportPx(val topInset: Int, val height: Int)

internal fun outdoorVisibleViewportPx(
    hostHeight: Int,
    viewTopOnScreen: Int,
    visibleTopOnScreen: Int,
    visibleBottomOnScreen: Int,
    navigationBarBottom: Int,
    bottomReserve: Int
): OutdoorVisibleViewportPx {
    if (hostHeight <= 0) return OutdoorVisibleViewportPx(0, 0)
    val topInset = (visibleTopOnScreen - viewTopOnScreen).coerceIn(0, hostHeight - 1)
    val displayBottom = if (visibleBottomOnScreen > visibleTopOnScreen)
        visibleBottomOnScreen else viewTopOnScreen + hostHeight
    // On edge-to-edge devices getWindowVisibleDisplayFrame can include the gesture bar.
    // Cap by the actual root-window inset as a second independent safety boundary.
    val safeBottom = minOf(displayBottom,
        viewTopOnScreen + hostHeight - navigationBarBottom.coerceAtLeast(0))
    val remaining = (safeBottom - viewTopOnScreen - topInset - bottomReserve.coerceAtLeast(0))
        .coerceIn(1, hostHeight - topInset)
    return OutdoorVisibleViewportPx(topInset, remaining)
}

/** Closing the map never changes the native workout. */
@Composable
internal fun OutdoorGpsFullscreenDialog(
    state: OutdoorGpsDisplay,
    strings: LocalizedStrings,
    actions: OutdoorGpsActions,
    onDismissRequest: () -> Unit,
    mapContent: @Composable (Modifier) -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = true)
    ) {
        val palette = LocalTrainPilotPalette.current
        val view = LocalView.current
        val density = LocalDensity.current
        var visibleViewport by remember(view) { mutableStateOf<OutdoorVisibleViewportPx?>(null) }
        BoxWithConstraints(
            Modifier.fillMaxSize()
                .background(palette.background)
                .onGloballyPositioned { coordinates ->
                    val visible = Rect()
                    val viewLocation = IntArray(2)
                    view.getWindowVisibleDisplayFrame(visible)
                    view.getLocationOnScreen(viewLocation)
                    val bottomInset = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        view.rootWindowInsets?.getInsets(WindowInsets.Type.navigationBars())?.bottom ?: 0
                    } else 0
                    val reserve = with(density) { 12.dp.roundToPx() }
                    val next = outdoorVisibleViewportPx(
                        coordinates.size.height, viewLocation[1], visible.top, visible.bottom,
                        bottomInset, reserve
                    )
                    if (visibleViewport != next) visibleViewport = next
                }
                .testTag("outdoor_dialog_safe_host")
        ) {
            val top = visibleViewport?.let { with(density) { it.topInset.toDp() } } ?: 0.dp
            val safeHeight = visibleViewport?.let { with(density) { it.height.toDp() } }
                ?.coerceAtMost(maxHeight) ?: maxHeight
            Box(
                Modifier.fillMaxWidth().offset(y = top).height(safeHeight)
                    .testTag("outdoor_dialog_visible_viewport")
            ) {
                OutdoorGpsDashboard(
                    state = state,
                    strings = strings,
                    actions = actions.copy(back = onDismissRequest),
                    modifier = Modifier.fillMaxSize(),
                    fullscreen = true,
                    mapContent = mapContent
                )
            }
        }
    }
}

/** Display projection only; timing, GPS, ownership and finalization stay in the native engine. */
internal data class OutdoorGpsDisplay(
    val title: String,
    val status: String,
    val gpsEnabled: Boolean,
    val started: Boolean,
    val paused: Boolean,
    val elapsed: String,
    val distance: String,
    val pace: String,
    val calories: String,
    val heartRate: String,
    val pointCount: Int,
    val lapCount: Int,
    val latestLap: String,
    val error: String,
    val language: AppLanguage = AppLanguage.HU,
    val manualDistanceInput: String = "",
    val manualDistanceError: String = "",
    val hasManualDistance: Boolean = false,
    val watchRoute: Boolean = false,
    val controlsReady: Boolean = true,
    val canContinue: Boolean = false,
    val motionId: String = "",
    val motionEnabled: Boolean = false,
    val motionStopped: Boolean = false,
    val kmLap: String = "",
    val speed: OutdoorSpeed? = null
)

internal data class OutdoorGpsActions(
    val back: () -> Unit,
    val settings: () -> Unit,
    val selectActivity: (String) -> Unit,
    val setGpsEnabled: (Boolean) -> Unit,
    val start: () -> Unit,
    val pause: () -> Unit,
    val lap: () -> Unit,
    val finish: () -> Unit,
    val expandMap: () -> Unit,
    val onManualDistanceInputChange: (String) -> Unit = {},
    val onSaveManualDistance: () -> Unit = {},
    val onClearManualDistance: () -> Unit = {}
)

/** The map yields height first; primary controls never belong to a scrolling list. */
@Composable
internal fun OutdoorGpsDashboard(
    state: OutdoorGpsDisplay,
    strings: LocalizedStrings,
    actions: OutdoorGpsActions,
    modifier: Modifier = Modifier,
    fullscreen: Boolean = false,
    /** 2778: optional rest timer (off by default for continuous distance workouts). */
    restSlot: @Composable () -> Unit = {},
    mapContent: @Composable (Modifier) -> Unit
) {
    val palette = LocalTrainPilotPalette.current
    BoxWithConstraints(modifier.fillMaxSize().trainPilotScreenBackdrop(palette)
        .testTag(if (fullscreen) "fullscreen_map_overlay" else "active_outdoor_gps_screen")) {
        val viewportHeight = maxHeight
        if (fullscreen) {
            val density = LocalDensity.current
            var headerHeight by remember { mutableIntStateOf(0) }
            var footerHeight by remember { mutableIntStateOf(0) }
            // Reserve the *measured* overlay space for Google Maps controls/logo.
            // Never guess a tall fixed footer in pixels; first layout has zero insets.
            val mapPadding = with(density) { PaddingValues(top = headerHeight.toDp() + 20.dp,
                bottom = footerHeight.toDp() + 20.dp) }
            Box(Modifier.fillMaxSize().clipToBounds().testTag("outdoor_fullscreen_map_bounds")) {
                CompositionLocalProvider(LocalOutdoorMapContentPadding provides mapPadding) {
                    mapContent(Modifier.fillMaxSize())
                }
                Column(Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.onSizeChanged { headerHeight = it.height }) { DashboardHeader(state, actions, true) }
                    Spacer(Modifier.weight(1f))
                    Column(Modifier.onSizeChanged { footerHeight = it.height }, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Column(Modifier.heightIn(max = (viewportHeight * 0.24f).coerceIn(52.dp, 180.dp))
                            .verticalScroll(rememberScrollState()).testTag("outdoor_fullscreen_metrics_scroll")) {
                            MetricsPanel(state, strings, showTimer = false, overMap = true)
                            if (state.error.isNotBlank()) {
                                val backing = if (palette.isLiquidGlass) {
                                    Modifier.background(outdoorMapOverlayBacking(palette), SoftShape(12.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                } else Modifier
                                Text(state.error, color = palette.danger,
                                    modifier = Modifier.testTag("outdoor_finish_error").then(backing))
                            }
                        }
                        DashboardControls(state, strings, actions, overMap = true)
                    }
                }
            }
            return@BoxWithConstraints
        }
        // The compact map has a bounded height; metrics and pinned actions get the remaining space.
        val scrollSecondary = state.motionId.isNotBlank() || state.canContinue || maxHeight < 700.dp || LocalDensity.current.fontScale > 1.35f ||
            state.error.isNotBlank() || state.manualDistanceError.isNotBlank()
        // This card also contains the activity/GPS row (~56 dp). Reserve enough
        // height for the *map itself*, instead of counting that row as map area.
        val compactMapHeight = (maxHeight * 0.36f).coerceIn(245.dp, 290.dp)
        val mapCard: @Composable (Modifier) -> Unit = { mapModifier ->
                    val mapShape = SoftShape(20.dp)
                    Surface(shape = mapShape, color = palette.glassCardFill(palette.surfaceCard),
                        modifier = mapModifier.testTag("outdoor_compact_map_card")
                            .outdoorPanelMaterial(palette, mapShape)
                            .trainPilotBorder(1.dp, palette.primary.copy(alpha = 0.45f), mapShape)) {
                        Column(Modifier.padding(6.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                ActivityPicker(state, actions, Modifier.weight(1f))
                                Text("GPS", modifier = Modifier.padding(end = 8.dp),
                                    style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                                if (!state.watchRoute) Switch(state.gpsEnabled, actions.setGpsEnabled, modifier = Modifier.testTag("outdoor_gps_toggle"))
                            }
                            Box(Modifier.fillMaxWidth().weight(1f).testTag("outdoor_compact_map_viewport")) {
                                mapContent(Modifier.fillMaxSize())
                                val expandModifier = Modifier.align(Alignment.TopStart).padding(4.dp)
                                    .size(48.dp).testTag("expand_map_fullscreen_btn")
                                val expandLabel = outdoorCopy(state.language).fullscreen
                                if (palette.isLiquidGlass) {
                                    IconButton(onClick = actions.expandMap,
                                        modifier = expandModifier.liquidWindowMaterial(palette, RoundedCornerShape(50), GlassMaterialRole.Button)) {
                                        Icon(Icons.Default.Fullscreen, contentDescription = expandLabel, tint = palette.textPrimary)
                                    }
                                } else FilledTonalIconButton(onClick = actions.expandMap, modifier = expandModifier) {
                                    Icon(Icons.Default.Fullscreen, contentDescription = expandLabel)
                                }
                            }
                        }
                    }
        }
        val readings: @Composable () -> Unit = {
                    MetricsPanel(state, strings, showTimer = !fullscreen)
                    if (state.motionId.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text(if (state.motionStopped) tr(state.language, "GPS-idő szünetel", "GPS timer paused", "GPS-Zeit pausiert", "Cronometru GPS în pauză")
                                else tr(state.language, "GPS automatikus szünete", "GPS auto-pause", "GPS-Autopause", "Pauză GPS automată"),
                                modifier = Modifier.weight(1f), color = palette.textPrimary)
                            Switch(state.motionEnabled, { enabled ->
                                com.repforge.app.DistanceTrackingService.setMotionPause(state.motionId, enabled)
                            }, modifier = Modifier.testTag("outdoor_motion_pause"))
                        }
                        if (state.kmLap.isNotBlank()) Text(state.kmLap, color = palette.primary)
                    }
                    if (state.canContinue) TextButton(onClick = actions.start, modifier = Modifier.testTag("continue_phone_gps")) {
                        Text(tr(state.language, "GPS folytatása telefonon", "Continue GPS on phone", "GPS am Telefon fortsetzen", "Continuă GPS pe telefon"))
                    }
                    if (!state.watchRoute) OutdoorManualDistanceCard(state, actions)
                    if (state.error.isNotBlank()) Text(state.error, color = palette.danger,
                        style = MaterialTheme.typography.bodySmall, modifier = Modifier.testTag("outdoor_finish_error"))
        }
        // Keep a single map and recorder. In short windows only the readings scroll;
        // the map and the finish action remain reachable without scrolling over the map.
        if (com.example.ui.components.useLandscapePanes(maxWidth, maxHeight, LocalDensity.current.fontScale)
            && maxHeight >= 140.dp) {
            Row(Modifier.fillMaxSize().padding(6.dp).testTag("outdoor_landscape"),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                mapCard(Modifier.weight(1f).fillMaxHeight())
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).testTag("outdoor_dashboard_body"),
                        verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        DashboardHeader(state, actions, fullscreen)
                        readings()
                        restSlot()
                    }
                    DashboardControls(state, strings, actions)
                }
            }
            return@BoxWithConstraints
        }
        Column(Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DashboardHeader(state, actions, fullscreen)
            Column(
                    Modifier.weight(1f).then(if (scrollSecondary) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                        .testTag("outdoor_dashboard_body"),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    mapCard(Modifier.fillMaxWidth().height(compactMapHeight))
                    readings()
            }
            restSlot()
            DashboardControls(state, strings, actions)
        }
    }
}

@Composable
private fun OutdoorManualDistanceCard(state: OutdoorGpsDisplay, actions: OutdoorGpsActions) {
    val palette = LocalTrainPilotPalette.current
    val titleText = when (state.language) {
        AppLanguage.EN -> I18nOverlay.en("Enter distance manually")
        AppLanguage.DE -> "Distanz manuell eingeben"
        AppLanguage.RO -> "Introdu distanța manual"
        AppLanguage.HU -> "Távolság manuális megadása"
    }
    val placeholderText = when (state.language) {
        AppLanguage.EN -> I18nOverlay.en("e.g. 5.2")
        AppLanguage.DE -> "z.B. 5,2"
        AppLanguage.RO -> "ex. 5,2"
        AppLanguage.HU -> "pl. 5,2"
    }
    val saveLabel = when (state.language) {
        AppLanguage.EN -> I18nOverlay.en("Apply")
        AppLanguage.DE -> "Speichern"
        AppLanguage.RO -> "Aplică"
        AppLanguage.HU -> "Rögzítés"
    }
    val clearLabel = when (state.language) {
        AppLanguage.EN -> I18nOverlay.en("Clear")
        AppLanguage.DE -> "Löschen"
        AppLanguage.RO -> "Șterge"
        AppLanguage.HU -> "Törlés"
    }
    Surface(
        shape = SoftShape(16.dp),
        color = if (palette.isLiquidGlass) androidx.compose.ui.graphics.Color.Transparent else palette.surfaceCard,
        modifier = Modifier
            .fillMaxWidth()
            .outdoorPanelMaterial(palette, SoftShape(16.dp))
            .trainPilotBorder(
                1.dp,
                if (state.hasManualDistance) palette.primary.copy(alpha = 0.55f) else palette.cardBorder,
                SoftShape(16.dp)
            )
            .testTag("outdoor_manual_distance_card")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(TrainPilotInsets.panel),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (state.hasManualDistance) palette.primary else palette.textPrimary
                )
                Text(
                    text = LocalMeasurementUnits.current.distance.symbol,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // 2772: app-style compact field (48 dp, rounded, palette colours) instead of the square Material box.
                val fieldShape = SoftShape(12.dp)
                androidx.compose.foundation.text.BasicTextField(
                    value = state.manualDistanceInput,
                    onValueChange = actions.onManualDistanceInputChange,
                    singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(palette.primary),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.textPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(fieldShape)
                        .background(if (palette.isLiquidGlass) palette.background.copy(alpha = .50f) else palette.background, fieldShape)
                        .trainPilotGlassRim(palette, fieldShape, GlassMaterialRole.Input)
                        .trainPilotFrame(1.dp, palette.cardBorder, fieldShape)
                        .testTag("outdoor_manual_distance_input"),
                    decorationBox = { inner ->
                        Box(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) {
                            if (state.manualDistanceInput.isEmpty()) Text(placeholderText,
                                style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                            inner()
                        }
                    }
                )
                TrainPilotOutlinedButton(
                    onClick = actions.onSaveManualDistance,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("outdoor_manual_distance_save"),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(saveLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
                if (state.hasManualDistance || state.manualDistanceInput.isNotBlank()) {
                    TrainPilotOutlinedButton(
                        onClick = actions.onClearManualDistance,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("outdoor_manual_distance_clear"),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(clearLabel, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            if (state.manualDistanceError.isNotBlank()) {
                Text(
                    text = state.manualDistanceError,
                    color = palette.danger,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.testTag("outdoor_manual_distance_error")
                )
            }
        }
    }
}

@Composable
private fun DashboardHeader(state: OutdoorGpsDisplay, actions: OutdoorGpsActions, fullscreen: Boolean) {
    val copy = outdoorCopy(state.language)
    val palette = LocalTrainPilotPalette.current
    val localizedTitle = when (state.title) {
        "Kültéri futás" -> when (state.language) {
            AppLanguage.HU -> "Kültéri futás"
            AppLanguage.EN -> I18nOverlay.en("Outdoor run")
            AppLanguage.DE -> "Laufen im Freien"
            AppLanguage.RO -> "Alergare în aer liber"
        }
        "Kültéri séta" -> when (state.language) {
            AppLanguage.HU -> "Kültéri séta"
            AppLanguage.EN -> I18nOverlay.en("Outdoor walk")
            AppLanguage.DE -> "Gehen im Freien"
            AppLanguage.RO -> "Mers în aer liber"
        }
        "Kerékpározás" -> when (state.language) {
            AppLanguage.HU -> "Kerékpározás"
            AppLanguage.EN -> I18nOverlay.en("Cycling")
            AppLanguage.DE -> "Radfahren"
            AppLanguage.RO -> "Ciclism"
        }
        "Görkorcsolyázás" -> when (state.language) {
            AppLanguage.HU -> "Görkorcsolyázás"
            AppLanguage.EN -> I18nOverlay.en("Inline skating")
            AppLanguage.DE -> "Inlineskaten"
            AppLanguage.RO -> "Mers pe role"
        }
        "Kültéri túrázás" -> when (state.language) {
            AppLanguage.HU -> "Kültéri túrázás"
            AppLanguage.EN -> I18nOverlay.en("Outdoor hike")
            AppLanguage.DE -> "Wandern im Freien"
            AppLanguage.RO -> "Drumeție în aer liber"
        }
        "Egyéb kültéri edzés" -> when (state.language) {
            AppLanguage.HU -> "Egyéb kültéri edzés"
            AppLanguage.EN -> I18nOverlay.en("Other outdoor workout")
            AppLanguage.DE -> "Sonstiges Outdoor-Training"
            AppLanguage.RO -> "Alt antrenament în aer liber"
        }
        else -> state.title
    }
    Surface(shape = SoftShape(16.dp), color = if (palette.isLiquidGlass) androidx.compose.ui.graphics.Color.Transparent else palette.surfaceCard,
        modifier = Modifier.outdoorPanelMaterial(palette, SoftShape(16.dp), overMap = fullscreen)
            .trainPilotBorder(1.25.dp, palette.sectionBorder, SoftShape(16.dp))) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (fullscreen) {
                com.example.ui.components.TrainPilotRedCloseButton(actions.back, testTag = "gps_close_fullscreen")
            }
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = if (fullscreen) 0.dp else 16.dp, top = 6.dp, bottom = 6.dp)
            ) {
                Text(localizedTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                    color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(state.status, style = MaterialTheme.typography.labelSmall,
                    color = if (state.paused) palette.warning else palette.textSecondary,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            com.example.ui.components.StudioWorkoutHealthAction()
            if (fullscreen) Text(state.elapsed, color = palette.primary, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp).testTag("gps_elapsed_timer_text"))
            else IconButton(actions.settings, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Default.Settings, contentDescription = copy.settings, tint = palette.textSecondary)
            }
        }
    }
}

@Composable
private fun ActivityPicker(state: OutdoorGpsDisplay, actions: OutdoorGpsActions, modifier: Modifier) {
    val copy = outdoorCopy(state.language)
    var expanded by remember { mutableStateOf(false) }
    // Stored activity names (unchanged); labels come from the copy, icons from outdoorActivityIcon (FIXES 198).
    val activities = listOf("Kültéri futás", "Kültéri séta", "Kerékpározás", "Görkorcsolyázás",
        "Kültéri túrázás", "Egyéb kültéri edzés")
    val translated = activities.mapIndexed { index, name -> copy.activities[index] to name }
    val palette = LocalTrainPilotPalette.current
    Box(modifier) {
        TextButton(onClick = { expanded = true }, enabled = !state.started,
            modifier = Modifier.heightIn(min = 48.dp).testTag("outdoor_activity_picker")) {
            if (translated.any { it.second == state.title }) {
                Icon(com.example.ui.components.outdoorActivityIcon(state.title), contentDescription = null,
                    tint = palette.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(translated.firstOrNull { it.second == state.title }?.first ?: state.title,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(" ▾")
        }
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            translated.forEach { (label, name) ->
                TrainPilotMenuItem(text = { Text(label) }, leadingIcon = {
                    Icon(com.example.ui.components.outdoorActivityIcon(name), contentDescription = null,
                        tint = palette.primary, modifier = Modifier.size(20.dp))
                }, onClick = {
                    expanded = false; actions.selectActivity(name)
                }, modifier = Modifier.testTag("outdoor_chip_${name.lowercase()}"))
            }
        }
    }
}

@Composable
private fun MetricsPanel(state: OutdoorGpsDisplay, strings: LocalizedStrings, showTimer: Boolean, overMap: Boolean = false) {
    val copy = outdoorCopy(state.language)
    val palette = LocalTrainPilotPalette.current
    Surface(shape = SoftShape(18.dp), color = if (palette.isLiquidGlass) androidx.compose.ui.graphics.Color.Transparent else palette.surfaceCard,
        modifier = Modifier.outdoorPanelMaterial(palette, SoftShape(18.dp), overMap = overMap)
            .testTag("outdoor_metrics_panel")) {
        Column(Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (showTimer) Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (state.paused || state.motionStopped) copy.paused else if (state.started) copy.elapsed else copy.ready,
                    color = palette.textSecondary, style = MaterialTheme.typography.labelMedium)
                Text(state.elapsed, color = palette.textPrimary, fontSize = 28.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("gps_elapsed_timer_text"))
            }
            if (state.started && state.gpsEnabled && state.motionId.isNotBlank()) {
                val speed = state.speed.takeUnless { state.paused || state.motionStopped }
                Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(tr(state.language, "Most", "Now", "Jetzt", "Acum"), style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary, modifier = Modifier.weight(1f))
                    Text(speed?.pace ?: "— /${LocalMeasurementUnits.current.distance.symbol}", style = MaterialTheme.typography.titleMedium, color = palette.primary,
                        fontWeight = FontWeight.Bold, modifier = Modifier.testTag("outdoor_current_pace"))
                    Text("·", color = palette.textSecondary)
                    Text(speed?.kmh ?: "— ${LocalMeasurementUnits.current.distance.symbol}/h", style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary, fontWeight = FontWeight.Bold, modifier = Modifier.testTag("outdoor_current_speed"))
                }
            }
            val metrics = listOf(Triple(strings.distanceLabel, state.distance, "${state.pointCount} ${copy.points}"),
                Triple(strings.avgPaceLabel, state.pace, if (state.latestLap.isBlank()) "${state.lapCount}. ${copy.lap}" else state.latestLap),
                Triple(copy.caloriesPulse, state.calories, state.heartRate))
            if (LocalDensity.current.fontScale > 1.35f) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    metrics.forEachIndexed { i, metric -> MetricTile(metric, i == 0, Modifier.fillMaxWidth()) }
                }
            } else Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                // Equal width and equal height tiles (2772).
                metrics.forEachIndexed { i, metric -> MetricTile(metric, i == 0, Modifier.weight(1f).fillMaxHeight().testTag("outdoor_metric_tile_$i")) }
            }
        }
    }
}

@Composable
private fun MetricTile(metric: Triple<String, String, String>, highlighted: Boolean, modifier: Modifier) {
    val palette = LocalTrainPilotPalette.current
    val fill = if (palette.isLiquidGlass) palette.background.copy(alpha = .46f) else palette.background
    Surface(shape = SoftShape(12.dp), color = fill,
        modifier = modifier.trainPilotGlassRim(palette, SoftShape(12.dp), GlassMaterialRole.Tile)
            .trainPilotBorder(1.dp, if (highlighted) palette.primary.copy(alpha = 0.5f) else palette.cardBorder,
            SoftShape(12.dp))) {
        Column(Modifier.padding(TrainPilotInsets.metric), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(metric.first, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            // Align values and footers even if one label wraps in a narrow tile.
            Spacer(Modifier.weight(1f))
            com.example.ui.components.TrainPilotFitText(metric.second, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                color = if (highlighted) palette.primary else palette.textPrimary)
            // FIXES 198: the pulse line's "♥" rendered as a colour emoji; a line heart icon takes its place.
            if (metric.third.startsWith("♥ ")) Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Icon(Icons.Default.FavoriteBorder, contentDescription = null, tint = palette.heartAccent,
                    modifier = Modifier.size(13.dp))
                Text(metric.third.removePrefix("♥ "), style = MaterialTheme.typography.labelSmall, color = palette.textSecondary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            } else Text(metric.third, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun DashboardControls(state: OutdoorGpsDisplay, strings: LocalizedStrings, actions: OutdoorGpsActions, overMap: Boolean = false) {
    val copy = outdoorCopy(state.language)
    val palette = LocalTrainPilotPalette.current
    Surface(shape = SoftShape(16.dp), color = if (palette.isLiquidGlass) androidx.compose.ui.graphics.Color.Transparent else palette.surfaceCard,
        modifier = Modifier.outdoorPanelMaterial(palette, SoftShape(16.dp), overMap = overMap)) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(6.dp)) {
            val stack = maxWidth < 300.dp || LocalDensity.current.fontScale > 1.35f
            if (!state.started) {
                val startModifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("gps_start_workout_btn")
                if (palette.isLiquidGlass) {
                    TrainPilotOutlinedButton(actions.start, modifier = startModifier) {
                        Text(if (state.gpsEnabled) copy.gpsStart else copy.indoorStart)
                    }
                } else Button(actions.start, modifier = startModifier) {
                    Text(if (state.gpsEnabled) copy.gpsStart else copy.indoorStart)
                }
            } else {
                val pause: @Composable (Modifier) -> Unit = { modifier ->
                    TrainPilotOutlinedButton(actions.pause, modifier.heightIn(min = 48.dp).testTag("gps_pause_resume_btn"), enabled = state.controlsReady,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)) {
                        Text(if (state.paused) strings.continueBtn else copy.pause)
                    }
                }
                val lap: @Composable (Modifier) -> Unit = { modifier ->
                    TrainPilotOutlinedButton(actions.lap, modifier.heightIn(min = 48.dp).testTag("gps_lap_btn"),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)) { Text("+ ${copy.lap} (${state.lapCount})") }
                }
                val finish: @Composable (Modifier) -> Unit = { modifier ->
                    com.repforge.app.ui.theme.TrainPilotGlassPrimaryButton(actions.finish, modifier.heightIn(min = 48.dp).testTag("gps_finish_workout_btn"), enabled = state.controlsReady,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary)) {
                        Text(copy.finish, fontWeight = FontWeight.Bold)
                    }
                }
                if (stack) Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { pause(Modifier.weight(1f)); if (!state.watchRoute) lap(Modifier.weight(1f)) }
                    finish(Modifier.fillMaxWidth())
                } else Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    pause(Modifier.weight(1f)); if (!state.watchRoute) lap(Modifier.weight(1f)); finish(Modifier.weight(1.15f))
                }
            }
        }
    }
}

private data class OutdoorCopy(
    val close: String, val back: String, val settings: String, val fullscreen: String,
    val gpsStart: String, val indoorStart: String, val paused: String, val elapsed: String,
    val ready: String, val pause: String, val finish: String, val lap: String,
    val points: String, val caloriesPulse: String, val activities: List<String>
)

private fun outdoorCopy(language: AppLanguage): OutdoorCopy = when (language) {
    AppLanguage.EN -> OutdoorCopy(I18nOverlay.en("Close"), I18nOverlay.en("Back"), I18nOverlay.en("Settings"), I18nOverlay.en("Fullscreen"), I18nOverlay.en("Start GPS"), I18nOverlay.en("Start indoor timer"),
        I18nOverlay.en("Paused"), I18nOverlay.en("Elapsed"), I18nOverlay.en("Ready"), I18nOverlay.en("Pause"), I18nOverlay.en("Finish"), I18nOverlay.en("Lap"), I18nOverlay.en("GPS points"), I18nOverlay.en("Calories/pulse"),
        listOf(I18nOverlay.en("Run"), I18nOverlay.en("Walk"), I18nOverlay.en("Cycle"), I18nOverlay.en("Skate"), I18nOverlay.en("Hike"), I18nOverlay.en("Other")))
    AppLanguage.DE -> OutdoorCopy("Schließen", "Zurück", "Einstellungen", "Vollbild", "GPS starten", "Indoor-Zeit starten",
        "Pausiert", "Dauer", "Bereit", "Pause", "Beenden", "Runde", "GPS-Punkte", "Kalorien/Puls",
        listOf("Laufen", "Gehen", "Rad", "Skaten", "Wandern", "Andere"))
    AppLanguage.RO -> OutdoorCopy("Închide", "Înapoi", "Setări", "Ecran complet", "Pornește GPS", "Pornește cronometrul",
        "În pauză", "Durată", "Pregătit", "Pauză", "Finalizare", "Tură", "puncte GPS", "Calorii/puls",
        listOf("Alergare", "Mers", "Ciclism", "Role", "Drumeție", "Altele"))
    AppLanguage.HU -> OutdoorCopy("Bezárás", "Vissza", "Beállítások", "Teljes képernyő", "GPS-mérés indítása", "Beltéri mérés indítása",
        "Szüneteltetve", "Eltelt idő", "Indításra kész", "Szünet", "Befejezés", "Kör", "GPS-pont", "Kalória/pulzus",
        listOf("Futás", "Séta", "Kerékpár", "Görkorcsolya", "Túrázás", "Egyéb"))
}
