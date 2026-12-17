package com.repforge.app.wear

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** FIXES 207: 5 s heart-rate batching for the whole recording, visible or phone-requested start alike. */
class WearLiveBatchingTest {
    private val service get() = File("src/main/java/com/repforge/app/wear/WearHealthService.kt").readText()

    @Test fun everyRecordingAsksForTheOverrideWhenTheWatchOffersIt() {
        assertTrue(wearLiveBatchingWanted(modeSupported = true))
        assertFalse(wearLiveBatchingWanted(modeSupported = false))
    }

    @Test fun theStartDecisionDoesNotDependOnHowTheRecordingWasStarted() {
        val source = service
        val decision = source.lines().single { "val boost=" in it }
        assertTrue(decision.contains("wearLiveBatchingWanted(BatchingMode.HEART_RATE_5_SECONDS in capabilities.supportedBatchingModeOverrides)"))
        assertFalse(decision.contains("backgroundStart"))
        assertTrue(source.contains("batchingModeOverrides=if(boost)setOf(BatchingMode.HEART_RATE_5_SECONDS) else emptySet())"))
    }

    @Test fun anActiveRecordingIsNeverSwitchedBackToDefaultBatching() {
        val source = service
        assertFalse(source.contains("overrideBatchingModesForActiveExerciseAsync"))
        assertFalse(source.contains("startBoost"))
        assertFalse(File("src/main/java/com/repforge/app/wear/WearStartBatchingBoost.kt").exists())
    }
}
