package com.repforge.app.wear

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.wear.compose.material3.MaterialTheme

/**
 * Debug-only host for wear visual previews (emulator screenshots and the Robolectric fallback).
 * One Activity instance renders exactly one state, given in the launch Intent ([EXTRA_STATE]); the
 * test starts a fresh instance per state, so no state depends on the previous one. It renders the real
 * [TrainPilotWearApp] with [WearVisualPreviewFixtures]; every callback is a no-op.
 *
 * Normal Activity lifecycle (RESUMED, focused window). Side effects are blocked by the composition's
 * [WearVisualPreviewContext]: preferences live in memory and service binding/starting is refused, so the
 * real daily-health code cannot register or clear Health Services listeners from the preview.
 */
class WearVisualPreviewActivity : ComponentActivity() {
    /** The state whose content has been composed and applied at least once (read on the main thread). */
    @Volatile var renderedState: String? = null
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val stateId = requireNotNull(intent.getStringExtra(EXTRA_STATE)) { "Missing wear preview state" }
        require(stateId in WEAR_VISUAL_PREVIEW_STATES) { "Unknown wear preview state: $stateId" }
        // Process-wide pulse anchor: reset so every fresh state shows the real "Mérés indul…" start window.
        WearPulseWaitClock.clear()
        val previewContext = WearVisualPreviewContext(this)
        setContent {
            WearVisualPreviewScreen(stateId, previewContext)
            SideEffect { renderedState = stateId }
        }
    }

    companion object {
        const val EXTRA_STATE = "wearVisualPreviewState"
        fun intent(context: Context, stateId: String): Intent =
            Intent(context, WearVisualPreviewActivity::class.java).putExtra(EXTRA_STATE, stateId)
    }
}

@Composable
internal fun WearVisualPreviewScreen(stateId: String, previewContext: WearVisualPreviewContext) {
    run {
        if (stateId == "m-zone-control" || stateId == "n-metrics-large") {
            CompositionLocalProvider(LocalContext provides previewContext) {
                MaterialTheme {
                    Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black),
                        contentAlignment = androidx.compose.ui.Alignment.Center) {
                        if (stateId == "n-metrics-large") {
                            val density = androidx.compose.ui.platform.LocalDensity.current
                            CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides
                                androidx.compose.ui.unit.Density(density.density, 1.3f)) {
                                RoundList(wearText("Órás mérések")) {
                                    centerItem { WearMetricCard(wearText("Aktív mérési idő"), "125 s") }
                                    centerItem { WearMetricCard(wearText("Távolság"), "235 m") }
                                }
                            }
                        } else WearZoneControl(remember { mutableStateOf("") }, null)
                    }
                }
            }
            return
        }
        val home = remember { WearVisualPreviewFixtures.home() }
        val fixture = remember { WearVisualPreviewFixtures.state(stateId, home) }
        CompositionLocalProvider(LocalContext provides previewContext) {
            Box(Modifier.fillMaxSize()) {
                TrainPilotWearApp(
                    workout = remember { mutableStateOf(fixture.workout) },
                    home = remember { mutableStateOf(home) },
                    closure = remember { mutableStateOf<WearClosure?>(null) },
                    restRemaining = remember { mutableStateOf(0) },
                    onStart = { _, _ -> }, onStartQuick = {}, onAddQuick = {}, onChange = { _, _ -> },
                    onComplete = {}, onPrevious = {}, onNext = {}, onSelectExercise = {}, onSkipRest = {},
                    onFinish = {}, onDiscard = {}, onResumeWorkout = {}, onRetry = {}, onDismissClosure = {},
                    onOpenPhone = {}, onRefreshJournal = {},
                    // No heart-rate sample: the UI must show its start/"no signal" state, never 0.
                    health = remember { mutableStateOf(fixture.health) },
                    measuring = remember { mutableStateOf(false) },
                    gpsEnabled = remember { mutableStateOf(false) },
                    requestedRoute = remember { mutableStateOf<String?>(null) }, onRouteConsumed = {},
                    onEnableHealth = {}, onDisableHealth = {}, onToggleGps = {},
                    phoneConnected = remember { mutableStateOf(true) },
                    batteryLevel = remember { mutableStateOf<Int?>(null) },
                    onRequestOwnership193 = {}, onRetryOwnership193 = {},
                    initialRoute = fixture.route, onStartGpsRoute193 = {},
                    onRestAdjust367 = { _, _ -> }, onPauseWorkout367 = {},
                )
                val workout = fixture.workout
                if (fixture.overlay && workout != null) PreviewControlOverlay(workout, home)
            }
        }
    }
}

/**
 * The touch-revealed overlay over the workout page. Arguments follow WorkoutPager
 * (WearWorkoutScreens.kt: canControlWatch/canControlPhone/pauseAction/phoneControl) for this fixture.
 */
@Composable
private fun PreviewControlOverlay(workout: WearWorkout, home: WatchHomeSnapshot) {
    val theme = remember(home.theme) { home.theme.forWatch() }
    val protocol = home.controlProtocol367
    val blocked = WearUndo188.blocked(workout) || WearOwnership193.pending(workout) || workout.controlIntent367 != null
    val canControlWatch = protocol >= 1 && workout.timerOwner == "watch"
    val canControlPhone = protocol >= 2 && workout.timerOwner == "phone" && workout.nativeExecutionProtocol == 2 && workout.generation > 0
    val pause: (() -> Unit)? = if ((canControlWatch || canControlPhone) && wearPauseTarget367(workout) != null && !blocked) ({}) else null
    val phone: (() -> Unit)? = if (workout.timerOwner == "phone" && !blocked) ({}) else null
    val handover = wearHandoverAction(workout)
    CompositionLocalProvider(LocalWearHomeTheme provides theme) {
        MaterialTheme(colorScheme = theme.materialColors(MaterialTheme.colorScheme)) {
            WearWorkoutControlOverlay(
                workout = workout, timerPause = null, workoutPause = pause, onPhoneControl = phone,
                onPrevious = {}, onNext = {}, onFinish = {}, onDiscard = {}, onMore = {}, onDismiss = {},
                handover = handover, handoverEnabled = wearHandoverEnabled(handover, true, true), onHandover = {},
            )
        }
    }
}
