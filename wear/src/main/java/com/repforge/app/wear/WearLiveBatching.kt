package com.repforge.app.wear

/**
 * FIXES 207 (user report): with the watch screen off the phone showed "waiting for data" until the screen woke,
 * although the watch kept recording. Health Services batches heart-rate samples while the screen is off; the
 * earlier start-only 5 s override (FIXES 185/A) returned to the default batching after the first sample, and a
 * visible start (the watch app opened by the phone, FIXES 206) never asked for it. Now every recording asks for
 * 5 s heart-rate batching for its whole duration whenever the watch lists the mode; the override ends with the
 * exercise itself. Pure decision: no Android or Health Services calls, so it cannot fail a recording.
 */
internal fun wearLiveBatchingWanted(modeSupported: Boolean): Boolean = modeSupported
