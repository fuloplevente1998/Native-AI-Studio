package com.example

import com.example.ui.viewmodel.WATCH_OPEN_ATTEMPTS
import com.example.ui.viewmodel.WATCH_OPEN_RETRY_MS
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * FIXES 208 (user report: the watch app never opened on quick, planned or other-day starts): the first-start open must
 * not be skipped silently when an app sheet holds window focus or the focus changes for a moment.
 */
class Fixes208WatchOpenRetryTest {
    private val vm = File("src/main/java/com/example/ui/viewmodel/VmWatchMeasurement.kt").readText()
    private val repo = File("src/main/java/com/repforge/app/WearSyncRepository.kt").readText()

    @Test fun theFirstStartOpenIsRetriedForAboutThreeSecondsBeforeTheBackgroundRequest() {
        assertTrue(WATCH_OPEN_ATTEMPTS in 3..5)
        assertTrue(WATCH_OPEN_RETRY_MS in 500L..1500L)
        val open = vm.indexOf("if (activity != null && watchAppOpensFirst(reply(node)))")
        val message = vm.indexOf("WearMeasurementRequest351.PATH")
        assertTrue(open in 0 until message)
        val block = vm.substring(open, message)
        assertTrue(block.contains("for (attempt in 0 until WATCH_OPEN_ATTEMPTS)"))
        // A recorder that started meanwhile or a stopped request ends the retries; success still needs a receipt.
        assertTrue(block.contains("if (!eligible() || !watchAppOpensFirst(reply(node))) break"))
        assertTrue(block.contains("PhoneMeasurementReconnect351.confirmsRunningRequest(reply(node))"))
        assertTrue(block.contains("stillRequested = ::eligible, ownSheetMayHoldFocus = true"))
    }

    @Test fun onlyTheResumedActivityItselfMaySkipTheFocusCheckAndOtherCallersKeepIt() {
        assertTrue(repo.contains("?: (activity.hasWindowFocus() || (ownSheetMayHoldFocus && activityResumed(activity)))"))
        assertTrue(repo.contains("ownSheetMayHoldFocus: Boolean = false"))
        assertTrue(repo.contains("isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED) == true"))
        // The ownership handover and the manual button keep the strict window-focus rule.
        val watch = File("src/main/java/com/example/ui/viewmodel/VmWatch.kt").readText()
        val manual = File("src/main/java/com/repforge/app/ui/workout/ActiveWorkoutViewModel.kt").readText()
        assertTrue(!watch.contains("ownSheetMayHoldFocus") && !manual.contains("ownSheetMayHoldFocus"))
    }
}
