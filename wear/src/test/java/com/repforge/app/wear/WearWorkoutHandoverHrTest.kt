package com.repforge.app.wear

import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Test

/** mockup 4: edzés közbeni Átvétel/Átadás gomb, overlay középső hely, pulzus-állapotsor (indul → érték → nincs jel). */
class WearWorkoutHandoverHrTest {
    @After fun reset() = WearPulseWaitClock.clear()

    private fun workout(owner: String) =
        WearWorkout(42L, "p", "Plan", "day", "", "2026-11-01T10:00:00Z", "w1", 0, 90, 0,
            emptyList(), ownershipProtocol193 = 1, timerOwner = owner)

    // ------------------------------------------------------------ workout-screen chip

    @Test fun phoneOwnedChipIsFilledTakeOverAndWatchOwnedIsOutlinedHandOver() {
        val phone = wearHandoverAction(workout("phone"))
        val watch = wearHandoverAction(workout("watch"))
        assertEquals(WearHandoverTone.ACCENT, wearHandoverChipTone(phone))
        assertEquals("⌚ Átvétel", WearOwnershipText193.text(wearHandoverLabelKey(phone), "hu"))
        assertEquals(WearHandoverTone.OUTLINE, wearHandoverChipTone(watch))
        assertEquals("📱 Átadás", WearOwnershipText193.text(wearHandoverLabelKey(watch), "hu"))
        // pending keeps the existing feedback text and never looks like a fresh request
        assertEquals(WearHandoverTone.SECONDARY, wearHandoverChipTone(WearHandoverAction.PENDING_TO_WATCH))
        assertEquals("Átvétel kérése…", WearOwnershipText193.text(wearHandoverLabelKey(WearHandoverAction.PENDING_TO_WATCH), "hu"))
    }

    @Test fun chipUsesOnlyTheExistingDispatchEntryPoints() {
        var requests = 0
        var phoneOpens = 0
        // chip tap = the same dispatch as the home buttons
        assertEquals(WEAR_HANDOVER_ROUTE, wearHandoverDispatch(wearHandoverAction(workout("phone")), { requests++ }, { phoneOpens++ }))
        assertNull(wearHandoverDispatch(wearHandoverAction(workout("watch")), { requests++ }, { phoneOpens++ }))
        assertEquals(1, requests)
        assertEquals(1, phoneOpens)
        // the automatic resume token is armed only for the watch's own takeover, as before
        assertEquals("w1", wearHandoverResumeToken(WearHandoverAction.TAKE_OVER, workout("phone")))
        assertNull(wearHandoverResumeToken(WearHandoverAction.GIVE_TO_PHONE, workout("watch")))
    }

    @Test fun chipOnlyWhereTheValueRowStillFitsAndPreviousRowYieldsFirst() {
        // 192 dp round display: body ≈ 82 dp → no chip (overlay middle slot and menu remain the entry)
        assertFalse(wearHandoverChipFits(82f, 1f))
        // 225 dp display: body ≈ 115 dp → chip fits; the "Legutóbb" row yields to it
        assertTrue(wearHandoverChipFits(115f, 1f))
        assertFalse(wearHandoverChipFits(115f, 1.3f))
        assertTrue(wearShowPreviousRowWithChip(115f, 1f, chip = false))
        assertFalse(wearShowPreviousRowWithChip(100f, 1f, chip = true))
        assertTrue(wearShowPreviousRowWithChip(115f, 1f, chip = true))
    }

    // ------------------------------------------------------------ control overlay

    @Test fun overlayMiddleSlotIsTheHandoverInsteadOfPhoneAndNeverDuplicated() {
        val take = WearHandoverAction.TAKE_OVER
        val middle = wearOverlayMiddle(hasPause = false, handover = take, hasHandover = true, hasPhone = true)
        assertEquals(WearOverlayMiddle.HANDOVER, middle)
        assertFalse("no second (clipped) handover pill in the bottom row", wearOverlayHandoverInBottomRow(middle, take, true))
        assertEquals("⌚", wearOverlayHandoverGlyph(take))
        assertEquals("Átvétel", wearOverlayHandoverCaption(take, "hu"))
        assertEquals("📱", wearOverlayHandoverGlyph(WearHandoverAction.GIVE_TO_PHONE))
        assertEquals("Átadás", wearOverlayHandoverCaption(WearHandoverAction.GIVE_TO_PHONE, "hu"))
        assertEquals("Átvétel…", wearOverlayHandoverCaption(WearHandoverAction.PENDING_TO_WATCH, "hu"))
    }

    @Test fun existingPauseKeepsTheMiddleSlotAndTheHandoverStaysReachable() {
        val give = WearHandoverAction.GIVE_TO_PHONE
        val middle = wearOverlayMiddle(hasPause = true, handover = give, hasHandover = true, hasPhone = false)
        assertEquals(WearOverlayMiddle.PAUSE, middle)
        assertTrue(wearOverlayHandoverInBottomRow(middle, give, true))
        // legacy (non-#193) workout: unchanged phone shortcut, no handover anywhere
        val legacy = wearOverlayMiddle(false, WearHandoverAction.NONE, true, hasPhone = true)
        assertEquals(WearOverlayMiddle.PHONE, legacy)
        assertFalse(wearOverlayHandoverInBottomRow(legacy, WearHandoverAction.NONE, true))
        assertEquals(WearOverlayMiddle.PAUSE, wearOverlayMiddle(false, WearHandoverAction.NONE, false, false))
    }

    @Test fun shortCaptionsExistInEveryWatchLanguage() {
        for (lang in listOf("hu", "en", "de", "ro")) for (key in listOf("takeOverShort", "giveShort"))
            assertTrue("$lang/$key", WearOwnershipText193.text(key, lang).isNotBlank())
        for (lang in listOf("en", "de", "ro"))
            assertNotEquals(WearOwnershipText193.text("takeOverShort", "hu"), WearOwnershipText193.text("takeOverShort", lang))
    }

    // ------------------------------------------------------------ heart-rate row

    private fun health(state: String = "active", availability: String? = "acquiring", bpm: Double? = null, sampleAt: Long = 0L, updatedAt: Long = 0L) =
        JSONObject().put("workoutId", "w1").put("source", "wear_health_services").put("state", state).apply {
            availability?.let { put("heartRateAvailability", it) }
            bpm?.let { put("heartRate", it).put("lastSampleAt", sampleAt).put("updatedAt", updatedAt) }
        }

    private fun line(data: JSONObject?, now: Long): WearPulseLine {
        val pulse = wearWorkoutPulse(data, "w1", now)
        val since = WearPulseWaitClock.observe("w1", pulse.bpm != null, wearPulseRestarting(data, "w1"), now)
        return wearPulseLine(pulse, data, "w1", since, now)
    }

    @Test fun startingThenValueThenNoSignalAndMissingIsNeverZero() {
        val start = 1_000_000L
        val starting = health(state = "starting")
        assertEquals(WearPulseLine.STARTING, line(starting, start))
        assertEquals("♥ Mérés indul…", wearPulseLineText(WearPulseLine.STARTING, null, "hu"))
        assertEquals(WearPulseLine.STARTING, line(starting, start + 6_000L))
        assertEquals(WearPulseLine.NO_SIGNAL, line(starting, start + 7_000L))
        assertEquals("♥ – nincs jel", wearPulseLineText(WearPulseLine.NO_SIGNAL, null, "hu"))
        val now = start + 9_000L
        val measured = health(availability = "available", bpm = 72.0, sampleAt = now - 500L, updatedAt = now - 500L)
        assertEquals(WearPulseLine.VALUE, line(measured, now))
        assertEquals("♥ 72 bpm", wearPulseLineText(WearPulseLine.VALUE, 72, "hu"))
        // zero / invalid sample is not a measurement
        val zero = health(availability = "available", bpm = 0.0, sampleAt = now, updatedAt = now)
        assertNotEquals(WearPulseLine.VALUE, line(zero, now + 1_000L))
        for (lang in listOf("hu", "en", "de", "ro")) for (l in listOf(WearPulseLine.STARTING, WearPulseLine.NO_SIGNAL))
            assertFalse("$lang/$l", wearPulseLineText(l, null, lang).contains("0"))
    }

    @Test fun recomposeOrReturningDoesNotRestartTheStartingWindow() {
        val start = 2_000_000L
        val acquiring = health()
        assertEquals(WearPulseLine.STARTING, line(acquiring, start))
        // the row left the composition and came back much later: the anchor is kept, no fresh "Mérés indul…"
        assertEquals(WearPulseLine.NO_SIGNAL, line(acquiring, start + 60_000L))
        assertEquals(WearPulseLine.NO_SIGNAL, line(acquiring, start + 60_001L))
    }

    @Test fun afterARealValueALossIsNoSignalUnlessTheMeasurementRestarts() {
        val now = 3_000_000L
        assertEquals(WearPulseLine.VALUE, line(health(availability = "available", bpm = 80.0, sampleAt = now, updatedAt = now), now))
        // sample gone (beyond the dimmed retention) while still active: no misleading "starting"
        assertEquals(WearPulseLine.NO_SIGNAL, line(health(availability = "acquiring"), now + 200_000L))
        WearPulseWaitClock.clear()
        assertEquals(WearPulseLine.VALUE, line(health(availability = "available", bpm = 80.0, sampleAt = now, updatedAt = now), now))
        // a real reconnect is a restart: the starting window applies again
        assertEquals(WearPulseLine.STARTING, line(health(state = "reconnecting"), now + 200_000L))
    }

    @Test fun unavailableSensorOrEndedMeasurementIsNoSignalImmediately() {
        assertEquals(WearPulseLine.NO_SIGNAL, line(health(availability = "unavailable"), 4_000_000L))
        WearPulseWaitClock.clear()
        assertEquals(WearPulseLine.NO_SIGNAL, line(health(state = "error"), 4_000_000L))
        // another workout's data never counts for this one
        val other = health(availability = "unavailable").put("workoutId", "other")
        WearPulseWaitClock.clear()
        assertEquals(WearPulseLine.STARTING, line(other, 4_000_000L))
    }

    @Test fun repeatedStartRequestDoesNotOverwriteALiveHeartRateWithAcquiring() {
        val now = 50_000L
        // updates flowing (last one 2 s ago): the forced ownership check keeps "available"
        assertEquals("available", wearAvailabilityAfterOwnershipCheck("available", now - 2_000L, now))
        assertEquals("unavailable", wearAvailabilityAfterOwnershipCheck("unavailable", now - 2_000L, now))
        // stalled for more than 15 s, or no update yet: still marked "acquiring" as before
        assertEquals("acquiring", wearAvailabilityAfterOwnershipCheck("available", now - 16_000L, now))
        assertEquals("acquiring", wearAvailabilityAfterOwnershipCheck("available", 0L, now))
    }
}
