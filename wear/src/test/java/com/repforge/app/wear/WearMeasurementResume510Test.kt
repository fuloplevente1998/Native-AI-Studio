package com.repforge.app.wear

import org.junit.Assert.assertEquals
import org.junit.Test

/** #510: a phone measurement request after resume must reach a live or a dead recorder. */
class WearMeasurementResume510Test {
    @Test fun storedFlagWithoutLiveServiceRecoversInsteadOfBroadcastingIntoNothing() {
        assertEquals(WearActiveRecordingAction.RECOVER, wearActiveRecordingAction("w", "", "w"))
        assertEquals(WearActiveRecordingAction.RECOVER, wearActiveRecordingAction("w", "old", "w"))
    }

    @Test fun liveRecorderIsOnlyRefreshedAndOtherWorkoutIsNeverTouched() {
        assertEquals(WearActiveRecordingAction.REFRESH, wearActiveRecordingAction("w", "w", "w"))
        assertEquals(WearActiveRecordingAction.SKIP, wearActiveRecordingAction("other", "other", "w"))
        assertEquals(WearActiveRecordingAction.SKIP, wearActiveRecordingAction("other", "", "w"))
        assertEquals(WearActiveRecordingAction.NONE, wearActiveRecordingAction("", "", "w"))
    }
}
