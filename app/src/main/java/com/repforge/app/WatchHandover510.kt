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
        val message = error.message?.takeIf { it.isNotBlank() && it.length <= 200 }
            ?: "Az óra átvételi kérése nem teljesíthető."
        last = Refusal(message, now)
        runCatching { android.util.Log.i(TAG, "autoPrepareRefused ${error.javaClass.simpleName}") }
    }

    fun log(event: String, vararg reasons: String) {
        runCatching { android.util.Log.i(TAG, (listOf(event) + reasons).joinToString(" ")) }
    }

    /** Only a refusal recorded during the caller's own attempt explains its timeout. */
    fun refusalSince(startedAt: Long, now: Long = System.currentTimeMillis()): String? =
        refusalSince(last, startedAt, now)

    internal fun refusalSince(value: Refusal?, startedAt: Long, now: Long): String? =
        value?.takeIf { it.at >= startedAt && it.at <= now + 5_000L }?.message

    fun clear() { last = null }
}
