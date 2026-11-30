package com.repforge.app

import org.json.JSONObject
import java.time.Instant

/** A read-only projection of the service. The launcher uses the same monotonic time base. */
internal data class WorkoutWidgetSession(
    val workoutId: String,
    val generation: Long,
    val intervalControlsRest: Boolean = false,
    val intervalRest: WidgetCounter? = null,
    val manualRestExpired: Boolean = false
)

internal sealed interface WidgetCounter {
    data class Running(val baseRealtimeMs: Long) : WidgetCounter
    data class Frozen(val seconds: Long) : WidgetCounter
}

internal data class WorkoutWidgetState(
    val hasWorkout: Boolean = false,
    val elapsed: WidgetCounter? = null,
    val rest: WidgetCounter? = null,
    val paused: Boolean = false
) {
    companion object {
        fun read(
            frame: JSONObject?,
            session: WorkoutWidgetSession?,
            nowEpochMs: Long,
            nowRealtimeMs: Long
        ): WorkoutWidgetState {
            val active = frame?.takeIf {
                it.optBoolean("active") && it.optString("workoutId").isNotBlank() &&
                    !it.optBoolean("finalizationPending") && !it.optBoolean("discardPending")
            } ?: return WorkoutWidgetState()
            val id = active.optString("workoutId")
            val generation = active.optLong("generation")
            if (WorkoutNotificationClock.matchingFrame(active, id, generation) == null) {
                return WorkoutWidgetState(hasWorkout = true)
            }
            val live = session?.takeIf { it.workoutId == id && it.generation == generation }
            val paused = active.optBoolean("workoutPaused")
            if (live == null && !paused) return WorkoutWidgetState(hasWorkout = true)

            val elapsed = StudioWorkoutSessionPresentation.elapsedMillis(active, Instant.ofEpochMilli(nowEpochMs))
                ?.let { if (paused) WidgetCounter.Frozen(it / 1000L) else WidgetCounter.Running(nowRealtimeMs - it) }
            val remainingMs = if (paused) active.optLong("pausedRestMillis") else active.optLong("restEndAt") - nowEpochMs
            val rest = when {
                paused && remainingMs > 0L -> WidgetCounter.Frozen((remainingMs + 999L) / 1000L)
                live?.intervalControlsRest == true -> live.intervalRest?.takeUnless {
                    it is WidgetCounter.Running && (paused || it.baseRealtimeMs <= nowRealtimeMs)
                }
                remainingMs <= 0L -> null
                else -> WidgetCounter.Running(nowRealtimeMs + remainingMs)
            }
            return WorkoutWidgetState(true, elapsed, rest, paused)
        }
    }
}
