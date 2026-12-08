package com.example

import com.repforge.app.WatchHandover510
import com.repforge.app.WearWorkoutHandoff
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** #510: a telefon megmondja, miért nem válaszol az óra pillanatkép-kérésére (csak okkódok). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34])
class WatchHandoverTrace510Test {
    private fun workout(revision: Long = 5L) = JSONObject().put("active", true).put("workoutId", "w1").put("revision", revision)
    private fun request(sentAt: Long = 100_000L, min: Long = 3L, id: String = "w1") =
        JSONObject().put("workoutId", id).put("minimumRevision", min).put("sentAt", sentAt)

    @Test fun rejectionNamesTheFirstFailingCondition() {
        val now = 101_000L
        assertNull(WearWorkoutHandoff.rejection(workout(), request(), now))
        assertEquals("noPhoneWorkout", WearWorkoutHandoff.rejection(null, request(), now))
        assertEquals("badRequest", WearWorkoutHandoff.rejection(workout(), null, now))
        assertEquals("workoutNotActive", WearWorkoutHandoff.rejection(workout().put("active", false), request(), now))
        assertEquals("closing", WearWorkoutHandoff.rejection(workout().put("finalizationPending", true), request(), now))
        assertEquals("otherWorkout", WearWorkoutHandoff.rejection(workout(), request(id = "w2"), now))
        assertEquals("phoneRevisionOlder", WearWorkoutHandoff.rejection(workout(2L), request(min = 3L), now))
        assertEquals("expiredOrClockBehind", WearWorkoutHandoff.rejection(workout(), request(sentAt = 100_000L), 120_000L))
        assertEquals("clockAhead", WearWorkoutHandoff.rejection(workout(), request(sentAt = 130_000L), 100_000L))
        assertEquals("badRequest", WearWorkoutHandoff.rejection(workout(), request(min = 0L), now))
    }

    @Test fun responseKeepsTheOriginalContract() {
        val now = 101_000L
        val current = workout()
        assertSame(current, WearWorkoutHandoff.response(current, request(), now))
        assertNull(WearWorkoutHandoff.response(current, request(id = "x"), now))
        assertNull(WearWorkoutHandoff.response(null, request(), now))
    }

    @Test fun traceBelongsOnlyToTheCallersOwnAttempt() {
        val seen = WatchHandover510.RequestTrace("rejected expiredOrClockBehind", 50_000L)
        assertEquals(seen.outcome, WatchHandover510.requestTraceSince(seen, 40_000L, 60_000L))
        assertNull(WatchHandover510.requestTraceSince(seen, 51_000L, 60_000L))
        assertNull(WatchHandover510.requestTraceSince(null, 0L, 60_000L))
    }
}
