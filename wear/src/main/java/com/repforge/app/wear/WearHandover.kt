package com.repforge.app.wear

import org.json.JSONObject

/**
 * Óra UI átvétel/átadás gomb (2026-12, watch-handover-buttons). Csak a meglévő #193 ownership állapotot
 * olvassa (timerOwner, handoff193); új szinkronszabályt, epochot vagy állapotgépet nem vezet be.
 *  - TAKE_OVER: a telefon vezérel → a meglévő [WearOwnership193.request] (óra kéri az átvételt).
 *  - GIVE_TO_PHONE: az óra vezérel → a meglévő telefonos megnyitás; a #193 protokollban az átadást mindig a
 *    cél (telefon) kéri az „Edzés visszavétele” gombbal, ezért az óra nem indít saját átadást.
 *  - PENDING_*: a meglévő függő handoff193 (state != committed), irány a handoff193.target mezőből.
 */
internal enum class WearHandoverAction { NONE, TAKE_OVER, GIVE_TO_PHONE, PENDING_TO_WATCH, PENDING_TO_PHONE }

internal const val WEAR_HANDOVER_ROUTE = "handover193"

internal fun wearHandoverAction(workout: WearWorkout?): WearHandoverAction {
    if (workout == null || workout.ownershipProtocol193 != 1) return WearHandoverAction.NONE
    if (WearOwnership193.pending(workout)) {
        val target = runCatching { JSONObject(workout.handoff193 ?: "").optString("target") }.getOrDefault("")
        return if (target == "phone") WearHandoverAction.PENDING_TO_PHONE else WearHandoverAction.PENDING_TO_WATCH
    }
    return when (workout.timerOwner) {
        "phone" -> WearHandoverAction.TAKE_OVER
        "watch" -> WearHandoverAction.GIVE_TO_PHONE
        else -> WearHandoverAction.NONE
    }
}

/** Ugyanaz a kapu, mint az OwnershipScreen193 „Edzés átvétele” gombján: ismert bontott kapcsolatnál tiltott. */
internal fun wearHandoverEnabled(action: WearHandoverAction, phoneConnected: Boolean?, canRequest: Boolean): Boolean =
    when (action) {
        WearHandoverAction.TAKE_OVER -> phoneConnected != false && canRequest
        WearHandoverAction.NONE -> false
        else -> true
    }

/**
 * A gomb a meglévő belépési pontot hívja. Visszatérés: a megnyitandó óraútvonal, vagy null (helyben marad).
 */
internal fun wearHandoverDispatch(
    action: WearHandoverAction,
    onRequestOwnership: (() -> Unit)?,
    onOpenPhone: () -> Unit,
): String? = when (action) {
    WearHandoverAction.TAKE_OVER -> onRequestOwnership?.let { it(); WEAR_HANDOVER_ROUTE }
    WearHandoverAction.GIVE_TO_PHONE -> { onOpenPhone(); null }
    WearHandoverAction.PENDING_TO_WATCH, WearHandoverAction.PENDING_TO_PHONE -> WEAR_HANDOVER_ROUTE
    WearHandoverAction.NONE -> null
}

/** A visszajelző képernyő elhagyása kizárólag a tartós ownership állapot változásából következik. */
internal fun wearHandoverExitRoute(previous: WearHandoverAction?, current: WearHandoverAction): String? = when {
    current == WearHandoverAction.NONE -> "home"
    // az óra átvette: edzésképernyő; a saját átvételi kérésnél egyszer automatikusan folytat (wearHandoverAutoResume)
    current == WearHandoverAction.GIVE_TO_PHONE -> "workout"
    // a függő kérés elutasítva/lejárt: nincs mit mutatni, a spinner nem maradhat
    (previous == WearHandoverAction.PENDING_TO_PHONE || previous == WearHandoverAction.PENDING_TO_WATCH) &&
        current == WearHandoverAction.TAKE_OVER -> "home"
    else -> null
}

/**
 * Átvétel → folytatás egy lépésben (készülékteszt, FIXES #7). A gomb megnyomásakor rögzített edzésazonosító:
 * csak a saját átvételi kérés (TAKE_OVER) vagy a már függő, órára irányuló kérés (PENDING_TO_WATCH) indíthat
 * automatikus folytatást; minden más esetben null.
 */
internal fun wearHandoverResumeToken(action: WearHandoverAction, workout: WearWorkout?): String? =
    if (workout != null && (action == WearHandoverAction.TAKE_OVER || action == WearHandoverAction.PENDING_TO_WATCH))
        workout.workoutId else null

/**
 * Igaz, ha a „Folytatás az órán” meglévő belépési pontja (onResumeWorkout → WearOwnership193.resume) egyszer
 * lefuthat: a rögzített kérés ugyanarra az edzésre tartósan véglegesült (az óra a tulajdonos, nincs függő
 * handoff193 és vezérlési szándék), az edzés szünetel. Telefonos visszavétel, edzés vége vagy más edzés: hamis.
 * A hívó a tokent a hívás előtt törli (idempotens); új szinkronszabály nincs.
 */
internal fun wearHandoverAutoResume(
    token: String?,
    previous: WearHandoverAction?,
    current: WearHandoverAction,
    workout: WearWorkout?,
): Boolean = token != null && workout != null && workout.workoutId == token &&
    current == WearHandoverAction.GIVE_TO_PHONE && wearHandoverExitRoute(previous, current) == "workout" &&
    (previous == null || previous == WearHandoverAction.TAKE_OVER || previous == WearHandoverAction.PENDING_TO_WATCH) &&
    workout.ownershipProtocol193 == 1 && workout.timerOwner == "watch" && workout.workoutPaused &&
    !WearOwnership193.pending(workout) && workout.controlIntent367 == null

internal fun wearHandoverLabelKey(action: WearHandoverAction, overlay: Boolean = false): String = when (action) {
    WearHandoverAction.TAKE_OVER -> "takeOver"
    WearHandoverAction.GIVE_TO_PHONE -> if (overlay) "toPhone" else "giveToPhone"
    WearHandoverAction.PENDING_TO_PHONE -> "giving"
    WearHandoverAction.PENDING_TO_WATCH, WearHandoverAction.NONE -> "requesting"
}

internal fun wearHandoverDescriptionKey(action: WearHandoverAction): String = when (action) {
    WearHandoverAction.TAKE_OVER -> "request"
    WearHandoverAction.GIVE_TO_PHONE -> "giveDescription"
    WearHandoverAction.PENDING_TO_PHONE -> "giving"
    WearHandoverAction.PENDING_TO_WATCH, WearHandoverAction.NONE -> "requesting"
}
