package com.repforge.app.wear

/**
 * #510: device diagnostics for measurement resume and handover. Reason codes only: never a
 * workout ID, node ID, health value or free text from a payload (logcat tag "TrainPilot510").
 */
internal object WearDiagnostics510 {
    private const val TAG = "TrainPilot510"
    /** Az utolsó átadási kérés/válasz okkódja (a felhasználói hibaüzenetben látszik, adat nélkül). */
    @Volatile var lastHandoff: String = ""
        private set

    /** Number of snapshot refusals in this process (a save without a new one is an installed state). */
    @Volatile var refusals: Long = 0L
        private set

    /** #510: an installed phone snapshot makes an earlier refusal reason stale; other reasons stay. */
    @Synchronized fun snapshotInstalled() { if (lastHandoff.startsWith("snapshotRefused")) lastHandoff = "snapshotOk" }

    fun log(event: String, vararg reasons: String) {
        val line = (listOf(event) + reasons).joinToString(" ")
        if (event == "snapshotRefused") refusals++
        // A successful request is no failure reason: it never hides an earlier snapshot refusal.
        if (event.startsWith("handoff")) {
            if (!(reasons.firstOrNull() == "sent" && lastHandoff.startsWith("snapshotRefused")))
                lastHandoff = line.removePrefix("handoff").trim()
        } else if (event == "snapshotRefused") lastHandoff = line
        runCatching { android.util.Log.i(TAG, line) }
    }
}

/** #510: what a phone request may do while the store already names a recording. */
internal enum class WearActiveRecordingAction { NONE, REFRESH, RECOVER, SKIP }

/**
 * The stored "active" flag survives process death, the running service does not. A flag for this
 * workout without a live service in this process is a dead recorder: recover it through the
 * existing service recovery path (it adopts only this app's own exercise) instead of only
 * broadcasting to a receiver that no longer exists.
 */
internal fun wearActiveRecordingAction(storedActive: String, liveRecording: String, workoutId: String): WearActiveRecordingAction =
    when {
        storedActive.isBlank() -> WearActiveRecordingAction.NONE
        storedActive != workoutId -> WearActiveRecordingAction.SKIP
        liveRecording == workoutId -> WearActiveRecordingAction.REFRESH
        else -> WearActiveRecordingAction.RECOVER
    }
