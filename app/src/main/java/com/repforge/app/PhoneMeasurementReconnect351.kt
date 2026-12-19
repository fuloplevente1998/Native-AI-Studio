package com.repforge.app

import android.content.Context
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.Wearable
import com.repforge.shared.WearMeasurementRequest351
import org.json.JSONObject

/** Reconnect is best effort and cannot open Activities or change ownership. */
internal object PhoneMeasurementReconnect351 {
    /** What a peer (re)connect may do. It never installs or starts a workout on its own. */
    enum class ReconnectPlan { NONE, TERMINAL, MEASUREMENT }

    internal class Admission(
        val workoutId: String,
        private val generation: Long,
        private val ownerEpoch: Long,
        private val data: NativeDataReplacement.Continuation
    ) {
        fun frame(context: Context, snapshot: JSONObject?): JSONObject? = snapshot?.takeIf {
            it.optString("workoutId") == workoutId && it.optLong("generation") == generation &&
                it.optLong("ownerEpoch193") == ownerEpoch && !NativePhoneReturnInstallation.requiresInstallation(it) &&
                NativePrivacyControls.enabled(context, NativePrivacyControls.TRAINPILOT_WEAR) &&
                runCatching { data.requireCurrent(context) }.isSuccess && PhoneOwnership193.phoneAllowed(context, workoutId) &&
                WearMeasurementRequest351.fromFrame(it, System.currentTimeMillis()) != null
        }
    }

    /**
     * 2809: process scoped on purpose. Only a workout whose watch recording this phone process
     * explicitly requested (start or continue) may be re-requested after a Bluetooth drop.
     * Merely restoring a draft does not arm measurement.
     */
    @Volatile private var armed: Admission? = null

    fun admit(context: Context, frame: JSONObject): Admission? {
        val generation = frame.optLong("generation")
        if (generation <= 0L) return null
        val data = runCatching { NativeDataReplacement.continuationForCurrentData(context) }.getOrNull() ?: return null
        return Admission(frame.optString("workoutId"), generation, frame.optLong("ownerEpoch193"), data)
            .takeIf { it.frame(context, frame) != null }
    }

    fun arm(admission: Admission) { armed = admission }

    /** Pre-#370 rule restored for durable state: reconnect retries only the terminal projection. */
    fun reconnectPlan(frame: JSONObject?, armed: String?, now: Long): ReconnectPlan = when {
        frame == null || frame.optString("workoutId").isBlank() -> ReconnectPlan.NONE
        !frame.optBoolean("active", true) -> ReconnectPlan.TERMINAL
        armed == frame.optString("workoutId") && WearMeasurementRequest351.fromFrame(frame, now) != null -> ReconnectPlan.MEASUREMENT
        else -> ReconnectPlan.NONE
    }

    fun plan(context: Context, now: Long = System.currentTimeMillis()): ReconnectPlan {
        val frame = ActiveWorkoutStore.current(context)
        val admission = armed?.takeIf { it.frame(context, frame) != null }
        return reconnectPlan(frame, admission?.workoutId, now)
    }

    fun send(context: Context,node: String) {
        val admission = armed ?: return
        if (admission.frame(context, ActiveWorkoutStore.current(context)) == null) return
        Wearable.getNodeClient(context).connectedNodes.addOnSuccessListener { nodes ->
            if(nodes.size!=1 || nodes.single().id!=node)return@addOnSuccessListener
            Wearable.getCapabilityClient(context).getCapability(NativeWearCompanion.CAPABILITY,CapabilityClient.FILTER_REACHABLE)
                .addOnSuccessListener capability@{ capability ->
                    if(capability.nodes.none { it.id==node })return@capability
                    if (armed !== admission) return@capability
                    val frame = admission.frame(context, ActiveWorkoutStore.current(context)) ?: return@capability
                    val now = System.currentTimeMillis()
                    val request = WearMeasurementRequest351.fromFrame(frame, now) ?: return@capability
                    WearLiveHealthStore.expectNode351(node)
                    WearSyncRepository.publishActiveWorkoutSnapshot(context,frame)
                    Wearable.getMessageClient(context).sendMessage(node,WearMeasurementRequest351.PATH,request.encode())
                }
        }
    }

    /**
     * FIXES 209 (#600): bounded in-workout re-request. The start flow and the Bluetooth reconnect
     * were the only paths that ever (re)sent the start request, so a chain that died mid-workout
     * (request expired, watch service gone) was never revived from the phone. While the workout is
     * armed here and a receipt existed but went stale, the request is re-sent at most
     * [MAX_RE_REQUESTS] times with growing pauses — never a message storm, never an Activity open,
     * and [send] re-checks admission, node and capability before anything goes out.
     */
    const val MAX_RE_REQUESTS: Int = 3

    /** Pause before re-request attempt [attempts] (0-based count of attempts already made). */
    fun reRequestBackoffMs(attempts: Int): Long = when (attempts) {
        0 -> 0L
        1 -> 60_000L
        else -> 120_000L
    }

    fun reRequestDue(attempts: Int, lastAttemptAt: Long, now: Long): Boolean =
        attempts in 0 until MAX_RE_REQUESTS && now - lastAttemptAt >= reRequestBackoffMs(attempts)

    @Volatile private var reRequestWorkoutId: String = ""
    @Volatile private var reRequestAttempts: Int = 0
    @Volatile private var reRequestLastAt: Long = 0L

    private fun resetReRequest() {
        reRequestWorkoutId = ""
        reRequestAttempts = 0
        reRequestLastAt = 0L
    }

    /** Periodic tick from the UI while a workout runs; a no-op unless a known receipt went stale. */
    fun maybeReRequest(context: Context, node: String?, now: Long = System.currentTimeMillis()) {
        val admission = armed ?: return
        val target = node?.takeIf { it.isNotBlank() } ?: return
        val frame = ActiveWorkoutStore.current(context)
        if (frame == null || frame.optString("workoutId") != admission.workoutId ||
            reconnectPlan(frame, admission.workoutId, now) != ReconnectPlan.MEASUREMENT) {
            resetReRequest()
            return
        }
        val health = WearLiveHealthStore.current(context)
        val epoch = frame.optLong("ownerEpoch193")
        if (freshReceipt(health, admission.workoutId, epoch, target, now) != null) {
            // The watch is answering again: the budget starts over for the next stall.
            resetReRequest()
            return
        }
        // Only a receipt that existed and went stale is a stall; "never heard back" stays with the
        // start flow and its manual prompt.
        if (matchingReceipt(health, admission.workoutId, epoch, target) == null) return
        synchronized(this) {
            if (reRequestWorkoutId != admission.workoutId) {
                reRequestWorkoutId = admission.workoutId
                reRequestAttempts = 0
                reRequestLastAt = 0L
            }
            if (!reRequestDue(reRequestAttempts, reRequestLastAt, now)) return
            reRequestAttempts++
            reRequestLastAt = now
        }
        send(context, target)
    }

    fun matchingReceipt(health: JSONObject?, id: String, epoch: Long, node: String?): JSONObject? =
        health?.takeIf {
            id.isNotBlank() && !node.isNullOrBlank() && it.optString("workoutId")==id &&
                it.optString("sourceNode351")==node && it.optLong("ownerEpoch351",-1)==epoch &&
                epoch >= 0 && it.optLong("updatedAt") > 0L
        }

    const val RECEIPT_MS = 45_000L
    const val CLOCK_SKEW_MS = 5_000L

    /** A cached receipt with an expired timestamp is not live evidence. */
    fun freshReceipt(health: JSONObject?, id: String, epoch: Long, node: String?, now: Long): JSONObject? =
        matchingReceipt(health, id, epoch, node)?.takeIf { now - it.optLong("updatedAt") in -CLOCK_SKEW_MS..RECEIPT_MS }

    /** #510: what a fresh receipt honestly proves about the current phone frame. */
    enum class Indicator { ACTIVE_DATA, AWAITING_DATA, PAUSED, RESUMING, NOT_RESUMED, OTHER }

    // FIXES 209 (#600): 75 s, not 30 s. The 5 s batching is only a request: with the watch display
    // off, Health Services may deliver samples far less often, while the watch's own 15 s sensor
    // watchdog keeps renewing the receipt. 75 s is 15x the requested cadence and well beyond the
    // 45 s receipt-freshness window, yet a truly dead sensor still shows "waiting" in ~1 minute.
    const val LIVE_DATA_MS: Long = 75_000L
    const val RESUME_GRACE_MS: Long = 15_000L

    /**
     * #510: a recorder state of "active" is not a data stream. Only a measured heart-rate sample
     * on the same watch clock as the receipt (no phone/watch skew) proves that values arrive.
     */
    fun liveData(receipt: JSONObject?): Boolean {
        val summary = receipt?.optJSONObject("summary") ?: return false
        val sample = summary.optLong("lastSampleAt")
        val bpm = summary.optDouble("heartRate")
        return bpm in 20.0..250.0 && sample > 0L &&
            receipt.optLong("updatedAt") - sample in -CLOCK_SKEW_MS..LIVE_DATA_MS
    }

    // Bound the age at display time too. A delayed ACK must not extend the sample window.
    private fun liveAt(receipt: JSONObject, now: Long): Boolean {
        if (!liveData(receipt)) return false
        val sample = receipt.getJSONObject("summary").getLong("lastSampleAt")
        return now - receipt.optLong("updatedAt") in -CLOCK_SKEW_MS..RECEIPT_MS &&
            now - sample in -CLOCK_SKEW_MS..LIVE_DATA_MS
    }

    /**
     * #510: after the phone resumed its workout, an old "paused" receipt is not a resumed recorder.
     * [resumedAt] is the frame's pause revision (the phone's resume time).
     */
    fun indicator(receipt: JSONObject, framePaused: Boolean, resumedAt: Long, now: Long): Indicator =
        when (receipt.optString("state")) {
            "active" -> if (liveAt(receipt, now)) Indicator.ACTIVE_DATA else Indicator.AWAITING_DATA
            "paused" -> when {
                framePaused -> Indicator.PAUSED
                // Hiányzó (0) vagy a telefon órájához képest jövőbeli visszavétel nem bizonyíték arra, hogy a mérés nem folytatódott.
                resumedAt <= 0L || now - resumedAt < -CLOCK_SKEW_MS -> Indicator.RESUMING
                now - resumedAt <= RESUME_GRACE_MS -> Indicator.RESUMING
                else -> Indicator.NOT_RESUMED
            }
            else -> Indicator.OTHER
        }

    /** #510: a running workout's start request is answered only by a state that matches it. */
    fun confirmsRunningRequest(state: String?): Boolean =
        state in setOf("active", "disabled", "permissionRequired", "error", "ended")
}
