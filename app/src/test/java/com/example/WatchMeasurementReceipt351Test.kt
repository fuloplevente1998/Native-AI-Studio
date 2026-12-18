package com.example

import com.repforge.app.PhoneMeasurementReconnect351
import com.repforge.shared.WearMeasurementRequest351
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34])
class WatchMeasurementReceipt351Test {
    private fun receipt()=JSONObject().put("workoutId","w").put("sourceNode351","watch")
        .put("ownerEpoch351",3).put("updatedAt",100000).put("state","active")

    @Test fun receiptRequiresCurrentNodeEpochAndFreshness() {
        val value=receipt()
        assertNotNull(PhoneMeasurementReconnect351.freshReceipt(value,"w",3,"watch",101000))
        assertNull(PhoneMeasurementReconnect351.freshReceipt(value,"old",3,"watch",101000))
        assertNull(PhoneMeasurementReconnect351.freshReceipt(value,"w",4,"watch",101000))
        assertNull(PhoneMeasurementReconnect351.freshReceipt(value,"w",3,"other",101000))
        assertNull(PhoneMeasurementReconnect351.freshReceipt(value,"w",3,null,101000))
        assertNull(PhoneMeasurementReconnect351.freshReceipt(value,"w",3,"watch",146000))
        assertNull(PhoneMeasurementReconnect351.freshReceipt(value,"w",3,"watch",94000))
    }

    @Test fun startRequestStaysFreshForAMinuteNotFifteenSeconds() {
        // FIXES 209 (#600): a request reaching a slowly waking watch was dropped as expired at 15 s.
        val request = WearMeasurementRequest351("w", 42, 3, 100_000L)
        assertTrue(request.fresh(100_000L))
        assertTrue(request.fresh(100_000L + 45_000L))
        assertTrue(request.fresh(100_000L + 60_000L))
        assertFalse(request.fresh(100_000L + 60_001L))
        assertTrue(request.fresh(100_000L - 2_000L))
        assertFalse(request.fresh(100_000L - 2_001L))
        assertTrue(request.matches("w", 42, 3, 100_000L + 30_000L))
        assertFalse(request.matches("w", 42, 3, 100_000L + 61_000L))
    }

    @Test fun reconnectRequestCannotStartClosedPausedOrWatchOwnedWorkout() {
        fun frame()=JSONObject().put("workoutId","w").put("active",true).put("revision",42)
            .put("ownerEpoch193",3).put("timerOwner","phone")
        assertNotNull(WearMeasurementRequest351.fromFrame(frame(),100000))
        assertNull(WearMeasurementRequest351.fromFrame(frame().put("active",false),100000))
        assertNull(WearMeasurementRequest351.fromFrame(frame().put("workoutPaused",true),100000))
        assertNull(WearMeasurementRequest351.fromFrame(frame().put("finalizationPending",true),100000))
        assertNull(WearMeasurementRequest351.fromFrame(frame().put("discardPending",true),100000))
        assertNull(WearMeasurementRequest351.fromFrame(frame().put("timerOwner","watch"),100000))
    }
}
