package com.repforge.app.wear

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class WearWorkoutHandoffTest {
    @Test fun directReplyMustBelongToTheCurrentUnexpiredLaunch() {
        val start = WearMeasurementStart("current", 42)
        val data = JSONObject().put("active", true).put("workoutId", "current").put("revision", 42)
        fun reply(request: WearMeasurementStart? = start, now: Long = 1_000,
            snapshot: JSONObject = data, node: String = "phone") =
            wearHandoffReplyMatches(request, 15_000, now, snapshot, "phone", node)

        assertTrue(reply())
        assertTrue(reply(snapshot = JSONObject(data.toString()).put("revision", 43)))
        assertFalse(reply(now = 15_001))
        assertFalse(reply(request = null))
        assertFalse(reply(snapshot = JSONObject(data.toString()).put("workoutId", "previous")))
        assertFalse(reply(snapshot = JSONObject(data.toString()).put("revision", 41)))
        assertFalse(reply(snapshot = JSONObject(data.toString()).put("active", false)))
        assertFalse(reply(node = "other-node"))
        assertFalse(reply(node = ""))
    }
}
