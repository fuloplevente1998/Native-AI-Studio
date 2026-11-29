package com.repforge.app

import com.repforge.shared.WorkoutOwnership193
import org.json.JSONObject
import java.time.Instant

/** Reads the armed workout's existing clocks for the foreground notification. */
internal data class WorkoutNotificationClock(val title: String, val detail: String?) {
    companion object {
        fun matchingFrame(frame: JSONObject?, workoutId: String, generation: Long): JSONObject? = frame?.takeIf {
            workoutId.isNotEmpty() && generation > 0L && it.optBoolean("active") &&
                it.optString("workoutId") == workoutId && it.optLong("generation") == generation &&
                it.optString("timerOwner", "phone") == "phone" &&
                !it.optBoolean("finalizationPending") && !it.optBoolean("discardPending") &&
                !WorkoutOwnership193.pending(it) && !NativePhoneReturnInstallation.requiresInstallation(it)
        }

        fun read(frame: JSONObject, language: String, nowEpochMs: Long, nowRealtimeMs: Long): WorkoutNotificationClock {
            fun text(hu: String, en: String, de: String, ro: String) = DistanceTrackingService.text(language, hu, en, de, ro)
            val workout = text("Edzés", "Workout", "Training", "Antrenament")
            val elapsed = StudioWorkoutSessionPresentation.elapsedSeconds(frame, Instant.ofEpochMilli(nowEpochMs))
            val title = elapsed?.let { "$workout · ${StudioWorkoutSessionPresentation.durationLabel(it)}" } ?: workout
            val paused = frame.optBoolean("workoutPaused")
            val restMs = if (paused) frame.optLong("pausedRestMillis") else frame.optLong("restEndAt") - nowEpochMs
            val rest = if (restMs > 0L) {
                val label = text("Pihenő", "Rest", "Pause", "Odihnă")
                "$label · ${StudioWorkoutSessionPresentation.durationLabel((restMs + 999L) / 1000L)}"
            } else null
            val status = if (paused) text("Szünetel", "Paused", "Pausiert", "În pauză") else null
            val stopwatch = frame.optJSONObject(NativeSetStopwatch.FIELD)?.takeIf { !paused && NativeSetStopwatch.running(it) }
            val setTime = stopwatch?.let {
                val label = text("Sorozat", "Set", "Satz", "Serie")
                "$label · ${StudioWorkoutSessionPresentation.durationLabel(NativeSetStopwatch.elapsed(it, nowRealtimeMs) / 1000L)}"
            }
            val detail = listOfNotNull(status, rest, setTime).joinToString(" · ")
            return WorkoutNotificationClock(title, detail.takeIf(String::isNotEmpty))
        }
    }
}
