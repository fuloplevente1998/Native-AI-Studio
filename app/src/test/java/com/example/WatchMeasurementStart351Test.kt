package com.example

import com.example.ui.viewmodel.watchMeasurementEligible
import com.example.ui.viewmodel.watchMeasurementReply
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WatchMeasurementStart351Test {
    private fun frame() = JSONObject().put("active", true).put("workoutId", "w").put("timerOwner", "phone")
    @Test fun onlyCurrentUnpausedPhoneWorkoutMayRequestRecording() {
        assertTrue(watchMeasurementEligible(frame(), "w"))
        assertFalse(watchMeasurementEligible(frame(), "old"))
        assertFalse(watchMeasurementEligible(frame().put("active", false), "w"))
        assertFalse(watchMeasurementEligible(frame().put("workoutPaused", true), "w"))
        assertFalse(watchMeasurementEligible(frame().put("timerOwner", "watch"), "w"))
        assertFalse(watchMeasurementEligible(null, "w"))
        assertFalse(watchMeasurementEligible(frame().put("finalizationPending",true),"w"))
        assertFalse(watchMeasurementEligible(frame().put("discardPending",true),"w"))
    }
    @Test fun remoteLaunchOrStartingDoesNotConfirmActiveAndOldWorkoutReplyIsIgnored() {
        assertNull(watchMeasurementReply(null, "w"))
        val reply = JSONObject().put("workoutId", "w").put("state", "starting")
        assertEquals("starting", watchMeasurementReply(reply, "w"))
        reply.put("state", "active")
        assertEquals("active", watchMeasurementReply(reply, "w"))
        assertNull(watchMeasurementReply(reply, "old"))
        assertEquals("error", watchMeasurementReply(reply.put("state", "error"), "w"))
        assertNull(watchMeasurementReply(reply.put("state", "unknown"), "w"))
    }

    @Test fun remoteOpenPublishesOnlyTheMatchingPhoneWorkoutAndKeepsItsOwnershipFence() {
        val active = JSONObject().put("active", true).put("workoutId", "w")
            .put("generation", 17).put("revision", 42).put("ownerEpoch193", 2)
            .put("timerOwner", "phone").put("workoutPaused", false)
        fun change(field: String, value: Any) = JSONObject(active.toString()).put(field, value)
        assertTrue(com.repforge.app.wearRemoteStartAllowed(active, "w", handover = false))
        assertFalse(com.repforge.app.wearRemoteStartAllowed(active, "w", handover = true))
        assertTrue(com.repforge.app.wearRemoteStartAllowed(change("workoutPaused", true), "w", handover = true))
        assertFalse(com.repforge.app.wearRemoteStartAllowed(change("finalizationPending", true), "w", handover = false))
        assertFalse(com.repforge.app.wearRemoteStartAllowed(change("discardPending", true), "w", handover = false))
        assertFalse(com.repforge.app.wearRemoteStartAllowed(change("timerOwner", "watch"), "w", handover = false))
        assertFalse(com.repforge.app.wearRemoteStartAllowed(active, "another", handover = false))
        assertTrue(com.repforge.app.sameWearRemoteStartScope(active, change("revision", 43)))
        assertFalse(com.repforge.app.sameWearRemoteStartScope(active, change("revision", 41)))
        assertFalse(com.repforge.app.sameWearRemoteStartScope(active, change("ownerEpoch193", 3)))
        assertFalse(com.repforge.app.sameWearRemoteStartScope(active, change("generation", 18)))
    }

}
