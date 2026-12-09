package com.example

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.ui.viewmodel.watchMeasurementEligible
import com.repforge.app.*
import com.repforge.app.data.store.TrainPilotUserSettings
import com.repforge.shared.OwnershipJournal193
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.Instant

/**
 * FIXES_handover_resume B: after the watch hands the workout back and the phone installs it (paused), the explicit
 * Continue must resume the snapshot the UI collects (ActiveWorkoutStore.snapshotFlow) at once, not only the native
 * execution row. Otherwise the elapsed counter stays frozen and the watch measurement is never re-requested until an
 * unrelated edit re-projects the durable frame.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HandoverResumeRegressionTest {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    @Before fun isolateNativeConnection() {
        val field = PhoneWorkoutExecution::class.java.getDeclaredField("store").apply { isAccessible = true }
        (field.get(null) as? PhoneWorkoutExecutionStore)?.close(); field.set(null, null)
    }

    /** Phone → watch → phone with the real ownership journals (same harness as PhoneReturnInstallationRegressionTest). */
    private fun roundTrip(timed: Boolean, resumeAutomatic: Boolean = false): JSONObject {
        val input = NativeWorkoutSession.quickCandidate(JSONObject("""
            {"id":"press","name":"Press","repUnit":"ism.","measurementType":"reps","loadType":"weight",
             "sets":[{"setId":"one","set":1,"reps":10,"weight":15,"done":false}]}
        """), TrainPilotUserSettings())
        NativeWorkoutSession.installPrepared(context, input)
        StudioWorkoutBridge.pause(context, true)
        val phone = PhoneOwnership193.journal(context)
        var watchFrame = JSONObject(ActiveWorkoutStore.current(context)!!.toString())
        val watchContext = object : ContextWrapper(context) {
            override fun getNoBackupFilesDir() = File(context.cacheDir, "watch-resume-journal").apply { mkdirs() }
        }
        val watch = OwnershipJournal193(watchContext, object : OwnershipJournal193.Host {
            override fun current() = watchFrame
            override fun install(value: JSONObject) {
                watchFrame = JSONObject(value.toString())
                watchFrame.remove("nativeEditorProjection"); watchFrame.remove("phoneExecution162")
                watchFrame.remove("ownershipImport193")
            }
        })
        fun transfer(requester: OwnershipJournal193, source: OwnershipJournal193, targetNode: String,
                     sourceNode: String, frozen: () -> JSONObject) {
            val now = System.currentTimeMillis()
            val request = requester.request(targetNode, sourceNode, now).getJSONObject("outgoing")
            source.receive(request, targetNode, sourceNode, now)
            val offer = source.prepare(frozen(), sourceNode, now).getJSONObject("outgoing")
            val accepted = requester.receive(offer, sourceNode, targetNode, now).getJSONObject("outgoing")
            val committed = source.receive(accepted, targetNode, sourceNode, now).getJSONObject("outgoing")
            val installed = requester.receive(committed, sourceNode, targetNode, now).getJSONObject("outgoing")
            source.receive(installed, targetNode, sourceNode, now)
        }
        PhoneWorkoutExecution.store(context).suspendCommands(true)
        transfer(watch, phone, "watch-node", "phone-node") { ActiveWorkoutStore.current(context)!! }
        watchFrame.getJSONArray("exercises").getJSONObject(0).getJSONArray("sets").getJSONObject(0)
            .put("done", true).put("reps", "10").put("weight", 15)
        if (timed) {
            // Same verified checkpoint as PhoneReturnInstallationRegressionTest (a paused interval on the watch).
            watchFrame.getJSONArray("exercises").getJSONObject(0).apply {
                put("repUnit", "mp")
                getJSONArray("sets").getJSONObject(0).put("done", false)
            }
            watchFrame.put("automation", JSONObject("""{"enabled":true,"owner":"watch","phase":"work","workSeconds":10,"restSeconds":5,"rounds":2}"""))
            if (resumeAutomatic) watchFrame.put("resumeAutomaticOnContinue", true)
            val timer = JSONObject("""
                {"key":"native|4|9","generation":4,"autoAdvance":true,"restOnly":false,"initialRest":3,
                 "steps":[{"exerciseId":"press","setId":"one","work":10,"rest":5,"rounds":2,"baseSeconds":7}],
                 "elapsedMs":18000,"phase":"work","stepIndex":0,"round":2,"remainingMs":10000,
                 "stepElapsedMs":15000,"totalMs":28000,"completed":0,"running":false,"stopped":false,
                 "ledger":{"schema":1,"owner":"timeline193","positionMs":18000,"workMs":10000,"restMs":8000,"pausedMs":9000,
                 "steps":[{"exerciseId":"press","setId":"one","workMs":10000,"restMs":8000,"pausedMs":9000}]}}
            """).put("workoutId", watchFrame.getString("workoutId"))
            watchFrame.put("timerCheckpoint193", JSONObject().put("schema", 1).put("timer", timer).put("timeLogs193", JSONObject()))
        }
        transfer(phone, watch, "phone-node", "watch-node") { watchFrame }
        val returned = ActiveWorkoutStore.current(context)!!
        assertTrue(NativeWatchHandoffReceipt.confirmed(returned, phone.read(), returned.getString("workoutId"), "phone"))
        return returned
    }

    /** What the handover bar and the measurement request read after Continue. */
    private fun assertCollectedFrameRuns(installed: JSONObject) {
        val shown = checkNotNull(ActiveWorkoutStore.snapshotFlow.value)
        val durable = checkNotNull(PhoneWorkoutExecution.store(context).snapshot())
        assertFalse("native execution resumed", durable.optBoolean("workoutPaused"))
        assertFalse("UI snapshot resumed together with the native row", shown.optBoolean("workoutPaused"))
        assertEquals(installed.getLong("generation"), shown.getLong("generation"))
        assertEquals(installed.getLong("ownerEpoch193"), shown.getLong("ownerEpoch193"))
        assertFalse(NativePhoneReturnInstallation.requiresInstallation(shown))
        val now = Instant.now()
        val a = checkNotNull(StudioWorkoutSessionPresentation.elapsedMillis(shown, now))
        val b = checkNotNull(StudioWorkoutSessionPresentation.elapsedMillis(shown, now.plusSeconds(5)))
        assertTrue("elapsed counter runs after Continue ($a -> $b)", b - a >= 4_000L)
        assertTrue("watch measurement can be re-requested", watchMeasurementEligible(shown, shown.getString("workoutId")))
    }

    @Test fun continueAfterReturnedWorkoutResumesTheCollectedSnapshot() = runBlocking {
        roundTrip(timed = false)
        val installed = NativePhoneReturnInstallation.complete(context)
        assertTrue(installed.getBoolean("workoutPaused"))
        assertFalse("paused install is not measurement-eligible", watchMeasurementEligible(installed, installed.getString("workoutId")))
        val pausedElapsed = StudioWorkoutSessionPresentation.elapsedMillis(installed, Instant.now().plusSeconds(30))
        assertEquals(StudioWorkoutSessionPresentation.elapsedMillis(installed, Instant.now()), pausedElapsed)
        StudioWorkoutBridge.pause(context, false)
        assertCollectedFrameRuns(installed)
    }

    private fun timedReturn(resumeAutomatic: Boolean) = runBlocking {
        roundTrip(timed = true, resumeAutomatic = resumeAutomatic)
        val service = Robolectric.buildService(IntervalTimerService::class.java).create()
        try {
            val installed = NativePhoneReturnInstallation.complete(context) { next ->
                service.get().onStartCommand(Intent(context, IntervalTimerService::class.java).apply {
                    action = IntervalTimerService.ARM
                    putExtra("workoutId", next.getString("workoutId")); putExtra("generation", next.getLong("generation"))
                }, 0, 1)
            }
            assertTrue(installed.getBoolean("workoutPaused"))
            StudioWorkoutBridge.pause(context, false)
            assertCollectedFrameRuns(installed)
        } finally { service.destroy() }
    }

    @Test fun continueAfterReturnedRestResumesTheCollectedSnapshot() = timedReturn(resumeAutomatic = false)

    @Test fun continueAfterReturnedRunningRestResumesTheCollectedSnapshot() = timedReturn(resumeAutomatic = true)
}
