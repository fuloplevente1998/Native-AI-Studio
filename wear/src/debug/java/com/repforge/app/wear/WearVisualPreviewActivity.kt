package com.repforge.app.wear

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.wear.compose.material3.MaterialTheme

/**
 * Debug-only host for wear visual previews (emulator screenshots and the Robolectric fallback).
 * It renders the real [TrainPilotWearApp] with [WearVisualPreviewFixtures]; every callback is a no-op.
 *
 * The composition's lifecycle stops at STARTED (never RESUMED), so the real daily-health code does not
 * register or clear Health Services listeners, and [WearVisualPreviewContext] keeps preferences in memory.
 */
class WearVisualPreviewActivity : ComponentActivity() {
    private val previewLifecycle = object : LifecycleOwner {
        val registry = LifecycleRegistry(this)
        override val lifecycle: Lifecycle get() = registry
    }
    private val state = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        previewLifecycle.registry.currentState = Lifecycle.State.STARTED
        val previewContext = WearVisualPreviewContext(this)
        val view = ComposeView(this)
        view.setViewTreeLifecycleOwner(previewLifecycle)
        view.setContent { state.value?.let { WearVisualPreviewScreen(it, previewContext) } }
        setContentView(view)
    }

    /** Shows one of [WEAR_VISUAL_PREVIEW_STATES]; call on the main thread. */
    fun show(stateId: String) {
        require(stateId in WEAR_VISUAL_PREVIEW_STATES) { "Unknown wear preview state: $stateId" }
        state.value = stateId
    }

    override fun onDestroy() {
        previewLifecycle.registry.currentState = Lifecycle.State.DESTROYED
        super.onDestroy()
    }
}

@Composable
internal fun WearVisualPreviewScreen(stateId: String, previewContext: WearVisualPreviewContext) {
    // key: a new state never inherits the previous state's saveable route or overlay timers.
    key(stateId) {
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
                    // No measurement payload: the UI must show its "missing" state, never 0.
                    health = remember { mutableStateOf<org.json.JSONObject?>(null) },
                    measuring = remember { mutableStateOf(false) },
                    gpsEnabled = remember { mutableStateOf(false) },
                    requestedRoute = remember { mutableStateOf<String?>(null) }, onRouteConsumed = {},
                    onEnableHealth = {}, onDisableHealth = {}, onToggleGps = {},
                    phoneConnected = remember { mutableStateOf(true) },
                    batteryLevel = remember { mutableStateOf<Int?>(null) },
                    onRequestOwnership193 = {}, onRetryOwnership193 = {},
                    initialRoute = fixture.route,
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
