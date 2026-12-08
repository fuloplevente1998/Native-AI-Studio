package com.repforge.app

/**
 * #510: the phone answers a watch takeover request automatically in the background. Before #510
 * every refusal was swallowed, so the visible "hand over to watch" action only reported a generic
 * timeout. Keep the last refusal (a local reason, never a payload, ID or health value) so the
 * waiting action can show why, and log a reason code for device diagnostics.
 */
internal object WatchHandover510 {
    private const val TAG = "TrainPilot510"

    data class Refusal(val message: String, val at: Long)

    @Volatile private var last: Refusal? = null

    fun refused(error: Throwable, now: Long = System.currentTimeMillis()) {
        // Csak ismert, helyi okszöveg kerül a felhasználó elé; belső tokent, JSON- vagy rendszerhiba-szöveget nem.
        val message = error.message?.takeIf { known(it) } ?: "Az óra átvételi kérése nem teljesíthető."
        last = Refusal(message, now)
        runCatching { android.util.Log.i(TAG, "autoPrepareRefused ${error.javaClass.simpleName}") }
    }

    /** A telefon saját, magyar nyelvű elutasítási szövegei: nem tartalmaznak tokent (kisbetűs azonosító) vagy kivételnevet. */
    internal fun known(message: String): Boolean =
        message.isNotBlank() && message.length <= 200 && message.any { it.isWhitespace() } &&
            !message.contains("Exception") && !message.contains("JSON", ignoreCase = true) &&
            !message.startsWith("No value for") && !message.startsWith("Value ") && !message.startsWith("Index ") &&
            !Regex("[a-z]+[A-Z][A-Za-z]+").containsMatchIn(message)

    fun log(event: String, vararg reasons: String) {
        runCatching { android.util.Log.i(TAG, (listOf(event) + reasons).joinToString(" ")) }
    }

    /** Only a refusal recorded during the caller's own attempt explains its timeout. */
    fun refusalSince(startedAt: Long, now: Long = System.currentTimeMillis()): String? =
        refusalSince(last, startedAt, now)

    internal fun refusalSince(value: Refusal?, startedAt: Long, now: Long): String? =
        value?.takeIf { it.at >= startedAt && it.at <= now + 5_000L }?.message

    /** What the phone did with the watch's last snapshot request (reason code only, never a payload). */
    data class RequestTrace(val outcome: String, val at: Long)

    @Volatile private var lastRequest: RequestTrace? = null

    fun requestSeen(outcome: String, now: Long = System.currentTimeMillis()) {
        lastRequest = RequestTrace(outcome, now)
        log("watchRequest", outcome)
    }

    /** Null = no request from the watch reached the phone during the caller's attempt. */
    fun requestTraceSince(startedAt: Long, now: Long = System.currentTimeMillis()): String? =
        requestTraceSince(lastRequest, startedAt, now)

    internal fun requestTraceSince(value: RequestTrace?, startedAt: Long, now: Long): String? =
        value?.takeIf { it.at >= startedAt && it.at <= now + 5_000L }?.outcome

    fun clear() { last = null; lastRequest = null }
}
