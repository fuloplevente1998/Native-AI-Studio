package com.repforge.app.wear

import org.junit.Assert.*
import org.junit.Test

/** watch-handover-buttons: melyik gomb jelenik meg melyik tulajdonosi állapotban, és melyik meglévő belépési pontot hívja. */
class WearHandoverButtonsTest {
    private fun workout(owner: String, protocol: Int = 1, handoff: String? = null) =
        WearWorkout(42L, "p", "Plan", "day", "", "2026-11-01T10:00:00Z", "current", 0, 90, 0,
            emptyList(), ownershipProtocol193 = protocol, timerOwner = owner, handoff193 = handoff)

    private fun offered(target: String) =
        "{\"protocol\":1,\"id\":\"t1\",\"source\":\"${if (target == "watch") "phone" else "watch"}\",\"target\":\"$target\",\"state\":\"offered\"}"

    @Test fun phoneOwnedShowsTakeOverAndWatchOwnedShowsHandOver() {
        assertEquals(WearHandoverAction.TAKE_OVER, wearHandoverAction(workout("phone")))
        assertEquals(WearHandoverAction.GIVE_TO_PHONE, wearHandoverAction(workout("watch")))
        assertEquals("takeOver", wearHandoverLabelKey(WearHandoverAction.TAKE_OVER))
        assertEquals("giveToPhone", wearHandoverLabelKey(WearHandoverAction.GIVE_TO_PHONE))
        assertEquals("toPhone", wearHandoverLabelKey(WearHandoverAction.GIVE_TO_PHONE, overlay = true))
    }

    @Test fun noWorkoutOrLegacyProtocolShowsNoHandoverButton() {
        assertEquals(WearHandoverAction.NONE, wearHandoverAction(null))
        assertEquals(WearHandoverAction.NONE, wearHandoverAction(workout("phone", protocol = 0)))
        assertEquals(WearHandoverAction.NONE, wearHandoverAction(workout("watch", protocol = 0)))
        assertFalse(wearHandoverEnabled(WearHandoverAction.NONE, true, true))
    }

    @Test fun pendingTransferUsesTheExistingHandoffStateAndItsDirection() {
        assertEquals(WearHandoverAction.PENDING_TO_WATCH, wearHandoverAction(workout("phone", handoff = offered("watch"))))
        assertEquals(WearHandoverAction.PENDING_TO_PHONE, wearHandoverAction(workout("watch", handoff = offered("phone"))))
        // A committed handoff is no longer pending: the current owner decides the button again.
        val committed = "{\"protocol\":1,\"id\":\"t1\",\"target\":\"watch\",\"state\":\"committed\"}"
        assertEquals(WearHandoverAction.GIVE_TO_PHONE, wearHandoverAction(workout("watch", handoff = committed)))
        assertEquals("requesting", wearHandoverLabelKey(WearHandoverAction.PENDING_TO_WATCH))
        assertEquals("giving", wearHandoverLabelKey(WearHandoverAction.PENDING_TO_PHONE))
    }

    @Test fun takeOverCallsOnlyTheExistingOwnershipRequestAndOpensFeedback() {
        var requests = 0
        var phoneOpens = 0
        val route = wearHandoverDispatch(WearHandoverAction.TAKE_OVER, { requests++ }, { phoneOpens++ })
        assertEquals(1, requests)
        assertEquals(0, phoneOpens)
        assertEquals(WEAR_HANDOVER_ROUTE, route)
        // Without the existing request entry point nothing is sent and no feedback screen is shown.
        assertNull(wearHandoverDispatch(WearHandoverAction.TAKE_OVER, null, { phoneOpens++ }))
        assertEquals(0, phoneOpens)
    }

    @Test fun handOverOpensThePhoneAndNeverRequestsOwnershipFromTheWatch() {
        var requests = 0
        var phoneOpens = 0
        assertNull(wearHandoverDispatch(WearHandoverAction.GIVE_TO_PHONE, { requests++ }, { phoneOpens++ }))
        assertEquals(0, requests)
        assertEquals(1, phoneOpens)
    }

    @Test fun pendingAndNoneNeverSendAnything() {
        var calls = 0
        assertEquals(WEAR_HANDOVER_ROUTE, wearHandoverDispatch(WearHandoverAction.PENDING_TO_WATCH, { calls++ }, { calls++ }))
        assertEquals(WEAR_HANDOVER_ROUTE, wearHandoverDispatch(WearHandoverAction.PENDING_TO_PHONE, { calls++ }, { calls++ }))
        assertNull(wearHandoverDispatch(WearHandoverAction.NONE, { calls++ }, { calls++ }))
        assertEquals(0, calls)
    }

    @Test fun takeOverIsDisabledWhenThePhoneIsKnownDisconnectedLikeTheOwnershipScreen() {
        assertFalse(wearHandoverEnabled(WearHandoverAction.TAKE_OVER, false, true))
        assertFalse(wearHandoverEnabled(WearHandoverAction.TAKE_OVER, true, false))
        assertTrue(wearHandoverEnabled(WearHandoverAction.TAKE_OVER, null, true))
        assertTrue(wearHandoverEnabled(WearHandoverAction.TAKE_OVER, true, true))
        assertTrue(wearHandoverEnabled(WearHandoverAction.GIVE_TO_PHONE, false, false))
        assertTrue(wearHandoverEnabled(WearHandoverAction.PENDING_TO_WATCH, false, false))
    }

    @Test fun feedbackScreenLeavesOnlyOnDurableOwnershipChange() {
        // Request in flight or offer pending: stay on the feedback screen.
        assertNull(wearHandoverExitRoute(null, WearHandoverAction.TAKE_OVER))
        assertNull(wearHandoverExitRoute(WearHandoverAction.TAKE_OVER, WearHandoverAction.PENDING_TO_WATCH))
        assertNull(wearHandoverExitRoute(null, WearHandoverAction.PENDING_TO_PHONE))
        // Committed to the watch: the paused workout screen continues from here.
        assertEquals("workout", wearHandoverExitRoute(WearHandoverAction.PENDING_TO_WATCH, WearHandoverAction.GIVE_TO_PHONE))
        // Committed to the phone, or the workout ended: back home.
        assertEquals("home", wearHandoverExitRoute(WearHandoverAction.PENDING_TO_PHONE, WearHandoverAction.TAKE_OVER))
        assertEquals("home", wearHandoverExitRoute(WearHandoverAction.TAKE_OVER, WearHandoverAction.NONE))
        // elutasított/lejárt kérés: a spinner nem marad
        assertEquals("home", wearHandoverExitRoute(WearHandoverAction.PENDING_TO_WATCH, WearHandoverAction.TAKE_OVER))
    }

    private fun watchOwnedPaused(id: String = "current", paused: Boolean = true, intent: String? = null) =
        WearWorkout(42L, "p", "Plan", "day", "", "2026-11-01T10:00:00Z", id, 0, 90, 0,
            emptyList(), ownershipProtocol193 = 1, timerOwner = "watch", workoutPaused = paused, controlIntent367 = intent)

    @Test fun onlyTheWatchOwnTakeoverRequestArmsTheAutomaticResume() {
        assertEquals("current", wearHandoverResumeToken(WearHandoverAction.TAKE_OVER, workout("phone")))
        assertEquals("current", wearHandoverResumeToken(WearHandoverAction.PENDING_TO_WATCH, workout("phone", handoff = offered("watch"))))
        assertNull(wearHandoverResumeToken(WearHandoverAction.GIVE_TO_PHONE, workout("watch")))
        assertNull(wearHandoverResumeToken(WearHandoverAction.PENDING_TO_PHONE, workout("watch", handoff = offered("phone"))))
        assertNull(wearHandoverResumeToken(WearHandoverAction.NONE, null))
    }

    @Test fun committedTakeoverResumesOnceAndGoesStraightToTheWorkout() {
        val committed = watchOwnedPaused()
        val now = wearHandoverAction(committed)
        assertEquals(WearHandoverAction.GIVE_TO_PHONE, now)
        assertEquals("workout", wearHandoverExitRoute(WearHandoverAction.PENDING_TO_WATCH, now))
        assertTrue(wearHandoverAutoResume("current", WearHandoverAction.PENDING_TO_WATCH, now, committed))
        assertTrue(wearHandoverAutoResume("current", WearHandoverAction.TAKE_OVER, now, committed))
        assertTrue("commit before the first observation", wearHandoverAutoResume("current", null, now, committed))
        // Idempotent: the caller clears the token before resuming, so a second pass never resumes again.
        assertFalse(wearHandoverAutoResume(null, WearHandoverAction.PENDING_TO_WATCH, now, committed))
    }

    @Test fun noAutomaticResumeWhenTheStateChangedMeanwhile() {
        // Phone took it back / request refused: no resume, home.
        assertFalse(wearHandoverAutoResume("current", WearHandoverAction.PENDING_TO_WATCH, WearHandoverAction.TAKE_OVER, workout("phone")))
        // Workout ended.
        assertFalse(wearHandoverAutoResume("current", WearHandoverAction.TAKE_OVER, WearHandoverAction.NONE, null))
        // Another workout id is now active.
        assertFalse(wearHandoverAutoResume("current", WearHandoverAction.TAKE_OVER, WearHandoverAction.GIVE_TO_PHONE, watchOwnedPaused(id = "other")))
        // Still pending (handoff193 not committed): the existing resume ban holds.
        val pending = workout("watch", handoff = offered("watch"))
        assertFalse(wearHandoverAutoResume("current", WearHandoverAction.TAKE_OVER, wearHandoverAction(pending), pending))
        assertFalse(wearHandoverAutoResume("current", WearHandoverAction.TAKE_OVER, WearHandoverAction.GIVE_TO_PHONE,
            watchOwnedPaused().copy(handoff193 = offered("phone"))))
        // A pending #367 control intent or an already running workout: nothing to resume.
        assertFalse(wearHandoverAutoResume("current", WearHandoverAction.TAKE_OVER, WearHandoverAction.GIVE_TO_PHONE, watchOwnedPaused(intent = "{}")))
        assertFalse(wearHandoverAutoResume("current", WearHandoverAction.TAKE_OVER, WearHandoverAction.GIVE_TO_PHONE, watchOwnedPaused(paused = false)))
        // Opened while the phone handover was pending: never resumes on the watch.
        assertFalse(wearHandoverAutoResume("current", WearHandoverAction.PENDING_TO_PHONE, WearHandoverAction.GIVE_TO_PHONE, watchOwnedPaused()))
    }

    /** The automatic step uses the existing resume entry point once, with the token cleared first. */
    @Test fun rootCallsTheExistingResumeEntryPointOnlyFromTheHandoverExit() {
        val root = listOf("src/main/java/com/repforge/app/wear/ui/WearAppRoot.kt", "wear/src/main/java/com/repforge/app/wear/ui/WearAppRoot.kt")
            .map { java.io.File(it) }.first { it.isFile }.readText()
        val block = root.substringAfter("LaunchedEffect(route, handoverAction) {").substringBefore("BackHandler(")
        assertTrue(block.contains("wearHandoverAutoResume(handoverResumeToken, handoverSeen, handoverAction, workout.value)"))
        assertTrue(block.indexOf("handoverResumeToken = null") < block.indexOf("if (resume) onResumeWorkout()"))
        assertEquals(1, Regex("""onResumeWorkout\(\)""").findAll(block).count())
    }

    @Test fun handoverTextsExistInEveryWatchLanguage() {
        val keys = listOf("takeOver", "giveToPhone", "toPhone", "end", "requesting", "giving", "requestingDetail",
            "giveDescription", "finishDescription", "back", "request", "pending")
        for (lang in listOf("hu", "en", "de", "ro")) for (key in keys)
            assertTrue("$lang/$key", WearOwnershipText193.text(key, lang).isNotBlank())
        assertEquals("Átvétel kérése…", WearOwnershipText193.text("requesting", "hu"))
        assertEquals("Tartsd megnyitva a telefonos edzést. Átvétel után az edzés az órán folytatódik.",
            WearOwnershipText193.text("requestingDetail", "hu"))
        for (lang in listOf("en", "de", "ro"))
            assertNotEquals(WearOwnershipText193.text("takeOver", "hu"), WearOwnershipText193.text("takeOver", lang))
    }
}
