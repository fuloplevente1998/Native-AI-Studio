package com.repforge.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import com.example.ui.theme.TrainPilotPalette
import com.repforge.app.data.store.TrainPilotSettingsStore
import com.repforge.app.data.store.TrainPilotUserSettings
import com.repforge.app.ui.theme.NativeThemeTokens
import com.repforge.shared.WorkoutOwnership193
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.io.IOException

class WorkoutHomeWidget : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == REST_DEADLINE) refresh(context) else super.onReceive(context, intent)
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        refresh(context)
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, newOptions: Bundle) {
        refresh(context)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        WorkoutWidgetUpdates.refresh(context.applicationContext)
    }

    override fun onDisabled(context: Context) {
        WorkoutWidgetUpdates.refresh(context.applicationContext)
    }

    private fun refresh(context: Context) {
        val pending = goAsync()
        val app = context.applicationContext
        WorkoutWidgetUpdates.refresh(app) { pending?.finish() }
    }

    internal companion object {
        const val REST_DEADLINE = "com.repforge.app.action.WIDGET_REST_DEADLINE"
        const val OPEN_WORKOUT = "com.repforge.app.action.OPEN_WORKOUT_WIDGET"
    }
}

internal enum class WorkoutWidgetSize {
    COMPACT, WIDE, LARGE, TALL;

    companion object {
        fun from(widthDp: Int, heightDp: Int, fontScale: Float): WorkoutWidgetSize {
            val scale = fontScale.coerceAtLeast(1f)
            return when {
                // A Samsung 3x2 widget is often tall but narrower than a wide 4x2 widget.
                widthDp >= 150 * scale && heightDp >= 144 * scale -> TALL
                widthDp >= 246 * scale && heightDp >= 104 * scale -> LARGE
                widthDp >= 166 * scale && heightDp >= 116 * scale -> LARGE
                widthDp >= 166 * scale && heightDp >= 51 * scale -> WIDE
                else -> COMPACT
            }
        }
    }
}

internal object WorkoutWidgetUpdates {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val layoutRevision = MutableStateFlow(0L)
    private val appliedRevision = MutableStateFlow(0L)
    private var observer: Job? = null
    private var scheduledRestDeadline: Long? = null

    private fun scheduleRestCleanup(context: Context, deadline: Long?) {
        if (deadline != null && scheduledRestDeadline == deadline) return
        scheduledRestDeadline = deadline
        val alarm = context.getSystemService(AlarmManager::class.java)
        val intent = Intent(context, WorkoutHomeWidget::class.java).setAction(WorkoutHomeWidget.REST_DEADLINE)
        val callback = PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
        if (deadline == null) alarm.cancel(callback)
        // Best-effort fallback if the process dies. During a normal workout the live service
        // and the in-process deadline keep the displayed countdown in sync.
        else alarm.set(AlarmManager.ELAPSED_REALTIME, deadline, callback)
    }

    fun refresh(context: Context, afterRefresh: (() -> Unit)? = null) {
        scope.launch {
            try {
                val app = context.applicationContext
                val manager = AppWidgetManager.getInstance(app)
                val provider = ComponentName(app, WorkoutHomeWidget::class.java)
                if (manager.getAppWidgetIds(provider).isEmpty()) {
                    observer?.cancel()
                    observer = null
                    scheduleRestCleanup(app, null)
                    return@launch
                }
                val revision = layoutRevision.value + 1L
                layoutRevision.value = revision
                if (observer?.isActive != true) observer = launchObserver(app, manager, provider)
                if (afterRefresh != null) withTimeoutOrNull(5_000L) { appliedRevision.first { it >= revision } }
            } finally {
                afterRefresh?.invoke()
            }
        }
    }

    private data class Appearance(val palette: TrainPilotPalette, val language: String)
    private data class Snapshot(
        val workout: JSONObject?,
        val timer: WorkoutWidgetSession?,
        val appearance: Appearance,
        val revision: Long
    )

    private fun launchObserver(context: Context, manager: AppWidgetManager, provider: ComponentName): Job = scope.launch {
        // A launcher broadcast can start the process when no Activity or timer is running.
        ActiveWorkoutStore.current(context)
        val appearance = TrainPilotSettingsStore(context).settingsFlow.catch { error ->
            if (error !is IOException) throw error
            Log.w("WorkoutHomeWidget", "Unable to read widget appearance", error)
            emit(TrainPilotUserSettings())
        }.map { Appearance(it.resolvedThemePalette(), it.language) }.distinctUntilChanged()
        // Stopwatch checkpoints and set edits don't necessarily change either widget clock.
        val workout = ActiveWorkoutStore.snapshotFlow.distinctUntilChangedBy { frame ->
            frame?.let {
                listOf(it.optString("workoutId"), it.optLong("generation"), it.optBoolean("active"),
                    it.optString("timerOwner", "phone"), it.optBoolean("workoutPaused"),
                    it.optString("started"), it.optJSONArray("activeIntervals")?.toString(),
                    it.optLong("restEndAt"), it.optLong("pausedRestMillis"),
                    it.optBoolean("discardPending"), it.optBoolean("finalizationPending"),
                    WorkoutOwnership193.pending(it), NativePhoneReturnInstallation.requiresInstallation(it))
            }
        }
        combine(workout, IntervalTimerService.widgetSession, appearance, layoutRevision, ::Snapshot)
            .collectLatest { snapshot ->
                val frame = snapshot.workout?.takeUnless { NativeDataReplacement.blocked(context) }
                val nowRealtime = SystemClock.elapsedRealtime()
                val state = WorkoutWidgetState.read(frame, snapshot.timer, System.currentTimeMillis(), nowRealtime)

                fun show(state: WorkoutWidgetState) {
                    val config = context.resources.configuration
                    for (id in manager.getAppWidgetIds(provider)) {
                        val options = manager.getAppWidgetOptions(id)
                        val size = WorkoutWidgetSize.from(options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH),
                            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT), config.fontScale)
                        manager.updateAppWidget(id, WorkoutWidgetViews.create(
                            context, state, size, snapshot.appearance.palette, snapshot.appearance.language
                        ))
                    }
                }

                show(state)
                appliedRevision.value = snapshot.revision
                val rest = state.rest as? WidgetCounter.Running
                scheduleRestCleanup(context, rest?.baseRealtimeMs)
                if (rest != null) {
                    // Chronometer counts in the launcher. This single deadline replaces it at zero.
                    delay((rest.baseRealtimeMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L))
                    show(state.copy(rest = null))
                    scheduleRestCleanup(context, null)
                }
            }
    }
}

internal object WorkoutWidgetViews {
    fun create(context: Context, state: WorkoutWidgetState, size: WorkoutWidgetSize, palette: TrainPilotPalette, language: String): RemoteViews {
        // Match the selected theme's page background, not its translucent card layer.
        val background = palette.background.compositeOver(Color.Black)
        fun foreground(color: Color, ratio: Float): Int {
            val paint = color.compositeOver(background)
            val end = NativeThemeTokens.onFill(background)
            for (step in 0..20) {
                val candidate = lerp(paint, end, step / 20f)
                if (NativeThemeTokens.contrast(candidate, background) >= ratio) return candidate.toArgb()
            }
            return end.toArgb()
        }
        fun text(hu: String, en: String, de: String, ro: String) = DistanceTrackingService.text(language, hu, en, de, ro)
        val tall = size == WorkoutWidgetSize.TALL
        val expanded = tall || size == WorkoutWidgetSize.LARGE
        val panel = RemoteViews(context.packageName,
            if (tall) R.layout.workout_home_widget_tall else R.layout.workout_home_widget)
        val mainText = foreground(palette.textPrimary, 4.5f)
        val secondary = foreground(palette.textSecondary, 4.5f)
        val accent = foreground(palette.primary, 4.5f)
        panel.setInt(R.id.widget_border, "setColorFilter", foreground(palette.cardBorder, 3f))
        panel.setInt(R.id.widget_panel, "setColorFilter", background.toArgb())
        val hasCounters = state.elapsed != null || state.rest != null
        val showAction = !hasCounters || expanded
        val showIcon = expanded && !state.hasWorkout && !hasCounters
        panel.setViewVisibility(R.id.widget_icon, if (showIcon) View.VISIBLE else View.GONE)
        panel.setInt(R.id.widget_icon, "setColorFilter", accent)
        panel.setInt(R.id.widget_action_background, "setColorFilter", accent)
        // The layout reserves a bounded button height independently of its tinted backdrop.
        panel.setViewVisibility(R.id.widget_action_container, if (showAction) View.VISIBLE else View.GONE)
        val actionTextColor = NativeThemeTokens.onFill(Color(accent)).toArgb()
        val header = when {
            state.paused -> text("Szünetel", "Paused", "Pausiert", "În pauză")
            hasCounters || state.hasWorkout -> text("Edzés", "Workout", "Training", "Antrenament")
            else -> "TrainPilot"
        }
        val action = if (state.hasWorkout) {
            text("Edzés megnyitása", "Open workout", "Training öffnen", "Deschide antrenamentul")
        } else {
            text("Edzés indítása", "Start workout", "Training starten", "Începe antrenamentul")
        }
        panel.setTextViewText(R.id.widget_header, header)
        panel.setTextColor(R.id.widget_header, if (showIcon) mainText else accent)
        panel.setViewVisibility(R.id.widget_header, if (expanded || state.paused) View.VISIBLE else View.GONE)
        panel.setViewVisibility(R.id.widget_counters, if (hasCounters) View.VISIBLE else View.GONE)
        panel.setViewVisibility(R.id.widget_action, if (showAction) View.VISIBLE else View.GONE)
        panel.setTextViewText(R.id.widget_action, if (size == WorkoutWidgetSize.COMPACT) action else "$action  ›")
        panel.setTextColor(R.id.widget_action, actionTextColor)
        val headerSp = when (size) {
            WorkoutWidgetSize.COMPACT -> 11f
            WorkoutWidgetSize.WIDE -> 12f
            WorkoutWidgetSize.LARGE -> 16f
            WorkoutWidgetSize.TALL -> if (showIcon) 20f else 14f
        }
        val actionSp = when (size) {
            WorkoutWidgetSize.COMPACT -> 12f
            WorkoutWidgetSize.WIDE -> 14f
            WorkoutWidgetSize.LARGE -> 15f
            WorkoutWidgetSize.TALL -> if (hasCounters) 12f else 15f
        }
        panel.setTextViewTextSize(R.id.widget_header, android.util.TypedValue.COMPLEX_UNIT_SP, headerSp)
        panel.setTextViewTextSize(R.id.widget_action, android.util.TypedValue.COMPLEX_UNIT_SP, actionSp)
        panel.setTextViewText(R.id.widget_elapsed_label, text("Edzésidő", "Elapsed", "Dauer", "Durată"))
        panel.setTextViewText(R.id.widget_rest_label, text("Pihenő", "Rest", "Pause", "Odihnă"))
        panel.setTextColor(R.id.widget_elapsed_label, secondary)
        panel.setTextColor(R.id.widget_rest_label, secondary)

        fun timer(liveId: Int, staticId: Int, value: WidgetCounter?, color: Int, countdown: Boolean) {
            val base = (value as? WidgetCounter.Running)?.baseRealtimeMs
            panel.setChronometerCountDown(liveId, countdown)
            panel.setChronometer(liveId, base ?: 0L, null, base != null)
            panel.setViewVisibility(liveId, if (base != null) View.VISIBLE else View.GONE)
            panel.setViewVisibility(staticId, if (base == null) View.VISIBLE else View.GONE)
            panel.setTextColor(liveId, color)
            panel.setTextColor(staticId, color)
            val digitsSp = when (size) {
                WorkoutWidgetSize.COMPACT -> 14f
                WorkoutWidgetSize.WIDE -> 18f
                WorkoutWidgetSize.LARGE -> 25f
                WorkoutWidgetSize.TALL -> if (countdown) 19f else 27f
            }
            panel.setTextViewTextSize(liveId, android.util.TypedValue.COMPLEX_UNIT_SP, digitsSp)
            panel.setTextViewTextSize(staticId, android.util.TypedValue.COMPLEX_UNIT_SP, digitsSp)
            panel.setTextViewText(staticId, (value as? WidgetCounter.Frozen)?.let {
                StudioWorkoutSessionPresentation.durationLabel(it.seconds)
            } ?: "—")
        }
        timer(R.id.widget_elapsed, R.id.widget_elapsed_static, state.elapsed, mainText, countdown = false)
        timer(R.id.widget_rest, R.id.widget_rest_static, state.rest, accent, countdown = true)

        val intent = Intent(context, MainActivity::class.java).setAction(WorkoutHomeWidget.OPEN_WORKOUT)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        panel.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(
            context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        ))
        return panel
    }
}
