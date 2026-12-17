package com.repforge.app.wear

import org.json.JSONObject
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/*
 * Óra edzésképernyő: átvétel/átadás gomb az edzés közben és pulzus-állapotsor (jóváhagyott mockup 4,
 * docs/FIXES_watch_workout_handover_hr.md). Csak UI-döntés: a gomb a meglévő [wearHandoverDispatch] belépési
 * pontot hívja; ownership/epoch/ACK/tombstone szabály itt nincs.
 */

/** A gomb látványa: telefon vezérel → kitöltött „⌚ Átvétel”, óra vezérel → halvány körvonalas „📱 Átadás”. */
internal fun wearHandoverChipTone(action: WearHandoverAction): WearHandoverTone = when (action) {
    WearHandoverAction.TAKE_OVER -> WearHandoverTone.ACCENT
    WearHandoverAction.GIVE_TO_PHONE -> WearHandoverTone.OUTLINE
    else -> WearHandoverTone.SECONDARY
}

/** Látható pill magassága (30 dp); az érintési cél ennyi, NEM bővül 48 dp-re – fizikai órán ellenőrzendő. */
internal const val WEAR_HANDOVER_CHIP_DP = 30f

/** Fejléc (16) + rés (3) + gomb (30) + rés (3) + súly/ismétlés sor (48): ennyi kell, hogy az érték ne csússzon ki. */
internal const val WEAR_HANDOVER_CHIP_BODY_MIN_DP = 100f

internal fun wearHandoverChipFits(bodyHeightDp: Float, fontScale: Float): Boolean =
    bodyHeightDp >= WEAR_HANDOVER_CHIP_BODY_MIN_DP * min(max(fontScale, 1f), 1.35f)

/** A gomb helye a „Legutóbb” sor elé kerül: az előző teljesítmény sora csak a maradék helyen jelenik meg. */
internal fun wearShowPreviousRowWithChip(bodyHeightDp: Float, fontScale: Float, chip: Boolean): Boolean =
    wearShowPreviousRow(if (chip) bodyHeightDp - WEAR_HANDOVER_CHIP_DP - 3f else bodyHeightDp, fontScale)

/** Vezérlő-overlay középső helye. A szünet (meglévő vezérlés) elsőbbséget kap; a „↗ Telefon” helyén az átvétel áll. */
internal enum class WearOverlayMiddle { PAUSE, HANDOVER, PHONE }

internal fun wearOverlayMiddle(hasPause: Boolean, handover: WearHandoverAction, hasHandover: Boolean, hasPhone: Boolean): WearOverlayMiddle =
    when {
        hasPause -> WearOverlayMiddle.PAUSE
        handover != WearHandoverAction.NONE && hasHandover -> WearOverlayMiddle.HANDOVER
        hasPhone -> WearOverlayMiddle.PHONE
        else -> WearOverlayMiddle.PAUSE
    }

/** Az alsó sorban csak akkor marad átadás/átvétel gomb, ha a középső hely foglalt (nincs duplikált gomb). */
internal fun wearOverlayHandoverInBottomRow(middle: WearOverlayMiddle, handover: WearHandoverAction, hasHandover: Boolean): Boolean =
    handover != WearHandoverAction.NONE && hasHandover && middle != WearOverlayMiddle.HANDOVER

internal fun wearOverlayHandoverGlyph(action: WearHandoverAction): String = when (action) {
    WearHandoverAction.GIVE_TO_PHONE, WearHandoverAction.PENDING_TO_PHONE -> "📱"
    else -> "⌚"
}

internal fun wearOverlayHandoverCaption(action: WearHandoverAction, language: String = Locale.getDefault().language): String =
    when (action) {
        WearHandoverAction.GIVE_TO_PHONE -> WearOwnershipText193.text("giveShort", language)
        WearHandoverAction.PENDING_TO_PHONE -> WearOwnershipText193.text("giveShort", language) + "…"
        WearHandoverAction.PENDING_TO_WATCH -> WearOwnershipText193.text("takeOverShort", language) + "…"
        else -> WearOwnershipText193.text("takeOverShort", language)
    }

/* ---------------------------------------------------------------- pulzus-állapotsor */

/** Első minta várakozási ideje: ennyi ideig „Mérés indul…”, utána „– nincs jel”. Hiányzó mérés soha nem 0. */
internal const val WEAR_PULSE_START_GRACE_MS = 7_000L

internal enum class WearPulseLine { STARTING, VALUE, NO_SIGNAL }

/**
 * [waitingSince] a [WearPulseWaitClock] horgonya (első érték nélküli megfigyelés), null ha van érték.
 * Ismerten nem elérhető érzékelő vagy lezárt/hibás mérés azonnal „nincs jel”.
 */
internal fun wearPulseLine(pulse: WearWorkoutPulse, data: JSONObject?, workoutId: String?, waitingSince: Long?, now: Long): WearPulseLine {
    if (pulse.bpm != null) return WearPulseLine.VALUE
    val own = data != null && !workoutId.isNullOrBlank() && data.optString("workoutId") == workoutId
    if (own && (data!!.optString("heartRateAvailability") == "unavailable" || data.optString("state") in listOf("ended", "error")))
        return WearPulseLine.NO_SIGNAL
    return if (waitingSince != null && now - waitingSince in 0 until WEAR_PULSE_START_GRACE_MS) WearPulseLine.STARTING
    else WearPulseLine.NO_SIGNAL
}

/** Az adat szerint a mérés éppen (újra)indul: ilyenkor egy korábbi érték után is jár a 7 mp-es indulási idő. */
internal fun wearPulseRestarting(data: JSONObject?, workoutId: String?): Boolean =
    data != null && !workoutId.isNullOrBlank() && data.optString("workoutId") == workoutId &&
        data.optString("state") in listOf("starting", "reconnecting")

/**
 * Folyamatszintű horgony edzésenként. Nem a Compose `remember`-ben él, így újrakomponálás, lapozás vagy az
 * edzésképernyő elhagyása és visszatérés nem indítja újra a „Mérés indul…” állapotot (régóta jel nélküli mérés
 * nem tűnik újra indulónak). Volt érték után a hiány azonnal „nincs jel”, kivéve ha a mérés ténylegesen újraindul.
 */
internal object WearPulseWaitClock {
    private const val SEEN = Long.MIN_VALUE
    private val since = HashMap<String, Long>()

    @Synchronized
    fun observe(workoutId: String, hasValue: Boolean, restarting: Boolean, now: Long): Long? {
        if (workoutId.isBlank()) return null
        if (since.size > 16 && workoutId !in since) since.clear()
        if (hasValue) { since[workoutId] = SEEN; return null }
        val previous = since[workoutId]
        val anchor = when {
            previous == null -> now
            previous == SEEN -> if (restarting) now else now - WEAR_PULSE_START_GRACE_MS
            else -> previous
        }
        since[workoutId] = anchor
        return anchor
    }

    @Synchronized internal fun clear() = since.clear()
}

internal fun wearPulseLineText(line: WearPulseLine, bpm: Int?, language: String = Locale.getDefault().language): String {
    val index = when (language) { "hu" -> 0; "de" -> 2; "ro" -> 3; else -> 1 }
    return when (line) {
        WearPulseLine.VALUE -> "♥ " + (bpm?.let { "$it bpm" } ?: "–")
        WearPulseLine.STARTING -> "♥ " + (WearOverlay.tr("Mérés indul…", language) ?: listOf("Mérés indul…", "Starting…", "Messung startet…", "Măsurarea pornește…")[index])
        WearPulseLine.NO_SIGNAL -> "♥ – " + (WearOverlay.tr("nincs jel", language) ?: listOf("nincs jel", "no signal", "kein Signal", "fără semnal")[index])
    }
}

/* ---------------------------------------------------------------- érzékelő-ellenőrzés */

internal const val WEAR_SENSOR_STALL_MS = 15_000L

/**
 * Sikeres Health Services tulajdon-ellenőrzés utáni pulzus-elérhetőség. Az újraindítási kérés (minden
 * onStartCommand, pl. képernyőváltás) eddig a frissen „available” állapotot is „acquiring”-re írta, ami
 * a már mért értéket a következő mintáig eltüntette. Csak elakadt frissítésnél (vagy ha még nem jött) jelöl
 * újra „acquiring”-et; egyébként a meglévő állapot marad.
 */
internal fun wearAvailabilityAfterOwnershipCheck(current: String, lastUpdateAt: Long, now: Long): String =
    if (lastUpdateAt > 0L && now - lastUpdateAt in 0..WEAR_SENSOR_STALL_MS) current else "acquiring"
