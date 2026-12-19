package com.example.ui.screens

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.localization.LocalizedStrings
import com.example.model.SubScreen
import com.example.ui.components.NativeWorkoutRouteMapBox
import com.example.ui.viewmodel.TrainPilotUiState
import com.repforge.app.StudioWorkoutSessionPresentation
import com.repforge.app.WatchOutdoorReturn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.time.Instant

/** Show the transferred route without starting another phone GPS session. */
@Composable
internal fun WatchOutdoorDashboard(
    frame: JSONObject, target: WatchOutdoorReturn.Target, state: TrainPilotUiState, strings: LocalizedStrings,
    back: () -> Unit, settings: () -> Unit, pause: (Boolean) -> Boolean,
    update: (String, Float, String) -> Unit, navigate: (SubScreen) -> Unit
) {
    val context = LocalContext.current.applicationContext
    val key = remember(target) { target.key }
    var expanded by remember(target) { mutableStateOf(false) }
    var measurement by remember(target) { mutableStateOf<WatchOutdoorReturn.Measurement?>(null) }
    var now by remember(target) { mutableStateOf(Instant.now()) }
    LaunchedEffect(target) {
        while (true) {
            delay(1000)
            now = Instant.now()
        }
    }
    val ready = state.phoneControlsWorkout && !state.watchControlPending
    LaunchedEffect(target, ready, state.activeWorkoutGeneration) {
        if (ready) while (true) {
            measurement = withContext(Dispatchers.IO) {
                runCatching { WatchOutdoorReturn.read(context, frame) }.getOrNull()
            }
            // The final buffered Wear packets may arrive after the ownership ACK.
            delay(if (measurement == null) 3000L else 15000L)
        }
    }
    val paused = frame.optBoolean("workoutPaused")
    val time = StudioWorkoutSessionPresentation.elapsedSeconds(frame, now) ?: measurement?.seconds
    val elapsed = time?.let(StudioWorkoutSessionPresentation::durationLabel) ?: "—"
    val km = (measurement?.meters ?: 0.0) / 1000.0
    val pace = measurement?.takeIf { km >= 0.01 }?.let {
        StudioWorkoutSessionPresentation.durationLabel((it.seconds / km).toLong()) + " /km"
    } ?: "—"
    val display = OutdoorGpsDisplay(
        title = state.activeWorkoutExercises.firstOrNull()?.nameHu ?: state.activeWorkoutTitleHu,
        status = if (measurement == null) tr(state.language, "Óra • GPS-adatokra vár", "Watch • Waiting for GPS data",
            "Uhr • Warten auf GPS-Daten", "Ceas • Se așteaptă date GPS")
        else tr(state.language, "Órán rögzített útvonal", "Route recorded on watch", "Auf der Uhr erfasste Route", "Traseu înregistrat pe ceas"),
        gpsEnabled = false, started = true, paused = paused, elapsed = elapsed,
        distance = if (measurement == null) "— km" else "%.2f km".format(km), pace = pace,
        calories = "— kcal", heartRate = if (state.currentHrBpm > 0) "♥ ${state.currentHrBpm} bpm" else "♥ — bpm",
        pointCount = measurement?.points ?: 0, lapCount = 0, latestLap = "", error = "",
        language = state.language, watchRoute = true, controlsReady = ready
    )
    val actions = OutdoorGpsActions(back, settings, {}, {}, {}, { pause(!paused) }, {}, {
        update(elapsed, km.toFloat(), pace)
        navigate(SubScreen.WORKOUT_SUMMARY)
    }, { expanded = true })
    val map: @Composable (Modifier) -> Unit = { modifier ->
        val padding = LocalOutdoorMapContentPadding.current
        NativeWorkoutRouteMapBox(modifier, routeKeys = listOf(key), refreshToken = display.pointCount,
            mapContentPadding = padding, showZoomControls = padding.calculateTopPadding() > 0.dp,
            fitRecordedRoute = true, outdoorLiquidControls = true)
    }
    OutdoorGpsDashboard(display, strings, actions, mapContent = map)
    if (expanded) OutdoorGpsFullscreenDialog(display, strings, actions, onDismissRequest = { expanded = false }, mapContent = map)
}
