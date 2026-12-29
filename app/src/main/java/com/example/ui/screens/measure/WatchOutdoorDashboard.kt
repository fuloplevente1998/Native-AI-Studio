package com.example.ui.screens

import com.repforge.shared.DistanceUnit
import com.example.ui.components.LocalMeasurementUnits
import com.example.model.paceLabel
import com.example.model.label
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
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.repforge.app.DistanceTrackingService
import com.repforge.app.NativeGpsMeasurement
import com.repforge.app.NativeWorkoutEditing
import com.repforge.app.NativeWorkoutTarget
import com.repforge.app.IntervalTimerService
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Show the transferred route and require explicit consent for a separate phone segment. */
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
    val editor: com.repforge.app.ui.workout.ActiveWorkoutViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val scope = rememberCoroutineScope()
    val service by DistanceTrackingService.gpsStateFlow.collectAsState()
    var error by remember(target) { mutableStateOf("") }
    var starting by remember(target) { mutableStateOf(false) }
    val ready = state.phoneControlsWorkout && !state.watchControlPending
    val paused = frame.optBoolean("workoutPaused")
    val phone = WatchOutdoorReturn.phonePart(frame, service)
    val binding = frame.optJSONObject(NativeGpsMeasurement.FIELD)
    val running = phone != null && service.optBoolean("active") &&
        service.optString("measurementId") == binding?.optString("id")
    fun startPhone() {
        val watch = measurement?.takeUnless { it.timeOnly } ?: return
        if (!ready || paused || starting || running) return
        starting = true
        error = ""
        scope.launch {
            try {
                editor.onEditorVisible()
                check(withTimeoutOrNull(5000L) {
                    while (!IntervalTimerService.armed(target.workout, watch.generation)) delay(100)
                    true
                } == true)
                val id = NativeWorkoutTarget(target.workout, watch.generation, target.exercise, target.set)
                val saved = NativeWorkoutEditing.startGps(context, id, watch)
                val token = saved.getJSONObject(NativeGpsMeasurement.FIELD).getString("id")
                check(withTimeoutOrNull(10000L) {
                    while (true) {
                        val snap = DistanceTrackingService.snapshot(context)
                        if (snap.optString("measurementId") == token && snap.optBoolean("active")) break
                        delay(100)
                    }
                    true
                } == true)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.localizedMessage.orEmpty().ifBlank { "GPS" }
            } finally { starting = false }
        }
    }
    val fine = Manifest.permission.ACCESS_FINE_LOCATION
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (it[fine] == true) startPhone()
        else error = tr(state.language, "Pontos hely szükséges", "Precise location required", "Genauer Standort erforderlich", "Este necesară locația precisă")
    }
    LaunchedEffect(target, ready, state.activeWorkoutGeneration) {
        if (ready) while (true) {
            measurement = withContext(Dispatchers.IO) {
                runCatching { WatchOutdoorReturn.read(context, frame) }.getOrNull()
            }
            // The final buffered Wear packets may arrive after the ownership ACK.
            delay(if (measurement?.timeOnly != false) 3000L else 15000L)
        }
    }
    val time = (measurement?.seconds ?: 0L) + (phone?.seconds ?: 0L)
    val elapsed = if (time > 0) StudioWorkoutSessionPresentation.durationLabel(time) else "—"
    val unit = LocalMeasurementUnits.current.distance
    val meters = (measurement?.meters ?: 0.0) + (phone?.meters ?: 0.0)
    val pace = if (meters >= 10.0) unit.paceLabel(time.toDouble(), meters) else "— /${unit.symbol}"
    val liveMotion = service.takeIf { running }
    val display = OutdoorGpsDisplay(
        speed = outdoorSpeed(liveMotion?.optDouble("speedMps", Double.NaN) ?: Double.NaN,
            com.example.localization.StudioLocale.forLanguage(state.language), unit),
        motionId = liveMotion?.optString("measurementId").orEmpty(),
        motionEnabled = liveMotion?.optBoolean("motionEnabled") == true,
        motionStopped = liveMotion?.optBoolean("motionStopped") == true,
        kmLap = liveMotion?.optString("kmLap").orEmpty(),
        title = state.activeWorkoutExercises.firstOrNull()?.nameHu ?: state.activeWorkoutTitleHu,
        status = if (running) tr(state.language, "Óra + telefon", "Watch + phone", "Uhr + Telefon", "Ceas + telefon") +
            if (service.optBoolean("hasFix")) " • GPS ✓" else " • GPS …"
        else if (measurement == null) tr(state.language, "Óra • GPS-adatokra vár", "Watch • Waiting for GPS data",
            "Uhr • Warten auf GPS-Daten", "Ceas • Se așteaptă date GPS")
        else if (measurement?.timeOnly == true) tr(state.language, "Óra • Csak idő, GPS-adat nélkül", "Watch • Time only, no GPS data",
            "Uhr • Nur Zeit, keine GPS-Daten", "Ceas • Doar timp, fără date GPS")
        else tr(state.language, "Órán rögzített útvonal", "Route recorded on watch", "Auf der Uhr erfasste Route", "Traseu înregistrat pe ceas"),
        gpsEnabled = running, started = true, paused = paused, elapsed = elapsed,
        distance = if (measurement?.timeOnly != false) "— ${unit.symbol}" else unit.label(meters, state.language), pace = pace,
        calories = "— kcal", heartRate = if (state.currentHrBpm > 0) "♥ ${state.currentHrBpm} bpm" else "♥ — bpm",
        pointCount = (measurement?.points ?: 0) + (phone?.points ?: 0), lapCount = 0, latestLap = "", error = error,
        language = state.language, watchRoute = true, controlsReady = ready && !starting, canContinue = measurement?.timeOnly == false && !paused && !running && ready && !starting
    )
    val actions = OutdoorGpsActions(back, settings, {}, {}, {
        if (ContextCompat.checkSelfPermission(context, fine) == PackageManager.PERMISSION_GRANTED) startPhone()
        else permission.launch(arrayOf(fine, Manifest.permission.ACCESS_COARSE_LOCATION))
    }, { pause(!paused) }, {}, {
        try {
            if (phone != null && NativeGpsMeasurement.busy(frame)) {
                val current = NativeWorkoutEditing.project(context)
                check(target == WatchOutdoorReturn.target(current) &&
                    current.optJSONObject(NativeGpsMeasurement.FIELD)?.optString("id") == binding?.optString("id"))
                NativeWorkoutEditing.interruptGps(context)
            }
            update(elapsed, (meters / 1000.0).toFloat(), DistanceUnit.KM.paceLabel(time.toDouble(), meters))
            navigate(SubScreen.WORKOUT_SUMMARY)
        } catch (e: Exception) { error = e.localizedMessage ?: "GPS" }
    }, { expanded = true })
    val map: @Composable (Modifier) -> Unit = { modifier ->
        val padding = LocalOutdoorMapContentPadding.current
        NativeWorkoutRouteMapBox(modifier, routeKeys = listOfNotNull(key, phone?.key), refreshToken = display.pointCount,
            mapContentPadding = padding, showZoomControls = padding.calculateTopPadding() > 0.dp,
            fitRecordedRoute = true, outdoorLiquidControls = true)
    }
    OutdoorGpsDashboard(display, strings, actions, mapContent = map)
    if (expanded) OutdoorGpsFullscreenDialog(display, strings, actions, onDismissRequest = { expanded = false }, mapContent = map)
}
