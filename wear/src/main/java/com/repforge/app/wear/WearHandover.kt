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
    current == WearHandoverAction.GIVE_TO_PHONE -> "workout" // az óra átvette: szünetel, innen folytatható
    // a függő kérés elutasítva/lejárt: nincs mit mutatni, a spinner nem maradhat
    (previous == WearHandoverAction.PENDING_TO_PHONE || previous == WearHandoverAction.PENDING_TO_WATCH) &&
        current == WearHandoverAction.TAKE_OVER -> "home"
    else -> null
}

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
