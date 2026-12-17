package com.example

import com.example.ui.viewmodel.watchAppOpensFirst
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * FIXES 206 (user request): starting a workout on the phone opens TrainPilot on the watch right away, because the
 * visible watch app starts its recorder reliably. A recorder that already exists for the workout is never interrupted.
 */
class Fixes206WatchOpenOnStartTest {
    @Test fun firstStartOpensTheWatchAppButARunningOrPausedRecorderIsLeftAlone() {
        assertTrue(watchAppOpensFirst(null))
        assertTrue(watchAppOpensFirst("foregroundRequired"))
        assertTrue(watchAppOpensFirst("error"))
        assertFalse(watchAppOpensFirst("active"))
        assertFalse(watchAppOpensFirst("paused"))
        assertFalse(watchAppOpensFirst("starting"))
    }

    @Test fun theOpenRunsBeforeTheBackgroundRequestAndOnlyThroughTheVerifiedRemoteStart() {
        val source = File("src/main/java/com/example/ui/viewmodel/VmWatchMeasurement.kt").readText()
        val open = source.indexOf("if (activity != null && watchAppOpensFirst(reply(node)))")
        val message = source.indexOf("WearMeasurementRequest351.PATH")
        assertTrue(open in 0 until message)
        val block = source.substring(open, message)
        // Same verified remote start as the fallback: same node, still-requested check, phone keeps ownership.
        assertTrue(block.contains("startWatchMeasurementRemotely(activity, id, requestOwnership = false,"))
        assertTrue(block.contains("expectedNode = node, stillRequested = ::eligible"))
        // Success means a running recorder receipt, never the Activity launch alone; a failed open falls through.
        assertTrue(block.contains("PhoneMeasurementReconnect351.confirmsRunningRequest(reply(node))"))
        assertTrue(block.contains("if (opened) {"))
        // The background fallback and its later remote open stay unchanged.
        assertTrue(source.contains("if (reply(node) != \"starting\") {"))
    }
}
