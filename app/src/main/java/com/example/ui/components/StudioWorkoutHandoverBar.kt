package com.example.ui.components

import com.repforge.app.localization.I18nOverlay
import com.example.ui.theme.glassTintedTile
import com.example.ui.theme.markedSelectionPaint
import com.example.ui.theme.markedSelectionSurface
import com.example.ui.theme.stickyBarGlass
import com.example.ui.theme.glassTile
import com.example.ui.theme.LocalGlassChromeUnderlap
import com.example.ui.theme.glassHeaderMaterial
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.trainPilotGlassRim
import com.example.ui.theme.GlassMaterialRole

import com.repforge.app.ui.theme.trainPilotClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import com.example.ui.theme.glassControlFill
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.localization.LocalizedStrings
import com.example.model.AppLanguage
import com.example.model.SubScreen
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.selectionColors
import com.example.ui.viewmodel.TrainPilotUiState
import com.repforge.app.ActiveWorkoutStore
import com.repforge.app.StudioWorkoutSessionPresentation
import com.repforge.app.ui.theme.TrainPilotFrames
import kotlinx.coroutines.delay
import org.json.JSONObject
import java.time.Instant
import kotlin.math.roundToInt

internal fun liveWatchMetrics(summary: JSONObject): String? {
    val bpm = summary.optDouble("heartRate")
    if (bpm !in 20.0..250.0) return null
    val calories = summary.optDouble("totalCalories")
    val energy = if (calories.isFinite() && calories >= 0.0) " · 🔥 ${calories.roundToInt()} kcal" else ""
    return " · ♥ ${bpm.roundToInt()} bpm$energy"
}

internal fun isActiveMeasurementScreen(screen: SubScreen): Boolean = screen in setOf(
    SubScreen.ACTIVE_STRENGTH, SubScreen.ACTIVE_TIMED, SubScreen.ACTIVE_BILATERAL, SubScreen.ACTIVE_OUTDOOR_GPS)

/** Unclassified banners keep the former red workout-screen colour; only explicit non-failure kinds are calm. */
internal fun workoutBannerIsError(state: TrainPilotUiState): Boolean = when (state.currentOperationBanner?.kind) {
    OperationFeedbackKind.SUCCESS, OperationFeedbackKind.INFORMATION, OperationFeedbackKind.RUNNING -> false
    else -> state.statusBannerMessage?.isNotBlank() == true
}

/**
 * FIXES_handover_resume B: a phone-owned paused workout on the measurement screen (e.g. right after the watch
 * returned it, #193 explicit Continue) offers the explicit Continue here; nothing resumes on its own.
 */
internal fun workoutNeedsPhoneResume(state: TrainPilotUiState, paused: Boolean): Boolean =
    paused && state.isWorkoutSessionActive && state.phoneControlsWorkout && !state.watchControlPending && !state.isSavingWorkout &&
        // The outdoor GPS screen keeps its own pause/continue control.
        state.currentSubScreen != SubScreen.ACTIVE_OUTDOOR_GPS

/** The durable snapshot of this workout says it is paused (same match rules as the handover bar). */
@Composable
internal fun workoutSnapshotPaused(state: TrainPilotUiState): Boolean {
    val frame by ActiveWorkoutStore.snapshotFlow.collectAsState()
    val snapshot = frame?.takeIf {
        it.optBoolean("active") &&
            (state.activeWorkoutId.isBlank() || it.optString("workoutId") == state.activeWorkoutId) &&
            (state.activeWorkoutGeneration <= 0L || it.optLong("generation") == state.activeWorkoutGeneration)
    }
    return snapshot?.optBoolean("workoutPaused") == true
}

/** The explicit Continue of the bottom dock: non-null only while [workoutNeedsPhoneResume]. */
@Composable
internal fun workoutResumeAction(state: TrainPilotUiState, onResume: () -> Unit): (() -> Unit)? =
    onResume.takeIf { workoutNeedsPhoneResume(state, workoutSnapshotPaused(state)) }

/** Compact presentation only. The native ownership, ACK and command guards remain unchanged. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StudioWorkoutHandoverBar(
    state: TrainPilotUiState,
    strings: LocalizedStrings,
    inDock: Boolean = false,
    onToggle: () -> Unit
) {
    val palette = LocalTrainPilotPalette.current
    val banner = state.statusBannerMessage?.takeIf { it.isNotBlank() }
    if (!state.isWorkoutSessionActive && banner == null) return
    val selection = remember(palette) { palette.selectionColors() }
    fun word(hu: String, en: String, de: String, ro: String) = when (state.language) {
        AppLanguage.HU -> hu; AppLanguage.EN -> I18nOverlay.en(en); AppLanguage.DE -> de; AppLanguage.RO -> ro
    }
    val frame by ActiveWorkoutStore.snapshotFlow.collectAsState()
    val currentSnapshot = frame?.takeIf {
        it.optBoolean("active") &&
            (state.activeWorkoutId.isBlank() || it.optString("workoutId") == state.activeWorkoutId) &&
            (state.activeWorkoutGeneration <= 0L || it.optLong("generation") == state.activeWorkoutGeneration)
    }
    val liveHealth by com.repforge.app.WearLiveHealthStore.liveHealthFlow.collectAsState()
    val expectedNode by com.repforge.app.WearLiveHealthStore.expectedNode351.collectAsState()
    var measurementNow by remember(state.activeWorkoutId) { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state.activeWorkoutId, state.isWorkoutSessionActive) {
        while(state.isWorkoutSessionActive) { measurementNow=System.currentTimeMillis();delay(1000) }
    }
    val ownerEpoch = currentSnapshot?.optLong("ownerEpoch193") ?: -1L
    val measurement = com.repforge.app.PhoneMeasurementReconnect351.freshReceipt(liveHealth, state.activeWorkoutId,
        ownerEpoch, expectedNode, measurementNow)
    val lastReport = com.repforge.app.PhoneMeasurementReconnect351.matchingReceipt(
        liveHealth, state.activeWorkoutId, ownerEpoch, expectedNode)
    // FIXES 209 (#600, approved mockup): once real data arrives, the header's status line shows the
    // live values from the receipt summary instead of the checking/waiting text. Only this line
    // changes; the tile, the timer and everything below stay exactly as they were, in every theme.
    val indicator = measurement?.takeIf { state.watchConnected }?.let {
        com.repforge.app.PhoneMeasurementReconnect351.indicator(it,
            currentSnapshot?.optBoolean("workoutPaused") == true,
            currentSnapshot?.optLong("pauseRevision") ?: 0L, measurementNow)
    }
    val liveSummary = measurement?.takeIf {
        indicator == com.repforge.app.PhoneMeasurementReconnect351.Indicator.ACTIVE_DATA
    }?.optJSONObject("summary")
    val liveLine = liveSummary?.let(::liveWatchMetrics)?.let { metrics ->
        word("Óra mér", "Watch on", "Uhr misst", "Ceas măsoară") + metrics
    }
    val measurementStatus = when {
        measurement != null && indicator != null -> when (indicator) {
            // #510: "active" only with measured values; the recorder state alone is shown as waiting.
            com.repforge.app.PhoneMeasurementReconnect351.Indicator.ACTIVE_DATA ->
                word("Órás mérés aktív", "Watch recording active", "Uhrmessung aktiv", "Măsurare ceas activă")
            com.repforge.app.PhoneMeasurementReconnect351.Indicator.AWAITING_DATA ->
                word("Órás mérés aktív · adatra vár", "Watch recording active · waiting for data",
                    "Uhrmessung aktiv · wartet auf Daten", "Măsurare ceas activă · se așteaptă date")
            com.repforge.app.PhoneMeasurementReconnect351.Indicator.PAUSED ->
                word("Órás mérés szünetel", "Watch recording paused", "Uhrmessung pausiert", "Măsurare ceas în pauză")
            com.repforge.app.PhoneMeasurementReconnect351.Indicator.RESUMING ->
                word("Órás mérés: folyamatban…", "Watch recording: pending…", "Uhrmessung: läuft an…", "Măsurare ceas: în curs…")
            com.repforge.app.PhoneMeasurementReconnect351.Indicator.NOT_RESUMED ->
                word("Órás mérés nem folytatódott. Nyisd meg a TrainPilotot az órán.",
                    "Watch recording did not resume. Open TrainPilot on the watch.",
                    "Uhrmessung nicht fortgesetzt. TrainPilot auf der Uhr öffnen.",
                    "Măsurarea ceasului nu a continuat. Deschide TrainPilot pe ceas.")
            com.repforge.app.PhoneMeasurementReconnect351.Indicator.OTHER -> when (measurement.optString("state")) {
            "starting", "reconnecting", "ending" -> word("Órás mérés: folyamatban…", "Watch recording: pending…", "Uhrmessung: läuft an…", "Măsurare ceas: în curs…")
            "foregroundRequired" -> word("Nyisd meg a TrainPilotot az órán", "Open TrainPilot on the watch", "TrainPilot auf der Uhr öffnen", "Deschide TrainPilot pe ceas")
            "ended" -> word("Órás mérés befejezve", "Watch recording ended", "Uhrmessung beendet", "Măsurare ceas încheiată")
            "disabled", "permissionRequired", "error" -> measurement.optString("message").ifBlank { word("Órás mérés nem aktív", "Watch recording inactive", "Uhrmessung inaktiv", "Măsurare ceas inactivă") }
            else -> null
            }
        }
        measurement != null && !state.watchConnected -> word("Órás mérés: nincs élő kapcsolat", "Watch recording: disconnected", "Uhrmessung: keine Verbindung", "Măsurare ceas: deconectat")
        else -> null
    } ?: state.watchMeasurementStatus.takeIf { state.watchMeasurementStatusId == state.activeWorkoutId }
        ?: when {
            state.watchConnected && lastReport?.optString("state") == "ended" ->
                word("Legutóbb: órás mérés befejezve", "Last status: watch recording ended",
                    "Zuletzt: Uhrmessung beendet", "Ultima stare: măsurare încheiată")
            liveHealth?.optString("workoutId") == state.activeWorkoutId && state.activeWorkoutId.isNotBlank() ->
                word("Órás mérés: nincs friss visszaigazolás", "Watch recording: no recent confirmation",
                    "Uhrmessung: keine aktuelle Bestätigung", "Măsurare ceas: fără confirmare recentă")
            else -> null
        }
    // 0 none, 1 all fine (green dot), 2 waiting/paused/pending (amber dot), 3 needs attention (full text line).
    val measurementLevel = run {
        val ind = indicator
        when {
            measurementStatus == null -> 0
            ind == com.repforge.app.PhoneMeasurementReconnect351.Indicator.ACTIVE_DATA -> 1
            ind == com.repforge.app.PhoneMeasurementReconnect351.Indicator.AWAITING_DATA || ind == com.repforge.app.PhoneMeasurementReconnect351.Indicator.PAUSED || ind == com.repforge.app.PhoneMeasurementReconnect351.Indicator.RESUMING -> 2
            ind == com.repforge.app.PhoneMeasurementReconnect351.Indicator.OTHER && measurement?.optString("state") in setOf("starting", "reconnecting", "ending") -> 2
            else -> 3
        }
    }
    var now by remember(state.activeWorkoutId) { mutableStateOf(Instant.now()) }
    val paused = currentSnapshot?.optBoolean("workoutPaused") == true
    LaunchedEffect(state.activeWorkoutId, paused, state.isWorkoutSessionActive) {
        now = Instant.now()
        while (state.isWorkoutSessionActive && !paused) {
            delay(1000)
            now = Instant.now()
        }
    }
    val elapsedSeconds = currentSnapshot?.let { StudioWorkoutSessionPresentation.elapsedSeconds(it, now) }
        ?: state.workoutStartedEpochMs.takeIf { it > 0L }?.let { ((now.toEpochMilli() - it) / 1000L).coerceAtLeast(0L) }
    val elapsedText = elapsedSeconds?.let(StudioWorkoutSessionPresentation::durationLabel) ?: "00:00"
    val enabled = state.isWorkoutSessionActive && !state.watchControlPending && !state.isSavingWorkout &&
        (!state.phoneControlsWorkout || state.showConnectedWatch)
    val controlLabel = word("Vezérlés:", "Control:", "Steuerung:", "Control:")
    val ownerLabel = if (state.phoneControlsWorkout) word("Telefon", "Phone", "Telefon", "Telefon")
        else word("Óra", "Watch", "Uhr", "Ceas")
    val actionLabel = if (state.watchControlPending) word("Átadás folyamatban", "Transfer in progress", "Übergabe läuft", "Transfer în curs")
        else if (state.phoneControlsWorkout) strings.handoverToWatchAction else strings.reclaimToPhoneAction
    val liveChrome = LocalGlassChromeUnderlap.current && palette.isLiquidGlass
    // The [phone | watch] tile stays with the watch feature on; an unreachable watch (phone controls) greys its half out.
    val tile = state.showWatchHandoverTile
    val watchUnavailable = tile && !state.showWatchWorkoutControls
    val watchUnavailableLabel = word("Óra nem elérhető", "Watch unavailable", "Uhr nicht verfügbar", "Ceas indisponibil")
    val compact = landscapeWindow()
    val shape = SoftShape(26.dp)
    val fill = if (palette.isLiquidGlass) palette.glassTintedTile(selection.surface) else selection.surface
    val foreground = if (palette.isLiquidGlass) palette.textPrimary else selection.foreground
    val controls: @Composable () -> Unit = {
        Column(Modifier.padding(horizontal = if (inDock) 0.dp else 14.dp,
            vertical = if (inDock) 0.dp else if (compact) 2.dp else 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (state.isWorkoutSessionActive) {
                val statusContent: @Composable (Boolean) -> Unit = { indicatorInRow ->
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        // The owner is shown inside the handover tile; without watch controls it keeps its own label.
                        if (!tile) Row(verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(controlLabel,
                                style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                            Icon(if (state.phoneControlsWorkout) Icons.Default.PhoneAndroid else Icons.Default.Watch,
                                contentDescription = ownerLabel, tint = palette.primary, modifier = Modifier.size(18.dp).testTag("workout_control_owner"))
                        }
                        // Only a problem (or a narrow layout without the in-row dot) shows the full status line.
                        // FIXES 209: in the wrapped layout the live-data line takes that same single line.
                        if (state.showWatchWorkoutControls && (measurementLevel == 3 || (!indicatorInRow && (measurementLevel != 0 || liveLine != null)))) {
                            val statusText = if (!indicatorInRow && liveLine != null) "● $liveLine"
                                else measurementStatus?.let { com.repforge.app.NativeStatusText.localize(it, state.language.code) }
                            statusText?.let {
                                Text(it, color = if (measurementLevel == 3) palette.warning else palette.textSecondary,
                                    style = MaterialTheme.typography.bodySmall, modifier = Modifier.testTag("watch_measurement_status"))
                            }
                        }
                        if (state.watchControlPending) Text(actionLabel, color = palette.textSecondary, style = MaterialTheme.typography.labelSmall)
                        if (!state.showConnectedWatch && !state.phoneControlsWorkout && !state.watchControlPending)
                            Text(word("Óravezérlés nem elérhető", "Watch control unavailable", "Uhrsteuerung nicht verfügbar", "Control ceas indisponibil"),
                                color = palette.textSecondary, style = MaterialTheme.typography.labelSmall)
                    }
                }
                val fontScale = LocalDensity.current.fontScale
                // The two visible frames share a single geometry. The button's outer touch
                // target is larger than its paint; the timer can grow with accessibility text.
                val timeStyle = (if (inDock) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall)
                    .copy(fontWeight = FontWeight.Bold)
                val measurer = androidx.compose.ui.text.rememberTextMeasurer()
                val density = LocalDensity.current
                val timeSize = measurer.measure(elapsedText, style = timeStyle, maxLines = 1).size
                // 1.7.8 (mockup m29): the [phone | watch] capsule is longer with a clear gap between the two buttons; the elapsed time sits at the right end.
                val frameWidth = if (inDock) 92.dp else 136.dp
                val frameHeight = if (compact) 48.dp else 52.dp
                val timeWidth = maxOf(if (inDock) 66.dp else 116.dp,
                    with(density) { timeSize.width.toDp() } + if (inDock) 12.dp else 28.dp)
                val timeHeight = maxOf(48.dp, with(density) { timeSize.height.toDp() } + 10.dp)
                val elapsedFrame: @Composable () -> Unit = {
                        Surface(shape = shape, color = fill, border = TrainPilotFrames.stroke(1.dp, selection.border),
                            modifier = Modifier.size(timeWidth, timeHeight)
                                .trainPilotGlassRim(palette, shape, GlassMaterialRole.Performance)
                                .testTag("active_workout_elapsed")) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(elapsedText, style = timeStyle, color = foreground, maxLines = 1)
                            }
                        }
                }
                val transferFrame: @Composable () -> Unit = {
                        if (tile) Box {
                            // The owner's description lives on its own node: inside the clickable it would merge into the
                            // action label and the action would announce two descriptions.
                            Box(Modifier.size(1.dp).semantics { contentDescription = ownerLabel }.testTag("workout_control_owner"))
                            Box(Modifier.width(frameWidth).heightIn(min = maxOf(48.dp, frameHeight))
                                .trainPilotClickable(shape, enabled = enabled, onClick = onToggle)
                                .semantics { contentDescription = if (watchUnavailable) watchUnavailableLabel else actionLabel }
                                .testTag("workout_handover_action"), contentAlignment = Alignment.Center) {
                                Surface(shape = shape, color = if (enabled) fill else palette.glassTile(palette.surfaceElevated, elevated = true),
                                    border = TrainPilotFrames.stroke(1.dp, if (enabled) selection.border else palette.cardBorder),
                                    modifier = Modifier.size(frameWidth, frameHeight)
                                        .trainPilotGlassRim(palette, shape, GlassMaterialRole.Performance)
                                        .testTag("workout_handover_frame")) {
                                    Row(Modifier.padding(4.dp), verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        val dim = palette.textSecondary.copy(alpha = if (enabled) 0.65f else 0.4f)
                                        // FIXES 193: in Liquid the chosen side is the approved marked selection (theme glass, glossy rim, glow).
                                        val markedOwner = remember(palette) { palette.markedSelectionPaint() }
                                        listOf(true to Icons.Default.PhoneAndroid, false to Icons.Default.Watch).forEach { (isPhone, icon) ->
                                            val active = state.phoneControlsWorkout == isPhone
                                            val half = RoundedCornerShape(50)
                                            Box(Modifier.weight(1f).fillMaxHeight()
                                                .then(if (active && palette.isLiquidGlass) Modifier.markedSelectionSurface(markedOwner, half, 1.5.dp)
                                                    else Modifier.clip(half).then(if (active) Modifier.background(palette.glassControlFill(palette.primary, GlassMaterialRole.Selection)) else Modifier)),
                                                contentAlignment = Alignment.Center) {
                                                Icon(icon, contentDescription = null,
                                                    tint = if (active) (if (palette.isLiquidGlass) markedOwner.onFill else palette.onPrimary) else dim,
                                                    modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                }
                // Approved layout: [phone | watch] tile, elapsed time and the explicit Continue on one row,
                // the measurement status in one long line below. Narrow or large-text screens wrap the row.
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val framesWidth = (if (tile) frameWidth else 0.dp) + timeWidth
                    val inRow = !(fontScale > 1.3f || maxWidth < framesWidth + 6.dp)
                    // Without Wear the owner label fits beside the timer. With Wear, keep
                    // the switch, live metrics and any additional warning text intact.
                    val ownerWidth = if (!tile) with(density) {
                        measurer.measure(controlLabel, style = MaterialTheme.typography.labelMedium,
                            maxLines = 1).size.width.toDp() + 34.dp
                    } else 0.dp
                    val inlineOwner = inRow && !tile && maxWidth >= timeWidth + ownerWidth
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (!inRow) {
                            androidx.compose.foundation.layout.FlowRow(Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                transferFrame(); elapsedFrame()
                            }
                        } else {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (inlineOwner) statusContent(true) else transferFrame()
                                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    if (state.showWatchWorkoutControls && measurementLevel in 1..3) {
                                        val dot = when (measurementLevel) { 1 -> palette.success; 2 -> palette.warning; else -> palette.danger }
                                        val short = when (measurementLevel) {
                                            // FIXES 209: live data replaces the short label in the same spot.
                                            1 -> liveLine ?: word("Óra mér", "Watch on", "Uhr misst", "Ceas măsoară")
                                            2 -> word("Óra vár", "Watch wait", "Uhr wartet", "Ceas așteaptă")
                                            else -> word("Óra!", "Watch!", "Uhr!", "Ceas!")
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = measurementStatus ?: short }
                                                .testTag("watch_measurement_dot")) {
                                            Box(Modifier.size(10.dp).background(dot, androidx.compose.foundation.shape.CircleShape))
                                            Text(short, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, maxLines = 1)
                                        }
                                    } else if (watchUnavailable) {
                                        Text(watchUnavailableLabel, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary,
                                            maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                            modifier = Modifier.testTag("watch_unavailable_label"))
                                    }
                                }
                                elapsedFrame()
                            }
                        }
                        if (!inlineOwner) statusContent(inRow)
                    }
                }
            }
            // FIXES_handover_resume A: the only place the banner shows on a workout screen; errors stay red,
            // confirmations (e.g. the acknowledged handover) are informational.
            banner?.let {
                Text(it, color = if (workoutBannerIsError(state)) palette.danger else palette.textPrimary,
                    style = MaterialTheme.typography.bodySmall, modifier = Modifier.testTag("workout_inline_status"))
            }
        }
    }
    if (inDock) {
        Box(Modifier.fillMaxWidth().testTag("workout_handover_in_dock")) { controls() }
    } else {
        Surface(color = if (palette.isLiquidGlass) Color.Transparent else palette.surfaceCard, shape = SoftShape(14.dp),
            border = com.repforge.app.ui.theme.trainPilotFrameStroke(TrainPilotFrames.stroke(0.75.dp, palette.cardBorder)),
            modifier = Modifier.fillMaxWidth()
                .then(if (compact) Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)) else Modifier)
                .padding(horizontal = if (compact) 5.dp else 12.dp, vertical = 4.dp)
                .stickyBarGlass(palette, SoftShape(14.dp))
                .testTag("workout_sticky_handover")) {
            controls()
        }
    }
}
