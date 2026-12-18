package com.repforge.app.wear

import android.content.Context
import com.repforge.shared.WearMeasurementRequest351
import org.json.JSONObject

/** One bounded in-memory pending request, confined to the main thread. Never a durable start queue. */
internal object WearBackgroundMeasurement {
    private data class Pending(val source: String,val request: WearMeasurementRequest351)
    private data class Origin(val source: String,val id: String,val epoch: Long,val revision: Long)
    private var pending: Pending?=null
    private var origin: Origin?=null
    private var lastAttempt: Pending?=null
    private var lastRecoverableRetryAt=0L
    private var lastWait: Pair<Pending,String>?=null

    /** #510: reason code of a silent exit, once per pending request and reason (drain runs per snapshot). */
    private fun skip(entry: Pending?,reason: String) {
        if(entry!=null && lastWait?.first===entry && lastWait?.second==reason)return
        lastWait=entry?.let { it to reason }
        WearDiagnostics510.log("request",reason)
    }

    fun receive(context: Context,source: String,request: WearMeasurementRequest351) {
        if(source.isBlank()) { skip(null,"noSource");return }
        if(!request.fresh(System.currentTimeMillis())) { skip(null,"expired");return }
        if(WearClosureStore.isClosed(context,request.workoutId)) { skip(null,"closed");return }
        // FIXES 184/A: keep the CPU awake (bounded) through the async start chain with the screen off.
        WearMeasurementStartWake.holdForRequest(context)
        pending=Pending(source,request)
        drain(context)
    }

    /** Observe the actual sender only after the existing snapshot/epoch/tombstone admission. */
    fun snapshot(context: Context,source: String?,raw: String?) {
        if(source.isNullOrBlank() || raw.isNullOrBlank())return
        val data=try { JSONObject(raw) }catch(_:Exception){return}
        val current=WorkoutSnapshotStore.load(context)
        if(!data.optBoolean("active",true)) {
            if(current==null && pending?.request?.workoutId==data.optString("workoutId")) {
                pending=null;WearMeasurementStartWake.releaseRequest("inactive")
            }
            if(current==null)origin=null
            return
        }
        if(current!=null && data.optString("timerOwner","phone")=="phone" &&
            current.workoutId==data.optString("workoutId") &&
            current.ownerEpoch193==data.optLong("ownerEpoch193") &&
            current.revision==data.optLong("revision")) {
            origin=Origin(source,current.workoutId,current.ownerEpoch193,current.revision)
        }
        drain(context)
    }

    /** FIXES 184/A: a request that will not start a recording must not keep the CPU awake. */
    private fun noStart(reason: String) = WearMeasurementStartWake.releaseRequest(reason)

    /** Waiting exits (no snapshot/origin yet) keep the bounded hold; every final no-start exit releases it. */
    private fun drain(context: Context) {
        val entry=pending ?: return
        val request=entry.request
        val now=System.currentTimeMillis()
        if(!request.fresh(now) || WearClosureStore.isClosed(context,request.workoutId)) {
            skip(entry,if(request.fresh(now))"closed" else "expired");pending=null;noStart("requestDropped");return
        }
        val workout=WorkoutSnapshotStore.load(context) ?: run { skip(entry,"noSnapshot");return }
        val id=workout.workoutId
        val sender=origin ?: run { skip(entry,"noOrigin");return }
        if(sender.source!=entry.source || sender.id!=id || sender.epoch!=workout.ownerEpoch193 ||
            sender.revision<request.revision ||
            !request.matches(id,workout.revision,workout.ownerEpoch193,now)) {
            skip(entry,"originMismatch "+when {
                sender.source!=entry.source -> "otherSender"
                sender.id!=id -> "otherWorkout"
                sender.epoch!=workout.ownerEpoch193 -> "epoch"
                sender.revision<request.revision -> "olderSnapshot"
                else -> "requestMismatch"
            })
            return
        }
        pending=null
        if(workout.timerOwner!="phone" || workout.workoutPaused || WearOwnership193.pending(workout)) {
            skip(entry,if(workout.timerOwner!="phone")"notPhoneOwned" else if(workout.workoutPaused)"paused" else "handoffPending")
            noStart("notStartable");return
        }
        when(wearActiveRecordingAction(WearHealthStore.active(context),WearHealthService.liveRecording,id)) {
            WearActiveRecordingAction.SKIP -> { WearDiagnostics510.log("request","otherRecording");noStart("otherRecording");return }
            // A running start window keeps its own hold; only a request-owned hold is released.
            WearActiveRecordingAction.REFRESH -> { WearHealthService.refreshConfirmation(context);noStart("refresh");return }
            WearActiveRecordingAction.RECOVER -> WearDiagnostics510.log("request","recoverDeadRecorder")
            WearActiveRecordingAction.NONE -> Unit
        }
        val saved = WearHealthStore.load(context, id)
        // #510: a recoverable sensor/service failure (e.g. a failed resume after the phone's pause) is
        // retried for this phone request exactly like the visible app's auto-retry; measured totals stay.
        // The retry itself runs only right before the service start (after the enabled/permission gates),
        // so a refused start never leaves the stored state at "starting".
        val elapsed = android.os.SystemClock.elapsedRealtime()
        val retryWanted = saved?.optString("state") == "error" && wearShouldAutoRetryRecording(saved, elapsed, lastRecoverableRetryAt)
        val state = saved?.optString("state").orEmpty()
        if (saved != null && state in setOf("ended", "error", "ending") && !retryWanted) {
            // Confirm the recorder's actual state without restarting it or refreshing the saved measurements.
            runCatching { WearLiveHealth.publish(context, id, state, saved.optString("message"), saved) }
            noStart("terminalState")
            return
        }
        val previous=lastAttempt
        if(previous?.source==entry.source && previous.request.workoutId==id &&
            previous.request.epoch==request.epoch && previous.request.fresh(now)) {
            // The earlier fresh attempt may still be between startForegroundService and onStartCommand:
            // its (re-armed, bounded) hold stays until the service takes it over or the timeout ends it.
            skip(entry,"duplicate");return
        }
        lastAttempt=entry
        fun foreground() { WearDiagnostics510.log("request","foregroundRequired");noStart("foregroundRequired");WearLiveHealth.publish(context,id,"foregroundRequired",wearText("Az órás méréshez nyisd meg a TrainPilotot.")) }
        if(!WearHealthStore.enabled(context)) {
            skip(entry,"disabled");noStart("disabled")
            WearLiveHealth.publish(context,id,"disabled",wearText("Órás mérés kikapcsolva."))
            return
        }
        val config=wearRecordingRequestForWorkout(workout,WearHealthStore.gps(context))
        if(!WearBackgroundSensorAccess.allowed(context) || config.exerciseType!="strength" ||
            config.gps || WearHealthStore.providerRequiresLocation(context)) {
            foreground();return
        }
        if (retryWanted) {
            lastRecoverableRetryAt = elapsed
            WearDiagnostics510.log("request","retryRecoverableError")
            WearHealthStore.retry(context, id)
        }
        try {
            WearHealthService.start(context,workout,background=true)
        } catch (_: SecurityException) {
            foreground()
        } catch (_: IllegalStateException) {
            foreground()
        }
    }
}
