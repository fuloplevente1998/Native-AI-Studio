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

    fun matchingReceipt(health: JSONObject?, id: String, epoch: Long, node: String?): JSONObject? =
        health?.takeIf {
            id.isNotBlank() && !node.isNullOrBlank() && it.optString("workoutId")==id &&
                it.optString("sourceNode351")==node && it.optLong("ownerEpoch351",-1)==epoch &&
                epoch >= 0 && it.optLong("updatedAt") > 0L
        }

    /** A cached receipt with an expired timestamp is not live evidence. */
    fun freshReceipt(health: JSONObject?, id: String, epoch: Long, node: String?, now: Long): JSONObject? =
        matchingReceipt(health, id, epoch, node)?.takeIf { now - it.optLong("updatedAt") in -5000L..45000L }

    /** #510: what a fresh receipt honestly proves about the current phone frame. */
    enum class Indicator { ACTIVE_DATA, AWAITING_DATA, PAUSED, RESUMING, NOT_RESUMED, OTHER }

    const val LIVE_DATA_MS: Long = 30_000L
    const val RESUME_GRACE_MS: Long = 15_000L

    /**
     * #510: a recorder state of "active" is not a data stream. Only a measured heart-rate sample
     * on the same watch clock as the receipt (no phone/watch skew) proves that values arrive.
     */
    fun liveData(receipt: JSONObject?): Boolean {
        val summary = receipt?.optJSONObject("summary") ?: return false
        val sample = summary.optLong("lastSampleAt")
        return sample > 0L && receipt.optLong("updatedAt") - sample in -5000L..LIVE_DATA_MS
    }

    /**
     * #510: after the phone resumed its workout, an old "paused" receipt is not a resumed recorder.
     * [resumedAt] is the frame's pause revision (the phone's resume time).
     */
    fun indicator(receipt: JSONObject, framePaused: Boolean, resumedAt: Long, now: Long): Indicator =
        when (receipt.optString("state")) {
            "active" -> if (liveData(receipt)) Indicator.ACTIVE_DATA else Indicator.AWAITING_DATA
            "paused" -> when {
                framePaused -> Indicator.PAUSED
                // Hiányzó (0) vagy a telefon órájához képest jövőbeli visszavétel nem bizonyíték arra, hogy a mérés nem folytatódott.
                resumedAt <= 0L || now - resumedAt < -5000L -> Indicator.RESUMING
                now - resumedAt <= RESUME_GRACE_MS -> Indicator.RESUMING
                else -> Indicator.NOT_RESUMED
            }
            else -> Indicator.OTHER
        }

    /** #510: a running workout's start request is answered only by a state that matches it. */
    fun confirmsRunningRequest(state: String?): Boolean =
        state in setOf("active", "disabled", "permissionRequired", "error", "ended")
}
