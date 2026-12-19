package com.example

import com.example.ui.components.liveWatchMetrics
import com.repforge.app.PhoneMeasurementReconnect351
import com.repforge.app.PhoneMeasurementReconnect351.Indicator
import com.repforge.app.WatchHandover510
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** #510: the phone's watch-recording indicator and start ACK follow real data and the resumed frame. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34])
class WatchMeasurementResume510Test {
    private fun receipt(state: String, lastSampleAt: Long? = null, updatedAt: Long = 100_000L) =
        JSONObject().put("workoutId","w").put("sourceNode351","watch").put("ownerEpoch351",3)
            .put("updatedAt",updatedAt).put("state",state)
            .put("summary",JSONObject().put("source","wear_health_services").apply {
                lastSampleAt?.let { put("lastSampleAt",it).put("heartRate",120.0) }
            })

    @Test fun activeRecorderWithoutMeasuredValuesIsNotShownAsActive() {
        // Issue 4: Health Services "active" while no sample arrives must not read as a data stream.
        assertEquals(Indicator.AWAITING_DATA, PhoneMeasurementReconnect351.indicator(receipt("active"), false, 0L, 100_000L))
        assertEquals(Indicator.AWAITING_DATA, PhoneMeasurementReconnect351.indicator(
            receipt("active", lastSampleAt = 100_000L - PhoneMeasurementReconnect351.LIVE_DATA_MS - 1), false, 0L, 100_000L))
        assertEquals(Indicator.ACTIVE_DATA, PhoneMeasurementReconnect351.indicator(
            receipt("active", lastSampleAt = 95_000L), false, 0L, 100_000L))
        // A missing value is not zero and a receipt without a summary is no evidence.
        assertFalse(PhoneMeasurementReconnect351.liveData(JSONObject().put("state","active").put("updatedAt",100_000L)))
        assertFalse(PhoneMeasurementReconnect351.liveData(null))
    }

    @Test fun sampleOlderThanTheOldWindowButWithinTheBatchingWindowIsLiveData() {
        // FIXES 209 (#600): with the display off, Health Services may deliver samples 30-75 s apart;
        // the old 30 s window showed a false "waiting for data" while the watch was measuring.
        assertEquals(Indicator.ACTIVE_DATA, PhoneMeasurementReconnect351.indicator(
            receipt("active", lastSampleAt = 100_000L - 60_000L), false, 0L, 100_000L))
        assertEquals(Indicator.ACTIVE_DATA, PhoneMeasurementReconnect351.indicator(
            receipt("active", lastSampleAt = 100_000L - PhoneMeasurementReconnect351.LIVE_DATA_MS), false, 0L, 100_000L))
        assertEquals(Indicator.AWAITING_DATA, PhoneMeasurementReconnect351.indicator(
            receipt("active", lastSampleAt = 100_000L - PhoneMeasurementReconnect351.LIVE_DATA_MS - 1), false, 0L, 100_000L))
    }

    @Test fun delayedReceiptCannotExtendSampleLifetime() {
        fun status(sample: Long, now: Long) = PhoneMeasurementReconnect351.indicator(
            receipt("active", lastSampleAt = sample), false, 0L, now)
        assertEquals(Indicator.AWAITING_DATA, status(26_000L, 144_000L))
        assertEquals(Indicator.ACTIVE_DATA, status(70_000L, 145_000L))
        assertEquals(Indicator.AWAITING_DATA, status(69_999L, 145_000L))
        assertEquals(Indicator.AWAITING_DATA, status(99_000L, 145_001L))
        assertEquals(Indicator.ACTIVE_DATA, status(105_000L, 100_000L))
        assertEquals(Indicator.AWAITING_DATA, status(105_001L, 100_000L))
        assertEquals(Indicator.AWAITING_DATA, status(104_000L, 96_000L))
    }

    @Test fun timestampAloneCannotTurnTheRecordingIndicatorGreen() {
        val packet = receipt("active", lastSampleAt = 98_000L)
        val summary = packet.getJSONObject("summary")
        for (invalid in listOf(JSONObject.NULL, 0, 251, "NaN")) {
            summary.put("heartRate", invalid)
            assertEquals(Indicator.AWAITING_DATA, PhoneMeasurementReconnect351.indicator(packet, false, 0L, 100_000L))
            assertNull(liveWatchMetrics(summary))
        }
    }

    @Test fun absentEnergyIsNotDisplayedAsMeasuredZero() {
        val summary = JSONObject().put("heartRate", 121.5)
        assertEquals(" · ♥ 122 bpm", liveWatchMetrics(summary))
        for (invalid in listOf(JSONObject.NULL, -1, "NaN")) {
            assertEquals(" · ♥ 122 bpm", liveWatchMetrics(summary.put("totalCalories", invalid)))
        }
        assertEquals(" · ♥ 122 bpm · 🔥 0 kcal", liveWatchMetrics(summary.put("totalCalories", 0)))
        assertEquals(" · ♥ 122 bpm · 🔥 19 kcal", liveWatchMetrics(summary.put("totalCalories", 18.9)))
    }

    @Test fun reRequestBudgetIsBoundedWithGrowingPauses() {
        // FIXES 209 (#600): at most MAX_RE_REQUESTS re-requests per stall, with growing backoff.
        assertTrue(PhoneMeasurementReconnect351.reRequestDue(0, 0L, 100_000L))
        assertFalse(PhoneMeasurementReconnect351.reRequestDue(1, 100_000L, 100_000L + 59_999L))
        assertTrue(PhoneMeasurementReconnect351.reRequestDue(1, 100_000L, 100_000L + 60_000L))
        assertFalse(PhoneMeasurementReconnect351.reRequestDue(2, 100_000L, 100_000L + 119_999L))
        assertTrue(PhoneMeasurementReconnect351.reRequestDue(2, 100_000L, 100_000L + 120_000L))
        assertFalse(PhoneMeasurementReconnect351.reRequestDue(
            PhoneMeasurementReconnect351.MAX_RE_REQUESTS, 0L, 10_000_000L))
    }

    @Test fun pausedReceiptAfterPhoneResumeBecomesVisibleFailure() {
        // Issue 3: the phone resumed at 100 s; the watch still reports its pre-resume "paused" state.
        val paused = receipt("paused", lastSampleAt = 90_000L)
        assertEquals(Indicator.PAUSED, PhoneMeasurementReconnect351.indicator(paused, true, 100_000L, 101_000L))
        assertEquals(Indicator.RESUMING, PhoneMeasurementReconnect351.indicator(paused, false, 100_000L, 105_000L))
        assertEquals(Indicator.NOT_RESUMED, PhoneMeasurementReconnect351.indicator(paused, false, 100_000L,
            100_000L + PhoneMeasurementReconnect351.RESUME_GRACE_MS + 1))
        assertEquals(Indicator.OTHER, PhoneMeasurementReconnect351.indicator(receipt("foregroundRequired"), false, 100_000L, 101_000L))
    }

    @Test fun missingOrFutureResumeTimeIsNeverReportedAsFailedResume() {
        val paused = receipt("paused", lastSampleAt = 90_000L)
        // pauseRevision 0 (not set) or a watch clock ahead of the phone must not show a false failure.
        assertEquals(Indicator.RESUMING, PhoneMeasurementReconnect351.indicator(paused, false, 0L, 200_000L))
        assertEquals(Indicator.RESUMING, PhoneMeasurementReconnect351.indicator(paused, false, 300_000L, 100_000L))
        assertEquals(Indicator.RESUMING, PhoneMeasurementReconnect351.indicator(paused, false, 100_000L, 95_000L))
        assertEquals(Indicator.RESUMING, PhoneMeasurementReconnect351.indicator(paused, false, 100_000L,
            100_000L + PhoneMeasurementReconnect351.RESUME_GRACE_MS))
    }

    @Test fun onlyKnownLocalRefusalTextsReachTheUser() {
        assertTrue(WatchHandover510.known("Állítsd le a sorozat stopperét az átadás előtt."))
        assertFalse(WatchHandover510.known(""))
        assertFalse(WatchHandover510.known("staleWorkoutPause"))
        assertFalse(WatchHandover510.known("No value for id"))
        assertFalse(WatchHandover510.known("java.io.IOException: disk failure"))
        assertFalse(WatchHandover510.known("x ".repeat(150)))
    }

    @Test fun startRequestForRunningWorkoutIsNotAcknowledgedByPausedOrPendingState() {
        // A fresh-but-old "paused" receipt previously ended the request loop as if recording resumed.
        assertFalse(PhoneMeasurementReconnect351.confirmsRunningRequest("paused"))
        assertFalse(PhoneMeasurementReconnect351.confirmsRunningRequest("starting"))
        assertFalse(PhoneMeasurementReconnect351.confirmsRunningRequest("foregroundRequired"))
        assertFalse(PhoneMeasurementReconnect351.confirmsRunningRequest(null))
        for (state in listOf("active","disabled","permissionRequired","error","ended"))
            assertTrue(state, PhoneMeasurementReconnect351.confirmsRunningRequest(state))
    }

    @Test fun handoverTimeoutExplainsOnlyItsOwnAttemptsRefusal() {
        val refusal = WatchHandover510.Refusal("Pause the set stopwatch before transfer", 50_000L)
        assertEquals(refusal.message, WatchHandover510.refusalSince(refusal, 40_000L, 60_000L))
        assertNull(WatchHandover510.refusalSince(refusal, 51_000L, 60_000L))
        assertNull(WatchHandover510.refusalSince(null, 0L, 60_000L))
    }
}
