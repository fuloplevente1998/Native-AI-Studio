package com.repforge.app

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class WatchOutdoorReturnTest {
    private val set = JSONObject().put("setId", "set-1").put("done", false).put("reps", "250")
    private val exercise = JSONObject().put("id", "walking").put("measurementType", "distance")
        .put("repUnit", "mp").put("sets", JSONArray().put(set))
    private val frame = JSONObject().put("workoutId", "walk").put("timerOwner", "phone")
        .put("active", true).put("ownershipProtocol193", 1).put("quickWorkout", true)
        .put("ownerEpoch193", 1).put("generation", 5).put("nativeEditorProjection", 1)
        .put("handoff193", JSONObject().put("id", "ack").put("epoch", 1).put("state", "committed")
            .put("source", "watch").put("target", "phone"))
        .put("ownershipImport193", JSONObject().put("id", "ack").put("epoch", 1).put("state", "installed"))
        .put("exercises", JSONArray().put(exercise))
    private val journal = JSONObject().put("stage", "installed").put("snapshot", JSONObject(frame.toString()))
        .put("request", JSONObject().put("id", "ack").put("workoutId", "walk"))
    private fun segment(start: Long) = JSONObject().put("ownerEpoch193", 0).put("points", JSONArray()
        .put(JSONObject().put("elapsedMillis", start)).put(JSONObject().put("elapsedMillis", start + 5000)))
    private val route = JSONObject().put("key", com.repforge.shared.GpsRoutePacket193.key("walk", "set-1"))
        .put("source", "watch_gps").put("pointCount", 4).put("distanceMeters", 15.5)
        .put("segments", JSONArray().put(segment(1000)).put(segment(90000)))

    @Test fun returnedWalkUsesRecordedSegmentsWithoutBridgingGapOrUsingRepetitionValue() {
        val measurement = requireNotNull(WatchOutdoorReturn.measure(frame, journal, route))
        measurement.applyTo(frame)
        assertTrue(set.getBoolean("done"))
        assertEquals("10", set.getString("reps"))
        assertEquals(15.5, set.getDouble("distanceMeters"), 0.001)
        assertEquals(route.getString("key"), set.getString("gpsRouteKey193"))
    }

    @Test fun unrelatedExerciseOrMixedWorkoutKeepsNormalScreen() {
        exercise.put("id", "treadmill")
        assertNull(WatchOutdoorReturn.target(frame))
        exercise.put("id", "walking")
        frame.getJSONArray("exercises").put(JSONObject())
        assertNull(WatchOutdoorReturn.target(frame))
    }

    @Test fun unconfirmedTransferWrongRouteOrNoFixCannotUnlockSave() {
        assertNull(WatchOutdoorReturn.measure(frame, journal, JSONObject()))
        assertNull(WatchOutdoorReturn.measure(frame, journal, JSONObject(route.toString()).put("key", "other")))
        assertNull(WatchOutdoorReturn.measure(frame, journal, JSONObject(route.toString()).put("segments", JSONArray())))
        assertNull(WatchOutdoorReturn.measure(frame, journal.put("stage", "offered"), route))
        assertFalse(set.getBoolean("done"))
    }

    @Test fun retryCannotOverwriteDifferentGenerationOrManualDistance() {
        val m = requireNotNull(WatchOutdoorReturn.measure(frame, journal, route))
        set.put("distanceSource", "manual").put("distanceMeters", 200.0)
        m.applyTo(frame)
        assertEquals(200.0, set.getDouble("distanceMeters"), 0.0)
        assertTrue(runCatching { m.applyTo(frame.put("generation", 6)) }.isFailure)
    }

    @Test fun phoneContinuationUsesSeparateRouteAndNeverDoubleCountsOnRetry() {
        val m = requireNotNull(WatchOutdoorReturn.measure(frame, journal, route))
        val t = m.target
        val b = JSONObject().put("continuedRoute", t.key).put("key", "phone-segment")
            .put("workoutId", t.workout).put("ownerEpoch193", t.epoch).put("generation", m.generation)
            .put("exerciseId", t.exercise).put("setId", t.set).put("id", "current")
            .put("baseMeters", 4.0).put("baseSeconds", 3)
            .put("capture", JSONObject().put("distanceMeters", 20.0).put("elapsedSeconds", 15).put("routeSavedPoints", 5))
        frame.put(NativeGpsMeasurement.FIELD, b)
        val stale = JSONObject().put("measurementId", "old").put("key", "phone-segment").put("distanceMeters", 500.0)
        assertEquals(24.0, WatchOutdoorReturn.phonePart(frame, stale)!!.meters, 0.001)
        repeat(2) { m.applyTo(frame) }
        assertEquals("28", set.getString("reps"))
        assertEquals(39.5, set.getDouble("distanceMeters"), 0.001)
        assertEquals("phone-segment", set.getString("gpsRouteKey163"))
        assertEquals(t.key, set.getString("gpsRouteKey193"))
        b.put("ownerEpoch193", t.epoch - 1)
        assertNull(WatchOutdoorReturn.phonePart(frame))
    }
}
