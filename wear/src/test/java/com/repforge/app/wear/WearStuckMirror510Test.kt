package com.repforge.app.wear

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.repforge.shared.WearMeasurementRequest351
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog

/**
 * #510: a left-behind phone-owned mirror (pause, app close, discard) must not block a later-started
 * phone workout, even when the phone's revision is not higher. Watch-owned, pending, intent,
 * outbox, closed-ID and inactive cases stay protected (2809), and silent refusals carry a reason.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WearStuckMirror510Test {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private val oldStart = "2026-12-08T08:00:00Z"
    private val newStart = "2026-12-08T09:00:00Z"

    @Before fun clear() {
        for (prefs in listOf("trainpilot_wear_snapshot", "trainpilot_wear_outbox", "trainpilot_wear_closure"))
            context.getSharedPreferences(prefs, Context.MODE_PRIVATE).edit().clear().commit()
        context.noBackupFilesDir.listFiles()?.filter { it.name.startsWith("ownership193") }?.forEach { it.delete() }
        ShadowLog.reset()
    }

    private fun workout(id: String, revision: Long, started: String = oldStart, owner: String = "phone",
                        epoch: Long = 0L, protocol: Int = 1) =
        WearWorkout(revision, "p", "Plan", "d", "", started, id, 0, 60, 0,
            listOf(WearExercise("press", "Press", "weight", "ism.", "reps",
                listOf(WearSet(1, "10", "40", false, 0, 0, 0.0, "$id-set-1")))),
            localSequence = 5, timerOwner = owner, ownershipProtocol193 = protocol, ownerEpoch193 = epoch)

    /** The phone's new active snapshot: phone-owned, no transfer epoch, saved after its start. */
    private fun newPhoneWorkout(id: String = "new-phone", revision: Long = 12, started: String = newStart,
                                syncedAt: Long? = java.time.Instant.parse(started).toEpochMilli() + 5_000L, epoch: Long = 0L) =
        WorkoutSnapshotStore.encode(workout(id, revision, started, epoch = epoch))
            .apply { if (syncedAt != null) put("syncedAt", syncedAt) }.toString()

    private fun assertOldKept(id: String = "old-mirror") {
        assertEquals(id, WorkoutSnapshotStore.load(context)?.workoutId)
        assertFalse(WearClosureStore.isClosed(context, id))
    }

    // (a) the stuck mirror is replaced and tombstoned, with or without a transfer epoch on it.

    @Test fun laterStartedPhoneWorkoutReplacesAStuckMirrorWithoutAHigherRevision() {
        for (epoch in listOf(0L, 2L)) {
            clear()
            WorkoutSnapshotStore.saveWorkout(context, workout("old-mirror", 30, epoch = epoch))
            val installed = WorkoutSnapshotStore.save(context, newPhoneWorkout())
            assertEquals("new-phone", installed?.workoutId)
            assertEquals("new-phone", WorkoutSnapshotStore.load(context)?.workoutId)
            assertTrue(WearClosureStore.isClosed(context, "old-mirror"))
            assertTrue(WearClosureStore.closedWhy(context, "old-mirror").startsWith("mirrorSuperseded "))
            // A late replay of the old mirror never comes back.
            assertEquals("new-phone", WorkoutSnapshotStore.save(context,
                WorkoutSnapshotStore.encode(workout("old-mirror", 11, epoch = epoch)).toString())?.workoutId)
            assertEquals("new-phone", WorkoutSnapshotStore.load(context)?.workoutId)
        }
    }

    // (b) nothing is replaced when the watch holds its own or unfinished state, or the phone state is not provably newer.

    @Test fun watchOwnedPendingOrIntentMirrorsAreNeverReplaced() {
        val guarded = listOf(
            workout("old-mirror", 30, owner = "watch", epoch = 1),
            workout("old-mirror", 30, epoch = 2).copy(handoff193 = JSONObject().put("state", "requested").toString()),
            workout("old-mirror", 30).copy(controlIntent367 = JSONObject().put("commandId", "c-1").toString()),
            workout("old-mirror", 30).copy(resumeIntent193 = JSONObject().put("commandId", "r-1").toString()))
        for (current in guarded) {
            clear()
            WorkoutSnapshotStore.saveWorkout(context, current)
            WorkoutSnapshotStore.save(context, newPhoneWorkout())
            assertOldKept()
        }
    }

    @Test fun aPendingOutboxCommandKeepsTheMirror() {
        WorkoutSnapshotStore.saveWorkout(context, workout("old-mirror", 30))
        context.getSharedPreferences("trainpilot_wear_outbox", Context.MODE_PRIVATE).edit().putString("pending",
            JSONArray().put(JSONObject().put("workoutId", "old-mirror").put("action", "completeSet").put("sequence", 6)).toString()).commit()
        WorkoutSnapshotStore.save(context, newPhoneWorkout())
        assertOldKept()
    }

    @Test fun closedNewIdInactiveOrNotProvablyNewerStatesKeepTheMirror() {
        val cases = listOf<() -> String>(
            { WearClosureStore.rememberClosed193(context, "new-phone", "phoneDiscard"); newPhoneWorkout() },
            { JSONObject(newPhoneWorkout()).put("active", false).toString() },
            { newPhoneWorkout(started = "2026-12-08T07:00:00Z") },
            { newPhoneWorkout(started = oldStart) },
            { newPhoneWorkout(syncedAt = null) },
            { newPhoneWorkout(syncedAt = java.time.Instant.parse(newStart).toEpochMilli() - 1L) },
            { newPhoneWorkout(epoch = 3) },
            { JSONObject(newPhoneWorkout()).put("timerOwner", "watch").toString() },
            { JSONObject(newPhoneWorkout()).put("handoff193", JSONObject().put("state", "requested")).toString() })
        for (incoming in cases) {
            clear()
            WorkoutSnapshotStore.saveWorkout(context, workout("old-mirror", 30, epoch = 2))
            WorkoutSnapshotStore.save(context, incoming())
            assertOldKept()
            assertNotEquals("new-phone", WorkoutSnapshotStore.load(context)?.workoutId)
        }
    }

    // (c) silent refusals name their reason; a successful request does not hide it.

    @Test fun refusalReasonIsRecordedAndASuccessfulRequestDoesNotOverwriteIt() {
        WearDiagnostics510.log("handoffRequest", "noPeer")
        assertEquals("Request noPeer", WearDiagnostics510.lastHandoff)
        // A watch-local draft (revision 0, local edits) wins over another workout.
        val draft = WorkoutSnapshotStore.saveWorkout(context, workout("local-draft", 0, owner = "watch", protocol = 0))
        assertEquals(draft.workoutId, WorkoutSnapshotStore.save(context,
            WorkoutSnapshotStore.encode(workout("other", 5, protocol = 0)).toString())?.workoutId)
        assertEquals("snapshotRefused localDraftWins", WearDiagnostics510.lastHandoff)
        WearDiagnostics510.log("handoffRequest", "sent")
        assertEquals("snapshotRefused localDraftWins", WearDiagnostics510.lastHandoff)
        // A later failure still replaces it, and without a refusal a sent request is reported as before.
        WearDiagnostics510.log("handoffRequest", "noPeer")
        WearDiagnostics510.log("handoffRequest", "sent")
        assertEquals("Request sent", WearDiagnostics510.lastHandoff)
    }

    @Test fun inactiveSnapshotOfAnotherWorkoutAgainstAFencedMirrorIsLoggedAndKeepsIt() {
        WorkoutSnapshotStore.saveWorkout(context, workout("old-mirror", 30, epoch = 2))
        val terminal = JSONObject().put("schema", 1).put("active", false).put("workoutId", "other")
            .put("revision", 20).put("ownerEpoch193", 0).put("syncedAt", System.currentTimeMillis()).toString()
        WorkoutSnapshotStore.save(context, terminal)
        assertOldKept()
        assertEquals("snapshotRefused inactiveFenced otherWorkout", WearDiagnostics510.lastHandoff)
        assertTrue(ShadowLog.getLogsForTag("TrainPilot510").any { it.msg == "snapshotRefused inactiveFenced otherWorkout" })
    }

    @Test fun measurementRequestSilentExitsAreLoggedWithAReason() {
        val now = System.currentTimeMillis()
        WearBackgroundMeasurement.receive(context, "phone-node", WearMeasurementRequest351("diag-request", 12, 0, now - 60_000L))
        WearBackgroundMeasurement.receive(context, "phone-node", WearMeasurementRequest351("diag-request", 12, 0, now))
        val lines = ShadowLog.getLogsForTag("TrainPilot510").map { it.msg }
        assertTrue(lines.contains("request expired"))
        assertTrue(lines.contains("request noSnapshot"))
        // Drop the pending request so it cannot leak into another test.
        WearBackgroundMeasurement.snapshot(context, "phone-node", JSONObject().put("active", false)
            .put("workoutId", "diag-request").put("revision", 13).toString())
        assertNull(WorkoutSnapshotStore.load(context))
    }
}
