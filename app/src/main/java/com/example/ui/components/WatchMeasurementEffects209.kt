package com.example.ui.components

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.viewmodel.TrainPilotViewModel
import com.example.ui.viewmodel.launchPendingWatchMeasurement
import com.example.ui.viewmodel.watchMeasurementStaleTick
import kotlinx.coroutines.delay

/**
 * The watch-measurement effects of TrainPilotAppRoot, split out of MainActivity.kt
 * (SourceSizeGuardTest). Launches a pending watch measurement start (FIXES 206/208) and,
 * while a workout session is active, ticks the bounded stale-receipt re-request (FIXES 209).
 */
@Composable
internal fun WatchMeasurementEffects209(
    viewModel: TrainPilotViewModel,
    sessionActive: Boolean,
    activeWorkoutId: String,
) {
    val context = LocalContext.current
    val measurementStart by viewModel.pendingWatchMeasurementStart.collectAsStateWithLifecycle()
    LaunchedEffect(measurementStart) {
        measurementStart?.let { viewModel.launchPendingWatchMeasurement(context as? Activity, it) }
    }
    // FIXES 209 (#600): while a workout runs, a watch receipt that went stale gets a bounded
    // re-request from the phone instead of waiting forever for the watch to come back on its own.
    LaunchedEffect(sessionActive, activeWorkoutId) {
        if (!sessionActive || activeWorkoutId.isBlank()) return@LaunchedEffect
        while (true) {
            delay(15_000L)
            viewModel.watchMeasurementStaleTick()
        }
    }
}
